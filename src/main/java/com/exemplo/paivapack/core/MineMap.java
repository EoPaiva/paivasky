package com.exemplo.paivapack.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Os caminhos das Dwarven Mines e dos Glacite Tunnels, e onde fica o que cada comissão pede. Os dados são do SkyHanni-REPO (MIT); veja ferramentas/minas.py. */
public final class MineMap {
    /** @param length quantos blocos de caminhada @param points no chão, do jogador até lá */
    public record Way(int goal, double length, List<double[]> points) { }

    private static final Pattern ORE = Pattern.compile("(.+?) (?:Mithril|Titanium)");
    private static final Pattern GEM = Pattern.compile("(\\w+) Gemstone Collector|(Tungsten|Umber) Collector");
    /** O jogador entra no caminho por um destes pontos: o mais perto pode estar do outro lado de uma parede. */
    private static final int STARTS = 6;
    private static final double OFF_ROAD = 2;
    private static final int AROUND = 3;
    /** Um veio é visto de até esta distância. */
    private static final double PASS = 9;
    /** O portão do acampamento de gelo. */
    private static final int ICE = 190;
    private static final String TUNNELS = ":Glacite Tunnels";

    private final int[][] at;
    private final int[][] links;
    private final String[] tags;

    private MineMap(List<String> lines) {
        at = new int[lines.size()][];
        links = new int[lines.size()][];
        tags = new String[lines.size()];
        for (int i = 0; i < at.length; i++) {
            String[] part = lines.get(i).split("\\|", -1);
            at[i] = numbers(part[0]);
            links[i] = numbers(part[1]);
            tags[i] = part[2];
        }
    }

    private static int[] numbers(String text) { return text.isEmpty() ? new int[0] : Arrays.stream(text.split(" ")).mapToInt(Integer::parseInt).toArray(); }

    public static MineMap load() {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(MineMap.class.getResourceAsStream("/assets/paivapack/dados/minas.txt"), StandardCharsets.UTF_8))) {
            return new MineMap(in.lines().toList());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** O bloco em que se pisa neste ponto. O mapa guarda a altura dos olhos. */
    public int[] floor(int node) { return new int[] {at[node][0], at[node][1] - 1, at[node][2]}; }

    /** Os pontos que servem para esta comissão; vazio se ela não tem lugar. */
    public List<Integer> goals(String commission) {
        if (commission.equals("Goblin Slayer")) return tagged("m:Goblin");
        if (commission.equals("Glacite Walker Slayer")) return tagged("m:Glacite Walker");
        if (commission.equals("Treasure Hoarder Puncher")) return tagged("m:Treasure Hoarder");
        if (commission.equals("Mithril Miner") || commission.equals("Titanium Miner")) return tagged("o:Mithril:");
        Matcher gem = GEM.matcher(commission);
        if (gem.matches()) return tagged(gem.group(1) != null ? "o:" + gem.group(1) + " Gemstone" : "o:" + gem.group(2) + ":");
        Matcher ore = ORE.matcher(commission);
        return ore.matches() ? tagged("o:Mithril:" + ore.group(1)) : List.of();
    }

    /** Os pontos de uma área, também os veios dela. */
    public List<Integer> area(String place) {
        List<Integer> all = tagged("a:" + place);
        String vein = "o:Mithril:" + place;
        for (int i = 0; i < tags.length; i++) if (tags[i].equals(vein)) all.add(i);
        return all;
    }

    /** Don Expresso, Old Man Garry ou Star Cult. */
    public List<Integer> person(String name) { return tagged("n:" + name); }

    /** O nome como o mapa escreve; o que ele não conhece volta só com as maiúsculas arrumadas. */
    public String place(String said) {
        String bare = bare(said);
        for (String tag : tags) if (tag.startsWith("a:") && bare(tag.substring(2)).equals(bare)) return tag.substring(2);
        StringBuilder name = new StringBuilder();
        for (String word : said.strip().split(" +")) name.append(name.isEmpty() ? "" : " ").append(word.substring(0, Math.min(1, word.length())).toUpperCase()).append(word.substring(Math.min(1, word.length())).toLowerCase());
        return name.toString();
    }

    private static String bare(String name) {
        String low = name.strip().toLowerCase();
        return low.startsWith("the ") ? low.substring(4) : low;
    }

    /** A área de cada ponto: a etiqueta de área mais perto andando. */
    public String[] regions() {
        String[] region = new String[at.length];
        double[] far = new double[at.length];
        Arrays.fill(far, Double.MAX_VALUE);
        record Next(double far, int node, String area) { }
        PriorityQueue<Next> open = new PriorityQueue<>((a, b) -> Double.compare(a.far, b.far));
        for (int i = 0; i < tags.length; i++) if (tags[i].startsWith("a:")) {
            far[i] = 0;
            open.add(new Next(0, i, name(i)));
        }
        while (!open.isEmpty()) {
            Next now = open.poll();
            if (region[now.node] != null) continue;
            region[now.node] = now.area;
            for (int to : links[now.node]) {
                double d = now.far + length(now.node, to);
                if (d < far[to]) {
                    far[to] = d;
                    open.add(new Next(d, to, now.area));
                }
            }
        }
        return region;
    }

    /** Os pontos para desenhar as Dwarven Mines vistas de cima, um por quadrado, sem os túneis de gelo. */
    public List<Integer> ground(int step) {
        java.util.Map<Long, Integer> best = new java.util.HashMap<>();
        for (int i = 0; i < at.length; i++) {
            if (at[i][2] > ICE) continue;
            // De dois andares um em cima do outro, vale o de cima
            best.merge((long) Math.floorDiv(at[i][0], step) << 32 | Math.floorDiv(at[i][2], step) & 0xffffffffL, i, (a, b) -> at[a][1] >= at[b][1] ? a : b);
        }
        return List.copyOf(best.values());
    }

    /** O que se minera nos túneis de gelo, do nome que o jogo usa na comissão: "Umber", "Ruby Gemstone". */
    public List<String> ores() {
        return Arrays.stream(tags).filter(t -> t.startsWith("o:") && t.endsWith(TUNNELS)).map(t -> t.substring(2, t.length() - TUNNELS.length())).distinct()
                .sorted(java.util.Comparator.comparing((String o) -> o.endsWith("Gemstone")).thenComparing(o -> o)).toList();
    }

    /** Os veios deste minério nos túneis de gelo. */
    public List<Integer> veins(String ore) { return tagged("o:" + ore + TUNNELS); }

    /** Os trechos para desenhar os túneis de gelo vistos de cima: pares de pontos vizinhos. */
    public List<int[]> tunnels() {
        List<int[]> all = new ArrayList<>();
        for (int i = 0; i < at.length; i++) for (int to : links[i]) if (at[i][2] > ICE && at[to][2] > ICE && (i < to || Arrays.stream(links[to]).noneMatch(back(i)))) all.add(new int[] {i, to});
        return all;
    }

    private static java.util.function.IntPredicate back(int node) { return n -> n == node; }

    public List<Integer> emissaries() { return tagged("e:"); }

    public String name(int node) { return tags[node].substring(tags[node].indexOf(':') + 1); }

    private List<Integer> tagged(String start) {
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < tags.length; i++) if (tags[i].startsWith(start)) all.add(i);
        return all;
    }

    /** Quanto se anda de um lugar até cada ponto do mapa. */
    public final class Reach {
        private final double[] far = new double[at.length];
        private final int[] from = new int[at.length];
        private final double[] me;

        private Reach(double x, double y, double z) {
            me = new double[] {x, y, z};
            Arrays.fill(far, Double.MAX_VALUE);
            Arrays.fill(from, -1);
            record Next(double far, int node) { }
            PriorityQueue<Next> open = new PriorityQueue<>((a, b) -> Double.compare(a.far, b.far));
            double[] off = new double[at.length];
            for (int i = 0; i < at.length; i++) off[i] = Math.sqrt(square(at[i][0] + 0.5 - x) + square((at[i][1] - 1 - y) * 2) + square(at[i][2] + 0.5 - z));
            java.util.stream.IntStream.range(0, at.length).boxed().sorted((a, b) -> Double.compare(off[a], off[b])).limit(STARTS)
                    .forEach(i -> open.add(new Next(far[i] = off[i] * OFF_ROAD, i)));
            while (!open.isEmpty()) {
                Next now = open.poll();
                if (now.far > far[now.node]) continue;
                for (int to : links[now.node]) {
                    double d = now.far + length(now.node, to);
                    if (d >= far[to]) continue;
                    far[to] = d;
                    from[to] = now.node;
                    open.add(new Next(d, to));
                }
            }
        }

        public double far(int node) { return far[node]; }

        /** O mais perto andando, ou nulo se não há nenhum. */
        public Way to(List<Integer> goals) {
            int best = -1;
            for (int g : goals) if (far[g] < Double.MAX_VALUE && (best < 0 || far[g] < far[best])) best = g;
            if (best < 0) return null;
            List<double[]> points = new ArrayList<>();
            for (int i = best; i >= 0; i = from[i]) points.add(new double[] {at[i][0] + 0.5, at[i][1] - 0.85, at[i][2] + 0.5});
            points.add(new double[] {me[0], me[1] + 0.15, me[2]});
            Collections.reverse(points);
            return new Way(best, far[best], points);
        }
    }

    public Reach from(double x, double y, double z) { return new Reach(x, y, z); }

    /** O mais perto em linha reta, ou -1 se não há nenhum. */
    public int nearest(List<Integer> goals, double x, double y, double z) {
        int best = -1;
        for (int g : goals) if (best < 0 || off(g, x, y, z) < off(best, x, y, z)) best = g;
        return best;
    }

    /** Os pontos do caminho mais perto deste lugar. */
    public List<Integer> around(double x, double y, double z) {
        return java.util.stream.IntStream.range(0, at.length).boxed().sorted(java.util.Comparator.comparingDouble(i -> off(i, x, y, z))).limit(AROUND).toList();
    }

    /** Os veios e as áreas por onde este caminho passa, em ordem. O mithril está em todo lugar e não diz nada. */
    public List<String> passes(Way way) {
        List<String> names = new ArrayList<>();
        for (double[] p : way.points()) {
            String name = landmark(p[0], p[1], p[2]);
            if (name.isEmpty()) continue;
            names.remove(name); // vale a última vez que se passa
            names.add(name);
        }
        return names;
    }

    /** O veio ou a área que se vê deste lugar, ou vazio. */
    public String landmark(double x, double y, double z) {
        int best = -1;
        for (int i = 0; i < tags.length; i++) {
            if (!(tags[i].startsWith("a:") || tags[i].startsWith("o:") && !tags[i].startsWith("o:Mithril")) || off(i, x, y, z) > PASS * PASS) continue;
            if (best < 0 || off(i, x, y, z) < off(best, x, y, z)) best = i;
        }
        return best < 0 ? "" : tags[best].substring(2).split(":")[0].replace(" Gemstone", "");
    }

    /** Em linha reta, até o ponto mais perto destes. */
    public double straight(List<Integer> goals, double x, double y, double z) {
        int near = nearest(goals, x, y, z);
        return near < 0 ? Double.MAX_VALUE : Math.sqrt(off(near, x, y, z));
    }

    private double off(int g, double x, double y, double z) { return square(at[g][0] + 0.5 - x) + square(at[g][1] - 1 - y) + square(at[g][2] + 0.5 - z); }

    private double length(int a, int b) { return Math.sqrt(square(at[a][0] - at[b][0]) + square(at[a][1] - at[b][1]) + square(at[a][2] - at[b][2])); }

    private static double square(double v) { return v * v; }
}
