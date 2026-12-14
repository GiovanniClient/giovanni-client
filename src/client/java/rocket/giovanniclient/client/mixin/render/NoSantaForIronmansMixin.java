package rocket.giovanniclient.client.mixin.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rocket.giovanniclient.client.config.ConfigManager;

@Mixin(LevelExtractor.class)
public abstract class NoSantaForIronmansMixin {
    @Inject(method = "isEntityVisible", at = @At("HEAD"), cancellable = true)
    private void giovanni$hideGiftRecipients(Entity entity, Frustum frustum, double x, double y, double z, float partialTick,
                                             long gameTime, CallbackInfoReturnable<Boolean> cir) {
        if (!(entity instanceof Player player)) {
            return;
        }

        var config = ConfigManager.getConfig();
        if (config == null || config.miscConfig == null || !config.miscConfig.NO_SANTA_FOR_IRONMANS) {
            return;
        }

        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (localPlayer == null || player == localPlayer || !localPlayer.isHolding(
                stack -> !stack.isEmpty() && stack.getHoverName().getString().contains("Gift"))) {
            return;
        }

        String nametag = player.getDisplayName().getString();
        if (nametag.indexOf('♲') >= 0 || nametag.indexOf('Ⓑ') >= 0) {
            cir.setReturnValue(false);
        }
    }
}
