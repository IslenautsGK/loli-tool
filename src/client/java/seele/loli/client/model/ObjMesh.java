package seele.loli.client.model;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * 从 Blender 导出的 OBJ 网格（已转换到物品模型坐标空间并把三角形/多边形拆成四边形）。
 * 物品模型统一使用 {@code [0, 1]} 立方体坐标，由 {@code ItemTransform} 平移到以原点为中心。
 */
public record ObjMesh(List<@NonNull Face> faces) {
	/** 模型在物品栏中占据的边长，与原先 2D 图标的有效内容比例（约 0.9）保持一致。 */
	private static final float TARGET_EXTENT = 0.90F;

	// JDT 将 String.split 的 legacy 数组元素与 List.copyOf 的 legacy 泛型返回值视为未知空值性；
	// 本方法内声明的数组与集合均已显式标注 @NonNull。
	@SuppressWarnings("null")
	public static ObjMesh parse(Reader reader) throws IOException {
		var positions = new ArrayList<float[]>();
		var uvs = new ArrayList<float[]>();
		var rawFaces = new ArrayList<int[][]>();
		var buffered = new BufferedReader(reader);
		String line;
		while ((line = buffered.readLine()) != null) {
			int hash = line.indexOf('#');
			if (hash >= 0) {
				line = line.substring(0, hash);
			}
			line = line.trim();
			if (line.isEmpty()) {
				continue;
			}
			String[] parts = line.split("\\s+");
			switch (parts[0]) {
				case "v" -> {
					require(parts, 4, line);
					positions.add(new float[]{
							Float.parseFloat(parts[1]),
							Float.parseFloat(parts[2]),
							Float.parseFloat(parts[3])
					});
				}
				case "vt" -> {
					require(parts, 3, line);
					uvs.add(new float[]{
							Float.parseFloat(parts[1]),
							Float.parseFloat(parts[2])
					});
				}
				case "f" -> {
					require(parts, 4, line);
					int[][] corners = new int[parts.length - 1][2];
					for (int i = 1; i < parts.length; i++) {
						String[] fields = parts[i].split("/", -1);
						int vertex = resolveIndex(fields[0], positions.size(), line);
						int uv = fields.length >= 2 && !fields[1].isEmpty()
								? resolveIndex(fields[1], uvs.size(), line)
								: -1;
						corners[i - 1][0] = vertex;
						corners[i - 1][1] = uv;
					}
					rawFaces.add(corners);
				}
				default -> {
					// 忽略 vn、mtllib、usemtl、o、s 等对烘焙无用的行。
				}
			}
		}

		if (positions.isEmpty()) {
			throw new IOException("OBJ model contains no vertices");
		}

		float minX = Float.POSITIVE_INFINITY;
		float minY = Float.POSITIVE_INFINITY;
		float minZ = Float.POSITIVE_INFINITY;
		float maxX = Float.NEGATIVE_INFINITY;
		float maxY = Float.NEGATIVE_INFINITY;
		float maxZ = Float.NEGATIVE_INFINITY;
		for (float[] position : positions) {
			minX = Math.min(minX, position[0]);
			maxX = Math.max(maxX, position[0]);
			minY = Math.min(minY, position[1]);
			maxY = Math.max(maxY, position[1]);
			minZ = Math.min(minZ, position[2]);
			maxZ = Math.max(maxZ, position[2]);
		}

		float centerX = (minX + maxX) * 0.5F;
		float centerY = (minY + maxY) * 0.5F;
		float centerZ = (minZ + maxZ) * 0.5F;
		float horizontalSpan = Math.max(maxX - minX, maxZ - minZ);
		float scale = horizontalSpan > 0.0F ? TARGET_EXTENT / horizontalSpan : 1.0F;

		// OBJ 的顶面在 +Y 方向、模型平铺在 XZ 平面。绕 X 轴旋转 90° 立起后：
		// 模型 X = OBJ X，模型 Y = -OBJ Z（屏幕向上），模型 Z = OBJ Y（朝向观察者）。
		var faces = new ArrayList<@NonNull Face>(rawFaces.size());
		for (int[][] corners : rawFaces) {
			@NonNull Vertex[] transformed = new Vertex[corners.length];
			for (int i = 0; i < corners.length; i++) {
				float[] position = positions.get(corners[i][0]);
				float u = 0.0F;
				float v = 0.0F;
				if (corners[i][1] >= 0) {
					float[] uv = uvs.get(corners[i][1]);
					u = uv[0];
					v = uv[1];
				}
				transformed[i] = new Vertex(
						0.5F + (position[0] - centerX) * scale,
						0.5F - (position[2] - centerZ) * scale,
						0.5F + (position[1] - centerY) * scale,
						u,
						v);
			}

			if (transformed.length == 4) {
				// 四边形直接保持原顺序，避免重复生成半个面。
				Direction direction = computeDirection(transformed[0], transformed[1], transformed[2]);
				if (direction != null) {
					faces.add(new Face(transformed[0], transformed[1], transformed[2], transformed[3], direction));
				}
			} else {
				// 三角形与多边形按扇形三角化，再补一个退化顶点组成四边形。
				for (int i = 1; i < transformed.length - 1; i++) {
					Vertex a = transformed[0];
					Vertex b = transformed[i];
					Vertex c = transformed[i + 1];
					Direction direction = computeDirection(a, b, c);
					if (direction == null) {
						continue;
					}
					faces.add(new Face(a, b, c, c, direction));
				}
			}
		}

		return new ObjMesh(List.copyOf(faces));
	}

	private static void require(String[] parts, int count, String line) throws IOException {
		if (parts.length < count) {
			throw new IOException("Malformed OBJ line: " + line);
		}
	}

	private static int resolveIndex(String field, int size, String line) throws IOException {
		int raw = Integer.parseInt(field);
		int index = raw < 0 ? size + raw : raw - 1;
		if (index < 0 || index >= size) {
			throw new IOException("OBJ index out of range in line: " + line);
		}
		return index;
	}

	private static @Nullable Direction computeDirection(Vertex a, Vertex b, Vertex c) {
		float ux = b.x() - a.x();
		float uy = b.y() - a.y();
		float uz = b.z() - a.z();
		float vx = c.x() - a.x();
		float vy = c.y() - a.y();
		float vz = c.z() - a.z();
		float nx = uy * vz - uz * vy;
		float ny = uz * vx - ux * vz;
		float nz = ux * vy - uy * vx;
		float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
		if (length < 1.0E-7F) {
			return null;
		}
		nx /= length;
		ny /= length;
		nz /= length;

		@Nullable Direction best = null;
		float bestDot = 0.0F;
		for (Direction candidate : Direction.values()) {
			float dot = nx * candidate.getStepX() + ny * candidate.getStepY() + nz * candidate.getStepZ();
			if (dot > bestDot) {
				bestDot = dot;
				best = candidate;
			}
		}
		return best != null ? best : Direction.SOUTH;
	}

	/**
	 * 使用已解析出的物品贴图精灵烘焙出 Minecraft 可直接提交的四边形。
	 * 所有面都用镂空（cutout）渲染类型，避免半透明排序问题。
	 */
	// JDT 将 List.copyOf 的 legacy 泛型返回值视为未知空值性；此处每个四边形均非空。
	@SuppressWarnings("null")
	public List<@NonNull BakedQuad> bake(Material.Baked material, ModelBaker.Interner interner) {
		TextureAtlasSprite sprite = material.sprite();
		BakedQuad.MaterialInfo materialInfo = interner.materialInfo(
				BakedQuad.MaterialInfo.of(material, com.mojang.blaze3d.platform.Transparency.TRANSPARENT, -1, null, 0));
		var quads = new ArrayList<@NonNull BakedQuad>(faces.size());
		for (Face face : faces) {
			quads.add(new BakedQuad(
					position(interner, face.a()),
					position(interner, face.b()),
					position(interner, face.c()),
					position(interner, face.d()),
					packedUv(sprite, face.a()),
					packedUv(sprite, face.b()),
					packedUv(sprite, face.c()),
					packedUv(sprite, face.d()),
					face.direction(),
					materialInfo));
		}
		return List.copyOf(quads);
	}

	private static Vector3fc position(ModelBaker.Interner interner, Vertex vertex) {
		return interner.vector(new Vector3f(vertex.x(), vertex.y(), vertex.z()));
	}

	private static long packedUv(TextureAtlasSprite sprite, Vertex vertex) {
		float u = Math.clamp(vertex.u(), 0.0F, 1.0F);
		// OBJ 的 V 轴向上（0 在底部），Minecraft 贴图坐标的 V 轴向下（0 在顶部）。
		float v = 1.0F - Math.clamp(vertex.v(), 0.0F, 1.0F);
		return UVPair.pack(sprite.getU(u), sprite.getV(v));
	}

	public record Vertex(float x, float y, float z, float u, float v) {
	}

	public record Face(Vertex a, Vertex b, Vertex c, Vertex d, Direction direction) {
	}
}
