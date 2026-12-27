package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Compost;
import com.exemplo.paivapack.core.Compost.Machine;
import com.exemplo.paivapack.core.Compost.Pick;
import com.exemplo.paivapack.core.Compost.Up;
import com.exemplo.paivapack.core.CompostPlan;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.GardenBook;
import com.exemplo.paivapack.core.Later;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Visits;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.hud.SignHelp;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.Garden;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** O Composter do Garden: lê a máquina no menu e no Tab, e diz o que pôr nela. Quem abastece é sempre o jogador. */
public final class Composters {
    static final String MENU = "Composter";
    private static final String UPGRADES = "Composter Upgrades";
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
    /** O Tab arredonda: diferença menor que isto não é notícia. */
    private static final double ROUND = 150;

    /** Do que o plano depende. */
    private record Key(int book, long minute, Object prices, Map<String, Long> stock, boolean alone, long asked) { }

    private static final Later<CompostPlan> later = new Later<>();
    private static Key key;
    private static long keyed;

    private Composters() { }

    public static void register() {
        Config c = PaivaPack.config();
        SlotMarks.add(title -> !c.composterPlan || !SkyBlock.active() ? null : title.equals(MENU) ? slots -> {
            menu(slots);
            return List.of();
        } : title.equals(UPGRADES) ? slots -> {
            upgrades(slots);
            return List.of();
        } : null);
        SkyBlock.onRead(() -> { if (c.composterPlan && SkyBlock.active() && SkyBlock.area().equals("Garden")) tab(SkyBlock.tab().section("Composter")); });
        com.exemplo.paivapack.Profile.onChange(p -> {
            later.forget();
            key = null;
        });
    }

    // ---- ler a máquina

    private static Machine known() {
        Machine m = Garden.BOOK.get().machine;
        return m == null ? new Machine(0, 0, 0, 0, 0, 0, 0, 0, System.currentTimeMillis()) : m;
    }

    private static void menu(List<Slot> slots) {
        double[] matter = null;
        double[] fuel = null;
        int ready = -1;
        for (Slot s : slots) {
            if (s.container instanceof Inventory || !s.hasItem()) continue;
            String name = Texts.plain(s.getItem().getHoverName()).strip();
            List<String> lore = SkyBlockItem.lore(s.getItem());
            if (name.startsWith("Organic Matter") && matter == null) matter = Compost.meter(lore);
            else if (name.startsWith("Fuel") && fuel == null) fuel = Compost.meter(lore);
            if (ready < 0) ready = Compost.ready(lore);
        }
        if (matter == null || fuel == null) return;
        Machine was = known().at(System.currentTimeMillis());
        int cap = level(matter[1], 40_000);
        int tank = level(fuel[1], 100_000);
        Machine now = new Machine(was.speed(), was.multi(), tank, cap, was.saving(), matter[0], fuel[0], was.left(), System.currentTimeMillis());
        GardenBook b = Garden.BOOK.get();
        int waiting = ready;
        if (b.machine != null && same(b.machine, now, 1) && b.ready == ready) return;
        Garden.BOOK.change(book -> {
            book.machine = now;
            book.ready = waiting;
        });
    }

    private static int level(double most, double first) { return Math.clamp(Math.round((most - first) / 30_000), 0, Compost.TOP); }

    /** O mesmo que já se sabia, contando o que a máquina gastou desde então. */
    private static boolean same(Machine old, Machine now, double slack) {
        Machine then = old.at(now.seen());
        return old.speed() == now.speed() && old.multi() == now.multi() && old.fuelCap() == now.fuelCap() && old.matterCap() == now.matterCap() && old.saving() == now.saving()
                && Math.abs(then.matter() - now.matter()) <= slack && Math.abs(then.fuel() - now.fuel()) <= slack && Math.abs(then.left() - now.left()) < 5000;
    }

    private static void upgrades(List<Slot> slots) {
        Map<Up, Compost.Step> steps = new java.util.LinkedHashMap<>();
        Map<Up, Integer> levels = new HashMap<>();
        for (Slot s : slots) {
            if (s.container instanceof Inventory || !s.hasItem()) continue;
            var up = Compost.up(Texts.plain(s.getItem().getHoverName()).strip());
            if (up == null || levels.put(up.getKey(), up.getValue()) != null) continue;
            Compost.Step step = Compost.step(up.getValue(), SkyBlockItem.lore(s.getItem()));
            if (step != null) steps.put(up.getKey(), step);
        }
        if (levels.size() < Up.values().length) return; // o menu ainda está chegando
        Machine was = known();
        if (Garden.BOOK.get().levels && levels.entrySet().stream().allMatch(e -> was.level(e.getKey()) == e.getValue()) && Garden.BOOK.get().steps.keySet().equals(steps.keySet())) return;
        Machine now = was.at(System.currentTimeMillis());
        Garden.BOOK.change(b -> {
            b.machine = new Machine(levels.get(Up.SPEED), levels.get(Up.MULTI), levels.get(Up.FUEL_CAP), levels.get(Up.MATTER_CAP), levels.get(Up.SAVING), now.matter(), now.fuel(), now.left(), now.seen());
            b.steps = steps;
            b.levels = true;
        });
    }

    private static void tab(List<String> lines) {
        double matter = -1;
        double fuel = -1;
        long left = 0;
        int ready = -1;
        for (String line : lines) {
            String text = line.strip();
            if (text.startsWith("Organic Matter: ")) matter = Digits.amount(text.substring(16));
            else if (text.startsWith("Fuel: ")) fuel = Digits.amount(text.substring(6));
            else if (text.startsWith("Time Left: ")) left = Compost.time(text.substring(11));
            else if (text.startsWith("Stored Compost: ")) ready = Digits.whole(text.substring(16));
        }
        if (matter < 0 || fuel < 0) return;
        long now = System.currentTimeMillis();
        Machine was = known();
        Machine then = was.at(now);
        // O número exato do menu continua valendo enquanto o arredondado do Tab não o desmente
        double exactMatter = Math.abs(then.matter() - matter) <= ROUND + matter * 0.002 ? then.matter() : matter;
        double exactFuel = Math.abs(then.fuel() - fuel) <= ROUND + fuel * 0.002 ? then.fuel() : fuel;
        Machine next = new Machine(was.speed(), was.multi(), was.fuelCap(), was.matterCap(), was.saving(), exactMatter, exactFuel, left, now);
        int waiting = ready;
        GardenBook b = Garden.BOOK.get();
        if (b.machine != null && same(b.machine, next, 1) && (ready < 0 || b.ready == ready)) return;
        Garden.BOOK.change(book -> {
            book.machine = next;
            if (waiting >= 0) book.ready = waiting;
        });
    }

    // ---- o plano

    /** Quanto o jogador vai ficar fora, em ms. */
    public static long asked() {
        long ms = CompostPlan.span(Garden.BOOK.get().away, LocalTime.now());
        return ms > 0 ? ms : 8 * 3_600_000L;
    }

    /** O último plano pronto, feito fora do desenho; nulo até a primeira conta ou sem ter visto a máquina. */
    public static CompostPlan plan() {
        GardenBook b = Garden.BOOK.get();
        if (b.machine == null) return null;
        long now = System.currentTimeMillis();
        if (key == null || now - keyed > 1000 || key.book != Garden.BOOK.changes()) {
            keyed = now;
            Map<String, Long> stock = new HashMap<>();
            Map<String, Long> have = Stash.all();
            Map<String, Long> asked = b.visitorsFirst ? Visitors.reserved() : Map.of();
            for (String kind : List.of(Compost.MATTER, Compost.FUEL)) for (String id : Compost.gives(kind).keySet()) {
                long free = Visits.free(have.getOrDefault(id, 0L), asked.getOrDefault(id, 0L));
                if (free > 0) stock.put(id, free);
            }
            key = new Key(Garden.BOOK.changes(), now / 60_000, Market.prices(), stock, Trade.alone(), asked() / 60_000);
        }
        Machine m = b.machine.at(now);
        long asked = asked();
        boolean fill = b.fill;
        boolean mine = b.mine;
        Map<Up, Compost.Step> steps = Map.copyOf(b.steps);
        Key k = key;
        Visits.Rates rates = Trade.at(Market.prices(), k.alone);
        return later.ask(k, () -> CompostPlan.of(m, asked, fill, k.stock, rates, mine, new java.util.TreeMap<>(steps), Visitors::code));
    }

    /** O plano na tela já é o do último ajuste. */
    public static boolean fresh() { return later.fresh(); }

    /** Os itens do plano que já são do jogador ficam separados: a lista dos visitantes não conta com eles. */
    public static void keep(CompostPlan plan) {
        Garden.BOOK.change(b -> {
            b.kept.clear();
            plan.picks().forEach((id, p) -> { if (p.own() > 0) b.kept.put(id, p.own()); });
        });
    }

    public static String until(long ms) {
        long end = System.currentTimeMillis() + ms;
        return Instant.ofEpochMilli(end).atZone(ZoneId.systemDefault()).format(CLOCK);
    }

    public static String kind(String kind) { return kind.equals(Compost.FUEL) ? t("combustível", "fuel") : t("matéria orgânica", "organic matter"); }

    // ---- ao lado do menu

    static Board board() {
        CompostPlan plan = plan();
        if (plan == null) return null;
        List<Board.Line> lines = new ArrayList<>();
        plan.picks().forEach((id, p) -> lines.add(line(id, p)));
        if (lines.isEmpty()) lines.add(Board.Line.plain(t("Nada a pôr", "Nothing to add"), t("já dura", "lasts already"), Colors.READY));
        lines.add(Board.Line.plain(t("Depois disso dura até ", "Then it lasts until ").strip(), until(plan.after().lasts()), plan.falls() ? Colors.DANGER : Colors.READY));
        lines.add(Board.Line.plain(t("Acaba primeiro", "Runs out first"), kind(plan.after().limit()), Colors.WHITE));
        lines.add(Board.Line.plain(t("Sai em média", "Average output"), SkyTime.number(plan.yield().mean()) + " Compost", Colors.WHITE));
        if (plan.paid() > 0) lines.add(Board.Line.plain(t("Falta comprar", "Left to buy"), SkyTime.number(plan.paid()), Colors.WHITE));
        if (!Double.isNaN(plan.yield().margin())) lines.add(Board.Line.plain(t("Margem", "Margin"), SkyTime.number(plan.yield().margin()), plan.yield().margin() >= 0 ? Colors.READY : Colors.DANGER));
        GardenBook b = Garden.BOOK.get();
        String note = (b.fill ? t("Encher", "Fill up") : t("Até eu voltar: ", "Until I'm back: ") + b.away) + (b.levels ? "" : t(", abra Composter Upgrades", ", open Composter Upgrades"));
        return new Board("Composter", note, () -> Garden.BOOK.change(book -> book.fill = !book.fill), lines);
    }

    private static Board.Line line(String id, Pick p) {
        String name = ItemDrawer.name(id);
        long shop = p.n() - p.own();
        String sub = (p.own() > 0 ? t("seus: ", "yours: ") + SkyTime.number(p.own()) : "") + (p.own() > 0 && shop > 0 ? ", " : "")
                + (shop > 0 ? t("comprar ", "buy ") + SkyTime.number(shop) + (p.paid() > 0 ? t(" por ", " for ") + SkyTime.number(p.paid()) : "") : "");
        String sacks = p.own() > 0 && Stash.inSacks(id) > 0 ? "gfs " + id + " " + Math.min(p.own(), Stash.inSacks(id)) : null;
        String buy = "bz " + name;
        return new Board.Line(ItemDrawer.of(id), name, Colors.WHITE, sub, Words.whole(p.n()), Colors.WHITE, List.of(), shop > 0 ? buy : sacks, sacks, () -> {
            if (shop > 0) SignHelp.missing((int) shop, t("para o Composter: ", "for the Composter: ") + name);
            if (shop > 0) KeyCommands.send(buy);
            else if (sacks != null) KeyCommands.send(sacks);
        });
    }
}
