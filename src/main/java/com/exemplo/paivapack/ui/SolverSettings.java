package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.MarkStyle.Shape;
import com.exemplo.paivapack.core.Solver;
import com.exemplo.paivapack.core.SolverLook;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Kit;
import com.exemplo.paivapack.ui.KitScreen.Tone;
import com.exemplo.paivapack.ui.KitScreen.Zone;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** O visual de um solver, na página dele no menu. */
final class SolverSettings {
    private static final int[] PALETTE = {-1, 0x9BE8BF, 0x5FD0E6, 0x8FB8FF, 0xC9B8FF, 0xFF9ECF, 0xFF8A8A, 0xFFC08A, 0xFEE15C, 0xFFFFFF};
    private static final Shape[] SHAPES = {null, Shape.CORNERS, Shape.EDGES, Shape.PLAIN};

    private final KitScreen s;
    private final Runnable changed;

    SolverSettings(KitScreen screen, Runnable changed) {
        s = screen;
        this.changed = changed;
    }

    private static Config c() { return PaivaPack.config(); }

    private void set(Solver solver, Consumer<SolverLook> change) {
        change.accept(c().solverToChange(solver));
        if (c().solver(solver).plain()) c().solvers.remove(solver);
        changed.run();
    }

    /** @return onde termina */
    float draw(Solver solver, float x, float y, float w) {
        SolverLook look = c().solver(solver);
        boolean many = solver.style();
        y = color(solver, "now", many ? t("Agora", "Now") : t("Cor", "Color"), look.now, Kind.NOW, Colors.READY, x, y, w, v -> set(solver, l -> l.now = v));
        if (many) {
            y = color(solver, "soon", t("Depois", "Later"), look.soon, Kind.SOON, Colors.WHITE, x, y, w, v -> set(solver, l -> l.soon = v));
            y = color(solver, "wrong", t("Errado", "Wrong"), look.wrong, Kind.WRONG, Colors.DANGER, x, y, w, v -> set(solver, l -> l.wrong = v));
        }
        y += 3;
        if (many || solver.menu()) y += s.slider("d:solver:opacity", t("Opacidade", "Opacity"), 0.1, 1, 0.05, look.opacity, SolverSettings::percent, x, y, w, v -> set(solver, l -> l.opacity = v)) + 5;
        if (many) {
            y += s.slider("d:solver:width", t("Grossura", "Width"), 0.4, 3, 0.1, look.width, SolverSettings::percent, x, y, w, v -> set(solver, l -> l.width = v)) + 7;
            int now = 0;
            for (int i = 1; i < SHAPES.length; i++) if (look.shape == SHAPES[i]) now = i;
            s.chooser(new String[] {"d:shape:0", "d:shape:1", "d:shape:2", "d:shape:3"}, new String[] {t("Geral", "General"), t("Cantos", "Corners"), t("Linhas", "Lines"), t("Fundo", "Fill")}, now, -1, x, y, w,
                    Zone.DETAIL, i -> set(solver, l -> l.shape = SHAPES[i]));
            y += 25;
        }
        if (solver.lines()) y = option("lines", t("Linhas e caminhos", "Lines and paths"), look.lines, x, y, w, () -> set(solver, l -> l.lines = !l.lines));
        if (solver.texts()) y = option("texts", t("Textos e números", "Text and numbers"), look.texts, x, y, w, () -> set(solver, l -> l.texts = !l.texts));
        if (solver.sounds()) y = option("sounds", t("Som", "Sound"), look.sounds, x, y, w, () -> set(solver, l -> l.sounds = !l.sounds));
        if (solver.notices()) y = option("notices", solver == Solver.QUIZ ? t("Resposta no chat e no meio da tela", "Answer in chat and mid-screen") : t("Contagem no meio da tela", "Countdown mid-screen"), look.notices, x, y, w,
                () -> set(solver, l -> l.notices = !l.notices));
        y += 4;
        if (!look.plain()) {
            s.button("d:solver:reset", t("Voltar ao de fábrica", "Restore defaults"), x, y, w, Zone.DETAIL, Tone.QUIET, () -> {
                c().solvers.remove(solver);
                changed.run();
            });
            y += 23;
        }
        return y;
    }

    private static String percent(double v) { return Math.round(v * 100) + "%"; }

    private float option(String id, String name, boolean on, float x, float y, float w, Runnable act) {
        s.k.label(name, x, y + 2, w - 28, on ? Kit.TEXT : Kit.SOFT, 8.5F, false);
        s.toggle("d:solver:" + id, x + w - 20, y, on, Zone.DETAIL, act);
        return y + 17;
    }

    /** A primeira é a cor geral dos solvers. */
    private float color(Solver solver, String id, String name, int now, Kind kind, int normal, float x, float y, float w, IntConsumer pick) {
        s.k.text(name, x, y, Kit.SOFT, 8.5F, false);
        float at = x + 40, pitch = Math.min(16, (w - 40) / PALETTE.length);
        for (int i = 0; i < PALETTE.length; i++) {
            int rgb = PALETTE[i];
            String key = "d:solver:" + id + ":" + i;
            boolean over = s.hit(key, at - 1, y - 3, pitch, 15, Zone.DETAIL, () -> pick.accept(rgb));
            s.k.plate(at, y - 2, 12, 12, now == rgb ? Kit.TEXT : over ? Kit.SOFT : Kit.EDGE);
            s.k.plate(at + 1.5F, y - 0.5F, 9, 9, 0xFF000000 | (rgb < 0 ? c().mark(kind).color(normal) : rgb));
            s.ring(key, at, y - 2, 12, 12);
            at += pitch;
        }
        return y + 17;
    }
}
