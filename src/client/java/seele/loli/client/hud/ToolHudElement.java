package seele.loli.client.hud;

import java.util.List;
import java.util.Locale;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import seele.loli.item.ToolSettings;
import seele.loli.item.ToolTier;
import seele.loli.item.UniversalToolItem;

/**
 * 在配置的屏幕角落逐行显示主手工具的阶段与当前配置。
 * 常驻开启时主手持有期间一直显示；关闭时仅在刚拿到主手后显示一小段时间。
 */
public class ToolHudElement implements HudElement {
	private static final int MARGIN = 4;
	private static final long SHOW_DURATION_MILLIS = 3_000L;

	private ItemStack lastTool = ItemStack.EMPTY;
	private long showUntilMillis;

	// JDT 将 JDK List 视为未标注泛型类型，List.get 的返回值按 @NonNull 解释会产生提示；lines 中每项均非空。
	@Override
	@SuppressWarnings("null")
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		var client = Minecraft.getInstance();
		var player = client.player;
		if (player == null) {
			lastTool = ItemStack.EMPTY;
			return;
		}
		var stack = player.getMainHandItem();
		if (!(stack.getItem() instanceof UniversalToolItem)) {
			lastTool = ItemStack.EMPTY;
			return;
		}
		var now = System.currentTimeMillis();
		if (stack != lastTool) {
			lastTool = stack;
			showUntilMillis = now + SHOW_DURATION_MILLIS;
		}
		if (!HudConfig.persistent() && now >= showUntilMillis) {
			return;
		}

		var tier = ToolTier.getTier(stack);
		var settings = tier.sanitize(ToolSettings.get(stack));
		var on = Component.translatable("hud.loli-tool.on").withStyle(ChatFormatting.GREEN);
		var off = Component.translatable("hud.loli-tool.off").withStyle(ChatFormatting.GRAY);
		var silk = UniversalToolItem.hasSilkTouch(stack);

		var lines = List.of(
				Component.translatable("hud.loli-tool.tier",
						tier.displayName().copy().withStyle(ChatFormatting.LIGHT_PURPLE)),
				Component.translatable("hud.loli-tool.range",
						Component.literal(settings.side() + "×" + settings.side()).withStyle(ChatFormatting.AQUA)),
				Component.translatable("hud.loli-tool.shape",
						settings.shape().displayName().copy().withStyle(ChatFormatting.AQUA)),
				Component.translatable("hud.loli-tool.silk",
						silk ? Component.translatable("hud.loli-tool.on").withStyle(ChatFormatting.AQUA)
								: Component.translatable("hud.loli-tool.off").withStyle(ChatFormatting.GOLD)),
				Component.translatable("hud.loli-tool.auto_smelt", settings.autoSmelt() ? on : off),
				Component.translatable("hud.loli-tool.mob_auto_smelt", settings.mobAutoSmelt() ? on : off),
				Component.translatable("hud.loli-tool.same_block", settings.sameBlockOnly() ? on : off),
				Component.translatable("hud.loli-tool.range_kill",
						settings.rangeKill()
								? Component.translatable("hud.loli-tool.range_kill_on", settings.killLength(),
										settings.killWidth()).withStyle(ChatFormatting.GREEN)
								: off),
				Component.translatable("hud.loli-tool.night_vision",
						settings.nightVision()
								? Component.translatable("hud.loli-tool.night_vision_on",
										String.format(Locale.ROOT, "%.1f", settings.gamma())).withStyle(ChatFormatting.GREEN)
								: off));

		var font = client.font;
		var lineHeight = font.lineHeight + 1;
		var maxWidth = 0;
		for (var line : lines) {
			maxWidth = Math.max(maxWidth, font.width(line));
		}
		var position = HudConfig.position();
		var x = position.isLeft() ? MARGIN : graphics.guiWidth() - MARGIN - maxWidth;
		var y = position.isTop() ? MARGIN
				: graphics.guiHeight() - MARGIN - (lines.size() * lineHeight - 1);
		for (var i = 0; i < lines.size(); i++) {
			graphics.text(font, lines.get(i), x, y + i * lineHeight, 0xFFFFFFFF, true);
		}
	}
}
