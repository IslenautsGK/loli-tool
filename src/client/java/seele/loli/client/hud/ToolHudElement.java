package seele.loli.client.hud;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import seele.loli.item.ToolSettings;
import seele.loli.item.UniversalToolItem;

/** Shows the current mining range and Silk Touch state above the hotbar while holding the tool. */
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

		var side = ToolSettings.get(stack).side();
		var silk = UniversalToolItem.hasSilkTouch(stack);
		var line = Component.translatable("hud.loli-tool.status",
				Component.literal(side + "×" + side).withStyle(ChatFormatting.AQUA),
				Component.translatable(silk ? "hud.loli-tool.silk_on" : "hud.loli-tool.silk_off")
						.withStyle(silk ? ChatFormatting.AQUA : ChatFormatting.GOLD));

		var width = client.font.width(line);
		var x = (graphics.guiWidth() - width) / 2;
		var y = graphics.guiHeight() - 57;
		graphics.text(client.font, line, x, y, 0xFFFFFFFF, true);
	}
}
