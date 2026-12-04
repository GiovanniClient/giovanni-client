package rocket.giovanniclient.client.features.render;

import com.google.gson.annotations.Expose;
import io.github.notenoughupdates.moulconfig.annotations.Accordion;
import io.github.notenoughupdates.moulconfig.annotations.ConfigEditorBoolean;
import io.github.notenoughupdates.moulconfig.annotations.ConfigOption;
import io.github.notenoughupdates.moulconfig.observer.Property;

import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

public class RenderConfig {

    @Expose
    public List<String> hiddenEntityNames = new ArrayList<>();

    @Expose
    public IslandGlowLists glowLists = new IslandGlowLists();

    @Expose
    public Map<String, String> blockReplacements = new LinkedHashMap<>();

    @Expose
    @Accordion
    @ConfigOption(name = "Entities", desc = "Hide/Show/Make glow entities")
    public RenderEntitiesAccordion renderEntitiesAccordion = new RenderEntitiesAccordion();
    public static class RenderEntitiesAccordion {
        @Expose
        @ConfigOption(name = "Dungeon ESP", desc = "Highlights fels, shadow assassins, and starred mobs in Dungeons.")
        @ConfigEditorBoolean
        public boolean DUNGEON_ESP = false;

        @Expose
        @ConfigOption(name = "Frozen Corpses ESP", desc = "Highlights corpses in tunnels.")
        @ConfigEditorBoolean
        public boolean MINESHAFT_CORPSES_ESP = false;

        @Expose
        @ConfigOption(name = "No Lightning Bolts", desc = "No Lightning bolts rendered, but you can still hear the thunders.")
        @ConfigEditorBoolean
        public boolean NO_LIGHTNING_BOLTS = false;
    }

    @Expose
    @Accordion
    @ConfigOption(name = "Camera", desc = "how you see things")
    public CameraAccordion cameraAccordion = new CameraAccordion();
    public static class CameraAccordion {
        @Expose
        @ConfigOption(name = "No Fog Effects", desc = "Removes fog, blindness, and darkness effects.")
        @ConfigEditorBoolean
        public boolean NO_FOG_EFFECTS = false;

        @Expose
        @ConfigOption(name = "No Nausea Effect", desc = "")
        @ConfigEditorBoolean
        public boolean NO_NAUSEA = false;

        @Expose
        @ConfigOption(name = "No Camera Overlays", desc = "Removes fire, in-wall, and pumpkin overlays.")
        @ConfigEditorBoolean
        public boolean NO_CAMERA_OVERLAYS = false;

        @Expose
        @ConfigOption(name = "No Freeze Overlay", desc = "Hides the frost around the edges of the screen while freezing.")
        @ConfigEditorBoolean
        public boolean NO_FREEZE_OVERLAY = false;
    }

    @Expose
    @Accordion
    @ConfigOption(name = "Kuudra", desc = "Kuudra rendering options.")
    public KuudraAccordion kuudraAccordion = new KuudraAccordion();
    public static class KuudraAccordion {
        @Expose
        @ConfigOption(name = "Black Glass Barrier Blocks", desc = "Renders Kuudra barrier blocks at Y 75 as black stained glass.")
        @ConfigEditorBoolean
        public Property<Boolean> GLASS_BARRIER_BLOCKS = Property.of(false);

        @Expose
        @ConfigOption(name = "Transparent Lava", desc = "Renders lava with 50% transparency.")
        @ConfigEditorBoolean
        public Property<Boolean> TRANSPARENT_LAVA = Property.of(false);
    }

    @Expose
    @ConfigOption(name = "No Hurtcam", desc = "")
    @ConfigEditorBoolean
    public boolean NO_HURT_CAM = false;

}
