package seele.loli.client.render;

import java.util.List;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.BitSetDiscreteVoxelShape;
import net.minecraft.world.phys.shapes.CubeVoxelShape;
import org.jspecify.annotations.NonNull;

/**
 * Draws the wireframe outline of the overall shape formed by every block that the universal tool
 * will actually mine. The block list comes from the same {@code AreaMiner#findBlocks} used for
 * mining, so the preview matches the real result exactly (shape, same-block-only filter, air/fluid
 * skipping included). All mined blocks are filled into one discrete voxel shape, so only the outer
 * edges of the whole shape are drawn (including stair-stepped edges of spheres or scattered blocks).
 */
public final class AreaOutlineRenderer {
	/** Bright pink-magenta, matches the tool's palette and stands out against terrain. */
	private static final int OUTLINE_COLOR = 0xE0FF5CE6;
	private static final float LINE_WIDTH = 2.0F;

	private AreaOutlineRenderer() {
	}

	public static void submit(LevelSubmitContext context, List<@NonNull BlockPos> blocks) {
		if (blocks.isEmpty()) {
			return;
		}
		var minX = Integer.MAX_VALUE;
		var minY = Integer.MAX_VALUE;
		var minZ = Integer.MAX_VALUE;
		var maxX = Integer.MIN_VALUE;
		var maxY = Integer.MIN_VALUE;
		var maxZ = Integer.MIN_VALUE;
		for (var pos : blocks) {
			minX = Math.min(minX, pos.getX());
			minY = Math.min(minY, pos.getY());
			minZ = Math.min(minZ, pos.getZ());
			maxX = Math.max(maxX, pos.getX());
			maxY = Math.max(maxY, pos.getY());
			maxZ = Math.max(maxZ, pos.getZ());
		}
		var sizeX = maxX - minX + 1;
		var sizeY = maxY - minY + 1;
		var sizeZ = maxZ - minZ + 1;
		var shape = new BitSetDiscreteVoxelShape(sizeX, sizeY, sizeZ);
		for (var pos : blocks) {
			shape.fill(pos.getX() - minX, pos.getY() - minY, pos.getZ() - minZ);
		}
		var outline = new CubeVoxelShape(shape);

		var cameraPos = context.levelState().cameraRenderState.pos;
		var poseStack = context.poseStack();
		poseStack.pushPose();
		poseStack.translate(minX - cameraPos.x, minY - cameraPos.y, minZ - cameraPos.z);
		// CubeVoxelShape coordinates are normalized to 0..1, so scale the grid up to block units.
		poseStack.scale(sizeX, sizeY, sizeZ);
		context.submitNodeCollector().submitShapeOutline(poseStack, outline, RenderTypes.linesTranslucent(), OUTLINE_COLOR, LINE_WIDTH, false);
		poseStack.popPose();
	}
}
