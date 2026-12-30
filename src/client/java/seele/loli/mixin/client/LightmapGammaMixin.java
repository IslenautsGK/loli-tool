package seele.loli.mixin.client;

import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import seele.loli.client.NightVision;

/**
 * Raises the lightmap brightness to the configured gamma value while the universal tool's night
 * vision is enabled, equivalent to setting the vanilla gamma option to that value (e.g. 15).
 */
@Mixin(LightmapRenderStateExtractor.class)
public abstract class LightmapGammaMixin {
	@Inject(method = "extract", at = @At("TAIL"))
	private void loli$applyNightVision(LightmapRenderState renderState, float partialTicks, CallbackInfo ci) {
		var gamma = NightVision.gamma();
		if (gamma > 0.0F) {
			renderState.brightness = Math.max(renderState.brightness, gamma);
		}
	}
}
