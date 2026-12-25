package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Uma luta do Kuudra: suprimentos, montagem da balista e quem está com Fresh Tools. Lugares e regras vêm do Odin (BSD-3-Clause). */
public final class KuudraRun {
    /** Os nomes que os jogadores usam. @see #drop onde a caixa é entregue; o Square não tem lugar próprio */
    public enum Spot {
        TRIANGLE("Triangle", 15, new int[] {-67, 77, -122}, new int[] {-94, 78, -106}), X("X", 30, new int[] {-142, 77, -151}, new int[] {-106, 78, -112}),
        EQUALS("Equals", 15, new int[] {-65, 76, -87}, new int[] {-98, 78, -99}), SLASH("Slash", 15, new int[] {-113, 77, -68}, new int[] {-106, 78, -99}),
        SHOP("Shop", 0, new int[] {-81, 76, -143}, new int[] {-98, 78, -112}), CANNON("xCannon", 0, new int[] {-143, 76, -125}, new int[] {-110, 78, -106}),
        SQUARE("Square", 0, new int[] {-143, 76, -80}, null);

        public final String title;
        /** Até onde conta como esperar neste lugar; zero se ninguém começa nele. */
        private final int near;
        public final int[] pick;
        public final int[] drop;

        Spot(String title, int near, int[] pick, int[] drop) {
            this.title = title;
            this.near = near;
            this.pick = pick;
            this.drop = drop;
        }

        /** O segundo lugar de quem começa neste, ou nulo. */
        Spot second() { return this == TRIANGLE ? SHOP : this == X ? CANNON : this == SLASH ? SQUARE : null; }

        /** O lugar com esse nome, ou nulo. */
        static Spot of(String name) {
            for (Spot s : values()) if (s.title.equals(name)) return s;
            return null;
        }
    }

    /** De onde jogar a pérola e para onde olhar. @param to para onde ela leva a caixa; nulo no Square, que depende do que falta */
    public record Pearl(Spot to, List<int[]> stand, List<int[]> aim) { }

    public record Supply(String name, int done, int all, long took) { }

    public enum Phase { NONE, SUPPLIES, BUILD, FIGHT, DOWN }

    public static final List<Pearl> PEARLS = List.of(
            new Pearl(Spot.SHOP, List.of(at(-71, 79, -135), at(-86, 78, -129)), List.of(at(-146, 107, -60), at(-147, 111, -69))),
            new Pearl(Spot.TRIANGLE, List.of(at(-68, 77, -123)), List.of(at(-149, 104, -70))),
            new Pearl(Spot.X, List.of(at(-135, 77, -139)), List.of(at(-59, 115, -71))),
            new Pearl(Spot.CANNON, List.of(at(-131, 79, -114)), List.of(at(-59, 106, -59), at(-51, 108, -67), at(-39, 93, -76))),
            new Pearl(null, List.of(at(-141, 78, -91)), List.of(at(-59, 106, -59), at(-58, 127, -148), at(-146, 107, -60), at(-149, 104, -70), at(-168, 124, -118), at(-65, 109, -162))),
            new Pearl(Spot.EQUALS, List.of(at(-66, 76, -88)), List.of(at(-168, 124, -118))),
            new Pearl(Spot.SLASH, List.of(at(-115, 77, -69)), List.of(at(-65, 109, -162))));
    /** Na ordem dos lugares para onde se olha a partir do Square. */
    private static final List<Spot> FROM_SQUARE = List.of(Spot.CANNON, Spot.X, Spot.SHOP, Spot.TRIANGLE, Spot.EQUALS, Spot.SLASH);

    private static final Pattern SUPPLY = Pattern.compile("(?:\\[[^]]*] ?)?(\\w{1,16}) recovered one of Elle's supplies! \\((\\d)/(\\d)\\)");
    private static final Pattern MISSING = Pattern.compile("Party > (?:\\[[^]]*] ?)?\\w{1,16}: No ?(Triangle|X|Equals|Slash|xCannon|Square|Shop)!");
    private static final Pattern FRESH = Pattern.compile("Party > (?:\\[[^]]*] ?)?(\\w{1,16}): FRESH");
    private static final Pattern BUILD = Pattern.compile("Building Progress (\\d+)% \\((\\d+) Players Helping\\)");
    private static final Pattern TIER = Pattern.compile("Kuudra's Hollow \\(T(\\d)\\)");
    private static final long FRESH_LASTS = 10_000;
    private static final int STUN_AT = 93;

    private final Map<String, Long> fresh = new LinkedHashMap<>();
    private Phase phase = Phase.NONE;
    private long since;
    /** Quando cada parte acabou, com o começo na frente. */
    private final List<Long> marks = new ArrayList<>();
    private int deaths;
    private Spot start;
    private Spot missing;
    private int percent;
    private int builders;
    private boolean stunTold;

    private static int[] at(int x, int y, int z) { return new int[] {x, y, z}; }

    public void leave() {
        fresh.clear();
        phase = Phase.NONE;
        start = missing = null;
        percent = builders = 0;
        stunTold = false;
        marks.clear();
        deaths = 0;
    }

    /** @return quem entregou um suprimento, ou nulo */
    public Supply hear(String chat, String me, double x, double z, long now) {
        String text = chat.strip();
        if (text.startsWith("[NPC] Elle: Head over to the main platform")) start = near(x, z);
        else if (text.startsWith("[NPC] Elle: Okay adventurers, I will go and fish up Kuudra!")) {
            phase = Phase.SUPPLIES;
            since = now;
            marks.clear();
            marks.add(now);
            deaths = 0;
        } else if (text.startsWith("[NPC] Elle: OMG! Great work collecting my supplies!")) {
            phase = Phase.BUILD;
            since = now;
            marks.add(now);
        } else if (text.contains("The Ballista is finally ready!") && text.startsWith("[NPC] Elle:")) {
            phase = Phase.FIGHT;
            marks.add(now);
        } else if (text.equals("KUUDRA DOWN!") && phase == Phase.FIGHT) {
            phase = Phase.DOWN;
            marks.add(now);
        } else if (text.contains("was FINAL KILLED by Kuudra!") && !text.contains(":")) deaths++;
        else if (text.startsWith("Your Fresh Tools Perk bonus doubles your building speed")) fresh.put(me, now);
        Matcher m = FRESH.matcher(text);
        if (m.matches()) fresh.put(m.group(1), now);
        m = MISSING.matcher(text);
        if (m.matches()) missing = Spot.of(m.group(1));
        m = SUPPLY.matcher(text);
        return m.matches() ? new Supply(m.group(1), Digits.whole(m.group(2)), Digits.whole(m.group(3)), phase == Phase.SUPPLIES ? now - since : 0) : null;
    }

    /** A hora em que as caixas aparecem. */
    public static boolean boxes(String chat) { return chat.strip().equals("[NPC] Elle: Not again!"); }

    private static Spot near(double x, double z) {
        for (Spot s : Spot.values()) if (s.near > 0 && Math.hypot(s.pick[0] - x, s.pick[2] - z) <= s.near) return s;
        return null;
    }

    /** Qual das caixas de quem começou aqui não apareceu, ou nulo. @param found onde há caixas: x e z */
    public Spot check(List<double[]> found) {
        if (start == null) return null;
        if (!any(found, start)) return missing = start;
        Spot second = start.second();
        return second == null || any(found, second) ? null : (missing = second);
    }

    private static boolean any(List<double[]> found, Spot spot) {
        return found.stream().anyMatch(f -> Math.hypot(f[0] - spot.pick[0], f[1] - spot.pick[2]) <= 18);
    }

    /** O que fazer com a falta de uma caixa, ou nulo. */
    public String plan() {
        if (missing == null || start == null) return null;
        String cannon = t("Vá ao xCannon", "Go to xCannon");
        String shop = t("Vá ao Shop", "Go to Shop");
        String pull = t("Puxe o Square, depois o Shop", "Pull Square, then collect Shop");
        String square = t("Vá ao Square e entregue no ", "Go to Square, place on ") + missing.title;
        boolean right = start == Spot.TRIANGLE || start == Spot.EQUALS;
        return switch (missing) {
            case SHOP -> start == Spot.TRIANGLE || start == Spot.X ? cannon : square;
            case SQUARE -> right ? shop : cannon;
            case CANNON -> right ? shop : square;
            case TRIANGLE, EQUALS, X -> start == missing ? pull : start == Spot.SLASH ? square : cannon;
            case SLASH -> start == missing ? pull : start == Spot.TRIANGLE ? square : cannon;
        };
    }

    /** A placa da balista. @return verdadeiro uma vez, na hora de ir atordoar */
    public boolean build(String sign, int tier) {
        Matcher m = BUILD.matcher(sign);
        if (phase != Phase.BUILD || !m.find()) return false;
        percent = Digits.whole(m.group(1));
        builders = Digits.whole(m.group(2));
        if (stunTold || tier < 3 || percent < STUN_AT) return false;
        return stunTold = true;
    }

    /** De 1 a 5, ou zero. */
    public static int tier(List<String> board) {
        for (String line : board) {
            Matcher m = TIER.matcher(line);
            if (m.find()) return Digits.whole(m.group(1));
        }
        return 0;
    }

    /** O lugar já entregue, pela posição da placa dele. */
    public static Spot received(double x, double z) {
        for (Spot s : Spot.values()) if (s.drop != null && Math.hypot(s.drop[0] + 0.5 - x, s.drop[2] + 0.5 - z) < 2.5) return s;
        return null;
    }

    /** Para onde mirar desta posição; do Square, só o que falta quando se sabe. */
    public List<int[]> aims(Pearl pearl) {
        int i = pearl.to == null && missing != null ? FROM_SQUARE.indexOf(missing) : -1;
        return i < 0 ? pearl.aim : List.of(pearl.aim.get(i));
    }

    /** Quanto falta do Fresh Tools de cada um, em ms. */
    public Map<String, Long> fresh(long now) {
        fresh.values().removeIf(at -> now - at >= FRESH_LASTS);
        Map<String, Long> left = new LinkedHashMap<>();
        fresh.forEach((name, at) -> left.put(name, FRESH_LASTS - (now - at)));
        return left;
    }

    public Phase phase() { return phase; }

    /** As partes da luta. */
    public static final List<String> PARTS = List.of("supplies", "build", "fight");

    /** A luta inteira, quando ela acabou e o mod viu desde o começo; senão, nulo. */
    public RunLog.Run finished(String floor) {
        if (phase != Phase.DOWN || marks.size() != PARTS.size() + 1) return null;
        RunLog.Run r = new RunLog.Run();
        r.floor = floor;
        r.when = marks.getLast();
        r.time = marks.getLast() - marks.getFirst();
        r.deaths = deaths;
        for (int i = 0; i < PARTS.size(); i++) r.parts.put(PARTS.get(i), marks.get(i + 1) - marks.get(i));
        return r;
    }

    public long time(long now) { return now - since; }

    public Spot missing() { return missing; }

    public int percent() { return percent; }

    public int builders() { return builders; }
}
