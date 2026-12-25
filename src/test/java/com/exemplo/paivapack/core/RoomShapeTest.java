package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.RoomShape.Edge;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RoomShapeTest {
    private static RoomShape floor(int width, int depth) {
        RoomShape shape = new RoomShape(1);
        for (int x = 0; x < width; x++) for (int z = 0; z < depth; z++) shape.set(x, 68, z);
        return shape;
    }

    @Test
    void aPlainFloorIsFourEdges() {
        assertEquals(Set.of(new Edge(0, 0, 5, 0, 69), new Edge(0, 3, 5, 3, 69), new Edge(0, 0, 0, 3, 69), new Edge(5, 0, 5, 3, 69)),
                Set.copyOf(floor(5, 3).floor(List.of(new int[] {2, 69, 1}))));
    }

    @Test
    void wallsStopTheFloorAndStepsDoNot() {
        RoomShape shape = floor(9, 1);
        shape.set(3, 69, 0); // um degrau
        for (int y = 69; y < 75; y++) shape.set(6, y, 0); // uma parede
        List<Edge> edges = shape.floor(List.of(new int[] {0, 69, 0}));
        assertTrue(edges.contains(new Edge(3, 0, 4, 0, 70)), "o degrau: " + edges);
        assertTrue(edges.contains(new Edge(4, 0, 6, 0, 69)), "depois do degrau: " + edges);
        assertTrue(edges.stream().noneMatch(e -> e.x1() > 6), "passou da parede: " + edges);
    }

    @Test
    void aPlaceInTheAirHasNoFloor() {
        assertEquals(List.of(), floor(5, 5).floor(List.of(new int[] {2, 90, 2}, new int[] {-4, 69, 300})));
    }

    @Test
    void theEndsOfTheMapDoNotWrapAround() {
        List<Edge> edges = floor(128, 2).floor(List.of(new int[] {0, 69, 0}));
        assertEquals(4, edges.size(), "" + edges);
    }

    @Test
    void survivesTheFile(@TempDir Path folder) throws IOException {
        RoomShape shape = floor(4, 4);
        shape.set(127, RoomShape.HIGH, 127);
        Path file = folder.resolve("salas/a.sala");
        assertEquals(0, RoomShape.cells(file));
        shape.save(file);
        assertEquals(1, RoomShape.cells(file));
        RoomShape read = RoomShape.load(file);
        assertEquals(1, read.cells);
        assertTrue(read.solid(3, 68, 3) && read.solid(127, RoomShape.HIGH, 127) && !read.solid(4, 68, 3));
    }

    @Test
    void everythingFitsFromAnySide() {
        RoomView view = new RoomView();
        List<double[]> points = List.of(new double[] {0, 60, 0}, new double[] {120, 90, 30}, new double[] {5, 70, 30});
        view.look(points);
        for (int i = 0; i < 40; i++) {
            view.turn(0.3, i % 2 == 0 ? 0.4 : -0.5);
            view.frame(100, 50, 600, 300);
            for (double[] p : points) {
                float x = view.x(p[0], p[2]);
                float y = view.y(p[0], p[1], p[2]);
                assertTrue(x >= 99 && x <= 701 && y >= 49 && y <= 351, x + " " + y);
            }
        }
    }

    @Test
    void higherIsHigherOnTheScreen() {
        RoomView view = new RoomView();
        view.look(List.of(new double[] {0, 60, 0}, new double[] {30, 80, 30}));
        view.frame(0, 0, 500, 500);
        assertTrue(view.y(3, 80, 3) < view.y(3, 60, 3));
    }
}
