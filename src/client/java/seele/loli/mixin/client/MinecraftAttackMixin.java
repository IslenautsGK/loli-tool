package seele.loli.mixin.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import seele.loli.item.ToolSettings;
import seele.loli.item.UniversalToolItem;
import seele.loli.network.RangeKillPayload;

/** Sends the cone range-kill request when the player left-clicks air while holding the tool. */
@Mixin(Minecraft.class)
public abstract class MinecraftAttackMixin {
	@Shadow
	private int missTime;
	@Shadow
	public @Nullable LocalPlayer player;
	@Shadow
	public @Nullable HitResult hitResult;

	@Inject(method = "startAttack", at = @At("HEAD"))
	private void loli$rangeKillOnAirClick(CallbackInfoReturnable<Boolean> cir) {
		if (this.missTime > 0 || this.player == null || this.hitResult == null
				|| this.hitResult.getType() != HitResult.Type.MISS || this.player.isHandsBusy() || this.player.isSpectator()) {
			return;
		}
		var stack = this.player.getMainHandItem();
		if (stack.getItem() instanceof UniversalToolItem && ToolSettings.get(stack).rangeKill()) {
			ClientPlayNetworking.send(RangeKillPayload.INSTANCE);
		}
	}
}
