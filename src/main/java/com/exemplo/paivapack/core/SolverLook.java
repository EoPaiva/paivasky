package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.MarkStyle.Shape;

/** O visual de um solver, por cima do visual geral dos solvers. Como sai de fábrica, ele não muda nada. */
public final class SolverLook {
    public static final SolverLook PLAIN = new SolverLook();

    /** Negativo é a cor geral. */
    public int now = -1;
    public int soon = -1;
    public int wrong = -1;
    /** Vezes a opacidade e a grossura gerais. */
    public double opacity = 1;
    public double width = 1;
    /** Nulo é o formato geral. */
    public Shape shape;
    public boolean lines = true;
    public boolean texts = true;
    public boolean sounds = true;
    public boolean notices = true;

    /** A cor deste solver no lugar da geral, ou -1. */
    public int own(Kind kind) { return kind == Kind.NOW ? now : kind == Kind.SOON ? soon : kind == Kind.WRONG ? wrong : -1; }

    /** Escreve em {@code to} como a marca fica neste solver. Nada é criado: isto roda em cada quadro. */
    public void over(Kind kind, MarkStyle base, MarkStyle to) {
        to.shape = base.shape;
        to.take(base);
        to.on = base.on && (lines || !kind.line());
        // Quem desenha já traz a cor deste solver; a geral só vale onde ele não escolheu nenhuma
        to.color = kind.line() ? now >= 0 || soon >= 0 ? -1 : base.color : own(kind) >= 0 ? -1 : base.color;
        to.line = base.line * opacity;
        to.fill = base.fill * opacity;
        to.width = base.width * width;
        if (shape != null && !kind.line()) to.shape = shape;
        to.name = base.name && texts;
    }

    public SolverLook fix() {
        now = color(now);
        soon = color(soon);
        wrong = color(wrong);
        opacity = PanelLook.within(opacity, 0.1, 1);
        width = PanelLook.within(width, 0.4, 3);
        if (shape == Shape.BODY || shape == Shape.LINE) shape = null;
        return this;
    }

    private static int color(int c) { return c < 0 || c > 0xFFFFFF ? -1 : c; }

    public boolean plain() {
        return now < 0 && soon < 0 && wrong < 0 && opacity == 1 && width == 1 && shape == null && lines && texts && sounds && notices;
    }
}
