package rocket.giovanniclient.client.mixin.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.decoration.ArmorStand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rocket.giovanniclient.client.features.render.RatRenderStateAccess;
import rocket.giovanniclient.client.features.render.RatReplacer;
import rocket.giovanniclient.client.features.render.GlbRatModel;
import rocket.giovanniclient.client.features.render.HiddenStandRenderStateAccess;

@Mixin(ArmorStandRenderer.class)
public abstract class RatArmorStandRendererMixin extends EntityRenderer<ArmorStand, ArmorStandRenderState> {
    protected RatArmorStandRendererMixin(EntityRendererProvider.Context context) {
        super(context);
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/decoration/ArmorStand;Lnet/minecraft/client/renderer/entity/state/ArmorStandRenderState;F)V", at = @At("RETURN"))
    private void giovanni$markRatReplacement(ArmorStand armorStand, ArmorStandRenderState armorStandRenderState, float tickProgress, CallbackInfo ci) {
        boolean replace = RatReplacer.shouldReplace(armorStand);
        ((RatRenderStateAccess) armorStandRenderState).giovanni$setRatReplacement(replace);
        if (replace) armorStandRenderState.outlineColor = RatReplacer.outlineColor(armorStand, armorStandRenderState.outlineColor);
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/ArmorStandRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At("HEAD"), cancellable = true)
    private void giovanni$submitRat(ArmorStandRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
        if (!((RatRenderStateAccess) state).giovanni$isRatReplacement()
                || ((HiddenStandRenderStateAccess) state).giovanni$isHiddenStand()) return;

        if (GlbRatModel.submit(collector, poseStack, state.yRot, GlbRatModel.ARMOR_STAND_OFFSET, state.outlineColor)) {
            submitNameDisplay(state, poseStack, collector, camera);
            ci.cancel();
        }
    }
}
