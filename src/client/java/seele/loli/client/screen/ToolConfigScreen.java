package seele.loli.client.screen;

import java.util.List;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractCycleButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import seele.loli.item.MiningShape;
import seele.loli.item.ToolSettings;
import seele.loli.network.UpdateConfigPayload;

/** In-game configuration screen of the universal tool (opened with G while holding it). */
public class ToolConfigScreen extends Screen {
	private static final int COLUMN_WIDTH = 150;
	private static final int ROW_HEIGHT = 22;
	private static final int TOP = 34;
	private static final int WIDGET_HEIGHT = 20;

	private ToolSettings settings;
	private boolean silkTouch;

	public ToolConfigScreen(ToolSettings settings, boolean silkTouch) {
		super(Component.translatable("screen.loli-tool.config"));
		this.settings = settings;
		this.silkTouch = silkTouch;
	}

	@Override
	protected void init() {
		super.init();
		var x = (this.width - COLUMN_WIDTH) / 2;
		var row = 0;

		this.addRenderableWidget(new ValueSlider(x, rowY(row++), COLUMN_WIDTH, WIDGET_HEIGHT,
				ToolSettings.MIN_RANGE, ToolSettings.MAX_RANGE, this.settings.range(),
				ToolConfigScreen::rangeLabel,
				value -> this.apply(this.settings.withRange(round(value)))));

		this.addRenderableWidget(CycleButton.<MiningShape>builder(MiningShape::displayName, this.settings.shape())
				.withValues(List.of(MiningShape.values()))
				.create(x, rowY(row++), COLUMN_WIDTH, WIDGET_HEIGHT, Component.translatable("screen.loli-tool.shape"),
						(AbstractCycleButton<MiningShape> _, MiningShape value) -> this.apply(this.settings.withShape(value))));

		this.addRenderableWidget(CycleButton.onOffBuilder(this.silkTouch)
				.create(x, rowY(row++), COLUMN_WIDTH, WIDGET_HEIGHT, Component.translatable("screen.loli-tool.silk"),
						(AbstractCycleButton<Boolean> _, Boolean value) -> this.setSilk(Boolean.TRUE.equals(value))));

		this.addRenderableWidget(CycleButton.onOffBuilder(this.settings.autoSmelt())
				.create(x, rowY(row++), COLUMN_WIDTH, WIDGET_HEIGHT, Component.translatable("screen.loli-tool.auto_smelt"),
						(AbstractCycleButton<Boolean> _, Boolean value) -> this.apply(this.settings.withAutoSmelt(Boolean.TRUE.equals(value)))));

		this.addRenderableWidget(CycleButton.onOffBuilder(this.settings.sameBlockOnly())
				.create(x, rowY(row++), COLUMN_WIDTH, WIDGET_HEIGHT, Component.translatable("screen.loli-tool.same_block"),
						(AbstractCycleButton<Boolean> _, Boolean value) -> this.apply(this.settings.withSameBlockOnly(Boolean.TRUE.equals(value)))));

		var doneY = Math.min(this.height - 28, TOP + ROW_HEIGHT * row + 6);
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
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

	private void apply(ToolSettings next) {
		this.settings = next;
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
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean isInGameUi() {
		return true;
	}

	/** Slider mapping its 0..1 position to a [min, max] value and reporting changes. */
	private static final class ValueSlider extends AbstractSliderButton {
		private final double min;
		private final double max;
		private final DoubleFunction<Component> label;
		private final DoubleConsumer onChange;

		ValueSlider(int x, int y, int width, int height, double min, double max, double initial,
				DoubleFunction<Component> label, DoubleConsumer onChange) {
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
			this.setMessage(this.label.apply(this.actualValue()));
		}

		@Override
		protected void applyValue() {
			this.onChange.accept(this.actualValue());
		}
	}
}
