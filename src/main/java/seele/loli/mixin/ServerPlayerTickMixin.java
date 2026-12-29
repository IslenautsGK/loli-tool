package seele.loli.mixin;

import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import seele.loli.logic.ToolBuffs;

/** Applies the universal tool's passive effects (no hunger drain, flight) once per player tick. */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerTickMixin {
	@Inject(method = "tick", at = @At("TAIL"))
	private void loli$applyToolBuffs(CallbackInfo ci) {
		ToolBuffs.tick((ServerPlayer) (Object) this);
	}
}
