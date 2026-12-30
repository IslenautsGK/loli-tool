package seele.loli.logic;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * 在当前线程处于激活状态时（即使用万能工具开启击杀自动熔炼击杀生物期间），
 * 死亡生物掉落的物品堆会被替换为其熔炼产物。
 */
public final class MobDropSmelter {
	private static final ThreadLocal<@Nullable ServerLevel> ACTIVE = new ThreadLocal<>();

	private MobDropSmelter() {
	}

	public static void begin(ServerLevel level) {
		ACTIVE.set(level);
	}

	public static void end() {
		ACTIVE.remove();
	}

	/** 在开启击杀自动熔炼的击杀过程中熔炼该物品堆，否则原样返回。 */
	public static ItemStack smeltIfActive(ItemStack stack) {
		var level = ACTIVE.get();
		if (level == null) {
			return stack;
		}
		return AutoSmelt.smelt(level, stack);
	}
}
