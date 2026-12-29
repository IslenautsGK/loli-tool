package seele.loli.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Draws the wireframe box of the area that the universal tool will mine around the targeted block
 * (a cube of side 2 * range + 1 centred on it), so the player can see how far one dig reaches.
 */
public final class AreaOutlineRenderer {
	/** Bright pink-magenta, matches the tool's palette and stands out against terrain. */
	private static final int OUTLINE_COLOR = 0xE0FF5CE6;
	private static final float LINE_WIDTH = 2.0F;

	private AreaOutlineRenderer() {
	}

	public static void submit(LevelSubmitContext context, BlockPos center, int radius) {
		Vec3 cameraPos = context.levelState().cameraRenderState.pos;
		VoxelShape box = Shapes.box(
				-radius, -radius, -radius,
				radius + 1, radius + 1, radius + 1);
		PoseStack poseStack = context.poseStack();
		poseStack.pushPose();
		poseStack.translate(center.getX() - cameraPos.x, center.getY() - cameraPos.y, center.getZ() - cameraPos.z);
		context.submitNodeCollector().submitShapeOutline(poseStack, box, RenderTypes.linesTranslucent(), OUTLINE_COLOR, LINE_WIDTH, false);
		poseStack.popPose();
	}
}
