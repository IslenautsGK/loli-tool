package seele.loli.logic;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import seele.loli.item.UniversalToolItem;

/**
 * Passive effects granted while a player carries the universal tool anywhere in the inventory
 * (main inventory, hotbar or offhand): immunity to all damage and death, no hunger drain,
 * and creative-style flight.
 */
public final class ToolBuffs {
	private static final int MAX_FOOD = 20;
	private static final float MIN_SATURATION = 5.0F;
	/** Players whose flight ability was granted by this mod (so we never revoke creative/other flight). */
	private static final Set<UUID> FLIGHT_GRANTED = new HashSet<>();

	private ToolBuffs() {
	}

	/** Returns the carried universal tool (inventory, hotbar, armor slots or offhand), or null if none. */
	public static @Nullable ItemStack findCarriedTool(Player player) {
		Inventory inventory = player.getInventory();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (stack.getItem() instanceof UniversalToolItem) {
				return stack;
			}
		}
		return null;
	}

	public static boolean isCarried(Player player) {
		return findCarriedTool(player) != null;
	}

	/** ServerLivingEntityEvents.ALLOW_DAMAGE: carriers take no damage at all (attacks, void, /kill, ...). */
	public static boolean allowDamage(LivingEntity entity) {
		return !(entity instanceof Player player && isCarried(player));
	}

	public static void tick(ServerPlayer player) {
		UUID uuid = player.getUUID();
		if (isCarried(player)) {
			keepFed(player);
			grantFlight(player, uuid);
		} else {
			revokeFlight(player, uuid);
		}
	}

	private static void keepFed(ServerPlayer player) {
		FoodData food = player.getFoodData();
		if (food.getFoodLevel() < MAX_FOOD) {
			food.setFoodLevel(MAX_FOOD);
		}
		if (food.getSaturationLevel() < MIN_SATURATION) {
			food.setSaturation(MIN_SATURATION);
		}
	}

	private static void grantFlight(ServerPlayer player, UUID uuid) {
		Abilities abilities = player.getAbilities();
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
		Abilities abilities = player.getAbilities();
		abilities.mayfly = false;
		abilities.flying = false;
		player.onUpdateAbilities();
	}

	public static void onDisconnect(ServerPlayer player) {
		FLIGHT_GRANTED.remove(player.getUUID());
	}
}
