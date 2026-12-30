package seele.loli.client.render;

import java.util.List;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.BitSetDiscreteVoxelShape;
import net.minecraft.world.phys.shapes.CubeVoxelShape;
import org.jspecify.annotations.NonNull;

/**
 * 绘制氪金萝莉实际会挖掘的所有方块所组成整体的线框轮廓。
 * 方块列表直接复用挖掘时使用的 {@code AreaMiner#findBlocks}，
 * 因此预览与实际结果完全一致（包含形状、仅同类方块过滤、跳过空气与流体）。
 * 所有待挖掘方块会填入同一个离散体素形状，因而只绘制整体形状的外边缘
 * （包括球体的阶梯状边缘或零散方块形成的边缘）。
 */
public final class AreaOutlineRenderer {
	/** 亮粉洋红色，与工具配色一致，在地形中醒目易辨。 */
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
		// CubeVoxelShape 的坐标归一化到 0..1，因此按格为单位放大位姿。
		poseStack.scale(sizeX, sizeY, sizeZ);
		context.submitNodeCollector().submitShapeOutline(poseStack, outline, RenderTypes.linesTranslucent(), OUTLINE_COLOR, LINE_WIDTH, false);
		poseStack.popPose();
	}
}
