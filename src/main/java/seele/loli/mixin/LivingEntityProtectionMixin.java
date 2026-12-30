package seele.loli.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import seele.loli.logic.ToolBuffs;

/**
 * 携带神化氪金萝莉的玩家免疫所有通用致死入口：
 * 直接写入致死生命值、/kill 或生物击杀、以及以致死原因调用 remove。
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityProtectionMixin {
	@ModifyVariable(method = "setHealth", at = @At("HEAD"), argsOnly = true)
	private float loli$preventLethalHealth(float health) {
		if ((!Float.isFinite(health) || health <= 0.0F)
				&& (Object) this instanceof ServerPlayer player
				&& ToolBuffs.isCarried(player)) {
			return ToolBuffs.safeMaxHealth(player);
		}
		return health;
	}

	@Inject(method = "die", at = @At("HEAD"), cancellable = true)
	private void loli$preventDeath(DamageSource source, CallbackInfo ci) {
		if ((Object) this instanceof ServerPlayer player && ToolBuffs.isCarried(player)) {
			ToolBuffs.restoreAfterLethal(player);
			ci.cancel();
		}
	}

	@Inject(method = "kill", at = @At("HEAD"), cancellable = true)
	private void loli$preventKill(ServerLevel level, CallbackInfo ci) {
		if ((Object) this instanceof ServerPlayer player && ToolBuffs.isCarried(player)) {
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
