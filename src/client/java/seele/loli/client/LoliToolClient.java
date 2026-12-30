package seele.loli.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.event.client.player.ClientHotbarScrollEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import seele.loli.LoliTool;
import seele.loli.client.hud.ToolHudElement;
import seele.loli.client.render.AreaOutlineRenderer;
import seele.loli.item.UniversalToolItem;
import seele.loli.network.AdjustRangePayload;
import seele.loli.network.ToggleSilkPayload;

public class LoliToolClient implements ClientModInitializer {
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(LoliTool.id("general"));

	public static final KeyMapping TOGGLE_SILK = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.loli-tool.toggle_silk", InputConstants.KEY_G, CATEGORY));

	@Override
	public void onInitializeClient() {
		// Shift + mouse wheel while holding the tool: adjust mining radius instead of switching slots.
		ClientHotbarScrollEvents.ALLOW.register((var inventory, var _, var _, var _, var yOffset) -> {
			var client = Minecraft.getInstance();
			if (client.player == null || yOffset == 0.0D) {
				return true;
			}
			var stack = inventory.getSelectedItem();
			if (!(stack.getItem() instanceof UniversalToolItem) || !isShiftDown()) {
				return true;
			}
			var current = UniversalToolItem.getRange(stack);
			var delta = yOffset > 0.0D ? 1 : -1;
			var next = Math.clamp(current + delta, 0, UniversalToolItem.MAX_RADIUS);
			if (next != current) {
				ClientPlayNetworking.send(new AdjustRangePayload(delta));
			}
			return false;
		});

		// Toggle Silk Touch with a key press.
		ClientTickEvents.END_CLIENT_TICK.register((var client) -> {
			while (TOGGLE_SILK.consumeClick()) {
				if (client.player != null && client.player.getMainHandItem().getItem() instanceof UniversalToolItem) {
					ClientPlayNetworking.send(ToggleSilkPayload.INSTANCE);
				}
			}
		});

		// Tooltip: current range / Silk Touch state + hints with the actually bound keys.
		ItemTooltipCallback.EVENT.register((var stack, var _, var _, var lines) -> {
			if (stack.getItem() instanceof UniversalToolItem) {
				var side = UniversalToolItem.getRange(stack) * 2 + 1;
				lines.add(Component.translatable("item.loli-tool.universal_tool.range", side, side).withStyle(ChatFormatting.AQUA));
				if (UniversalToolItem.hasSilkTouch(stack)) {
					lines.add(Component.translatable("item.loli-tool.universal_tool.silk_on").withStyle(ChatFormatting.GREEN));
				} else {
					lines.add(Component.translatable("item.loli-tool.universal_tool.silk_off",
							roman(UniversalToolItem.FORTUNE_LEVEL), roman(UniversalToolItem.LOOTING_LEVEL)).withStyle(ChatFormatting.GOLD));
				}
				lines.add(Component.translatable("item.loli-tool.universal_tool.blessing").withStyle(ChatFormatting.LIGHT_PURPLE));
				lines.add(Component.translatable("item.loli-tool.universal_tool.hint_scroll").withStyle(ChatFormatting.DARK_GRAY));
				lines.add(Component.translatable("item.loli-tool.universal_tool.hint_toggle",
						TOGGLE_SILK.getTranslatedKeyMessage().copy().withStyle(ChatFormatting.AQUA)).withStyle(ChatFormatting.DARK_GRAY));
			}
		});

		// Small status line above the hotbar while holding the tool.
		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, LoliTool.id("tool_hud"), new ToolHudElement());

		// Wireframe box around the area that will be mined when looking at a block with the tool.
		LevelRenderEvents.BEFORE_BLOCK_OUTLINE.register((var context, var outlineState) -> {
			var client = Minecraft.getInstance();
			var player = client.player;
			if (player == null) {
				return true;
			}
			var stack = player.getMainHandItem();
			if (!(stack.getItem() instanceof UniversalToolItem)) {
				return true;
			}
			var range = UniversalToolItem.getRange(stack);
			if (range > 0 && client.hitResult instanceof BlockHitResult blockHit) {
				var target = outlineState.pos();
				AreaOutlineRenderer.submit(context, target, range, blockHit.getDirection());
			}
			return true;
		});
	}

	public static boolean isShiftDown() {
		return InputConstants.isKeyDown(InputConstants.KEY_LSHIFT) || InputConstants.isKeyDown(InputConstants.KEY_RSHIFT);
	}

	private static String roman(int value) {
		return switch (value) {
			case 1 -> "I";
			case 2 -> "II";
			case 3 -> "III";
			case 4 -> "IV";
			case 5 -> "V";
			case 6 -> "VI";
			case 7 -> "VII";
			case 8 -> "VIII";
			case 9 -> "IX";
			case 10 -> "X";
			default -> "" + value;
		};
	}
}
