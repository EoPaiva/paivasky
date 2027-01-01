package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.world.FishingWatch;
import com.exemplo.paivapack.world.Solvers;
import com.exemplo.paivapack.world.Texts;
import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Chocolate;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.DungeonChest;
import com.exemplo.paivapack.core.Experiment;
import com.exemplo.paivapack.core.Menus;
import com.exemplo.paivapack.core.FishingNotice;
import com.exemplo.paivapack.core.FishingText;
import com.exemplo.paivapack.core.Party;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.SlotText;
import com.exemplo.paivapack.core.SmallText;
import com.exemplo.paivapack.core.SolverLook;
import com.exemplo.paivapack.core.Terminal;
import com.exemplo.paivapack.core.Terminal.Cell;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.inventory.SlotMarks.Mark;
import com.exemplo.paivapack.inventory.SlotMarks.Source;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.SkyBlock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** As marcas de cada menu do SkyBlock. Só mostram; o clique é sempre do jogador. */
public final class MenuHelp {
    static final Pattern CROESUS = Pattern.compile("(?:\\(\\d+/\\d+\\) )?(?:Croesus|Vesuvius)");
    static final Pattern CHEST_LIST = Pattern.compile("(?:Master )?(?:Mode )?(?:The )?Catacombs - Flo.*|Kuudra - .*");
    private static final Pattern SELLS = Pattern.compile("([\\d,]+)x (.+) for .*");
    private static final Pattern DUNGEON_ITEM = Pattern.compile(".*\\bDUNGEON\\b(?! ITEM).*");
    /** Acima disto não vale a pena desmontar. */
    private static final double SALVAGE_LIMIT = 100_000;
    private static final Set<String> FISHED = Set.of("PITCHIN_KOI", "STAFF_OF_THE_VOLCANO", "BLADE_OF_THE_VOLCANO", "SLUG_BOOTS", "MOOGMA_LEGGINGS",
            "FLAMING_CHESTPLATE", "TAURUS_HELMET");
    private static final int AUCTION_ITEM = 13;
    private static final double DEAR = 1.3;
    private static final double CHEAP = 0.7;
    private static final Pattern WEAK_PERKS = Pattern.compile("Steady Hands.*|Bomberman.*|Mining Frenzy.*|Elle's Lava Rod|Elle's Pickaxe|Auto Revive|Human Cannonball.*");
    private static String warned = "";
    private static final int GOLD = 0xFFD58A;

    private MenuHelp() { }

    public static void register() {
        MarketMenus.register(PaivaPack.config());
        Config c = PaivaPack.config();
        RiftMenus.register(c);
        ForestMenus.register(c);
        SeasonMenus.register(c);
        SlotMarks.add(title -> {
            Terminal terminal = Terminal.of(title);
            if (terminal == null || !terminal.solver().on(c)) return null;
            SolverLook look = c.solver(terminal.solver());
            return slots -> terminal.solve(SlotMarks.cells(slots, false)).stream()
                    .map(m -> Mark.text(m.slot(), look.texts ? m.text() : "", Solvers.tint(look, Colors.READY), m.strength() * look.opacity)).toList();
        });
        SlotMarks.add(title -> !c.kuudraPerks || !title.equals("Perk Menu") ? null : slots -> SlotMarks.cells(slots, false).stream()
                .filter(cell -> WEAK_PERKS.matcher(cell.name()).matches()).map(cell -> Mark.of(cell.slot(), Colors.BLACK, 1)).toList());
        SlotMarks.add(title -> {
            Experiment table = c.experiments ? Experiment.of(title) : null;
            return table == null ? null : new Table(table);
        });
        SlotMarks.add(title -> c.dungeonChests && !c.croesusPlan && CROESUS.matcher(title).matches() ? MenuHelp::croesus : null);
        SlotMarks.add(title -> c.dungeonChests && CHEST_LIST.matcher(title).matches() ? MenuHelp::chests : null);
        SlotMarks.add(title -> c.partyFinder && title.equals("Party Finder") ? MenuHelp::parties : null);
        SlotMarks.add(title -> c.partyFinder && (title.equals("Spirit Leap") || title.equals("Teleport to Player")) ? MenuHelp::leap : null);
        SlotMarks.add(title -> c.sellHelp && title.startsWith("Salvage Item") ? MenuHelp::salvage : null);
        SlotMarks.add(title -> c.sellHelp && title.startsWith("Bazaar") ? MenuHelp::sales : null);
        SlotMarks.add(title -> c.fishSell && title.equals("Trades") ? MenuHelp::fished : null);
        SlotMarks.add(title -> c.trophyPity && (title.contains("Trophy") || title.endsWith("Pity")) ? MenuHelp::trophies : null);
        SlotMarks.add(title -> title.contains("Bait Sack") ? MenuHelp::baits : null);
        SlotMarks.add(title -> c.fishSlots ? MenuHelp::bottles : null);
        SlotMarks.add(title -> c.priceWarning && (title.equals("BIN Auction View") || title.equals("Create BIN Auction")) ? s -> auction(s, title.startsWith("Create")) : null);
        SlotMarks.add(title -> c.levels && !(c.auctionDeals && AuctionDeals.is(title)) ? new Levels(title) : null);
        SlotMarks.add(title -> c.duplicates && title.startsWith("Accessory Bag") ? MenuHelp::duplicates : null);
        SlotMarks.add(title -> c.petMarks && Menus.kind(title) == Menus.Kind.PETS ? MenuHelp::pets : null);
        SlotMarks.add(title -> c.chocolate && title.equals("Chocolate Factory") ? MenuHelp::chocolate : null);
    }

    private static boolean mine(Slot slot) { return slot.container instanceof Inventory; }

    /** O número de cada item. A descrição só é lida quando o item muda. */
    private static final class Levels implements Source {
        private final String title;
        private final Map<ItemStack, SlotText.Tag> known = new IdentityHashMap<>();

        Levels(String title) { this.title = title; }

        @Override
        public List<Mark> look(List<Slot> slots) {
            List<Mark> marks = new ArrayList<>();
            if (known.size() > 300) known.clear(); // menus animados trocam os itens sem parar
            for (Slot s : slots) {
                if (!s.hasItem()) continue;
                ItemStack item = s.getItem();
                if (!known.containsKey(item)) known.put(item, read(item));
                SlotText.Tag tag = known.get(item);
                if (tag != null) marks.add(Mark.text(s.index, tag.text(), tag.max() ? GOLD : Colors.WHITE, 0));
            }
            return marks;
        }

        private SlotText.Tag read(ItemStack item) {
            var data = SkyBlockItem.tag(item);
            return SlotText.of(title, BuiltInRegistries.ITEM.getKey(item.getItem()).getPath(), Texts.plain(item.getHoverName()).strip(),
                    SkyBlockItem.lore(item), name -> data.getIntOr(name, 0));
        }
    }

    /** Em que página e lugar cada acessório foi visto; vale entre as páginas da bolsa. */
    private static final Map<String, String> accessories = new HashMap<>();

    private static List<Mark> duplicates(List<Slot> slots) {
        String page = Minecraft.getInstance().gui.screen().getTitle().getString();
        List<Mark> marks = new ArrayList<>();
        accessories.values().removeIf(at -> at.startsWith(page + "|") && !slots.get(Digits.whole(at.substring(page.length() + 1))).hasItem());
        for (Slot s : slots) {
            String id = SkyBlockItem.id(s.getItem());
            if (id.isEmpty()) continue;
            if (mine(s)) {
                if (accessories.containsKey(id)) marks.add(Mark.of(s.index, Colors.DANGER, 0.8));
                continue;
            }
            String at = page + "|" + s.index;
            if (!accessories.computeIfAbsent(id, i -> at).equals(at)) marks.add(Mark.of(s.index, Colors.DANGER, 0.8));
        }
        return marks;
    }

    /** O pet em uso e os favoritos. */
    private static List<Mark> pets(List<Slot> slots) {
        List<Mark> marks = new ArrayList<>();
        for (Slot s : slots) {
            if (mine(s) || Menus.petName(Texts.plain(s.getItem().getHoverName())) == null) continue;
            if (Gear.inUse(s.getItem())) marks.add(Mark.of(s.index, Colors.READY, 0.9));
            else if (Texts.plain(s.getItem().getHoverName()).startsWith("⭐")) marks.add(Mark.of(s.index, GOLD, 0.35));
        }
        return marks;
    }

    private static List<Mark> chocolate(List<Slot> slots) {
        List<Cell> cells = SlotMarks.cells(slots, true);
        List<Mark> marks = new ArrayList<>();
        for (int stray : Chocolate.strays(cells)) marks.add(Mark.of(stray, Colors.READY, 1));
        List<Chocolate.Upgrade> all = Chocolate.upgrades(cells);
        if (all.isEmpty()) return marks;
        double owned = Chocolate.owned(cells);
        Chocolate.Upgrade best = all.getFirst();
        double wait = Chocolate.seconds(best.cost(), cells);
        marks.add(new Mark(best.slot(), "", best.cost() <= owned || wait < 0 ? "" : SkyTime.clock((long) (wait * 1000)), best.cost() <= owned ? Colors.READY : GOLD, 0.9, null));
        if (best.cost() > owned) {
            all.stream().filter(u -> u.cost() <= owned).findFirst().ifPresent(u -> marks.add(Mark.of(u.slot(), Colors.READY, 0.6)));
        }
        return marks;
    }

    private static final class Table implements Source {
        private final Experiment table;
        private final Map<Integer, ItemStack> cards = new HashMap<>();

        Table(Experiment table) { this.table = table; }

        @Override
        public List<Mark> look(List<Slot> slots) {
            List<Mark> marks = new ArrayList<>();
            List<Terminal.Mark> found = table.look(SlotMarks.cells(slots, table.pairs()));
            Set<Integer> hidden = new HashSet<>();
            for (Terminal.Mark m : found) {
                hidden.add(m.slot());
                int color = !table.pairs() || m.strength() == 1 ? Colors.READY : GOLD;
                marks.add(new Mark(m.slot(), m.text(), "", color, m.strength(), table.pairs() ? cards.get(m.slot()) : null));
            }
            if (table.pairs()) {
                for (Slot s : slots) if (!mine(s) && !hidden.contains(s.index) && s.hasItem()) cards.put(s.index, s.getItem().copy());
            }
            return marks;
        }

        @Override
        public void clicked(int slot) { table.clicked(slot); }
    }

    /** Corrida com tudo aberto fica vermelha; com um baú já aberto, apagada; as outras ainda têm baú grátis. */
    private static List<Mark> croesus(List<Slot> slots) {
        List<Mark> marks = new ArrayList<>();
        for (Slot s : slots) {
            if (mine(s) || !s.getItem().is(Items.PLAYER_HEAD)) continue;
            List<String> lore = SkyBlockItem.lore(s.getItem());
            if (lore.stream().anyMatch(l -> l.contains("No more chests to open!"))) marks.add(Mark.of(s.index, Colors.DANGER, 0.7));
            else if (lore.stream().anyMatch(l -> l.contains("Opened Chest:"))) marks.add(Mark.of(s.index, GOLD, 0.5));
            else if (lore.stream().anyMatch(l -> l.contains("No chests opened yet!"))) marks.add(Mark.of(s.index, Colors.READY, 0.9));
        }
        return marks;
    }

    private static List<Mark> chests(List<Slot> slots) {
        Prices prices = Market.prices();
        if (prices == null) return List.of();
        Map<Integer, Double> profit = new HashMap<>();
        boolean paid = false; // o primeiro já foi aberto, e a chave já está no preço
        for (Slot s : slots) {
            DungeonChest.Chest chest = mine(s) ? null : ChestValue.inside(s.getItem());
            if (chest == null) continue;
            List<String> lore = SkyBlockItem.lore(s.getItem());
            paid |= chest.key();
            profit.put(s.index, chest.profit());
            if (PaivaPack.config().rerollAdvice) MenuNotes.REROLL.saw(Notes.book(), MenuNotes.floor(), Texts.plain(s.getItem().getHoverName()), String.join("|", lore), profit.get(s.index));
        }
        double[] order = profit.values().stream().mapToDouble(d -> d).sorted().toArray();
        double best = order.length == 0 ? 0 : Math.max(0, order[order.length - 1]);
        double key = prices.buy("DUNGEON_CHEST_KEY");
        // Só depois do primeiro: a chave abre mais um baú, e o preço dela sai do lucro
        double second = paid || !PaivaPack.config().secondChest || order.length < 2 || key <= 0 || order[order.length - 2] <= key ? -1 : order[order.length - 2];
        List<Mark> marks = new ArrayList<>();
        profit.forEach((slot, coins) -> {
            boolean top = coins > 0 && coins == best;
            boolean also = !top && coins == second;
            marks.add(new Mark(slot, also ? t("chave", "key") : "", coins(coins), top ? Colors.READY : also ? Colors.MOON : coins < 0 ? Colors.DANGER : Colors.WHITE, top ? 1 : also ? 0.7 : 0, null));
        });
        return marks;
    }

    static String coins(double coins) { return coins < 0 ? "-" + Prices.format(-coins) : Prices.format(coins); }

    private static List<Mark> parties(List<Slot> slots) {
        List<Mark> marks = new ArrayList<>();
        for (Slot s : slots) {
            if (mine(s) || !s.getItem().is(Items.PLAYER_HEAD)) continue;
            Party party = Party.read(SkyBlockItem.lore(s.getItem()));
            if (party.members() == 0) continue;
            StringBuilder letters = new StringBuilder(); // as classes que ainda cabem
            for (String c : party.missing()) letters.append(c.charAt(0));
            marks.add(new Mark(s.index, "" + party.members(), party.floor().isEmpty() ? "" : letters.toString(), party.open() ? Colors.READY : Colors.DANGER, party.open() ? 0.8 : 0.4, null));
        }
        return marks;
    }

    private static List<Mark> leap(List<Slot> slots) {
        Map<String, String> classes = Party.classes(SkyBlock.tab().lines());
        List<Mark> marks = new ArrayList<>();
        for (Slot s : slots) {
            if (mine(s) || !s.getItem().is(Items.PLAYER_HEAD)) continue;
            String name = Texts.plain(s.getItem().getHoverName()).strip();
            String job = classes.getOrDefault(name, "");
            boolean dead = SkyBlockItem.lore(s.getItem()).stream().anyMatch(l -> l.toLowerCase(Locale.ROOT).contains("dead"));
            marks.add(new Mark(s.index, job.isEmpty() ? "" : job.substring(0, 1), name.length() > 6 ? name.substring(0, 6) : name,
                    dead ? Colors.DANGER : color(job), 0.7, null));
        }
        return marks;
    }

    /** A cor da classe da dungeon. */
    public static int color(String job) {
        return switch (job) {
            case "Mage" -> 0x5FD0E6;
            case "Healer" -> Colors.MYTHIC;
            case "Archer" -> 0xFFC08A;
            case "Berserk" -> Colors.DANGER;
            case "Tank" -> Colors.READY;
            default -> Colors.WHITE;
        };
    }

    private static List<Mark> salvage(List<Slot> slots) {
        Prices prices = Market.prices();
        List<Mark> marks = new ArrayList<>();
        for (Slot s : slots) {
            if (!s.hasItem() || !SkyBlockItem.isReal(s.getItem()) || SkyBlockItem.precious(s.getItem())) continue;
            if (SkyBlockItem.lore(s.getItem()).stream().noneMatch(l -> DUNGEON_ITEM.matcher(l).matches())) continue;
            // Peça de dungeon com bônus e sem estrela; a de 50% é a melhor que cai e vale olhar antes
            int boost = SkyBlockItem.tag(s.getItem()).getIntOr("baseStatBoostPercentage", 0);
            if (boost > 0 && !Texts.plain(s.getItem().getHoverName()).contains("✪") && !SkyBlockItem.id(s.getItem()).endsWith("ICE_SPRAY_WAND")) {
                marks.add(Mark.of(s.index, boost >= 50 ? Colors.MYTHIC : GOLD, 0.8));
                continue;
            }
            double worth = prices == null ? 0 : prices.of(SkyBlockItem.priceKey(s.getItem()));
            if (worth > 0 && worth < SALVAGE_LIMIT) marks.add(Mark.of(s.index, GOLD, 0.8));
        }
        return marks;
    }

    /** Os nomes que o botão "Sell Inventory Now" vai vender. */
    static Set<String> sold(List<Slot> slots) {
        Set<String> sold = new HashSet<>();
        for (Slot s : slots) {
            if (mine(s) || !Texts.plain(s.getItem().getHoverName()).equals("Sell Inventory Now")) continue;
            for (String line : SkyBlockItem.lore(s.getItem())) {
                Matcher m = SELLS.matcher(line.strip());
                if (m.matches()) sold.add(m.group(2));
            }
        }
        return sold;
    }

    /** Marca no inventário o que o botão "Sell Inventory Now" vai vender. */
    private static List<Mark> sales(List<Slot> slots) {
        Set<String> sold = sold(slots);
        if (sold.isEmpty()) return List.of();
        List<Mark> marks = new ArrayList<>();
        for (Slot s : slots) if (mine(s) && s.hasItem() && sold.contains(Texts.plain(s.getItem().getHoverName()))) marks.add(Mark.of(s.index, GOLD, 0.8));
        return marks;
    }

    /** O que a pesca na lava traz e só serve para vender. */
    private static List<Mark> fished(List<Slot> slots) {
        List<Mark> marks = new ArrayList<>();
        for (Slot s : slots) if (mine(s) && s.hasItem() && FISHED.contains(SkyBlockItem.id(s.getItem()))) marks.add(Mark.of(s.index, GOLD, 0.8));
        return marks;
    }

    /** Se as iscas da Bait Sack estão ligadas: é o próprio menu que diz. */
    private static List<Mark> baits(List<Slot> slots) {
        for (Slot s : slots) {
            Boolean on = mine(s) || !s.hasItem() ? null : FishingNotice.baits(Texts.plain(s.getItem().getHoverName()).strip(), SkyBlockItem.lore(s.getItem()));
            if (on != null) FishingWatch.baits(on);
        }
        return List.of();
    }

    /** Quanto falta para a garrafa encher e para o Moby-Duck ficar pronto. */
    private static List<Mark> bottles(List<Slot> slots) {
        List<Mark> marks = new ArrayList<>();
        for (Slot s : slots) {
            String id = SkyBlockItem.id(s.getItem());
            if (!id.contains("BOTTLE") && !id.contains("MOBY")) continue;
            var data = SkyBlockItem.tag(s.getItem());
            int full = FishingNotice.full(Texts.plain(s.getItem().getHoverName()).strip(), name -> data.getIntOr(name, 0));
            if (full >= 0) marks.add(Mark.text(s.index, full + "%", full >= 100 ? GOLD : Colors.WHITE, 0));
        }
        return marks;
    }

    /** O menu dos troféus diz o contador certo de cada peixe: ele corrige o nosso. */
    private static List<Mark> trophies(List<Slot> slots) {
        for (Slot s : slots) if (!mine(s) && s.hasItem()) FishingText.sync(Notes.book(), Texts.plain(s.getItem().getHoverName()).strip(), SkyBlockItem.lore(s.getItem()));
        return List.of();
    }

    /** Compra cara demais ou venda barata demais, pelo menor leilão do mesmo item. Só pinta e avisa. */
    private static List<Mark> auction(List<Slot> slots, boolean selling) {
        Slot shown = slots.stream().filter(s -> s.index == AUCTION_ITEM && !mine(s) && SkyBlockItem.isReal(s.getItem())).findFirst().orElse(null);
        Prices prices = Market.prices();
        if (shown == null || prices == null) return List.of();
        double one = prices.of(SkyBlockItem.priceKey(shown.getItem()));
        if (!selling) one = Math.max(one, EstimatePanel.worth(shown.getItem(), prices));
        double worth = one * shown.getItem().getCount();
        if (worth <= 0) return List.of();
        for (Slot s : slots) {
            if (mine(s) || !s.hasItem() || s == shown) continue;
            List<String> text = new ArrayList<>(SkyBlockItem.lore(s.getItem()));
            text.add(Texts.plain(s.getItem().getHoverName()));
            double price = SmallText.price(text);
            if (price <= 0 || (selling ? price >= worth * CHEAP : price <= worth * DEAR)) continue;
            String told = Texts.plain(shown.getItem().getHoverName()) + price;
            if (!told.equals(warned)) Alerts.show((selling ? t("Barato: vale ", "Too cheap: worth ") : t("Caro: vale ", "Overpriced: worth ")) + Prices.format(worth), Colors.DANGER);
            warned = told;
            return List.of(Mark.of(s.index, Colors.DANGER, 1));
        }
        return List.of();
    }

    /** Uma linha a mais na descrição do grupo: as classes que faltam. */
    static String missing(List<String> lore) {
        Party party = Party.read(lore);
        return party.members() == 0 || party.missing().isEmpty() ? null : t("Falta: ", "Missing: ") + String.join(", ", party.missing());
    }
}
