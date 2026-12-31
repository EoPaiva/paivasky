package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

/** Os solvers das dungeons, cada um com a sua chave e o seu visual. Desligado, ele não calcula nada. */
public enum Solver {
    BOULDER("solveBoulder", "Boxes-Room", Has.WORLD), BEAMS("solveBeams", "Creeper-Room", Has.WORLD), BLAZE("solveBlaze", "Blaze-Room", Has.WORLD),
    ICE_PATH("solveIcePath", "Ice-Silverfish", Has.WORLD), ICE_FILL("solveIceFill", "Ice-Path", Has.LINES | Has.STYLE), QUIZ("solveQuiz", "Trivia", Has.WORLD | Has.NOTICES),
    MAZE("solveMaze", "Teleport-Pad", Has.WORLD), WEIRDOS("solveWeirdos", "Three-Chests", Has.STYLE | Has.TEXTS), TIC_TAC_TOE("solveTicTacToe", "Tic-Tac-Toe", Has.STYLE | Has.TEXTS),
    WATER("solveWater", "Water", Has.WORLD | Has.SOUNDS | Has.NOTICES),
    ORDER("solveOrder", null, 0), PANES("solvePanes", null, 0), STARTS("solveStarts", null, 0), COLORS("solveColors", null, 0), SAME("solveSame", null, Has.TEXTS),
    SIMON("solveSimon", null, Has.STYLE | Has.TEXTS), ARROWS("solveArrows", null, Has.TEXTS), TARGETS("solveTargets", null, Has.STYLE | Has.TEXTS), LIGHTS("solveLights", null, Has.STYLE),
    SPOTS("solveSpots", null, Has.STYLE | Has.TEXTS), LIVID("solveLivid", null, Has.OWN_MARK);

    /** O que cada um tem para ajustar. */
    private static final class Has {
        static final int LINES = 1, TEXTS = 2, SOUNDS = 4, NOTICES = 8, STYLE = 16, OWN_MARK = 32;
        static final int WORLD = LINES | TEXTS | STYLE;
    }

    /** O campo da configuração que liga este. */
    public final String option;
    private final String room;
    private final int has;

    Solver(String option, String room, int has) {
        this.option = option;
        this.room = room;
        this.has = has;
    }

    public boolean lines() { return (has & Has.LINES) != 0; }

    public boolean texts() { return (has & Has.TEXTS) != 0; }

    public boolean sounds() { return (has & Has.SOUNDS) != 0; }

    public boolean notices() { return (has & Has.NOTICES) != 0; }

    /** Desenha caixas no mundo: tem formato e grossura. */
    public boolean style() { return (has & Has.STYLE) != 0; }

    /** Usa uma marca só dele, na tela de marcas. */
    public boolean ownMark() { return (has & Has.OWN_MARK) != 0; }

    /** É um dos enigmas, que valem uma sala inteira. */
    public boolean puzzle() { return room != null; }

    /** Marca espaços de um menu. */
    public boolean menu() { return ordinal() >= ORDER.ordinal() && ordinal() <= SAME.ordinal(); }

    public String name(boolean english) {
        return switch (this) {
            case BOULDER -> "Boulder";
            case BEAMS -> "Creeper Beams";
            case BLAZE -> "Blaze (Higher Or Lower)";
            case ICE_PATH -> "Silverfish (Ice Path)";
            case ICE_FILL -> "Ice Fill";
            case QUIZ -> "Quiz";
            case MAZE -> "Teleport Maze";
            case WEIRDOS -> "Three Weirdos";
            case TIC_TAC_TOE -> "Tic Tac Toe";
            case WATER -> "Water Board";
            case ORDER -> english ? "Terminal: click in order" : "Terminal: clicar em ordem";
            case PANES -> english ? "Terminal: correct the panes" : "Terminal: acender os vidros";
            case STARTS -> english ? "Terminal: what starts with" : "Terminal: começa com a letra";
            case COLORS -> english ? "Terminal: select the color" : "Terminal: escolher a cor";
            case SAME -> english ? "Terminal: same color" : "Terminal: deixar tudo da mesma cor";
            case SIMON -> "Simon Says";
            case ARROWS -> english ? "Arrow align" : "Alinhar as setas";
            case TARGETS -> english ? "Targets (fourth device)" : "Alvos (quarto aparelho)";
            case LIGHTS -> english ? "Lights" : "Luzes";
            case SPOTS -> english ? "Where terminals are" : "Onde ficam os terminais";
            case LIVID -> "Livid";
        };
    }

    public String label() { return name(Words.english()); }

    public String detail(boolean english) {
        return switch (this) {
            case BOULDER -> english ? "Which boxes to push and the button to press." : "Quais caixas empurrar e o botão a apertar.";
            case BEAMS -> english ? "Which lanterns to shoot, two by two." : "Em quais lanternas atirar, duas a duas.";
            case BLAZE -> english ? "The order of the blazes. The wrong ones turn red." : "A ordem dos blazes. Os errados ficam vermelhos.";
            case ICE_PATH -> english ? "Where to hit the silverfish from and where it slides." : "De onde bater no silverfish e por onde ele escorrega.";
            case ICE_FILL -> english ? "The path that covers all the ice without repeating." : "O caminho que passa por todo o gelo sem repetir.";
            case QUIZ -> english ? "The right answer, in chat and on the button." : "A resposta certa, no chat e no botão.";
            case MAZE -> english ? "The pad that gets you out, or the best to try." : "A placa que leva à saída, ou a melhor para tentar.";
            case WEIRDOS -> english ? "The right chest, from what the three said." : "O baú certo, pelo que os três disseram.";
            case TIC_TAC_TOE -> english ? "The best move." : "A melhor jogada.";
            case WATER -> english ? "The levers in order and when to pull each." : "As alavancas em ordem e a hora de cada uma.";
            case ORDER -> english ? "The next three numbers, the next one strongest." : "Os três próximos números, o da vez mais forte.";
            case PANES -> english ? "The panes that are still red." : "Os vidros que ainda estão vermelhos.";
            case STARTS -> english ? "The items that start with the letter." : "Os itens que começam com a letra.";
            case COLORS -> english ? "The items of the color it asks for." : "Os itens da cor pedida.";
            case SAME -> english ? "How many clicks in each. Negative is right click." : "Quantos cliques em cada um. Negativo é o botão direito.";
            case SIMON -> english ? "The next button and the one after it." : "O próximo botão e o seguinte.";
            case ARROWS -> english ? "How many clicks are left on each arrow." : "Quantos cliques faltam em cada seta.";
            case TARGETS -> english ? "The targets that were already hit." : "Os alvos que já foram.";
            case LIGHTS -> english ? "The levers that are still off." : "As alavancas que ainda estão apagadas.";
            case SPOTS -> english ? "Terminals, levers and devices left in this part." : "Terminais, alavancas e aparelhos que faltam nesta parte.";
            case LIVID -> english ? "The right one, and when it can be hit." : "O certo, e quando ele passa a tomar dano.";
        };
    }

    public boolean on(Config c) {
        return switch (this) {
            case BOULDER -> c.solveBoulder;
            case BEAMS -> c.solveBeams;
            case BLAZE -> c.solveBlaze;
            case ICE_PATH -> c.solveIcePath;
            case ICE_FILL -> c.solveIceFill;
            case QUIZ -> c.solveQuiz;
            case MAZE -> c.solveMaze;
            case WEIRDOS -> c.solveWeirdos;
            case TIC_TAC_TOE -> c.solveTicTacToe;
            case WATER -> c.solveWater;
            case ORDER -> c.solveOrder;
            case PANES -> c.solvePanes;
            case STARTS -> c.solveStarts;
            case COLORS -> c.solveColors;
            case SAME -> c.solveSame;
            case SIMON -> c.solveSimon;
            case ARROWS -> c.solveArrows;
            case TARGETS -> c.solveTargets;
            case LIGHTS -> c.solveLights;
            case SPOTS -> c.solveSpots;
            case LIVID -> c.solveLivid;
        };
    }

    public void set(Config c, boolean on) {
        switch (this) {
            case BOULDER -> c.solveBoulder = on;
            case BEAMS -> c.solveBeams = on;
            case BLAZE -> c.solveBlaze = on;
            case ICE_PATH -> c.solveIcePath = on;
            case ICE_FILL -> c.solveIceFill = on;
            case QUIZ -> c.solveQuiz = on;
            case MAZE -> c.solveMaze = on;
            case WEIRDOS -> c.solveWeirdos = on;
            case TIC_TAC_TOE -> c.solveTicTacToe = on;
            case WATER -> c.solveWater = on;
            case ORDER -> c.solveOrder = on;
            case PANES -> c.solvePanes = on;
            case STARTS -> c.solveStarts = on;
            case COLORS -> c.solveColors = on;
            case SAME -> c.solveSame = on;
            case SIMON -> c.solveSimon = on;
            case ARROWS -> c.solveArrows = on;
            case TARGETS -> c.solveTargets = on;
            case LIGHTS -> c.solveLights = on;
            case SPOTS -> c.solveSpots = on;
            case LIVID -> c.solveLivid = on;
        }
    }

    /** O solver desta opção, ou nulo. */
    public static Solver named(String option) {
        for (Solver s : values()) if (s.option.equals(option)) return s;
        return null;
    }

    /** O enigma desta sala, ou nulo. */
    public static Solver room(String name) {
        for (Solver s : values()) if (s.room != null && name.startsWith(s.room)) return s;
        return null;
    }

    public static boolean anyPuzzle(Config c) {
        for (Solver s : values()) if (s.puzzle() && s.on(c)) return true;
        return false;
    }

    /** O nome do grupo dele no menu. */
    public String group() { return puzzle() ? t("Enigmas", "Puzzles") : menu() ? t("Terminais", "Terminals") : this == LIVID ? "Boss" : t("Aparelhos do andar 7", "Floor 7 devices"); }
}
