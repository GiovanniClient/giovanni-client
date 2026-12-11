package rocket.giovanniclient.client.mixin.render;

import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rocket.giovanniclient.client.config.ConfigManager;

@Mixin(ScreenEffectRenderer.class)
public class NoCameraOverlaysMixin {
    @Inject(method = {"submitFire", "submitBlockSprite"}, at = @At("HEAD"), cancellable = true)
    private static void giovanni$hideCameraOverlay(CallbackInfo ci) {
        if (ConfigManager.getConfig().rc.cameraAccordion.NO_CAMERA_OVERLAYS) ci.cancel();
    }
}
