package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.core.FloorMoney;
import com.exemplo.paivapack.core.KuudraKey;
import com.exemplo.paivapack.core.Catalog;
import com.exemplo.paivapack.core.Size;
import com.exemplo.paivapack.world.Texts;
import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import java.util.TreeMap;
import java.util.LinkedHashMap;
import java.util.Comparator;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Attributes;
import com.exemplo.paivapack.core.CroesusRun;
import com.exemplo.paivapack.core.DropNews;
import com.exemplo.paivapack.core.DungeonChest;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Reroll;
import com.exemplo.paivapack.core.Selling;
import com.exemplo.paivapack.core.Storage;
import com.exemplo.paivapack.mixin.ContainerScreenAccessor;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.hud.DropReel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Soma o preço de tudo o que está no baú aberto. */
public final class ChestValue {
    /** @param head o nome de um grupo de linhas, com um espaço antes dele
     *  @param part quanto da barra embaixo da linha está cheio; negativo sem barra
     *  @param big o número que responde a pergunta, grande */
    record Line(ItemStack icon, String name, String value, int color, boolean head, float part, boolean big) {
        Line(String name, String value, int color, boolean head) { this(ItemStack.EMPTY, name, value, color, head, -1, false); }

        Line(String name, String value, int color) { this(name, value, color, false); }

        Line(ItemStack icon, String name, String value, int color, double part) { this(icon, name, value, color, false, (float) Math.clamp(part, 0, 1), false); }

        static Line big(String name, String value, int color) { return new Line(ItemStack.EMPTY, name, value, color, false, -1, true); }
    }

    /** Quanto tempo o aviso da Kismet vale: o segundo clique dentro dele passa. */
    private static final long SURE = 5000;
    /** Um baú que já rende isto não se sorteia sem querer. */
    private static final double GOOD = 5_000_000;

    private static final Set<String> CHESTS = Set.of("Chest", "Large Chest", "Personal Vault");
    private static final Pattern MINION = Pattern.compile(".+ Minion [IVX]+");
    /** Os lugares do menu do minion que não são o que ele guardou: combustível, melhorias e skin. */
    private static final Set<Integer> MINION_PARTS = Set.of(10, 19, 28, 37, 46);
    private static final int LISTED = 8;
    private static final Pattern ORDERS = Pattern.compile("(?:Your|Co-op) Bazaar Orders");
    private static final String AUCTIONS = "Manage Auctions";
    private static AbstractContainerScreen<?> screen;
    private static List<Line> list = List.of();
    private static String text = "";
    private static final Ink ink = new Ink();
    /** A conta da Kismet, que também entra na lista. */
    private static List<Line> advice = List.of();
    private static double gain;
    private static double shownProfit;
    private static long warned;
    private static Slot hovered;
    /** Os baús vistos no fim da corrida de agora. */
    private static final Map<String, Double> seen = new LinkedHashMap<>();

    /** Os itens que estão mesmo no baú, pelo nome escrito: o desenho deles é o certo. */
    private static final Map<String, ItemStack> real = new HashMap<>();
    /** Um item de baú a partir disto merece a animação. */
    private static final double RARE = 5_000_000;
    private static Prices market;
    private static Prices kept;
    private static String keptAs = "";

    private ChestValue() { }

    /** Os preços do jeito que o jogador quer ver o lucro: sem as taxas, e vendendo na hora ou esperando. */
    static Prices kept() {
        Prices now = Market.prices();
        Config c = PaivaPack.config();
        String as = c.chestOrders + " " + c.chestFees;
        if (now == null) return null;
        if (now != market || !as.equals(keptAs)) {
            market = now;
            keptAs = as;
            kept = now.kept(c.chestOrders, c.chestFees);
        }
        return kept;
    }

    private static ItemStack icon(DungeonChest.Item i) {
        ItemStack here = real.get(i.name());
        return here != null ? here : icon(i.name(), i.key());
    }

    /** O desenho de um item que já saiu de um baú; vazio quando a lista de itens não o conhece. */
    public static ItemStack icon(String name, String key) {
        if (key == null) return ItemStack.EMPTY;
        if (key.startsWith("ENCHANTMENT_")) return new ItemStack(Items.ENCHANTED_BOOK);
        if (key.startsWith("PET-")) return PetPanel.find(name.replaceFirst("^\\[Lvl \\d+] ", ""));
        Catalog all = ItemDrawer.catalog();
        return all == null || all.get(key) == null ? ItemStack.EMPTY : ItemDrawer.of(key);
    }

    public static void register() {
        SkyBlock.onLeave(seen::clear);
        ScreenEvents.AFTER_INIT.register((mc, opened, width, height) -> {
            if (!(opened instanceof ContainerScreen chest) || !KeyCommands.onHypixel()) return;
            String title = Texts.plain(chest.getTitle());
            boolean reward = DungeonChest.is(title) && PaivaPack.config().dungeonChests;
            boolean runs = PaivaPack.config().dungeonChests && MenuHelp.CROESUS.matcher(title.strip()).matches();
            boolean many = !reward && PaivaPack.config().dungeonChests && MenuHelp.CHEST_LIST.matcher(title.strip()).matches();
            boolean selling = PaivaPack.config().sellingTotal && (ORDERS.matcher(title.strip()).matches() || title.strip().equals(AUCTIONS));
            if (!reward && !many && !runs && !selling && (!PaivaPack.config().chestValue || !CHESTS.contains(title) && Storage.page(title) == null && !MINION.matcher(title).matches() && !Storage.sack(title))) return;
            Market.prices(); // já vai buscando
            screen = chest;
            text = "";
            list = advice = List.of();
            warned = 0;
            hovered = null;
            real.clear();
            int[] ticks = {0};
            if (runs || many || reward) Croesus.open(title.strip());
            ScreenEvents.afterTick(opened).register(s -> {
                Slot over = many ? ((ContainerScreenAccessor) chest).paivapack$hovered() : null;
                boolean moved = over != null && over != hovered && DungeonChest.is(Texts.plain(over.getItem().getHoverName()));
                if (moved) hovered = over;
                if (Croesus.reads()) {
                    if (runs) Croesus.list(chest.getMenu().slots);
                    else if (many) Croesus.detail(title.strip(), chest.getMenu().slots);
                    else if (reward) Croesus.reward(title.strip(), chest.getMenu().slots);
                }
                if (runs) {
                    Slot now = ((ContainerScreenAccessor) chest).paivapack$hovered();
                    moved = now != hovered;
                    hovered = now;
                }
                if (Croesus.fresh() || moved || ticks[0]++ % 10 == 0) text = reward ? profitText(chest) : many ? choose(chest) : runs ? waiting(chest) : selling ? selling(chest) : total(chest);
            });
            ScreenEvents.remove(opened).register(s -> {
                if (screen != s) return; // outro baú já tomou o lugar
                screen = null;
                list = advice = List.of();
            });
        });
    }

    private static String total(ContainerScreen chest) {
        Prices now = Market.prices();
        if (now == null) return "";
        double sum = 0;
        boolean minion = MINION.matcher(Texts.plain(chest.getTitle())).matches();
        boolean sack = Storage.sack(Texts.plain(chest.getTitle()));
        boolean shards = Texts.plain(chest.getTitle()).endsWith("Hunting Box");
        Map<String, double[]> each = new HashMap<>();
        for (Slot slot : chest.getMenu().slots) {
            if (slot.container instanceof Inventory || !slot.hasItem() || minion && MINION_PARTS.contains(slot.index)) continue;
            long amount = sack ? Storage.stored(SkyBlockItem.lore(slot.getItem())) : slot.getItem().getCount();
            double worth = now.of(SkyBlockItem.priceKey(slot.getItem())) * amount;
            if (shards) {
                Attributes.Held held = Attributes.held(Texts.plain(slot.getItem().getHoverName()), SkyBlockItem.lore(slot.getItem()));
                amount = held == null ? 0 : held.owned();
                worth = held == null ? 0 : now.of(held.shard().id()) * amount;
            }
            sum += worth;
            if (worth <= 0 || !PaivaPack.config().valueList || minion && PaivaPack.config().minionProfit) continue; // o painel do minion fica nesse lugar
            double[] all = each.computeIfAbsent(Texts.plain(slot.getItem().getHoverName()).strip(), k -> new double[2]);
            all[0] += amount;
            all[1] += worth;
        }
        list = each.entrySet().stream().sorted((a, b) -> Double.compare(b.getValue()[1], a.getValue()[1])).limit(LISTED)
                .map(e -> new Line((e.getValue()[0] > 1 ? (long) e.getValue()[0] + " " : "") + e.getKey(), Prices.format(e.getValue()[1]), Colors.WHITE)).toList();
        return sum > 0 ? t("Vale ", "Worth ") + Prices.format(sum) : "";
    }

    /** Baú de fim de dungeon: o que ele vale menos o que custa abrir. */
    private static String profitText(ContainerScreen chest) {
        if (Market.prices() == null) return "";
        Config c = PaivaPack.config();
        String name = Texts.plain(chest.getTitle()).strip();
        DungeonChest.Chest now = open(name, chest.getMenu().slots);
        shownProfit = now.profit();
        if (SkyBlock.inDungeon()) seen.put(name.replace(" Chest", ""), shownProfit);
        advice = c.rerollAdvice || c.rerollGuard ? reroll(chest, shownProfit) : List.of();
        if (!c.rerollAdvice) advice = List.of();
        List<Line> lines = new ArrayList<>();
        if (c.chestItems) {
            lines.add(Line.big(name, MenuHelp.coins(shownProfit), tone(shownProfit)));
            items(lines, now);
            lines.removeLast(); // o que sobra já está grande em cima
        }
        if (!advice.isEmpty()) {
            Line first = advice.getFirst();
            lines.add(new Line(first.name, first.value, first.color, !lines.isEmpty()));
            lines.addAll(advice.subList(1, advice.size()));
        }
        list = lines;
        return t("Lucro ", "Profit ") + MenuHelp.coins(shownProfit);
    }

    private static int tone(double coins) { return coins > 0 ? Colors.READY : coins < 0 ? Colors.DANGER : Colors.WHITE; }

    /** O que há dentro, com a parte de cada um no total, o que custa e o que sobra. */
    static void items(List<Line> lines, DungeonChest.Chest of) {
        List<DungeonChest.Item> all = of.sorted();
        double value = Math.max(1, of.value());
        boolean head = !lines.isEmpty();
        for (DungeonChest.Item i : all.subList(0, Math.min(LISTED, all.size()))) {
            boolean known = i.worth() > 0;
            lines.add(new Line(icon(i), i.name(), known ? Prices.format(i.worth()) : t("sem preço", "no price"), known ? Colors.WHITE : Colors.DIM, head, (float) (i.worth() / value), false));
            head = false;
        }
        if (all.size() > LISTED) lines.add(new Line(t("Mais ", "") + (all.size() - LISTED) + t("", " more"), Prices.format(all.subList(LISTED, all.size()).stream().mapToDouble(DungeonChest.Item::worth).sum()), Colors.WHITE));
        if (of.cost() > 0) lines.add(new Line(of.key() ? t("Preço, com a chave", "Cost, with the key") : t("Preço", "Cost"), "-" + Prices.format(of.cost()), Colors.DANGER));
        lines.add(new Line(t("Sobra", "Left over"), MenuHelp.coins(of.profit()), of.profit() > 0 ? Colors.READY : Colors.DANGER));
    }

    /** A lista de baús de uma corrida no Croesus: qual abrir, e a conta do que está com o mouse em cima, ou do melhor. */
    private static String choose(ContainerScreen screen) {
        if (Market.prices() == null) return "";
        List<DungeonChest.Chest> all = new ArrayList<>();
        Map<String, ItemStack> heads = new HashMap<>();
        DungeonChest.Chest over = null;
        for (Slot slot : screen.getMenu().slots) {
            DungeonChest.Chest one = slot.container instanceof Inventory ? null : inside(slot.getItem());
            if (one == null || one.items().isEmpty()) continue;
            all.add(one);
            heads.put(one.name(), slot.getItem());
            if (hovered != null && slot.index == hovered.index) over = one;
        }
        if (all.isEmpty()) return "";
        all.sort(Comparator.comparingDouble(DungeonChest.Chest::profit).reversed());
        DungeonChest.Chest best = all.getFirst();
        List<Line> lines = new ArrayList<>();
        if (PaivaPack.config().chestItems) {
            boolean worth = best.profit() > 0;
            lines.add(worth ? Line.big(t("Abra o ", "Open ") + best.name(), MenuHelp.coins(best.profit()), Colors.READY) : new Line(t("Nenhum baú pago compensa", "No paid chest is worth it"), "", Colors.WHITE));
            double most = Math.max(1, all.stream().mapToDouble(k -> Math.abs(k.profit())).max().orElse(1));
            for (DungeonChest.Chest k : all) {
                lines.add(new Line(heads.get(k.name()), k.name().replace(" Chest", ""), MenuHelp.coins(k.profit()), k == best && worth ? Colors.READY : k.profit() < 0 ? Colors.DANGER : Colors.WHITE, Math.abs(k.profit()) / most));
            }
            double key = Market.prices().buy("DUNGEON_CHEST_KEY");
            if (all.size() > 1 && key > 0 && all.stream().noneMatch(DungeonChest.Chest::key) && all.get(1).profit() > key) {
                lines.add(new Line(t("Os 2 melhores + chave", "Best 2 + key"), MenuHelp.coins(best.profit() + all.get(1).profit() - key), Colors.MOON));
            }
            Line general = Croesus.on() ? Croesus.place() : null;
            if (general != null) lines.add(general);
            String floor = MenuNotes.floor();
            double usual = floor == null || floor.isEmpty() ? 0 : FloorMoney.each(Notes.book(), floor);
            if (usual != 0) lines.add(new Line(t("Sua média no ", "Your average on ") + floor, MenuHelp.coins(usual), Colors.DIM));
            DungeonChest.Chest shown = over == null ? best : over;
            lines.add(new Line(shown.name(), "", Colors.WHITE, true));
            int at = lines.size();
            items(lines, shown);
            Line first = lines.get(at);
            lines.set(at, new Line(first.icon, first.name, first.value, first.color, false, first.part, false)); // o nome do baú já separa
        }
        list = lines;
        return best.profit() > 0 ? t("Melhor ", "Best ") + MenuHelp.coins(best.profit()) : "";
    }

    /** As corridas do Croesus que ainda têm baú, e quanto elas devem render pela sua média em cada andar. */
    private static String waiting(ContainerScreen screen) {
        if (Croesus.on()) {
            List<Line> plan = Croesus.lines(hovered == null ? -1 : hovered.index);
            if (!plan.isEmpty()) {
                list = PaivaPack.config().chestItems ? plan : List.of();
                return Croesus.text();
            }
        }
        Map<String, Integer> left = new TreeMap<>(Comparator.reverseOrder());
        for (Slot slot : screen.getMenu().slots) {
            if (slot.container instanceof Inventory || !slot.hasItem()) continue;
            List<String> lore = SkyBlockItem.lore(slot.getItem());
            String floor = null;
            CroesusRun run = FloorMoney.unopened(lore) ? CroesusRun.read(Texts.plain(slot.getItem().getHoverName()).strip(), lore, 0) : null;
            if (run != null) floor = run.floor();
            if (floor != null) left.merge(floor, 1, Integer::sum);
        }
        list = List.of();
        if (left.isEmpty()) return Croesus.on() ? Croesus.text() : "";
        double sum = left.entrySet().stream().mapToDouble(e -> expected(e.getKey(), e.getValue())).sum();
        int runs = left.values().stream().mapToInt(n -> n).sum();
        String title = runs == 1 ? t("1 corrida para abrir", "1 run to open") : runs + t(" corridas para abrir", " runs to open");
        List<Line> lines = new ArrayList<>();
        if (PaivaPack.config().chestItems) {
            lines.add(sum > 0 ? Line.big(title, "~" + Prices.format(sum), Colors.READY) : new Line(title, "", Colors.WHITE));
            left.forEach((floor, n) -> {
                double all = expected(floor, n);
                lines.add(new Line(ItemStack.EMPTY, floor + (n > 1 ? "  " + n + "x" : ""), all > 0 ? "~" + Prices.format(all) : t("sem média", "no average"), all > 0 ? Colors.WHITE : Colors.DIM, sum > 0 ? all / sum : 0));
            });
            if (sum > 0) lines.add(new Line(t("Pela sua média em cada andar", "From your average on each floor"), "", Colors.DIM));
            if (Croesus.on()) lines.add(new Line(t("Abra uma corrida para montar o plano", "Open a run to build the plan"), "", Colors.DIM));
        }
        list = lines;
        return sum > 0 ? "~" + Prices.format(sum) : Croesus.on() ? Croesus.text() : "";
    }

    /** As ofertas do Bazar ou os leilões do jogador: cada um, a soma, o que já dá para pegar e o que sobra sem as taxas. */
    private static String selling(ContainerScreen chest) {
        boolean auctions = Texts.plain(chest.getTitle()).strip().equals(AUCTIONS);
        Map<Selling.Sale, ItemStack> sales = new LinkedHashMap<>();
        double open = 0;
        double ready = 0;
        double net = 0;
        double buying = 0;
        for (Slot slot : chest.getMenu().slots) {
            if (slot.container instanceof Inventory || !slot.hasItem()) continue;
            String name = Texts.plain(slot.getItem().getHoverName()).strip();
            List<String> lore = SkyBlockItem.lore(slot.getItem());
            Selling.Sale sale = auctions ? Selling.auction(name, lore) : Selling.order(name, lore);
            if (sale == null) continue;
            if (sale.buying()) {
                buying += sale.open();
                continue;
            }
            open += sale.open();
            ready += sale.ready();
            net += sale.net();
            if (sale.open() > 0) sales.put(sale, slot.getItem());
        }
        list = List.of();
        if (open + ready + buying <= 0) return "";
        List<Line> lines = new ArrayList<>();
        lines.add(Line.big(auctions ? t("À venda nos leilões", "On sale in auctions") : t("À venda no Bazar", "On sale on the Bazaar"), Prices.format(open), Colors.WHITE));
        List<Map.Entry<Selling.Sale, ItemStack>> all = sales.entrySet().stream().sorted(Comparator.comparingDouble(e -> -e.getKey().open())).toList();
        for (var e : all.subList(0, Math.min(LISTED, all.size()))) lines.add(new Line(e.getValue(), e.getKey().name(), Prices.format(e.getKey().open()), Colors.WHITE, e.getKey().open() / open));
        if (all.size() > LISTED) lines.add(new Line(t("Mais ", "") + (all.size() - LISTED) + t("", " more"), Prices.format(all.subList(LISTED, all.size()).stream().mapToDouble(e -> e.getKey().open()).sum()), Colors.WHITE));
        boolean head = true;
        if (ready > 0) {
            lines.add(new Line(t("Pronto para pegar", "Ready to collect"), Prices.format(ready), Colors.READY, true));
            head = false;
        }
        if (net > 0) {
            lines.add(new Line(t("Sobra depois das taxas", "Left after fees"), Prices.format(net), Colors.WHITE, head));
            head = false;
        }
        if (buying > 0) lines.add(new Line(t("Parado em compras", "Held in buy orders"), Prices.format(buying), Colors.WHITE, head));
        list = lines;
        return open > 0 ? t("À venda ", "On sale ") + Prices.format(open) : "";
    }

    private static double expected(String floor, int runs) { return Math.max(0, FloorMoney.each(Notes.book(), floor)) * runs; }

    /** Um baú pela descrição dele no menu; nulo se não é um baú ou os preços não chegaram. */
    static DungeonChest.Chest inside(ItemStack item) {
        String name = Texts.plain(item.getHoverName()).strip();
        Prices now = kept();
        return now == null || !DungeonChest.is(name) ? null
                : keyed(DungeonChest.read(name, SkyBlockItem.lore(item), l -> SkyBlockItem.tier(item, l), now, PaivaPack.config().chestEssence), SkyBlockItem.lore(item), now);
    }

    /** Os baús da corrida de agora, do que mais rende ao que menos rende. */
    public static List<Row> run() {
        List<Row> rows = new ArrayList<>();
        seen.entrySet().stream().sorted(Map.Entry.<String, Double>comparingByValue().reversed()).forEach(e ->
                rows.add(Row.of(e.getKey(), MenuHelp.coins(e.getValue()), rows.isEmpty() && e.getValue() > 0 ? Colors.READY : e.getValue() < 0 ? Colors.DANGER : Colors.WHITE)));
        return rows;
    }

    /** Verdadeiro se este clique gastaria uma Kismet em um baú que já é bom. O segundo clique passa. */
    public static boolean keeps(AbstractContainerScreen<?> on, Slot slot) {
        if (on != screen || slot == null || !PaivaPack.config().rerollGuard || !DungeonChest.is(Texts.plain(on.getTitle()))) return false;
        if (!Texts.plain(slot.getItem().getHoverName()).strip().equals("Reroll Chest")) return false;
        if (shownProfit < GOOD && gain >= 0) return false;
        long now = System.currentTimeMillis();
        if (now - warned < SURE) return false;
        warned = now;
        Alerts.show(t("Este baú já rende ", "This chest already makes ") + MenuHelp.coins(shownProfit), Colors.DANGER);
        Alerts.quiet(t("Clique de novo para sortear", "Click again to reroll"));
        return true;
    }

    /** A conta da Kismet Feather, enquanto o baú ainda pode ser sorteado de novo. */
    private static List<Line> reroll(ContainerScreen chest, double profit) {
        gain = 0;
        String type = Texts.plain(chest.getTitle()).strip();
        String floor = MenuNotes.floor();
        boolean closed = false;
        boolean can = false;
        List<String> names = new ArrayList<>();
        for (Slot slot : chest.getMenu().slots) {
            if (slot.container instanceof Inventory || !slot.hasItem()) continue;
            String name = Texts.plain(slot.getItem().getHoverName()).strip();
            if (name.equals("Open Reward Chest")) closed = true;
            else if (name.equals("Reroll Chest")) can = SkyBlockItem.lore(slot.getItem()).stream().noneMatch(l -> l.contains("already rerolled"));
            else if (SkyBlockItem.priceKey(slot.getItem()) != null || name.contains(" Essence")) names.add(name + slot.getItem().getCount());
        }
        if (!closed || floor == null || floor.isEmpty()) return List.of();
        // No Croesus, a lista da corrida já contou este baú
        if (SkyBlock.inDungeon()) MenuNotes.REROLL.saw(Notes.book(), floor, type, String.join("|", names), profit);
        if (!can) return List.of();
        String label = type.replace(" Chest", "") + t(" no ", " on ") + floor;
        double feather = Market.prices().buy("KISMET_FEATHER");
        Reroll.Advice advice = Reroll.advice(Notes.book(), floor, type, profit, feather);
        if (advice == null) return feather <= 0 ? List.of() : List.of(new Line("Kismet: " + label, Reroll.seen(Notes.book(), floor, type) + t(" de ", " of ") + Reroll.ENOUGH + t(" baús vistos", " chests seen"), Colors.DIM));
        gain = advice.gain();
        return List.of(new Line(label + t(", média de ", ", average of ") + advice.seen(), Prices.format(advice.average()), Colors.WHITE),
                new Line("Kismet Feather", Prices.format(feather), Colors.WHITE),
                new Line(t("Vale sortear abaixo de", "Worth a reroll below"), Prices.format(advice.line(feather)), Colors.WHITE),
                new Line(advice.gain() > 0 ? t("Vale sortear de novo", "Worth a reroll") : t("Melhor não usar a Kismet", "Better not to use a Kismet"), (advice.gain() > 0 ? "+" : "") + MenuHelp.coins(advice.gain()), advice.gain() > 0 ? Colors.READY : Colors.DANGER));
    }

    /** O baú que o jogador está abrindo. */
    static DungeonChest.Chest opened(String title, List<Slot> slots) { return open(title, slots); }

    /** O item mais caro do baú que acabou de ser aberto passa na fita, se for raro. */
    static void celebrate(DungeonChest.Chest chest) {
        DungeonChest.Item best = chest.items().stream().filter(i -> !i.key().isEmpty()).max(java.util.Comparator.comparingDouble(DungeonChest.Item::worth)).orElse(null);
        ItemStack icon = best == null ? null : real.get(best.name());
        if (icon == null || best.worth() < RARE) return;
        String name = best.name().replaceFirst(" x\\d+$", "");
        DropReel.start(new DropNews(name, "", best.name(), best.worth()), icon.copy());
    }

    /** O baú pago do Kuudra pede a chave do tier, que não tem preço no menu. */
    private static DungeonChest.Chest keyed(DungeonChest.Chest chest, List<String> lore, Prices now) {
        double key = KuudraKey.cost(MenuNotes.floor(), now);
        return key == 0 || !KuudraKey.needed(chest.name(), lore) ? chest : new DungeonChest.Chest(chest.name(), chest.items(), chest.cost() + key, chest.key());
    }

    /** O baú que está aberto: os itens são de verdade, e o preço está no botão. */
    private static DungeonChest.Chest open(String title, List<Slot> slots) {
        Prices now = kept();
        List<DungeonChest.Item> items = new ArrayList<>();
        double cost = 0;
        boolean chestKey = false;
        List<String> button = List.of();
        for (Slot slot : slots) {
            if (now == null || slot.container instanceof Inventory || !slot.hasItem()) continue;
            String key = SkyBlockItem.priceKey(slot.getItem());
            String name = Texts.plain(slot.getItem().getHoverName()).strip();
            int count = slot.getItem().getCount();
            if (key != null) {
                String called = called(slot.getItem(), name) + (count > 1 ? " x" + count : "");
                real.put(called, slot.getItem());
                items.add(new DungeonChest.Item(called, now.of(key) * count, key));
            }
            else if (name.contains(" Essence")) {
                real.put(name, slot.getItem());
                if (PaivaPack.config().chestEssence) items.add(new DungeonChest.Item(name, DungeonChest.worth(name, now), ""));
            } else if (name.equals("Open Reward Chest")) {
                List<String> lore = SkyBlockItem.lore(slot.getItem());
                button = lore;
                chestKey = DungeonChest.needsKey(lore);
                cost = DungeonChest.cost(lore) + (chestKey ? now.buy("DUNGEON_CHEST_KEY") : 0);
            }
        }
        DungeonChest.Chest all = new DungeonChest.Chest(title, items, cost, chestKey);
        return now == null ? all : keyed(all, button, now);
    }

    /** Todo livro se chama "Enchanted Book"; o encantamento está na descrição. */
    static String called(ItemStack item, String name) {
        if (!name.equals("Enchanted Book")) return name;
        return SkyBlockItem.lore(item).stream().map(String::strip).filter(l -> !l.isEmpty()).findFirst().orElse(name);
    }

    /** Na linha "Inventory", que tem espaço livre à direita. A origem é o canto do baú. */
    public static void draw(GuiGraphicsExtractor g, AbstractContainerScreen<?> drawn) {
        if (drawn != screen || text.isEmpty() && list.isEmpty()) return;
        ContainerScreenAccessor at = (ContainerScreenAccessor) drawn;
        int gui = Minecraft.getInstance().getWindow().getGuiScale();
        float size = (float) PaivaPack.config().size(Size.BOARDS);
        Type type = Style.VALUE.at(Ink.scale());
        ink.start(Size.BOARDS);
        ink.text(type, text, (at.paivapack$width() - 8) * gui - type.width(text), (at.paivapack$height() - 86) * gui, ChestLook.ink(drawn));
        if (EstimatePanel.showing() || StorageBoard.on(drawn)) { // o item com o mouse em cima usa o mesmo lugar
            ink.show(g);
            return;
        }
        // A lista fica à esquerda do baú, sem fundo: os nomes começam na mesma linha e os valores acabam na mesma linha
        float s = Math.max(Ink.scale(), gui * 0.42F) * size; // a mesma letra da lista de itens
        type = Style.LABEL.at(s);
        float right = -10 * gui;
        float space = 18 * s;
        float icon = list.stream().anyMatch(l -> !l.icon.isEmpty()) ? 26 * s : 0;
        float values = 0;
        float names = 0;
        for (Line line : list) {
            if (line.big) {
                names = Math.max(names, Math.max(type.width(line.name), Style.HERO.at(s).width(line.value)) - values - space - icon);
                continue;
            }
            values = Math.max(values, type.width(line.value));
            names = Math.max(names, line.value.isEmpty() ? type.width(line.name) - values - space - icon : type.width(line.name));
        }
        names = Math.min(names, at.paivapack$left() * gui + right - values - space - icon - 8 * s); // cabe até a beirada da tela
        if (names < 50 * s) { // tela estreita: fica só o resumo embaixo
            ink.show(g);
            return;
        }
        float end = Minecraft.getInstance().getWindow().getHeight() - at.paivapack$top() * gui - 8 * s;
        float left = right - values - space - names - icon;
        float all = right - left;
        float y = 14 * gui;
        List<float[]> icons = new ArrayList<>();
        for (Line line : list) {
            if (y > end) break;
            if (line.big) {
                ink.shaded(type, type.fit(line.name, all), left, y, Colors.argb(0.8, Colors.WHITE));
                ink.shaded(Style.HERO.at(s), line.value, left, y + 38 * s, Colors.argb(1, line.color));
                y += 68 * s;
                continue;
            }
            if (line.head && y > 14 * gui) y += 14 * s;
            boolean title = line.value.isEmpty();
            float from = left + (title ? 0 : icon);
            if (!line.icon.isEmpty()) icons.add(new float[] {left, y - 14 * s, 18 * s});
            ink.shaded(type, type.fit(line.name, title ? all : names), from, y, Colors.argb(1, title ? line.color : Colors.DIM));
            ink.shaded(type, line.value, right - type.width(line.value), y, Colors.argb(1, line.color));
            if (line.part >= 0) {
                float thick = Math.max(1, Math.round(1.5F * s));
                ink.rect(from, y + 7 * s, right - from, thick, Colors.argb(0.14, Colors.WHITE));
                ink.rect(from, y + 7 * s, (right - from) * line.part, thick, Colors.argb(0.85, line.color));
                y += 6 * s;
            }
            y += 22 * s;
        }
        ink.show(g);
        int n = 0;
        for (Line line : list) {
            if (line.icon.isEmpty() || line.big) continue;
            if (n == icons.size()) break;
            float[] where = icons.get(n++);
            g.pose().pushMatrix();
            g.pose().translate(where[0] / gui, where[1] / gui);
            g.pose().scale(where[2] / 16 / gui);
            g.item(line.icon, 0, 0);
            g.pose().popMatrix();
        }
    }

    /** A lista está na tela, no lugar dos painéis da esquerda. */
    public static boolean listing() { return screen != null && !list.isEmpty() && Minecraft.getInstance().gui.screen() == screen; }

    /** O nome do que mais vale no baú, ou vazio. */
    public static String top() { return list.isEmpty() ? "" : list.getFirst().name; }

    /** A última linha da conta da Kismet, que é a resposta. */
    public static String answer() { return advice.isEmpty() ? "" : advice.getLast().name + " " + advice.getLast().value; }

    /** As linhas da lista, uma embaixo da outra. */
    public static String lines() { return String.join("\n", list.stream().map(l -> (l.name + " " + l.value).strip()).toList()); }

    /** O texto que está na tela. */
    public static String shown() { return screen == null ? "" : text; }
}
