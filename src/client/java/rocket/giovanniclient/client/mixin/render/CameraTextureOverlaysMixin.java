package rocket.giovanniclient.client.mixin.render;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import rocket.giovanniclient.client.config.ConfigManager;
import rocket.giovanniclient.client.features.render.RenderConfig.CameraAccordion;

@Mixin(Hud.class)
public class CameraTextureOverlaysMixin {
    @Shadow
    @Final
    private static Identifier POWDER_SNOW_OUTLINE_LOCATION;

    @WrapWithCondition(
            method = "extractCameraOverlays",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractTextureOverlay(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/resources/Identifier;F)V")
    )
    private boolean giovanni$shouldRenderOverlay(Hud instance, GuiGraphicsExtractor graphics, Identifier texture, float alpha) {
        CameraAccordion config = ConfigManager.getConfig().rc.cameraAccordion;
        if (config.NO_FREEZE_OVERLAY && POWDER_SNOW_OUTLINE_LOCATION.equals(texture)) {
            return false;
        }

        return !config.NO_CAMERA_OVERLAYS || !texture.getPath().contains("pumpkinblur");
    }
}
