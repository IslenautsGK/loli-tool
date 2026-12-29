package seele.loli.logic;

import java.util.List;

import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * Collects block drops produced during one area-mining operation instead of spawning an
 * ItemEntity per drop, so AreaMiner can pre-merge them and spawn only a few merged stacks
 * at the mined block's position. The sink list is owned by the caller of {@link #begin(List)}.
 */
public final class DropCollector {
	private static final ThreadLocal<@Nullable List<@NonNull ItemStack>> COLLECTED = new ThreadLocal<>();

	private DropCollector() {
	}

	public static void begin(List<@NonNull ItemStack> sink) {
		COLLECTED.set(sink);
	}

	public static boolean isActive() {
		return COLLECTED.get() != null;
	}

	public static void add(ItemStack stack) {
		@Nullable List<@NonNull ItemStack> list = COLLECTED.get();
		if (list != null) {
			list.add(stack);
		}
	}

	public static void end() {
		COLLECTED.remove();
	}
}
