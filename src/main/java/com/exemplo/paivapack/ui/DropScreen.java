package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.DropLog;
import com.exemplo.paivapack.core.DropLog.Drop;
import com.exemplo.paivapack.core.DropLog.Group;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Rarity;
import com.exemplo.paivapack.inventory.Gear;
import com.exemplo.paivapack.inventory.ItemDrawer;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.Drops;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/** Tudo o que já caiu de raro: por item na esquerda, um por um na direita. */
public final class DropScreen extends InkScreen {
    private static final long HOUR = 3_600_000;
    /** Em dias; zero é desde sempre. */
    private static final int[] SPANS = {1, 7, 30, 0};
    private static final int ROW = 54;
    private int span = 0;
    /** O item escolhido, ou nulo para ver todos. */
    private String chosen;

    public DropScreen() { super("PaivaSky", null); }

    private static String key(Group g) { return g.name() + "/" + g.tier(); }

    private static int color(String tier) { return tier.isEmpty() ? Colors.WHITE : Rarity.soft(tier); }

    private static String worth(long coins) { return coins > 0 ? Prices.format(coins) : t("sem preço", "no price"); }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        String[] names = {t("24 horas", "24 hours"), t("7 dias", "7 days"), t("30 dias", "30 days"), t("Tudo", "All")};
        float at = w - margin;
        for (int i = SPANS.length - 1; i >= 0; i--) {
            int days = SPANS[i];
            at -= pillWidth(names[i]);
            pill("span:" + days, names[i], at, top - 20 * s, pillWidth(names[i]), 28 * s, span == days, () -> {
                span = days;
                chosen = null;
                scroll = 0;
                enter();
            });
            at -= 10 * s;
        }
        String list = t("O que falta", "What is left");
        at -= 14 * s + pillWidth(list);
        pill("list", list, at, top - 20 * s, pillWidth(list), 28 * s, false, () -> minecraft.gui.setScreen(new DropListScreen()));
        long now = System.currentTimeMillis();
        List<Drop> seen = Drops.log().since(span == 0 ? 0 : now - span * 24 * HOUR);
        float base = top + (tall ? 88 : 46) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, seen.isEmpty() ? t("Drops raros", "Rare drops") : Prices.format(DropLog.worth(seen)), margin, base, Colors.WHITE);
        Type body = Style.BODY.at(s);
        float y = base + (tall ? 40 : 26) * s;
        if (seen.isEmpty()) {
            furthest = 0;
            String text = Drops.log().empty() ? t("Nenhum drop raro ainda. Quando cair um, ele fica guardado aqui com o valor, o lugar e o seu Magic Find.",
                    "No rare drops yet. When one drops, it is kept here with its value, the place and your Magic Find.")
                    : t("Nenhum drop raro neste período.", "No rare drops in this period.");
            for (String l : body.wrap(text, Math.min(w - 2 * margin, 600 * s))) {
                ink.text(body, l, margin, y, Colors.argb(1, Colors.DIM));
                y += 25 * s;
            }
            return;
        }
        List<Group> groups = DropLog.groups(seen);
        ink.text(body, seen.size() + (seen.size() == 1 ? t(" drop, valor do dia em que caiu", " drop, valued on the day it dropped") : t(" drops, pelo valor do dia em que caíram", " drops, valued on the day they dropped")),
                margin, y, Colors.argb(1, Colors.DIM));
        float from = y + (tall ? 34 : 18) * s;
        float bottom = h - (tall ? 56 : 22) * s;
        float width = w - 2 * margin;
        float left = width * 0.54F;
        items(groups, margin, from, left, bottom);
        float gap = (wide ? 100 : 48) * s;
        Group one = groups.stream().filter(x -> key(x).equals(chosen)).findFirst().orElse(null);
        latest(one, one == null ? seen : one.drops(), margin + left + gap, from, width - left - gap, bottom, now);
    }

    private void items(List<Group> groups, float x, float from, float width, float bottom) {
        Type name = Style.ROW.at(s);
        Type value = Style.VALUE.at(s);
        float row = ROW * s;
        window(from, bottom);
        float y = from - scroll;
        int order = 0;
        for (Group g : groups) {
            float in = arrive(order++);
            if (y < bottom && y + row > from) {
                boolean on = key(g).equals(chosen);
                boolean over = spot("item:" + (order - 1), x, y, width, row, () -> chosen = on ? null : key(g));
                ink.fade(in);
                ItemStack icon = icon(g);
                float size = 32 * s;
                if (!icon.isEmpty()) item(icon, x, y + (row - size) / 2, size, false);
                float text = x + size + 16 * s;
                float base = y + row / 2 + 6 * s;
                String right = worth(g.worth());
                String many = g.count() > 1 ? g.count() + "x" : "";
                ink.text(value, right, x + width - value.width(right), base, Colors.argb(1, g.worth() > 0 ? Colors.WHITE : Colors.DIM));
                float room = x + width - value.width(right) - 24 * s - text - value.width(many) - 10 * s;
                String shown = name.fit(g.name(), room);
                ink.text(name, shown, text, base, Colors.argb(on || over ? 1 : 0.88, color(g.tier())));
                ink.text(value, many, text + name.width(shown) + 10 * s, base, Colors.argb(1, Colors.DIM));
                ink.rect(x, y + row - line(), width, line(), Colors.argb(on ? 0.9 : over ? 0.4 : 0.1, Colors.WHITE));
                ink.fade(1);
            }
            y += row;
        }
        noWindow();
        float content = y + scroll - from;
        furthest = Math.max(0, content - (bottom - from));
        rail(x + width + 14 * s, from, bottom, content);
    }

    private static ItemStack icon(Group g) {
        if (!g.tier().isEmpty()) return Gear.pet(g.name());
        String id = g.drops().getFirst().id;
        return id.isEmpty() ? ItemStack.EMPTY : ItemDrawer.of(id);
    }

    /** Os mais novos, tantos quantos cabem. */
    private void latest(Group one, List<Drop> drops, float x, float y, float width, float bottom, long now) {
        Type label = Style.LABEL.at(s);
        Type name = Style.ROW.at(s);
        Type detail = Style.DETAIL.at(s);
        Type value = Style.VALUE.at(s);
        String head = one == null ? t("Últimos", "Latest") : one.every() < 0 ? t("Caiu uma vez", "Dropped once") : every(one.every());
        ink.text(label, label.fit(head, width), x, y + 14 * s, Colors.argb(1, Colors.DIM));
        y += 30 * s;
        float row = ROW * s;
        int order = 0;
        for (Drop d : drops) {
            if (y + row > bottom) break;
            ink.fade(arrive(order++));
            String right = worth(d.worth);
            ink.text(value, right, x + width - value.width(right), y + 20 * s, Colors.argb(1, d.worth > 0 ? Colors.WHITE : Colors.DIM));
            // Com um item só escolhido, o nome já está na esquerda: a data vai no lugar dele
            String ago = ago(now - d.when);
            String first = one == null ? d.name : ago;
            ink.text(name, name.fit(d.count > 1 ? d.count + "x " + first : first, width - value.width(right) - 20 * s), x, y + 20 * s, Colors.argb(1, one == null ? color(d.tier) : Colors.WHITE));
            List<String> about = new ArrayList<>();
            if (one == null) about.add(ago);
            if (!d.place.isEmpty()) about.add(d.place);
            if (d.find > 0) about.add(d.find + " Magic Find");
            ink.text(detail, detail.fit(String.join(", ", about), width), x, y + 40 * s, Colors.argb(1, Colors.DIM));
            ink.fade(1);
            y += row;
        }
    }

    static String ago(long time) {
        long minutes = Math.max(0, time) / 60_000;
        if (minutes < 1) return t("agora", "just now");
        if (minutes < 60) return t("há " + minutes + " min", minutes + "min ago");
        if (minutes < 48 * 60) return t("há " + minutes / 60 + " h", minutes / 60 + "h ago");
        long days = minutes / (24 * 60);
        return t("há " + days + " dias", days + " days ago");
    }

    private static String every(long time) {
        long hours = Math.max(1, Math.round(time / (double) HOUR));
        if (hours < 48) return t("Um a cada " + hours + " h, em média", "One every " + hours + "h on average");
        long days = Math.round(hours / 24.0);
        return t("Um a cada " + days + " dias, em média", "One every " + days + " days on average");
    }
}
