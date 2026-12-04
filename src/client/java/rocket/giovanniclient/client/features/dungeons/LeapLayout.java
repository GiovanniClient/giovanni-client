package rocket.giovanniclient.client.features.dungeons;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.function.Function;

final class LeapLayout {
    private LeapLayout() {}

    /** Assigns the other party members clockwise from the top, leaving empty vertices null. */
    static <T> List<T> assign(List<T> targets, Function<? super T, DungeonClass> classOf,
                              List<DungeonClass> classOrder) {
        List<T> vertices = new ArrayList<>(Collections.nCopies(classOrder.size(), null));
        EnumMap<DungeonClass, List<T>> groups = new EnumMap<>(DungeonClass.class);
        List<T> unclassified = new ArrayList<>();
        int targetCount = Math.min(targets.size(), classOrder.size() - 1);
        for (T target : targets.subList(0, targetCount)) {
            DungeonClass dungeonClass = classOf.apply(target);
            if (dungeonClass == null) {
                unclassified.add(target);
            } else {
                groups.computeIfAbsent(dungeonClass, ignored -> new ArrayList<>()).add(target);
            }
        }

        for (int vertex = 0; vertex < classOrder.size(); vertex++) {
            List<T> group = groups.get(classOrder.get(vertex));
            if (group != null) vertices.set(vertex, group.getFirst());
        }

        for (int vertex = 0; vertex < classOrder.size(); vertex++) {
            List<T> group = groups.get(classOrder.get(vertex));
            if (group == null) continue;
            for (int index = 1; index < group.size(); index++) {
                placeClockwise(vertices, group.get(index), vertex + 1);
            }
        }

        for (T target : unclassified) placeClockwise(vertices, target, 0);
        return Collections.unmodifiableList(vertices);
    }

    private static <T> void placeClockwise(List<T> vertices, T target, int start) {
        int vertex = start % vertices.size();
        while (vertices.get(vertex) != null) {
            vertex = (vertex + 1) % vertices.size();
        }
        vertices.set(vertex, target);
    }
}
