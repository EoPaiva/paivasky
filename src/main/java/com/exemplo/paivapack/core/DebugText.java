package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Arruma as linhas do F3 em partes com nome. O que ele não conhece, como a linha de outro mod, continua aparecendo como veio. */
public final class DebugText {
    /** Sem cor própria: a da parte. */
    public static final int PLAIN = -1;
    public static final int FAINT = -2;
    public static final int X = 0xFF9B9B;
    public static final int Y = 0x9BE8BF;
    public static final int Z = 0x9CC4FF;
    public static final int GOLD = 0xFFD58A;

    public enum Part {
        GAME("Jogo", "Game", false), PLACE("Lugar", "Place", false), WORLD("Mundo", "World", false), DRAWING("Desenho", "Drawing", false),
        TARGET("Na mira", "Looking at", true), MACHINE("Computador", "Computer", true), OTHER("Outros", "Others", true), KEYS("Teclas", "Keys", true);

        private final String portuguese;
        private final String english;
        public final boolean right;

        Part(String portuguese, String english, boolean right) {
            this.portuguese = portuguese;
            this.english = english;
            this.right = right;
        }

        public String label() { return t(portuguese, english); }
    }

    public record Piece(String text, int color) { }

    public record Line(String label, List<Piece> value) {
        public String text() {
            StringBuilder all = new StringBuilder();
            for (Piece p : value) all.append(all.isEmpty() ? "" : " ").append(p.text);
            return all.toString();
        }
    }

    /** @param fps quantos quadros por segundo, ou -1 se o jogador tirou essa linha */
    public record Reading(int fps, Map<Part, List<Line>> parts) {
        public List<Line> of(Part p) { return parts.getOrDefault(p, List.of()); }
    }

    private record Known(Part part, String portuguese, String english) { }

    private static final Map<String, Known> KNOWN = new HashMap<>();

    private static void know(Part part, String line, String portuguese, String english) { KNOWN.put(line, new Known(part, portuguese, english)); }

    static {
        know(Part.WORLD, "Biome", "Bioma", "Biome");
        know(Part.WORLD, "Local Difficulty", "Dificuldade", "Difficulty");
        know(Part.WORLD, "Client Light", "Luz", "Light");
        know(Part.WORLD, "Server Light", "Luz no servidor", "Server light");
        know(Part.WORLD, "Sounds", "Sons", "Sounds");
        know(Part.WORLD, "Sound cache", "Sons guardados", "Sound cache");
        know(Part.WORLD, "SC", "Mobs por tipo", "Spawn counts");
        know(Part.DRAWING, "C", "Chunks à vista", "Chunks in view");
        know(Part.DRAWING, "E", "Entidades", "Entities");
        know(Part.DRAWING, "P", "Partículas", "Particles");
        know(Part.DRAWING, "B", "Mistura de biomas", "Biome blend");
        know(Part.DRAWING, "Filtering", "Filtro", "Filtering");
        know(Part.DRAWING, "Chunks[C] W", "Chunks guardados", "Stored chunks");
        know(Part.DRAWING, "Chunks[S] W", "Chunks no servidor", "Server chunks");
        know(Part.DRAWING, "Post", "Efeito", "Effect");
        know(Part.MACHINE, "GPU", "Uso da placa", "GPU use");
        know(Part.MACHINE, "Mem", "Memória", "Memory");
        know(Part.MACHINE, "Allocation rate", "Memória por segundo", "Allocation rate");
        know(Part.MACHINE, "Allocated", "Memória reservada", "Allocated");
        know(Part.MACHINE, "Off-Heap", "Memória de fora", "Off-heap");
        know(Part.MACHINE, "Memory (heap)", "Memória do jogo", "Heap");
        know(Part.MACHINE, "Memory (non-heap)", "Memória do Java", "Non-heap");
        know(Part.MACHINE, "Java", "Java", "Java");
        know(Part.MACHINE, "CPU", "Processador", "CPU");
        know(Part.MACHINE, "Display", "Tela", "Display");
    }

    private static final Pattern CODES = Pattern.compile("§.");
    private static final Pattern FPS = Pattern.compile("(\\d+) fps(?: T: (.+))?");
    private static final Pattern THREE = Pattern.compile("(-?[\\d.]+)[ /]+(-?[\\d.]+)[ /]+(-?[\\d.]+)(.*)");
    private static final Pattern FACING = Pattern.compile("Facing: (\\w+) \\(Towards (positive|negative) (\\w)\\) \\((.+)\\)");
    private static final Pattern WHERE = Pattern.compile("([\\w.-]+:\\S+) FC: (\\d+)");
    private static final Pattern LIGHT = Pattern.compile("(\\d+) \\((\\d+) sky, (\\d+) block\\)");
    private static final Pattern PAIR = Pattern.compile("([A-Za-z][\\w \\-\\[\\]()+]{0,27}): (.+)");
    private static final Pattern PERCENT = Pattern.compile("(\\d+)%(.*)");
    private static final Pattern HEIGHTS = Pattern.compile("(CH|SH) (.+)");
    private static final Pattern CHART = Pattern.compile("(?:\\[(.+?)]|(\\S+(?: ?\\+ ?\\S+)*?):?) ([A-Z][\\w +]*?) (visible|hidden)");

    private DebugText() { }

    /** O lado esquerdo e o direito, como o jogo escreveria. Uma linha vazia separa os assuntos. */
    public static Reading read(List<String> left, List<String> right) {
        Map<Part, List<Line>> parts = new EnumMap<>(Part.class);
        int[] fps = {-1};
        for (List<String> side : List.of(left, right)) {
            List<String> group = new ArrayList<>();
            for (String raw : side) {
                String line = CODES.matcher(raw).replaceAll("").strip();
                if (!line.isEmpty()) group.add(line);
                else if (!group.isEmpty()) {
                    group(group, parts, fps);
                    group.clear();
                }
            }
            if (!group.isEmpty()) group(group, parts, fps);
        }
        return new Reading(fps[0], parts);
    }

    private static void group(List<String> group, Map<Part, List<Line>> parts, int[] fps) {
        if (group.getFirst().startsWith("Targeted")) {
            target(group, parts);
            return;
        }
        if (group.getFirst().contains("Sodium Renderer")) {
            for (String line : group) add(parts, Part.DRAWING, "", line);
            return;
        }
        boolean machine = group.stream().anyMatch(l -> l.startsWith("CPU: "));
        boolean card = false;
        for (String line : group) {
            if (machine && !PAIR.matcher(line).matches()) {
                // Depois da tela vêm a placa de vídeo e o que ela usa para desenhar
                add(parts, Part.MACHINE, card ? t("Desenha com", "Draws with") : t("Placa de vídeo", "Graphics card"), line.replace("/PCIe/SSE2", ""));
                card = true;
            } else line(line, parts, fps);
        }
    }

    private static void target(List<String> group, Map<Part, List<Line>> parts) {
        String first = group.getFirst();
        int colon = first.indexOf(": ");
        String head = colon < 0 ? first : first.substring(0, colon);
        String name = head.endsWith("Block") ? t("Bloco", "Block") : head.endsWith("Fluid") ? t("Líquido", "Fluid") : head.endsWith("Entity") ? t("Entidade", "Entity") : head.substring(8).strip();
        if (colon >= 0) add(parts, Part.TARGET, name, spots(first.substring(colon + 2).replace(",", " ")));
        for (int i = 1; i < group.size(); i++) {
            String line = group.get(i);
            Matcher pair = PAIR.matcher(line);
            if (line.startsWith("#")) add(parts, Part.TARGET, "", List.of(new Piece(line.replace("#minecraft:", "#"), FAINT)));
            else if (pair.matches()) {
                String v = pair.group(2);
                add(parts, Part.TARGET, pair.group(1), List.of(new Piece(v, v.equals("true") ? Y : v.equals("false") ? X : PLAIN)));
            } else add(parts, Part.TARGET, i == 1 && colon < 0 ? name : "", line.replace("minecraft:", ""));
        }
    }

    private static void line(String line, Map<Part, List<Line>> parts, int[] fps) {
        Matcher m = FPS.matcher(line);
        if (m.matches()) {
            fps[0] = Integer.parseInt(m.group(1));
            if (m.group(2) != null) add(parts, Part.GAME, t("Limite", "Limit"), m.group(2).startsWith("inf") ? t("sem limite", "none") + m.group(2).substring(3) : m.group(2));
            return;
        }
        if (line.startsWith("Minecraft ")) {
            add(parts, Part.GAME, "Minecraft", line.substring(10));
            return;
        }
        if (line.startsWith("XYZ: ")) {
            add(parts, Part.PLACE, t("Posição", "Position"), spots(line.substring(5)));
            return;
        }
        if (line.startsWith("Block: ")) {
            add(parts, Part.PLACE, t("Bloco", "Block"), spots(line.substring(7)));
            return;
        }
        if (line.startsWith("Chunk: ")) {
            add(parts, Part.PLACE, "Chunk", spots(line.substring(7)));
            return;
        }
        if (line.startsWith("Section-relative: ")) {
            add(parts, Part.PLACE, t("Dentro do chunk", "In the chunk"), spots(line.substring(18)));
            return;
        }
        m = FACING.matcher(line);
        if (m.matches()) {
            add(parts, Part.PLACE, t("Olhando para", "Facing"), List.of(new Piece(side(m.group(1)), PLAIN),
                    new Piece((m.group(2).equals("positive") ? "+" : "-") + m.group(3), m.group(3).equals("X") ? X : m.group(3).equals("Z") ? Z : Y), new Piece(m.group(4), FAINT)));
            return;
        }
        m = WHERE.matcher(line);
        if (m.matches()) {
            List<Piece> value = new ArrayList<>(List.of(new Piece(m.group(1).replace("minecraft:", ""), PLAIN)));
            if (!m.group(2).equals("0")) value.add(new Piece(m.group(2) + t(" chunks presos", " forced chunks"), FAINT));
            add(parts, Part.PLACE, t("Dimensão", "Dimension"), value);
            return;
        }
        if (line.startsWith("Day #")) {
            add(parts, Part.WORLD, t("Dia", "Day"), line.substring(5));
            return;
        }
        if (line.contains(" tx, ")) {
            add(parts, Part.WORLD, t("Servidor", "Server"), line.replace("Integrated server @ ", ""));
            return;
        }
        m = HEIGHTS.matcher(line);
        if (m.matches()) {
            add(parts, Part.WORLD, m.group(1).equals("CH") ? t("Alturas", "Heights") : t("Alturas no servidor", "Server heights"), m.group(2));
            return;
        }
        if (line.startsWith("To edit: ")) {
            add(parts, Part.KEYS, t("Escolher as linhas", "Pick the lines"), line.substring(9).replace("press ", ""));
            return;
        }
        m = CHART.matcher(line.replace("Debug charts: ", ""));
        if (m.find()) {
            do {
                boolean on = m.group(4).equals("visible");
                add(parts, Part.KEYS, chart(m.group(3)), List.of(new Piece(m.group(1) != null ? m.group(1) : m.group(2), PLAIN),
                        new Piece(on ? t("ligado", "on") : t("desligado", "off"), on ? Y : FAINT)));
            } while (m.find());
            return;
        }
        m = PAIR.matcher(line);
        if (!m.matches()) {
            add(parts, Part.OTHER, "", line);
            return;
        }
        Known known = KNOWN.get(m.group(1));
        if (known == null) add(parts, Part.OTHER, m.group(1), m.group(2));
        else add(parts, known.part, t(known.portuguese, known.english), value(m.group(1), m.group(2).strip()));
    }

    private static List<Piece> value(String name, String value) {
        if (name.endsWith("Light")) {
            Matcher light = LIGHT.matcher(value);
            if (light.matches()) return List.of(new Piece(light.group(1), PLAIN), new Piece(t("céu ", "sky ") + light.group(2) + t(", blocos ", ", blocks ") + light.group(3), FAINT));
        }
        if (name.equals("Biome")) return List.of(new Piece(value.replace("minecraft:", ""), PLAIN));
        if (name.equals("Mem") || name.equals("GPU")) {
            Matcher part = PERCENT.matcher(value);
            if (part.matches()) {
                int much = Math.min(100, Integer.parseInt(part.group(1)));
                List<Piece> all = new ArrayList<>(List.of(new Piece(part.group(1) + "%", much >= 85 ? X : much >= 65 ? GOLD : Y)));
                if (!part.group(2).isBlank()) all.add(new Piece(part.group(2).strip(), FAINT));
                return all;
            }
        }
        return List.of(new Piece(value, PLAIN));
    }

    /** Três números com a cor de cada eixo, e o resto apagado. */
    private static List<Piece> spots(String value) {
        Matcher m = THREE.matcher(value.strip());
        if (!m.matches()) return List.of(new Piece(value.strip(), PLAIN));
        List<Piece> all = new ArrayList<>(List.of(new Piece(brief(m.group(1)), X), new Piece(brief(m.group(2)), Y), new Piece(brief(m.group(3)), Z)));
        if (!m.group(4).isBlank()) all.add(new Piece(m.group(4).strip(), FAINT));
        return all;
    }

    /** Três casas bastam: o jogo escreve a altura com cinco. */
    private static String brief(String number) {
        int dot = number.indexOf('.');
        return dot >= 0 && number.length() > dot + 4 ? number.substring(0, dot + 4) : number;
    }

    private static String side(String name) {
        return switch (name) {
            case "north" -> t("Norte", "North");
            case "south" -> t("Sul", "South");
            case "east" -> t("Leste", "East");
            case "west" -> t("Oeste", "West");
            default -> name;
        };
    }

    private static String chart(String name) {
        return switch (name) {
            case "Profiler" -> t("Gráfico do que pesa", "Profiler chart");
            case "FPS", "FPS + TPS" -> t("Gráfico de ", "Chart: ") + name;
            case "Ping", "Bandwidth + Ping" -> t("Gráfico da internet", "Network chart");
            case "Lightmap" -> t("Mapa de luz", "Lightmap");
            default -> name;
        };
    }

    private static void add(Map<Part, List<Line>> parts, Part part, String label, String value) { add(parts, part, label, List.of(new Piece(value, PLAIN))); }

    private static void add(Map<Part, List<Line>> parts, Part part, String label, List<Piece> value) {
        parts.computeIfAbsent(part, p -> new ArrayList<>()).add(new Line(label, value));
    }

    /**
     * Quantas linhas de cada parte aparecem quando nem todas cabem: a mais comprida cede primeiro.
     * As etiquetas de um bloco, que passam de cinquenta, não empurram o resto para fora da tela.
     */
    public static int[] share(int[] lines, int room) {
        int[] all = lines.clone();
        int sum = java.util.Arrays.stream(all).sum();
        while (sum > room) {
            int most = 0;
            for (int i = 1; i < all.length; i++) if (all[i] > all[most]) most = i;
            if (all.length == 0 || all[most] <= 1) break;
            all[most]--;
            sum--;
        }
        return all;
    }

    /** Verde, amarelo ou vermelho. */
    public static int speed(int fps) { return fps >= 60 ? Y : fps >= 30 ? GOLD : X; }
}
