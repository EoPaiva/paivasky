package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.world.Texts;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Accessories;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Ready;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.DungeonMeter;
import com.exemplo.paivapack.core.MenuText;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.inventory.SlotMarks.Mark;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.DungeonStart;
import com.exemplo.paivapack.world.SlayerMeter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Ordens do bazar, leilões, guias, a harpa e a bigorna. Só marca: o clique é sempre do jogador. */
final class MarketMenus {
    private static final Pattern ORDERS = Pattern.compile("(?:Co-op|Your) Bazaar Orders");
    private static final int GOLD = 0xFFD58A;
    private static final int NOTES = 7;
    private static final int LEFT_BOOK = 29;
    private static final int RIGHT_BOOK = 33;
    private static final int ANVIL = 13;

    private MarketMenus() { }

    static void register(Config c) {
        SlotMarks.add(title -> c.bazaarOrders && ORDERS.matcher(title).matches() ? MarketMenus::orders : null);
        SlotMarks.add(title -> c.auctionMarks && (title.equals("Manage Auctions") || title.equals("Your Bids")) ? MarketMenus::auctions : null);
        SlotMarks.add(title -> title.endsWith(" RNG Meter") && (c.guideMarks || c.rngMeter || c.dungeonMeter) ? slots -> meter(slots, title.replace(" RNG Meter", "").strip()) : null);
        SlotMarks.add(title -> c.guideMarks && title.equals("Power Stones Guide") ? MarketMenus::stones : null);
        SlotMarks.add(title -> c.guideMarks && MenuText.guide(title) ? MarketMenus::guide : null);
        SlotMarks.add(title -> c.harp && title.startsWith("Harp - ") ? MarketMenus::harp : null);
        SlotMarks.add(title -> c.anvilHelp && title.equals("Anvil") ? MarketMenus::anvil : null);
        SlotMarks.add(title -> c.fullSacks && title.endsWith(" Sack") ? MarketMenus::sack : null);
        SlotMarks.add(title -> c.coinReserve && c.reserve > 0 && title.equals("BIN Auction View") ? Reserve::look : null);
        AuctionDeals.register(c);
        SlotMarks.add(title -> c.readyCheck && Ready.SLAYERS.stream().anyMatch(title::startsWith) ? MarketMenus::tiers : null);
        SlotMarks.add(title -> c.wallet ? MarketMenus::wallet : null);
        AccessoryList.register(c);
    }

    private static boolean mine(Slot s) { return s.container instanceof Inventory; }

    private static String name(Slot s) { return Texts.plain(s.getItem().getHoverName()).strip(); }

    /** Verde tem o que pegar, dourado foi passado por outra ordem, vermelho venceu. */
    private static List<Mark> orders(List<Slot> slots) {
        Prices prices = Market.prices();
        List<Mark> marks = new ArrayList<>();
        for (Slot s : slots) {
            MenuText.Order order = mine(s) || !s.hasItem() ? null : MenuText.order(name(s), SkyBlockItem.lore(s.getItem()));
            if (order == null) continue;
            String key = SkyBlockItem.menuKey(s.getItem());
            boolean known = prices != null && key != null && prices.bazaar(key) && order.price() > 0;
            boolean beaten = known && (order.sell() ? prices.buy(key) < order.price() - 0.05 : prices.of(key) > order.price() + 0.05);
            String part = order.filled() > 0 && order.filled() < 100 ? order.filled() + "%" : "";
            if (order.expired()) marks.add(Mark.text(s.index, part, Colors.DANGER, 0.8));
            else if (order.claim() || order.filled() >= 100) marks.add(Mark.text(s.index, part, Colors.READY, 0.8));
            else if (beaten) marks.add(Mark.text(s.index, part, GOLD, 0.8));
            else if (!part.isEmpty()) marks.add(Mark.text(s.index, part, Colors.WHITE, 0));
        }
        return marks;
    }

    /** O que não cabe mais no saco. */
    private static List<Mark> sack(List<Slot> slots) {
        List<Mark> marks = new ArrayList<>();
        for (Slot s : slots) {
            if (mine(s) || !s.hasItem()) continue;
            for (String line : SkyBlockItem.lore(s.getItem())) if (MenuText.full(line)) marks.add(Mark.of(s.index, Colors.DANGER, 0.7));
        }
        return marks;
    }

    private static List<Mark> auctions(List<Slot> slots) {
        Prices prices = Market.prices();
        List<Mark> marks = new ArrayList<>();
        for (Slot s : slots) {
            List<String> lore = mine(s) || !s.hasItem() ? List.of() : SkyBlockItem.lore(s.getItem());
            MenuText.Auction state = MenuText.auction(lore);
            if (state == null) continue;
            if (state == MenuText.Auction.SOLD) marks.add(Mark.of(s.index, Colors.READY, 0.8));
            else if (state == MenuText.Auction.EXPIRED) marks.add(Mark.of(s.index, Colors.DANGER, 0.8));
            else if (prices != null && MenuText.bin(lore) > 0) {
                double lowest = prices.of(SkyBlockItem.priceKey(s.getItem())) * s.getItem().getCount();
                if (lowest > 0 && lowest < MenuText.bin(lore) * 0.999) marks.add(Mark.of(s.index, GOLD, 0.8)); // já há um mais barato
            }
        }
        return marks;
    }

    private static List<Mark> meter(List<Slot> slots, String slayer) {
        List<Mark> marks = new ArrayList<>();
        for (Slot s : slots) {
            List<String> lore = mine(s) || !s.hasItem() ? List.of() : SkyBlockItem.lore(s.getItem());
            if (lore.stream().anyMatch(l -> l.contains("You don't have an RNG drop"))) marks.add(Mark.of(s.index, Colors.DANGER, 0.7));
            DungeonMeter.Goal dungeon = lore.isEmpty() ? null : DungeonMeter.read(slayer, name(s), lore);
            if (dungeon != null) DungeonStart.goal(dungeon);
            if (lore.stream().noneMatch(l -> l.strip().equals("SELECTED"))) continue;
            marks.add(Mark.of(s.index, GOLD, 0.9));
            long goal = Accessories.goal(slayer, SkyBlockItem.menuKey(s.getItem()));
            if (goal > 0) SlayerMeter.goal(slayer, name(s), goal);
        }
        return PaivaPack.config().guideMarks ? marks : List.of();
    }

    private static List<Mark> stones(List<Slot> slots) {
        List<Mark> marks = new ArrayList<>();
        for (Slot s : slots) {
            String stone = mine(s) || !s.hasItem() ? null : MenuText.stone(SkyBlockItem.lore(s.getItem()));
            if (stone == null) continue;
            double each = MenuNotes.named(stone);
            marks.add(new Mark(s.index, "", each > 0 ? Prices.format(each * 9) : "", GOLD, 0.7, null));
        }
        return marks;
    }

    private static List<Mark> guide(List<Slot> slots) {
        List<Mark> marks = new ArrayList<>();
        for (Slot s : slots) if (!mine(s) && s.hasItem() && s.index != 4 && MenuText.left(name(s), SkyBlockItem.lore(s.getItem()))) marks.add(Mark.of(s.index, GOLD, 0.7));
        return marks;
    }

    /** A nota que chegou embaixo fica verde; a que vem logo depois, dourada. */
    private static List<Mark> harp(List<Slot> slots) {
        List<Mark> marks = new ArrayList<>();
        for (int i = 1; i <= NOTES; i++) {
            int button = 36 + i;
            if (slots.size() <= button || mine(slots.get(button))) break;
            if (slots.get(button).getItem().is(Items.QUARTZ_BLOCK)) marks.add(Mark.of(button, Colors.READY, 1));
            else if (note(slots.get(27 + i))) marks.add(Mark.of(button, GOLD, 0.45));
        }
        return marks;
    }

    private static boolean note(Slot s) { return s.hasItem() && BuiltInRegistries.ITEM.getKey(s.getItem().getItem()).getPath().endsWith("_wool"); }

    /** Dois livros de níveis diferentes não juntam; e mostra no inventário os que juntam com o que já está lá. */
    private static List<Mark> anvil(List<Slot> slots) {
        if (slots.size() <= RIGHT_BOOK) return List.of();
        ItemStack left = slots.get(LEFT_BOOK).getItem();
        ItemStack right = slots.get(RIGHT_BOOK).getItem();
        if (!left.is(Items.ENCHANTED_BOOK)) return List.of();
        CompoundTag want = SkyBlockItem.tag(left).getCompoundOrEmpty("enchantments");
        if (right.is(Items.ENCHANTED_BOOK)) {
            return want.equals(SkyBlockItem.tag(right).getCompoundOrEmpty("enchantments")) ? List.of() : List.of(Mark.of(ANVIL, Colors.DANGER, 0.9));
        }
        List<Mark> marks = new ArrayList<>();
        for (Slot s : slots) {
            if (mine(s) && s.getItem().is(Items.ENCHANTED_BOOK) && !want.isEmpty() && want.equals(SkyBlockItem.tag(s.getItem()).getCompoundOrEmpty("enchantments"))) marks.add(Mark.of(s.index, Colors.READY, 0.8));
        }
        return marks;
    }

    private static List<ItemStack> walletSeen = List.of();

    /** As moedas que só um menu conta. Lê de novo só quando os itens dele mudam. */
    private static List<Mark> wallet(List<Slot> slots) {
        List<ItemStack> now = slots.stream().filter(s -> !(s.container instanceof Inventory)).map(Slot::getItem).toList();
        if (same(now, walletSeen)) return List.of();
        walletSeen = now;
        for (ItemStack i : now) if (!i.isEmpty()) SkyBlockItem.lore(i).forEach(com.exemplo.paivapack.world.Wallet::read);
        return List.of();
    }

    private static boolean same(List<ItemStack> a, List<ItemStack> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) if (a.get(i) != b.get(i)) return false;
        return true;
    }

    /** Em cada nível do slayer, quanto a luta levaria e se já dá. */
    private static List<Mark> tiers(List<Slot> slots) {
        List<Mark> marks = new ArrayList<>();
        for (Slot s : slots) {
            if (s.container instanceof Inventory || !s.hasItem()) continue;
            Ready.Boss b = Ready.boss(Texts.plain(s.getItem().getHoverName()), SkyBlockItem.lore(s.getItem()));
            if (b == null) continue;
            com.exemplo.paivapack.world.ReadyWatch.saw(b);
            Ready.Fight f = com.exemplo.paivapack.world.ReadyWatch.fight(b.name());
            if (f.verdict() == Ready.Verdict.UNKNOWN) continue;
            marks.add(new Mark(s.index, "", SkyTime.clock(Math.round(f.time() * 1000)), com.exemplo.paivapack.ui.ReadyScreen.color(f.verdict()), 0.5, null));
        }
        return marks;
    }
}
