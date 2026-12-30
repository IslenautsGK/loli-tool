package seele.loli.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import seele.loli.logic.ToolBuffs;

/** 在 Player 的死亡与移除入口上拦截携带神化氪金萝莉的玩家。 */
@Mixin(Player.class)
public abstract class PlayerProtectionMixin {
	@Inject(method = "die", at = @At("HEAD"), cancellable = true)
	private void loli$preventDeath(DamageSource source, CallbackInfo ci) {
		if ((Object) this instanceof ServerPlayer player && ToolBuffs.isCarried(player)) {
			ToolBuffs.restoreAfterLethal(player);
			ci.cancel();
		}
	}

	@Inject(method = "remove", at = @At("HEAD"), cancellable = true)
	private void loli$preventLethalRemoval(Entity.RemovalReason reason, CallbackInfo ci) {
		if ((Object) this instanceof ServerPlayer player
				&& ToolBuffs.isCarried(player)
				&& ToolBuffs.isLethalRemoval(reason)) {
			ci.cancel();
		}
	}
}
