package seele.loli.logic;

import java.util.List;

import net.minecraft.world.item.ItemStack;

/**
 * 收集一次范围挖掘过程中产生的方块掉落物，而不是为每份掉落物各生成一个 ItemEntity，
 * 以便 AreaMiner 预先合并后只在被挖掘方块的位置生成少量合并后的堆叠。
 * 收集目标列表由 {@link #begin(List)} 的调用方持有。
 */
public final class DropCollector {
	private static final ThreadLocal<List<ItemStack>> COLLECTED = new ThreadLocal<>();

	private DropCollector() {
	}

	public static void begin(List<ItemStack> sink) {
		COLLECTED.set(sink);
	}

	public static boolean isActive() {
		return COLLECTED.get() != null;
	}

	public static void add(ItemStack stack) {
		var list = COLLECTED.get();
		if (list != null) {
			list.add(stack);
		}
	}

	public static void end() {
		COLLECTED.remove();
	}
}
