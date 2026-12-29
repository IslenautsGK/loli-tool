package seele.loli.logic;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import seele.loli.item.UniversalToolItem;
import org.jspecify.annotations.Nullable;

/**
 * Breaks the targeted block plus every block in the cube of side (2 * range + 1) around it.
 * Follows the vanilla destruction sequence per block (playerWillDestroy -> removeBlock -> destroy ->
 * playerDestroy) so loot tables, enchantments (Fortune / Silk Touch), block entities, experience
 * and block-specific behaviour all work as usual. Drops are redirected to the player's feet.
 */
public final class AreaMiner {
	/** Blocks within this Chebyshev distance from the centre also send break particles/sound. */
	private static final int EFFECT_RADIUS = 2;

	private AreaMiner() {
	}

	public static void mine(ServerPlayer player, ServerLevel level, BlockPos center, ItemStack tool) {
		int radius = UniversalToolItem.getRange(tool);
		int minX = center.getX() - radius;
		int maxX = center.getX() + radius;
		int minY = center.getY() - radius;
		int maxY = center.getY() + radius;
		int minZ = center.getZ() - radius;
		int maxZ = center.getZ() + radius;

		DropRedirect.set(player);
		try {
			for (int x = minX; x <= maxX; x++) {
				for (int y = minY; y <= maxY; y++) {
					for (int z = minZ; z <= maxZ; z++) {
						BlockPos p = new BlockPos(x, y, z);
						if (!level.isInWorldBounds(p)) {
							continue;
						}
						BlockState state = level.getBlockState(p);
						if (state.isAir() || state.getBlock() instanceof LiquidBlock) {
							continue;
						}

						@Nullable BlockEntity blockEntity = state.hasBlockEntity() ? level.getBlockEntity(p) : null;
						Block block = state.getBlock();
						BlockState adjusted = block.playerWillDestroy(level, p, state, player);
						boolean removed = level.removeBlock(p, false);
						if (!removed) {
							continue;
						}
						block.destroy(level, p, adjusted);
						if (player.hasCorrectToolForDrops(adjusted)) {
							block.playerDestroy(level, player, p, adjusted, blockEntity, tool);
						}
						if (Math.abs(x - center.getX()) <= EFFECT_RADIUS
								&& Math.abs(y - center.getY()) <= EFFECT_RADIUS
								&& Math.abs(z - center.getZ()) <= EFFECT_RADIUS) {
							level.levelEvent(player, LevelEvent.PARTICLES_AND_SOUND_DESTROY_BLOCK, p, Block.getId(adjusted));
						}
					}
				}
			}
		} finally {
			DropRedirect.clear();
		}
	}
}
