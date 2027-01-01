package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.PartyChat;
import com.exemplo.paivapack.core.Attributes;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Miria;
import com.exemplo.paivapack.core.Rarity;
import com.exemplo.paivapack.core.SafariBook;
import com.exemplo.paivapack.core.SafariBook.Book;
import com.exemplo.paivapack.core.SafariBook.Run;
import com.exemplo.paivapack.core.SafariGoals;
import com.exemplo.paivapack.core.SafariGoals.Goal;
import com.exemplo.paivapack.core.SafariList.Biome;
import com.exemplo.paivapack.core.SafariRun;
import com.exemplo.paivapack.core.SafariRun.Mode;
import com.exemplo.paivapack.core.SafariStats;
import com.exemplo.paivapack.core.SafariText;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.core.SafariStyle.Notice;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.Market;
import com.exemplo.paivapack.inventory.MenuNotes;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.inventory.SlotMarks;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.player.PlayerSource;
import com.exemplo.paivapack.core.SafariLogs;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Guarda as partidas do Safari e o que veio delas, e acompanha o concurso da Miria. Só lê o chat, o quadro do lado e o menu dela. */
public final class SafariKeeper {
    public static final Vault<Book> BOOK = new Vault<>("safari", Book.class, Book::new);
    /** O resumo do servidor pode chegar um pouco depois de sair. */
    private static final long LATE = 15_000;
    /** Um preço de outro dia não diz quanto a partida rendeu. */
    private static final long PRICED = 86_400_000;
    private static final int EVERY = 20;
    private static final int GOLD = 0xFFC95C;
    /** Mais avisos que isto de uma vez viram um só. */
    private static final int AT_ONCE = 3;

    private static final long session = System.currentTimeMillis();
    private static Run run;
    private static SafariRun live;
    private static Run left;
    private static long leftAt;
    private static boolean summary;
    private static SafariStats stats;
    private static PlayerSource.Lookup asked;
    private static int ticks;

    private static long window = -1;
    private static Miria.Score score;
    private static int before = -1;
    private static int warned;
    private static boolean safe;
    private static boolean medal;
    /** Se o concurso estava aberto na última olhada; nulo antes da primeira. */
    private static Boolean opened;

    /** Trocado pelos testes, que não podem depender da hora. */
    public static java.util.function.Supplier<LocalDateTime> clock = LocalDateTime::now;

    private SafariKeeper() { }

    static void register() {
        Config c = PaivaPack.config();
        Hud.add(new Panel("miria", "Concurso da Miria", "Miria's contest", Stack.Side.RIGHT, () -> c.miria, SafariKeeper::rows, () -> List.of(
                Row.big(t("acaba em", "ends in"), "12:40", Colors.WHITE), Row.of("Rare", "1.240", Colors.soft(Rarity.soft("RARE"))), Row.of("Ticket", t("garantido", "secured"), Colors.READY),
                Row.of(t("Recompensas", "Rewards"), "14/28"))));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (++ticks % EVERY != 0) return;
            long now = System.currentTimeMillis();
            if (left != null && now - leftAt > LATE) close();
            if (asked != null) look();
            if (c.miria || c.miriaAlerts || c.safariBook || c.hives) contest(c, clock.get());
        });
        SlotMarks.add(title -> !SkyBlock.active() || !c.miria && !c.miriaAlerts ? null : slots -> {
            menu(c, slots);
            return List.of();
        });
        com.exemplo.paivapack.Profile.onChange(p -> {
            stats = null;
            asked = null;
            run = left = null;
            live = null;
        });
    }

    private static boolean on() { return PaivaPack.config().safariBook; }

    private static String me() { return Minecraft.getInstance().getUser().getName(); }

    private static ZoneId zone() { return ZoneId.systemDefault(); }

    // ---- a partida

    static void begin(SafariRun of, long now) {
        close();
        live = of;
        run = null;
        if (!on()) return;
        run = new Run();
        run.start = now;
        run.size = people();
    }

    private static int people() { return Math.max(1, PartyChat.names().size()); }

    /** @param real o jogador esteve mesmo no Safari */
    static void end(SafariRun of, boolean real, Biome hotspot, Mode mode, long now) {
        Run r = run;
        run = null;
        live = null;
        if (r == null || !real) return;
        r.time = of.time(now);
        r.mode = mode.ordinal();
        r.size = Math.max(r.size, people());
        r.hotspot = hotspot == null ? "" : hotspot.label;
        r.fed = of.foodLeft() == 0;
        for (Biome b : Biome.values()) {
            Long at = of.split(b, mode == Mode.FULL ? Mode.FULL : Mode.UNIQUE);
            if (at != null) r.splits.put(b.label, at);
        }
        BOOK.change(b -> SafariBook.add(b, r, zone()));
        left = r;
        leftAt = now;
        check(SafariGoals.events(r, me(), zone()));
    }

    /** Acabou a espera pelo resumo: soma o valor. */
    private static void close() {
        if (left == null) return;
        left = null;
        summary = false;
        price();
        check(Set.of());
    }

    /** Dá valor às partidas de hoje que ainda estão sem. */
    public static void price() {
        long since = System.currentTimeMillis() - PRICED;
        if (BOOK.get().runs.stream().noneMatch(r -> r.coins < 0 && r.start > since && r != left)) return;
        BOOK.change(b -> { for (Run r : List.copyOf(b.runs)) if (r.start > since && r != left) SafariBook.price(b, r, SafariKeeper::worth); });
    }

    public static double worth(String what) {
        if (what.equals("feather")) return MenuNotes.worth("RAINBOW_FEATHER");
        if (what.equals("essence")) return MenuNotes.worth("ESSENCE_SAFARI");
        Attributes.Shard shard = Attributes.named(what);
        return shard == null ? 0 : PaivaPack.config().safariInstant ? MenuNotes.worth(shard.id()) : Math.max(MenuNotes.worth(shard.id()), offered(shard.id()));
    }

    /** Por quanto sai para quem anuncia no bazar e espera. */
    private static double offered(String id) {
        var now = Market.prices();
        return now == null ? 0 : now.buy(id);
    }

    /** O que os shards e as penas desta partida valem agora. */
    static double coins() {
        Run r = run != null ? run : left;
        if (r == null) return 0;
        double sum = r.feathers * worth("feather");
        for (var e : r.shards.entrySet()) sum += e.getValue() * worth(e.getKey());
        return sum;
    }

    private static SafariBook.Sum today;
    private static int todayAt = -1;

    /** As partidas desde que o jogo abriu. */
    static SafariBook.Sum today() {
        if (todayAt == BOOK.changes()) return today;
        todayAt = BOOK.changes();
        return today = SafariBook.sum(SafariBook.within(BOOK.get(), 0, session, System.currentTimeMillis(), zone()));
    }

    /** Se o ticket deste concurso já está garantido. */
    static boolean ticket() { return safe; }

    // ---- partidas antigas

    /** @param found nulo enquanto lê, ou se não deu para ler @param failed a pasta não abriu */
    public record Scan(SafariLogs.Found found, int fresh, boolean failed) {
        public boolean reading() { return found == null && !failed; }
    }

    private static Scan scan;
    private static Object reading;

    public static Scan scan() { return scan; }

    public static void forgetScan() {
        scan = null;
        reading = null;
    }

    /** Lê os logs fora do jogo. Nada é somado até {@link #load}. @param chosen pastas ou arquivos; vazio são os logs desta instância */
    public static void read(List<Path> chosen) {
        Minecraft mc = Minecraft.getInstance();
        Path logs = mc.gameDirectory.toPath().resolve("logs");
        List<Path> from = chosen.isEmpty() ? List.of(logs) : List.copyOf(chosen);
        String who = me();
        Object ticket = reading = new Object();
        scan = new Scan(null, 0, false);
        Thread t = new Thread(() -> {
            SafariLogs.Found found = null;
            try {
                found = SafariLogs.read(from, who, logs.resolve("latest.log"), zone());
            } catch (java.io.IOException | RuntimeException e) {
                org.slf4j.LoggerFactory.getLogger("PaivaPack").warn("Não deu para ler os logs do Safari: {}", e.getClass().getSimpleName());
            }
            SafariLogs.Found done = found;
            mc.execute(() -> { if (reading == ticket) scan = new Scan(done, done == null ? 0 : SafariBook.fresh(BOOK.get(), done.runs()).size(), done == null); });
        }, "PaivaSky-logs");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    /** Soma o que a prévia mostrou. @return quantas partidas entraram */
    public static int load() {
        if (scan == null || scan.found == null) return 0;
        SafariLogs.Found found = scan.found;
        int[] n = {0};
        BOOK.change(b -> n[0] = SafariBook.load(b, found.runs(), found.sparkles()));
        forgetScan();
        check(Set.of());
        return n[0];
    }

    /** Uma frase do servidor. @param caught a captura que ela conta, ou nulo */
    static void heard(String text, SafariText.Catch caught) {
        long now = System.currentTimeMillis();
        int points = Miria.result(text);
        if (points >= 0) finished(Miria.resultWindow(clock.get()), points);
        if (!on()) return;
        if (SafariBook.dye(text, me())) {
            BOOK.change(b -> b.totals.dyes++);
            check(Set.of());
        }
        Run r = run != null ? run : left;
        if (r == null) return;
        if (text.equals("SAFARI REWARD SUMMARY")) summary = true;
        else if (summary) BOOK.change(b -> SafariBook.summary(r, text));
        if (run == null) return;
        r.feathers += SafariBook.feathers(text);
        SafariBook.Sparkling bright = SafariBook.sparkling(text);
        if (bright != null) {
            boolean mine = bright.player().equalsIgnoreCase(me());
            r.sparklings.add(bright.player() + ":" + bright.critter());
            if (mine) r.mine++;
            Boolean known = stats == null ? null : stats.found().contains(bright.critter());
            BOOK.change(b -> SafariBook.sparkle(b, bright, mine, known, now));
        }
        if (caught != null) {
            String name = caught.critter().name();
            r.all.merge(name, 1, Integer::sum);
            if (caught.own()) r.own.merge(name, 1, Integer::sum);
            if (caught.shards() > 0) r.shards.merge(name, caught.shards(), Integer::sum);
            if (r.full == 0 && r.all.size() == com.exemplo.paivapack.core.SafariList.all().size()) r.full = live.time(now);
        }
        if (bright != null || caught != null) check(SafariGoals.events(r, me(), zone()));
    }

    // ---- conquistas

    private static void check(Set<String> events) {
        if (!on()) return;
        long now = System.currentTimeMillis();
        SafariStats of = stats;
        BOOK.change(b -> {
            // O que já estava feito antes do mod, ou só no perfil, entra sem aviso
            boolean quiet = of != null && !b.profiled;
            if (of != null) b.profiled = true;
            List<Goal> fresh = SafariGoals.open(b, of, events, now);
            if (quiet || fresh.isEmpty() || !PaivaPack.config().safariAwards) return;
            if (PaivaPack.config().safariAwardTell && PartyChat.names().size() > 1) PartyChat.tell(t("Conquista do Safari: ", "Safari achievement: ") + fresh.stream().limit(AT_ONCE).map(g -> t(g.pt(), g.en())).collect(java.util.stream.Collectors.joining(", ")));
            if (fresh.size() > AT_ONCE) Alerts.show(fresh.size() + t(" conquistas do Safari", " Safari achievements"), GOLD);
            else for (Goal g : fresh) Alerts.show(t("Conquista: ", "Achievement: ") + t(g.pt(), g.en()), t(g.aboutPt(), g.aboutEn()), Rarity.soft(g.tier()), 1.4F);
        });
    }

    // ---- o perfil

    /** Busca o seu perfil, que conta também o que veio antes do mod. Só quando a tela do Safari abre ou alguém do grupo pede. */
    public static void ask() {
        if (stats == null && asked == null) asked = PlayerSource.find(me());
        look();
    }

    private static void look() {
        if (asked == null || asked.state() == PlayerSource.State.LOADING) return;
        if (asked.state() == PlayerSource.State.READY && asked.member().exists()) {
            stats = SafariStats.of(asked.member());
            asked = null;
            check(Set.of());
        } else if (asked.state() != PlayerSource.State.READY) asked = null;
    }

    /** O seu perfil, ou nulo enquanto não se sabe. */
    public static SafariStats stats() { return stats; }

    /** Para os testes: um perfil sem buscar nenhum. */
    public static void pretend(SafariStats of) {
        stats = of;
        asked = null;
        check(Set.of());
    }

    public static boolean loading() { return asked != null; }

    public static long session() { return session; }

    // ---- recordes

    /** Em quanto tempo as 37 desta partida ficaram garantidas, ou nulo. */
    static Long full() { return run == null || run.full == 0 ? null : run.full; }

    /** Em milissegundos, ou zero sem recorde. @param kind solo, unique, full ou um encontro */
    public static long best(String kind, String where) { return Notes.book().get("safari.melhor." + kind + "." + where.toLowerCase(Locale.ROOT)); }

    // ---- Miria

    private static void contest(Config c, LocalDateTime now) {
        long at = Miria.window(now);
        boolean open = Miria.left(now) > 0;
        if (opened != null && opened != open && SkyBlock.active() && c.miriaAlerts && c.safariNotices && (open || System.currentTimeMillis() - urged > 6000)) Alerts.safari(open ? Notice.CONTEST : Notice.CONTEST_END, "", Colors.WHITE, java.util.Map.of());
        opened = open;
        if (at != window) {
            if (window >= 0 && score != null) finished(window, score.points());
            before = score != null && at == window + 1 ? score.points() : -1;
            window = at;
            score = null;
            warned = 0;
            safe = medal = false;
        }
        if (!SkyBlock.active() || !Miria.fresh(now)) return;
        Miria.Score seen = Miria.score(SkyBlock.board());
        if (seen == null) seen = Miria.score(SkyBlock.tabText().stream().map(l -> Texts.plain(l).strip()).toList());
        // Logo depois da virada, o quadro ainda mostra o concurso de antes
        if (seen != null && !(score == null && seen.points() == before && seen.points() > 0) && (score == null || seen.points() >= score.points())) score = seen;
        if (score == null) return;
        boolean got = score.ticket(c.miriaBest);
        if (!medal && score.medal()) {
            medal = true;
            int more = score.toTicket(c.miriaBest);
            if (!got && c.miriaAlerts) Alerts.safari(Notice.MEDAL, t("Faltam ", "") + Words.whole(more) + t(" pontos para o ticket", " points to the ticket"), Colors.WHITE, java.util.Map.of());
        }
        if (got && !safe) {
            safe = true;
            if (c.miriaAlerts) SafariExtra.ticket(c, c.miriaBest);
        }
        if (got) return;
        int left = Miria.left(now);
        for (int minutes : new int[] {1, 3, 5}) {
            if (left > minutes * 60) continue;
            if (c.miriaAlerts && (warned == 0 || minutes < warned)) Alerts.safari(minutes == 1 ? Notice.ONE : minutes == 3 ? Notice.THREE : Notice.FIVE, t("Acaba em ", "Ends in ") + SkyTime.clock(left * 1000L), Colors.DANGER, java.util.Map.of());
            if (warned == 0 || minutes < warned) warned = minutes;
            break;
        }
    }

    private static void finished(long of, int points) {
        BOOK.change(b -> {
            Miria.count(b, of, points);
            int old = b.rewards;
            if (Miria.finished(b, of, points)) full(old, b.rewards);
        });
        check(Set.of());
    }

    /** Quando pediu para pegar as recompensas: "o concurso acabou" chega junto e não pode cobrir isso. */
    private static long urged;

    private static void full(int old, int now) {
        if (!PaivaPack.config().miriaAlerts || !Miria.warns(old, now)) return;
        if (now >= Miria.FULL) {
            urged = System.currentTimeMillis();
            Alerts.big(t("Recompensas da Miria cheias: pegue agora", "Miria rewards are full: claim them now"), Colors.DANGER);
        }
        else Alerts.show(t("Recompensas da Miria: ", "Miria rewards: ") + now + "/" + Miria.FULL, GOLD);
    }

    private static void menu(Config c, List<Slot> slots) {
        for (Slot s : slots) {
            if (s.container instanceof Inventory || !s.hasItem()) continue;
            int n = Miria.rewards(Texts.plain(s.getItem().getHoverName()), SkyBlockItem.lore(s.getItem()));
            if (n < 0) continue;
            if (BOOK.get().rewards != n) {
                BOOK.change(b -> {
                    int old = b.rewards;
                    b.rewards = Math.min(n, Miria.FULL);
                    full(old, b.rewards);
                });
            }
            return;
        }
    }

    private static List<Row> rows() {
        if (!SkyBlock.active() || score == null && !Forest.safari()) return List.of();
        LocalDateTime now = clock.get();
        List<Row> rows = new ArrayList<>();
        int left = Miria.left(now);
        rows.add(Row.big(left > 0 ? t("acaba em", "ends in") : t("o próximo em", "next in"), SkyTime.clock((left > 0 ? left : Miria.next(now)) * 1000L), Colors.WHITE));
        if (score != null) {
            String tier = score.tier().charAt(0) + score.tier().substring(1).toLowerCase(Locale.ROOT);
            rows.add(Row.of(tier, Words.whole(score.points()), Rarity.soft(score.tier())));
        }
        boolean got = score != null && score.ticket(PaivaPack.config().miriaBest);
        rows.add(Row.of("Ticket", got ? t("garantido", "secured") : t("ainda não", "not yet"), got ? Colors.READY : Colors.DIM));
        int rewards = BOOK.get().rewards;
        if (rewards >= 0) rows.add(Row.of(t("Recompensas", "Rewards"), rewards + "/" + Miria.FULL, Miria.warns(-1, rewards) ? Colors.DANGER : Colors.WHITE));
        return rows;
    }

    // ---- o que o grupo pergunta

    /** A resposta a um pedido do grupo, ou nulo quando não se sabe. */
    public static String fact(String what) {
        if (!PaivaPack.config().safariAsk) return null;
        Book b = BOOK.get();
        SafariBook.Totals sum = b.totals;
        if (List.of("tickets", "weight").contains(what) && stats == null) ask();
        return switch (what) {
            case "safari" -> sum.runs == 0 ? null : "Safari: " + Words.whole(sum.runs) + " runs, " + Words.whole(sum.caught) + t(" capturas, ", " catches, ") + sum.mine + " sparklings";
            case "tickets" -> stats == null ? null : t("Tickets do Safari: ", "Safari tickets: ") + Words.whole(stats.allTickets());
            case "weight" -> stats == null || stats.weight() < 0 ? null : "Safari Weight: " + Words.whole(Math.round(stats.weight()));
            case "dry" -> sum.runs == 0 ? null : sum.dry + t(" runs sem sparkling", " runs since the last sparkling");
            case "dyes" -> "Emerald Dyes: " + sum.dyes;
            case "profit" -> {
                SafariBook.Sum s = SafariBook.sum(SafariBook.within(b, 0, session, System.currentTimeMillis(), zone()));
                yield s.runs() == s.unpriced() ? null : "Safari: " + SkyTime.number(s.coins()) + t(" em ", " in ") + s.runs() + " runs" + (Double.isNaN(s.hour()) ? "" : ", " + SkyTime.number(s.hour()) + t(" por hora", " per hour"));
            }
            case "pb" -> {
                List<String> bests = new ArrayList<>();
                for (Biome x : Biome.values()) if (best("unique", x.name()) > 0) bests.add(x.label + " " + SkyTime.clock(best("unique", x.name())));
                yield bests.isEmpty() ? null : "PB Unique: " + String.join(", ", bests);
            }
            case "missing" -> Critters.left();
            default -> null;
        };
    }
}
