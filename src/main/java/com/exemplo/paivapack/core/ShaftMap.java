package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Os tipos de Glacite Mineshaft e o que há em cada um. Os pontos são do Surveyor (LGPL-3.0) e do waypointer (GPL-3.0); veja AVISOS.md. */
public final class ShaftMap {
    /** @param spots o chão de cada lugar em que pode haver um corpo @param fossil dois cantos da caixa do fóssil, ou nulo */
    public record Shaft(List<int[]> spots, int[] fossil) { }

    private static final Shaft NOTHING = new Shaft(List.of(), null);
    private static final Pattern CODE = Pattern.compile("\\d+/\\d+/\\d+ \\S+ ([A-Z]{4}_\\w)(?:\\s.*)?");
    private static final Map<String, String> NAMES = Map.ofEntries(Map.entry("AMET", "Amethyst"), Map.entry("AQUA", "Aquamarine"), Map.entry("JADE", "Jade"),
            Map.entry("JASP", "Jasper"), Map.entry("LITT", "Littlefoot"), Map.entry("ONYX", "Onyx"), Map.entry("OPAL", "Opal"), Map.entry("PERI", "Peridot"),
            Map.entry("RUBY", "Ruby"), Map.entry("SAPP", "Sapphire"), Map.entry("TITA", "Titanium"), Map.entry("TOPA", "Topaz"), Map.entry("AMBE", "Amber"),
            Map.entry("CITR", "Citrine"), Map.entry("TUNG", "Tungsten"), Map.entry("UMBE", "Umber"), Map.entry("FAIR", "Vanguard"));
    /** Com mais que isto, testar todas as ordens demora. */
    private static final int ALL_ORDERS = 7;
    private static Map<String, Shaft> all;

    private ShaftMap() { }

    /** O código do fim da linha da data, como TOPA_1, ou vazio. */
    public static String code(List<String> board) {
        for (String line : board) {
            Matcher m = CODE.matcher(line.strip());
            if (m.matches()) return m.group(1);
        }
        return "";
    }

    /** "Topaz 1", "Ruby com cristal"; um tipo novo fica com o próprio código. */
    public static String name(String code) {
        String kind = kind(code);
        if (kind.isEmpty()) return code;
        return switch (code.charAt(5)) {
            case 'C' -> kind + t(" com cristal", " with crystal");
            case '1', '2', '3', '4' -> code.startsWith("FAIR") ? kind : kind + " " + code.charAt(5);
            default -> kind;
        };
    }

    /** A pedra ou o minério do tipo, ou vazio. */
    public static String kind(String code) { return code.length() < 6 ? "" : NAMES.getOrDefault(code.substring(0, 4), ""); }

    public static boolean crystal(String code) { return code.endsWith("_C"); }

    public static Shaft of(String code) {
        if (all == null) all = load();
        Shaft own = all.get(code);
        return own != null ? own : crystal(code) ? all.get("*_C") : NOTHING;
    }

    private static Map<String, Shaft> load() {
        Map<String, Shaft> read = new HashMap<>();
        try (BufferedReader in = new BufferedReader(new InputStreamReader(ShaftMap.class.getResourceAsStream("/assets/paivapack/dados/mineshafts.txt"), StandardCharsets.UTF_8))) {
            for (String line : in.lines().filter(l -> !l.startsWith("#") && !l.isBlank()).toList()) {
                String[] part = line.split("\\|", -1);
                List<int[]> spots = new ArrayList<>();
                for (String spot : part[1].split(";")) spots.add(numbers(spot));
                read.put(part[0], new Shaft(List.copyOf(spots), part[2].isEmpty() ? null : numbers(part[2])));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return read;
    }

    private static int[] numbers(String text) { return java.util.Arrays.stream(text.strip().split(" ")).mapToInt(Integer::parseInt).toArray(); }

    /** A ordem que anda menos passando por todos, começando de onde o jogador está. @return as posições na lista dada */
    public static List<Integer> order(double[] me, List<double[]> places) {
        int n = places.size();
        List<Integer> left = new ArrayList<>();
        for (int i = 0; i < n; i++) left.add(i);
        if (n > ALL_ORDERS) {
            List<Integer> near = new ArrayList<>();
            double[] at = me;
            while (!left.isEmpty()) {
                double[] from = at;
                Integer next = left.stream().min(java.util.Comparator.comparingDouble(i -> far(from, places.get(i)))).get();
                near.add(next);
                left.remove(next);
                at = places.get(next);
            }
            return near;
        }
        Best best = new Best();
        walk(me, places, left, new ArrayList<>(), 0, best);
        return best.order;
    }

    private static final class Best {
        private double length = Double.MAX_VALUE;
        private List<Integer> order = List.of();
    }

    private static void walk(double[] at, List<double[]> places, List<Integer> left, List<Integer> done, double length, Best best) {
        if (length >= best.length) return;
        if (left.isEmpty()) {
            best.length = length;
            best.order = List.copyOf(done);
            return;
        }
        for (Integer next : left) {
            List<Integer> rest = new ArrayList<>(left);
            rest.remove(next);
            done.add(next);
            walk(places.get(next), places, rest, done, length + far(at, places.get(next)), best);
            done.removeLast();
        }
    }

    private static double far(double[] a, double[] b) { return Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2])); }
}
