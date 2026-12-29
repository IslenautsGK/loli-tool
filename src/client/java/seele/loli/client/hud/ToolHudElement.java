package seele.loli.client.hud;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import seele.loli.item.UniversalToolItem;
import seele.loli.logic.ToolBuffs;

/** Shows the current mining range and Silk Touch state above the hotbar while the tool is carried. */
public class ToolHudElement implements HudElement {
	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		Minecraft client = Minecraft.getInstance();
		@Nullable LocalPlayer player = client.player;
		if (player == null) {
			return;
		}
		@Nullable ItemStack stack = ToolBuffs.findCarriedTool(player);
		if (stack == null) {
			return;
		}

		int side = UniversalToolItem.getRange(stack) * 2 + 1;
		boolean silk = UniversalToolItem.hasSilkTouch(stack);
		MutableComponent line = Component.translatable("hud.loli-tool.status",
				Component.literal(side + "×" + side).withStyle(ChatFormatting.AQUA),
				Component.translatable(silk ? "hud.loli-tool.silk_on" : "hud.loli-tool.silk_off")
						.withStyle(silk ? ChatFormatting.AQUA : ChatFormatting.GOLD));

		int width = client.font.width(line);
		int x = (graphics.guiWidth() - width) / 2;
		int y = graphics.guiHeight() - 57;
		graphics.textWithBackdrop(client.font, line, x, y, width, 0xFFFFFFFF);
	}
}
