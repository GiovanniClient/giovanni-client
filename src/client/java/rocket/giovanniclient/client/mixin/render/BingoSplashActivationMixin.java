package rocket.giovanniclient.client.mixin.render;

import net.minecraft.client.player.ItemActivation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import rocket.giovanniclient.client.features.misc.BingoSplashAlerts;

@Mixin(ItemActivation.class)
public abstract class BingoSplashActivationMixin {
    @ModifyConstant(method = "activate", constant = @Constant(intValue = 40))
    private int giovanni$splashDuration(int vanillaDuration, ItemStack item) {
        return BingoSplashAlerts.isSplashAnimation(item) ? BingoSplashAlerts.SPLASH_ANIMATION_TICKS : vanillaDuration;
    }
}
