package seele.loli;

import java.util.Objects;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTabOutput;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import seele.loli.item.UniversalToolItem;
import seele.loli.logic.AreaMiner;
import seele.loli.network.AdjustRangePayload;
import seele.loli.network.ToggleSilkPayload;

public class LoliTool implements ModInitializer {
	public static final String MOD_ID = "loli-tool";

	public static final Logger LOGGER = Objects.requireNonNull(LoggerFactory.getLogger(MOD_ID));

	public static final ResourceKey<Item> UNIVERSAL_TOOL_KEY = ResourceKey.create(Registries.ITEM, id("universal_tool"));
	public static final ResourceKey<CreativeModeTab> TOOLS_TAB = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("tools_and_utilities"));
	public static final ResourceKey<CreativeModeTab> COMBAT_TAB = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("combat"));

	// JDT flags DataComponents.ENCHANTMENTS (legacy generic type argument in the Minecraft jar) as unchecked conversion.
	@SuppressWarnings("null")
	public static final UniversalToolItem UNIVERSAL_TOOL = new UniversalToolItem(
			new Item.Properties()
					.setId(UNIVERSAL_TOOL_KEY)
					.stacksTo(1)
					.rarity(Rarity.EPIC)
					.fireResistant()
					.attributes(ItemAttributeModifiers.builder()
							.add(Attributes.ATTACK_DAMAGE,
									new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 1_000_000.0D, AttributeModifier.Operation.ADD_VALUE),
									EquipmentSlotGroup.MAINHAND, ItemAttributeModifiers.Display.hidden())
							.add(Attributes.ATTACK_SPEED,
									new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, 1024.0D, AttributeModifier.Operation.ADD_VALUE),
									EquipmentSlotGroup.MAINHAND, ItemAttributeModifiers.Display.hidden())
							.build())
					.delayedComponent(DataComponents.ENCHANTMENTS, LoliTool::defaultEnchantments));

	@Override
	// JDT reports legacy generic nullness for Registry.register(Registry<? super T>, ResourceKey<T>, T); all arguments are non-null.
	@SuppressWarnings("null")
	public void onInitialize() {
		Registry.register(BuiltInRegistries.ITEM, UNIVERSAL_TOOL_KEY, UNIVERSAL_TOOL);

		registerCreativeTabs();
		registerMiningEvents();
		registerCombatEvents();
		registerNetworking();

		LOGGER.info("Loli Tool initialized.");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	private static ItemEnchantments defaultEnchantments(HolderLookup.Provider registries) {
		ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
		mutable.set(registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE), UniversalToolItem.FORTUNE_LEVEL);
		return mutable.toImmutable();
	}

	private static void registerCreativeTabs() {
		CreativeModeTabEvents.MODIFY_OUTPUT_ALL.register((CreativeModeTab tab, FabricCreativeModeTabOutput output) -> {
			BuiltInRegistries.CREATIVE_MODE_TAB.getResourceKey(tab)
					.filter(key -> TOOLS_TAB.equals(key) || COMBAT_TAB.equals(key))
					.ifPresent(_ -> output.accept(UNIVERSAL_TOOL));
		});
	}

	private static void registerMiningEvents() {
		AttackBlockCallback.EVENT.register((Player player, Level level, InteractionHand _, BlockPos pos, Direction _) -> {
			if (!(player instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel serverLevel)) {
				return InteractionResult.PASS;
			}
			ItemStack tool = serverPlayer.getMainHandItem();
			if (!(tool.getItem() instanceof UniversalToolItem)) {
				return InteractionResult.PASS;
			}
			if (serverPlayer.isSpectator()) {
				return InteractionResult.PASS;
			}
			if (serverPlayer.blockActionRestricted(serverLevel, pos, serverPlayer.gameMode())) {
				return InteractionResult.PASS;
			}
			// Take over the vanilla block-breaking action and mine the whole area at once.
			AreaMiner.mine(serverPlayer, serverLevel, pos, tool);
			return InteractionResult.SUCCESS;
		});
	}

	private static void registerCombatEvents() {
		AttackEntityCallback.EVENT.register((Player player, Level level, InteractionHand _, Entity entity, @Nullable EntityHitResult _) -> {
			if (!(player instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel serverLevel)) {
				return InteractionResult.PASS;
			}
			ItemStack tool = serverPlayer.getMainHandItem();
			if (!(tool.getItem() instanceof UniversalToolItem)) {
				return InteractionResult.PASS;
			}
			if (serverPlayer.isSpectator() || !(entity instanceof LivingEntity target) || !target.isAlive()) {
				return InteractionResult.PASS;
			}
			if (target.skipAttackInteraction(serverPlayer)) {
				// e.g. friendly-fire protected players: let vanilla refuse the attack
				return InteractionResult.PASS;
			}

			// One-hit kill through the vanilla damage -> death pipeline (loot table, experience,
			// death message, advancements, death animation...).
			DamageSource source = serverPlayer.damageSources().playerAttack(serverPlayer);
			target.hurtServer(serverLevel, source, 1.0E9F);
			if (target.isAlive() && !(target instanceof Player)) {
				// Damage-immune / damage-capped mobs: genericKill still runs the normal death routine.
				target.kill(serverLevel);
			}

			serverPlayer.causeFoodExhaustion(0.1F);
			serverPlayer.resetAttackStrengthTicker();
			tool.hurtEnemy(target, serverPlayer);
			return InteractionResult.SUCCESS;
		});
	}

	private static void registerNetworking() {
		PayloadTypeRegistry.serverboundPlay().register(AdjustRangePayload.TYPE, AdjustRangePayload.STREAM_CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ToggleSilkPayload.TYPE, ToggleSilkPayload.STREAM_CODEC);

		ServerPlayNetworking.registerGlobalReceiver(AdjustRangePayload.TYPE, (AdjustRangePayload payload, ServerPlayNetworking.Context context) -> {
			ServerPlayer player = context.player();
			ItemStack stack = player.getMainHandItem();
			if (!(stack.getItem() instanceof UniversalToolItem)) {
				return;
			}
			int current = UniversalToolItem.getRange(stack);
			int next = Math.clamp(current + payload.delta(), 0, UniversalToolItem.MAX_RADIUS);
			if (next == current) {
				return;
			}
			UniversalToolItem.setRange(stack, next);
			int side = next * 2 + 1;
			player.sendOverlayMessage(Component.translatable("message.loli-tool.range", side, side).withStyle(ChatFormatting.LIGHT_PURPLE));
			player.containerMenu.broadcastChanges();
		});

		ServerPlayNetworking.registerGlobalReceiver(ToggleSilkPayload.TYPE, (ToggleSilkPayload _, ServerPlayNetworking.Context context) -> {
			ServerPlayer player = context.player();
			ItemStack stack = player.getMainHandItem();
			if (!(stack.getItem() instanceof UniversalToolItem)) {
				return;
			}
			boolean silk = UniversalToolItem.toggleSilkTouch(stack, player.level().registryAccess());
			player.sendOverlayMessage(Component.translatable(silk ? "message.loli-tool.silk_on" : "message.loli-tool.silk_off")
					.withStyle(silk ? ChatFormatting.AQUA : ChatFormatting.GOLD));
			player.containerMenu.broadcastChanges();
		});
	}
}
