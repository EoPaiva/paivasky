package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

/** O visual de um tipo de marca no mundo. Cada um pode ser mudado pelo jogador. */
public final class MarkStyle {
    /** O que aparece marcado. A cor é só a de amostra: algumas marcas têm mais de uma. */
    public enum Kind {
        STAR(0, 0xFFC08A, Shape.BODY), MINIBOSS(0, 0xFEE15C, Shape.BODY), FEL(0, 0xFF9ECF, Shape.BODY), WITHER(0, 0xFFFFFF, Shape.BODY),
        BAT(0, 0x8FB8FF, Shape.BODY), BAT_LINE(0, 0x8FB8FF, Shape.LINE), KEY(0, 0xC9B8FF, Shape.CORNERS), LIVID(0, 0x9BE8BF, Shape.BODY),
        BLOOD_MOB(0, 0x9BE8BF, Shape.CORNERS), LAST_SEEN(0, 0xFFC08A, Shape.CORNERS), MATE(0, 0x9BE8BF, Shape.BODY), THORN(0, 0xFF8A8A, Shape.BODY), SPIRIT_BEAR(0, 0xD0A6FF, Shape.BODY), SPIRIT_BOW(0, 0x5FD0E6, Shape.CORNERS),
        DRAGON(0, 0xFF8A8A, Shape.EDGES), DRAGON_LINE(0, 0xFF8A8A, Shape.LINE),
        WITHER_DOOR(1, 0xC9B8FF, Shape.CORNERS), BLOOD_DOOR(1, 0xFF6B6B, Shape.CORNERS), OPEN_DOOR(1, 0x9BE8BF, Shape.CORNERS), DOOR_ROUTE(1, 0x9BE8BF, Shape.LINE), GATE(1, 0xFFD58A, Shape.EDGES),
        ROUTE(2, 0xC9B8FF, Shape.LINE), SECRET(2, 0x9BE8BF, Shape.CORNERS), OTHER_SECRET(2, 0xB4B4B4, Shape.CORNERS), ETHERWARP(2, 0x8FB8FF, Shape.CORNERS), TELEPORT(2, 0x5FD0E6, Shape.CORNERS),
        CLICK(2, 0xFFD58A, Shape.CORNERS), BOOM(2, 0xFF8A8A, Shape.CORNERS), BREAK(2, 0xFFD58A, Shape.EDGES), PEARL(2, 0x5FD0E6, Shape.CORNERS), NOTE(2, 0xC9B8FF, Shape.CORNERS), MIMIC(2, 0xFF8A8A, Shape.CORNERS),
        NOW(3, 0x9BE8BF, Shape.CORNERS), SOON(3, 0xFFFFFF, Shape.CORNERS), WRONG(3, 0xFF8A8A, Shape.EDGES), PUZZLE_LINE(3, 0x9BE8BF, Shape.LINE),
        BEST_ORE(4, 0x9BE8BF, Shape.EDGES), NEAR_ORE(4, 0xFFFFFF, Shape.CORNERS), CORPSE(4, 0x7C9CFF, Shape.CORNERS), NODE(4, 0x5FD0E6, Shape.EDGES), OTHER(4, 0xFFFFFF, Shape.CORNERS), OTHER_LINE(4, 0xFFFFFF, Shape.LINE);

        /** Em qual grupo da tela de marcas. */
        public final int group;
        public final int sample;
        public final Shape shape;
        /** Vale para quem nunca mexeu nela. Não mudar. */
        public final MarkStyle normal;

        Kind(int group, int sample, Shape shape) {
            this.group = group;
            this.sample = sample;
            this.shape = shape;
            normal = new MarkStyle(shape);
        }

        // O que se procura agora continua forte atrás da parede. Aqui, e não na criação: ali as marcas ainda não existem
        static { for (Kind k : new Kind[] {SECRET, NOW, OPEN_DOOR, WITHER_DOOR, BLOOD_DOOR, KEY, ROUTE, MIMIC, CORPSE, NODE}) k.normal.behind = 0.85; BEST_ORE.normal.width = 1.6; }

        public boolean line() { return shape == Shape.LINE; }

        /** O brilho em volta do corpo só existe em mobs. */
        public boolean mob() { return shape == Shape.BODY; }

        /** Se vem com um nome escrito por cima. */
        public boolean named() { return !line() && (!mob() || this == LIVID || this == MATE) && this != BLOOD_MOB && this != WRONG && this != GATE && this != DRAGON; }

        /** Se pode aparecer atrás de blocos. */
        public boolean hidden() { return Edition.FULL && this != LIVID && this != BLOOD_MOB && this != GATE && this != DRAGON && this != BEST_ORE && this != NEAR_ORE; }

        public String label() {
            return switch (this) {
                case STAR -> t("Mobs com estrela", "Starred mobs");
                case MINIBOSS -> "Minibosses";
                case FEL -> t("Fels escondidos", "Hidden fels");
                case WITHER -> t("Withers do andar 7", "Floor 7 Withers");
                case BAT -> t("Morcegos", "Bats");
                case BAT_LINE -> t("Linha dos morcegos", "Bat line");
                case KEY -> t("Chaves", "Keys");
                case LIVID -> t("Livid certo", "Right Livid");
                case BLOOD_MOB -> t("Mobs do sangue", "Blood mobs");
                case LAST_SEEN -> t("Onde o mob foi visto", "Where a mob was seen");
                case MATE -> t("Companheiros", "Teammates");
                case THORN -> "Thorn";
                case SPIRIT_BEAR -> "Spirit Bear";
                case SPIRIT_BOW -> "Spirit Bow";
                case DRAGON -> t("Área de cada dragão", "Dragon areas");
                case DRAGON_LINE -> t("Linha do dragão", "Dragon line");
                case GATE -> t("Portão do andar 7", "Floor 7 gate");
                case MIMIC -> t("Baú do Mimic", "Mimic chest");
                case WITHER_DOOR -> t("Porta do Wither", "Wither door");
                case BLOOD_DOOR -> t("Porta do sangue", "Blood door");
                case OPEN_DOOR -> t("Porta que a chave abre", "Door the key opens");
                case DOOR_ROUTE -> t("Caminho até a porta", "Path to the door");
                case ROUTE -> t("Rota dos secrets", "Secret route");
                case SECRET -> t("Próximo secret", "Next secret");
                case OTHER_SECRET -> t("Outros secrets", "Other secrets");
                case ETHERWARP -> "Etherwarp";
                case TELEPORT -> t("Teleporte", "Teleport");
                case CLICK -> t("Alavancas e botões", "Levers and buttons");
                case BOOM -> "Superboom";
                case BREAK -> t("Blocos para quebrar", "Blocks to break");
                case PEARL -> t("Pérolas", "Pearls");
                case NOTE -> t("Suas anotações", "Your notes");
                case NOW -> t("Faça agora", "Do it now");
                case SOON -> t("Depois", "Later");
                case WRONG -> t("Errado", "Wrong");
                case PUZZLE_LINE -> t("Linhas dos enigmas", "Puzzle lines");
                case BEST_ORE -> t("Melhor bloco para minerar", "Best block to mine");
                case NEAR_ORE -> t("Blocos que quebram junto", "Blocks that break along");
                case CORPSE -> t("Corpos e achados do Mineshaft", "Mineshaft corpses and finds");
                case NODE -> "Ender Nodes";
                case OTHER -> t("Fora da dungeon", "Outside dungeons");
                case OTHER_LINE -> t("Linhas fora da dungeon", "Lines outside dungeons");
            };
        }

        public static String group(int n) {
            return switch (n) {
                case 0 -> "Mobs";
                case 1 -> t("Portas", "Doors");
                case 2 -> t("Rota", "Route");
                case 3 -> t("Enigmas", "Puzzles");
                default -> t("Resto do jogo", "Rest of the game");
            };
        }
    }

    public enum Shape { BODY, CORNERS, EDGES, PLAIN, LINE }

    /** As que servem para uma caixa, na ordem da tela. */
    public static final Shape[] BOXES = {Shape.CORNERS, Shape.EDGES, Shape.PLAIN};

    public boolean on = true;
    /** Negativo é a cor normal de cada marca. */
    public int color = -1;
    public Shape shape;
    /** Vezes a grossura normal. */
    public double width = 1;
    public double line = 1;
    public double fill = 0.14;
    /** Quanto dela sobra atrás de blocos; só nas marcas que podem aparecer ali. */
    public double behind = 0.6;
    public boolean name = true;
    public boolean distance = true;
    public double letters = 1;
    /** Luzes que andam pela linha, no sentido do caminho. */
    public boolean lights = true;

    @SuppressWarnings("unused") // o Gson
    private MarkStyle() { this(Shape.CORNERS); }

    MarkStyle(Shape shape) { this.shape = shape; }

    public int color(int normal) { return color < 0 ? normal : color; }

    public MarkStyle copy() {
        MarkStyle m = new MarkStyle(shape);
        m.on = on;
        m.color = color;
        m.take(this);
        return m;
    }

    /** Tudo menos a cor e se aparece: é o que "usar em todas" leva. O formato só muda entre os que servem para as duas. */
    public void take(MarkStyle from) {
        if (shape != Shape.LINE && from.shape != Shape.LINE && from.shape != Shape.BODY) shape = from.shape;
        width = from.width;
        line = from.line;
        fill = from.fill;
        behind = from.behind;
        name = from.name;
        distance = from.distance;
        letters = from.letters;
        lights = from.lights;
    }

    /** Um arquivo editado à mão não pode derrubar o jogo. */
    public MarkStyle fix(Kind kind) {
        if (shape == null || kind.line() != (shape == Shape.LINE) || shape == Shape.BODY && !kind.mob()) shape = kind.shape;
        width = PanelLook.within(width, 0.4, 4);
        line = part(line, 1);
        fill = part(fill, kind.normal.fill);
        behind = part(behind, kind.normal.behind);
        letters = PanelLook.within(letters, 0.5, 3);
        if (color > 0xFFFFFF) color = -1;
        return this;
    }

    private static double part(double v, double normal) { return Double.isFinite(v) ? Math.clamp(v, 0, 1) : normal; }

    public boolean plain(Kind kind) {
        MarkStyle n = kind.normal;
        return on && color < 0 && shape == n.shape && width == n.width && line == n.line && fill == n.fill && behind == n.behind && name && distance && letters == 1 && lights;
    }
}
