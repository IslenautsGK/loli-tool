package seele.loli.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import seele.loli.logic.ToolBuffs;

/**
 * 携带神化氪金萝莉的玩家不会被致死或丢弃原因强制移出世界。
 * 仅拦截通用的 KILLED / DISCARDED 移除原因，不针对任何特定模组或实体。
 */
@Mixin(Entity.class)
public abstract class EntityProtectionMixin {
	@Inject(method = "setRemoved", at = @At("HEAD"), cancellable = true)
	private void loli$preventForcedRemoval(Entity.RemovalReason reason, CallbackInfo ci) {
		if ((Object) this instanceof ServerPlayer player
				&& ToolBuffs.isCarried(player)
				&& ToolBuffs.isLethalRemoval(reason)) {
			ci.cancel();
		}
	}
}
