package rocket.giovanniclient.client.features.dungeons;

import com.google.gson.JsonObject;
import com.google.gson.annotations.Expose;
import io.github.notenoughupdates.moulconfig.annotations.Accordion;
import io.github.notenoughupdates.moulconfig.annotations.ConfigEditorBoolean;
import io.github.notenoughupdates.moulconfig.annotations.ConfigEditorDraggableList;
import io.github.notenoughupdates.moulconfig.annotations.ConfigEditorSlider;
import io.github.notenoughupdates.moulconfig.annotations.ConfigOption;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

public class DungeonConfig {
    @Expose
    @Accordion
    @ConfigOption(name = "Spirit Leap", desc = "Spirit Leap menu and party chat settings.")
    public SpiritLeapOptions spiritLeap = new SpiritLeapOptions();

    @Expose
    @Accordion
    @ConfigOption(name = "Bats", desc = "Rendering options for bats in The Catacombs.")
    public BatOptions bats = new BatOptions();

    public static class SpiritLeapOptions {
        static final int MIN_MENU_SIZE = 1;
        static final int DEFAULT_MENU_SIZE = 4;
        static final int MAX_MENU_SIZE = 5;
        private static final List<DungeonClass> DEFAULT_CLASS_ORDER = List.of(DungeonClass.values());

        @Expose
        @ConfigOption(name = "Spirit Leap Menu", desc = "Show your dungeon teammates in a pentagon, grouped by class.")
        @ConfigEditorBoolean
        public boolean leapMenu = false;

        @Expose
        @ConfigOption(name = "Spirit Leap Menu Size", desc = "Adjust the menu size for your game window. 4 is the original size, and 5 is the largest. Preview with /gio spiritleap.")
        @ConfigEditorSlider(minValue = MIN_MENU_SIZE, maxValue = MAX_MENU_SIZE, minStep = 1)
        public int menuSize = DEFAULT_MENU_SIZE;

        @Expose
        @ConfigOption(name = "Spirit Leap Class Order", desc = "Drag to reorder the classes clockwise, starting at the top.")
        @ConfigEditorDraggableList(allowDeleting = false)
        public List<DungeonClass> leapClassOrder = new ArrayList<>(DEFAULT_CLASS_ORDER);

        @Expose
        @ConfigOption(name = "Announce Leaps", desc = "Tell party chat who you leaped to after the server confirms the teleport.")
        @ConfigEditorBoolean
        public boolean announceLeaps = false;

        private void normalize() {
            var order = new LinkedHashSet<DungeonClass>();
            if (leapClassOrder != null) {
                order.addAll(leapClassOrder);
                order.remove(null);
            }
            order.addAll(DEFAULT_CLASS_ORDER);
            leapClassOrder = new ArrayList<>(order);
            menuSize = Math.clamp(menuSize, MIN_MENU_SIZE, MAX_MENU_SIZE);
        }
    }

    public static class BatOptions {
        @Expose
        @ConfigOption(name = "Bat ESP", desc = "Give bats a purple outline in The Catacombs.")
        @ConfigEditorBoolean
        public boolean esp = false;

        @Expose
        @ConfigOption(name = "Bat Model Size", desc = "Multiply the rendered size of bats in The Catacombs.")
        @ConfigEditorSlider(minValue = 1, maxValue = 5, minStep = 1)
        public int modelSize = 1;
    }

    public static void migrateSpiritLeapConfig(JsonObject dungeon) {
        var existing = dungeon.get("spiritLeap");
        if (existing != null && !existing.isJsonNull()) return;

        JsonObject spiritLeap = new JsonObject();
        for (String key : List.of("leapMenu", "leapClassOrder", "announceLeaps")) {
            if (dungeon.has(key)) spiritLeap.add(key, dungeon.get(key));
        }
        if (!spiritLeap.isEmpty()) dungeon.add("spiritLeap", spiritLeap);
    }

    public void normalize() {
        if (spiritLeap == null) spiritLeap = new SpiritLeapOptions();
        spiritLeap.normalize();

        if (bats == null) bats = new BatOptions();
        bats.modelSize = Math.clamp(bats.modelSize, 1, 5);
    }
}
