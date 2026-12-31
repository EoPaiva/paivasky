package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.core.FloorMoney;
import com.exemplo.paivapack.world.Dungeon;
import com.exemplo.paivapack.world.Texts;
import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.CroesusRun;
import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.DungeonChest;
import com.exemplo.paivapack.core.Fossil;
import com.exemplo.paivapack.core.Fossil.Tile;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Reroll;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.SlotMarks.Mark;
import com.exemplo.paivapack.inventory.SlotMarks.Source;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.Counters;
import com.exemplo.paivapack.world.Kuudra;
import com.exemplo.paivapack.world.RunCoach;
import com.exemplo.paivapack.world.SkyBlock;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Menus lidos para serem lembrados depois de fechados: visitantes, bingo e baús da dungeon. E a escavação de fósseis. */
public final class MenuNotes {
    /** @param top a posição na comunidade, ou vazio */
    private record Goal(String name, boolean community, String top) { }

    private static final int MOST_GOALS = 6;
    private static final Pattern PROGRESS = Pattern.compile("Fossil Excavation Progress: ([\\d.]+)%");
    private static final Pattern CHISELS = Pattern.compile("Chisel Charges Remaining: (\\d+)");
    private static final Pattern TOP = Pattern.compile("\\s*Top ([\\d.]+)%.*");

    private static final Map<Integer, Goal> goals = new LinkedHashMap<>();
    private static String fossil;
    /** O andar da corrida escolhida no Croesus, e se nenhum baú dela foi aberto ainda. */
    private static CroesusRun chosen;
    /** A Kismet Feather usada na corrida de agora, que o próximo baú paga. */
    private static double feather;
    static final Reroll REROLL = new Reroll();
    private static boolean first = true;

    /** O Croesus guarda até 60 corridas; daí em diante as mais antigas somem. */
    private static final int CROWDED = 55;
    private static int stored;

    private MenuNotes() { }

    /** O andar dos baús que estão na tela, ou nulo se não se sabe. */
    static String floor() { return SkyBlock.inDungeon() ? Dungeon.run().floor() : Kuudra.floor() != null ? Kuudra.floor() : chosen == null ? null : chosen.floor(); }

    public static void register() {
        Config c = PaivaPack.config();
        SlotMarks.add(title -> c.fossil && title.equals("Fossil Excavator") ? new Dig() : null);
        SlotMarks.add(title -> c.bingo && title.equals("Bingo Card") ? MenuNotes::card : null);
        SlotMarks.add(title -> c.dungeonRuns && DungeonChest.is(title) ? new Reward(title) : null);
        SlotMarks.add(title -> (c.dungeonRuns || c.rerollAdvice) && MenuHelp.CROESUS.matcher(title).matches() ? new Runs() : null);
        SkyBlock.onLeave(() -> {
            chosen = null;
            feather = 0;
            first = true;
        });
        SkyBlock.onRead(() -> {
            String kept = c.croesusFull ? SkyBlock.tab().value("Unclaimed chests") : null;
            int left = kept == null ? 0 : Digits.whole(kept);
            if (left >= CROWDED && left > stored) Alerts.show(t("Croesus quase cheio: ", "Croesus almost full: ") + left + t(" de 60", " of 60"), Colors.DANGER);
            if (kept != null) stored = left;
        });
    }

    private static boolean mine(Slot slot) { return slot.container instanceof Inventory; }

    // ---- fósseis

    private static final class Dig implements Source {
        private Tile[] before;
        private List<Mark> marks = List.of();

        @Override
        public List<Mark> look(List<Slot> slots) {
            Tile[] now = new Tile[Fossil.WIDTH * Fossil.HEIGHT];
            boolean any = false;
            for (int i = 0; i < now.length; i++) {
                ItemStack item = slots.get(i).getItem();
                now[i] = item.is(Items.STAINED_GLASS_PANE.white()) ? Tile.BONE : item.is(Items.STAINED_GLASS_PANE.brown()) ? Tile.UNKNOWN : Tile.EMPTY;
                any |= now[i] == Tile.UNKNOWN;
            }
            if (Arrays.equals(now, before)) return marks;
            before = now;
            fossil = null;
            marks = List.of();
            if (!any) return marks;
            double percent = -1;
            int chisels = -1;
            for (int i = 0; i < now.length; i++) {
                if (now[i] == Tile.EMPTY || percent > 0 && chisels >= 0) continue;
                for (String line : SkyBlockItem.lore(slots.get(i).getItem())) {
                    Matcher p = PROGRESS.matcher(line);
                    Matcher left = CHISELS.matcher(line);
                    if (p.find()) percent = Digits.real(p.group(1));
                    if (left.find()) chisels = Digits.whole(left.group(1));
                }
            }
            Fossil.Guess guess = Fossil.solve(now, percent);
            if (guess.possible() == 0) return marks;
            fossil = guess.name();
            double best = Arrays.stream(guess.chance()).max().orElse(0);
            boolean hopeless = chisels >= 0 && guess.left() > chisels;
            List<Mark> all = new ArrayList<>();
            for (int i = 0; i < now.length; i++) {
                double chance = guess.chance()[i];
                if (chance == 0) continue;
                boolean top = chance == best;
                all.add(Mark.text(i, top ? Math.round(chance * 100) + "" : "", hopeless ? Colors.DANGER : top ? Colors.READY : Colors.MOON, top ? 1 : chance * 0.8));
            }
            return marks = all;
        }
    }

    /** O fóssil que está sendo cavado, quando só pode ser um. */
    public static String fossil() { return fossil; }

    /** O valor de um item pelo nome escrito, com encantamentos, shards e essências; zero se não se sabe. */
    public static double named(String name) {
        Prices now = Market.prices();
        String id = ItemDrawer.id(name);
        double known = id == null ? 0 : worth(id);
        if (known > 0 || now == null) return known;
        String text = name.replaceAll("^[^\\p{ASCII}]+ ?", "");
        return com.exemplo.paivapack.core.PriceKey.own(DungeonChest.key(text, now), id, now) ? DungeonChest.worth(text, now) : 0;
    }

    /** O que uma unidade vale: o maior entre o mercado e o NPC. */
    public static double worth(String id) {
        Prices now = Market.prices();
        return Math.max(now == null ? 0 : now.of(id), Market.npc(id));
    }

    // ---- bingo

    private static List<Mark> card(List<Slot> slots) {
        List<Mark> marks = new ArrayList<>();
        for (Slot s : slots) {
            if (mine(s) || !s.hasItem()) continue;
            List<String> lore = SkyBlockItem.lore(s.getItem());
            boolean community = lore.stream().anyMatch(l -> l.endsWith("Community Goal"));
            if (!community && lore.stream().noneMatch(l -> l.endsWith("Personal Goal"))) continue;
            if (lore.stream().anyMatch(l -> l.contains("GOAL REACHED"))) {
                goals.remove(s.index);
                marks.add(Mark.of(s.index, Colors.READY, 0.8));
                continue;
            }
            String top = lore.stream().map(TOP::matcher).filter(Matcher::matches).map(m -> m.group(1)).findFirst().orElse("");
            goals.put(s.index, new Goal(Texts.plain(s.getItem().getHoverName()).strip(), community, top));
        }
        return marks;
    }

    public static List<Row> bingoRows() {
        if (goals.isEmpty() || SkyBlock.board().stream().noneMatch(l -> l.contains("Bingo") || l.contains("Ⓑ"))) return List.of();
        List<Row> rows = new ArrayList<>();
        goals.values().stream().filter(g -> !g.community).limit(MOST_GOALS).forEach(g -> rows.add(Row.text(g.name)));
        goals.values().stream().filter(g -> g.community && !g.top.isEmpty()).limit(MOST_GOALS).forEach(g -> rows.add(Row.of(g.name, "Top " + g.top + "%")));
        return rows;
    }

    // ---- baús da dungeon

    /** As corridas guardadas no Croesus: a clicada diz de que andar são os baús. */
    private static final class Runs implements Source {
        private List<Slot> slots = List.of();

        @Override
        public List<Mark> look(List<Slot> now) {
            slots = now;
            return List.of();
        }

        @Override
        public void clicked(int slot) {
            if (slot < 0 || slot >= slots.size()) return;
            Croesus.chosen(slot);
            ItemStack item = slots.get(slot).getItem();
            List<String> lore = SkyBlockItem.lore(item);
            chosen = CroesusRun.read(Texts.plain(item.getHoverName()).strip(), lore, System.currentTimeMillis());
            first = FloorMoney.unopened(lore);
            feather = 0;
        }
    }

    private static final class Reward implements Source {
        private final String title;
        private List<Slot> slots = List.of();
        private boolean opened;
        private boolean rerolled;

        private Reward(String title) { this.title = title; }

        @Override
        public List<Mark> look(List<Slot> now) {
            slots = now;
            return List.of();
        }

        @Override
        public void clicked(int slot) {
            if (opened || slot < 0 || slot >= slots.size()) return;
            String button = Texts.plain(slots.get(slot).getItem().getHoverName()).strip();
            Prices now = Market.prices();
            if (button.equals("Reroll Chest") && !rerolled && now != null && SkyBlockItem.lore(slots.get(slot).getItem()).stream().noneMatch(l -> l.contains("already rerolled"))) {
                rerolled = true;
                Croesus.rolling(title);
                feather = Math.max(0, now.buy("KISMET_FEATHER"));
            }
            if (!button.equals("Open Reward Chest")) return;
            opened = true;
            DungeonChest.Chest chest = ChestValue.opened(title, slots);
            double profit = chest.profit();
            Counters.chest(profit);
            if (PaivaPack.config().dropReelChests) ChestValue.celebrate(chest);
            String from = floor();
            if (from == null || from.isEmpty() || now == null) return;
            RunCoach.loot(PaivaPack.config().runLoot, (loot, mine) -> Croesus.buying(title, slots, loot, mine), SkyBlock.inDungeon() || Kuudra.floor() != null ? null : chosen, from, chest, feather);
            feather = 0;
            FloorMoney.add(Notes.book(), from, profit, first);
            first = false;
        }
    }
}
