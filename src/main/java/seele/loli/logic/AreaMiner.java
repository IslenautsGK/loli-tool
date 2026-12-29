package seele.loli.logic;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import seele.loli.item.UniversalToolItem;

/**
 * Breaks the targeted block plus every block in the cube of side (2 * range + 1) that starts at
 * the targeted block and extends forward along the player's view direction (snapped to the
 * dominant axis), so blocks behind the targeted block / the player are never touched.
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

	/** Dominant axis of the entity's view direction (one of the six {@link Direction}s). */
	public static Direction viewDirection(Entity entity) {
		Vec3 view = entity.getLookAngle();
		double ax = Math.abs(view.x);
		double ay = Math.abs(view.y);
		double az = Math.abs(view.z);
		if (ay >= ax && ay >= az) {
			return view.y >= 0.0D ? Direction.UP : Direction.DOWN;
		}
		if (ax >= az) {
			return view.x >= 0.0D ? Direction.EAST : Direction.WEST;
		}
		return view.z >= 0.0D ? Direction.SOUTH : Direction.NORTH;
	}

	public static void mine(ServerPlayer player, ServerLevel level, BlockPos center, ItemStack tool) {
		int radius = UniversalToolItem.getRange(tool);
		Direction forward = viewDirection(player);
		int dx = forward.getStepX();
		int dy = forward.getStepY();
		int dz = forward.getStepZ();
		// The cube is anchored at the targeted block: it extends 2*radius blocks forward along the view
		// direction and +/-radius blocks sideways/vertically, so nothing behind the target is mined.
		int minX = center.getX() + (dx == 0 ? -radius : Math.min(0, dx * 2 * radius));
		int maxX = center.getX() + (dx == 0 ? radius : Math.max(0, dx * 2 * radius));
		int minY = center.getY() + (dy == 0 ? -radius : Math.min(0, dy * 2 * radius));
		int maxY = center.getY() + (dy == 0 ? radius : Math.max(0, dy * 2 * radius));
		int minZ = center.getZ() + (dz == 0 ? -radius : Math.min(0, dz * 2 * radius));
		int maxZ = center.getZ() + (dz == 0 ? radius : Math.max(0, dz * 2 * radius));

		List<@NonNull ItemStack> drops = new ArrayList<>();
		DropCollector.begin(drops);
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
			DropCollector.end();
		}
		spawnMergedDrops(level, center, drops);
	}

	/** Pre-merges identical drops into full stacks, then spawns them at the mined block's position. */
	private static void spawnMergedDrops(ServerLevel level, BlockPos pos, List<@NonNull ItemStack> drops) {
		if (drops.isEmpty()) {
			return;
		}
		List<@NonNull ItemStack> merged = new ArrayList<>();
		for (ItemStack drop : drops) {
			if (drop.isEmpty()) {
				continue;
			}
			int remaining = drop.getCount();
			for (ItemStack existing : merged) {
				if (remaining <= 0) {
					break;
				}
				if (!ItemStack.isSameItemSameComponents(existing, drop)) {
					continue;
				}
				int space = maxStackSize(existing) - existing.getCount();
				if (space <= 0) {
					continue;
				}
				int moved = Math.min(space, remaining);
				existing.grow(moved);
				remaining -= moved;
			}
			int max = maxStackSize(drop);
			while (remaining > 0) {
				int take = Math.min(max, remaining);
				merged.add(drop.copyWithCount(take));
				remaining -= take;
			}
		}

		RandomSource random = level.getRandom();
		double halfHeight = EntityTypes.ITEM.getHeight() / 2.0;
		for (ItemStack stack : merged) {
			double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.5;
			double y = pos.getY() + 0.5 - halfHeight + (random.nextDouble() - 0.5) * 0.5;
			double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.5;
			ItemEntity itemEntity = new ItemEntity(level, x, y, z, stack);
			itemEntity.setDefaultPickUpDelay();
			level.addFreshEntity(itemEntity);
		}
	}

	private static int maxStackSize(ItemStack stack) {
		@Nullable Integer max = stack.get(DataComponents.MAX_STACK_SIZE);
		return max == null ? DEFAULT_MAX_STACK_SIZE : Math.max(1, max);
	}
}
