package seele.loli.logic;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import seele.loli.item.ToolTier;

/** 万能工具共用的一击必杀流程。 */
public final class Combat {
	private Combat() {
	}

	/**
	 * 通过原版「伤害 → 死亡」流程击杀生物（战利品表、经验、死亡消息、进度、死亡动画等均正常触发）。
	 * 对免疫伤害或有伤害上限的生物，会补一次归属玩家的 genericKill，仍走正常死亡流程。
	 * 开启击杀自动熔炼时，死亡生物掉落的每件具有熔炉配方的物品都会被替换为熔炼产物
	 * （例如生肉变为熟肉）。
	 */
	public static void kill(ServerPlayer player, ServerLevel level, LivingEntity target, ItemStack tool) {
		if (!target.isAlive()) {
			return;
		}
		var smeltDrops = ToolTier.effective(tool).mobAutoSmelt();
		if (smeltDrops) {
			MobDropSmelter.begin(level);
		}
		try {
			var source = level.damageSources().playerAttack(player);
			target.hurtServer(level, source, 1.0E9F);
			if (target.isAlive() && !(target instanceof Player)) {
				var killSource = new DamageSource(level.damageSources().genericKill().typeHolder(), player, player);
				target.hurtServer(level, killSource, Float.MAX_VALUE);
				if (target.isAlive()) {
					target.kill(level);
				}
			}
		} finally {
			if (smeltDrops) {
				MobDropSmelter.end();
			}
		}
		tool.hurtEnemy(target, player);
	}
}
