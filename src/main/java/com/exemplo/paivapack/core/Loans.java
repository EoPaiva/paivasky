package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O que o jogador emprestou e pegou emprestado, lido das trocas do próprio jogo. Fica só no computador dele. */
public final class Loans {
    /** @param coins zero quando é um item */
    public record Thing(String name, long count, double coins) {
        @Override
        public String toString() { return coins > 0 ? Prices.format(coins) + t(" de moedas", " coins") : (count > 1 ? count + "x " : "") + name; }
    }

    public record Trade(String who, List<Thing> gave, List<Thing> got) {
        /** Só um lado deu alguma coisa: pode ser um empréstimo. Troco e lembrancinha de moedas não contam. */
        public boolean oneSided() {
            List<Thing> side = gave.isEmpty() ? got : gave;
            return gave.isEmpty() != got.isEmpty() && side.stream().anyMatch(x -> x.coins == 0 || x.coins >= WORTH_IT);
        }
    }

    public static final class Loan {
        public String who = "";
        public String item = "";
        public long count = 1;
        public double coins;
        /** Verdadeiro se quem emprestou foi o jogador. */
        public boolean mine;
        public long at;

        public String what() { return new Thing(item, count, coins).toString(); }
    }

    private static final double WORTH_IT = 100_000;
    private static final int KEPT = 200;
    private static final long DAY = 86_400_000;
    private static final Pattern HEAD = Pattern.compile("Trade completed with (?:\\[[^]]+] )?(\\w{1,16})!");
    private static final Pattern COINS = Pattern.compile("([+-]) ([\\d,.]+[kMB]?) coins?");
    private static final Pattern ITEM = Pattern.compile("([+-]) (?:([\\d,]+)x )?(.+)");
    private static final Gson GSON = new Gson();

    /** As reforjas que vêm de pedras. "Refined" e "Perfect" ficam de fora: também são nomes de itens. */
    private static final Set<String> STONES = Set.of("withered", "fabled", "renowned", "ancient", "necrotic", "spiritual", "precise", "suspicious", "gilded", "warped", "giant", "loving",
            "submerged", "jaded", "auspicious", "fleet", "heated", "ambered", "fruitful", "magnetic", "mithraic", "stellar", "blessed", "bountiful", "dirty", "bulky", "cubic", "empowered",
            "hyper", "ridiculous", "spiked", "undead", "headstrong", "candied", "strong", "superior", "godly", "demonic", "forceful", "hurtful", "keen", "zealous", "treacherous", "salty", "glacial");

    private final List<Loan> all = new ArrayList<>();
    private Trade open;
    private boolean reading;

    public List<Loan> all() { return all; }

    /** Uma linha do chat. A lista da troca vem logo depois do aviso dela, e qualquer outra linha a encerra. */
    public void hear(String text) {
        String line = text.strip();
        Matcher m = HEAD.matcher(line);
        if (m.matches()) {
            open = new Trade(m.group(1), new ArrayList<>(), new ArrayList<>());
            reading = true;
            return;
        }
        if (!reading) return;
        Matcher coins = COINS.matcher(line);
        Matcher item = ITEM.matcher(line);
        if (coins.matches()) (coins.group(1).equals("+") ? open.got : open.gave).add(new Thing("", 1, Digits.amount(coins.group(2))));
        else if (item.matches()) (item.group(1).equals("+") ? open.got : open.gave).add(new Thing(item.group(3).strip(), item.group(2) == null ? 1 : Math.max(1, Digits.large(item.group(2))), 0));
        else reading = false;
    }

    /** A troca que acabou de ser lida, uma vez só; nulo se não houve. */
    public Trade finished() {
        Trade done = open;
        open = null;
        reading = false;
        return done;
    }

    public void add(Trade trade, long now) {
        for (Thing x : trade.gave) put(trade.who, x, true, now);
        for (Thing x : trade.got) put(trade.who, x, false, now);
    }

    public void add(String who, String what, boolean mine, long now) {
        double coins = what.matches("(?i)[\\d.,]+[kmb]") ? Digits.amount(what) : 0;
        put(who, new Thing(coins > 0 ? "" : what, 1, coins), mine, now);
    }

    /** "Bia Hyperion" foi emprestado; "devo Leo 5m" foi pego emprestado. */
    public boolean write(String text, long now) {
        String[] parts = text.strip().split("\\s+", 2);
        boolean mine = !parts[0].equalsIgnoreCase("devo") && !parts[0].equalsIgnoreCase("owe");
        if (!mine && parts.length == 2) parts = parts[1].split("\\s+", 2);
        if (parts.length < 2 || !parts[0].matches("\\w{1,16}")) return false;
        add(parts[0], parts[1], mine, now);
        return true;
    }

    private void put(String who, Thing x, boolean mine, long now) {
        Loan l = new Loan();
        l.who = who;
        l.item = x.name;
        l.count = x.count;
        l.coins = x.coins;
        l.mine = mine;
        l.at = now;
        all.add(l);
        if (all.size() > KEPT) all.removeFirst();
    }

    /** O que esta troca devolveu. Uma parte abate da conta; só o que ficou quitado sai da lista e volta aqui. */
    public List<Loan> settle(Trade trade) {
        List<Loan> done = new ArrayList<>();
        for (boolean mine : new boolean[] {true, false}) {
            for (Thing back : mine ? trade.got : trade.gave) {
                double coins = back.coins;
                long count = back.count;
                for (Loan l : List.copyOf(all)) {
                    if (l.mine != mine || !l.who.equalsIgnoreCase(trade.who) || l.coins > 0 != back.coins > 0) continue;
                    if (back.coins > 0) {
                        double paid = Math.min(coins, l.coins);
                        coins -= paid;
                        if (l.coins - paid < 1) close(l, done);
                        else l.coins -= paid;
                        if (coins <= 0) break;
                    } else if (count > 0 && same(l.item, back.name)) {
                        long paid = Math.min(count, l.count);
                        count -= paid;
                        if (paid == l.count) close(l, done);
                        else l.count -= paid;
                    }
                }
            }
        }
        return done;
    }

    private void close(Loan l, List<Loan> done) {
        all.remove(l);
        done.add(l);
    }

    /** O item pode voltar com outra reforja ou mais estrelas, e continua sendo ele. */
    private static boolean same(String a, String b) { return bare(a).equals(bare(b)); }

    private static String bare(String name) {
        String clean = name.replaceAll("[^\\p{L}\\p{N}' -]", "").strip().toLowerCase(Locale.ROOT);
        for (Reforges.Reforge r : Reforges.all()) {
            String first = r.name().toLowerCase(Locale.ROOT) + " ";
            if (clean.startsWith(first)) return clean.substring(first.length()).strip();
        }
        int space = clean.indexOf(' ');
        return space > 0 && STONES.contains(clean.substring(0, space)) ? clean.substring(space + 1).strip() : clean;
    }

    /** "Bia está com Hyperion há 3 dias." Vazio se não há nada com essa pessoa. */
    public String story(String who, long now) {
        StringBuilder said = new StringBuilder();
        for (Loan l : all) {
            if (!l.who.equalsIgnoreCase(who)) continue;
            if (!said.isEmpty()) said.append(' ');
            said.append(l.mine ? l.who + t(" está com ", " has your ") : t("Você deve ", "You owe ")).append(l.what()).append(' ').append(ago(now - l.at)).append('.');
        }
        return said.toString();
    }

    public static String ago(long time) {
        long days = time / DAY;
        return days < 1 ? t("hoje", "since today") : days == 1 ? t("há 1 dia", "for 1 day") : t("há ", "for ") + days + t(" dias", " days");
    }

    public static Loans load(Path file) throws IOException {
        Loans loans = new Loans();
        if (!Files.exists(file)) return loans;
        try {
            List<Loan> saved = GSON.fromJson(Files.readString(file), new TypeToken<List<Loan>>() { }.getType());
            if (saved != null) for (Loan l : saved) {
                if (l == null || l.who == null || l.who.isBlank() || l.item == null || !(l.coins >= 0) || l.item.isBlank() && l.coins == 0) continue;
                l.count = Math.max(1, l.count);
                loans.all.add(l);
            }
        } catch (JsonParseException e) {
            throw new IOException(e);
        }
        return loans;
    }

    public void save(Path file) throws IOException { SafeFile.write(file, GSON.toJson(all)); }
}
