package seele.loli.client.screen;

import java.util.List;
import java.util.Locale;
import java.util.function.DoubleConsumer;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractCycleButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
import seele.loli.client.hud.HudConfig;
import seele.loli.client.hud.HudPosition;
import seele.loli.item.MiningShape;
import seele.loli.item.ToolSettings;
import seele.loli.item.ToolTier;
import seele.loli.network.UpdateConfigPayload;

/**
 * 氪金萝莉的游戏内配置界面（手持工具时按 G 打开）。
 * 当前工具阶段尚未解锁的控件会显示但处于禁用状态。
 */
public class ToolConfigScreen extends Screen {
	private static final int COLUMN_WIDTH = 150;
	private static final int COLUMN_GAP = 10;
	private static final int ROW_HEIGHT = 22;
	private static final int TOP = 40;
	private static final int WIDGET_HEIGHT = 20;

	private final ToolTier tier;
	private ToolSettings settings;
	private boolean silkTouch;
	private @Nullable ValueSlider killLengthSlider;
	private @Nullable ValueSlider killWidthSlider;
	private @Nullable ValueSlider gammaSlider;

	public ToolConfigScreen(ToolTier tier, ToolSettings settings, boolean silkTouch) {
		super(Component.translatable("screen.loli-tool.config"));
		this.tier = tier;
		this.settings = settings;
		this.silkTouch = silkTouch;
	}

	// JDT 将 Minecraft 的 legacy 泛型类型参数（CycleButton 的值、Function 方法引用、
	// 通配符 Builder 返回值）视为未知空值性；此处传入的每个值均非空。
	@Override
	@SuppressWarnings("null")
	protected void init() {
		super.init();
		var mining = this.tier.canConfigureMining();
		var combat = this.tier.hasCombatAbilities();
		var blessing = this.tier.hasBlessing();
		var maxRange = Math.max(1, this.tier.maxRange());
		var leftX = (this.width - (COLUMN_WIDTH * 2 + COLUMN_GAP)) / 2;
		var rightX = leftX + COLUMN_WIDTH + COLUMN_GAP;
		var leftRow = 0;
		var rightRow = 0;

		// 左栏：挖掘相关设置。
		var rangeSlider = new ValueSlider(leftX, rowY(leftRow++), COLUMN_WIDTH, WIDGET_HEIGHT,
				0, maxRange, Math.min(this.settings.range(), maxRange),
				ToolConfigScreen::rangeLabel,
				value -> this.apply(this.settings.withRange(round(value))));
		rangeSlider.active = mining;
		this.addRenderableWidget(rangeSlider);

		var shapeButton = CycleButton.<MiningShape>builder(MiningShape::displayName, this.settings.shape())
				.withValues(List.of(MiningShape.values()))
				.create(leftX, rowY(leftRow++), COLUMN_WIDTH, WIDGET_HEIGHT, Component.translatable("screen.loli-tool.shape"),
						(AbstractCycleButton<MiningShape> _, MiningShape value) -> this.apply(this.settings.withShape(value)));
		shapeButton.active = mining;
		this.addRenderableWidget(shapeButton);

		var silkButton = CycleButton.onOffBuilder(this.silkTouch)
				.create(leftX, rowY(leftRow++), COLUMN_WIDTH, WIDGET_HEIGHT, Component.translatable("screen.loli-tool.silk"),
						(AbstractCycleButton<Boolean> _, Boolean value) -> this.setSilk(Boolean.TRUE.equals(value)));
		silkButton.active = mining;
		this.addRenderableWidget(silkButton);

		var autoSmeltButton = CycleButton.onOffBuilder(this.settings.autoSmelt())
				.create(leftX, rowY(leftRow++), COLUMN_WIDTH, WIDGET_HEIGHT, Component.translatable("screen.loli-tool.auto_smelt"),
						(AbstractCycleButton<Boolean> _, Boolean value) -> this.apply(this.settings.withAutoSmelt(Boolean.TRUE.equals(value))));
		autoSmeltButton.active = mining;
		this.addRenderableWidget(autoSmeltButton);

		var sameBlockButton = CycleButton.onOffBuilder(this.settings.sameBlockOnly())
				.create(leftX, rowY(leftRow++), COLUMN_WIDTH, WIDGET_HEIGHT, Component.translatable("screen.loli-tool.same_block"),
						(AbstractCycleButton<Boolean> _, Boolean value) -> this.apply(this.settings.withSameBlockOnly(Boolean.TRUE.equals(value))));
		sameBlockButton.active = mining;
		this.addRenderableWidget(sameBlockButton);

		var nightVisionButton = CycleButton.onOffBuilder(this.settings.nightVision())
				.create(leftX, rowY(leftRow++), COLUMN_WIDTH, WIDGET_HEIGHT, Component.translatable("screen.loli-tool.night_vision"),
						(AbstractCycleButton<Boolean> _, Boolean value) -> this.apply(this.settings.withNightVision(Boolean.TRUE.equals(value))));
		nightVisionButton.active = blessing;
		this.addRenderableWidget(nightVisionButton);

		this.gammaSlider = new ValueSlider(leftX, rowY(leftRow++), COLUMN_WIDTH, WIDGET_HEIGHT,
				ToolSettings.MIN_GAMMA, ToolSettings.MAX_GAMMA, this.settings.gamma(),
				ToolConfigScreen::gammaLabel,
				value -> this.apply(this.settings.withGamma((float) value)));
		this.gammaSlider.active = blessing && this.settings.nightVision();
		this.addRenderableWidget(this.gammaSlider);

		// 右栏：战斗相关设置。
		var rangeKillButton = CycleButton.onOffBuilder(this.settings.rangeKill())
				.create(rightX, rowY(rightRow++), COLUMN_WIDTH, WIDGET_HEIGHT, Component.translatable("screen.loli-tool.range_kill"),
						(AbstractCycleButton<Boolean> _, Boolean value) -> this.apply(this.settings.withRangeKill(Boolean.TRUE.equals(value))));
		rangeKillButton.active = combat;
		this.addRenderableWidget(rangeKillButton);

		this.killLengthSlider = new ValueSlider(rightX, rowY(rightRow++), COLUMN_WIDTH, WIDGET_HEIGHT,
				ToolSettings.MIN_KILL_LENGTH, ToolSettings.MAX_KILL_LENGTH, this.settings.killLength(),
				value -> Component.translatable("screen.loli-tool.kill_length", round(value)),
				value -> this.apply(this.settings.withKillLength(round(value))));
		this.killLengthSlider.active = combat && this.settings.rangeKill();
		this.addRenderableWidget(this.killLengthSlider);

		this.killWidthSlider = new ValueSlider(rightX, rowY(rightRow++), COLUMN_WIDTH, WIDGET_HEIGHT,
				ToolSettings.MIN_KILL_WIDTH, ToolSettings.MAX_KILL_WIDTH, this.settings.killWidth(),
				value -> Component.translatable("screen.loli-tool.kill_width", round(value)),
				value -> this.apply(this.settings.withKillWidth(round(value))));
		this.killWidthSlider.active = combat && this.settings.rangeKill();
		this.addRenderableWidget(this.killWidthSlider);

		var mobAutoSmeltButton = CycleButton.onOffBuilder(this.settings.mobAutoSmelt())
				.create(rightX, rowY(rightRow++), COLUMN_WIDTH, WIDGET_HEIGHT, Component.translatable("screen.loli-tool.mob_auto_smelt"),
						(AbstractCycleButton<Boolean> _, Boolean value) -> this.apply(this.settings.withMobAutoSmelt(Boolean.TRUE.equals(value))));
		mobAutoSmeltButton.active = combat;
		this.addRenderableWidget(mobAutoSmeltButton);

		// HUD 为客户端显示偏好，不受工具阶段限制。
		var hudPositionButton = CycleButton.<HudPosition>builder(HudPosition::displayName, HudConfig.position())
				.withValues(List.of(HudPosition.values()))
				.create(rightX, rowY(rightRow++), COLUMN_WIDTH, WIDGET_HEIGHT,
						Component.translatable("screen.loli-tool.hud_position"),
						(AbstractCycleButton<HudPosition> _, HudPosition value) -> HudConfig.setPosition(value));
		this.addRenderableWidget(hudPositionButton);

		var hudPersistentButton = CycleButton.onOffBuilder(HudConfig.persistent())
				.create(rightX, rowY(rightRow++), COLUMN_WIDTH, WIDGET_HEIGHT,
						Component.translatable("screen.loli-tool.hud_persistent"),
						(AbstractCycleButton<Boolean> _, Boolean value) -> HudConfig.setPersistent(Boolean.TRUE.equals(value)));
		this.addRenderableWidget(hudPersistentButton);

		var doneY = Math.min(this.height - 28, TOP + ROW_HEIGHT * leftRow + 6);
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, _ -> this.onClose())
				.bounds((this.width - 150) / 2, doneY, 150, WIDGET_HEIGHT)
				.build());
	}

	private static int rowY(int row) {
		return TOP + ROW_HEIGHT * row;
	}

	private static int round(double value) {
		return (int) Math.round(value);
	}

	private static Component rangeLabel(double value) {
		var side = round(value) * 2 + 1;
		return Component.translatable("screen.loli-tool.range", side, side);
	}

	private static Component gammaLabel(double value) {
		return Component.translatable("screen.loli-tool.gamma", String.format(Locale.ROOT, "%.1f", value));
	}

	private void apply(ToolSettings next) {
		this.settings = next;
		var combat = this.tier.hasCombatAbilities();
		var blessing = this.tier.hasBlessing();
		// 将可能为 null 的滑块字段复制到局部变量，使空值分析能在赋值过程中保留空值检查。
		var lengthSlider = this.killLengthSlider;
		if (lengthSlider != null) {
			lengthSlider.active = combat && next.rangeKill();
		}
		var widthSlider = this.killWidthSlider;
		if (widthSlider != null) {
			widthSlider.active = combat && next.rangeKill();
		}
		var gammaSlider = this.gammaSlider;
		if (gammaSlider != null) {
			gammaSlider.active = blessing && next.nightVision();
		}
		ClientPlayNetworking.send(UpdateConfigPayload.of(next, this.silkTouch));
	}

	private void setSilk(boolean value) {
		this.silkTouch = value;
		ClientPlayNetworking.send(UpdateConfigPayload.of(this.settings, value));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		graphics.centeredText(this.font, this.title, this.width / 2, 14, 0xFFFFFFFF);
		graphics.centeredText(this.font, Component.translatable("screen.loli-tool.tier", this.tier.displayName()),
				this.width / 2, 26, 0xFFAAAAAA);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean isInGameUi() {
		return true;
	}

	/** 根据滑块当前值构建显示文本。 */
	@FunctionalInterface
	private interface LabelFactory {
		Component create(double value);
	}

	/** 将 0..1 的位置映射到 [min, max] 区间并上报变化的滑块。 */
	private static final class ValueSlider extends AbstractSliderButton {
		private final double min;
		private final double max;
		private final LabelFactory label;
		private final DoubleConsumer onChange;

		ValueSlider(int x, int y, int width, int height, double min, double max, double initial,
				LabelFactory label, DoubleConsumer onChange) {
			super(x, y, width, height, Component.empty(), (initial - min) / (max - min));
			this.min = min;
			this.max = max;
			this.label = label;
			this.onChange = onChange;
			this.updateMessage();
		}

		private double actualValue() {
			return this.min + this.value * (this.max - this.min);
		}

		@Override
		protected void updateMessage() {
			this.setMessage(this.label.create(this.actualValue()));
		}

		@Override
		protected void applyValue() {
			this.onChange.accept(this.actualValue());
		}
	}
}
