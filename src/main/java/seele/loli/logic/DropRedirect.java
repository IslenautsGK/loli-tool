package seele.loli.logic;

import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * Thread-local marker used while the universal tool mines: block drops are re-routed
 * to the feet of the player stored here (see BlockDropRedirectMixin).
 */
public final class DropRedirect {
	private static final ThreadLocal<@Nullable ServerPlayer> TARGET = new ThreadLocal<>();

	private DropRedirect() {
	}

	public static void set(@Nullable ServerPlayer player) {
		TARGET.set(player);
	}

	public static @Nullable ServerPlayer get() {
		return TARGET.get();
	}

	public static void clear() {
		TARGET.remove();
	}
}
