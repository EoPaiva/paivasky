package com.exemplo.paivapack.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** As corridas a pé do SkyBlock: Dungeon Hub, The Park, The End, Jerry e Rift. O jogo anuncia todas do mesmo jeito. */
public final class Races {
    public enum Event { STARTED, FINISHED, CANCELLED }

    /** @param race como o jogo escreve, "THE END" @param millis o tempo oficial, só no fim */
    public record Word(String race, Event event, long millis) { }

    /** @param back terminou onde começou @param jumps usou itens de teletransporte */
    public record Result(Ghost ghost, boolean back, boolean jumps) {
        public int kind() { return (back ? 1 : 0) + (jumps ? 2 : 0); }
    }

    /** Quantos tipos de recorde cada corrida guarda. */
    public static final int KINDS = 4;
    private static final Pattern SAID = Pattern.compile("^([A-Z][A-Z' ]*?) (?:RACE|RACING) Race (started|finished in|cancelled)(?: (\\d+):(\\d+)\\.(\\d+))?!?.*");
    private static final Map<String, List<double[]>> MARKS = Map.of("THE END", List.of(new double[] {-774, 101, -299}, new double[] {-502, 121, -241}),
            "WOODS", List.of(new double[] {-417, 128, -111}, new double[] {-362, 89, 42}));
    private static Map<String, Way> ready;

    private Races() { }

    /** @return nulo se a mensagem não é de uma corrida */
    public static Word hear(String text) {
        Matcher m = SAID.matcher(text.strip());
        if (!m.matches()) return null;
        return switch (m.group(2)) {
            case "started" -> new Word(m.group(1), Event.STARTED, 0);
            case "cancelled" -> new Word(m.group(1), Event.CANCELLED, 0);
            default -> m.group(3) == null ? null : new Word(m.group(1), Event.FINISHED,
                    (Digits.whole(m.group(3)) * 60L + Digits.whole(m.group(4))) * 1000 + Math.round(Digits.real("0." + m.group(5)) * 1000));
        };
    }

    /** De quanto em quanto os pontos de uma rota pronta ficam: ela vem só com as curvas. */
    private static final double SPACED = 2;

    /** A rota pronta, a pé; nulo se não há. As do Dungeon Hub são só de ida. */
    public static synchronized Way ready(String race) {
        if (ready == null) {
            Map<String, Way> all = new HashMap<>();
            try (var in = new BufferedReader(new InputStreamReader(Races.class.getResourceAsStream("/assets/paivapack/dados/corridas.txt"), StandardCharsets.UTF_8))) {
                for (String line; (line = in.readLine()) != null;) {
                    String[] cell = line.split("\t");
                    List<double[]> points = new ArrayList<>();
                    for (String at : cell[1].split(" ")) {
                        String[] n = at.split(",");
                        reach(points, new double[] {Integer.parseInt(n[0]) + 0.5, Integer.parseInt(n[1]) + 1.1, Integer.parseInt(n[2]) + 0.5}); // o arquivo diz o bloco do chão
                    }
                    all.put(cell[0], new Way(points, null));
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            ready = all;
        }
        return ready.get(race);
    }

    private static void reach(List<double[]> points, double[] to) {
        if (!points.isEmpty()) {
            double[] from = points.getLast();
            int steps = (int) Math.ceil(far(from, to) / SPACED);
            for (int i = 1; i < steps; i++) points.add(new double[] {from[0] + (to[0] - from[0]) * i / steps, from[1] + (to[1] - from[1]) * i / steps, from[2] + (to[2] - from[2]) * i / steps});
        }
        points.add(to);
    }

    /** Onde dar a volta e onde chegar, nas corridas de ida e volta. */
    public static List<double[]> marks(String race) { return MARKS.getOrDefault(race, List.of()); }

    public static String file(String race, int kind) { return race.toLowerCase(Locale.ROOT).replaceAll("[^a-z]+", "-") + "-" + kind; }

    public static String name(String race) { return ItemNames.of(race.replace(' ', '_')); }

    public static String time(long millis) { return millis / 60_000 + ":" + String.format(Locale.ROOT, "%02d.%d", millis / 1000 % 60, millis / 100 % 10); }

    /** Um caminho e em que ponto dele o jogador está. */
    public static final class Way {
        /** Até onde procurar à frente: além disso, um caminho que volta por onde foi confundiria a ida com a volta. */
        private static final double NEAR = 40;
        /** Mais longe do que isto, ele saiu do caminho. */
        private static final double OFF = 8;
        private static final double FAR = 30;
        private static final int END = 20;
        private final List<double[]> points;
        /** Nulo em uma rota pronta, que não tem tempo. */
        private final int[] ticks;

        private Way(List<double[]> points, int[] ticks) {
            this.points = points;
            this.ticks = ticks;
        }

        public static Way of(Ghost ghost) {
            List<double[]> points = new ArrayList<>();
            List<Integer> when = new ArrayList<>();
            for (int tick = 0; tick <= ghost.ticks(); tick += Ghost.STEP) {
                double[] p = ghost.at(tick);
                // No fim, o jogo leva o jogador de volta ao começo
                if (!points.isEmpty() && tick > ghost.ticks() - END && far(points.getLast(), p) > FAR) break;
                if (!points.isEmpty() && far(points.getLast(), p) < 0.4) continue;
                points.add(p);
                when.add(tick);
            }
            return new Way(points, when.stream().mapToInt(Integer::intValue).toArray());
        }

        public int size() { return points.size(); }

        public double[] point(int i) { return points.get(i); }

        public boolean timed() { return ticks != null; }

        public int tick(int i) { return ticks[i]; }

        /** O ponto mais perto do jogador, daqui para a frente. */
        public int near(int from, double x, double y, double z) {
            double[] me = {x, y, z};
            int best = from;
            double least = far(points.get(from), me);
            double gone = 0;
            for (int i = from + 1; i < points.size() && gone < NEAR; i++) {
                gone += far(points.get(i - 1), points.get(i));
                double d = far(points.get(i), me);
                if (d < least) {
                    least = d;
                    best = i;
                }
            }
            if (least <= OFF) return best;
            for (int i = from; i < points.size(); i++) {
                if (far(points.get(i), me) > OFF / 2) continue;
                while (i + 1 < points.size() && far(points.get(i + 1), me) < far(points.get(i), me)) i++;
                return i;
            }
            return from;
        }

        public List<double[]> ahead(int from, double meters) {
            List<double[]> all = new ArrayList<>(List.of(points.get(from)));
            double gone = 0;
            for (int i = from + 1; i < points.size() && gone < meters; i++) {
                gone += far(points.get(i - 1), points.get(i));
                all.add(points.get(i));
            }
            return all;
        }
    }

    /** A corrida que está acontecendo, um tique por vez. */
    public static final class Track {
        /** Nem a queda nem 500 de velocidade andam tanto em um tique. */
        private static final double JUMP = 6;
        private static final int LATE = 12;
        private static final double HOME = 12;
        private final Ghost.Tape tape = new Ghost.Tape(1);
        private double[] first;
        private double[] before;
        /** Onde ele estava antes do último salto, e quando. */
        private double[] left;
        private int leap = -1;
        private int jumps;
        private boolean over;

        public void step(double x, double y, double z) {
            if (over) return;
            double[] now = {x, y, z};
            if (first == null) first = now;
            over = !tape.step(x, y, z);
            if (before != null && far(before, now) > JUMP) {
                left = before;
                leap = tape.ticks();
                jumps++;
            }
            before = now;
        }

        public int ticks() { return tape.ticks(); }

        /** Nulo se durou demais ou nem começou. */
        public Result finish() {
            if (over || first == null || !tape.found(1)) return null;
            Ghost ghost = tape.finish();
            if (ghost == null) return null;
            boolean taken = leap >= 0 && leap > tape.ticks() - LATE && far(before, first) < HOME; // o jogo devolve ao começo quem termina
            return new Result(ghost, far(taken ? left : before, first) < HOME, jumps > (taken ? 1 : 0));
        }
    }

    private static double far(double[] a, double[] b) { return Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2])); }
}
