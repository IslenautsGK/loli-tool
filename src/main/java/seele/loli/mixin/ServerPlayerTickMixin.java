package seele.loli.mixin;

import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import seele.loli.logic.ToolBuffs;

/** 在每个玩家 tick 中应用氪金萝莉的被动效果（不掉饥饿值、飞行）。 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerTickMixin {
	@Inject(method = "tick", at = @At("TAIL"))
	private void loli$applyToolBuffs(CallbackInfo ci) {
		ToolBuffs.tick((ServerPlayer) (Object) this);
	}
}
