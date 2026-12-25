package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.core.Accessories;
import com.exemplo.paivapack.core.Catalog;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Improve;
import com.exemplo.paivapack.core.Needs;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Reforges;
import com.exemplo.paivapack.core.Tree;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.SlotMarks.Mark;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.player.PlayerSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Ao lado da bolsa de acessórios: o que falta, do poder mágico mais barato ao mais caro. O clique abre onde se consegue cada um. */
public final class AccessoryList {
    private static final String OWNED = "acessorio.";
    /** A partir daqui o número guarda também a raridade e se já foi recombinado; as anotações antigas são só 1. */
    private static final int SEEN = 10;
    private static List<Accessories.Missing> missing = List.of();
    private static List<Accessories.Missing> crafts = List.of();
    private static Set<String> counted = Set.of();
    private static Prices with;
    /** O perfil do próprio jogador, para saber o que ele já pode usar; fica o último que chegou. */
    private static Tree me = Tree.NOTHING;

    private AccessoryList() { }

    static void register(Config c) { SlotMarks.add(title -> c.accessories && title.contains("Accessory Bag") ? AccessoryList::remember : null); }

    private static List<Mark> remember(List<Slot> slots) {
        for (Slot s : slots) {
            String id = s.container instanceof Inventory ? "" : SkyBlockItem.id(s.getItem());
            if (id.isEmpty()) continue;
            int tier = Reforges.rarity(SkyBlockItem.lore(s.getItem()));
            long seen = SEEN + 2L * tier + Math.min(1, SkyBlockItem.source(s.getItem()).count("rarity_upgrades"));
            if (Notes.book().get(OWNED + id) != seen) Notes.book().set(OWNED + id, seen);
        }
        return List.of();
    }

    /** O que já foi visto na bolsa. */
    static Set<String> owned() { return Notes.book().under(OWNED).keySet(); }

    /** Quantos acessórios de cada raridade ainda não foram recombinados. */
    static Map<Integer, Integer> plain() {
        Map<Integer, Integer> tiers = new TreeMap<>();
        for (long seen : Notes.book().under(OWNED).values()) if (seen >= SEEN && seen % 2 == 0) tiers.merge((int) (seen - SEEN) / 2, 1, Integer::sum);
        return tiers;
    }

    /** O perfil do próprio jogador; vazio enquanto não chega. */
    static Tree me() {
        look();
        return me;
    }

    /** Para os testes. */
    public static String names() { return missing().stream().map(Accessories.Missing::name).toList().toString(); }

    /** Para os testes: o perfil que diz o que o jogador já pode usar. */
    public static void know(Tree member) { me = member; }

    private static List<Accessories.Missing> missing() {
        Catalog all = ItemDrawer.catalog();
        Prices prices = Market.prices();
        if (all == null || prices == null) return List.of();
        Set<String> owned = Notes.book().under(OWNED).keySet();
        if (prices != with || !owned.equals(counted)) {
            with = prices;
            counted = Set.copyOf(owned);
            missing = Accessories.missing(counted, all.entries(), prices::of);
            crafts = Accessories.crafts(counted, all.entries(), prices::of, missing);
        }
        return missing;
    }

    private static void look() {
        if (!PlayerSource.linked()) return;
        PlayerSource.Lookup l = PlayerSource.find(Minecraft.getInstance().getUser().getName());
        if (l.state() == PlayerSource.State.READY) me = l.member();
    }

    /** Refeito uma vez por segundo enquanto a bolsa está aberta. */
    static Board board() {
        look();
        List<Accessories.Missing> all = missing();
        if (all.isEmpty() && crafts.isEmpty()) return null;
        List<Board.Line> lines = new ArrayList<>();
        for (Accessories.Missing m : all) lines.add(line(m));
        if (!crafts.isEmpty()) lines.add(Board.Line.head(t("Não se vendem, só fabricando", "Not sold, only crafted")));
        for (Accessories.Missing m : crafts) lines.add(line(m));
        return new Board(t("Faltam ", "Missing ") + (all.size() + crafts.size()), t("Do poder mais barato ao mais caro", "From the cheapest power up"), null, lines);
    }

    private static Board.Line line(Accessories.Missing m) {
        Catalog.Entry e = ItemDrawer.catalog().get(m.id());
        boolean lacks = !e.needs().isEmpty() && Needs.missing(e.needs(), me);
        String power = "+" + m.power() + " AP";
        String each = m.price() > 0 ? Prices.format(m.each()) + t(" por ponto", " per point") : "";
        String sub = lacks ? t("Pede ", "Needs ") + Needs.label(e.needs()) : each.isEmpty() ? power : power + "  " + each;
        String market = m.price() > 0 ? Improve.market(with, m.id(), m.name()) : null;
        List<Row> more = new ArrayList<>();
        more.add(Row.of("Accessory Power", "+" + m.power()));
        if (m.price() > 0) {
            more.add(Row.of(t("Preço", "Price"), Prices.format(m.price())));
            more.add(Row.of(t("Por ponto", "Per point"), Prices.format(m.each()), Colors.READY));
        }
        if (!e.needs().isEmpty()) more.add(Row.of(t("Pede", "Needs"), Needs.label(e.needs()), lacks ? Colors.DANGER : Colors.WHITE));
        String recipe = e.crafted() ? "viewrecipe " + m.id() : null;
        return new Board.Line(ItemDrawer.of(m.id()), m.name(), lacks ? Colors.DANGER : Colors.WHITE, sub, m.price() > 0 ? Prices.format(m.price()) : "",
                lacks ? Colors.DANGER : Colors.READY, more, recipe != null ? recipe : market, recipe != null ? market : null);
    }
}
