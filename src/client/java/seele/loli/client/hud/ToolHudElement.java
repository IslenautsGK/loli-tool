package seele.loli.client.hud;

import java.util.Locale;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import seele.loli.item.ToolSettings;
import seele.loli.item.ToolTier;
import seele.loli.item.UniversalToolItem;

/** Shows the tool's tier and current configuration in two lines above the hotbar while holding it. */
public class ToolHudElement implements HudElement {
	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		var client = Minecraft.getInstance();
		var player = client.player;
		if (player == null) {
			return;
		}
		var stack = player.getMainHandItem();
		if (!(stack.getItem() instanceof UniversalToolItem)) {
			return;
		}

		var tier = ToolTier.getTier(stack);
		var settings = tier.sanitize(ToolSettings.get(stack));
		var on = Component.translatable("hud.loli-tool.on").withStyle(ChatFormatting.GREEN);
		var off = Component.translatable("hud.loli-tool.off").withStyle(ChatFormatting.GRAY);
		var silk = UniversalToolItem.hasSilkTouch(stack);

		var line1 = Component.translatable("hud.loli-tool.line1",
				tier.displayName().copy().withStyle(ChatFormatting.LIGHT_PURPLE),
				Component.literal(settings.side() + "×" + settings.side()).withStyle(ChatFormatting.AQUA),
				settings.shape().displayName().copy().withStyle(ChatFormatting.AQUA),
				silk ? Component.translatable("hud.loli-tool.on").withStyle(ChatFormatting.AQUA)
						: Component.translatable("hud.loli-tool.off").withStyle(ChatFormatting.GOLD));
		var line2 = Component.translatable("hud.loli-tool.line2",
				settings.autoSmelt() ? on : off,
				settings.mobAutoSmelt() ? on : off,
				settings.sameBlockOnly() ? on : off,
				settings.rangeKill()
						? Component.translatable("hud.loli-tool.range_kill_on", settings.killLength(), settings.killWidth()).withStyle(ChatFormatting.GREEN)
						: off,
				settings.nightVision()
						? Component.translatable("hud.loli-tool.night_vision_on", String.format(Locale.ROOT, "%.1f", settings.gamma())).withStyle(ChatFormatting.GREEN)
						: off);

		var font = client.font;
		var width1 = font.width(line1);
		var width2 = font.width(line2);
		var y = graphics.guiHeight() - 68;
		graphics.text(font, line1, (graphics.guiWidth() - width1) / 2, y, 0xFFFFFFFF, true);
		graphics.text(font, line2, (graphics.guiWidth() - width2) / 2, y + 11, 0xFFFFFFFF, true);
	}
}
