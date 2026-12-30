package seele.loli.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * Per-stack configuration of the universal tool, stored in the stack's CUSTOM_DATA component so
 * it travels with the item and syncs to the client automatically.
 */
public record ToolSettings(
		int range,
		MiningShape shape,
		boolean autoSmelt,
		boolean mobAutoSmelt,
		boolean sameBlockOnly,
		boolean rangeKill,
		int killLength,
		int killWidth,
		boolean nightVision,
		float gamma) {
	public static final int MIN_RANGE = 0;
	public static final int MAX_RANGE = 8;
	public static final int DEFAULT_RANGE = 1;
	public static final int MIN_KILL_LENGTH = 1;
	public static final int MAX_KILL_LENGTH = 32;
	public static final int DEFAULT_KILL_LENGTH = 10;
	public static final int MIN_KILL_WIDTH = 1;
	public static final int MAX_KILL_WIDTH = 16;
	public static final int DEFAULT_KILL_WIDTH = 4;
	public static final float MIN_GAMMA = 0.5F;
	public static final float MAX_GAMMA = 15.0F;
	public static final float DEFAULT_GAMMA = 15.0F;

	public static final ToolSettings DEFAULT = new ToolSettings(DEFAULT_RANGE, MiningShape.CUBE, false, false, false, false,
			DEFAULT_KILL_LENGTH, DEFAULT_KILL_WIDTH, false, DEFAULT_GAMMA);

	private static final String TAG_RANGE = "loli_tool_range";
	private static final String TAG_SHAPE = "loli_tool_shape";
	private static final String TAG_AUTO_SMELT = "loli_tool_auto_smelt";
	private static final String TAG_MOB_AUTO_SMELT = "loli_tool_mob_auto_smelt";
	private static final String TAG_SAME_BLOCK = "loli_tool_same_block";
	private static final String TAG_RANGE_KILL = "loli_tool_range_kill";
	private static final String TAG_KILL_LENGTH = "loli_tool_kill_length";
	private static final String TAG_KILL_WIDTH = "loli_tool_kill_width";
	private static final String TAG_NIGHT_VISION = "loli_tool_night_vision";
	private static final String TAG_GAMMA = "loli_tool_gamma";

	/** Side length (2 * range + 1) of the mining area. */
	public int side() {
		return range * 2 + 1;
	}

	public ToolSettings clamped() {
		return new ToolSettings(
				Math.clamp(range, MIN_RANGE, MAX_RANGE),
				shape,
				autoSmelt,
				mobAutoSmelt,
				sameBlockOnly,
				rangeKill,
				Math.clamp(killLength, MIN_KILL_LENGTH, MAX_KILL_LENGTH),
				Math.clamp(killWidth, MIN_KILL_WIDTH, MAX_KILL_WIDTH),
				nightVision,
				Math.clamp(gamma, MIN_GAMMA, MAX_GAMMA));
	}

	public ToolSettings withRange(int value) {
		return new ToolSettings(value, shape, autoSmelt, mobAutoSmelt, sameBlockOnly, rangeKill, killLength, killWidth, nightVision, gamma).clamped();
	}

	public ToolSettings withShape(MiningShape value) {
		return new ToolSettings(range, value, autoSmelt, mobAutoSmelt, sameBlockOnly, rangeKill, killLength, killWidth, nightVision, gamma).clamped();
	}

	public ToolSettings withAutoSmelt(boolean value) {
		return new ToolSettings(range, shape, value, mobAutoSmelt, sameBlockOnly, rangeKill, killLength, killWidth, nightVision, gamma).clamped();
	}

	public ToolSettings withMobAutoSmelt(boolean value) {
		return new ToolSettings(range, shape, autoSmelt, value, sameBlockOnly, rangeKill, killLength, killWidth, nightVision, gamma).clamped();
	}

	public ToolSettings withSameBlockOnly(boolean value) {
		return new ToolSettings(range, shape, autoSmelt, mobAutoSmelt, value, rangeKill, killLength, killWidth, nightVision, gamma).clamped();
	}

	public ToolSettings withRangeKill(boolean value) {
		return new ToolSettings(range, shape, autoSmelt, mobAutoSmelt, sameBlockOnly, value, killLength, killWidth, nightVision, gamma).clamped();
	}

	public ToolSettings withKillLength(int value) {
		return new ToolSettings(range, shape, autoSmelt, mobAutoSmelt, sameBlockOnly, rangeKill, value, killWidth, nightVision, gamma).clamped();
	}

	public ToolSettings withKillWidth(int value) {
		return new ToolSettings(range, shape, autoSmelt, mobAutoSmelt, sameBlockOnly, rangeKill, killLength, value, nightVision, gamma).clamped();
	}

	public ToolSettings withNightVision(boolean value) {
		return new ToolSettings(range, shape, autoSmelt, mobAutoSmelt, sameBlockOnly, rangeKill, killLength, killWidth, value, gamma).clamped();
	}

	public ToolSettings withGamma(float value) {
		return new ToolSettings(range, shape, autoSmelt, mobAutoSmelt, sameBlockOnly, rangeKill, killLength, killWidth, nightVision, value).clamped();
	}

	/** Reads the settings stored on the stack, falling back to defaults for missing tags. */
	public static ToolSettings get(ItemStack stack) {
		var data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null) {
			return DEFAULT;
		}
		var tag = data.copyTag();
		return new ToolSettings(
				tag.getIntOr(TAG_RANGE, DEFAULT_RANGE),
				MiningShape.byId(tag.getIntOr(TAG_SHAPE, MiningShape.CUBE.ordinal())),
				tag.getBooleanOr(TAG_AUTO_SMELT, false),
				tag.getBooleanOr(TAG_MOB_AUTO_SMELT, false),
				tag.getBooleanOr(TAG_SAME_BLOCK, false),
				tag.getBooleanOr(TAG_RANGE_KILL, false),
				tag.getIntOr(TAG_KILL_LENGTH, DEFAULT_KILL_LENGTH),
				tag.getIntOr(TAG_KILL_WIDTH, DEFAULT_KILL_WIDTH),
				tag.getBooleanOr(TAG_NIGHT_VISION, false),
				tag.getFloatOr(TAG_GAMMA, DEFAULT_GAMMA)).clamped();
	}

	/** Writes the clamped settings to the stack's CUSTOM_DATA component. */
	public static void set(ItemStack stack, ToolSettings settings) {
		var clamped = settings.clamped();
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
			tag.putInt(TAG_RANGE, clamped.range());
			tag.putInt(TAG_SHAPE, clamped.shape().ordinal());
			tag.putBoolean(TAG_AUTO_SMELT, clamped.autoSmelt());
			tag.putBoolean(TAG_MOB_AUTO_SMELT, clamped.mobAutoSmelt());
			tag.putBoolean(TAG_SAME_BLOCK, clamped.sameBlockOnly());
			tag.putBoolean(TAG_RANGE_KILL, clamped.rangeKill());
			tag.putInt(TAG_KILL_LENGTH, clamped.killLength());
			tag.putInt(TAG_KILL_WIDTH, clamped.killWidth());
			tag.putBoolean(TAG_NIGHT_VISION, clamped.nightVision());
			tag.putFloat(TAG_GAMMA, clamped.gamma());
		});
	}
}
