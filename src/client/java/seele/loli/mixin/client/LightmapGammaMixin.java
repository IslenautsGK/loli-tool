package seele.loli.mixin.client;

import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import seele.loli.client.NightVision;

/**
 * 氪金萝莉的夜视开启时，将光照贴图亮度提升到配置的 gamma 值，
 * 效果等同于把原版 gamma 选项设为该值（例如 15）。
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
