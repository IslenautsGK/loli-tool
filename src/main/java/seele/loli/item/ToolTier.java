package seele.loli.item;

import java.util.Locale;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Progression tier of the universal tool; each tier unlocks more abilities. */
public enum ToolTier {
	/** T0: single-block instant mining only, no enchantments, no passive effects. */
	BROKEN(0, 0),
	/** T1: range mining (up to 9×9), shapes, same-block-only, auto smelt and Silk Touch toggle. */
	AWAKENED(1, 4),
	/** T2: Fortune X / Looting X, one-hit kills, range kill, mob auto smelt and range up to 17×17. */
	CONQUEROR(2, ToolSettings.MAX_RANGE),
	/** T3: blessing (damage immunity, no hunger drain, flight) and night vision. */
	ASCENDED(3, ToolSettings.MAX_RANGE);

	private static final String TAG_TIER = "loli_tool_tier";

	private final int id;
	private final int maxRange;

	ToolTier(int id, int maxRange) {
		this.id = id;
		this.maxRange = maxRange;
	}

	public int id() {
		return id;
	}

	/** Maximum mining radius this tier allows (side length is 2 * maxRange + 1). */
	public int maxRange() {
		return maxRange;
	}

	/** T1+ unlock range mining, shapes, same-block-only, auto smelt and the Silk Touch toggle. */
	public boolean canConfigureMining() {
		return this != BROKEN;
	}

	/** T2+ unlock Fortune X / Looting X, one-hit kills, range kill and mob auto smelt. */
	public boolean hasCombatAbilities() {
		return this == CONQUEROR || this == ASCENDED;
	}

	/** T3 unlocks the blessing (damage immunity, no hunger drain, flight) and night vision. */
	public boolean hasBlessing() {
		return this == ASCENDED;
	}

	public Component displayName() {
		return Component.translatable("tier.loli-tool." + name().toLowerCase(Locale.ROOT));
	}

	public static ToolTier byId(int id) {
		var values = values();
		return values[Math.clamp(id, 0, values.length - 1)];
	}

	/** Reads the tier stored on the stack; stacks without a tier tag are treated as broken (T0). */
	public static ToolTier getTier(ItemStack stack) {
		var data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null) {
			return BROKEN;
		}
		return byId(data.copyTag().getIntOr(TAG_TIER, BROKEN.id));
	}

	public static void setTier(ItemStack stack, ToolTier tier) {
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(TAG_TIER, tier.id));
	}

	/** Clamps the settings to what this tier allows: locked features are forced off / reset. */
	public ToolSettings sanitize(ToolSettings settings) {
		if (this == BROKEN) {
			return ToolSettings.DEFAULT.withRange(0);
		}
		var combat = hasCombatAbilities();
		var blessing = hasBlessing();
		return new ToolSettings(
				Math.clamp(settings.range(), 0, maxRange),
				settings.shape(),
				settings.autoSmelt(),
				combat && settings.mobAutoSmelt(),
				settings.sameBlockOnly(),
				combat && settings.rangeKill(),
				combat ? settings.killLength() : ToolSettings.DEFAULT_KILL_LENGTH,
				combat ? settings.killWidth() : ToolSettings.DEFAULT_KILL_WIDTH,
				blessing && settings.nightVision(),
				blessing ? settings.gamma() : ToolSettings.DEFAULT_GAMMA).clamped();
	}

	/** The effective (tier-clamped) settings of the stack, used by every gameplay and UI path. */
	public static ToolSettings effective(ItemStack stack) {
		return getTier(stack).sanitize(ToolSettings.get(stack));
	}
}
