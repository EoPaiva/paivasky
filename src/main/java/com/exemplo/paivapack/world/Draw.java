package com.exemplo.paivapack.world;

import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.paint.Colors;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Desenha no mundo com o próprio Minecraft. Só pode ser chamado de dentro de {@link WorldDrawing}. */
final class Draw {
    private Draw() { }

    /** Marca de um lugar fixo do mapa: aparece mesmo atrás de blocos. Nunca usar para mobs ou jogadores. */
    static void place(BlockPos pos, int color, String text) {
        Gizmos.cuboid(new AABB(pos).inflate(0.005), GizmoStyle.strokeAndFill(Colors.argb(1, color), 2.5F, Colors.argb(0.18F, color)))
                .setAlwaysOnTop();
        if (text != null) Labels.add(Vec3.atCenterOf(pos).add(0, 0.9, 0), text, color, false);
    }

    /** Um lugar do mapa que ainda não é a vez. */
    static void faint(BlockPos pos, int color) {
        Gizmos.cuboid(new AABB(pos).inflate(0.004), GizmoStyle.stroke(Colors.argb(0.35F, color), 1.5F)).setAlwaysOnTop();
    }

    /** Contorno de algo à vista: respeita as paredes. */
    static void visible(AABB box, int color) {
        Gizmos.cuboid(box, GizmoStyle.strokeAndFill(Colors.argb(1, color), 3, Colors.argb(0.12F, color)));
    }

    static void line(Vec3 from, Vec3 to, int color, float width) {
        Gizmos.line(from, to, Colors.argb(0.9F, color), width).setAlwaysOnTop();
    }

    /** Uma linha que os blocos tapam. */
    static void sight(Vec3 from, Vec3 to, int color, float alpha) { Gizmos.line(from, to, Colors.argb(0.9F * alpha, color), 3); }
}
