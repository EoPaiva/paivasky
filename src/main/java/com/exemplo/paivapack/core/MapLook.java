package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.EnumMap;
import java.util.Map;

/** Tudo o que se pode mudar no mapa da dungeon. */
public final class MapLook {
    /** O que tem cor própria no mapa. */
    public enum Part {
        NORMAL(0x7A6252), ENTRANCE(0x4FA877), PUZZLE(0x9A66CF), TRAP(0xD08548), MINIBOSS(0xCDB64C), FAIRY(0xE59BC0), BLOOD(0xC24A55), CLOSED(0x45434C), WITHER(0x121116),
        CLEARED(0xFFFFFF), PERFECT(0x9BEFBE), FAILED(0xFF8A8A), PATH(0xFFFFFF), FRAME(0xFFFFFF), BACK(0x000000);

        public final int normal;

        Part(int normal) { this.normal = normal; }

        public String label() {
            return switch (this) {
                case NORMAL -> t("Sala comum", "Normal room");
                case ENTRANCE -> t("Entrada", "Entrance");
                case PUZZLE -> t("Enigma", "Puzzle");
                case TRAP -> t("Armadilha", "Trap");
                case MINIBOSS -> "Miniboss";
                case FAIRY -> t("Sala da fada", "Fairy room");
                case BLOOD -> t("Sala do sangue", "Blood room");
                case CLOSED -> t("Sala fechada", "Closed room");
                case WITHER -> t("Porta do Wither", "Wither door");
                case CLEARED -> t("Sinal de limpa", "Cleared mark");
                case PERFECT -> t("Sinal de completa", "Complete mark");
                case FAILED -> t("Sinal de falha", "Failed mark");
                case PATH -> t("Caminho da próxima", "Path to the next");
                case FRAME -> t("Contorno do mapa", "Map border");
                case BACK -> t("Fundo do mapa", "Map background");
            };
        }

        /** A parte que tem esta cor no mapa do jogo, ou nulo. */
        static Part of(byte map) {
            return switch (map) {
                case DungeonGrid.ENTRANCE -> ENTRANCE;
                case DungeonGrid.BLOOD -> BLOOD;
                case DungeonGrid.UNKNOWN -> CLOSED;
                case DungeonGrid.WITHER -> WITHER;
                case 63 -> NORMAL;
                case 82 -> FAIRY;
                case 62 -> TRAP;
                case 74 -> MINIBOSS;
                case 66 -> PUZZLE;
                default -> null;
            };
        }
    }

    public static final int NEVER = 0;
    public static final int LEAPING = 1;
    public static final int ALWAYS = 2;

    public double size = 1;
    /** Quantas vezes o mapa é aproximado. */
    public double zoom = 1;
    /** A frente do jogador fica sempre para cima. */
    public boolean turn;
    /** O jogador fica sempre no meio. */
    public boolean follow;
    public double rooms = 1;
    public double doors = 6;
    public double corners = 2.5;
    /** A grossura do contorno em volta do mapa; zero é sem contorno. */
    public double frame;
    public boolean dimDone;
    /** A força das salas que ninguém abriu ainda. */
    public double ahead = 0.5;
    /** A força do fundo do mapa inteiro. */
    public double back;

    public double heads = 1;
    public boolean faces = true;
    public boolean pointers = true;
    public boolean others = true;
    public int names = LEAPING;
    public double nameSize = 1;
    /** Vezes a borda normal em volta do rosto. */
    public double rims = 1;
    /** Cada um na cor da classe; senão, todos em branco. */
    public boolean classColors = true;

    public boolean marks = true;
    public boolean secrets = true;
    public boolean closed = true;
    public boolean roomNames;
    public double textSize = 1;
    public double signSize = 1;
    public boolean questions = true;
    public boolean puzzleNames = true;
    public boolean here = true;
    public boolean path = true;
    public Map<Part, Integer> colors = new EnumMap<>(Part.class);

    public MapLook fix() {
        size = PanelLook.within(size, 0.5, 3);
        zoom = PanelLook.within(zoom, 1, 4);
        rooms = PanelLook.within(rooms, 0.1, 1);
        doors = PanelLook.within(doors, 2, 14);
        corners = PanelLook.within(corners, 0, 8);
        frame = Double.isFinite(frame) ? Math.clamp(frame, 0, 6) : 0;
        heads = PanelLook.within(heads, 0.5, 2.5);
        nameSize = PanelLook.within(nameSize, 0.5, 2.5);
        textSize = PanelLook.within(textSize, 0.5, 2.5);
        signSize = PanelLook.within(signSize, 0.5, 2.5);
        ahead = PanelLook.within(ahead, 0.05, 1);
        back = Double.isFinite(back) ? Math.clamp(back, 0, 1) : 0;
        rims = Double.isFinite(rims) ? Math.clamp(rims, 0, 4) : 1;
        if (names < NEVER || names > ALWAYS) names = LEAPING;
        if (colors == null) colors = new EnumMap<>(Part.class);
        colors.entrySet().removeIf(e -> e.getKey() == null || e.getValue() == null);
        colors.replaceAll((part, rgb) -> rgb & 0xFFFFFF);
        return this;
    }

    public int color(Part part) { return colors.getOrDefault(part, part.normal); }

    public void color(Part part, int rgb) {
        if (rgb == part.normal) colors.remove(part);
        else colors.put(part, rgb);
    }

    /** A cor escolhida para uma cor do mapa do jogo, ou -1 se ela não é de nada conhecido. */
    public int color(byte map) {
        Part part = Part.of(map);
        return part == null ? -1 : color(part);
    }

    /** O mapa se mexe com o jogador, e por isso é desenhado a cada quadro. */
    public boolean moves() { return turn || follow || zoom > 1; }
}
