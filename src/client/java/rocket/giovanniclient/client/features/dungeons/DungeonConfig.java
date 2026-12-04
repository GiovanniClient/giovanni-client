package rocket.giovanniclient.client.features.dungeons;

import com.google.gson.annotations.Expose;
import io.github.notenoughupdates.moulconfig.annotations.ConfigEditorBoolean;
import io.github.notenoughupdates.moulconfig.annotations.ConfigEditorDraggableList;
import io.github.notenoughupdates.moulconfig.annotations.ConfigOption;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

public class DungeonConfig {
    private static final List<DungeonClass> DEFAULT_LEAP_CLASS_ORDER = List.of(DungeonClass.values());

    @Expose
    @ConfigOption(name = "Spirit Leap Menu", desc = "Show your dungeon teammates in a pentagon, grouped by class.")
    @ConfigEditorBoolean
    public boolean leapMenu = false;

    @Expose
    @ConfigOption(name = "Spirit Leap Class Order", desc = "Drag to reorder the classes clockwise, starting at the top.")
    @ConfigEditorDraggableList(allowDeleting = false)
    public List<DungeonClass> leapClassOrder = new ArrayList<>(DEFAULT_LEAP_CLASS_ORDER);

    @Expose
    @ConfigOption(name = "Announce Leaps", desc = "Tell party chat who you leaped to after the server confirms the teleport.")
    @ConfigEditorBoolean
    public boolean announceLeaps = false;

    public void normalizeLeapClassOrder() {
        var order = new LinkedHashSet<DungeonClass>();
        if (leapClassOrder != null) {
            order.addAll(leapClassOrder);
            order.remove(null);
        }
        order.addAll(DEFAULT_LEAP_CLASS_ORDER);
        leapClassOrder = new ArrayList<>(order);
    }
}
