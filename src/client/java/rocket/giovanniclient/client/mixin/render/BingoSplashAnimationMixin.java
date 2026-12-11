package rocket.giovanniclient.client.mixin.render;

import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import rocket.giovanniclient.client.features.misc.BingoSplashAlerts;

@Mixin(ScreenEffectRenderer.class)
public abstract class BingoSplashAnimationMixin {
    @ModifyConstant(method = "renderItemActivationAnimation", constant = @Constant(intValue = 40))
    private int giovanni$splashDuration(int vanillaDuration, PlayerRenderState playerState) {
        return giovanni$isSplashAnimation(playerState) ? BingoSplashAlerts.SPLASH_ANIMATION_TICKS : vanillaDuration;
    }

    @ModifyConstant(method = "renderItemActivationAnimation", constant = @Constant(floatValue = 40.0F))
    private float giovanni$splashProgressDuration(float vanillaDuration, PlayerRenderState playerState) {
        return giovanni$isSplashAnimation(playerState) ? BingoSplashAlerts.SPLASH_ANIMATION_TICKS : vanillaDuration;
    }

    @Unique
    private static boolean giovanni$isSplashAnimation(PlayerRenderState playerState) {
        return playerState.itemActivation != null && BingoSplashAlerts.isSplashAnimation(playerState.itemActivation.item);
    }
}
