package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.PlayerCompare.Group;
import com.exemplo.paivapack.core.PlayerCompare.Row;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Por que um jogador dá mais dano que o outro. Só o que o perfil mostra; as porcentagens são estimativas, e o que não dá para estimar aparece lado a lado. */
public final class DamageGap {
    private record Weighed(Row row, double factor) { }

    private static final Set<String> WEAPONS = Set.of("SWORD", "BOW", "LONGSWORD", "WAND", "GAUNTLET");

    private DamageGap() { }

    /** @param catalog nulo enquanto não chega; @return nulo se não há o que mostrar */
    public static Group of(Tree a, Tree b, String left, String right, Prices prices, Catalog catalog) {
        List<Weighed> all = new ArrayList<>();
        double ca = a.number("stats.skills.levels.combat.level");
        double cb = b.number("stats.skills.levels.combat.level");
        if (ca > 0 && cb > 0) weigh(all, t("Nível de Combat", "Combat level"), whole(ca), whole(cb), combat(ca), combat(cb));
        double pa = a.number("stats.accessories.highestMagicalPower");
        double pb = b.number("stats.accessories.highestMagicalPower");
        if (pa > 0 && pb > 0) weigh(all, "Accessory Power", whole(pa), whole(pb), Upgrades.multiplier(pa) + 100, Upgrades.multiplier(pb) + 100);
        Tree wa = weapon(a, prices, catalog);
        Tree wb = weapon(b, prices, catalog);
        if (wa != null && wb != null) {
            int ha = wa.at("c").exists() ? (int) wa.whole("c.hot_potato_count") : 0;
            int hb = wb.at("c").exists() ? (int) wb.whole("c.hot_potato_count") : 0;
            // Cada livro dá 2 de dano e 2 de força: pouco perto do resto, mas é barato igualar
            weigh(all, t("Potato Books na arma", "Potato Books on weapon"), "" + ha, "" + hb, 1 + ha * 0.01, 1 + hb * 0.01);
            weigh(all, t("Estrelas na arma", "Stars on weapon"), "" + wa.whole("c.upgrade_level"), "" + wb.whole("c.upgrade_level"), 1 + stars(wa), 1 + stars(wb));
        }
        all.removeIf(w -> Math.abs(w.factor) < 0.005);
        all.sort(Comparator.comparingDouble((Weighed w) -> Math.abs(w.factor)).reversed());
        List<Row> rows = new ArrayList<>(all.stream().map(Weighed::row).toList());
        if (wa != null && wb != null) names(rows, t("Arma", "Weapon"), left, right, Wealth.name(wa), Wealth.name(wb));
        String ea = pet(a);
        String eb = pet(b);
        if (!ea.isEmpty() || !eb.isEmpty()) names(rows, t("Pet", "Pet"), left, right, ea.isEmpty() ? "-" : ea, eb.isEmpty() ? "-" : eb);
        String xa = a.text("stats.accessories.selectedPower");
        String xb = b.text("stats.accessories.selectedPower");
        if (!xa.isEmpty() && !xb.isEmpty() && !xa.equals(xb)) names(rows, "Maxwell", left, right, ItemNames.of(xa), ItemNames.of(xb));
        return rows.isEmpty() ? null : new Group(t("Dano", "Damage"), rows);
    }

    private static void weigh(List<Weighed> to, String label, String left, String right, double fa, double fb) {
        double gap = fb / fa - 1;
        double ahead = Math.max(fa, fb) / Math.min(fa, fb) - 1;
        String plus = ahead < 0.005 ? "" : "  +" + Math.round(ahead * 100) + "%";
        to.add(new Weighed(new Row(label, left + (gap < 0 ? plus : ""), right + (gap > 0 ? plus : ""), Double.compare(fb, fa)), Math.log(fb / fa)));
    }

    /** Nomes não cabem lado a lado: uma linha para cada jogador, ou uma só quando são iguais. */
    private static void names(List<Row> rows, String label, String left, String right, String a, String b) {
        if (a.equals(b)) {
            rows.add(new Row(label, "", a, 0));
            return;
        }
        rows.add(new Row(label + ", " + left, "", a, 0));
        rows.add(new Row(label + ", " + right, "", b, 0));
    }

    /** 4% por nível até o 50 e 1% depois. */
    static double combat(double level) { return 1 + 0.04 * Math.min(50, Math.floor(level)) + 0.01 * Math.max(0, Math.floor(level) - 50); }

    /** Na dungeon, 10% por estrela e 5% por Master Star. A arma da Crimson Isle ganha 2% em cada uma das dez. */
    static double stars(Tree weapon) {
        if (Estimate.stars(weapon.text("k")).size() > Estimate.DUNGEON_STARS) return 0.02 * weapon.whole("c.upgrade_level");
        return 0.1 * Math.min(5, weapon.whole("c.upgrade_level")) + 0.05 * Math.clamp(weapon.whole("c.upgrade_level") - 5, 0, 5);
    }

    private static String whole(double n) { return "" + Math.round(Math.floor(n)); }

    /** A arma mais cara do jogador: o perfil não diz qual ele usa. */
    private static Tree weapon(Tree m, Prices prices, Catalog catalog) {
        if (prices == null || catalog == null) return null;
        Tree best = null;
        double most = 0;
        for (Tree g : m.list("goods")) {
            Catalog.Entry e = catalog.get(g.text("k"));
            if (e == null || !WEAPONS.contains(e.category())) continue;
            double worth = Math.max(1, prices.of(g.text("k")));
            if (worth > most) {
                most = worth;
                best = g;
            }
        }
        return best;
    }

    private static String pet(Tree m) {
        for (Tree p : m.list("pets")) if (p.yes("active")) return PlayerPages.pet(p);
        return "";
    }
}
