package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Beads;
import com.exemplo.paivapack.core.BoxShape;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.core.MarkStyle;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.MarkStyle.Shape;
import com.exemplo.paivapack.core.Tower;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoProperties;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Desenha no mundo com o próprio Minecraft, no visual que o jogador escolheu para cada tipo de marca.
 * Só pode ser chamado de dentro de {@link WorldDrawing}.
 */
final class Draw {
    /** A grossura das linhas de uma caixa, com o ajuste em 100%. */
    private static final float THICK = 3;
    /** Quanto de cada linha os cantos ocupam, e o menor tamanho deles, em blocos. */
    private static final double CORNER = 0.27;
    /** Mais longe que isto, contado em tamanhos da caixa, os cantos viram pontos soltos: aparece a linha inteira. */
    private static final double FAR = 26;
    /** A cada quantos blocos vem uma luz do caminho, quantos ela anda por segundo e o máximo de luzes. */
    private static final double GAP = 3;
    private static final double SPEED = 5;
    private static final int LIGHTS = 10;
    /** Quanto do feixe aparece por cima dos blocos, com a força atrás da parede em 100%. */
    private static final double BEHIND = 0.4;
    private static Vec3 camera = Vec3.ZERO;

    private Draw() { }

    private record Beam(MarkStyle style, Vec3 at, int color, double away, boolean place) { }
    /** Um feixe pronto para o {@link BeaconPaint}: o pé, a metade da largura, a cor e quanto aparece. */
    record Ready(double[] foot, double half, int rgb, double alpha) { }
    private static final List<Beam> beams = new ArrayList<>();
    private static final List<Ready> ready = new ArrayList<>();

    static void from(Vec3 at) {
        camera = at;
        beams.clear();
        ready.clear();
    }

    static MarkStyle style(Kind kind) {
        MarkStyle general = PaivaPack.config().mark(kind);
        MarkStyle own = Solvers.style(kind, general);
        return own == null ? general : own;
    }

    // ---- lugares fixos do mapa: aparecem mesmo atrás de blocos. Nunca usar para mobs ou jogadores.

    static void place(Kind kind, BlockPos pos, int color, String text) {
        MarkStyle m = style(kind);
        if (!m.on) return;
        box(m, new AABB(pos).inflate(0.005), color, 1, true);
        if (kind.tall()) beam(m, Vec3.atBottomCenterOf(pos), color, true);
        if (text != null) name(m, Vec3.atCenterOf(pos).add(0, 0.9, 0), text, color, false);
    }

    // ---- o feixe de luz, como o de um beacon

    /** Em cima de um lugar parado. Nunca usar com a posição atual de um mob ou jogador: para eles, {@link #over}. */
    static void beam(Kind kind, Vec3 at, int color) {
        MarkStyle m = style(kind);
        if (m.on) beam(m, at, color, true);
    }

    /** Em cima de um mob que este jogo está vendo: as paredes sempre tapam. */
    static void over(Kind kind, Vec3 at, int color) {
        MarkStyle m = style(kind);
        if (m.on) beam(m, at, color, false);
    }

    private static void beam(MarkStyle m, Vec3 at, int color, boolean place) {
        if (Boolean.TRUE.equals(m.tower) && m.towerLine > 0) beams.add(new Beam(m, at, m.color(color), Math.hypot(at.x - camera.x, at.z - camera.z), place));
    }

    static List<Ready> ready() { return ready; }

    static Vec3 camera() { return camera; }

    /** Prepara os feixes que as funções pediram neste quadro. @param reach até onde o jogo desenha, em blocos */
    static void beams(double reach) {
        if (beams.size() > Tower.MOST) beams.sort(Comparator.comparingDouble(Beam::away));
        for (Beam b : beams.subList(0, Math.min(Tower.MOST, beams.size()))) {
            MarkStyle m = b.style;
            double strength = m.towerLine * Tower.near(b.away);
            if (strength <= 0) continue;
            double[] foot = Tower.pull(camera.x, camera.y, camera.z, b.at.x, b.at.y, b.at.z, reach);
            double half = Tower.half(Math.min(b.away, reach), m.towerWidth);
            ready.add(new Ready(foot, half, com.exemplo.paivapack.paint.Ink.see(b.color), strength));
            if (Edition.FULL && b.place && m.behind > 0) ghost(foot, half, argb(strength * m.behind * BEHIND, b.color));
        }
    }

    /** O feixe do jogo some atrás dos blocos: esta sombra dele continua. */
    private static void ghost(double[] foot, double half, int argb) {
        AABB b = new AABB(foot[0] - half, foot[1], foot[2] - half, foot[0] + half, Math.max(foot[1], camera.y) + Tower.TALL, foot[2] + half);
        int faces = BoxShape.faces(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, camera.x, camera.y, camera.z);
        GizmoStyle fill = GizmoStyle.fill(argb);
        for (int i = 0; i < 6; i++) if (i / 2 != 1 && (faces >> i & 1) != 0) side(b, i, fill, true);
    }

    /** Um lugar do mapa que ainda não é a vez. */
    static void faint(Kind kind, BlockPos pos, int color) {
        MarkStyle m = style(kind);
        if (m.on) box(m, new AABB(pos).inflate(0.004), color, 0.4F, true);
    }

    /** Uma parte da construção, como uma porta. */
    static void wall(Kind kind, AABB box, int color) {
        MarkStyle m = style(kind);
        if (m.on) box(m, box.inflate(0.01), color, 1, true);
    }

    /** Um quadro no chão, em um lugar parado. Nunca usar com a posição atual de um mob. */
    static void floor(Kind kind, Vec3 at, int color, float alpha) {
        MarkStyle m = style(kind);
        if (m.on) box(m, new AABB(at.x - 0.45, at.y + 0.02, at.z - 0.45, at.x + 0.45, at.y + 0.06, at.z + 0.45), color, alpha, true);
    }

    // ---- o que se mexe: respeita as paredes, a não ser que o jogador tenha ligado o contrário

    static void visible(Kind kind, AABB box, int color) {
        MarkStyle m = style(kind);
        if (m.on) box(m, box, color, 1, false);
    }

    /** Aparece mesmo atrás de blocos: só para quem ligou essa opção. */
    static void through(Kind kind, AABB box, int color) {
        MarkStyle m = style(kind);
        if (m.on) box(m, box, color, 1, true);
    }

    // ---- linhas

    static void line(Kind kind, Vec3 from, Vec3 to, int color, float width) {
        MarkStyle m = style(kind);
        if (m.on) line(m, from, to, color, width);
    }

    private static void line(MarkStyle m, Vec3 from, Vec3 to, int color, float width) {
        int c = m.color(color);
        float w = width * 0.75F * (float) m.width;
        if (Edition.FULL && m.behind > 0) Gizmos.line(from, to, argb(m.line * m.behind, c), w).setAlwaysOnTop();
        if (!Edition.FULL || m.behind < 1) Gizmos.line(from, to, argb(m.line, c), w);
    }

    /** Uma linha que os blocos tapam. */
    static void sight(Kind kind, Vec3 from, Vec3 to, int color, float alpha) {
        MarkStyle m = style(kind);
        if (m.on) Gizmos.line(from, to, argb(0.9 * alpha * m.line, m.color(color)), 3 * (float) m.width);
    }

    /** Um caminho inteiro, com luzes que andam no sentido dele. */
    static void way(Kind kind, List<Vec3> points, int color, float width) {
        MarkStyle m = style(kind);
        if (!m.on || points.size() < 2) return;
        for (int i = 1; i < points.size(); i++) line(m, points.get(i - 1), points.get(i), color, width);
        if (!m.lights) return;
        List<double[]> flat = new ArrayList<>(points.size());
        for (Vec3 p : points) flat.add(new double[] {p.x, p.y, p.z});
        double first = System.nanoTime() / 1e9 * SPEED % GAP;
        for (double[] p : Beads.along(flat, first, GAP, LIGHTS)) {
            Vec3 at = new Vec3(p[0], p[1], p[2]);
            // Perto do olho elas cresceriam na frente de tudo
            float near = (float) Math.clamp(at.distanceTo(camera) / 3 - 0.4, 0, 1);
            if (near > 0) top(Gizmos.point(at, argb(m.line * near, Colors.WHITE), 1.6F * width * (float) m.width), true);
        }
    }

    /** Um ponto que os blocos tapam. */
    static void dot(Kind kind, Vec3 at, int color, float alpha, float size) {
        MarkStyle m = style(kind);
        if (m.on) Gizmos.point(at, argb(alpha * m.line, m.color(color)), size * (float) m.width);
    }

    /** Um círculo deitado. @param width a grossura normal dele @param top se aparece por cima dos blocos */
    static void ring(Kind kind, Vec3 at, float radius, int color, float width, boolean top) {
        MarkStyle m = style(kind);
        if (!m.on) return;
        int c = m.color(color);
        int stroke = argb(m.line, c);
        float thick = width * (float) m.width;
        top(Gizmos.circle(at, radius, m.fill > 0 ? GizmoStyle.strokeAndFill(stroke, thick, argb(m.fill, c)) : GizmoStyle.stroke(stroke, thick)), top);
    }

    /** Um círculo em um lugar parado, com o feixe no meio; aparece atrás dos blocos como uma caixa. @param radius zero enquanto não se sabe o tamanho */
    static void spot(Kind kind, Vec3 at, float radius, int color) {
        MarkStyle m = style(kind);
        if (!m.on) return;
        beam(m, at, color, true);
        if (radius <= 1) return;
        if (Edition.FULL && m.behind > 0) circle(m, at, radius, m.color(color), m.behind, true);
        if (!Edition.FULL || m.behind < 1) circle(m, at, radius, m.color(color), 1, false);
    }

    private static void circle(MarkStyle m, Vec3 at, float radius, int color, double strength, boolean top) {
        int stroke = argb(m.line * strength, color);
        float thick = THICK * (float) m.width;
        top(Gizmos.circle(at, radius, m.fill > 0 ? GizmoStyle.strokeAndFill(stroke, thick, argb(m.fill * strength, color)) : GizmoStyle.stroke(stroke, thick)), top);
    }

    /** Um bloco com a forma dele: cada parte ganha o fundo, e o conjunto, o contorno. */
    static void block(Kind kind, List<AABB> parts, AABB whole, int color) {
        MarkStyle m = style(kind);
        if (!m.on) return;
        int c = m.color(color);
        if (m.fill > 0) for (AABB p : parts) Gizmos.cuboid(p, GizmoStyle.fill(argb(m.fill, c)));
        if (m.shape == Shape.PLAIN || m.line <= 0) return;
        if (m.shape == Shape.EDGES) Gizmos.cuboid(whole, GizmoStyle.stroke(argb(m.line, c), 2.5F * (float) m.width));
        else outline(m, whole, BoxShape.faces(whole.minX, whole.minY, whole.minZ, whole.maxX, whole.maxY, whole.maxZ, camera.x, camera.y, camera.z), c, 1, false);
    }

    // ---- o nome

    static void name(Kind kind, Vec3 at, String text, int color, boolean edge) {
        MarkStyle m = style(kind);
        if (m.on) name(m, at, text, color, edge);
    }

    private static void name(MarkStyle m, Vec3 at, String text, int color, boolean edge) {
        if (m.name) Labels.add(at, text, m.color(color), edge, (float) m.letters, m.distance);
    }

    /** O nome de uma criatura ou de um recurso do Safari, na cor dele. */
    static void tag(Kind kind, Vec3 at, String text, int color, boolean rainbow, double size) {
        MarkStyle m = style(kind);
        if (m.on && m.name) Labels.tag(at, text, rainbow ? color : m.color(color), rainbow, (float) (m.letters * size), m.distance, (float) m.line);
    }

    /** Um pedaço do chão: a borda forte e o meio com um quarto da cor. */
    static void flat(Kind kind, double x, double z, double toX, double toZ, double y, int color, boolean through) {
        MarkStyle m = style(kind);
        if (!m.on) return;
        int c = m.color(color);
        GizmoStyle look = GizmoStyle.strokeAndFill(argb(m.line, c), THICK * (float) m.width, argb(0.25, c));
        double high = y + 0.01;
        top(Gizmos.rect(new Vec3(x, high, z), new Vec3(toX, high, z), new Vec3(toX, high, toZ), new Vec3(x, high, toZ), look), through);
    }

    // ---- a caixa

    private static void box(MarkStyle m, AABB b, int color, float strength, boolean through) {
        int faces = BoxShape.faces(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, camera.x, camera.y, camera.z);
        int c = m.color(color);
        if (Edition.FULL && through && m.behind > 0) pass(m, b, faces, c, strength * (float) m.behind, true);
        if (!Edition.FULL || !through || m.behind < 1) pass(m, b, faces, c, strength, false);
    }

    private static void pass(MarkStyle m, AABB b, int faces, int color, float strength, boolean top) {
        if (m.fill > 0) {
            GizmoStyle fill = GizmoStyle.fill(argb(m.fill * strength, color));
            for (int i = 0; i < 6; i++) if ((faces >> i & 1) != 0) side(b, i, fill, top);
        }
        if (m.shape != Shape.PLAIN && m.line > 0) outline(m, b, faces, color, strength, top);
    }

    private static void outline(MarkStyle m, AABB b, int faces, int color, float strength, boolean top) {
        int argb = argb(m.line * strength, color);
        float width = THICK * (float) m.width;
        double size = Math.max(b.getXsize(), Math.max(b.getYsize(), b.getZsize()));
        boolean whole = m.shape == Shape.EDGES || b.getCenter().distanceTo(camera) > size * FAR;
        for (int[] e : BoxShape.edges(faces)) {
            Vec3 from = corner(b, e[0]);
            Vec3 to = corner(b, e[1]);
            if (whole) {
                top(Gizmos.line(from, to, argb, width), top);
                continue;
            }
            Vec3 part = to.subtract(from).scale(CORNER);
            top(Gizmos.line(from, from.add(part), argb, width), top);
            top(Gizmos.line(to, to.subtract(part), argb, width), top);
        }
    }

    private static void top(GizmoProperties drawn, boolean top) { if (Edition.FULL && top) drawn.setAlwaysOnTop(); }

    private static Vec3 corner(AABB b, int bits) { return new Vec3((bits & 1) == 0 ? b.minX : b.maxX, (bits & 2) == 0 ? b.minY : b.maxY, (bits & 4) == 0 ? b.minZ : b.maxZ); }

    /** Uma face: x menor, x maior, y menor, y maior, z menor, z maior. */
    private static void side(AABB b, int face, GizmoStyle fill, boolean top) {
        int axis = face / 2;
        int high = face % 2 << axis;
        int one = 1 << (axis + 1) % 3;
        int two = 1 << (axis + 2) % 3;
        top(Gizmos.rect(corner(b, high), corner(b, high | one), corner(b, high | one | two), corner(b, high | two), fill), top);
    }

    private static int argb(double alpha, int rgb) { return Colors.argb(alpha, com.exemplo.paivapack.paint.Ink.see(rgb)); }
}
