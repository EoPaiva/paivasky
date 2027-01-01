package com.exemplo.paivapack.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Cabeças, cabeças animadas e corantes do SkyBlock, do NotEnoughUpdates-REPO (MIT). Cada lista só é lida quando alguém precisa dela. */
public final class HeadList {
    /** @param texture o código do desenho no servidor de texturas do Minecraft */
    public record Head(String name, String texture) { }

    /** @param ticks quanto dura cada quadro */
    public record Live(int ticks, String[] frames) {
        public String at(long tick) { return frames[(int) (Math.floorDiv(tick, (long) ticks) % frames.length)]; }
    }

    private static final class Still {
        static final List<Head> ALL = lines("cabecas.txt").stream().map(l -> l.split("\t")).map(p -> new Head(p[0], p[1])).toList();
    }

    private static final class Moving {
        static final Map<String, Live> ALL = read();

        private static Map<String, Live> read() {
            List<String> all = lines("cabecas-animadas.txt");
            int gap = all.indexOf(""); // antes, quem são; depois, os quadros que elas dividem
            Map<String, Live> out = new LinkedHashMap<>(gap * 2);
            for (String line : all.subList(0, gap)) {
                String[] p = line.split("\t");
                String[] at = p[2].split(",");
                String[] frames = new String[at.length];
                for (int i = 0; i < at.length; i++) frames[i] = all.get(gap + 1 + Integer.parseInt(at[i]));
                out.put(p[0], new Live(Integer.parseInt(p[1]), frames));
            }
            return Collections.unmodifiableMap(out);
        }
    }

    private static final class Colors {
        static final Map<String, List<Integer>> ALL = read();

        private static Map<String, List<Integer>> read() {
            Map<String, List<Integer>> out = new LinkedHashMap<>();
            for (String line : lines("corantes.txt")) {
                String[] p = line.split("\t");
                List<Integer> colors = new ArrayList<>();
                for (String c : p[1].split(",")) colors.add(Integer.parseInt(c, 16));
                out.put(p[0], List.copyOf(colors));
            }
            return Collections.unmodifiableMap(out);
        }
    }

    private HeadList() { }

    public static List<Head> still() { return Still.ALL; }

    public static Map<String, Live> live() { return Moving.ALL; }

    /** Uma cor só para os corantes parados; várias para os animados. */
    public static Map<String, List<Integer>> dyes() { return Colors.ALL; }

    public static String title(String id) {
        StringBuilder out = new StringBuilder(id.toLowerCase(Locale.ROOT).replace('_', ' '));
        for (int i = 0; i < out.length(); i++) if (i == 0 || out.charAt(i - 1) == ' ') out.setCharAt(i, Character.toUpperCase(out.charAt(i)));
        return out.toString();
    }

    private static List<String> lines(String file) {
        try (var in = new BufferedReader(new InputStreamReader(HeadList.class.getResourceAsStream("/assets/paivapack/dados/" + file), StandardCharsets.UTF_8))) {
            return in.lines().toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
