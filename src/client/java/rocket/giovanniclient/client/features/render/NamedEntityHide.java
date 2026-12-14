package rocket.giovanniclient.client.features.render;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;
import rocket.giovanniclient.client.config.ConfigManager;
import rocket.giovanniclient.client.features.AbstractFeature;
import rocket.giovanniclient.client.features.pokedex.DexProfile;
import rocket.giovanniclient.client.features.pokedex.MobPokedex;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Makes selected mobs appear like visible invisible teammates and hides their armor stands. */
public class NamedEntityHide extends AbstractFeature {
    private static final int SCAN_EVERY_TICKS = 5;
    private static final Map<UUID, Tracked> MOBS = new ConcurrentHashMap<>();
    private static final Map<UUID, Tracked> STANDS = new ConcurrentHashMap<>();
    private static final Map<UUID, Tracked> DECORATIONS = new ConcurrentHashMap<>();
    private static final Map<UUID, Tracked> DEX_MOBS = new ConcurrentHashMap<>();
    private static volatile Set<String> ACTIVE_NAME_KEYS = Set.of();
    private int tickCounter;

    private record Tracked(int entityId, String nameKey) {}

    public static List<String> names() {
        List<String> configured = ConfigManager.getConfig().rc.hiddenEntityNames;
        return configured == null ? List.of() : new ArrayList<>(configured);
    }

    public static boolean addName(String name) {
        String key = normalize(name);
        if (key.isEmpty() || names().stream().anyMatch(existing -> normalize(existing).equals(key))) return false;
        if (ConfigManager.getConfig().rc.hiddenEntityNames == null) {
            ConfigManager.getConfig().rc.hiddenEntityNames = new ArrayList<>();
        }
        ConfigManager.getConfig().rc.hiddenEntityNames.add(name);
        refreshNameKeys();
        ConfigManager.saveConfig();
        return true;
    }

    public static boolean removeName(String name) {
        String key = normalize(name);
        List<String> configured = ConfigManager.getConfig().rc.hiddenEntityNames;
        if (configured == null || !configured.removeIf(existing -> normalize(existing).equals(key))) return false;
        MOBS.entrySet().removeIf(entry -> entry.getValue().nameKey().equals(key));
        STANDS.entrySet().removeIf(entry -> entry.getValue().nameKey().equals(key));
        DECORATIONS.entrySet().removeIf(entry -> entry.getValue().nameKey().equals(key));
        DEX_MOBS.entrySet().removeIf(entry -> entry.getValue().nameKey().equals(key));
        refreshNameKeys();
        ConfigManager.saveConfig();
        return true;
    }

    public static void clearNames() {
        ConfigManager.getConfig().rc.hiddenEntityNames = new ArrayList<>();
        ACTIVE_NAME_KEYS = Set.of();
        clearTracked();
        ConfigManager.saveConfig();
    }

    public static boolean isHiddenMob(Entity entity) {
        if (entity == null) return false;
        Tracked tracked = MOBS.get(entity.getUUID());
        Tracked dex = DEX_MOBS.get(entity.getUUID());
        return (tracked != null && tracked.entityId() == entity.getId()) || (dex != null && dex.entityId() == entity.getId());
    }

    public static boolean isHiddenStand(ArmorStand stand) {
        if (stand == null) return false;
        if (isHiddenDecoration(stand)) return true;
        Tracked tracked = STANDS.get(stand.getUUID());
        if (tracked != null && tracked.entityId() == stand.getId()) return true;
        if (!stand.hasCustomName() || ACTIVE_NAME_KEYS.isEmpty()) return false;

        String name = normalize(stand.getCustomName().getString());
        if (ACTIVE_NAME_KEYS.stream().anyMatch(name::contains)) return true;
        if (MOBS.isEmpty()) return false;

        // A second named stand (for example a health line) can render even
        // when the original stand is outside the scan used to find the mob.
        Minecraft client = Minecraft.getInstance();
        LivingEntity nearest = client.level == null ? null : PokedexMobGlow.findMobUnderNametag(client, stand);
        return isHiddenMob(nearest);
    }

    /** Display entities and other model parts must be culled; invisibility alone does not hide them. */
    public static boolean isHiddenDecoration(Entity entity) {
        if (entity == null) return false;
        Tracked tracked = DECORATIONS.get(entity.getUUID());
        return tracked != null && tracked.entityId() == entity.getId();
    }

    static boolean hidesUncataloguedRat() {
        return ACTIVE_NAME_KEYS.contains(RatReplacer.RAT_NAME_KEY);
    }

    @Override
    public void onTick(Minecraft client) {
        if (client.level == null || client.player == null) {
            clearTracked();
            return;
        }
        if (++tickCounter % SCAN_EVERY_TICKS != 0) return;

        List<String> filters = names();
        refreshNameKeys();
        // Rebuild dex associations from the single shared resolver, including parts that despawned.
        DECORATIONS.clear();
        DEX_MOBS.clear();
        MOBS.entrySet().removeIf(entry -> {
            Entity entity = client.level.getEntity(entry.getValue().entityId());
            return !(entity instanceof LivingEntity living) || !living.isAlive()
                    || !entity.getUUID().equals(entry.getKey())
                    || MobPokedex.hasEntry(entry.getValue().nameKey())
                    || filters.stream().noneMatch(name -> normalize(name).equals(entry.getValue().nameKey()));
        });
        STANDS.entrySet().removeIf(entry -> {
            Entity entity = client.level.getEntity(entry.getValue().entityId());
            return !(entity instanceof ArmorStand) || !entity.getUUID().equals(entry.getKey())
                    || MobPokedex.hasEntry(entry.getValue().nameKey())
                    || filters.stream().noneMatch(name -> normalize(name).equals(entry.getValue().nameKey()));
        });

        if (filters.isEmpty()) return;
        for (String filter : filters) {
            String key = normalize(filter);
            String nametagKey = DexProfile.key(filter);
            for (MobPokedex.Mob mob : MobPokedex.mobs(filter)) {
                for (MobPokedex.Part part : mob.parts()) {
                    Entity entity = part.entity();
                    if (!entity.isAlive()) continue;
                    if (part.role() == DexProfile.Role.BODY) {
                        DEX_MOBS.put(entity.getUUID(), new Tracked(entity.getId(), key));
                    } else {
                        DECORATIONS.put(entity.getUUID(), new Tracked(entity.getId(), key));
                    }
                    if (part.role() != DexProfile.Role.LABEL) {
                        trackNearbyNametags(client.level, entity, key, nametagKey);
                    }
                }
            }
        }
        if (ACTIVE_NAME_KEYS.isEmpty()) return;
        for (Entity entity : client.level.entitiesForRendering()) {
            if (!(entity instanceof ArmorStand stand) || !stand.hasCustomName()) continue;
            String nametag = normalize(stand.getCustomName().getString());
            for (String name : filters) {
                String key = normalize(name);
                if (MobPokedex.hasEntry(key)) continue;
                if (key.isEmpty() || !nametag.contains(key)) continue;

                STANDS.put(stand.getUUID(), new Tracked(stand.getId(), key));
                LivingEntity target = PokedexMobGlow.findMobUnderNametag(client, stand);
                if (target == null) break;
                MOBS.put(target.getUUID(), new Tracked(target.getId(), key));

                // SkyBlock can use additional unnamed armor stands for a mob's
                // visible equipment or head. Hide only those very close to it.
                AABB accessoryBox = target.getBoundingBox().inflate(0.4, 1.8, 0.4);
                for (Entity nearby : client.level.getEntities(target, accessoryBox,
                        candidate -> candidate instanceof ArmorStand)) {
                    ArmorStand accessory = (ArmorStand) nearby;
                    if (PokedexMobGlow.findMobUnderNametag(client, accessory) == target) {
                        STANDS.put(accessory.getUUID(), new Tracked(accessory.getId(), key));
                    }
                }
                break;
            }
        }
    }

    private static void trackNearbyNametags(ClientLevel level, Entity mobPart, String key, String nametagKey) {
        AABB searchBox = mobPart.getBoundingBox().inflate(1.0, 3.0, 1.0);
        for (ArmorStand stand : level.getEntitiesOfClass(ArmorStand.class, searchBox, ArmorStand::isAlive)) {
            var name = stand.getCustomName();
            if (name != null && DexProfile.key(ChatFormatting.stripFormatting(name.getString())).contains(nametagKey)) {
                DECORATIONS.put(stand.getUUID(), new Tracked(stand.getId(), key));
            }
        }
    }

    @Override
    public void onWorldLoad(Minecraft client) {
        clearTracked();
    }

    @Override
    public void onWorldUnload(Minecraft client) {
        clearTracked();
    }

    private static String normalize(String name) {
        return name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
    }

    private static void refreshNameKeys() {
        Set<String> keys = new HashSet<>();
        for (String name : names()) {
            String key = normalize(name);
            if (!key.isEmpty() && !MobPokedex.hasEntry(key)) keys.add(key);
        }
        ACTIVE_NAME_KEYS = Set.copyOf(keys);
    }

    private static void clearTracked() {
        MOBS.clear();
        STANDS.clear();
        DECORATIONS.clear();
        DEX_MOBS.clear();
    }
}
