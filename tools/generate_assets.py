"""生成 mod 图标（logo）。

- tools/art/anotherstar.png        : 900x900 黑白线稿（圆环 + 六芒星 + 内部符号），作为徽记形状。
- assets/loli-tool/textures/item/universal_tool_3d.png:
  3D 物品模型贴图；左下角的彩色徽记作为配色来源（其颜色分布与旧 2D 贴图不同）。

图标为 512x512 透明底：发光彩色徽记 + 彩虹渐变文字。
用法：python tools/generate_assets.py
"""

from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent
ART = Path(__file__).resolve().parent / "art"
TEXTURE_3D = ROOT / "src/main/resources/assets/loli-tool/textures/item/universal_tool_3d.png"
ICON_OUT = ROOT / "src/main/resources/assets/loli-tool/icon.png"

# 配色场网格边长：64 格足以覆盖徽记线条，并保持图标文字与发光渐变平滑。
PALETTE_GRID = 64


def load_ink() -> np.ndarray:
    """读取线稿，返回 1 = 线条、0 = 背景 的浮点掩码。"""
    star = np.asarray(Image.open(ART / "anotherstar.png").convert("L"), np.float32) / 255.0
    return 1.0 - star


def load_palette(grid: int = PALETTE_GRID, blur: float = 0.8) -> np.ndarray:
    """从 3D 模型贴图左下角的彩色徽记提取平滑配色场。

    左下象限中的徽记几乎占满整个象限（非透明内容边界约 8..841），
    象限右上角可能混入上方 UV 条带边缘，因此只保留象限中心半径不超过半边的像素。
    先按网格聚合线条像素颜色，空白网格用邻域扩散补齐，再轻微高斯模糊，
    得到任意归一化坐标都能采样的连续彩虹配色场。
    """
    tex = np.asarray(Image.open(TEXTURE_3D).convert("RGBA"), np.float32) / 255.0
    h, w = tex.shape[:2]
    qh, qw = h // 2, w // 2
    crop = tex[h - qh:, :qw]  # 左下象限

    yy, xx = np.meshgrid(np.arange(qh, dtype=np.float32), np.arange(qw, dtype=np.float32), indexing="ij")
    radius = np.hypot(xx - (qw - 1) / 2.0, yy - (qh - 1) / 2.0)
    valid = (crop[..., 3] > 0.5) & (radius <= min(qw, qh) / 2.0)
    ys, xs = np.nonzero(valid)
    y0, y1, x0, x1 = ys.min(), ys.max() + 1, xs.min(), xs.max() + 1
    rgb = crop[y0:y1, x0:x1, :3]
    alpha = crop[y0:y1, x0:x1, 3]

    eh, ew = alpha.shape
    gy = np.minimum(np.arange(eh) * grid // eh, grid - 1)
    gx = np.minimum(np.arange(ew) * grid // ew, grid - 1)
    sy, sx = np.nonzero(alpha > 0.5)
    counts = np.zeros((grid, grid), np.float32)
    sums = np.zeros((grid, grid, 3), np.float32)
    np.add.at(counts, (gy[sy], gx[sx]), 1.0)
    np.add.at(sums, (gy[sy], gx[sx]), rgb[sy, sx])

    known = counts > 0
    field = np.zeros_like(sums)
    field[known] = sums[known] / counts[known, None]
    field[~known] = field[known].mean(axis=0)
    # 空白格从已知邻域向外扩散（拉普拉斯填充），保持颜色空间分布连续。
    for _ in range(600):
        padded = np.pad(field, ((1, 1), (1, 1), (0, 0)), mode="edge")
        avg = (padded[:-2, 1:-1] + padded[2:, 1:-1] + padded[1:-1, :-2] + padded[1:-1, 2:]) * 0.25
        field = np.where(known[..., None], field, avg)

    field_img = Image.fromarray(np.clip(field * 255.0 + 0.5, 0, 255).astype(np.uint8), "RGB")
    if blur > 0:
        field_img = field_img.filter(ImageFilter.GaussianBlur(blur))
    return np.asarray(field_img, np.float32) / 255.0


def sample_palette(palette: np.ndarray, u: np.ndarray, v: np.ndarray) -> np.ndarray:
    """在配色场上按归一化坐标 (u, v) 做双线性采样。"""
    g = palette.shape[0]
    fx = np.clip(u, 0.0, 1.0) * (g - 1)
    fy = np.clip(v, 0.0, 1.0) * (g - 1)
    x0 = np.minimum(np.floor(fx).astype(int), g - 2)
    y0 = np.minimum(np.floor(fy).astype(int), g - 2)
    tx = (fx - x0)[..., None]
    ty = (fy - y0)[..., None]
    top = palette[y0, x0] * (1 - tx) + palette[y0, x0 + 1] * tx
    bottom = palette[y0 + 1, x0] * (1 - tx) + palette[y0 + 1, x0 + 1] * tx
    return top * (1 - ty) + bottom * ty


def bilinear(img: np.ndarray, x: np.ndarray, y: np.ndarray) -> np.ndarray:
    """在连续坐标 (x, y)（像素 i 覆盖 [i, i+1]，中心 i+0.5）处双线性采样，越界部分按边缘像素延伸。"""
    h, w = img.shape[:2]
    fx = np.clip(x - 0.5, 0.0, w - 1.0)
    fy = np.clip(y - 0.5, 0.0, h - 1.0)
    x0 = np.minimum(np.floor(fx).astype(int), w - 2)
    y0 = np.minimum(np.floor(fy).astype(int), h - 2)
    tx = (fx - x0)[..., None]
    ty = (fy - y0)[..., None]
    a = img[y0, x0] * (1 - tx) * (1 - ty) + img[y0, x0 + 1] * tx * (1 - ty)
    b = img[y0 + 1, x0] * (1 - tx) * ty + img[y0 + 1, x0 + 1] * tx * ty
    return a + b


def render_emblem(size: int, ink: np.ndarray, palette: np.ndarray, pad_ratio: float = 0.0) -> Image.Image:
    """透明底上的彩色线稿徽记（圆环 + 六芒星 + 内部符号），边缘抗锯齿，配色取自 3D 贴图左下角。

    pad_ratio 为四周留白占线稿边长的比例，可为负（留白，避免圆环贴边被裁或发光被切）。
    """
    ss = 3
    n = size * ss
    axis = (np.arange(n, dtype=np.float32) + 0.5) / n * (900.0 * (1.0 - 2 * pad_ratio)) + 900.0 * pad_ratio
    x, y = np.meshgrid(axis, axis)
    inside_art = (x >= 0) & (x < 900) & (y >= 0) & (y < 900)  # 线稿外为空白，不能按边缘像素延伸
    ink_a = bilinear(ink[..., None], x, y)[..., 0] * inside_art
    ink_a = ink_a.reshape(size, ss, size, ss).mean((1, 3))
    out_axis = (np.arange(size, dtype=np.float32) + 0.5) / size * (900.0 * (1.0 - 2 * pad_ratio)) + 900.0 * pad_ratio
    ox, oy = np.meshgrid(out_axis, out_axis)
    rgb = sample_palette(palette, ox / 900.0, oy / 900.0)
    out = np.concatenate([rgb, ink_a[..., None]], -1)
    return Image.fromarray(np.clip(out * 255.0 + 0.5, 0, 255).astype(np.uint8), "RGBA")


def render_icon(size: int = 512) -> Image.Image:
    """mod 图标：透明底 + 发光彩色徽记 + 彩虹渐变文字。"""
    ink = load_ink()
    palette = load_palette()
    s = size
    canvas = Image.new("RGBA", (s, s), (0, 0, 0, 0))

    # 徽记（含外发光）；负留白让圆环四周留出空隙，不被画布边界裁掉
    emb_size = int(s * 0.70)
    emblem = render_emblem(emb_size, ink, palette, pad_ratio=-0.035)
    ex = (s - emb_size) // 2
    ey = int(s * 0.035)
    halo = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    halo.paste(emblem, (ex, ey), emblem)
    halo = halo.filter(ImageFilter.GaussianBlur(s * 0.026))
    ha = np.asarray(halo, np.float32).copy()
    ha[..., 3] = np.clip(ha[..., 3] * 0.80, 0, 255)
    canvas = Image.alpha_composite(canvas, Image.fromarray(ha.astype(np.uint8), "RGBA"))
    sharp = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    sharp.paste(emblem, (ex, ey), emblem)
    canvas = Image.alpha_composite(canvas, sharp)

    # 文字：单独图层排好字距并取实际包围盒，再从配色场取渐变色
    text = "LOLI TOOL"
    font_path = "C:/Windows/Fonts/segoeuib.ttf"
    font_size = int(s * 0.115)
    font = ImageFont.truetype(font_path, font_size)
    tracking = s * 0.020
    layer = Image.new("L", (s * 2, s), 0)
    ldraw = ImageDraw.Draw(layer)
    tx = 0.0
    for ch in text:
        ldraw.text((tx, 0), ch, font=font, fill=255)
        tx += ldraw.textlength(ch, font=font) + tracking
    bbox = layer.getbbox()
    mask = layer.crop(bbox)
    lw, lh = mask.size
    lx = (s - lw) // 2
    ly = int(s * 0.795)

    # 沿左上到右下取 3D 贴图左下角徽记的渐变色
    tx_ = np.linspace(0.0, 1.0, lw, dtype=np.float32)
    ty_ = np.linspace(0.0, 1.0, lh, dtype=np.float32)
    gu = 0.10 + 0.78 * tx_
    gv = 0.14 + 0.70 * ty_
    gx, gy = np.meshgrid(gu, gv)
    grad = sample_palette(palette, gx, gy)
    label = Image.fromarray(np.clip(grad * 255.0 + 0.5, 0, 255).astype(np.uint8), "RGB").convert("RGBA")
    label.putalpha(mask)

    # 深色柔影，保证在浅色背景上也清晰
    shadow_mask = Image.new("L", (s, s), 0)
    shadow_mask.paste(mask, (lx, ly + int(s * 0.012)))
    shadow_mask = shadow_mask.filter(ImageFilter.GaussianBlur(s * 0.010))
    shadow = Image.new("RGBA", (s, s), (16, 8, 26, 0))
    shadow.putalpha(shadow_mask.point(lambda v: int(v * 0.70)))
    canvas = Image.alpha_composite(canvas, shadow)
    canvas.alpha_composite(label, (lx, ly))
    return canvas


def main():
    icon = render_icon(512)
    icon.save(ICON_OUT)
    print("wrote", ICON_OUT, icon.size)


if __name__ == "__main__":
    main()
