package seele.loli;

import java.util.Objects;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import seele.loli.item.ToolSettings;
import seele.loli.item.ToolTier;
import seele.loli.item.UniversalToolItem;
import seele.loli.logic.AreaMiner;
import seele.loli.logic.Combat;
import seele.loli.logic.RangeKill;
import seele.loli.logic.ToolBuffs;
import seele.loli.network.RangeKillPayload;
import seele.loli.network.UpdateConfigPayload;
import seele.loli.recipe.ToolUpgradeRecipe;

public class LoliTool implements ModInitializer {
	public static final String MOD_ID = "loli-tool";

	public static final Logger LOGGER = Objects.requireNonNull(LoggerFactory.getLogger(MOD_ID));

	public static final ResourceKey<Item> UNIVERSAL_TOOL_KEY = ResourceKey.create(Registries.ITEM, id("universal_tool"));
	public static final ResourceKey<CreativeModeTab> TOOLS_TAB = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("tools_and_utilities"));
	public static final ResourceKey<CreativeModeTab> COMBAT_TAB = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("combat"));

	public static final UniversalToolItem UNIVERSAL_TOOL = new UniversalToolItem(
			new Item.Properties()
					.setId(UNIVERSAL_TOOL_KEY)
					.stacksTo(1)
					.rarity(Rarity.EPIC)
					.fireResistant());

	@Override
	// JDT 将 Registry.register(Registry<? super T>, ResourceKey<T>, T) 的泛型空值视为 legacy；实际所有参数均非空。
	@SuppressWarnings("null")
	public void onInitialize() {
		Registry.register(BuiltInRegistries.ITEM, UNIVERSAL_TOOL_KEY, UNIVERSAL_TOOL);
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, id("tool_upgrade"), ToolUpgradeRecipe.SERIALIZER);

		registerCreativeTabs();
		registerMiningEvents();
		registerCombatEvents();
		registerPassiveEffects();
		registerNetworking();

		LOGGER.info("Loli Tool initialized.");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	private static void registerCreativeTabs() {
		CreativeModeTabEvents.MODIFY_OUTPUT_ALL.register((var tab, var output) -> {
			BuiltInRegistries.CREATIVE_MODE_TAB.getResourceKey(tab)
					.filter(key -> TOOLS_TAB.equals(key) || COMBAT_TAB.equals(key))
					.ifPresent(_ -> {
						for (var tier : ToolTier.values()) {
							var stack = new ItemStack(UNIVERSAL_TOOL);
							ToolTier.setTier(stack, tier);
							output.accept(stack);
						}
					});
		});
	}

	private static void registerMiningEvents() {
		AttackBlockCallback.EVENT.register((var player, var level, var _, var pos, var hitFace) -> {
			if (!(player instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel serverLevel)) {
				return InteractionResult.PASS;
			}
			var tool = serverPlayer.getMainHandItem();
			if (!(tool.getItem() instanceof UniversalToolItem)) {
				return InteractionResult.PASS;
			}
			if (serverPlayer.isSpectator()) {
				return InteractionResult.PASS;
			}
			if (serverPlayer.blockActionRestricted(serverLevel, pos, serverPlayer.gameMode())) {
				return InteractionResult.PASS;
			}
			// 接管原版破坏方块行为，按工具阶段允许的范围进行挖掘。
			AreaMiner.mine(serverPlayer, serverLevel, pos, tool, hitFace);
			return InteractionResult.SUCCESS;
		});
	}

	private static void registerCombatEvents() {
		AttackEntityCallback.EVENT.register((var player, var level, var _, var entity, var _) -> {
			if (!(player instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel serverLevel)) {
				return InteractionResult.PASS;
			}
			var tool = serverPlayer.getMainHandItem();
			if (!(tool.getItem() instanceof UniversalToolItem)) {
				return InteractionResult.PASS;
			}
			if (serverPlayer.isSpectator() || !(entity instanceof LivingEntity target) || !target.isAlive()) {
				return InteractionResult.PASS;
			}
			if (target.skipAttackInteraction(serverPlayer)) {
				// 例如受友伤保护的玩家：交由原版拒绝此次攻击
				return InteractionResult.PASS;
			}
			if (!ToolTier.getTier(tool).hasCombatAbilities()) {
				// T0/T1 没有一击必杀或锥形横扫：交由原版攻击流程处理。
				return InteractionResult.PASS;
			}

			// 经由原版「伤害 → 死亡」流程一击必杀，随后横扫视野锥形范围。
			Combat.kill(serverPlayer, serverLevel, target, tool);
			serverPlayer.causeFoodExhaustion(0.1F);
			serverPlayer.resetAttackStrengthTicker();
			RangeKill.killInCone(serverPlayer, serverLevel, tool, target);
			return InteractionResult.SUCCESS;
		});
	}

	private static void registerPassiveEffects() {
		// 背包中携带神化（T3）工具：免疫一切伤害与死亡（攻击、虚空、/kill 等）。
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((var entity, var _, var _) -> ToolBuffs.allowDamage(entity));
		// 携带神化（T3）工具：不掉饥饿值 + 创造模式式飞行（由 ServerPlayerTickMixin 在每个玩家 tick 应用）。
		ServerPlayConnectionEvents.DISCONNECT.register((var listener, var _) -> ToolBuffs.onDisconnect(listener.player));
	}

	private static void registerNetworking() {
		PayloadTypeRegistry.serverboundPlay().register(UpdateConfigPayload.TYPE, UpdateConfigPayload.STREAM_CODEC);
		PayloadTypeRegistry.serverboundPlay().register(RangeKillPayload.TYPE, RangeKillPayload.STREAM_CODEC);

		ServerPlayNetworking.registerGlobalReceiver(UpdateConfigPayload.TYPE, (var payload, var context) -> {
			var player = context.player();
			var stack = player.getMainHandItem();
			if (!(stack.getItem() instanceof UniversalToolItem)) {
				return;
			}
			// 服务端将所有设置限幅到工具阶段允许的范围内。
			var tier = ToolTier.getTier(stack);
			ToolSettings.set(stack, tier.sanitize(payload.toSettings()));
			UniversalToolItem.setSilkTouch(stack, payload.silkTouch() && tier.canConfigureMining(), player.level().registryAccess());
			player.containerMenu.broadcastChanges();
		});

		ServerPlayNetworking.registerGlobalReceiver(RangeKillPayload.TYPE, (var _, var context) -> {
			var player = context.player();
			if (!(player.level() instanceof ServerLevel serverLevel) || player.isSpectator()) {
				return;
			}
			var stack = player.getMainHandItem();
			if (!(stack.getItem() instanceof UniversalToolItem) || !ToolTier.effective(stack).rangeKill()) {
				return;
			}
			RangeKill.killInCone(player, serverLevel, stack, null);
			player.resetAttackStrengthTicker();
			player.causeFoodExhaustion(0.1F);
		});
	}
}
