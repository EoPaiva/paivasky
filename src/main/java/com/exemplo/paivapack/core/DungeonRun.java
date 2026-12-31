package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Uma corrida de dungeon: tempo de cada parte e estimativa da pontuação, só com o que o chat, o Tab e o placar mostram. */
public final class DungeonRun {
    /** @param key nome que fica no arquivo de recordes */
    private record Part(String key, String portuguese, String english, Pattern ends) { }

    /** @param took quanto durou, ou -1 se ainda não terminou */
    public record Split(String key, String name, long took, long best, boolean now) { }

    private record Floor(int secrets, int seconds) { }

    /** De onde vêm os pontos de agora. */
    public record Points(int skill, int explore, int speed, int bonus) {
        static final Points NONE = new Points(0, 0, 0, 0);

        int sum() { return skill + explore + speed + bonus; }
    }

    private static final Map<String, Floor> FLOORS = Map.ofEntries(Map.entry("E", new Floor(30, 1200)), Map.entry("F1", new Floor(30, 600)),
            Map.entry("F2", new Floor(40, 600)), Map.entry("F3", new Floor(50, 600)), Map.entry("F4", new Floor(60, 720)),
            Map.entry("F5", new Floor(70, 600)), Map.entry("F6", new Floor(85, 720)), Map.entry("F7", new Floor(100, 840)),
            Map.entry("M1", new Floor(100, 480)), Map.entry("M2", new Floor(100, 480)), Map.entry("M3", new Floor(100, 480)),
            Map.entry("M4", new Floor(100, 480)), Map.entry("M5", new Floor(100, 480)), Map.entry("M6", new Floor(100, 600)),
            Map.entry("M7", new Floor(100, 840)));
    private static final Pattern FLOOR = Pattern.compile("The Catacombs \\(([EFM]\\d?)\\)");
    private static final Pattern START = Pattern.compile("\\[NPC] Mort: (?:Here, I found this map when I first entered the dungeon\\.|Right-click the Orb.*)");
    private static final Pattern END = Pattern.compile("\\s*☠ Defeated .+ in .+");
    private static final Pattern DEATH = Pattern.compile(" ?☠ \\S+ .*(?:became a ghost|were killed|was killed|died).*");
    private static final Pattern CLEARED = Pattern.compile("Cleared: (\\d+)%.*");
    private static final Pattern ROOMS = Pattern.compile("Completed Rooms: (\\d+)");
    private static final Pattern SECRETS = Pattern.compile("Secrets Found: ([\\d.]+)%");
    private static final Pattern FOUND = Pattern.compile("Secrets Found: (\\d+)");
    private static final Pattern CRYPTS = Pattern.compile("Crypts: (\\d+)");
    private static final Pattern PUZZLE = Pattern.compile(".+: \\[([✔✖✦])].*");
    private static final Pattern MIMIC = Pattern.compile(".*(?:Mimic dead!?|Mimic morto|Mimic Killed!|\\$SKYTILS-DUNGEON-SCORE-MIMIC\\$)");
    private static final String WATCHER = "\\[BOSS] The Watcher: ";
    private static final Part OPEN = part("blood", "Abrir o sangue", "Blood open", WATCHER + "(?!You have proven yourself).*|The BLOOD DOOR has been opened!");
    private static final Part CLEAR = part("watcher", "Watcher", "Watcher", WATCHER + "You have proven yourself\\. You may pass\\.");
    private static final Map<Character, List<Part>> BOSSES = Map.of(
            '1', List.of(entry("Bonzo: Gratz for making it this far.*"), boss("bonzo1", "Bonzo 1", "Bonzo: Oh I'm dead!.*"), last("Bonzo 2")),
            '2', List.of(entry("Scarf: This is where the journey ends for you.*"), boss("scarf1", "Undeads", "Scarf: Did you forget\\?.*"), last("Scarf")),
            '3', List.of(entry("The Professor: I was burdened with terrible news.*"), boss("guardians", "Guardians", "The Professor: Oh\\? You found my Guardians.*"),
                    boss("professor1", "Professor 1", "The Professor: I see\\. You have forced me.*"), last("Professor 2")),
            '4', List.of(entry("Thorn: Welcome Adventurers!.*"), last("Thorn")),
            '5', List.of(entry("Livid: Welcome, you've arrived right on time.*"), last("Livid")),
            '6', List.of(entry("Sadan: So you made it all the way here.*"), boss("terracottas", "Terracottas", "Sadan: ENOUGH!"),
                    boss("giants", "Giants", "Sadan: You did it\\. I understand now.*"), last("Sadan")),
            '7', List.of(entry("Maxor: WELL! WELL! WELL!.*"), boss("maxor", "Maxor", "Storm: Pathetic Maxor, just like expected\\."),
                    boss("storm", "Storm", "Goldor: Who dares trespass into my domain\\?"),
                    part("terminals", "Terminais", "Terminals", "The Core entrance is opening!"),
                    boss("goldor", "Goldor", "Necron: You went further than any human before.*"), last("Necron")));

    private String floor = "";
    private List<Part> parts = List.of();
    private final List<Long> ends = new ArrayList<>();
    private long started;
    private long ended;
    private boolean won;
    private int deaths;
    private boolean mimic;
    private boolean prince;
    private boolean bloodDone;
    private boolean bloodDoor;
    private int score;
    private Points points = Points.NONE;
    private double secrets;
    private int crypts;
    private ScorePlan.Facts facts;
    private boolean ezpz;

    private static Part part(String key, String pt, String en, String ends) { return new Part(key, pt, en, Pattern.compile(ends)); }

    private static Part entry(String ends) { return part("portal", "Portal", "Portal", "\\[BOSS] " + ends); }

    private static Part boss(String key, String name, String ends) { return part(key, name, name, "\\[BOSS] " + ends); }

    private static Part last(String name) { return new Part("end", name, name, END); }

    /** Lê o placar e o Tab. */
    public void read(TabInfo tab, List<String> board, int teamDeaths, long now) {
        for (String line : board) {
            Matcher m = FLOOR.matcher(line);
            if (m.find() && !m.group(1).equals(floor)) {
                floor = m.group(1);
                parts = partsOf(floor);
                ends.clear();
            }
        }
        if (!running()) return;
        deaths = Math.max(deaths, teamDeaths);
        score = count(tab, board, now);
    }

    private static List<Part> partsOf(String floor) {
        List<Part> all = new ArrayList<>(List.of(OPEN, CLEAR));
        if (floor.length() < 2) return all;
        all.addAll(BOSSES.getOrDefault(floor.charAt(1), List.of()));
        if (floor.equals("M7")) {
            all.set(all.size() - 1, boss("necron", "Necron", "Necron: All this, for nothing.*"));
            all.add(last("Wither King"));
        }
        return all;
    }

    /** @param bests recordes por "andar:parte"; ganha os novos. @return verdadeiro se um recorde mudou */
    public boolean message(String line, long now, Map<String, Long> bests) {
        String text = line.strip();
        if (text.equals("The BLOOD DOOR has been opened!")) bloodDoor = true; // vale até para quem entrou no meio
        if (!running() && START.matcher(text).matches()) {
            begin(now);
            return false;
        }
        if (!running()) return false;
        if (DEATH.matcher(line).matches()) deaths++;
        if (MIMIC.matcher(text).matches()) mimic = true;
        if (text.equals("A Prince falls. +1 Bonus Score")) prince = true;
        boolean record = false;
        // Uma parte pode acabar sem a anterior ter avisado; ela fica com o mesmo instante
        for (int i = ends.size(); i < parts.size(); i++) {
            if (!parts.get(i).ends.matcher(text).matches()) continue;
            boolean skipped = i > ends.size();
            long before = ends.isEmpty() ? started : ends.getLast();
            while (ends.size() <= i) ends.add(now);
            if (parts.get(i) == CLEAR) bloodDone = true;
            if (!skipped) record = bests.merge(floor + ":" + parts.get(i).key, now - before, Math::min) == now - before;
            break;
        }
        won |= END.matcher(text).matches();
        if (won || text.contains("EXTRA STATS")) ended = now;
        return record;
    }

    private void begin(long now) {
        ends.clear();
        started = now;
        ended = 0;
        won = false;
        deaths = 0;
        score = 0;
        facts = null;
        points = Points.NONE;
        mimic = prince = bloodDone = bloodDoor = false;
    }

    public void leave() {
        floor = "";
        parts = List.of();
        ends.clear();
        started = ended = 0;
        score = deaths = 0;
        mimic = prince = bloodDone = bloodDoor = false; // o aviso do Mimic olha isto antes de a próxima corrida começar
    }

    public boolean running() { return started > 0 && ended == 0; }

    public boolean started() { return started > 0; }

    public boolean ended() { return ended > 0; }

    /** O boss caiu. Uma corrida perdida também termina, mas não é marca. */
    public boolean won() { return won; }

    public String floor() { return floor; }

    public boolean master() { return floor.startsWith("M"); }

    /** A porta do sangue já abriu, ou o Watcher já falou. */
    public boolean bloodOpen() { return bloodDoor || !ends.isEmpty(); }

    /** Verdadeiro a partir do momento em que o boss começa a falar. */
    public boolean inBoss() { return parts.size() > 2 && ends.size() > 2; }

    /** A parte que está acontecendo, ou "". */
    public String phase() { return ends.size() < parts.size() && started() ? parts.get(ends.size()).key : ""; }

    public long time(long now) { return started == 0 ? 0 : (ended > 0 ? ended : now) - started; }

    public int deaths() { return deaths; }

    public boolean mimicFloor() { return floor.endsWith("6") || floor.endsWith("7"); }

    public boolean mimic() { return mimic; }

    public void killedMimic() { mimic = true; }

    /** Com o bônus EZPZ do prefeito Paul, toda corrida ganha 10 pontos. */
    public void ezpz(boolean on) { ezpz = on; }

    /** Estimativa; zero antes de começar. */
    public int score() { return score; }

    public Points points() { return points; }

    /** A porcentagem de salas limpas que o placar mostra, ou -1. */
    public static int cleared(List<String> board) {
        for (String line : board) {
            Matcher m = CLEARED.matcher(line.strip());
            if (m.find()) return Digits.whole(m.group(1));
        }
        return -1;
    }

    /** Quanto dos secrets da dungeon já foi achado, de 0 a 100. */
    public double secrets() { return secrets; }

    public int crypts() { return crypts; }

    /** O que falta para o S+, ou para o S quando o S+ não dá mais. Nulo sem dados, na entrada e no fim. */
    public ScorePlan plan() {
        if (facts == null || !running()) return null;
        ScorePlan best = ScorePlan.of(facts, 300);
        return best == null || best.possible() ? best : ScorePlan.of(facts, 270);
    }

    /** Quanto falta para o relógio começar a tirar pontos; negativo se já tira. */
    public long spare(long now) { return FLOORS.containsKey(floor) ? FLOORS.get(floor).seconds * 1000L - time(now) : 0; }

    /** O nome de uma parte guardada. */
    public static String partName(String floor, String key) {
        if (floor.startsWith("K")) return switch (key) {
            case "supplies" -> t("Suprimentos", "Supplies");
            case "build" -> t("Balista", "Ballista");
            default -> t("Luta", "Fight");
        };
        for (Part p : partsOf(floor)) if (p.key.equals(key)) return t(p.portuguese, p.english);
        return key;
    }

    public static String grade(int score) {
        return score >= 300 ? "S+" : score >= 270 ? "S" : score >= 230 ? "A" : score >= 160 ? "B" : score >= 100 ? "C" : "D";
    }

    public List<Split> splits(long now, Map<String, Long> bests) {
        List<Split> all = new ArrayList<>();
        long before = started;
        for (int i = 0; i < parts.size(); i++) {
            Part p = parts.get(i);
            long best = bests.getOrDefault(floor + ":" + p.key, -1L);
            boolean done = i < ends.size();
            boolean current = i == ends.size() && running();
            all.add(new Split(p.key, t(p.portuguese, p.english), done ? ends.get(i) - before : current ? now - before : -1, best, current));
            if (done) before = ends.get(i);
        }
        return all;
    }

    // ---- pontuação

    private int count(TabInfo tab, List<String> board, long now) {
        Floor need = FLOORS.get(floor);
        if (need == null) return 0;
        double cleared = 0;
        for (String line : board) {
            Matcher m = CLEARED.matcher(line.strip());
            if (m.find()) cleared = Digits.whole(m.group(1)) / 100.0;
        }
        double rooms = number(tab, ROOMS);
        int total = cleared == 0 ? 0 : (int) Math.round(rooms / cleared);
        // O sangue e o boss contam como salas; somá-los antes mostra a pontuação que a corrida vai ter
        boolean entrance = floor.equals("E");
        double done = total == 0 ? 0 : Math.min(1, (rooms + (bloodDone ? entrance || inBoss() ? 0 : 1 : entrance ? 1 : 2)) / total);
        secrets = number(tab, SECRETS);
        crypts = (int) number(tab, CRYPTS);
        int failed = 0;
        int lost = 0;
        for (String line : tab.lines()) {
            Matcher m = PUZZLE.matcher(line);
            if (!m.matches() || m.group(1).equals("✔")) continue;
            failed++;
            if (m.group(1).equals("✖")) lost++;
        }
        boolean fought = mimic || mimicFloor() && secrets >= 100;
        points = new Points(20 + Math.clamp((int) (80 * done) - failed * 10 - deaths * 2, 0, 80),
                (int) (60 * done) + (int) (40 * Math.min(need.secrets, secrets) / need.secrets),
                speed(time(now) / 1000.0, need.seconds), Math.min(5, crypts) + (fought ? 2 : 0) + (prince ? 1 : 0) + (ezpz ? 10 : 0));
        if (entrance) return Math.round(points.skill * 0.7F) + Math.round(points.explore * 0.7F) + Math.round(points.speed * 0.7F) + Math.round(points.bonus * 0.7F);
        facts = new ScorePlan.Facts(20 + Math.clamp(80 - lost * 10 - deaths * 2, 0, 80) + 60 + points.speed + points.bonus,
                (int) number(tab, FOUND), secrets, need.secrets, crypts, mimicFloor() && !fought);
        return points.sum();
    }

    private static double number(TabInfo tab, Pattern pattern) {
        for (String line : tab.lines()) {
            Matcher m = pattern.matcher(line);
            if (m.matches()) return Digits.real(m.group(1));
        }
        return 0;
    }

    /** Quantos secrets o time já achou, ou -1 se o Tab não mostra. */
    public static int found(TabInfo tab) {
        for (String line : tab.lines()) {
            Matcher m = FOUND.matcher(line);
            if (m.matches()) return Digits.whole(m.group(1));
        }
        return -1;
    }

    static int speed(double seconds, int limit) {
        double late = (seconds - limit) / limit * 100;
        if (late <= 0) return 100;
        if (late < 20) return 100 - (int) (late / 2);
        if (late < 40) return 100 - (int) (10 + (late - 20) / 4);
        if (late < 50) return 100 - (int) (15 + (late - 40) / 5);
        if (late < 60) return 100 - (int) (17 + (late - 50) / 6);
        return Math.clamp(100 - (int) (18 + 2 / 3.0 + (late - 60) / 7), 0, 100);
    }
}
