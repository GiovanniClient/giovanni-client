package rocket.giovanniclient.client.features.render;

import com.mojang.authlib.properties.Property;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import rocket.giovanniclient.client.config.ConfigManager;
import rocket.giovanniclient.client.features.AbstractFeature;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

public final class RatReplacer extends AbstractFeature {
    static final String RAT_NAME_KEY = "rat";

    private static final String RAT_TEXTURE_HASH = "a8abb471db0ab78703011979dc8b40798a941f3a4dec3ec61cbeec2af8cffe8";
    private static final Pattern RAT_LABEL = Pattern.compile("(?=.*\\bLv\\s*\\d+)(?=.*\\bRat\\b)");
    private static final int REFRESH_INTERVAL = 5;
    private static final int TEXTURE_CACHE_LIMIT = 512;

    private static volatile Map<Entity, Rat> rats = Map.of();
    private final Set<Entity> candidates = new HashSet<>();
    private final LinkedHashMap<String, Boolean> textureCache = new LinkedHashMap<>(16, 0.75f, true);
    private ClientLevel level;
    private int refreshCooldown;

    public RatReplacer() {
        ClientEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (world == level && isCandidate(entity) && candidates.add(entity)) refreshCooldown = 0;
        });
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (world == level && candidates.remove(entity)) refreshCooldown = 0;
        });
    }

    @Override
    public void onTick(Minecraft client) {
        if (level != client.level) {
            clear();
            level = client.level;
            if (level != null) {
                for (Entity entity : level.entitiesForRendering()) {
                    if (isCandidate(entity)) candidates.add(entity);
                }
            }
        }

        if (level == null || !isEnabled()) {
            rats = Map.of();
            refreshCooldown = 0;
            return;
        }
        if (refreshCooldown > 0) {
            refreshCooldown--;
            return;
        }
        // Equipment and names can arrive after the initial entity spawn packet.
        refreshCooldown = REFRESH_INTERVAL - 1;
        rats = findRats();
    }

    @Override
    public void onWorldUnload(Minecraft client) {
        clear();
    }

    private void clear() {
        level = null;
        refreshCooldown = 0;
        rats = Map.of();
        candidates.clear();
        textureCache.clear();
    }

    public static boolean shouldReplace(Entity entity) {
        return isCandidate(entity) && entity.isAlive() && rats.containsKey(entity)
                && isEnabled() && GlbRatModel.isAvailable();
    }

    public static boolean isHidden(Entity entity) {
        Rat rat = rats.get(entity);
        if (rat == null) return false;
        return NamedEntityHide.isHiddenMob(entity) || NamedEntityHide.isHiddenDecoration(entity)
                || NamedEntityHide.hidesUncataloguedRat()
                || (rat.label() != null && NamedEntityHide.isHiddenStand(rat.label()));
    }

    public static int outlineColor(Entity entity, int color) {
        if (color != 0) return color;
        Rat rat = rats.get(entity);
        ArmorStand label = rat == null ? null : rat.label();
        if (label != null && label != entity && Minecraft.getInstance().shouldEntityAppearGlowing(label)) {
            return 0xff000000 | label.getTeamColor();
        }
        return PokedexMobGlow.uncataloguedRatOutlineColor();
    }

    private static boolean isEnabled() {
        var config = ConfigManager.getConfig();
        return config != null && config.fc != null && config.fc.RENDER_3D_RATS;
    }

    private static boolean isCandidate(Entity entity) {
        return entity instanceof ArmorStand || entity instanceof Display.ItemDisplay;
    }

    private Map<Entity, Rat> findRats() {
        Map<Entity, Boolean> heads = new HashMap<>();
        ArrayList<ArmorStand> labels = new ArrayList<>();
        Map<Entity, Rat> found = new HashMap<>();
        for (Entity entity : candidates) {
            if (!entity.isAlive() || entity.isRemoved()) continue;
            if (entity instanceof ArmorStand stand) {
                boolean hasRatLabel = stand.hasCustomName()
                        && RAT_LABEL.matcher(ChatFormatting.stripFormatting(stand.getName().getString())).find();
                if (hasRatLabel) labels.add(stand);
                if (!stand.isInvisible()) continue;
                ItemStack head = stand.getItemBySlot(EquipmentSlot.HEAD);
                if (head.is(Items.PLAYER_HEAD)) {
                    boolean exactTexture = hasRatTexture(head);
                    if (exactTexture || !hasRatLabel) heads.put(stand, exactTexture);
                }
            } else if (entity instanceof Display.ItemDisplay display && hasRatTexture(display.getItemStack())) {
                heads.put(display, true);
            }
        }
        heads.forEach((head, exact) -> {
            if (exact) found.put(head, new Rat(null));
        });

        ArrayList<Pair> pairs = new ArrayList<>();
        for (ArmorStand label : labels) {
            for (Entity head : level.getEntities(label, label.getBoundingBox().inflate(0.35, 2.4, 0.35), heads::containsKey)) {
                double dx = head.getX() - label.getX();
                double dz = head.getZ() - label.getZ();
                double dy = head.getY() - label.getY();
                pairs.add(new Pair(head, label, heads.get(head), dx * dx + dz * dz + 0.1 * dy * dy));
            }
        }
        // Give a known rat head first claim on a nearby label before trying pet heads.
        pairs.sort(Comparator.comparing(Pair::exact).reversed().thenComparingDouble(Pair::score)
                .thenComparingInt(pair -> pair.head().getId()).thenComparingInt(pair -> pair.label().getId()));

        Set<Entity> pairedHeads = new HashSet<>();
        Set<ArmorStand> pairedLabels = new HashSet<>();
        for (Pair pair : pairs) {
            if (pairedHeads.contains(pair.head()) || pairedLabels.contains(pair.label())) continue;
            pairedHeads.add(pair.head());
            pairedLabels.add(pair.label());
            found.put(pair.head(), new Rat(pair.label()));
        }
        for (ArmorStand label : labels) {
            if (label.isInvisible() && !pairedLabels.contains(label)) found.putIfAbsent(label, new Rat(label));
        }
        return Map.copyOf(found);
    }

    private boolean hasRatTexture(ItemStack head) {
        if (!head.is(Items.PLAYER_HEAD)) return false;
        ResolvableProfile profile = head.get(DataComponents.PROFILE);
        if (profile == null) return false;
        for (Property property : profile.partialProfile().properties().get("textures")) {
            boolean matches = textureCache.computeIfAbsent(property.value(), RatReplacer::isRatTexture);
            if (textureCache.size() > TEXTURE_CACHE_LIMIT) textureCache.pollFirstEntry();
            if (matches) return true;
        }
        return false;
    }

    private static boolean isRatTexture(String value) {
        if (value == null || value.isEmpty()) return false;
        if (value.contains(RAT_TEXTURE_HASH)) return true;
        try {
            String decoded = new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
            return decoded.contains(RAT_TEXTURE_HASH);
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }

    private record Rat(ArmorStand label) {}
    private record Pair(Entity head, ArmorStand label, boolean exact, double score) {}
}
