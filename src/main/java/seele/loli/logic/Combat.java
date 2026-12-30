package seele.loli.logic;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import seele.loli.item.ToolSettings;

/** Shared one-hit kill pipeline of the universal tool. */
public final class Combat {
	private Combat() {
	}

	/**
	 * Kills a living entity through the vanilla damage -> death pipeline (loot table, experience,
	 * death message, advancements, death animation...). Damage-immune / damage-capped mobs are
	 * finished with a player-attributed genericKill that still runs the normal death routine.
	 * With mob auto smelt enabled, every item drop of the dying entity that has a furnace recipe is
	 * replaced by its smelted result (e.g. raw meat becomes cooked meat).
	 */
	public static void kill(ServerPlayer player, ServerLevel level, LivingEntity target, ItemStack tool) {
		if (!target.isAlive()) {
			return;
		}
		var smeltDrops = ToolSettings.get(tool).mobAutoSmelt();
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
