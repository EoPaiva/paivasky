package com.exemplo.paivapack.core;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * O que o jogador já viu dentro dos baús de cada corrida guardada no Croesus, um arquivo por perfil.
 * Só o jogador abre os menus; aqui fica lembrado o que ele viu, para o plano valer para todas de uma vez.
 */
public final class ChestMemory {
    /** @param key o nome na lista de preços */
    public record Part(String name, String key, double count) { }

    /** Quanto o jogo cobra: cada caso é diferente, e um não vira o outro. */
    public enum Cost { FREE, COINS, UNREAD }

    /** Um baú visto por dentro. */
    public static final class Seen {
        public String chest = "";
        public List<Part> parts = new ArrayList<>();
        public Cost cost = Cost.UNREAD;
        public long coins;
        /** Só abre com a Dungeon Chest Key, porque outro já foi aberto. */
        public boolean key;
        /** O tier da chave do Kuudra que ele pede, ou zero. */
        public int kuudra;
        public boolean opened;

        private boolean broken() { return chest == null || parts == null || cost == null || parts.stream().anyMatch(p -> p == null || p.name == null || p.key == null); }
    }

    public static final class Run {
        public String id = "";
        public String floor = "";
        /** Zero se o menu não disse. */
        public int score;
        public List<String> players = new ArrayList<>();
        /** Entre estes dois instantes ela acabou. Cada visita estreita um pouco. */
        public long from;
        public long to;
        public long looked;
        /** Entre duas do mesmo minuto, a de número menor é a mais nova. */
        public long order;
        /** A lista inteira de baús dela já foi vista. */
        public boolean whole;
        /** Não há mais baú para abrir nela. */
        public boolean done;
        public boolean opened;
        /** Quando o mod soube dela: com o número, não se repete nem se este arquivo sumir. */
        public long born;
        /** Os baús sorteados de novo com a Kismet, com confirmação do jogo. */
        public java.util.Set<String> rolled = new HashSet<>();
        public List<Seen> chests = new ArrayList<>();

        /** As do Kuudra ficam com outro NPC, em outra lista. */
        boolean hot() { return floor.startsWith("K"); }

        /** Quando o Croesus deve jogá-la fora, pelo prazo de costume. */
        public long until() { return to + KEPT; }

        private boolean broken() { return id == null || floor == null || players == null || chests == null || rolled == null || chests.stream().anyMatch(c -> c == null || c.broken()); }
    }

    /** Como uma corrida aparece na lista. @param done não há mais baú para abrir */
    public record Head(CroesusRun run, List<String> players, boolean done) { }

    /** O que uma corrida oferece com os preços de agora. @param offers só o que dá para calcular por inteiro @param unread baús sem o custo legível @param missing baús com item sem preço */
    public record Value(List<ChestPlan.Offer> offers, List<String> unread, List<String> missing) { }

    private static final class File {
        int version = 1;
        long next = 1;
        List<Run> runs = new ArrayList<>();
    }

    private static final Gson GSON = new Gson();
    /** O Croesus guarda três dias. */
    public static final long KEPT = 72 * 3_600_000L;
    /** O relógio do servidor não é o daqui. */
    private static final long SLACK = 90_000;
    private static final int MOST = 130; // 60 de cada lista, e folga
    private static final Pattern PLAYER = Pattern.compile("(\\w{1,16}): .+");
    private static final Pattern COINS = Pattern.compile("([\\d,]+) Coins");
    private static final Pattern PAGE = Pattern.compile("\\((\\d+)/(\\d+)\\) .+");
    private static final List<String> TIERS = List.of("Kuudra Key", "Hot Kuudra Key", "Burning Kuudra Key", "Fiery Kuudra Key", "Infernal Kuudra Key");

    private File file = new File();
    private boolean changed;
    /** As que saíram da memória desde a última pergunta. */
    private final List<Run> gone = new ArrayList<>();

    // ---- arquivo

    public static ChestMemory load(Path path, long now) throws IOException {
        ChestMemory all = new ChestMemory();
        if (!Files.exists(path)) return all;
        try {
            File saved = GSON.fromJson(Files.readString(path), File.class);
            if (saved != null && saved.runs != null) all.file = saved;
        } catch (JsonParseException e) {
            throw new IOException(e);
        }
        all.file.runs.removeIf(r -> r == null || r.broken());
        all.expire(now);
        return all;
    }

    public void save(Path path) throws IOException {
        SafeFile.write(path, GSON.toJson(file));
        changed = false;
    }

    public boolean changed() { return changed; }

    public List<Run> runs() { return file.runs; }

    // ---- leitura dos menus

    /** {página, total}; {1, 1} sem o número no título. */
    public static int[] page(String title) {
        Matcher m = PAGE.matcher(title.strip());
        return m.matches() ? new int[] {Digits.whole(m.group(1)), Digits.whole(m.group(2))} : new int[] {1, 1};
    }

    /** @return nulo se não é uma corrida */
    public static Head head(String name, List<String> lore, long now) {
        CroesusRun run = CroesusRun.read(name, lore, now);
        if (run == null) return null;
        List<String> players = new ArrayList<>();
        boolean inside = false;
        for (String line : lore) {
            String text = line.strip();
            if (text.startsWith("Players")) inside = true;
            else if (inside) {
                Matcher m = PLAYER.matcher(text);
                if (text.isEmpty() || text.startsWith("Score:") || text.startsWith("Completed:") || !m.matches()) inside = false;
                else players.add(m.group(1));
            }
        }
        return new Head(run, players, lore.stream().anyMatch(l -> l.contains("No more chests to open!") || l.contains("No more Chests to open!")));
    }

    /** Um baú da lista de uma corrida, pela descrição. */
    public static Seen seen(String name, List<String> lore, String floor, UnaryOperator<String> tier, Prices prices) {
        Seen s = new Seen();
        s.chest = name;
        s.parts = DungeonChest.parts(lore, tier, prices);
        s.opened = lore.stream().anyMatch(l -> l.strip().toLowerCase(java.util.Locale.ROOT).startsWith("already opened"));
        boolean inside = false;
        boolean odd = false;
        for (String line : lore) {
            String text = line.strip();
            Matcher coins = COINS.matcher(text);
            if (text.equals("Cost")) inside = true;
            else if (!inside) continue;
            else if (text.isEmpty()) inside = false;
            else if (text.equalsIgnoreCase("FREE")) s.cost = Cost.FREE;
            else if (coins.matches()) {
                s.cost = Cost.COINS;
                s.coins = Digits.large(coins.group(1));
            } else if (text.equals("Dungeon Chest Key")) s.key = true;
            else if (TIERS.contains(text)) s.kuudra = TIERS.indexOf(text) + 1;
            else odd = true;
        }
        if (s.kuudra == 0 && floor.startsWith("K") && name.startsWith("Paid")) s.kuudra = floor.charAt(1) - '0';
        // Só a chave, sem moedas, também é um custo que se entende
        if (s.cost == Cost.UNREAD && (s.key || s.kuudra > 0)) s.cost = Cost.COINS;
        if (odd) s.cost = Cost.UNREAD;
        return s;
    }

    private static boolean alike(int a, int b) { return a == 0 || b == 0 || a == b; }

    private static boolean same(List<String> a, List<String> b) { return a.isEmpty() || b.isEmpty() || new HashSet<>(a).equals(new HashSet<>(b)); }

    /** Podem ser a mesma: nada do que se sabia dela é diferente, e um baú aberto não volta a ficar fechado. */
    private static boolean like(Run r, Head h) {
        return r.floor.equals(h.run.floor()) && alike(r.score, h.run.score()) && same(r.players, h.players) && h.run.to() > 0 && r.from <= h.run.to() && h.run.from() <= r.to
                && (!r.done || h.done) && (!r.opened || h.done || !h.run.unopened());
    }

    // ---- quem é quem

    /**
     * Liga o que está em uma página ao que já se sabia. A página e o lugar não identificam ninguém, porque mudam.
     * O que não muda é a ordem: a lista vai da mais nova à mais antiga. Entre várias iguais, só ela diz qual é qual.
     * @param elsewhere as que já apareceram em outra página desta visita
     * @param start todas as páginas antes desta já foram vistas
     * @return uma corrida por linha, na mesma ordem; nulo onde não dá para ter certeza
     */
    public List<Run> meet(List<Head> page, java.util.Collection<Run> elsewhere, boolean start, long now) {
        boolean hot = !page.isEmpty() && page.getFirst().run.floor().startsWith("K");
        List<Run> known = file.runs.stream().filter(r -> r.hot() == hot && !elsewhere.contains(r)).sorted(NEWEST).toList();
        Run[] all = new Run[page.size()];
        boolean[] doubt = new boolean[page.size()];
        if (sorted(page)) {
            int[] first = align(page, known, false);
            int[] last = align(page, known, true);
            for (int i = 0; i < all.length; i++) {
                if (first[i] >= 0 && (start || first[i] == last[i])) all[i] = known.get(first[i]);
                else doubt[i] = first[i] >= 0 || last[i] >= 0;
            }
        } else for (int i = 0; i < all.length; i++) {
            Head h = page.get(i);
            List<Run> could = known.stream().filter(r -> like(r, h)).toList();
            if (could.size() == 1 && page.stream().filter(o -> like(could.getFirst(), o)).count() == 1) all[i] = could.getFirst();
            else doubt[i] = !could.isEmpty();
        }
        for (int i = 0; i < all.length; i++) {
            Head h = page.get(i);
            if (all[i] == null && !doubt[i] && h.run.to() > 0) all[i] = add(h.run.floor(), h.run.from(), h.run.to());
            if (all[i] != null) update(all[i], h, now);
        }
        // As que chegaram juntas ficam na ordem em que estão na lista
        long order = 0;
        for (Run r : all) if (r != null) {
            if (r.order != order) changed = true;
            r.order = order++;
        }
        return java.util.Arrays.asList(all);
    }

    private static final java.util.Comparator<Run> NEWEST = java.util.Comparator.comparingLong((Run r) -> -r.to).thenComparingLong(r -> -r.from).thenComparingLong(r -> r.order);

    private static boolean sorted(List<Head> page) {
        for (int i = 1; i < page.size(); i++) if (page.get(i).run.to() > page.get(i - 1).run.to()) return false;
        return true;
    }

    /** O maior número de pares na mesma ordem. @param late entre as respostas iguais, a que usa as mais antigas */
    private static int[] align(List<Head> page, List<Run> known, boolean late) {
        int n = page.size();
        int m = known.size();
        int[][] best = new int[n + 1][m + 1]; // do fim para o começo, ou do começo para o fim
        int[] pick = new int[n];
        java.util.Arrays.fill(pick, -1);
        if (!late) {
            for (int i = n - 1; i >= 0; i--) for (int j = m - 1; j >= 0; j--)
                best[i][j] = Math.max(Math.max(best[i + 1][j], best[i][j + 1]), like(known.get(j), page.get(i)) ? best[i + 1][j + 1] + 1 : 0);
            for (int i = 0, j = 0; i < n && j < m; ) {
                if (like(known.get(j), page.get(i)) && best[i][j] == best[i + 1][j + 1] + 1) pick[i++] = j++;
                else if (best[i][j + 1] == best[i][j]) j++;
                else i++;
            }
        } else {
            for (int i = 1; i <= n; i++) for (int j = 1; j <= m; j++)
                best[i][j] = Math.max(Math.max(best[i - 1][j], best[i][j - 1]), like(known.get(j - 1), page.get(i - 1)) ? best[i - 1][j - 1] + 1 : 0);
            for (int i = n, j = m; i > 0 && j > 0; ) {
                if (like(known.get(j - 1), page.get(i - 1)) && best[i][j] == best[i - 1][j - 1] + 1) pick[--i] = --j;
                else if (best[i][j - 1] == best[i][j]) j--;
                else i--;
            }
        }
        return pick;
    }

    private Run add(String floor, long from, long to) {
        Run r = new Run();
        r.id = "c" + file.next++;
        r.floor = floor;
        r.from = from;
        r.to = to;
        r.born = System.currentTimeMillis();
        file.runs.add(r);
        if (file.runs.size() > MOST) {
            Run oldest = file.runs.stream().max(NEWEST).orElseThrow();
            drop(o -> o == oldest);
        }
        changed = true;
        return r;
    }

    private void update(Run r, Head h, long now) {
        long from = Math.max(r.from, h.run.from());
        long to = Math.min(r.to, h.run.to());
        if (from <= to) {
            r.from = from;
            r.to = to;
        }
        if (r.score == 0) r.score = h.run.score();
        if (r.players.isEmpty()) r.players = new ArrayList<>(h.players);
        boolean opened = h.done || !h.run.unopened();
        changed |= opened != r.opened || h.done != r.done || r.looked == 0;
        r.opened = opened;
        r.looked = now;
        if (h.done) close(r);
    }

    private void close(Run r) {
        r.done = r.opened = true;
        r.chests = new ArrayList<>();
        changed = true;
    }

    /** O que os baús de uma corrida têm agora. Um sorteio novo com a Kismet troca o que estava aqui, mesmo que venha igual. */
    public void learn(Run r, List<Seen> chests, boolean whole) {
        if (chests.isEmpty()) return;
        String before = GSON.toJson(r.chests) + r.whole;
        if (whole && r.whole && chests.stream().anyMatch(s -> r.chests.stream().anyMatch(o -> o.chest.equals(s.chest) && !names(o).equals(names(s))))) {
            // Não era a corrida que se pensava: as iguais a ela também podem estar trocadas
            for (Run o : file.runs) if (o != r && o.floor.equals(r.floor) && o.from <= r.to && r.from <= o.to) {
                o.chests = new ArrayList<>();
                o.whole = false;
            }
        }
        if (whole) r.chests = new ArrayList<>(chests);
        else for (Seen s : chests) {
            r.chests.removeIf(o -> o.chest.equals(s.chest));
            r.chests.add(s);
        }
        r.whole |= whole;
        r.opened |= r.chests.stream().anyMatch(s -> s.opened || s.key);
        changed |= !before.equals(GSON.toJson(r.chests) + r.whole);
    }

    private static List<String> names(Seen s) { return s.parts.stream().map(Part::name).sorted().toList(); }

    /** A dungeon que acabou agora, antes de o Croesus mostrá-la. */
    public Run finished(String floor, long when) {
        for (Run r : file.runs) if (r.floor.equals(floor) && r.from <= when && when <= r.to && r.looked == 0) return r;
        return add(floor, when - SLACK, when + SLACK);
    }

    /** O jogador abriu este baú, com confirmação do jogo. */
    public void bought(Run r, String chest, boolean kuudra) {
        boolean second = r.opened || r.chests.stream().anyMatch(s -> s.key);
        r.opened = true;
        r.chests.removeIf(s -> s.chest.equals(chest));
        // O segundo pede a chave, e depois dele não há terceiro
        if (kuudra || second) close(r);
        else r.chests.forEach(s -> s.key = true);
        changed = true;
    }

    /** Todas as páginas foram vistas: o que não apareceu em nenhuma já não está lá. */
    public void only(java.util.Collection<Run> there, boolean hot) { drop(r -> r.hot() == hot && !there.contains(r)); }

    private void drop(java.util.function.Predicate<Run> which) {
        for (Run r : file.runs) if (which.test(r)) gone.add(r);
        changed |= file.runs.removeIf(which);
    }

    /** As corridas que saíram do Croesus: o que não foi olhado nelas já não dá para ver. */
    public List<Run> gone() {
        if (gone.isEmpty()) return List.of();
        List<Run> all = List.copyOf(gone);
        gone.clear();
        return all;
    }

    /** A Kismet deu outro sorteio a este baú. */
    public void rolled(Run r, String chest) { changed |= r.rolled.add(chest); }

    public void expire(long now) { drop(r -> r.until() < now); }

    // ---- quanto vale

    /** @param prices o que sobra para quem vende @param market os preços sem mexer, para a chave */
    public static Value value(Run r, Prices prices, Prices market, boolean essence) {
        List<ChestPlan.Offer> offers = new ArrayList<>();
        List<String> unread = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        for (Seen s : r.chests) {
            if (s.opened) continue;
            if (s.cost == Cost.UNREAD) {
                unread.add(s.chest);
                continue;
            }
            double sum = 0;
            boolean all = true;
            for (Part p : s.parts) {
                if (!essence && p.key.startsWith("ESSENCE_")) continue;
                double each = prices.of(p.key);
                if (each <= 0) all = false;
                sum += each * p.count;
            }
            double key = s.kuudra == 0 ? 0 : KuudraKey.cost("K" + s.kuudra, market);
            if (!all) {
                missing.add(s.chest);
                continue;
            }
            offers.add(new ChestPlan.Offer(s.chest, s.coins, (long) Math.floor(sum) - s.coins - (long) Math.ceil(key), s.kuudra == 0 ? -1 : s.kuudra));
        }
        return new Value(offers, unread, missing);
    }

    /** As escolhas dela para o plano. @param second se o segundo baú com chave entra na conta */
    public static List<ChestPlan.Pick> picks(Run r, Value v, Prices market, boolean second) {
        if (r.floor.startsWith("K")) return ChestPlan.kuudra(v.offers, r.opened);
        double key = market.buy("DUNGEON_CHEST_KEY");
        return ChestPlan.dungeon(v.offers, r.opened, second && key > 0 ? (long) Math.ceil(key) : -1);
    }

}
