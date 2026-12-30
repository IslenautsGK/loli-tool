package seele.loli.logic;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import seele.loli.item.ToolTier;
import seele.loli.item.UniversalToolItem;

/**
 * 玩家在背包任意位置（主背包、快捷栏或副手）携带万能工具时获得的被动效果：
 * 免疫一切伤害与死亡、不消耗饥饿值，以及创造模式式的飞行。
 */
public final class ToolBuffs {
	private static final int MAX_FOOD = 20;
	private static final float MIN_SATURATION = 5.0F;
	/** 由本模组授予飞行能力的玩家（以免误收回创造模式或其他来源的飞行）。 */
	private static final Set<UUID> FLIGHT_GRANTED = new HashSet<>();

	private ToolBuffs() {
	}

	/** 返回玩家携带的神化（T3）万能工具；没有则返回 null。 */
	public static @Nullable ItemStack findCarriedTool(Player player) {
		var inventory = player.getInventory();
		for (var slot = 0; slot < inventory.getContainerSize(); slot++) {
			var stack = inventory.getItem(slot);
			if (stack.getItem() instanceof UniversalToolItem && ToolTier.getTier(stack).hasBlessing()) {
				return stack;
			}
		}
		return null;
	}

	public static boolean isCarried(Player player) {
		return findCarriedTool(player) != null;
	}

	/** ServerLivingEntityEvents.ALLOW_DAMAGE：携带者不受任何伤害（攻击、虚空、/kill 等）。 */
	public static boolean allowDamage(LivingEntity entity) {
		return !(entity instanceof Player player && isCarried(player));
	}

	public static void tick(ServerPlayer player) {
		var uuid = player.getUUID();
		if (isCarried(player)) {
			keepFed(player);
			grantFlight(player, uuid);
		} else {
			revokeFlight(player, uuid);
		}
	}

	private static void keepFed(ServerPlayer player) {
		var food = player.getFoodData();
		if (food.getFoodLevel() < MAX_FOOD) {
			food.setFoodLevel(MAX_FOOD);
		}
		if (food.getSaturationLevel() < MIN_SATURATION) {
			food.setSaturation(MIN_SATURATION);
		}
	}

	private static void grantFlight(ServerPlayer player, UUID uuid) {
		var abilities = player.getAbilities();
		if (!abilities.mayfly) {
			abilities.mayfly = true;
			player.onUpdateAbilities();
			FLIGHT_GRANTED.add(uuid);
		}
	}

	private static void revokeFlight(ServerPlayer player, UUID uuid) {
		if (!FLIGHT_GRANTED.remove(uuid) || player.isCreative() || player.isSpectator()) {
			return;
		}
		var abilities = player.getAbilities();
		abilities.mayfly = false;
		abilities.flying = false;
		player.onUpdateAbilities();
	}

	public static void onDisconnect(ServerPlayer player) {
		FLIGHT_GRANTED.remove(player.getUUID());
	}
}
