package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Hotm;
import com.exemplo.paivapack.core.Hotm.Answer;
import com.exemplo.paivapack.core.Hotm.Build;
import com.exemplo.paivapack.core.Hotm.State;
import com.exemplo.paivapack.core.Later;
import com.exemplo.paivapack.core.MineEvents;
import com.exemplo.paivapack.core.PowderPace;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.inventory.SlotMarks;
import com.exemplo.paivapack.paint.Colors;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.world.inventory.Slot;

/** O que o mod sabe da árvore do jogador. O menu do jogo é só lido, nunca desenhado por cima nem clicado. */
public final class HotmKeeper {
    public static final Hotm.Tree TREE = tree();
    public static final Vault<Hotm.Book> BOOK = new Vault<>("hotm", Hotm.Book.class, Hotm.Book::new);
    private static final String MENU = "Heart of the Mountain";
    private static final ZoneId HYPIXEL = ZoneId.of("America/New_York");
    private static final long KEEP = 30_000;

    private static PowderPace pace = new PowderPace();
    private static final Later<Answer> pinned = new Later<>();
    private static Answer shown;
    /** A última conta dizia que faltava pó: quando deixar de faltar, vale um aviso. */
    private static boolean lacked;
    private static int seenItems;
    private static int ticks;
    private static long saved;
    private static long lastGain = -1;

    private HotmKeeper() { }

    private static Hotm.Tree tree() {
        try (var in = HotmKeeper.class.getResourceAsStream("/assets/paivapack/dados/hotm.txt")) {
            return Hotm.Tree.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static void register() {
        Config c = PaivaPack.config();
        SlotMarks.add(title -> !c.hotmPlan || !SkyBlock.active() || !title.equals(MENU) ? null : slots -> {
            menu(slots);
            return List.of();
        });
        Hud.add(new Panel("hotm", "Build de HOTM", "HOTM build", Stack.Side.LEFT, () -> c.hotmPlan && c.hotmPanel, HotmKeeper::rows, () -> List.of(
                Row.big(t("para a build", "for the build"), "4h 20min", Colors.WHITE), Row.of("Gemstone", t("faltam ", "") + "600k" + t("", " left")), Row.of("Glacite", t("faltam ", "") + "120k" + t("", " left")),
                Row.of(t("Próximo", "Next"), "Gem Lover"))));
        SkyBlock.onLeave(() -> pace.rebase());
        com.exemplo.paivapack.Profile.onChange(p -> {
            pace = new PowderPace();
            pinned.forget();
            shown = null;
            lacked = false;
            seenItems = 0;
            lastGain = -1;
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !c.hotmPlan || !SkyBlock.active() || !Texts.plain(message).strip().startsWith("Reset your Heart of the Mountain!")) return;
            pace.reset(System.currentTimeMillis());
            BOOK.change(b -> Hotm.wiped(b.seen));
            seenItems = 0;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (++ticks % 20 != 0 || !c.hotmPlan || !SkyBlock.active() || !BOOK.ready()) return;
            measure(System.currentTimeMillis());
            pinned();
        });
    }

    // ---- leitura

    private static void menu(List<Slot> slots) {
        int now = 1;
        for (Slot s : slots) now = 31 * now + System.identityHashCode(s.getItem());
        if (now == seenItems || !BOOK.ready()) return;
        seenItems = now;
        State next = BOOK.get().seen.copy();
        boolean any = false;
        for (Slot s : slots) {
            if (s.getItem().isEmpty()) continue;
            any |= Hotm.read(TREE, next, Texts.plain(s.getItem().getHoverName()).strip(), SkyBlockItem.lore(s.getItem()));
        }
        if (!any || next.same(BOOK.get().seen)) return;
        next.when = System.currentTimeMillis();
        BOOK.change(b -> b.seen = next);
    }

    private static void measure(long now) {
        String place = MineProfit.place();
        Map<String, Long> powder = SkyBlock.tab().powder();
        if (place.isEmpty() || powder.isEmpty()) {
            pace.rebase();
            return;
        }
        Hotm.Book b = BOOK.get();
        String grind = switch (place) {
            case "dwarven" -> "Mithril";
            case "hollows" -> "Gemstone";
            case "glacite", "shaft" -> "Glacite";
            default -> "";
        };
        var daily = new PowderPace.Daily(500L * b.seen.tier, b.seen.level.getOrDefault("Daily Powder", 0) > 0, b.seen.level.getOrDefault("Daily Grind", 0) > 0 ? grind : "",
                LocalDate.now(HYPIXEL).toString(), b.daily);
        if (pace.balance(b.sessions, powder, place, doubled(), daily, now)) kept(now);
    }

    static void chat(String type, long n) {
        if (!PaivaPack.config().hotmPlan || !BOOK.ready()) return;
        long now = System.currentTimeMillis();
        if (pace.chat(BOOK.get().sessions, type, n, MineProfit.place(), doubled(), now)) kept(now);
    }

    /** Cada ganho muda o caderno, mas o disco só é usado de tempos em tempos. */
    private static void kept(long now) {
        lastGain = now;
        if (now - saved < KEEP) return;
        saved = now;
        BOOK.change(b -> { });
    }

    private static boolean doubled() { return MineEventWatch.live(MineEvents.Kind.POWDER) != null; }

    // ---- a conta

    /** O saldo do Tab é mais novo que o do menu. */
    public static State state() {
        State s = BOOK.get().seen.copy();
        SkyBlock.tab().powder().forEach((k, v) -> { if (Hotm.TYPES.contains(k)) s.free.put(k, v); });
        return s;
    }

    public static List<PowderPace.Method> methods() { return PowderPace.methods(BOOK.get().sessions); }

    public static Build copy(Build b) {
        Build c = new Build();
        c.name = b.name;
        c.want.putAll(b.want);
        return c;
    }

    private static void pinned() {
        Build main = BOOK.get().main();
        if (main == null) {
            shown = null;
            lacked = false;
            return;
        }
        State s = state();
        Build b = copy(main);
        List<PowderPace.Method> methods = methods();
        record Key(int changes, Map<String, Long> free, long gain) { }
        Answer a = pinned.ask(new Key(BOOK.changes(), Map.copyOf(s.free), lastGain), () -> Hotm.answer(TREE, s, b, false, methods));
        if (a == null || !pinned.fresh()) return;
        boolean lacks = !a.plan().paid();
        if (lacked && !lacks && shown != null && shown.plan().cost().equals(a.plan().cost()) && PaivaPack.config().hotmPanel) Alerts.show(t("Já dá o pó da sua build", "You have the powder for your build"), Colors.READY);
        lacked = lacks;
        shown = a;
    }

    public static String time(double hours) { return SkyTime.span(Math.round(hours * 60) * 60_000); }

    private static List<Row> rows() {
        Answer a = shown;
        if (a == null || MineProfit.place().isEmpty() || a.plan().each().isEmpty()) return List.of();
        List<Row> rows = new ArrayList<>();
        double h = a.time().hours();
        if (a.plan().paid()) rows.add(Row.text(t("Já dá o pó da build", "Powder is enough for the build"), Colors.READY));
        else if (!Double.isNaN(h)) rows.add(Row.big(t("para a build", "for the build"), time(h), Colors.WHITE));
        a.plan().missing().forEach((k, n) -> { if (n > 0) rows.add(Row.of(k, t("faltam ", "") + SkyTime.number(n) + t("", " left"))); });
        if (!a.plan().paid() && Double.isNaN(h)) rows.add(Row.of(t("Ritmo", "Pace"), t("medindo", "measuring"), Colors.DIM));
        if (a.plan().short_() > 0) rows.add(Row.of("Tokens", t("faltam ", "") + a.plan().short_() + t("", " left"), Colors.DANGER));
        int tier = BOOK.get().seen.tier;
        if (tier > 0 && a.plan().tier() > tier) rows.add(Row.of(t("Falta o tier", "Needs tier"), "" + a.plan().tier(), Colors.DANGER));
        if (!a.next().isEmpty()) rows.add(Row.of(t("Próximo", "Next"), a.next()));
        return rows;
    }
}
