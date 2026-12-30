package seele.loli.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Locale;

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
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;
import seele.loli.LoliTool;
import seele.loli.client.hud.ToolHudElement;
import seele.loli.client.render.AreaOutlineRenderer;
import seele.loli.client.screen.ToolConfigScreen;
import seele.loli.item.ToolSettings;
import seele.loli.item.ToolTier;
import seele.loli.item.UniversalToolItem;
import seele.loli.logic.AreaMiner;
import seele.loli.network.UpdateConfigPayload;

public class LoliToolClient implements ClientModInitializer {
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(LoliTool.id("general"));

	public static final KeyMapping OPEN_CONFIG = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.loli-tool.open_config", InputConstants.KEY_G, CATEGORY));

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
			var current = ToolTier.effective(stack);
			var delta = yOffset > 0.0D ? 1 : -1;
			var next = current.withRange(Math.clamp(current.range() + delta, 0, ToolTier.getTier(stack).maxRange()));
			if (!next.equals(current)) {
				ClientPlayNetworking.send(UpdateConfigPayload.of(next, UniversalToolItem.hasSilkTouch(stack)));
			}
			return false;
		});

		// Open the configuration screen with a key press while holding the tool.
		ClientTickEvents.END_CLIENT_TICK.register((var client) -> {
			while (OPEN_CONFIG.consumeClick()) {
				var player = client.player;
				if (client.gui.screen() == null && player != null
						&& player.getMainHandItem().getItem() instanceof UniversalToolItem) {
					var stack = player.getMainHandItem();
					client.gui.setScreen(new ToolConfigScreen(ToolTier.getTier(stack), ToolTier.effective(stack), UniversalToolItem.hasSilkTouch(stack)));
				}
			}
			// Apply the night vision gamma of any carried tool to the lightmap.
			NightVision.set(findNightVisionGamma(client.player));
		});

		// Tooltip: full configuration summary + hints with the actually bound keys.
		ItemTooltipCallback.EVENT.register((var stack, var _, var _, var lines) -> {
			if (stack.getItem() instanceof UniversalToolItem) {
				var tier = ToolTier.getTier(stack);
				var settings = tier.sanitize(ToolSettings.get(stack));
				var on = Component.translatable("hud.loli-tool.on").withStyle(ChatFormatting.GREEN);
				var off = Component.translatable("hud.loli-tool.off").withStyle(ChatFormatting.GRAY);
				lines.add(Component.translatable("item.loli-tool.universal_tool.tier", tier.displayName()).withStyle(ChatFormatting.LIGHT_PURPLE));
				lines.add(Component.translatable("item.loli-tool.universal_tool.range", settings.side(), settings.side()).withStyle(ChatFormatting.AQUA));
				lines.add(Component.translatable("item.loli-tool.universal_tool.shape", settings.shape().displayName()).withStyle(ChatFormatting.AQUA));
				if (UniversalToolItem.hasSilkTouch(stack)) {
					lines.add(Component.translatable("item.loli-tool.universal_tool.silk_on").withStyle(ChatFormatting.GREEN));
				} else if (tier.hasCombatAbilities()) {
					lines.add(Component.translatable("item.loli-tool.universal_tool.silk_off",
							roman(UniversalToolItem.FORTUNE_LEVEL), roman(UniversalToolItem.LOOTING_LEVEL)).withStyle(ChatFormatting.GOLD));
				} else {
					lines.add(Component.translatable("item.loli-tool.universal_tool.silk_off_plain").withStyle(ChatFormatting.GOLD));
				}
				lines.add(Component.translatable("item.loli-tool.universal_tool.auto_smelt",
						settings.autoSmelt() ? on : off).withStyle(ChatFormatting.AQUA));
				lines.add(Component.translatable("item.loli-tool.universal_tool.mob_auto_smelt",
						settings.mobAutoSmelt() ? on : off).withStyle(ChatFormatting.AQUA));
				lines.add(Component.translatable("item.loli-tool.universal_tool.same_block",
						settings.sameBlockOnly() ? on : off).withStyle(ChatFormatting.AQUA));
				lines.add(Component.translatable("item.loli-tool.universal_tool.range_kill",
						settings.rangeKill()
								? Component.translatable("item.loli-tool.universal_tool.range_kill_on",
										settings.killLength(), settings.killWidth()).withStyle(ChatFormatting.GREEN)
								: off).withStyle(ChatFormatting.AQUA));
				lines.add(Component.translatable("item.loli-tool.universal_tool.night_vision",
						settings.nightVision()
								? Component.translatable("item.loli-tool.universal_tool.night_vision_on",
										String.format(Locale.ROOT, "%.1f", settings.gamma())).withStyle(ChatFormatting.GREEN)
								: off).withStyle(ChatFormatting.AQUA));
				if (tier.hasBlessing()) {
					lines.add(Component.translatable("item.loli-tool.universal_tool.blessing").withStyle(ChatFormatting.LIGHT_PURPLE));
				}
				lines.add(Component.translatable("item.loli-tool.universal_tool.hint_scroll").withStyle(ChatFormatting.DARK_GRAY));
				lines.add(Component.translatable("item.loli-tool.universal_tool.hint_open",
						OPEN_CONFIG.getTranslatedKeyMessage().copy().withStyle(ChatFormatting.AQUA)).withStyle(ChatFormatting.DARK_GRAY));
			}
		});

		// Detailed status lines above the hotbar while holding the tool.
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
			var level = client.level;
			if (level == null) {
				return true;
			}
			var settings = ToolTier.effective(stack);
			if (settings.range() > 0 && client.hitResult instanceof BlockHitResult blockHit) {
				var target = outlineState.pos();
				var blocks = AreaMiner.findBlocks(level, target, settings, blockHit.getDirection());
				AreaOutlineRenderer.submit(context, blocks);
			}
			return true;
		});
	}

	public static boolean isShiftDown() {
		return InputConstants.isKeyDown(InputConstants.KEY_LSHIFT) || InputConstants.isKeyDown(InputConstants.KEY_RSHIFT);
	}

	/** Highest night vision gamma among the carried universal tools, or 0 when none has it enabled. */
	private static float findNightVisionGamma(@Nullable LocalPlayer player) {
		if (player == null) {
			return 0.0F;
		}
		var inventory = player.getInventory();
		var gamma = 0.0F;
		for (var slot = 0; slot < inventory.getContainerSize(); slot++) {
			var stack = inventory.getItem(slot);
			if (stack.getItem() instanceof UniversalToolItem) {
				var settings = ToolTier.effective(stack);
				if (settings.nightVision()) {
					gamma = Math.max(gamma, settings.gamma());
				}
			}
		}
		return gamma;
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
