package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

/** O visual de um tipo de marca no mundo. Cada um pode ser mudado pelo jogador. */
public final class MarkStyle {
    /** O que aparece marcado. A cor é só a de amostra: algumas marcas têm mais de uma. */
    public enum Kind {
        STAR(0, 0xFFC08A, Shape.BODY), MINIBOSS(0, 0xFEE15C, Shape.BODY), FEL(0, 0xFF9ECF, Shape.BODY), SKELETON_MASTER(0, 0x5FD0E6, Shape.BODY), WITHER(0, 0xFFFFFF, Shape.BODY),
        BAT(0, 0x8FB8FF, Shape.BODY), BAT_LINE(0, 0x8FB8FF, Shape.LINE), KEY(0, 0xC9B8FF, Shape.CORNERS), LIVID(0, 0x9BE8BF, Shape.BODY),
        BLOOD_MOB(0, 0x9BE8BF, Shape.CORNERS), BLOOD_LINE(0, 0x9BE8BF, Shape.LINE), LAST_SEEN(0, 0xFFC08A, Shape.CORNERS), MATE(0, 0x9BE8BF, Shape.BODY), THORN(0, 0xFF8A8A, Shape.BODY), SPIRIT_BEAR(0, 0xD0A6FF, Shape.BODY), SPIRIT_BOW(0, 0x5FD0E6, Shape.CORNERS),
        DRAGON(0, 0xFF8A8A, Shape.EDGES), DRAGON_LINE(0, 0xFF8A8A, Shape.LINE), DRAGON_TIME(0, 0xFF8A8A, Shape.CORNERS),
        WITHER_DOOR(1, 0xC9B8FF, Shape.CORNERS), BLOOD_DOOR(1, 0xFF6B6B, Shape.CORNERS), OPEN_DOOR(1, 0x9BE8BF, Shape.CORNERS), DOOR_ROUTE(1, 0x9BE8BF, Shape.LINE), GATE(1, 0xFFD58A, Shape.EDGES),
        ROUTE(2, 0xC9B8FF, Shape.LINE), SECRET(2, 0x9BE8BF, Shape.CORNERS), OTHER_SECRET(2, 0xB4B4B4, Shape.CORNERS), ETHERWARP(2, 0x8FB8FF, Shape.CORNERS), TELEPORT(2, 0x5FD0E6, Shape.CORNERS),
        CLICK(2, 0xFFD58A, Shape.CORNERS), BOOM(2, 0xFF8A8A, Shape.CORNERS), BREAK(2, 0xFFD58A, Shape.EDGES), PEARL(2, 0x5FD0E6, Shape.CORNERS), NOTE(2, 0xC9B8FF, Shape.CORNERS), MIMIC(2, 0xFF8A8A, Shape.CORNERS), CLICKED(2, 0x9BE8BF, Shape.CORNERS), DUNGEON_PLACE(2, 0xD0A6FF, Shape.CORNERS),
        NOW(3, 0x9BE8BF, Shape.CORNERS), SOON(3, 0xFFFFFF, Shape.CORNERS), WRONG(3, 0xFF8A8A, Shape.EDGES), PUZZLE_LINE(3, 0x9BE8BF, Shape.LINE),
        BEST_ORE(4, 0x9BE8BF, Shape.EDGES), NEAR_ORE(4, 0xFFFFFF, Shape.CORNERS), CORPSE(4, 0x7C9CFF, Shape.CORNERS), CRITTER(4, 0x9BE8BF, Shape.CORNERS), SAFARI_PLACE(4, 0xFFD58A, Shape.CORNERS), NODE(4, 0x5FD0E6, Shape.EDGES), NODE_LINE(4, 0x5FD0E6, Shape.LINE),
        MINE_PLACE(4, 0xC9B8FF, Shape.CORNERS), CAPSULE(4, 0x9BE8BF, Shape.LINE),
        BLOCK(5, 0xC9B8FF, Shape.EDGES), AIM(5, 0x9BE8BF, Shape.CORNERS), WAND(5, 0x9BE8BF, Shape.CORNERS), WAY(5, 0xC9B8FF, Shape.LINE), RACE(5, 0x9BE8BF, Shape.CORNERS), GHOST(5, 0xFFFFFF, Shape.LINE), BEAM(5, 0xC9B8FF, Shape.LINE),
        SLAYER(5, 0xFF8A8A, Shape.CORNERS), SLAYER_LINE(5, 0xFF8A8A, Shape.LINE), BOSS(5, 0xFF5C5C, Shape.TOWER), ZEALOT(5, 0xF5B3EC, Shape.TOWER), END(5, 0xD0A6FF, Shape.CORNERS), KUUDRA(5, 0xFFC08A, Shape.CORNERS), RIFT(5, 0xD0A6FF, Shape.CORNERS), HUNT(5, 0xFFD58A, Shape.CORNERS), HIVE(5, 0xFFB52E, Shape.CORNERS), FISHING(5, 0x5FD0E6, Shape.CORNERS),
        FARM(5, 0x9BE8BF, Shape.CORNERS), PEST(5, 0xFF8A5C, Shape.CORNERS), PEST_LINE(5, 0xFF8A5C, Shape.LINE), FOREST(5, 0x9BE8BF, Shape.CORNERS), DIANA(5, 0xFFD58A, Shape.CORNERS), DIANA_LINE(5, 0xFFD58A, Shape.LINE), FINDS(5, 0xFF9ECF, Shape.CORNERS), GAMES(5, 0x9BE8BF, Shape.CORNERS),
        GYRO(5, 0x9BE8BF, Shape.RING), HOTSPOT(5, 0xFF9ECF, Shape.RING), LOOT_RANGE(5, 0x9BE8BF, Shape.RING), TRAPPER(5, 0x9BE8BF, Shape.RING), OTHER(5, 0xFFFFFF, Shape.CORNERS), OTHER_LINE(5, 0xFFFFFF, Shape.LINE),
        ALERT(6, 0xFFFFFF, Shape.TEXT), COUNTDOWN(6, 0x9BE8BF, Shape.TEXT), DROP(6, 0xFFD58A, Shape.TEXT), PLACE_TITLE(6, 0xFFFFFF, Shape.TEXT), WAYPOINT(6, 0xC9B8FF, Shape.TEXT), FLOATING(6, 0x9BE8BF, Shape.TEXT), ARROW(6, 0x9BE8BF, Shape.LINE),
        HEALTH(6, 0xFF6B6B, Shape.BAR), MANA(6, 0x6FA8FF, Shape.BAR), DEFENSE(6, 0x9BE8BF, Shape.TEXT), LOW_HEALTH(6, 0xE04848, Shape.SCREEN), COLD(6, 0x9FD4FF, Shape.SCREEN), TAB(6, 0xC9B8FF, Shape.TEXT),
        FOUND_SLOT(7, 0xFFFFFF, Shape.SLOT), REST_SLOT(7, 0x000000, Shape.SLOT), HELP_SLOT(7, 0x9BE8BF, Shape.SLOT), LOCKED_SLOT(7, 0xFFFFFF, Shape.SLOT), BOUND_SLOT(7, 0xC9B8FF, Shape.SLOT), RARITY_SLOT(7, 0xFFD58A, Shape.SLOT), COOLDOWN_SLOT(7, 0x000000, Shape.SLOT),
        OFFER_BADGE(7, 0xFFD58A, Shape.TEXT), INSTANT_BADGE(7, 0x9BE8BF, Shape.TEXT);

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
        static { for (Kind k : new Kind[] {SECRET, NOW, OPEN_DOOR, WITHER_DOOR, BLOOD_DOOR, KEY, ROUTE, MIMIC, CORPSE, NODE}) k.normal.behind = 0.85; BEST_ORE.normal.width = 1.6;
            WAY.normal.behind = RACE.normal.behind = 0.85;
            normal(BLOCK, 0.95, 0.16);
            normal(GYRO, 0.95, 0.1);
            normal(LOOT_RANGE, 0.8, 0);
            normal(TRAPPER, 0.9, 0);
            normal(HEALTH, 1, 0.42);
            normal(MANA, 1, 0.42);
            normal(TAB, 1, 0.55);
            normal(FOUND_SLOT, 1, 0.22);
            normal(REST_SLOT, 1, 0.72);
            normal(HELP_SLOT, 1, 0.45);
            normal(LOCKED_SLOT, 0.55, 0);
            normal(BOUND_SLOT, 1, 0);
            normal(RARITY_SLOT, 0.9, 0.42);
            normal(COOLDOWN_SLOT, 1, 0.63);
        }

        private static void normal(Kind k, double line, double fill) {
            k.normal.line = line;
            k.normal.fill = fill;
        }

        public boolean line() { return shape == Shape.LINE; }

        /** O brilho em volta do corpo só existe em mobs. */
        public boolean mob() { return shape == Shape.BODY; }

        /** Se vem com um nome escrito por cima. */
        public boolean named() { return !line() && (!mob() || this == LIVID || this == MATE || this == SKELETON_MASTER) && !screen() && !SILENT.contains(this); }

        /** O que fica na tela, e não no mundo. */
        public boolean screen() { return group >= 6; }

        /** Letras com tamanho próprio, mesmo sem um nome para ligar. */
        public boolean letters() { return named() || shape == Shape.TEXT || shape == Shape.BAR; }

        /** Se há um traço para engrossar. */
        public boolean thick() { return shape != Shape.TOWER && shape != Shape.TEXT && this != REST_SLOT && this != COOLDOWN_SLOT || this == ALERT || this == COUNTDOWN || this == PLACE_TITLE || this == DROP; }

        public boolean lined() { return shape != Shape.TOWER && this != REST_SLOT && this != COOLDOWN_SLOT; }

        public boolean filled() { return !line() && shape != Shape.TOWER && shape != Shape.TEXT && shape != Shape.SCREEN || this == TAB; }

        /** A raridade é a própria cor: pintar todas de uma só tiraria o sentido. */
        public boolean painted() { return this != RARITY_SLOT; }

        /** Se pode sumir por aqui; o resto da tela já tem a opção dele no menu. */
        public boolean switched() { return !screen() && shape != Shape.TOWER || this == FLOATING || this == ARROW || this == WAYPOINT; }

        public boolean lit() { return this == ROUTE || this == DOOR_ROUTE || this == WAY; }

        /** De quem ela copia o visual enquanto ninguém mexe nela: antes todas estas eram uma só. */
        public Kind parent() {
            if (group != 4 && group != 5 && !LATER.contains(this) || this == OTHER || this == OTHER_LINE || this == BLOCK || shape == Shape.RING || shape == Shape.TOWER || ordinal() >= BEST_ORE.ordinal() && ordinal() <= NODE.ordinal()) return null;
            return line() ? OTHER_LINE : OTHER;
        }

        private static final java.util.Set<Kind> LATER = java.util.EnumSet.of(BLOOD_LINE, DRAGON_TIME, CLICKED, DUNGEON_PLACE);
        private static final java.util.Set<Kind> SILENT = java.util.EnumSet.of(BLOOD_MOB, WRONG, GATE, DRAGON, CLICKED, BLOCK, AIM, WAND, FOREST, FISHING, GYRO, LOOT_RANGE, BOSS, ZEALOT);
        private static final java.util.Set<Kind> SEEN = java.util.EnumSet.of(LIVID, BLOOD_MOB, BLOOD_LINE, GATE, DRAGON, BEST_ORE, NEAR_ORE, BLOCK, AIM, WAND, GHOST, BEAM, FISHING, FOREST, HUNT, BOSS, ZEALOT);
        /** Lugares parados, o boss e o Special Zealot, que podem ganhar um feixe de luz por cima. */
        private static final java.util.Set<Kind> TALL = java.util.EnumSet.of(DRAGON_TIME, SECRET, OTHER_SECRET, ETHERWARP, CLICK, BOOM, PEARL, NOTE, MIMIC, DUNGEON_PLACE, CORPSE, MINE_PLACE, RACE, SLAYER, END, KUUDRA, RIFT, HIVE, HOTSPOT, FARM, DIANA, FINDS, GAMES, OTHER, WAYPOINT, BOSS, ZEALOT);

        // Lugares para onde se anda: cor forte, caixa mais cheia e, fora das salas da dungeon, o feixe
        static {
            for (Kind k : values()) {
                MarkStyle m = k.normal;
                m.strong = k == WAYPOINT || k == HOTSPOT || k.shape == Shape.TOWER || k == OTHER || k == OTHER_LINE || k.parent() != null || (k.group == 1 || k.group == 2 || k.group == 4) && k != OTHER_SECRET;
                m.tower = TALL.contains(k) && (k.group != 2 || k.parent() != null);
                if (!m.strong || k.line() || k == WAYPOINT || k.shape == Shape.TOWER) continue;
                m.fill = 0.24;
                m.width = Math.max(m.width, 1.3);
                m.behind = 0.85;
            }
            // O Safari segue o Sparkling Mutuals: só as doze linhas, na cor pura, iguais na frente e atrás dos blocos
            for (Kind k : new Kind[] {CRITTER, SAFARI_PLACE}) {
                MarkStyle m = k.normal;
                m.shape = Shape.EDGES;
                m.strong = false;
                m.fill = 0;
                m.behind = 1;
                m.width = k == CRITTER ? 0.67 : 1;
                m.distance = false;
            }
            WAYPOINT.normal.behind = 0.85;
            WAYPOINT.normal.letters = 1.2;
        }

        public boolean tall() { return TALL.contains(this); }

        /** Se tem um tom para reforçar: em uma marca branca o ajuste não faria nada. */
        public boolean vivid() { return (!screen() || this == WAYPOINT) && this != SOON && this != GHOST && this != WITHER && this != NEAR_ORE; }

        /** Se pode aparecer atrás de blocos. */
        public boolean hidden() { return Edition.FULL && this == WAYPOINT || Edition.FULL && !screen() && (shape != Shape.RING || this == HOTSPOT) && !SEEN.contains(this); }

        public String label() {
            return switch (this) {
                case STAR -> t("Mobs com estrela", "Starred mobs");
                case MINIBOSS -> "Minibosses";
                case FEL -> t("Fels escondidos", "Hidden fels");
                case SKELETON_MASTER -> "Skeleton Masters";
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
                case PUZZLE_LINE -> t("Linhas dos solvers", "Solver lines");
                case BEST_ORE -> t("Melhor bloco para minerar", "Best block to mine");
                case NEAR_ORE -> t("Blocos que quebram junto", "Blocks that break along");
                case CORPSE -> t("Corpos e achados do Mineshaft", "Mineshaft corpses and finds");
                case NODE -> "Ender Nodes";
                case CRITTER -> t("Criaturas do Safari", "Safari critters");
                case SAFARI_PLACE -> t("Recursos do Safari", "Safari resources");
                case BLOOD_LINE -> t("Linha dos mobs do sangue", "Blood mob line");
                case DRAGON_TIME -> t("Onde o dragão nasce", "Where the dragon spawns");
                case CLICKED -> t("Secrets já clicados", "Secrets already clicked");
                case DUNGEON_PLACE -> t("Outros lugares da dungeon", "Other dungeon places");
                case NODE_LINE -> t("Linha dos Ender Nodes", "Ender Node line");
                case MINE_PLACE -> t("Lugares e blocos das minas", "Mining places and blocks");
                case CAPSULE -> t("Trajeto da cápsula", "Capsule path");
                case BLOCK -> t("Bloco na mira", "Block you look at");
                case AIM -> t("Destino do Etherwarp", "Etherwarp target");
                case WAND -> t("Prévia da varinha", "Wand preview");
                case WAY -> t("Caminho até um lugar", "Path to a place");
                case RACE -> t("Corridas", "Races");
                case GHOST -> t("Fantasma do recorde", "Record ghost");
                case BEAM -> t("Raio do mago", "Mage beam");
                case SLAYER -> t("Slayers e bosses", "Slayers and bosses");
                case SLAYER_LINE -> t("Linhas dos slayers", "Slayer lines");
                case BOSS -> t("Feixe no boss", "Beam on the boss");
                case ZEALOT -> t("Feixe no Special Zealot", "Beam on the Special Zealot");
                case END -> "The End";
                case KUUDRA -> "Kuudra";
                case RIFT -> "Rift";
                case HUNT -> t("Caça", "Hunting");
                case HIVE -> "Honeyhives";
                case FISHING -> t("Pesca", "Fishing");
                case FARM -> t("Fazenda e Garden", "Farming and Garden");
                case PEST -> t("Pragas do Garden", "Garden pests");
                case PEST_LINE -> t("Linha das pragas", "Pest lines");
                case FOREST -> t("Árvores", "Trees");
                case DIANA -> "Diana";
                case DIANA_LINE -> t("Linha da Diana", "Diana line");
                case FINDS -> t("Almas, ovos e relíquias", "Souls, eggs and relics");
                case GAMES -> t("Dojo e Carnival", "Dojo and Carnival");
                case GYRO -> t("Círculo da Gyrokinetic Wand", "Gyrokinetic Wand circle");
                case HOTSPOT -> t("Hotspots de pesca", "Fishing hotspots");
                case LOOT_RANGE -> t("Alcance do loot da pesca", "Fishing loot range");
                case TRAPPER -> t("Círculo do Trapper", "Trapper circle");
                case ALERT -> t("Avisos no meio da tela", "Alerts on screen");
                case COUNTDOWN -> t("Contagens", "Countdowns");
                case DROP -> t("Drop raro no centro", "Rare drop in the center");
                case PLACE_TITLE -> t("Nome do lugar", "Place name");
                case WAYPOINT -> t("Nomes dos waypoints", "Waypoint names");
                case FLOATING -> t("Textos soltos no mundo", "Floating texts");
                case ARROW -> t("Setas na borda da tela", "Arrows at the screen edge");
                case HEALTH -> t("Barra de vida", "Health bar");
                case MANA -> t("Barra de mana", "Mana bar");
                case DEFENSE -> t("Defesa", "Defense");
                case LOW_HEALTH -> t("Bordas com pouca vida", "Low health edges");
                case COLD -> t("Bordas do frio", "Cold edges");
                case TAB -> t("Lista do Tab", "Tab list");
                case FOUND_SLOT -> t("Item achado na pesquisa", "Item found by the search");
                case REST_SLOT -> t("Itens fora da pesquisa", "Items the search leaves out");
                case HELP_SLOT -> t("Onde clicar nos menus", "Where to click in menus");
                case LOCKED_SLOT -> t("Espaço trancado", "Locked slot");
                case BOUND_SLOT -> t("Espaços ligados", "Bound slots");
                case RARITY_SLOT -> t("Fundo da raridade", "Rarity background");
                case COOLDOWN_SLOT -> t("Espera das habilidades", "Ability cooldowns");
                case OFFER_BADGE -> t("Shard para sell offer", "Shard for a sell offer");
                case INSTANT_BADGE -> t("Shard para instasell", "Shard to insta-sell");
                case OTHER -> t("Fora da dungeon", "Outside dungeons");
                case OTHER_LINE -> t("Linhas fora da dungeon", "Lines outside dungeons");
            };
        }

        public static final int GROUPS = 8;

        public static String group(int n) {
            return switch (n) {
                case 0 -> "Mobs";
                case 1 -> t("Portas", "Doors");
                case 2 -> t("Rota", "Route");
                case 3 -> "Dungeon Solvers";
                case 4 -> t("Mineração e Safari", "Mining and Safari");
                case 5 -> t("Resto do jogo", "Rest of the game");
                case 6 -> t("Avisos e barras", "Alerts and bars");
                default -> t("Inventário", "Inventory");
            };
        }
    }

    /** Os quatro primeiros o jogador troca entre si; os outros são de uma marca só. */
    public enum Shape {
        BODY, CORNERS, EDGES, PLAIN, LINE, RING, SLOT, TEXT, BAR, SCREEN, TOWER;

        boolean free() { return ordinal() <= PLAIN.ordinal(); }
    }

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
    /** A cor normal com mais força. Nulo é um arquivo de antes disto existir: {@link #fix} põe o de fábrica. */
    public Boolean strong;
    /** O feixe de luz para cima, como o de um beacon. */
    public Boolean tower;
    public double towerWidth = 1;
    public double towerLine = 1;

    @SuppressWarnings("unused") // o Gson
    private MarkStyle() { this(Shape.CORNERS); }

    MarkStyle(Shape shape) { this.shape = shape; }

    public int color(int normal) { return color >= 0 ? color : Boolean.TRUE.equals(strong) ? Vivid.of(normal) : normal; }

    public MarkStyle copy() {
        MarkStyle m = new MarkStyle(shape);
        m.on = on;
        m.color = color;
        m.strong = strong;
        m.tower = tower;
        m.take(this);
        return m;
    }

    /** Tudo menos a cor, se aparece e se tem feixe: é o que "usar em todas" leva. O formato só muda entre os que servem para as duas. */
    public void take(MarkStyle from) {
        if (shape.free() && from.shape.free() && from.shape != Shape.BODY) shape = from.shape;
        width = from.width;
        line = from.line;
        fill = from.fill;
        behind = from.behind;
        name = from.name;
        distance = from.distance;
        letters = from.letters;
        lights = from.lights;
        towerWidth = from.towerWidth;
        towerLine = from.towerLine;
    }

    /** Um arquivo editado à mão não pode derrubar o jogo. */
    public MarkStyle fix(Kind kind) {
        if (shape == null || shape != kind.shape && !(shape.free() && kind.shape.free()) || shape == Shape.BODY && !kind.mob()) shape = kind.shape;
        width = PanelLook.within(width, 0.4, 4);
        line = part(line, 1);
        fill = part(fill, kind.normal.fill);
        behind = part(behind, kind.normal.behind);
        letters = PanelLook.within(letters, 0.5, 3);
        if (color > 0xFFFFFF) color = -1;
        if (strong == null) strong = kind.normal.strong;
        if (tower == null) tower = kind.normal.tower;
        towerWidth = PanelLook.within(towerWidth, 0.4, 4);
        towerLine = part(towerLine, kind.normal.towerLine);
        return this;
    }

    private static double part(double v, double normal) { return Double.isFinite(v) ? Math.clamp(v, 0, 1) : normal; }

    public boolean plain(Kind kind) { return same(kind.normal); }

    public boolean same(MarkStyle n) {
        return on == n.on && color == n.color && shape == n.shape && width == n.width && line == n.line && fill == n.fill && behind == n.behind
                && name == n.name && distance == n.distance && letters == n.letters && lights == n.lights
                && java.util.Objects.equals(strong, n.strong) && java.util.Objects.equals(tower, n.tower) && towerWidth == n.towerWidth && towerLine == n.towerLine;
    }
}
