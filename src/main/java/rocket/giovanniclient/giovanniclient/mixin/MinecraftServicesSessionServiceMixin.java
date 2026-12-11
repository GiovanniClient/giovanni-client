package rocket.giovanniclient.giovanniclient.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.authlib.services.MinecraftServicesSessionService;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import rocket.giovanniclient.giovanniclient.config.ClientConfigState;

@Mixin(value = MinecraftServicesSessionService.class, remap = false)
public abstract class MinecraftServicesSessionServiceMixin {
    @WrapOperation(method = "unpackTextures", at = @At(value = "INVOKE",
            target = "Lorg/slf4j/Logger;error(Ljava/lang/String;Ljava/lang/Throwable;)V"))
    private void giovanni$logMalformedTexturePayload(Logger logger, String message, Throwable error,
                                                      Operation<Void> original) {
        if (ClientConfigState.suppressYggdrasilWarnings) {
            logger.debug(message, error);
        } else {
            original.call(logger, message, error);
        }
    }

    @WrapOperation(method = "unpackTextures", at = @At(value = "INVOKE",
            target = "Lorg/slf4j/Logger;error(Ljava/lang/String;Ljava/lang/Object;)V"))
    private void giovanni$logInvalidTextureUrl(Logger logger, String message, Object url, Operation<Void> original) {
        if (ClientConfigState.suppressYggdrasilWarnings) {
            logger.debug(message, url);
        } else {
            original.call(logger, message, url);
        }
    }
}
