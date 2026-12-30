package seele.loli.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.Shapes;
import seele.loli.item.MiningShape;
import seele.loli.item.ToolSettings;

/**
 * Draws the wireframe outline of the area that the universal tool will mine: anchored at the
 * targeted block and extending into the block, away from the face that is being hit, so the
 * player can see exactly which blocks one dig will break.
 */
public final class AreaOutlineRenderer {
	/** Bright pink-magenta, matches the tool's palette and stands out against terrain. */
	private static final int OUTLINE_COLOR = 0xE0FF5CE6;
	private static final float LINE_WIDTH = 2.0F;
	private static final int SPHERE_SEGMENTS = 64;

	private AreaOutlineRenderer() {
	}

	public static void submit(LevelSubmitContext context, BlockPos center, ToolSettings settings, Direction hitFace) {
		var cameraPos = context.levelState().cameraRenderState.pos;
		var radius = settings.range();
		var forward = hitFace.getOpposite();
		var dx = forward.getStepX();
		var dy = forward.getStepY();
		var dz = forward.getStepZ();
		var poseStack = context.poseStack();
		poseStack.pushPose();
		poseStack.translate(center.getX() - cameraPos.x, center.getY() - cameraPos.y, center.getZ() - cameraPos.z);
		if (settings.shape() == MiningShape.SPHERE && radius > 0) {
			submitSphere(context, poseStack, radius, dx, dy, dz);
		} else {
			// PLANE only covers the single layer at the targeted block; CUBE (and SPHERE at range 0) covers 0..2r along the hit direction.
			var forwardExtent = settings.shape() == MiningShape.PLANE ? 0 : 2 * radius;
			int minX;
			int maxX;
			int minY;
			int maxY;
			int minZ;
			int maxZ;
			if (dx != 0) {
				minX = Math.min(0, dx * forwardExtent);
				maxX = Math.max(0, dx * forwardExtent) + 1;
				minY = -radius;
				maxY = radius + 1;
				minZ = -radius;
				maxZ = radius + 1;
			} else if (dy != 0) {
				minX = -radius;
				maxX = radius + 1;
				minY = Math.min(0, dy * forwardExtent);
				maxY = Math.max(0, dy * forwardExtent) + 1;
				minZ = -radius;
				maxZ = radius + 1;
			} else {
				minX = -radius;
				maxX = radius + 1;
				minY = -radius;
				maxY = radius + 1;
				minZ = Math.min(0, dz * forwardExtent);
				maxZ = Math.max(0, dz * forwardExtent) + 1;
			}
			var box = Shapes.box(minX, minY, minZ, maxX, maxY, maxZ);
			context.submitNodeCollector().submitShapeOutline(poseStack, box, RenderTypes.linesTranslucent(), OUTLINE_COLOR, LINE_WIDTH, false);
		}
		poseStack.popPose();
	}

	/** Draws three orthogonal great circles around the sphere of blocks mined by the SPHERE shape. */
	private static void submitSphere(LevelSubmitContext context, PoseStack poseStack, int radius,
			int dx, int dy, int dz) {
		var cx = 0.5F + dx * radius;
		var cy = 0.5F + dy * radius;
		var cz = 0.5F + dz * radius;
		var r = radius + 0.5F;
		context.submitNodeCollector().submitCustomGeometry(poseStack, RenderTypes.linesTranslucent(), (pose, buffer) -> {
			for (var i = 0; i < SPHERE_SEGMENTS; i++) {
				var a0 = (float) (Math.PI * 2.0 * i / SPHERE_SEGMENTS);
				var a1 = (float) (Math.PI * 2.0 * (i + 1) / SPHERE_SEGMENTS);
				var c0 = (float) Math.cos(a0);
				var s0 = (float) Math.sin(a0);
				var c1 = (float) Math.cos(a1);
				var s1 = (float) Math.sin(a1);
				// XY, XZ and YZ great circles.
				line(buffer, pose, cx + r * c0, cy + r * s0, cz, cx + r * c1, cy + r * s1, cz);
				line(buffer, pose, cx + r * c0, cy, cz + r * s0, cx + r * c1, cy, cz + r * s1);
				line(buffer, pose, cx, cy + r * c0, cz + r * s0, cx, cy + r * c1, cz + r * s1);
			}
		});
	}

	private static void line(VertexConsumer buffer, PoseStack.Pose pose,
			float x0, float y0, float z0, float x1, float y1, float z1) {
		var nx = x1 - x0;
		var ny = y1 - y0;
		var nz = z1 - z0;
		var length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
		if (length > 0.0F) {
			nx /= length;
			ny /= length;
			nz /= length;
		}
		buffer.addVertex(pose, x0, y0, z0).setColor(OUTLINE_COLOR).setNormal(pose, nx, ny, nz).setLineWidth(LINE_WIDTH);
		buffer.addVertex(pose, x1, y1, z1).setColor(OUTLINE_COLOR).setNormal(pose, nx, ny, nz).setLineWidth(LINE_WIDTH);
	}
}
