package seele.loli.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import seele.loli.logic.ToolBuffs;

/** 拦截 ServerPlayer 覆写的 die，防止绕过 Player / LivingEntity 的死亡入口直接触发玩家死亡。 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerProtectionMixin {
	@Inject(method = "die", at = @At("HEAD"), cancellable = true)
	private void loli$preventDeath(DamageSource source, CallbackInfo ci) {
		if ((Object) this instanceof ServerPlayer player && ToolBuffs.isCarried(player)) {
			ToolBuffs.restoreAfterLethal(player);
			ci.cancel();
		}
	}
}
