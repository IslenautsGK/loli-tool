package seele.loli.item;

import java.util.Locale;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** 氪金萝莉的递进阶段；每个阶段解锁更多能力。 */
public enum ToolTier {
	/** T0：仅支持单方块瞬间挖掘，无附魔、无被动效果。 */
	BROKEN(0, 0),
	/** T1：范围挖掘（最大 9×9）、挖掘形状、仅同类方块、自动熔炼与精准采集开关。 */
	AWAKENED(1, 4),
	/** T2：时运 X / 抢夺 X、一击必杀、范围击杀、击杀自动熔炼与最大 17×17 范围。 */
	CONQUEROR(2, ToolSettings.MAX_RANGE),
	/** T3：祝福（绝对防御：免疫伤害与死亡、不掉饥饿值、飞行）与夜视。 */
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

	/** 该阶段允许的最大挖掘半径（边长为 2 * maxRange + 1）。 */
	public int maxRange() {
		return maxRange;
	}

	/** T1 起解锁范围挖掘、挖掘形状、仅同类方块、自动熔炼与精准采集开关。 */
	public boolean canConfigureMining() {
		return this != BROKEN;
	}

	/** T2 起解锁时运 X / 抢夺 X、一击必杀、范围击杀与击杀自动熔炼。 */
	public boolean hasCombatAbilities() {
		return this == CONQUEROR || this == ASCENDED;
	}

	/** T3 解锁祝福（绝对防御：免疫伤害与死亡、不掉饥饿值、飞行）与夜视。 */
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

	/** 读取物品堆上保存的阶段；没有阶段标签的物品堆视为残损（T0）。 */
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

	/** 将配置限幅到该阶段允许的范围：未解锁的功能会被强制关闭 / 重置。 */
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

	/** 物品堆的实际生效配置（已按阶段限幅），供所有玩法与界面路径使用。 */
	public static ToolSettings effective(ItemStack stack) {
		return getTier(stack).sanitize(ToolSettings.get(stack));
	}
}
