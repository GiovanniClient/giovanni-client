package rocket.giovanniclient.client.mixin.render;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import rocket.giovanniclient.client.config.ConfigManager;

@Mixin(GameRenderer.class)
public abstract class NoNauseaMixin {
    @ModifyExpressionValue(
            method = "renderLevel",
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/state/level/PlayerRenderState;nauseaEffectIntensity:F")
    )
    private float giovanni$disableNausea(float nauseaEffectIntensity) {
        return ConfigManager.getConfig().rc.cameraAccordion.NO_NAUSEA ? 0.0F : nauseaEffectIntensity;
    }
}

