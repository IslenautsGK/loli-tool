package seele.loli.logic;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Shared one-hit kill pipeline of the universal tool. */
public final class Combat {
	private Combat() {
	}

	/**
	 * Kills a living entity through the vanilla damage -> death pipeline (loot table, experience,
	 * death message, advancements, death animation...). Damage-immune / damage-capped mobs are
	 * finished with a player-attributed genericKill that still runs the normal death routine.
	 */
	public static void kill(ServerPlayer player, ServerLevel level, LivingEntity target, ItemStack tool) {
		if (!target.isAlive()) {
			return;
		}
		var source = level.damageSources().playerAttack(player);
		target.hurtServer(level, source, 1.0E9F);
		if (target.isAlive() && !(target instanceof Player)) {
			var killSource = new DamageSource(level.damageSources().genericKill().typeHolder(), player, player);
			target.hurtServer(level, killSource, Float.MAX_VALUE);
			if (target.isAlive()) {
				target.kill(level);
			}
		}
		tool.hurtEnemy(target, player);
	}
}
