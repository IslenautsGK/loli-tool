package seele.loli.logic;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import seele.loli.item.ToolTier;
import seele.loli.mixin.LivingEntityAccessor;

/** 氪金萝莉共用的分层一击必杀流程。 */
public final class Combat {
	private Combat() {
	}

	/**
	 * 分层击杀生物：优先走原版「伤害 → 死亡」流程以保留战利品表、经验、死亡消息、进度与死亡动画；
	 * 若目标免疫常规伤害，则依次使用玩家归属的 genericKill、清空通用免疫层并直接触发死亡，
	 * 最后以强制移除作为兜底。所有手段均为通用机制，不针对任何特定模组、实体类型或 ID。
	 * 开启击杀自动熔炼时，死亡生物掉落的每件具有熔炉配方的物品都会被替换为熔炼产物
	 * （例如生肉变为熟肉）。
	 */
	public static void kill(ServerPlayer player, ServerLevel level, LivingEntity target, ItemStack tool) {
		if (target.isRemoved() || isDead(target)) {
			return;
		}
		var smeltDrops = ToolTier.effective(tool).mobAutoSmelt();
		if (smeltDrops) {
			MobDropSmelter.begin(level);
		}
		try {
			var playerAttack = level.damageSources().playerAttack(player);
			target.hurtServer(level, playerAttack, 1.0E9F);
			if (!hasFinishedDying(target)) {
				var killSource = new DamageSource(level.damageSources().genericKill().typeHolder(), player, player);
				target.hurtServer(level, killSource, Float.MAX_VALUE);
				if (!hasFinishedDying(target)) {
					forceKill(player, level, target, killSource);
				}
			}
		} finally {
			if (smeltDrops) {
				MobDropSmelter.end();
			}
		}
		tool.hurtEnemy(target, player);
	}

	/** 读取原版死亡标记，判断目标是否已经真正进入死亡流程。 */
	private static boolean isDead(LivingEntity target) {
		return ((LivingEntityAccessor) (Object) target).loli$isDead();
	}

	/**
	 * 玩家使用独立的重生流程，其覆写的 die 不会写入 dead 标记，
	 * 因此以生命值是否归零判断原版死亡流程是否已触发，避免重复执行死亡处理。
	 */
	private static boolean hasFinishedDying(LivingEntity target) {
		if (target instanceof Player) {
			return target.isDeadOrDying();
		}
		return isDead(target) || target.isRemoved();
	}

	/**
	 * 通用绝对致死：无视无敌、伤害冷却、伤害吸收与状态效果，写入致死生命值并直接进入死亡流程。
	 * 若目标的自定义死亡逻辑仍拦截死亡，则继续尝试通用击杀、通用移除，最终直接强制移除。
	 */
	private static void forceKill(ServerPlayer player, ServerLevel level, LivingEntity target, DamageSource source) {
		if (target instanceof Player targetPlayer && ToolBuffs.isCarried(targetPlayer)) {
			// 神化祝福的绝对防御优先于本模组自身的秒杀流程，避免清空其状态效果等副作用。
			return;
		}
		target.setInvulnerableTime(0);
		target.setPermanentlyInvulnerable(false);
		target.damageCooldownTime = 0;
		target.setAbsorptionAmount(0.0F);
		target.removeAllEffects();
		// 确保直接死亡流程仍将掉落与经验归属到击杀玩家。
		target.setLastHurtByPlayer(player, 100);
		target.setLastHurtByMob(player);
		target.setHealth(0.0F);
		target.die(source);
		if (target instanceof Player) {
			if (!target.isDeadOrDying()) {
				target.hurtServer(level, source, Float.MAX_VALUE);
			}
			return;
		}
		if (!isDead(target) && !target.isRemoved()) {
			target.hurtServer(level, source, Float.MAX_VALUE);
		}
		if (!isDead(target) && !target.isRemoved()) {
			target.remove(Entity.RemovalReason.KILLED);
		}
		if (!target.isRemoved()) {
			target.setRemoved(Entity.RemovalReason.KILLED);
		}
	}
}
