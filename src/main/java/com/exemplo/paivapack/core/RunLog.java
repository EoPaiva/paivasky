package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** As dungeons que o jogador terminou, da mais antiga para a mais nova, e o que dá para aprender com elas. */
public final class RunLog {
    public record Visit(String room, long time, int found, int total) { }

    /** @param by quem matou, ou "" */
    public record Fall(String who, String by, long at) { }

    /** Um item que saiu de um baú, pelo preço da hora em que ele foi aberto. */
    public record Thing(String name, String key, double worth) { }

    /** Um baú que o jogador abriu. */
    public static final class Loot {
        public String chest = "";
        public String floor = "";
        public long when;
        /** O que ele pediu, com a chave e a Kismet Feather. */
        public double cost;
        public double value;
        public List<Thing> items = new ArrayList<>();

        public double profit() { return value - cost; }

        private boolean broken() { return chest == null || floor == null || items == null; }
    }

    /** Uma dungeon ou um Kuudra terminado. Os tempos são em milissegundos. */
    public static final class Run {
        public String floor = "";
        public long when;
        public long time;
        /** Terminou sem derrotar o boss: não conta como marca. */
        public boolean lost;
        public int score;
        public int skill;
        public int explore;
        public int speed;
        public int bonus;
        /** Quanto o servidor atrasou durante a corrida, em ms. */
        public long lag;
        /** Quanto a tela ficou travada no computador do jogador, em ms. */
        public long froze;
        public int deaths;
        public int crypts;
        public double secrets;
        public double xp;
        public Map<String, Long> parts = new LinkedHashMap<>();
        public List<Visit> rooms = new ArrayList<>();
        public List<Fall> falls = new ArrayList<>();
        /** O que cada um do time fez; vazio nas corridas antigas. */
        public List<TeamRun.Part> team = new ArrayList<>();
        /** Os baús abertos desta corrida. */
        public List<Loot> chests = new ArrayList<>();

        public double profit() { return chests.stream().mapToDouble(Loot::profit).sum(); }

        /** O que esta pessoa fez, ou nulo se o mod não sabe. */
        public TeamRun.Part of(String name) { return team.stream().filter(p -> p.name.equals(name)).findFirst().orElse(null); }

        /** Os drops que valem a pena mostrar, do mais caro ao mais barato. */
        public List<Thing> good() {
            if (chests.isEmpty()) return List.of();
            return chests.stream().flatMap(c -> c.items.stream()).filter(i -> i.worth() >= GOOD).sorted(Comparator.comparingDouble(Thing::worth).reversed()).toList();
        }

        /** "12 secrets, 6 salas, 2 mortes do grupo"; sem saber o do jogador, ficam os secrets do time. */
        public String about(String me) {
            List<String> all = new ArrayList<>();
            TeamRun.Part mine = of(me);
            if (mine != null && mine.secrets >= 0) all.add(mine.found());
            else if (secrets > 0) all.add(Math.round(secrets) + t("% dos secrets do time", "% of the team's secrets"));
            if (mine != null) all.add(mine.rooms() + (mine.rooms() == 1 ? t(" sala", " room") : t(" salas", " rooms")));
            if (deaths > 0) all.add(deaths + (deaths == 1 ? t(" morte do grupo", " team death") : t(" mortes do grupo", " team deaths")));
            return String.join(", ", all);
        }
    }

    /** @param than quanto a mesma parte durou na corrida comparada, ou -1 */
    public record Lap(String key, long took, long than) {
        public long lost() { return than < 0 ? 0 : took - than; }
    }

    /** @param late quanto está atrás da melhor corrida; negativo é na frente */
    public record Pace(long late, long finish) { }

    private static final class File {
        List<Run> runs = new ArrayList<>();
        /** Baús de corridas que o mod não viu. */
        List<Loot> loose = new ArrayList<>();
        List<Map<String, Integer>> kits = new ArrayList<>();
        List<List<String>> worn = new ArrayList<>();
    }

    /** A partir de quantas moedas um item é um drop bom. */
    public static final double GOOD = 1_000_000;
    private static final Gson GSON = new Gson();
    private static final int KEPT = 3000;
    /** Das mais antigas que isto ficam o tempo, os pontos e os baús; as salas e o time não, para o arquivo continuar leve. */
    private static final int DETAILED = 300;
    private static final int LOOSE = 500;
    /** Duas corridas do mesmo andar que acabaram quase juntas são a mesma. */
    private static final long SAME = 60_000;
    /** Duas corridas com mais que isto entre elas não foram seguidas. */
    private static final long BREAK = 20 * 60_000;
    private static final int KITS = 4;
    /** Se falta mais que isto, o jogador trocou de classe ou de conjunto, e não esqueceu nada. */
    private static final int FORGOTTEN = 3;
    private static final int STACK = 8;
    /** De quantas corridas o mod lembra a roupa. */
    private static final int OUTFITS = 12;

    private File file = new File();
    /** O jogador: o que ele fez fica guardado também nas corridas antigas. */
    private String me = "";

    public RunLog me(String name) {
        me = name;
        return this;
    }

    /** Quantos secrets este jogador pega em média, ou -1 sem nenhuma corrida em que se saiba. */
    public static double secrets(List<Run> runs, String name) {
        return runs.stream().map(r -> r.of(name)).filter(p -> p != null && p.secrets >= 0).mapToInt(p -> p.secrets).average().orElse(-1);
    }

    public static RunLog load(Path path) throws IOException {
        RunLog log = new RunLog();
        if (!Files.exists(path)) return log;
        try {
            File saved = GSON.fromJson(Files.readString(path), File.class);
            if (saved != null) log.file = saved;
        } catch (JsonParseException e) {
            throw new IOException(e);
        }
        // O arquivo pode ter sido mexido à mão
        if (log.file.runs == null) log.file.runs = new ArrayList<>();
        if (log.file.kits == null) log.file.kits = new ArrayList<>();
        log.file.runs.removeIf(r -> r == null || r.floor == null || r.time <= 0 || r.parts == null || r.rooms == null || r.falls == null);
        for (Run r : log.file.runs) {
            if (r.team == null) r.team = new ArrayList<>();
            r.team.removeIf(p -> p == null || p.name == null);
            if (r.chests == null) r.chests = new ArrayList<>();
            r.chests.removeIf(c -> c == null || c.broken());
            r.chests.forEach(c -> c.items.removeIf(i -> i == null || i.name() == null));
        }
        if (log.file.loose == null) log.file.loose = new ArrayList<>();
        log.file.loose.removeIf(c -> c == null || c.broken());
        log.file.loose.forEach(c -> c.items.removeIf(i -> i == null || i.name() == null));
        if (log.file.worn == null) log.file.worn = new ArrayList<>();
        log.file.kits.removeIf(Objects::isNull);
        log.file.worn.removeIf(Objects::isNull);
        return log;
    }

    public void save(Path path) throws IOException { SafeFile.write(path, GSON.toJson(file)); }

    public List<Run> runs() { return file.runs; }

    /** Só as de um andar; vazio são todas. */
    public List<Run> runs(String floor) { return floor.isEmpty() ? file.runs : file.runs.stream().filter(r -> r.floor.equals(floor)).toList(); }

    public Run last() { return file.runs.isEmpty() ? null : file.runs.getLast(); }

    public void add(Run r) {
        file.runs.add(r);
        if (file.runs.size() > KEPT) file.runs.removeFirst();
        if (file.runs.size() > DETAILED) slim(file.runs.get(file.runs.size() - 1 - DETAILED));
    }

    private void slim(Run r) {
        r.rooms.clear();
        r.falls.clear();
        r.team.removeIf(p -> !p.name.equals(me));
    }

    // ---- os baús

    /** @param r a corrida dele, ou nulo se o mod não viu */
    public void loot(Run r, Loot loot) {
        if (r != null) {
            r.chests.add(loot);
            return;
        }
        file.loose.add(loot);
        if (file.loose.size() > LOOSE) file.loose.removeFirst();
    }

    /** Todos os baús desde {@code from}, do mais novo ao mais antigo. @param floor vazio são todos os andares */
    public List<Loot> loot(String floor, long from) {
        List<Loot> all = new ArrayList<>();
        for (Run r : file.runs) all.addAll(r.chests);
        all.addAll(file.loose);
        all.removeIf(c -> c.when < from || !floor.isEmpty() && !c.floor.equals(floor));
        all.sort(Comparator.comparingLong((Loot c) -> c.when).reversed());
        return all;
    }

    /** Junta corridas de outro arquivo, sem repetir as que já estão aqui. @return quantas entraram */
    public int bring(List<Run> others) {
        int came = 0;
        for (Run r : others) {
            Run mine = file.runs.stream().filter(o -> o.floor.equals(r.floor) && Math.abs(o.when - r.when) < SAME).findFirst().orElse(null);
            if (mine == null) {
                file.runs.add(r);
                came++;
            } else if (mine.chests.isEmpty()) mine.chests.addAll(r.chests);
        }
        file.runs.sort(Comparator.comparingLong(r -> r.when));
        while (file.runs.size() > KEPT) file.runs.removeFirst();
        for (int i = 0; i < file.runs.size() - DETAILED; i++) slim(file.runs.get(i));
        return came;
    }

    /** O que foi anotado antes de saber o perfil vale para ele. */
    public void merge(RunLog earlier) {
        earlier.file.runs.forEach(this::add);
        earlier.file.loose.forEach(c -> loot(null, c));
        earlier.file.kits.forEach(this::kit);
        earlier.file.worn.forEach(this::wore);
    }

    /** Os andares já feitos, do mais feito para o menos. */
    public List<String> floors() {
        Map<String, Integer> all = new LinkedHashMap<>();
        for (Run r : file.runs) all.merge(r.floor, 1, Integer::sum);
        return all.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).map(Map.Entry::getKey).toList();
    }

    /** A mais rápida do andar, sem contar {@code but}. Nulo se não há outra. */
    public Run best(String floor, Run but) {
        return file.runs.stream().filter(r -> r != but && !r.lost && r.floor.equals(floor)).min(Comparator.comparingLong(r -> r.time)).orElse(null);
    }

    /** O menor tempo de uma corrida ganha neste andar; zero quando todas foram perdidas. */
    public long record(String floor) {
        Run best = best(floor, null);
        return best == null ? 0 : best.time;
    }

    public static List<Lap> laps(Run r, Run than) {
        List<Lap> all = new ArrayList<>();
        r.parts.forEach((key, took) -> all.add(new Lap(key, took, than == null ? -1 : than.parts.getOrDefault(key, -1L))));
        return all;
    }

    /** Compara a corrida de agora com a melhor, parte por parte. A parte em andamento só pesa quando passa do tempo dela. */
    public static Pace pace(Run best, List<DungeonRun.Split> splits) {
        if (best == null) return null;
        long late = 0;
        boolean any = false;
        for (DungeonRun.Split s : splits) {
            Long then = best.parts.get(s.key());
            if (s.took() < 0 || then == null) continue;
            any = true;
            late += s.now() ? Math.max(0, s.took() - then) : s.took() - then;
        }
        return any ? new Pace(late, best.time + late) : null;
    }

    /** De quanto em quanto tempo o jogador faz uma corrida deste andar, já com a espera entre elas. Zero se não há nenhuma. */
    public long cycle(String floor) {
        long sum = 0;
        int count = 0;
        Run before = null;
        for (Run r : file.runs) {
            if (before != null && r.floor.equals(floor) && before.floor.equals(floor) && r.when - before.when < BREAK && r.when > before.when) {
                sum += r.when - before.when;
                count++;
            }
            before = r;
        }
        return count > 0 ? sum / count : (long) runs(floor).stream().mapToLong(r -> r.time).average().orElse(0);
    }

    /** O XP médio das corridas em que o jogo disse quanto deu. */
    public double xp(String floor) { return runs(floor).stream().filter(r -> r.xp > 0).mapToDouble(r -> r.xp).average().orElse(0); }

    /** Quem mais matou o jogador, com quantas vezes. */
    public List<Map.Entry<String, Integer>> killers(String floor, String me) {
        Map<String, Integer> all = new HashMap<>();
        for (Run r : runs(floor)) for (Fall f : r.falls) if (f.who.equals(me) && !f.by.isEmpty()) all.merge(f.by, 1, Integer::sum);
        return all.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey())).toList();
    }

    // ---- o que o jogador costuma levar

    /** @param items quantos de cada item, pelo id */
    public void kit(Map<String, Integer> items) {
        file.kits.add(new LinkedHashMap<>(items));
        if (file.kits.size() > KITS) file.kits.removeFirst();
    }

    /** @param pieces a armadura e o pet do começo de uma corrida */
    public void wore(List<String> pieces) {
        file.worn.add(List.copyOf(pieces));
        if (file.worn.size() > OUTFITS) file.worn.removeFirst();
    }

    /** Do que ele veste agora, o que não usou em nenhuma das últimas corridas. */
    public List<String> strange(List<String> now) {
        if (file.worn.size() < KITS) return List.of();
        return now.stream().filter(p -> file.worn.stream().noneMatch(w -> w.contains(p))).toList();
    }

    /** O que ele levou em todas as últimas corridas e agora falta, com a quantidade de costume. */
    public Map<String, Integer> forgotten(Map<String, Integer> now) {
        Map<String, Integer> all = new LinkedHashMap<>();
        if (file.kits.size() < KITS) return all;
        file.kits.getLast().forEach((id, count) -> {
            int least = file.kits.stream().mapToInt(k -> k.getOrDefault(id, 0)).min().orElse(0);
            int have = now.getOrDefault(id, 0);
            if (least > 0 && have == 0 || least >= STACK && have < least / 4.0) all.put(id, least);
        });
        return all.size() > FORGOTTEN ? Map.of() : all;
    }
}
