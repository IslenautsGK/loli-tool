package seele.loli.logic;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.LiquidBlock;
import org.jspecify.annotations.NonNull;
import seele.loli.item.UniversalToolItem;

/**
 * Breaks the targeted block plus every block in the cube of side (2 * range + 1) that starts at
 * the targeted block and extends into the block, away from the face that was hit (opposite of the
 * clicked face), so blocks behind the targeted block / the player are never touched.
 * Follows the vanilla destruction sequence per block (playerWillDestroy -> removeBlock -> destroy ->
 * playerDestroy) so loot tables, enchantments (Fortune / Silk Touch), block entities, experience
 * and block-specific behaviour all work as usual. All drops are collected, pre-merged into full
 * stacks and spawned at the targeted block's position.
 */
public final class AreaMiner {
	/** Blocks within this Chebyshev distance from the centre also send break particles/sound. */
	private static final int EFFECT_RADIUS = 2;
	private static final int DEFAULT_MAX_STACK_SIZE = 64;

	private AreaMiner() {
	}

	// JDT treats the element type of BlockPos.betweenClosed's legacy Iterable as unknown nullness.
	@SuppressWarnings("null")
	public static void mine(ServerPlayer player, ServerLevel level, BlockPos center, ItemStack tool, Direction hitFace) {
		var radius = UniversalToolItem.getRange(tool);
		// Extend into the block, away from the face that was clicked (e.g. hitting the north face -> go south).
		var forward = hitFace.getOpposite();
		var dx = forward.getStepX();
		var dy = forward.getStepY();
		var dz = forward.getStepZ();
		// The cube is anchored at the targeted block: it extends 2*radius blocks into the block along the
		// hit-face normal and +/-radius blocks sideways/vertically, so nothing behind the target is mined.
		var minX = center.getX() + (dx == 0 ? -radius : Math.min(0, dx * 2 * radius));
		var maxX = center.getX() + (dx == 0 ? radius : Math.max(0, dx * 2 * radius));
		var minY = center.getY() + (dy == 0 ? -radius : Math.min(0, dy * 2 * radius));
		var maxY = center.getY() + (dy == 0 ? radius : Math.max(0, dy * 2 * radius));
		var minZ = center.getZ() + (dz == 0 ? -radius : Math.min(0, dz * 2 * radius));
		var maxZ = center.getZ() + (dz == 0 ? radius : Math.max(0, dz * 2 * radius));

		var min = new BlockPos(minX, minY, minZ);
		var max = new BlockPos(maxX, maxY, maxZ);

		var drops = new ArrayList<@NonNull ItemStack>();
		DropCollector.begin(drops);
		try {
			for (var pos : BlockPos.betweenClosed(min, max)) {
				if (!level.isInWorldBounds(pos)) {
					continue;
				}
				var state = level.getBlockState(pos);
				if (state.isAir() || state.getBlock() instanceof LiquidBlock) {
					continue;
				}

				var blockEntity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
				var block = state.getBlock();
				var adjusted = block.playerWillDestroy(level, pos, state, player);
				var removed = level.removeBlock(pos, false);
				if (!removed) {
					continue;
				}
				block.destroy(level, pos, adjusted);
				if (player.hasCorrectToolForDrops(adjusted)) {
					block.playerDestroy(level, player, pos, adjusted, blockEntity, tool);
				}
				if (Math.abs(pos.getX() - center.getX()) <= EFFECT_RADIUS
						&& Math.abs(pos.getY() - center.getY()) <= EFFECT_RADIUS
						&& Math.abs(pos.getZ() - center.getZ()) <= EFFECT_RADIUS) {
					level.levelEvent(player, LevelEvent.PARTICLES_AND_SOUND_DESTROY_BLOCK, pos, Block.getId(adjusted));
				}
			}
		} finally {
			DropCollector.end();
		}
		spawnMergedDrops(level, center, drops);
	}

	/** Pre-merges identical drops into full stacks, then spawns them at the mined block's position. */
	private static void spawnMergedDrops(ServerLevel level, BlockPos pos, List<@NonNull ItemStack> drops) {
		if (drops.isEmpty()) {
			return;
		}
		var merged = new ArrayList<@NonNull ItemStack>();
		for (var drop : drops) {
			if (drop.isEmpty()) {
				continue;
			}
			var remaining = drop.getCount();
			for (var existing : merged) {
				if (remaining <= 0) {
					break;
				}
				if (!ItemStack.isSameItemSameComponents(existing, drop)) {
					continue;
				}
				var space = maxStackSize(existing) - existing.getCount();
				if (space <= 0) {
					continue;
				}
				var moved = Math.min(space, remaining);
				existing.grow(moved);
				remaining -= moved;
			}
			var max = maxStackSize(drop);
			while (remaining > 0) {
				var take = Math.min(max, remaining);
				merged.add(drop.copyWithCount(take));
				remaining -= take;
			}
		}

		var random = level.getRandom();
		var halfHeight = EntityTypes.ITEM.getHeight() / 2.0;
		for (var stack : merged) {
			var x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.5;
			var y = pos.getY() + 0.5 - halfHeight + (random.nextDouble() - 0.5) * 0.5;
			var z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.5;
			var itemEntity = new ItemEntity(level, x, y, z, stack);
			itemEntity.setDefaultPickUpDelay();
			level.addFreshEntity(itemEntity);
		}
	}

	private static int maxStackSize(ItemStack stack) {
		var max = stack.get(DataComponents.MAX_STACK_SIZE);
		return max == null ? DEFAULT_MAX_STACK_SIZE : Math.max(1, max);
	}
}
