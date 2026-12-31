package seele.loli.client.hud;

import java.util.Locale;
import java.util.Objects;

import net.minecraft.network.chat.Component;

/** HUD 在屏幕上的停靠角落。 */
public enum HudPosition {
	BOTTOM_LEFT,
	TOP_LEFT,
	TOP_RIGHT,
	BOTTOM_RIGHT;

	public String id() {
		return Objects.requireNonNull(name().toLowerCase(Locale.ROOT));
	}

	public Component displayName() {
		return Component.translatable("screen.loli-tool.hud_position." + id());
	}

	public boolean isLeft() {
		return switch (this) {
			case BOTTOM_LEFT, TOP_LEFT -> true;
			case TOP_RIGHT, BOTTOM_RIGHT -> false;
		};
	}

	public boolean isTop() {
		return switch (this) {
			case TOP_LEFT, TOP_RIGHT -> true;
			case BOTTOM_LEFT, BOTTOM_RIGHT -> false;
		};
	}

	public static HudPosition byId(String id) {
		for (var position : values()) {
			if (position.id().equals(id)) {
				return position;
			}
		}
		return BOTTOM_LEFT;
	}
}
