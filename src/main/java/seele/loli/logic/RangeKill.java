package seele.loli.logic;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import seele.loli.item.ToolSettings;

/**
 * Kills every living entity inside a cone in front of the player's view. The cone starts at the
 * player's eyes, has the configured length in blocks and reaches the configured width (radius)
 * at its far end.
 */
public final class RangeKill {
	private RangeKill() {
	}

	/**
	 * Kills all living entities in the cone, skipping {@code exclude} (usually the directly attacked
	 * entity, which was already killed). Does nothing when range kill is disabled.
	 */
	public static void killInCone(ServerPlayer player, ServerLevel level, ItemStack tool, @Nullable Entity exclude) {
		var settings = ToolSettings.get(tool);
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
		// The cone radius grows linearly from 0 at the eyes to "width" at the far end.
		var allowed = width * (along / length) + entity.getBbWidth() * 0.5;
		return perpendicularSqr <= allowed * allowed;
	}
}
