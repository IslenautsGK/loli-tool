package seele.loli.logic;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import seele.loli.item.ToolTier;

/**
 * 击杀玩家视野前方锥形范围内的所有生物。锥形从玩家眼睛位置出发，
 * 长度为配置值（单位：格），并在最远端达到配置的宽度（半径）。
 */
public final class RangeKill {
	private RangeKill() {
	}

	/**
	 * 击杀锥形范围内的所有生物，跳过 {@code exclude}（通常是已被直接击杀的目标实体）。
	 * 范围击杀未开启时不执行任何操作。
	 */
	public static void killInCone(ServerPlayer player, ServerLevel level, ItemStack tool, @Nullable Entity exclude) {
		var settings = ToolTier.effective(tool);
		if (!settings.rangeKill()) {
			return;
		}
		var eye = player.getEyePosition();
		var look = player.getViewVector(1.0F);
		var length = settings.killLength();
		var width = settings.killWidth();
		var search = new AABB(eye.x - length, eye.y - length, eye.z - length,
				eye.x + length, eye.y + length, eye.z + length);
		var candidates = level.getEntities(player, search,
				entity -> entity instanceof LivingEntity living && living.isAlive() && !living.isSpectator()
						&& entity != exclude && !living.skipAttackInteraction(player));
		for (var entity : candidates) {
			if (entity instanceof LivingEntity living && inCone(eye, look, length, width, living)) {
				Combat.kill(player, level, living, tool);
			}
		}
	}

	private static boolean inCone(Vec3 eye, Vec3 look, int length, int width, LivingEntity entity) {
		var offset = entity.getBoundingBox().getCenter().subtract(eye);
		var along = offset.dot(look);
		if (along <= 0.0 || along > length) {
			return false;
		}
		var perpendicularSqr = offset.lengthSqr() - along * along;
		// 锥形半径从眼睛处的 0 线性增长到最远端的 width。
		var allowed = width * (along / length) + entity.getBbWidth() * 0.5;
		return perpendicularSqr <= allowed * allowed;
	}
}
