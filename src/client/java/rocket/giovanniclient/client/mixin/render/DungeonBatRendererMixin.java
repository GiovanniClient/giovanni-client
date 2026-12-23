package rocket.giovanniclient.client.mixin.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rocket.giovanniclient.client.config.ConfigManager;
import rocket.giovanniclient.client.features.dungeons.DungeonConfig;
import rocket.giovanniclient.client.util.PlayerLocator;

@Mixin(LivingEntityRenderer.class)
public abstract class DungeonBatRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At("RETURN"))
    private void giovanni$applyDungeonBatOptions(LivingEntity entity, LivingEntityRenderState state, float tickProgress,
                                               CallbackInfo ci) {
        var options = giovanni$getDungeonBatOptions(entity);
        if (options == null) return;

        state.scale *= options.modelSize;
        if (options.esp) state.outlineColor = 0xFFA020F0;
    }

    @Inject(method = "getBoundingBoxForCulling(Lnet/minecraft/world/entity/LivingEntity;F)Lnet/minecraft/world/phys/AABB;",
            at = @At("RETURN"), cancellable = true)
    private void giovanni$expandDungeonBatCullingBounds(LivingEntity entity, float tickProgress,
                                                       CallbackInfoReturnable<AABB> cir) {
        var options = giovanni$getDungeonBatOptions(entity);
        if (options == null || options.modelSize == 1) return;

        // Keep enlarged wings visible near the edge of the camera frustum.
        AABB bounds = cir.getReturnValue();
        cir.setReturnValue(bounds.inflate(bounds.getYsize() * (options.modelSize - 1)));
    }

    @Unique
    private static DungeonConfig.BatOptions giovanni$getDungeonBatOptions(LivingEntity entity) {
        if (!(entity instanceof Bat)) return null;

        var config = ConfigManager.getConfig();
        if (config == null) return null;
        var options = config.dungeon.bats;
        if (!options.esp && options.modelSize == 1) return null;

        Minecraft client = Minecraft.getInstance();
        if (entity.level() != client.level) return null;
        String area = PlayerLocator.getPokedexArea(client);
        return PlayerLocator.isCatacombsPokedexArea(area) || "Catacombs".equalsIgnoreCase(area) ? options : null;
    }
}
