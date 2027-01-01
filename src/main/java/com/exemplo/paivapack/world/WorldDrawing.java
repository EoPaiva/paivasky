package com.exemplo.paivapack.world;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.slf4j.LoggerFactory;

/** Um só ponto de desenho no mundo. Cada função entra com a lista vazia ou desligada e sai na hora. */
public final class WorldDrawing {
    private static final List<Consumer<Vec3>> drawers = new ArrayList<>();
    private static final Set<Consumer<Vec3>> broken = new HashSet<>();

    private WorldDrawing() { }

    /** @param drawer recebe a posição da câmera */
    static void add(Consumer<Vec3> drawer) { drawers.add(drawer); }

    /** Quantas funções erraram ao desenhar, para o teste. */
    public static int broken() { return broken.size(); }

    /** Quantos feixes de luz apareceram no último quadro, para o teste. */
    public static int beams() { return Draw.ready().size(); }

    public static void register() {
        BeaconPaint.register();
        LevelExtractionEvents.AFTER_BLOCK_OUTLINE_EXTRACTION.register((context, hit) -> {
            Vec3 camera = context.camera().position();
            Draw.from(camera);
            if (!SkyBlock.active()) return;
            for (Consumer<Vec3> d : drawers) {
                try {
                    d.accept(camera);
                } catch (RuntimeException e) {
                    // Uma marca que falta em um quadro é melhor que o jogo fechar; o erro vai uma vez para o registro
                    if (broken.add(d)) LoggerFactory.getLogger("PaivaPack").error("Uma marca no mundo falhou", e);
                }
            }
            // Um pouco antes do fim: lá a névoa do jogo apaga tudo
            Draw.beams(0.8 * 16 * Minecraft.getInstance().options.getEffectiveRenderDistance());
        });
    }
}
