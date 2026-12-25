package com.exemplo.paivapack.world;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.minecraft.world.phys.Vec3;

/** Um só ponto de desenho no mundo. Cada função entra com a lista vazia ou desligada e sai na hora. */
public final class WorldDrawing {
    private static final List<Consumer<Vec3>> drawers = new ArrayList<>();

    private WorldDrawing() { }

    /** @param drawer recebe a posição da câmera */
    static void add(Consumer<Vec3> drawer) { drawers.add(drawer); }

    public static void register() {
        LevelExtractionEvents.AFTER_BLOCK_OUTLINE_EXTRACTION.register((context, hit) -> {
            if (!SkyBlock.active()) return;
            Vec3 camera = context.camera().position();
            Draw.from(camera);
            for (Consumer<Vec3> d : drawers) d.accept(camera);
        });
    }
}
