"""从 tools/art 下的两张源图重新生成物品贴图与 mod 图标。

- art/anotherstar.png        : 900x900 黑白线稿（圆环 + 六芒星 + 内部符号）
- art/smooth_color_1024.png  : 1600x1600 平滑彩虹渐变（高饱和版本，文件名沿用旧称）

旧版 128x128 贴图由这两张图合成：线稿缩到约 80px 再用渐变上色（并做饱和度/亮度增强），
再画上 45° 的棕色手柄；128px 分辨率在手持放大时有明显锯齿。
本脚本按与旧版完全一致的版式参数，在 512x512 上重新合成：形状分辨率提升 4 倍，
alpha 只取 0 / 255（按 3x3 超采样覆盖率 50% 取整），不产生半透明像素。

用法：python tools/generate_assets.py
"""

from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent
ART = Path(__file__).resolve().parent / "art"
TEXTURE_OUT = ROOT / "src/main/resources/assets/loli-tool/textures/item/universal_tool.png"
ICON_OUT = ROOT / "src/main/resources/assets/loli-tool/icon.png"

# ---- 线稿在 128 像素坐标系中的位置（由旧贴图拟合得到） ----
STAR_SCALE = 0.08915459  # 线稿像素 -> 旧贴图像素
STAR_OX = 41.12786969
STAR_OY = 5.68119434

# ---- 手柄：45° 旋转矩形，长边 x+y = 113 / 136.1，封口 x-y = -101.42 / -7.3 ----
HANDLE_P0, HANDLE_P1 = 113.0, 136.1
HANDLE_Q0, HANDLE_Q1 = -101.42, -7.3
HANDLE_SPLIT = 125.1  # 深色（左上）与亮色（右下）分界线 x+y
HANDLE_DARK = np.array([78, 58, 29], np.float32)
HANDLE_LIGHT = np.array([106, 81, 45], np.float32)

# ---- 颜色增强（旧贴图相对源渐变图的 HSV 变换，最小二乘拟合） ----
HUE_SHIFT = 2.2 / 360.0
SAT_GAIN, SAT_OFFSET = 1.058, 0.059
VAL_GAIN, VAL_OFFSET = 0.984, 0.106


def rgb_to_hsv(rgb: np.ndarray) -> np.ndarray:
    r, g, b = rgb[..., 0], rgb[..., 1], rgb[..., 2]
    mx = rgb.max(-1)
    mn = rgb.min(-1)
    d = mx - mn
    h = np.zeros_like(mx)
    nz = d > 1e-8
    rm = nz & (mx == r)
    gm = nz & (mx == g) & ~rm
    bm = nz & ~rm & ~gm
    h[rm] = ((g - b)[rm] / d[rm]) % 6.0
    h[gm] = (b - r)[gm] / d[gm] + 2.0
    h[bm] = (r - g)[bm] / d[bm] + 4.0
    h /= 6.0
    s = np.where(mx > 1e-8, d / np.maximum(mx, 1e-8), 0.0)
    return np.stack([h, s, mx], -1)


def hsv_to_rgb(hsv: np.ndarray) -> np.ndarray:
    h, s, v = hsv[..., 0] % 1.0, hsv[..., 1], hsv[..., 2]
    i = np.floor(h * 6.0).astype(int) % 6
    f = h * 6.0 - np.floor(h * 6.0)
    p = v * (1.0 - s)
    q = v * (1.0 - s * f)
    t = v * (1.0 - s * (1.0 - f))
    r = np.choose(i, [v, q, p, p, t, v])
    g = np.choose(i, [t, v, v, q, p, p])
    b = np.choose(i, [p, p, t, v, v, q])
    return np.stack([r, g, b], -1)


def boost_colors(rgb: np.ndarray) -> np.ndarray:
    """把源渐变图的颜色增强到旧贴图所用的饱和度/亮度。rgb 取值 0..1。"""
    hsv = rgb_to_hsv(np.clip(rgb, 0.0, 1.0))
    hsv[..., 0] = (hsv[..., 0] + HUE_SHIFT) % 1.0
    hsv[..., 1] = np.clip(SAT_GAIN * hsv[..., 1] + SAT_OFFSET, 0.0, 1.0)
    hsv[..., 2] = np.clip(VAL_GAIN * hsv[..., 2] + VAL_OFFSET, 0.0, 1.0)
    return hsv_to_rgb(hsv)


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


def load_art():
    star = np.asarray(Image.open(ART / "anotherstar.png").convert("L"), np.float32) / 255.0
    ink = 1.0 - star  # 1 = 线条
    color = np.asarray(Image.open(ART / "smooth_color_1024.png").convert("RGB"), np.float32) / 255.0
    return ink, color


def render_item(size: int = 512, ss: int = 3) -> Image.Image:
    """按旧版版式在 size x size 上重绘物品贴图；ss 倍超采样只用于 50% 阈值取整，alpha 仅 0/255。"""
    ink, color_src = load_art()
    n = size * ss
    k = 128.0 / n  # 超采样网格 -> 128 像素坐标系
    axis = (np.arange(n, dtype=np.float32) + 0.5) * k
    x, y = np.meshgrid(axis, axis)

    # --- 手柄（逐子像素判定，得到抗锯齿覆盖率与两色占比） ---
    p = x + y
    q = x - y
    inside = (p >= HANDLE_P0) & (p <= HANDLE_P1) & (q >= HANDLE_Q0) & (q <= HANDLE_Q1)
    dark = inside & (p < HANDLE_SPLIT)
    light = inside & ~dark
    dark_cov = dark.reshape(size, ss, size, ss).mean((1, 3))
    light_cov = light.reshape(size, ss, size, ss).mean((1, 3))
    h_alpha = dark_cov + light_cov

    # --- 线稿覆盖率（方形范围外一律为空白，避免边缘像素被延伸出去） ---
    u = (x - STAR_OX) / STAR_SCALE
    v = (y - STAR_OY) / STAR_SCALE
    inside_art = (u >= 0) & (u < 900) & (v >= 0) & (v < 900)
    ink_a = bilinear(ink[..., None], u, v)[..., 0] * inside_art
    ink_a = ink_a.reshape(size, ss, size, ss).mean((1, 3))

    # --- 颜色（在输出像素中心采样源渐变图并增强） ---
    out_axis = (np.arange(size, dtype=np.float32) + 0.5) * (128.0 / size)
    ox, oy = np.meshgrid(out_axis, out_axis)
    ou = (ox - STAR_OX) / STAR_SCALE
    ov = (oy - STAR_OY) / STAR_SCALE
    src_u = ou / 900.0 * color_src.shape[1]
    src_v = ov / 900.0 * color_src.shape[0]
    rgb = boost_colors(bilinear(color_src, src_u, src_v))

    # --- 合成：手柄在下，线稿上色层在上；alpha 只取 0 / 255（不出现半透明像素） ---
    ink_on = ink_a >= 0.5
    handle_on = (h_alpha >= 0.5) & ~ink_on
    rgb_out = np.zeros_like(rgb)
    rgb_out[ink_on] = rgb[ink_on]
    rgb_out[handle_on] = np.where((dark_cov >= light_cov)[handle_on, None], HANDLE_DARK, HANDLE_LIGHT) / 255.0
    a_out = (ink_on | handle_on).astype(np.float32)

    out = np.concatenate([rgb_out, a_out[..., None]], -1)
    out = np.clip(out * 255.0 + 0.5, 0, 255).astype(np.uint8)
    return Image.fromarray(out, "RGBA")


def render_emblem(size: int, ink, color_src, pad_ratio: float = 0.0) -> Image.Image:
    """透明底上的彩色线稿徽记（圆环 + 六芒星 + 内部符号），边缘抗锯齿。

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
    rgb = boost_colors(bilinear(color_src, ox / 900.0 * color_src.shape[1], oy / 900.0 * color_src.shape[0]))
    out = np.concatenate([rgb, ink_a[..., None]], -1)
    return Image.fromarray(np.clip(out * 255.0 + 0.5, 0, 255).astype(np.uint8), "RGBA")


def render_icon(size: int = 512) -> Image.Image:
    """mod 图标：透明底 + 发光彩色徽记 + 彩虹渐变文字。"""
    ink, color_src = load_art()
    s = size
    canvas = Image.new("RGBA", (s, s), (0, 0, 0, 0))

    # 徽记（含外发光）；负留白让圆环四周留出空隙，不被画布边界裁掉
    emb_size = int(s * 0.70)
    emblem = render_emblem(emb_size, ink, color_src, pad_ratio=-0.035)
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

    # 文字：单独图层排好字距并取实际包围盒，再用源渐变上色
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

    # 沿左上（蓝紫）到右下（粉红）取源渐变色
    tx_ = np.linspace(0.0, 1.0, lw, dtype=np.float32)
    ty_ = np.linspace(0.0, 1.0, lh, dtype=np.float32)
    gu = (0.10 + 0.78 * tx_) * color_src.shape[1]
    gv = (0.14 + 0.70 * ty_) * color_src.shape[0]
    gx, gy = np.meshgrid(gu, gv)
    grad = boost_colors(bilinear(color_src, gx, gy))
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
    item = render_item(512)
    item.save(TEXTURE_OUT)
    print("wrote", TEXTURE_OUT, item.size)

    icon = render_icon(512)
    icon.save(ICON_OUT)
    print("wrote", ICON_OUT, icon.size)


if __name__ == "__main__":
    main()
