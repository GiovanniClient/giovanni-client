package rocket.giovanniclient.giovanniclient.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.authlib.services.MinecraftServicesKeyInfo;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import rocket.giovanniclient.giovanniclient.config.ClientConfigState;

@Mixin(value = MinecraftServicesKeyInfo.class, remap = false)
public abstract class MinecraftServicesKeyInfoMixin {
    @WrapOperation(method = "validateProperty", at = @At(value = "INVOKE",
            target = "Lorg/slf4j/Logger;error(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;)V"))
    private void giovanni$logInvalidPropertySignature(Logger logger, String message, Object property,
                                                       Object error, Operation<Void> original) {
        if (ClientConfigState.suppressYggdrasilWarnings) {
            logger.debug(message, property, error);
        } else {
            original.call(logger, message, property, error);
        }
    }
}
