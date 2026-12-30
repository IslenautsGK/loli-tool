package seele.loli.logic;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import seele.loli.item.ToolTier;
import seele.loli.item.UniversalToolItem;
import seele.loli.mixin.LivingEntityAccessor;

/**
 * 玩家在背包任意位置（主背包、快捷栏或副手）携带氪金萝莉时获得的被动效果：
 * 免疫一切伤害与死亡（含致死生命值写入、/kill 与强制移除）、不消耗饥饿值，
 * 以及创造模式式的飞行与无敌状态。
 */
public final class ToolBuffs {
	private static final int MAX_FOOD = 20;
	private static final float MIN_SATURATION = 5.0F;
	/** 由本模组授予飞行能力的玩家（以免误收回创造模式或其他来源的飞行）。 */
	private static final Set<UUID> FLIGHT_GRANTED = new HashSet<>();
	/** 由本模组授予创造模式式无敌状态的玩家。 */
	private static final Set<UUID> INVULNERABLE_GRANTED = new HashSet<>();

	private ToolBuffs() {
	}

	/** 返回玩家携带的神化（T3）氪金萝莉；没有则返回 null。 */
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

	/** ServerLivingEntityEvents.ALLOW_DEATH：携带者不会被任何入侵式死亡事件杀死。 */
	public static boolean allowDeath(LivingEntity entity) {
		if (entity instanceof Player player && isCarried(player)) {
			// 该事件只阻止 die 调用，生命值此时可能已归零，立即恢复以免玩家停留在濒死状态。
			restoreAfterLethal(player);
			return false;
		}
		return true;
	}

	/** 该移除原因是否属于致死/强制抹除类移除。 */
	public static boolean isLethalRemoval(Entity.RemovalReason reason) {
		return reason == Entity.RemovalReason.KILLED || reason == Entity.RemovalReason.DISCARDED;
	}

	/** 安全的最大生命值，供抵抗致死生命值写入时恢复使用。 */
	public static float safeMaxHealth(Player player) {
		var max = player.getMaxHealth();
		return Float.isFinite(max) && max > 0.0F ? max : 1.0F;
	}

	/** 在死亡入口被拦截后恢复玩家的生存状态。 */
	public static void restoreAfterLethal(Player player) {
		var accessor = (LivingEntityAccessor) (Object) player;
		accessor.loli$setDead(false);
		player.setHealth(safeMaxHealth(player));
		player.deathTime = 0;
		player.clearFire();
		player.setTicksFrozen(0);
	}

	public static void tick(ServerPlayer player) {
		var uuid = player.getUUID();
		if (isCarried(player)) {
			keepFed(player);
			keepAlive(player);
			grantFlight(player, uuid);
			grantInvulnerable(player, uuid);
		} else {
			revokeFlight(player, uuid);
			revokeInvulnerable(player, uuid);
		}
	}

	private static void keepAlive(ServerPlayer player) {
		var max = safeMaxHealth(player);
		if (!(player.getHealth() >= max)) {
			player.setHealth(max);
		}
		var accessor = (LivingEntityAccessor) (Object) player;
		if (accessor.loli$isDead()) {
			accessor.loli$setDead(false);
		}
		if (player.deathTime != 0) {
			player.deathTime = 0;
		}
		if (player.isOnFire()) {
			player.clearFire();
		}
		if (player.getTicksFrozen() > 0) {
			player.setTicksFrozen(0);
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

	private static void grantInvulnerable(ServerPlayer player, UUID uuid) {
		var abilities = player.getAbilities();
		if (!abilities.invulnerable) {
			abilities.invulnerable = true;
			player.onUpdateAbilities();
			INVULNERABLE_GRANTED.add(uuid);
		}
	}

	private static void revokeInvulnerable(ServerPlayer player, UUID uuid) {
		if (!INVULNERABLE_GRANTED.remove(uuid) || player.isCreative() || player.isSpectator()) {
			return;
		}
		player.getAbilities().invulnerable = false;
		player.onUpdateAbilities();
	}

	public static void onDisconnect(ServerPlayer player) {
		var uuid = player.getUUID();
		// 断开连接事件早于玩家数据保存：收回由本模组授予的能力，避免无敌/飞行标记被写入存档，
		// 导致下次登录（若已失去工具）无法正常收回。
		if (INVULNERABLE_GRANTED.remove(uuid) && !player.isCreative() && !player.isSpectator()) {
			player.getAbilities().invulnerable = false;
		}
		if (FLIGHT_GRANTED.remove(uuid) && !player.isCreative() && !player.isSpectator()) {
			var abilities = player.getAbilities();
			abilities.mayfly = false;
			abilities.flying = false;
		}
	}
}
