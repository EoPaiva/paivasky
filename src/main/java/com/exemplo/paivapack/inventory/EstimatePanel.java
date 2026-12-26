package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Enchants;
import com.exemplo.paivapack.core.Estimate;
import com.exemplo.paivapack.core.ItemNames;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Reforges;
import com.exemplo.paivapack.core.Roman;
import com.exemplo.paivapack.core.Size;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.mixin.ContainerScreenAccessor;
import com.exemplo.paivapack.paint.Atlas;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.SkyBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** À esquerda do inventário, quanto vale o item que está com o mouse em cima: tudo o que foi posto nele, parte por parte. */
public final class EstimatePanel {
    /** @param level 0 para o que foi posto, 1 para o que isso gastou */
    private record Line(String name, String value, int level, boolean space, boolean known) { }

    /** Um item muito cheio mostra ao menos estes encantamentos; antes de cortar mais, somem os materiais. */
    private static final int FEWEST = 5;
    private static final float ROW = 21;
    private static final float GAP = 11;
    private static final float HEAD = 66;
    private static final Ink ink = new Ink();
    private static ItemStack item = ItemStack.EMPTY;
    private static Prices with;
    private static boolean english;
    private static Estimate estimate;
    private static List<Line> lines = List.of();
    /** Tudo de que o desenho depende além do item; se nada mudou, o último é usado de novo. */
    private static long drawn;
    private static AbstractContainerScreen<?> on;

    private EstimatePanel() { }

    /** A origem é o canto do inventário. */
    public static void draw(GuiGraphicsExtractor g, AbstractContainerScreen<?> screen) {
        ContainerScreenAccessor at = (ContainerScreenAccessor) screen;
        Slot slot = at.paivapack$hovered();
        if (!PaivaPack.config().itemEstimate || !SkyBlock.active() || slot == null || !slot.hasItem() || ProfitPanel.showing() || !read(slot.getItem())) {
            hide();
            return;
        }
        var window = Minecraft.getInstance().getWindow();
        int gui = window.getGuiScale();
        float s = Math.max(Ink.scale(), gui * 0.42F) * (float) PaivaPack.config().size(Size.BOARDS);
        float right = -(10 + InventoryExtras.widthLeft(screen)) * gui;
        float edge = -at.paivapack$left() * gui + 8 * s;
        if (right - edge < 120 * s) { // sem lugar para ler, como com o livro de receitas aberto
            hide();
            return;
        }
        float roof = -at.paivapack$top() * gui + 8 * s;
        float floor = roof + window.getHeight() - 16 * s;
        long now = 31 * (31 * (31 * (31L * window.getWidth() + window.getHeight()) + gui) + Float.floatToIntBits(s)) + Float.floatToIntBits(right) * 7L + Atlas.generation() + PaivaPack.config().tints.hashCode();
        if (now != drawn || on != screen) {
            on = screen;
            drawn = now;
            paint(s, right, edge, roof, floor, 14 * gui, -edge + 8 * s, -roof + 8 * s);
        }
        ink.show(g);
    }

    /** Devolve aos painéis o lugar que ocupava. */
    public static void hide() {
        if (on == null) return;
        on = null;
        Hud.make(null);
    }

    /** @return falso se não há nada a dizer sobre este item */
    private static boolean read(ItemStack now) {
        Prices prices = Market.prices();
        if (prices == null) return false;
        if (now != item || prices != with || english != Words.english()) {
            item = now;
            with = prices;
            english = Words.english();
            estimate = of(now, prices);
            drawn = 0;
        }
        return estimate != null;
    }

    private static Estimate of(ItemStack item, Prices prices) { return Estimate.of(SkyBlockItem.source(item), Reforges.rarity(SkyBlockItem.lore(item)), prices); }

    /** Tudo o que há no item, em moedas; zero se nada foi posto nele. */
    static double worth(ItemStack item, Prices prices) {
        Estimate all = of(item, prices);
        return all == null ? 0 : all.coins();
    }

    /** @param x a beirada da tela em relação ao canto do inventário @param y o mesmo, para cima */
    private static void paint(float s, float right, float edge, float roof, float floor, float usual, float x, float y) {
        float room = floor - roof;
        int enchants = estimate.groups().getLast().enchants() ? estimate.groups().getLast().parts().size() : 0;
        boolean details = true;
        lines = list(details, enchants);
        // Primeiro a letra diminui, até o tamanho dos painéis da tela; só depois alguma coisa sai da lista
        s = Math.clamp(room / tall(lines), Math.min(s, Ink.scale()), s);
        while (tall(lines) * s > room && (enchants > 0 || details)) {
            if (enchants > FEWEST || !details && enchants > 0) enchants--;
            else details = false;
            lines = list(details, enchants);
        }
        Type type = Style.LABEL.at(s);
        Type hero = Style.HERO.at(s);
        String title = t("Valor estimado", "Estimated value");
        String total = Prices.format(estimate.coins()) + (estimate.unknown() > 0 ? "+" : "");
        float space = 18 * s;
        float inner = 12 * s;
        float values = 0;
        float names = 0;
        for (Line l : lines) {
            values = Math.max(values, type.width(l.value));
            names = Math.max(names, type.width(l.name) + l.level * inner);
        }
        float left = Math.max(edge, right - Math.max(names + space + values, Math.max(type.width(title), hero.width(total))));
        float tall = tall(lines) * s;
        float top = Math.clamp(usual - 14 * s, roof, Math.max(roof, floor - tall));
        ink.start(Size.BOARDS);
        float at = top + 14 * s;
        ink.shaded(type, title, left, at, Colors.argb(0.8, Colors.WHITE));
        ink.shaded(hero, total, left, at + 38 * s, Colors.argb(1, Colors.WHITE));
        at += HEAD * s;
        for (Line l : lines) {
            if (l.space) at += GAP * s;
            float from = left + l.level * inner;
            float end = right - type.width(l.value);
            ink.shaded(type, type.fit(l.name, end - space - from), from, at, Colors.argb(l.level == 0 ? 1 : 0.9, l.level == 0 ? Colors.WHITE : Colors.DIM));
            ink.shaded(type, l.value, end, at, Colors.argb(l.level == 0 ? 1 : 0.9, l.known && l.level == 0 ? Colors.WHITE : Colors.DIM));
            at += ROW * s;
        }
        Hud.make(new float[] {left + x, top + y, right + x, top + tall + y});
    }

    private static float tall(List<Line> lines) { return HEAD + lines.size() * ROW + lines.stream().filter(Line::space).count() * GAP; }

    private static List<Line> list(boolean details, int enchants) {
        List<Line> all = new ArrayList<>();
        for (Estimate.Group g : estimate.groups()) {
            String name = g.key().isEmpty() ? g.label() : (g.label().isEmpty() || g == estimate.groups().getFirst() ? "" : g.label() + ": ") + name(g.key());
            all.add(new Line(g.note().isEmpty() ? name : name + "  " + g.note(), value(g.coins()), 0, g.enchants(), g.coins() > 0));
            if (!g.enchants()) {
                if (details) for (Estimate.Part p : g.parts()) all.add(new Line((p.count() > 1 && !p.key().equals(Estimate.COIN) ? String.format(Locale.ROOT, "%,d", p.count()) + "x " : "") + name(p.key()), value(p.coins()), 1, false, p.coins() > 0));
                continue;
            }
            int shown = 0;
            double rest = 0;
            for (Estimate.Part p : g.parts()) {
                if (shown < enchants && p.coins() > 0) {
                    all.add(new Line(p.level() > 0 ? Enchants.name(p.key()) + " " + Roman.write(p.level()) : (p.count() > 1 ? p.count() + "x " : "") + name(p.key()), value(p.coins()), 1, false, true));
                    shown++;
                } else rest += p.coins();
            }
            int more = g.parts().size() - shown;
            if (more > 0) all.add(new Line(more == g.parts().size() ? more + t(more == 1 ? " encantamento" : " encantamentos", more == 1 ? " enchantment" : " enchantments") : t("mais ", "") + more + t("", " more"), rest > 0 ? value(rest) : t("sem preço", "no price"), 1, false, rest > 0));
        }
        return all;
    }

    private static String value(double coins) { return coins > 0 ? Prices.format(coins) : t("sem preço", "no price"); }

    private static String name(String key) {
        if (key.equals(Estimate.COIN)) return t("Moedas", "Coins");
        if (key.startsWith("ESSENCE_")) return ItemNames.of(key.substring(8)) + " Essence";
        if (key.startsWith("DYE_")) return ItemNames.of(key.substring(4)) + " Dye";
        int end = key.lastIndexOf('-');
        if (key.startsWith("PET-") && end > 4) return ItemNames.of(key.substring(4, end));
        if (key.startsWith("RUNE-") && end > 5) return ItemNames.of(key.substring(5, end)) + " Rune " + Roman.write(Integer.parseInt(key.substring(end + 1)));
        return ItemDrawer.name(key);
    }

    /** O painel está na tela, no lugar da lista do baú. */
    public static boolean showing() { return on != null && Minecraft.getInstance().gui.screen() == on; }

    /** Para os testes: o total e as linhas, uma embaixo da outra. */
    public static String shown() {
        if (!showing()) return "";
        StringBuilder all = new StringBuilder(Prices.format(estimate.coins()));
        for (Line l : lines) all.append('\n').append("  ".repeat(l.level)).append(l.name).append(" | ").append(l.value);
        return all.toString();
    }
}
