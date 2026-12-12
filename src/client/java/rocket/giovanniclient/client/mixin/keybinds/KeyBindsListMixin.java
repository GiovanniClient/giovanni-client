package rocket.giovanniclient.client.mixin.keybinds;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.wimods.freecam.WiFreecam;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import rocket.giovanniclient.client.bootstrap.ClientKeybinds;

import java.util.ArrayList;
import java.util.List;

@Mixin(KeyBindsList.class)
public abstract class KeyBindsListMixin {

    @WrapOperation(
            method = "<init>(Lnet/minecraft/client/gui/screens/options/controls/KeyBindsScreen;Lnet/minecraft/client/Minecraft;)V",
            at = @At(value = "INVOKE", target = "Ljava/util/Arrays;sort([Ljava/lang/Object;)V"))
    private void giovanni$groupFreecamWithGiovanni(Object[] entries, Operation<Void> original) {
        original.call((Object) entries);
        KeyMapping[] mappings = (KeyMapping[]) entries;
        KeyMapping.Category freecam = WiFreecam.INSTANCE.getKeybinds().category;
        List<KeyMapping> ordered = new ArrayList<>(mappings.length);
        List<KeyMapping> freecamMappings = new ArrayList<>();
        int afterGiovanni = -1;

        for (KeyMapping mapping : mappings) {
            if (mapping.getCategory().equals(freecam)) {
                freecamMappings.add(mapping);
                continue;
            }
            ordered.add(mapping);
            if (mapping.getCategory().equals(ClientKeybinds.GIOVANNI)) {
                afterGiovanni = ordered.size();
            }
        }

        if (afterGiovanni >= 0 && !freecamMappings.isEmpty()) {
            ordered.addAll(afterGiovanni, freecamMappings);
            ordered.toArray(mappings);
        }
    }

    // Labels belong only to the local controls UI, never to the global language table.
    @WrapOperation(
            method = "<init>(Lnet/minecraft/client/gui/screens/options/controls/KeyBindsScreen;Lnet/minecraft/client/Minecraft;)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/network/chat/Component;translatable(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;",
                    ordinal = 0))
    private MutableComponent giovanni$labelOwnKeybinds(String key, Operation<MutableComponent> original) {
        String name = ClientKeybinds.getDisplayName(key);
        return name != null ? Component.literal(name) : original.call(key);
    }
}
