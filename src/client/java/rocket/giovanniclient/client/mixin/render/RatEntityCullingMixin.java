package rocket.giovanniclient.client.mixin.render;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rocket.giovanniclient.client.features.render.GlbRatModel;
import rocket.giovanniclient.client.features.render.RatReplacer;

@Mixin(EntityRenderer.class)
public abstract class RatEntityCullingMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void giovanni$cullRat(Entity entity, Frustum frustum, double x, double y, double z, float tickProgress,
                                  CallbackInfoReturnable<Boolean> cir) {
        if (!RatReplacer.shouldReplace(entity)) return;
        if (!entity.shouldRender(x, y, z)) {
            cir.setReturnValue(false);
            return;
        }
        var position = entity.getPosition(tickProgress);
        float offset = entity instanceof ArmorStand ? GlbRatModel.ARMOR_STAND_OFFSET : 0.0f;
        cir.setReturnValue(GlbRatModel.isVisible(frustum, position.x(), position.y() + offset, position.z())
                && !RatReplacer.isHidden(entity));
    }
}
