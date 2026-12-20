package rocket.giovanniclient.client.mixin.render;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rocket.giovanniclient.client.features.misc.NoSantaForIronmans;

@Mixin(LevelExtractor.class)
public abstract class NoSantaForIronmansMixin {
    @Inject(method = "isEntityVisible", at = @At("HEAD"), cancellable = true)
    private void giovanni$hideGiftRecipients(Entity entity, Frustum frustum, double x, double y, double z, float partialTick,
                                             long gameTime, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof Player player && NoSantaForIronmans.shouldHide(player)) {
            cir.setReturnValue(false);
        }
    }
}
