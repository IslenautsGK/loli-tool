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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.LiquidBlock;
import org.jspecify.annotations.NonNull;
import seele.loli.item.MiningShape;
import seele.loli.item.ToolSettings;
import seele.loli.item.ToolTier;
import seele.loli.item.UniversalToolItem;

/**
 * 破坏目标方块周围配置挖掘区域内的所有方块。立方体与平面区域以目标方块为锚点，沿背离所点击面（点击面的相反方向）
 * 向方块内部延伸，因此绝不会触及目标方块后方或玩家身后的方块；球体区域以目标方块为中心。
 * 每个方块都遵循原版破坏流程（playerWillDestroy -> removeBlock -> destroy -> playerDestroy），
 * 使战利品表、附魔（时运 / 精准采集）、方块实体、经验及方块特有行为均照常生效。
 * 所有掉落物会被收集、按需熔炼、预先合并为满堆叠后直接放入玩家背包（装不下的部分生成在目标方块位置）。
 */
public final class AreaMiner {
	/** 距中心切比雪夫距离不超过该值的方块也会播放破坏粒子与音效。 */
	private static final int EFFECT_RADIUS = 2;
	private static final int DEFAULT_MAX_STACK_SIZE = 64;

	private AreaMiner() {
	}

	/**
	 * 按给定设置返回一次挖掘会破坏的方块（按遍历顺序）：以目标方块为锚点
	 * （立方体与平面沿背离所点击面的方向延伸，球体以目标方块为中心），并跳过世界边界外、空气、流体，
	 * 以及开启「仅同类方块」时的其他类型方块。
	 * 实际挖掘与客户端轮廓预览共用此方法，确保预览始终与实际挖掘结果一致。
	 */
	// JDT 将 BlockPos.betweenClosed 的 Iterable<BlockPos> 元素视为 legacy（未知空值性）。
	@SuppressWarnings("null")
	public static List<@NonNull BlockPos> findBlocks(Level level, BlockPos center, ToolSettings settings, Direction hitFace) {
		var radius = settings.range();
		var shape = settings.shape();
		// 沿背离所点击面的方向向方块内部延伸（例如击中北面 -> 向南延伸）。
		var forward = hitFace.getOpposite();
		var dx = forward.getStepX();
		var dy = forward.getStepY();
		var dz = forward.getStepZ();
		// PLANE 只挖掘目标方块所在的单层；CUBE 与 SPHERE 向方块内部延伸 2*radius。
		var forwardExtent = shape == MiningShape.PLANE ? 0 : 2 * radius;

		// 挖掘区域的包围盒：CUBE 与 PLANE 沿挖掘方向 0..forwardExtent，横向与纵向 ±radius；
		// SPHERE 以目标方块为中心，三轴均为 ±radius。
		int minX;
		int maxX;
		int minY;
		int maxY;
		int minZ;
		int maxZ;
		if (shape == MiningShape.SPHERE) {
			minX = center.getX() - radius;
			maxX = center.getX() + radius;
			minY = center.getY() - radius;
			maxY = center.getY() + radius;
			minZ = center.getZ() - radius;
			maxZ = center.getZ() + radius;
		} else if (dx != 0) {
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
		// SPHERE：以目标方块为中心、半径为 r 的球体。
		var sphereRadiusSqr = radius * radius;
		var targetBlock = level.getBlockState(center).getBlock();

		var blocks = new ArrayList<@NonNull BlockPos>();
		for (var pos : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
			if (!level.isInWorldBounds(pos)) {
				continue;
			}
			if (shape == MiningShape.SPHERE) {
				var sx = pos.getX() - center.getX();
				var sy = pos.getY() - center.getY();
				var sz = pos.getZ() - center.getZ();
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
			// betweenClosed 复用同一个可变游标，因此保存不可变副本。
			blocks.add(pos.immutable());
		}
		return blocks;
	}

	public static void mine(ServerPlayer player, ServerLevel level, BlockPos center, ItemStack tool, Direction hitFace) {
		var settings = ToolTier.effective(tool);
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
		// 精准采集保留方块原样，因此仅在精准采集关闭时执行自动熔炼。
		var finalDrops = settings.autoSmelt() && !UniversalToolItem.hasSilkTouch(tool) ? smeltDrops(level, drops) : drops;
		giveDrops(player, level, center, finalDrops);
	}

	/** 将每件具有熔炼配方的掉落物替换为其熔炼产物（保留输入数量）。 */
	private static List<@NonNull ItemStack> smeltDrops(ServerLevel level, List<@NonNull ItemStack> drops) {
		var smelted = new ArrayList<@NonNull ItemStack>(drops.size());
		for (var drop : drops) {
			if (!drop.isEmpty()) {
				smelted.add(AutoSmelt.smelt(level, drop));
			}
		}
		return smelted;
	}

	/**
	 * 将相同掉落物预先合并为满堆叠，直接放入玩家背包，
	 * 装不下的部分则生成在被挖掘方块的位置。
	 */
	private static void giveDrops(ServerPlayer player, ServerLevel level, BlockPos pos, List<@NonNull ItemStack> drops) {
		var merged = mergeDrops(drops);
		if (merged.isEmpty()) {
			return;
		}
		var random = level.getRandom();
		var halfHeight = EntityTypes.ITEM.getHeight() / 2.0;
		for (var stack : merged) {
			// Inventory.add 会就地缩减堆叠，只留下装不下的部分。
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

	/** 将相同掉落物合并为满堆叠（遵循每种物品的最大堆叠数）。 */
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
