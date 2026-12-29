package seele.loli.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Draws the wireframe box of the area that the universal tool will mine: a cube of side
 * 2 * range + 1 anchored at the targeted block and extending into the block, away from the
 * face that is being hit, so the player can see exactly which blocks one dig will break.
 */
public final class AreaOutlineRenderer {
	/** Bright pink-magenta, matches the tool's palette and stands out against terrain. */
	private static final int OUTLINE_COLOR = 0xE0FF5CE6;
	private static final float LINE_WIDTH = 2.0F;

	private AreaOutlineRenderer() {
	}

	public static void submit(LevelSubmitContext context, BlockPos center, int radius, Direction hitFace) {
		Vec3 cameraPos = context.levelState().cameraRenderState.pos;
		Direction forward = hitFace.getOpposite();
		int dx = forward.getStepX();
		int dy = forward.getStepY();
		int dz = forward.getStepZ();
		double minX = dx == 0 ? -radius : Math.min(0, dx * 2 * radius);
		double maxX = dx == 0 ? radius + 1 : Math.max(0, dx * 2 * radius) + 1;
		double minY = dy == 0 ? -radius : Math.min(0, dy * 2 * radius);
		double maxY = dy == 0 ? radius + 1 : Math.max(0, dy * 2 * radius) + 1;
		double minZ = dz == 0 ? -radius : Math.min(0, dz * 2 * radius);
		double maxZ = dz == 0 ? radius + 1 : Math.max(0, dz * 2 * radius) + 1;
		VoxelShape box = Shapes.box(minX, minY, minZ, maxX, maxY, maxZ);
		PoseStack poseStack = context.poseStack();
		poseStack.pushPose();
		poseStack.translate(center.getX() - cameraPos.x, center.getY() - cameraPos.y, center.getZ() - cameraPos.z);
		context.submitNodeCollector().submitShapeOutline(poseStack, box, RenderTypes.linesTranslucent(), OUTLINE_COLOR, LINE_WIDTH, false);
		poseStack.popPose();
	}
}
