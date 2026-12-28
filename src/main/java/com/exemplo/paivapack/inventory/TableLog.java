package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Superpairs;
import com.exemplo.paivapack.core.Superpairs.Book;
import com.exemplo.paivapack.core.Superpairs.End;
import com.exemplo.paivapack.core.Superpairs.Report;
import com.exemplo.paivapack.core.Superpairs.Rules;
import com.exemplo.paivapack.core.Superpairs.Streak;
import com.exemplo.paivapack.core.Superpairs.View;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.Activity;
import com.exemplo.paivapack.world.Highlights;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import com.exemplo.paivapack.world.Vault;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** A Experimentation Table vista pelo mod: só lê os itens que o servidor mandou, nunca os que o próprio mod desenha por cima. */
public final class TableLog {
    public static final Vault<Book> BOOK = new Vault<>("mesa", Book.class, Book::new);
    public static final Rules RULES = rules();
    private static final String MENU = "Experimentation Table";
    private static final int FIRST = 9;
    private static final int LAST = 44;

    private static Superpairs table = new Superpairs(RULES);
    private static Report report;
    private static int made = -1;

    private TableLog() { }

    private static Rules rules() {
        try (var in = TableLog.class.getResourceAsStream("/assets/paivapack/dados/superpairs.txt")) {
            return Rules.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** O drop no centro e o canal RNG também precisam saber o que a mesa deu. */
    private static boolean on() {
        Config c = PaivaPack.config();
        return (c.dryStreak || c.dropShow || c.rngPost) && SkyBlock.active();
    }

    public static void register() {
        SlotMarks.add(title -> {
            if (!on()) return null;
            String stake = Superpairs.board(title);
            if (stake != null) return new Cards(stake);
            if (title.startsWith("Chronomatron (") || title.startsWith("Ultrasequencer (")) {
                Superpairs s = table;
                BOOK.change(s::other);
                return null;
            }
            if (title.equalsIgnoreCase("Experiment Over") || title.equals("Superpairs Rewards")) return slots -> {
                over(slots);
                return List.of();
            };
            return title.equals(MENU) ? slots -> {
                meter(slots);
                return List.of();
            } : null;
        });
        com.exemplo.paivapack.Profile.onChange(p -> {
            table = new Superpairs(RULES);
            made = -1;
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !on()) return;
            String text = Texts.plain(message).strip();
            if (!text.startsWith("+") && !text.startsWith("You claimed the ")) return;
            Superpairs s = table;
            long now = System.currentTimeMillis();
            settle(() -> BOOK.change(b -> s.chat(b, text, now)));
        });
    }

    /** O ganho que a barra de ação mostrou. */
    public static void bar(String skill, double gained, long now) {
        if (!on() || !"Enchanting".equals(skill)) return;
        Superpairs s = table;
        BOOK.change(b -> s.bar(b, skill, gained, now));
    }

    /** Muda o livro e, se um raro foi recebido agora, conta quanto tempo fazia. */
    private static void settle(Runnable job) {
        int before = BOOK.ready() ? report().ends().size() : -1;
        Superpairs.Round was = last();
        Set<String> had = was == null ? Set.of() : Set.copyOf(was.got);
        job.run();
        if (before < 0 || !BOOK.ready()) return;
        List<End> ends = report().ends();
        Superpairs.Round now = last();
        if (now != null) for (String name : now.got) {
            if (RULES.other().contains(name) || now == was && had.contains(name)) continue;
            int misses = ends.stream().filter(e -> e.round() == now).mapToInt(End::misses).findFirst().orElse(0);
            Activity.prize(name, misses + 1, now.stake);
        }
        if (ends.size() <= before || !PaivaPack.config().dryStreak) return;
        End e = ends.getLast();
        String item = e.round().got.stream().filter(n -> !RULES.other().contains(n)).findFirst().orElse("");
        Offer.say(item + (e.misses() == 0 ? t(": saiu logo na primeira rodada.", ": it came on the very first round.")
                : t(": saiu na ", ": it came on round ") + (e.misses() + 1) + t("ª rodada, depois de ", ", after ") + SkyTime.number(e.xp()) + t(" de XP sem nenhum.", " XP without one.")), Colors.READY);
        Highlights.table(item, e.round().start, e.misses(), e.sure());
    }

    private static Superpairs.Round last() {
        List<Superpairs.Round> all = BOOK.get().rounds;
        return all.isEmpty() ? null : all.getLast();
    }

    /** As cartas de uma rodada. A descrição só é lida quando a carta muda. */
    private static final class Cards implements SlotMarks.Source {
        private final String stake;
        private final Map<Integer, ItemStack> read = new HashMap<>();
        private final Map<Integer, String> faces = new HashMap<>();
        private final Set<String> rare = new HashSet<>();
        private boolean told;

        Cards(String stake) { this.stake = stake; }

        @Override
        public List<SlotMarks.Mark> look(List<Slot> slots) {
            boolean news = false;
            boolean ready = false;
            for (Slot s : slots) {
                if (s.container instanceof Inventory || !s.hasItem()) continue;
                ready = true;
                if (s.index < FIRST || s.index > LAST || read.get(s.index) == s.getItem()) continue;
                read.put(s.index, s.getItem());
                news |= card(s.index, s.getItem());
            }
            if (!ready || told && !news) return List.of();
            told = true;
            Superpairs t = table;
            Map<Integer, String> all = Map.copyOf(faces);
            Set<String> found = Set.copyOf(rare);
            long now = System.currentTimeMillis();
            BOOK.change(b -> t.board(b, stake, all, found, now));
            return List.of();
        }

        private boolean card(int slot, ItemStack item) {
            String name = Texts.plain(item.getHoverName()).strip();
            if (name.isEmpty() || name.equals("?") || name.contains("button")) return false;
            List<String> lore = SkyBlockItem.lore(item).stream().map(String::strip).toList();
            boolean shout = !lore.isEmpty() && lore.getFirst().contains("ULTRA-RARE");
            String face = name.equals("Enchanted Book") && lore.size() > 2 ? lore.get(2) : name;
            String known = RULES.name(face, SkyBlockItem.id(item));
            if (known != null || shout) rare.add(known != null ? known : face);
            return !face.equals(faces.put(slot, face));
        }
    }

    private static void over(List<Slot> slots) {
        for (Slot s : slots) {
            if (s.container instanceof Inventory || !Texts.plain(s.getItem().getHoverName()).strip().equals("Superpairs")) continue;
            List<String> lore = SkyBlockItem.lore(s.getItem());
            Superpairs t = table;
            long now = System.currentTimeMillis();
            Book b = BOOK.get();
            if (BOOK.ready() && !b.rounds.isEmpty() && b.rounds.getLast().done && b.rounds.getLast().page == lore.hashCode()) return; // já lido
            settle(() -> BOOK.change(book -> t.result(book, lore, now)));
            return;
        }
    }

    private static void meter(List<Slot> slots) {
        for (Slot s : slots) {
            if (s.container instanceof Inventory || !Texts.plain(s.getItem().getHoverName()).contains("RNG Meter")) continue;
            List<String> lore = SkyBlockItem.lore(s.getItem());
            long now = System.currentTimeMillis();
            Book probe = new Book();
            if (!Superpairs.meter(probe, lore, now)) return;
            Book b = BOOK.get();
            if (!probe.pick.equals(b.pick) || probe.stored != b.stored || probe.needed != b.needed) BOOK.change(book -> Superpairs.meter(book, lore, now));
            return;
        }
    }

    public static Report report() {
        if (report == null || made != BOOK.changes()) {
            made = BOOK.changes();
            report = report(View.ALL);
        }
        return report;
    }

    public static Report report(View v) { return table.report(BOOK.get(), v); }

    public static void reset() {
        long now = System.currentTimeMillis();
        BOOK.change(b -> b.resets.add(now));
    }

    /** "XP de 7 de 9 rodadas", ou vazio quando todas foram lidas. */
    public static String cover(int known, int all) { return known >= all ? "" : t("XP de ", "XP of ") + known + t(" de ", " of ") + all + t(" rodadas", " rounds"); }

    // ---- ao lado do menu

    static boolean is(String title) { return title.equals(MENU) || title.equalsIgnoreCase("Experiment Over") || title.equals("Superpairs Rewards"); }

    static Board board() {
        if (!BOOK.ready()) return null;
        Report r = report();
        Streak n = r.now();
        List<Board.Line> lines = new ArrayList<>();
        lines.add(Board.Line.plain(t("Rodadas sem obter", "Rounds without getting one"), "" + n.misses(), Colors.WHITE));
        lines.add(Board.Line.plain(t("XP nelas", "XP in them"), n.known() == 0 && n.misses() > 0 ? "?" : SkyTime.number(n.xp()), Colors.WHITE));
        lines.add(Board.Line.plain(t("Sem ver nenhum", "Without seeing one"), "" + n.unseen(), Colors.WHITE));
        if (r.mostMisses() > 0) lines.add(Board.Line.plain(t("Maior seca", "Longest drought"), "" + r.mostMisses(), Colors.WHITE));
        if (r.got() != null) lines.add(Board.Line.plain(t("Último obtido", "Last obtained"), String.join(", ", r.got().got), Colors.READY));
        Book b = BOOK.get();
        if (b.needed > 0) lines.add(Board.Line.plain(b.pick, Math.min(100, Math.floor(b.stored / b.needed * 100)) + "%", b.stored >= b.needed ? Colors.READY : Colors.WHITE));
        String note = cover(n.known(), n.misses());
        return new Board(t("Seca de ultrarraros", "Ultra-rare drought"), note, null, lines);
    }
}
