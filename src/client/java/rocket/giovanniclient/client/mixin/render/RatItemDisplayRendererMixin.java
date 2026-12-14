package rocket.giovanniclient.client.mixin.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.DisplayEntityRenderState;
import net.minecraft.client.renderer.entity.state.ItemDisplayEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rocket.giovanniclient.client.features.render.RatRenderStateAccess;
import rocket.giovanniclient.client.features.render.RatReplacer;
import rocket.giovanniclient.client.features.render.GlbRatModel;

@Mixin(DisplayRenderer.class)
public abstract class RatItemDisplayRendererMixin extends EntityRenderer<Display, DisplayEntityRenderState> {
    protected RatItemDisplayRendererMixin(EntityRendererProvider.Context context) {
        super(context);
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Display;Lnet/minecraft/client/renderer/entity/state/DisplayEntityRenderState;F)V", at = @At("RETURN"))
    private void giovanni$markRatReplacement(Display display, DisplayEntityRenderState state, float tickProgress, CallbackInfo ci) {
        if (!(state instanceof ItemDisplayEntityRenderState)) return;
        boolean replace = RatReplacer.shouldReplace(display);
        ((RatRenderStateAccess) state).giovanni$setRatReplacement(replace);
        if (replace) state.outlineColor = RatReplacer.outlineColor(display, state.outlineColor);
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/DisplayEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At("HEAD"), cancellable = true)
    private void giovanni$submitRat(DisplayEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
        if (state instanceof ItemDisplayEntityRenderState && ((RatRenderStateAccess) state).giovanni$isRatReplacement()
                && GlbRatModel.submit(collector, poseStack, state.entityYRot, 0.0f, state.outlineColor)) {
            super.submit(state, poseStack, collector, camera);
            ci.cancel();
        }
    }
}
