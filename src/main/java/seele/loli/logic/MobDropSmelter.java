package seele.loli.logic;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * While active on the current thread (during a universal tool kill with mob auto smelt enabled),
 * item stacks spawned by the dying entity are replaced with their smelted result.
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

	/** Smelts the stack when a kill is in progress with mob auto smelt enabled, otherwise returns it as-is. */
	public static ItemStack smeltIfActive(ItemStack stack) {
		var level = ACTIVE.get();
		if (level == null) {
			return stack;
		}
		return AutoSmelt.smelt(level, stack);
	}
}
