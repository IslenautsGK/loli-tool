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
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.LiquidBlock;
import org.jspecify.annotations.NonNull;
import seele.loli.item.MiningShape;
import seele.loli.item.ToolSettings;
import seele.loli.item.UniversalToolItem;

/**
 * Breaks every block of the configured mining area around the targeted block. The area is anchored
 * at the targeted block and extends into the block, away from the face that was hit (opposite of the
 * clicked face), so blocks behind the targeted block / the player are never touched.
 * Follows the vanilla destruction sequence per block (playerWillDestroy -> removeBlock -> destroy ->
 * playerDestroy) so loot tables, enchantments (Fortune / Silk Touch), block entities, experience
 * and block-specific behaviour all work as usual. All drops are collected, optionally smelted,
 * pre-merged into full stacks and put straight into the player's inventory (overflow spawns at
 * the targeted block's position).
 */
public final class AreaMiner {
	/** Blocks within this Chebyshev distance from the centre also send break particles/sound. */
	private static final int EFFECT_RADIUS = 2;
	private static final int DEFAULT_MAX_STACK_SIZE = 64;
	private static final RecipeManager.CachedCheck<SingleRecipeInput, SmeltingRecipe> SMELTING =
			RecipeManager.createCheck(RecipeType.SMELTING);

	private AreaMiner() {
	}

	/**
	 * Returns the blocks one dig will break with the given settings, in iteration order: the
	 * configured shape anchored at the targeted block and extending into the block, away from the
	 * hit face, skipping out-of-world positions, air, fluids and (with same-block-only) blocks of
	 * other types. Shared by the actual mining and the client-side outline preview so the preview
	 * always matches what will really be mined.
	 */
	// JDT treats BlockPos.betweenClosed's Iterable<BlockPos> element as legacy (unknown nullness).
	@SuppressWarnings("null")
	public static List<@NonNull BlockPos> findBlocks(Level level, BlockPos center, ToolSettings settings, Direction hitFace) {
		var radius = settings.range();
		var shape = settings.shape();
		// Extend into the block, away from the face that was clicked (e.g. hitting the north face -> go south).
		var forward = hitFace.getOpposite();
		var dx = forward.getStepX();
		var dy = forward.getStepY();
		var dz = forward.getStepZ();
		// PLANE only mines the single layer at the targeted block; CUBE and SPHERE extend 2*radius into the block.
		var forwardExtent = shape == MiningShape.PLANE ? 0 : 2 * radius;

		// Bounding box of the mining area: 0..forwardExtent along the hit direction, +/-radius sideways/vertically.
		int minX;
		int maxX;
		int minY;
		int maxY;
		int minZ;
		int maxZ;
		if (dx != 0) {
			minX = center.getX() + Math.min(0, dx * forwardExtent);
			maxX = center.getX() + Math.max(0, dx * forwardExtent);
			minY = center.getY() - radius;
			maxY = center.getY() + radius;
			minZ = center.getZ() - radius;
			maxZ = center.getZ() + radius;
		} else if (dy != 0) {
			minX = center.getX() - radius;
			maxX = center.getX() + radius;
			minY = center.getY() + Math.min(0, dy * forwardExtent);
			maxY = center.getY() + Math.max(0, dy * forwardExtent);
			minZ = center.getZ() - radius;
			maxZ = center.getZ() + radius;
		} else {
			minX = center.getX() - radius;
			maxX = center.getX() + radius;
			minY = center.getY() - radius;
			maxY = center.getY() + radius;
			minZ = center.getZ() + Math.min(0, dz * forwardExtent);
			maxZ = center.getZ() + Math.max(0, dz * forwardExtent);
		}
		// SPHERE: sphere of radius r centred r blocks inside the hit face (inscribed in the cube).
		var sphereX = center.getX() + dx * radius;
		var sphereY = center.getY() + dy * radius;
		var sphereZ = center.getZ() + dz * radius;
		var sphereRadiusSqr = radius * radius;
		var targetBlock = level.getBlockState(center).getBlock();

		var blocks = new ArrayList<@NonNull BlockPos>();
		for (var pos : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
			if (!level.isInWorldBounds(pos)) {
				continue;
			}
			if (shape == MiningShape.SPHERE) {
				var sx = pos.getX() - sphereX;
				var sy = pos.getY() - sphereY;
				var sz = pos.getZ() - sphereZ;
				if (sx * sx + sy * sy + sz * sz > sphereRadiusSqr) {
					continue;
				}
			}
			var state = level.getBlockState(pos);
			if (state.isAir() || state.getBlock() instanceof LiquidBlock) {
				continue;
			}
			if (settings.sameBlockOnly() && state.getBlock() != targetBlock) {
				continue;
			}
			// betweenClosed reuses one mutable cursor, so keep an immutable copy.
			blocks.add(pos.immutable());
		}
		return blocks;
	}

	public static void mine(ServerPlayer player, ServerLevel level, BlockPos center, ItemStack tool, Direction hitFace) {
		var settings = ToolSettings.get(tool);
		var blocks = findBlocks(level, center, settings, hitFace);
		var drops = new ArrayList<@NonNull ItemStack>();
		DropCollector.begin(drops);
		try {
			for (var pos : blocks) {
				var state = level.getBlockState(pos);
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
		// Silk Touch keeps blocks as-is, so auto smelting only applies while Silk Touch is off.
		var finalDrops = settings.autoSmelt() && !UniversalToolItem.hasSilkTouch(tool) ? smeltDrops(level, drops) : drops;
		giveDrops(player, level, center, finalDrops);
	}

	/** Replaces every drop that has a smelting recipe with its smelted result (input count preserved). */
	private static List<@NonNull ItemStack> smeltDrops(ServerLevel level, List<@NonNull ItemStack> drops) {
		var smelted = new ArrayList<@NonNull ItemStack>(drops.size());
		for (var drop : drops) {
			if (drop.isEmpty()) {
				continue;
			}
			var input = new SingleRecipeInput(drop);
			var recipe = SMELTING.getRecipeFor(input, level);
			if (recipe.isEmpty()) {
				smelted.add(drop);
				continue;
			}
			var result = recipe.get().value().assemble(input);
			if (result.isEmpty()) {
				smelted.add(drop);
				continue;
			}
			smelted.add(result.copyWithCount(result.getCount() * drop.getCount()));
		}
		return smelted;
	}

	/**
	 * Pre-merges identical drops into full stacks, puts them straight into the player's inventory
	 * and spawns whatever does not fit at the mined block's position.
	 */
	private static void giveDrops(ServerPlayer player, ServerLevel level, BlockPos pos, List<@NonNull ItemStack> drops) {
		var merged = mergeDrops(drops);
		if (merged.isEmpty()) {
			return;
		}
		var random = level.getRandom();
		var halfHeight = EntityTypes.ITEM.getHeight() / 2.0;
		for (var stack : merged) {
			// Inventory.add shrinks the stack in place, leaving only the part that did not fit.
			player.addItem(stack);
			if (stack.isEmpty()) {
				continue;
			}
			var x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.5;
			var y = pos.getY() + 0.5 - halfHeight + (random.nextDouble() - 0.5) * 0.5;
			var z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.5;
			var itemEntity = new ItemEntity(level, x, y, z, stack);
			itemEntity.setDefaultPickUpDelay();
			level.addFreshEntity(itemEntity);
		}
	}

	/** Merges identical drops into full stacks (respecting each item's max stack size). */
	private static List<@NonNull ItemStack> mergeDrops(List<@NonNull ItemStack> drops) {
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
		return merged;
	}

	private static int maxStackSize(ItemStack stack) {
		var max = stack.get(DataComponents.MAX_STACK_SIZE);
		return max == null ? DEFAULT_MAX_STACK_SIZE : Math.max(1, max);
	}
}
