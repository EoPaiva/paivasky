package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.FloorMoney;
import com.exemplo.paivapack.core.Notebook;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Reroll;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.inventory.Market;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.RunCoach;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** /baus: o que os baús da dungeon já renderam em cada andar, tipo por tipo, e quando vale usar a Kismet. */
public final class ChestScreen extends InkScreen {
    private static final int ROW = 58;
    private static String floor = "";

    public ChestScreen() { super("PaivaSky", null); }

    /** Os andares com baú visto e os que só têm dinheiro contado, de antes de o mod guardar os baús. */
    private static List<String> floors(Notebook book) {
        List<String> all = new ArrayList<>(Reroll.floors(book));
        for (String f : new TreeSet<>(RunCoach.log().floors())) if (!all.contains(f) && FloorMoney.runs(book, f) > 0) all.add(f);
        return all;
    }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        float base = top + (tall ? 88 : 46) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        Type body = Style.BODY.at(s);
        Notebook book = Notes.book();
        List<String> floors = floors(book);
        if (floors.isEmpty()) {
            title(tall ? Style.TITLE : Style.TITLE_SMALL, t("Nenhum baú ainda", "No chests yet"), margin, base, Colors.WHITE);
            float y = base + (tall ? 40 : 26) * s;
            for (String l : body.wrap(t("Abra os baús no fim de uma dungeon ou no Croesus. Aqui aparece quanto cada tipo rende para você em cada andar.",
                    "Open the chests at the end of a dungeon or at Croesus. This shows how much each kind gives you on each floor."), Math.min(w - 2 * margin, 600 * s))) {
                ink.text(body, l, margin, y, Colors.argb(1, Colors.DIM));
                y += 25 * s;
            }
            return;
        }
        if (!floors.contains(floor)) floor = floors.getFirst();
        title(tall ? Style.TITLE : Style.TITLE_SMALL, t("Baús da dungeon", "Dungeon chests"), margin, base, Colors.WHITE);
        float y = base + (tall ? 46 : 32) * s;
        float x = margin;
        for (String f : floors) x = word("floor:" + f, f, x, y, f.equals(floor), () -> {
            floor = f;
            enter();
        }) + 26 * s;
        float from = y + (tall ? 56 : 36) * s;
        float left = (wide ? 360 : 240) * s;
        summary(book, margin, from, left);
        kinds(book, margin + left + (wide ? 96 : 40) * s, from, w - margin, h - (tall ? 56 : 28) * s);
    }

    private void summary(Notebook book, float x, float y, float width) {
        long runs = FloorMoney.runs(book, floor);
        double each = FloorMoney.each(book, floor);
        ink.fade(arrive(1));
        ink.text(Style.LABEL.at(s), t("Lucro por corrida", "Profit per run"), x, y, Colors.argb(1, Colors.DIM));
        ink.text(Style.HERO.at(s), runs == 0 ? "-" : Prices.format(each), x, y + 42 * s, Colors.argb(1, runs == 0 ? Colors.DIM : each < 0 ? Colors.DANGER : Colors.READY));
        y += 80 * s;
        if (runs == 0) {
            for (String l : Style.BODY.at(s).wrap(t("Conta quando você abre um baú deste andar.", "It counts when you open a chest from this floor."), width)) {
                ink.text(Style.BODY.at(s), l, x, y, Colors.argb(1, Colors.DIM));
                y += 24 * s;
            }
            y += 8 * s;
        } else {
            y = row(t("Corridas contadas", "Runs counted"), "" + runs, Colors.WHITE, x, y, width);
            y = row(t("Lucro total", "Total profit"), Prices.format(each * runs), each < 0 ? Colors.DANGER : Colors.WHITE, x, y, width);
            long cycle = RunCoach.log().runs(floor).isEmpty() ? 0 : RunCoach.log().cycle(floor);
            if (cycle > 0) {
                y = row(t("Por hora", "Per hour"), Prices.format(each * 3_600_000 / cycle), each < 0 ? Colors.DANGER : Colors.WHITE, x, y, width);
                y = row(t("De uma até a próxima", "From one to the next"), SkyTime.clock(cycle), Colors.WHITE, x, y, width);
            }
        }
        feather(book, x, y + 20 * s, width);
        ink.fade(1);
    }

    /** Até quanto um Bedrock pode render e ainda valer o sorteio. */
    private void feather(Notebook book, float x, float y, float width) {
        Prices prices = Market.prices();
        double feather = prices == null ? 0 : prices.buy("KISMET_FEATHER");
        if (feather <= 0) return;
        ink.text(Style.LABEL.at(s), "Kismet Feather, " + Prices.format(feather), x, y, Colors.argb(1, Colors.DIM));
        y += 30 * s;
        for (String chest : new String[] {"Bedrock", "Obsidian"}) {
            long seen = Reroll.seen(book, floor, chest);
            if (seen == 0) continue;
            Reroll.Advice advice = Reroll.advice(book, floor, chest, 0, feather);
            String value = advice == null ? t("faltam ", "") + (Reroll.ENOUGH - seen) + t("", " to go") : advice.line(feather) == 0 ? t("não compensa", "not worth it") : t("abaixo de ", "below ") + Prices.format(advice.line(feather));
            y = row(chest, value, advice == null || advice.line(feather) == 0 ? Colors.DIM : Colors.MOON, x, y, width);
        }
    }

    private float row(String label, String value, int color, float x, float y, float width) {
        Type name = Style.BODY.at(s);
        Type number = Style.VALUE.at(s);
        ink.text(name, name.fit(label, width - number.width(value) - 14 * s), x, y, Colors.argb(1, Colors.DIM));
        ink.text(number, value, x + width - number.width(value), y, Colors.argb(1, color));
        return y + 27 * s;
    }

    private void kinds(Notebook book, float x, float from, float right, float bottom) {
        List<Reroll.Story> all = Reroll.stories(book, floor);
        Type name = Style.ROW.at(s);
        Type small = Style.DETAIL.at(s);
        Type value = Style.VALUE.at(s);
        ink.text(Style.LABEL.at(s), t("Quanto cada baú rende, já sem o preço dele", "What each chest gives, after its cost"), x, from, Colors.argb(1, Colors.DIM));
        float top = from + 14 * s;
        float row = ROW * s;
        double most = all.isEmpty() ? 1 : Math.max(1, all.getFirst().average());
        window(top, bottom);
        float y = top - scroll;
        for (int i = 0; i < all.size(); i++) {
            Reroll.Story k = all.get(i);
            if (y < bottom && y + row > top) {
                ink.fade(arrive(i + 2));
                boolean good = k.average() > 0;
                String average = good ? Prices.format(k.average()) : t("não paga", "not worth it");
                List<String> about = new ArrayList<>(List.of(k.seen() + (k.seen() == 1 ? t(" visto", " seen") : t(" vistos", " seen"))));
                if (k.paid() >= 0) about.add(Math.round(k.paid() * 100) + t("% valeram o preço", "% were worth the cost"));
                if (k.best() > 0) about.add(t("o maior deu ", "the best gave ") + Prices.format(k.best()));
                float base = y + 32 * s;
                ink.text(name, k.chest(), x, base, 0xFFFFFFFF);
                ink.text(value, average, right - value.width(average), base, Colors.argb(1, good ? Colors.WHITE : Colors.DIM));
                float at = x + 130 * s;
                ink.text(small, small.fit(String.join(", ", about), right - value.width(average) - 20 * s - at), at, base, Colors.argb(1, Colors.DIM));
                bar(x, y + 44 * s, right - x, (float) (k.average() / most), i == 0 && good ? Colors.READY : Colors.WHITE, 0.6);
                ink.fade(1);
            }
            y += row;
        }
        noWindow();
        float content = row * all.size();
        furthest = Math.max(0, content - (bottom - top));
        rail(right + 22 * s, top, bottom, content);
    }
}
