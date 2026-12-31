package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.AiTools;
import com.exemplo.paivapack.core.AiWire;
import com.exemplo.paivapack.core.Attributes;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Fusion;
import com.exemplo.paivapack.core.SafariBook;
import com.exemplo.paivapack.core.ShardBudget;
import com.exemplo.paivapack.core.ShardBudget.Choice;
import com.exemplo.paivapack.core.ShardEffects;
import com.exemplo.paivapack.core.ShardGoals;
import com.exemplo.paivapack.core.ShardStock;
import com.exemplo.paivapack.core.Visits;
import com.exemplo.paivapack.inventory.Market;
import com.exemplo.paivapack.inventory.Trade;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

/** As respostas às consultas do assistente. Só o que o jogador liberou, só em números, e a conta é a mesma das telas do mod. */
final class AssistantFacts {
    private static final int MOST = 60;

    /** Cópias do que há agora: a conta roda fora do jogo. */
    private record Now(Map<String, Long> own, Map<String, Long> kept, Map<String, Integer> level, Map<String, Integer> next, Map<String, Double> seen, boolean alone, boolean priced, Visits.Rates rates) { }

    private AssistantFacts() { }

    /** O que este pedido mostra ao serviço, para o jogador ler. */
    static String shows(String tool, Config.Ai share) {
        List<String> all = new ArrayList<>();
        if (!tool.equals(AiTools.SAFARI)) {
            if (share.levels && !tool.equals(AiTools.ROUTE)) all.add(t("níveis de atributos", "attribute levels"));
            if (share.stock) all.add(t("shards guardados", "stored shards"));
            if (share.prices && !tool.equals(AiTools.SHARDS)) all.add(t("preços", "prices"));
        } else if (share.safari) all.add(t("resumo do Safari", "Safari summary"));
        return all.isEmpty() ? t("nada, porque não foi liberado", "nothing, because it was not allowed") : String.join(", ", all);
    }

    /** Chamado no jogo; o que volta é feito em outra linha de trabalho. O pedido já foi conferido. */
    static Supplier<JsonObject> prepare(AiWire.Call call, Config.Ai share) {
        JsonObject in = call.input();
        if (call.name().equals(AiTools.SAFARI)) return share.safari ? safari() : () -> refused("Safari results");
        boolean money = !call.name().equals(AiTools.SHARDS);
        if (!share.levels && !call.name().equals(AiTools.ROUTE) && (money || !share.stock)) return () -> refused("attribute levels");
        if (money && !share.prices) return () -> refused("prices");
        if (!ShardKeeper.BOOK.ready()) return () -> failed("the player's profile is still loading, try again");
        ShardStock.Book b = ShardKeeper.BOOK.get();
        Now now = new Now(share.stock ? ShardStock.copy(b.own) : Map.of(), share.stock ? ShardStock.copy(b.kept) : Map.of(), share.levels ? new HashMap<>(b.level) : Map.of(),
                share.levels ? new HashMap<>(b.next) : Map.of(), share.levels ? new HashMap<>(b.per) : Map.of(), Trade.alone(), Market.prices() != null, ShardKeeper.rates());
        long when = b.when;
        boolean unsure = b.unsure;
        return () -> {
            JsonObject out = switch (call.name()) {
                case AiTools.SHARDS -> snapshot(in, now, share);
                case AiTools.COMPARE -> compare(in, now);
                case AiTools.PLAN -> plan(in, now);
                default -> route(in, now);
            };
            if (!share.stock) out.addProperty("stock", "not shared by the player; counted as empty");
            else if (when == 0) out.addProperty("stock", "unknown: the player has not opened the Hunting Box yet; counted as empty");
            else out.addProperty("stockSeenMinutesAgo", Math.max(0, (System.currentTimeMillis() - when) / 60_000));
            if (share.stock && unsure) out.addProperty("stockWarning", "a fusion changed the stock since the last look; numbers may be off");
            if (money && !now.priced && !now.alone) out.addProperty("prices", "not loaded yet");
            if (now.alone) out.addProperty("profile", "cannot buy from other players");
            return out;
        };
    }

    private static JsonObject refused(String what) { return failed("the player did not share " + what + " with the assistant"); }

    static JsonObject failed(String why) {
        JsonObject out = new JsonObject();
        out.addProperty("error", why);
        return out;
    }

    private static String text(JsonObject in, String name) { return in.has(name) ? in.get(name).getAsString() : ""; }

    private static boolean flag(JsonObject in, String name, boolean usual) { return in.has(name) ? in.get(name).getAsBoolean() : usual; }

    private static int shard(String name) {
        String clean = name.strip().toLowerCase(Locale.ROOT).replaceFirst(" shard$", "");
        var all = ShardKeeper.table().shards();
        for (int i = 0; i < all.size(); i++) if (all.get(i).name().toLowerCase(Locale.ROOT).equals(clean)) return i;
        return -1;
    }

    private static String name(String id) {
        Integer at = ShardKeeper.table().byId().get(id);
        return at == null ? id : ShardKeeper.table().shards().get(at).name();
    }

    private static JsonObject counts(Map<String, Long> of) {
        JsonObject all = new JsonObject();
        of.forEach((id, many) -> all.addProperty(name(id), many));
        return all;
    }

    private static JsonArray steps(List<Fusion.Step> of) {
        JsonArray all = new JsonArray();
        var shards = ShardKeeper.table().shards();
        for (Fusion.Step s : of) all.add(shards.get(s.a()).name() + " + " + shards.get(s.b()).name() + " = " + s.yields() + " " + shards.get(s.out()).name() + ", " + s.times() + "x");
        return all;
    }

    private static JsonObject snapshot(JsonObject in, Now now, Config.Ai share) {
        JsonObject out = new JsonObject();
        String only = text(in, "shard");
        if (!only.isEmpty() && shard(only) < 0) return failed("no shard with this name");
        ShardGoals.Goal goal = in.has("goal") ? ShardGoals.named(text(in, "goal")) : null;
        JsonArray rows = new JsonArray();
        int more = 0;
        for (Fusion.Shard s : ShardKeeper.table().shards()) {
            Attributes.Shard a = Attributes.named(s.name());
            if (a == null || !only.isEmpty() && shard(only) != ShardKeeper.table().byId().get(s.id())) continue;
            if (goal != null && ShardEffects.of(s.id()).stream().noneMatch(e -> goal.counts(e, true) > 0)) continue;
            boolean known = now.level.containsKey(s.id()) || now.next.containsKey(s.id());
            long own = now.own.getOrDefault(s.id(), 0L);
            if (only.isEmpty() && goal == null && !known && own == 0) continue;
            if (rows.size() >= MOST) {
                more++;
                continue;
            }
            JsonObject row = new JsonObject();
            row.addProperty("shard", s.name());
            row.addProperty("attribute", a.ability());
            if (share.levels) {
                if (known) row.addProperty("level", now.level.getOrDefault(s.id(), 0));
                else row.addProperty("level", "unknown");
                if (now.next.containsKey(s.id())) row.addProperty("shardsToNextLevel", now.next.get(s.id()));
            }
            if (share.stock) {
                row.addProperty("stored", own);
                if (now.kept.getOrDefault(s.id(), 0L) > 0) row.addProperty("reserved", now.kept.get(s.id()));
            }
            rows.add(row);
        }
        out.addProperty("maxLevel", Attributes.MAX);
        if (!share.levels) out.addProperty("levels", "not shared by the player");
        out.add("shards", rows);
        if (more > 0) out.addProperty("notListed", more);
        return out;
    }

    private static ShardAdvisor.Advice advice(JsonObject in, Now now) {
        ShardGoals.Goal goal = ShardGoals.named(text(in, "goal"));
        var ask = new ShardAdvisor.Ask(goal, in.get("budget").getAsLong(), false, flag(in, "onlyOwned", false), flag(in, "fuse", true), flag(in, "keepReserved", true));
        return ShardAdvisor.make(ask, now.own, now.kept, now.level, now.next, now.seen, now.alone, now.priced, now.rates);
    }

    private static JsonObject choice(Choice c) {
        JsonObject one = new JsonObject();
        one.addProperty("shard", name(c.id()));
        one.addProperty("fromLevel", c.from());
        one.addProperty("toLevel", c.to());
        one.addProperty("shardsNeeded", c.need());
        one.addProperty("gain", Math.round(c.gain() * 100) / 100.0);
        if (!c.possible()) one.addProperty("cost", "no price");
        else one.addProperty("cost", c.cost());
        return one;
    }

    private static JsonObject compare(JsonObject in, Now now) {
        ShardAdvisor.Advice a = advice(in, now);
        JsonObject out = new JsonObject();
        JsonArray rows = new JsonArray();
        var lines = a.lines().stream().filter(l -> l.next() != null)
                .sorted(Comparator.comparingDouble((ShardAdvisor.Line l) -> l.next().possible() ? ShardBudget.each(l.next()) : Double.MAX_VALUE)).toList();
        for (var l : lines.subList(0, Math.min(20, lines.size()))) {
            JsonObject row = choice(l.next());
            if (l.next().possible()) row.addProperty("coinsPerPoint", Math.round(ShardBudget.each(l.next())));
            row.addProperty("fitsBudget", l.next().possible() && l.next().cost() <= a.ask().budget());
            if (!l.known()) row.addProperty("levelWarning", "level never seen, counted as 0");
            if (!l.note().isEmpty()) row.addProperty("onlyWorks", l.note());
            rows.add(row);
        }
        out.addProperty("goal", a.ask().goal().en());
        out.add("nextLevels", rows);
        if (lines.size() > 20) out.addProperty("notListed", lines.size() - 20);
        out.addProperty("alreadyMaxed", a.done());
        return out;
    }

    private static JsonObject plan(JsonObject in, Now now) {
        ShardAdvisor.Advice a = advice(in, now);
        JsonObject out = new JsonObject();
        out.addProperty("goal", a.ask().goal().en());
        out.addProperty("budget", a.ask().budget());
        out.addProperty("spends", a.cart().spent());
        out.addProperty("left", a.ask().budget() - a.cart().spent());
        out.addProperty("gain", Math.round(a.cart().gain() * 100) / 100.0);
        out.addProperty("proof", a.cart().proven() ? "best possible" : "best found, not proven");
        JsonArray picks = new JsonArray();
        a.cart().picks().forEach(c -> picks.add(choice(c)));
        out.add("upgrades", picks);
        out.add("buy", counts(a.buy()));
        out.add("fuseInOrder", steps(a.steps()));
        out.add("takenFromStock", counts(a.used()));
        out.add("leftOver", counts(a.spare()));
        long unseen = a.lines().stream().filter(l -> !l.known()).count();
        if (unseen > 0) out.addProperty("levelsNeverSeen", unseen);
        return out;
    }

    private static JsonObject route(JsonObject in, Now now) {
        int at = shard(text(in, "shard"));
        if (at < 0) return failed("no shard with this name");
        Fusion.Table table = ShardKeeper.table();
        long[] own = new long[table.shards().size()], kept = new long[own.length];
        for (int i = 0; i < own.length; i++) {
            own[i] = now.own.getOrDefault(table.shards().get(i).id(), 0L);
            kept[i] = now.kept.getOrDefault(table.shards().get(i).id(), 0L);
        }
        Fusion.Answer a = Fusion.solve(table, new Fusion.Goal(at, in.get("count").getAsLong(), true, false), new Fusion.Purse(own, kept, !now.alone, now.rates));
        JsonObject out = new JsonObject();
        out.addProperty("shard", table.shards().get(at).name());
        out.addProperty("count", in.get("count").getAsLong());
        way(out, "cheapest", a.best(), now);
        way(out, "buyReady", a.ready(), now);
        way(out, "onlyFusing", a.fused(), now);
        return out;
    }

    private static void way(JsonObject out, String name, Fusion.Route r, Now now) {
        if (r == null) {
            out.addProperty(name, "not possible");
            return;
        }
        JsonObject one = new JsonObject();
        if (!now.alone) one.addProperty("cost", Math.round(r.paid()));
        one.add(now.alone ? "hunt" : "buy", counts(ids(r.buy())));
        one.add("fuseInOrder", steps(r.steps()));
        one.add("takenFromStock", counts(ids(r.used())));
        one.add("leftOver", counts(ids(r.left())));
        out.add(name, one);
    }

    private static Map<String, Long> ids(Map<Integer, Long> of) {
        Map<String, Long> all = new java.util.TreeMap<>();
        of.forEach((i, many) -> all.put(ShardKeeper.table().shards().get(i).id(), many));
        return all;
    }

    private static Supplier<JsonObject> safari() {
        if (!SafariKeeper.BOOK.ready()) return () -> failed("the player's profile is still loading, try again");
        SafariBook.Book b = SafariKeeper.BOOK.get();
        SafariBook.Sum s = SafariBook.sum(SafariBook.within(b, 0, SafariKeeper.session(), System.currentTimeMillis(), java.time.ZoneId.systemDefault()));
        JsonObject all = new JsonObject();
        all.addProperty("runs", b.totals.runs);
        all.addProperty("catches", b.totals.caught);
        all.addProperty("ownSparklings", b.totals.mine);
        all.addProperty("runsSinceLastSparkling", b.totals.dry);
        JsonObject session = new JsonObject();
        session.addProperty("runs", s.runs());
        session.addProperty("averageRunSeconds", s.average() / 1000);
        session.addProperty("catches", s.caught());
        session.addProperty("sparklings", s.sparklings());
        session.addProperty("coins", Math.round(s.coins()));
        if (Double.isFinite(s.hour())) session.addProperty("coinsPerHour", Math.round(s.hour()));
        if (s.unpriced() > 0) session.addProperty("runsWithoutPrice", s.unpriced());
        String missing = Critters.left();
        return () -> {
            JsonObject out = new JsonObject();
            out.add("allTime", all);
            out.add("thisSession", session);
            if (missing != null) out.addProperty("missingInCurrentRun", missing);
            return out;
        };
    }
}
