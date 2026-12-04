package rocket.giovanniclient.client.mixin.render;

import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import rocket.giovanniclient.client.features.misc.BingoSplashAlerts;

@Mixin(ScreenEffectRenderer.class)
public abstract class BingoSplashAnimationMixin {
    @Unique
    private static final int GIOVANNI_SPLASH_ANIMATION_TICKS = 80;

    @Shadow
    private ItemStack itemActivationItem;

    @ModifyConstant(method = {"displayItemActivation", "renderItemActivationAnimation"},
            constant = @Constant(intValue = 40))
    private int giovanni$splashDuration(int vanillaDuration) {
        return giovanni$isSplashAnimation() ? GIOVANNI_SPLASH_ANIMATION_TICKS : vanillaDuration;
    }

    @ModifyConstant(method = "renderItemActivationAnimation", constant = @Constant(floatValue = 40.0F))
    private float giovanni$splashProgressDuration(float vanillaDuration) {
        return giovanni$isSplashAnimation() ? GIOVANNI_SPLASH_ANIMATION_TICKS : vanillaDuration;
    }

    @Unique
    private boolean giovanni$isSplashAnimation() {
        return itemActivationItem != null
                && BingoSplashAlerts.SPLASH_ID.equals(itemActivationItem.get(DataComponents.ITEM_MODEL));
    }
}
