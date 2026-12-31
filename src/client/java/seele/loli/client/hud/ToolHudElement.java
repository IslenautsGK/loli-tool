package seele.loli.client.hud;

import java.util.List;
import java.util.Locale;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import seele.loli.item.ToolSettings;
import seele.loli.item.ToolTier;
import seele.loli.item.UniversalToolItem;

/**
 * 在配置的屏幕角落逐行显示工具阶段与当前配置。
 * 常驻开启时只要背包携带工具即显示；关闭时仅在主手手持工具时显示。
 */
public class ToolHudElement implements HudElement {
	private static final int MARGIN = 4;

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		var client = Minecraft.getInstance();
		var player = client.player;
		if (player == null) {
			return;
		}
		var stack = findDisplayedTool(player);
		if (stack.isEmpty()) {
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

	/** 主手工具优先；未手持工具时仅在常驻开启时回退到背包中携带的工具。 */
	private static ItemStack findDisplayedTool(LocalPlayer player) {
		var held = player.getMainHandItem();
		if (held.getItem() instanceof UniversalToolItem) {
			return held;
		}
		if (!HudConfig.persistent()) {
			return ItemStack.EMPTY;
		}
		var inventory = player.getInventory();
		for (var slot = 0; slot < inventory.getContainerSize(); slot++) {
			var stack = inventory.getItem(slot);
			if (stack.getItem() instanceof UniversalToolItem) {
				return stack;
			}
		}
		return ItemStack.EMPTY;
	}
}
