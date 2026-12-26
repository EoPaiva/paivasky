package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.core.FloorMoney;
import com.exemplo.paivapack.world.Dungeon;
import com.exemplo.paivapack.world.Texts;
import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.CroesusRun;
import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.DungeonChest;
import com.exemplo.paivapack.core.FarmText;
import com.exemplo.paivapack.core.Fossil;
import com.exemplo.paivapack.core.Fossil.Tile;
import com.exemplo.paivapack.core.Orders;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Reroll;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.hud.SignHelp;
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
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Menus lidos para serem lembrados depois de fechados: visitantes, bingo e baús da dungeon. E a escavação de fósseis. */
public final class MenuNotes {
    /** @param top a posição na comunidade, ou vazio */
    private record Goal(String name, boolean community, String top) { }

    private static final int ACCEPT = 29;
    private static final int VISITOR = 13;
    private static final int MOST_GOALS = 6;
    private static final Pattern PROGRESS = Pattern.compile("Fossil Excavation Progress: ([\\d.]+)%");
    private static final Pattern CHISELS = Pattern.compile("Chisel Charges Remaining: (\\d+)");
    private static final Pattern TOP = Pattern.compile("\\s*Top ([\\d.]+)%.*");
    private static final Pattern ACCEPTED = Pattern.compile("OFFER ACCEPTED with (.+) \\(.+\\).*");
    /** Nomes que não viram código só trocando os espaços. */
    private static final Map<String, String> CODES = Map.of("Carrot", "CARROT_ITEM", "Potato", "POTATO_ITEM", "Cocoa Beans", "INK_SACK:3",
            "Nether Wart", "NETHER_STALK", "Sunflower", "DOUBLE_PLANT", "Enchanted Sunflower", "ENCHANTED_SUNFLOWER", "Melon Slice", "MELON",
            "Enchanted Melon Slice", "ENCHANTED_MELON", "Enchanted Cookie", "ENCHANTED_COOKIE", "Enchanted Cocoa Beans", "ENCHANTED_COCOA");

    private static final Map<String, Map<String, Integer>> visitors = new LinkedHashMap<>();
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
        SlotMarks.add(title -> (c.visitors || c.visitorList) && SkyBlock.active() && SkyBlock.area().equals("Garden") ? MenuNotes::visitor : null);
        SlotMarks.add(title -> c.bingo && title.equals("Bingo Card") ? MenuNotes::card : null);
        SlotMarks.add(title -> c.dungeonRuns && DungeonChest.is(title) ? new Reward(title) : null);
        SlotMarks.add(title -> (c.dungeonRuns || c.rerollAdvice) && MenuHelp.CROESUS.matcher(title).matches() ? new Runs() : null);
        SkyBlock.onLeave(() -> {
            visitors.clear();
            chosen = null;
            feather = 0;
            first = true;
        });
        SkyBlock.onRead(() -> {
            List<String> here = SkyBlock.tab().section("Visitors");
            String kept = c.croesusFull ? SkyBlock.tab().value("Unclaimed chests") : null;
            int left = kept == null ? 0 : Digits.whole(kept);
            if (left >= CROWDED && left > stored) Alerts.show(t("Croesus quase cheio: ", "Croesus almost full: ") + left + t(" de 60", " of 60"), Colors.DANGER);
            if (kept != null) stored = left;
            if (!here.isEmpty()) visitors.keySet().removeIf(name -> here.stream().noneMatch(l -> l.contains(name)));
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || visitors.isEmpty()) return;
            Matcher m = ACCEPTED.matcher(Texts.plain(message).strip());
            if (m.matches()) visitors.remove(m.group(1));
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

    // ---- visitantes

    private static List<Mark> visitor(List<Slot> slots) {
        if (slots.size() <= ACCEPT || !Texts.plain(slots.get(ACCEPT).getItem().getHoverName()).equals("Accept Offer")) return List.of();
        String name = Texts.plain(slots.get(VISITOR).getItem().getHoverName()).strip();
        if (visitors.containsKey(name)) return List.of();
        Map<String, Integer> needs = FarmText.needs(SkyBlockItem.lore(slots.get(ACCEPT).getItem()));
        if (needs.isEmpty()) return List.of();
        visitors.put(name, needs);
        Market.prices();
        // Com a lista ao lado do menu, as linhas no chat só repetiriam o que já está à vista
        if (!PaivaPack.config().visitorList) needs.forEach((item, count) -> {
            if (count > have(item)) Offer.line(name + t(" quer ", " wants ") + count + " " + item + ". ", t("[Abrir no bazar]", "[Open in bazaar]"), "bz " + item);
        });
        return List.of();
    }

    public static List<Row> visitorRows() {
        List<Row> rows = new ArrayList<>();
        double cost = 0;
        for (Orders.Want w : Orders.of(visitors)) {
            int have = have(w.item());
            rows.add(Row.of(w.item(), Math.min(have, w.count()) + "/" + w.count(), w.left(have) == 0 ? Colors.READY : Colors.WHITE));
            cost += w.left(have) * worth(code(w.item()));
        }
        if (cost > 0) rows.add(Row.of(t("Falta comprar", "Left to buy"), SkyTime.number(cost)));
        return rows;
    }

    private static String code(String name) {
        String known = CODES.get(name);
        if (known == null) known = ItemDrawer.id(name);
        return known != null ? known : name.toUpperCase(java.util.Locale.ROOT).replace(' ', '_');
    }

    /** A lista de compras ao lado do inventário, do visitante e do Bazar; nula quando não há o que comprar ou o menu é outro. */
    static Board orders(AbstractContainerScreen<?> menu, String title) {
        if (visitors.isEmpty() || !SkyBlock.area().equals("Garden")) return null;
        List<Slot> slots = menu.getMenu().slots;
        boolean asking = slots.size() > ACCEPT && !(menu instanceof InventoryScreen) && Texts.plain(slots.get(ACCEPT).getItem().getHoverName()).equals("Accept Offer");
        if (!(menu instanceof InventoryScreen) && !asking && !Orders.shop(title)) return null;
        Prices now = Market.prices();
        List<Board.Line> lines = new ArrayList<>();
        double cost = 0;
        for (Orders.Want w : Orders.of(visitors)) {
            String id = code(w.item());
            int have = have(w.item());
            int left = w.left(have);
            double each = worth(id);
            cost += left * each;
            List<Row> more = new ArrayList<>();
            w.by().forEach((who, count) -> more.add(Row.of(who, SkyTime.number(count))));
            if (each > 0) more.add(Row.of(t("Cada um", "Each"), SkyTime.number(each)));
            String sub = left == 0 ? t("já está com você", "you have it") : t("tem ", "have ") + have + t(" de ", " of ") + String.format("%,d", w.count()) + (each > 0 ? ", " + SkyTime.number(left * each) : "");
            String buy = Orders.buy(w.item(), now != null && !now.bazaar(id) && now.buy(id) > 0);
            boolean drawn = ItemDrawer.catalog() != null && ItemDrawer.catalog().get(id) != null;
            lines.add(new Board.Line(drawn ? ItemDrawer.of(id) : new ItemStack(Items.PAPER), w.item(), left == 0 ? Colors.DIM : Colors.WHITE, sub, left == 0 ? t("pronto", "done") : String.format("%,d", left),
                    left == 0 ? Colors.READY : Colors.WHITE, more, buy, left == 0 ? null : "gfs " + id + " " + left, () -> {
                SignHelp.missing(left, t("para os visitantes: ", "for visitors: ") + w.item());
                KeyCommands.send(buy);
            }));
        }
        int count = visitors.size();
        String note = count + (count == 1 ? t(" visitante", " visitor") : t(" visitantes", " visitors")) + (cost > 0 ? t(", falta ", ", left to buy ") + SkyTime.number(cost) : "");
        return new Board(t("Compras", "Shopping list"), note, null, lines);
    }

    static int have(String name) {
        int count = 0;
        for (ItemStack item : Minecraft.getInstance().player.getInventory().getNonEquipmentItems()) {
            if (Texts.plain(item.getHoverName()).strip().equals(name)) count += item.getCount();
        }
        return count;
    }

    /** O que uma unidade vale: o maior entre o mercado e o NPC. */
    /** O valor de um item pelo nome escrito, com encantamentos, shards e essências; zero se não se sabe. */
    public static double named(String name) {
        Prices now = Market.prices();
        String id = ItemDrawer.id(name);
        double known = id == null ? 0 : worth(id);
        return known > 0 || now == null ? known : DungeonChest.worth(name.replaceAll("^[^\\p{ASCII}]+ ?", ""), now);
    }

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
            if (PaivaPack.config().runLoot) RunCoach.loot(SkyBlock.inDungeon() || Kuudra.floor() != null ? null : chosen, from, chest, feather);
            feather = 0;
            FloorMoney.add(Notes.book(), from, profit, first);
            first = false;
        }
    }
}
