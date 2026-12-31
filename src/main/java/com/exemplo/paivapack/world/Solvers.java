package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.MarkStyle;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.Solver;
import com.exemplo.paivapack.core.SolverLook;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.paint.Colors;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.phys.Vec3;

/** O visual do solver que está desenhando agora. */
public final class Solvers {
    private static final Map<Kind, MarkStyle> styles = new EnumMap<>(Kind.class);
    private static SolverLook look;

    static {
        for (Kind k : new Kind[] {Kind.NOW, Kind.SOON, Kind.WRONG, Kind.PUZZLE_LINE}) styles.put(k, k.normal.copy());
    }

    private Solvers() { }

    public static boolean on(Solver s) { return s.on(PaivaPack.config()); }

    public static SolverLook look(Solver s) { return PaivaPack.config().solver(s); }

    /** Tudo o que for desenhado dentro disto usa as cores e o formato deste solver. */
    static void draw(Solver s, Runnable what) {
        look = look(s);
        try {
            what.run();
        } finally {
            look = null;
        }
    }

    /** O visual desta marca agora; nulo se nenhum solver está desenhando ou se a marca não é dos solvers. */
    static MarkStyle style(Kind kind, MarkStyle base) {
        MarkStyle to = look == null ? null : styles.get(kind);
        if (to != null) look.over(kind, base, to);
        return to;
    }

    static Kind kind(int color) { return color == Colors.WHITE ? Kind.SOON : color == Colors.DANGER ? Kind.WRONG : Kind.NOW; }

    /** Verde, branco e vermelho são o agora, o depois e o errado; as outras cores ficam como estão. */
    static int tint(int color) { return tint(look, color); }

    public static int tint(SolverLook look, int color) {
        if (look == null || color != Colors.READY && color != Colors.WHITE && color != Colors.DANGER) return color;
        int own = look.own(kind(color));
        return own < 0 ? color : own;
    }

    static void text(Vec3 at, String text, int color) { if (look == null || look.texts) Labels.add(at, text, tint(color), false); }

    static void note(Vec3 at, String text, int color) { if (look == null || look.texts) Labels.note(at, text, tint(color)); }

    static void arrow(Vec3 at, int color) { Labels.arrow(at, tint(color), 1); }
}
