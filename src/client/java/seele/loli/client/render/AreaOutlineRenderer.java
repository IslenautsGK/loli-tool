package seele.loli.client.render;

import java.util.List;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.shapes.Shapes;
import org.jspecify.annotations.NonNull;

/**
 * Draws the wireframe outline of every block that the universal tool will actually mine. The block
 * list comes from the same {@code AreaMiner#findBlocks} used for mining, so the preview matches the
 * real result exactly (shape, same-block-only filter, air/fluid skipping included).
 */
public final class AreaOutlineRenderer {
	/** Bright pink-magenta, matches the tool's palette and stands out against terrain. */
	private static final int OUTLINE_COLOR = 0xE0FF5CE6;
	private static final float LINE_WIDTH = 2.0F;

	private AreaOutlineRenderer() {
	}

	public static void submit(LevelSubmitContext context, Level level, List<@NonNull BlockPos> blocks, BlockPos center) {
		if (blocks.isEmpty()) {
			return;
		}
		var cameraPos = context.levelState().cameraRenderState.pos;
		var poseStack = context.poseStack();
		var collector = context.submitNodeCollector();
		poseStack.pushPose();
		poseStack.translate(center.getX() - cameraPos.x, center.getY() - cameraPos.y, center.getZ() - cameraPos.z);
		for (var pos : blocks) {
			var state = level.getBlockState(pos);
			var shape = state.getShape(level, pos);
			if (shape.isEmpty()) {
				shape = Shapes.block();
			}
			poseStack.pushPose();
			poseStack.translate(pos.getX() - center.getX(), pos.getY() - center.getY(), pos.getZ() - center.getZ());
			collector.submitShapeOutline(poseStack, shape, RenderTypes.linesTranslucent(), OUTLINE_COLOR, LINE_WIDTH, false);
			poseStack.popPose();
		}
		poseStack.popPose();
	}
}
