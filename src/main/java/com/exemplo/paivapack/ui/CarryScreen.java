package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Carry;
import com.exemplo.paivapack.core.CarryBook;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.Carries;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Os clientes de carry: quantas faltam, quanto cada um pagou, e o que o contador errou se acerta aqui. */
public final class CarryScreen extends InkScreen {
    private static final float ROW = 64;
    private final Config config = PaivaPack.config();
    private boolean wrong;

    public CarryScreen() { super("PaivaSky", null); }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        int left = config.carries.stream().mapToInt(c -> Math.max(0, c.asked - c.done)).sum();
        float base = top + (tall ? 88 : 46) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, left == 0 ? "Carry" : (left == 1 ? t("Falta ", "To go: ") : t("Faltam ", "To go: ")) + left, margin, base, Colors.WHITE);
        float fieldW = Math.min(360 * s, w * 0.42F);
        float fieldX = w - margin - fieldW;
        field("add", "", t("Nome, quantas e preço: Bia 5 1.2m", "Name, how many and price: Bia 5 1.2m"), fieldX, base - 30 * s, fieldW, 40, this::add);
        if (wrong) {
            String how = t("Escreva assim: Bia 5 1.2m", "Write it like this: Bia 5 1.2m");
            ink.text(Style.LABEL.at(s), how, fieldX, base + 22 * s, Colors.argb(1, Colors.DANGER));
        }
        float from = base + (tall ? 52 : 34) * s;
        float bottom = h - (tall ? 56 : 24) * s;
        float width = w - 2 * margin;
        if (config.carries.isEmpty()) {
            Type body = Style.BODY.at(s);
            float line = from + 22 * s;
            for (String l : body.wrap(t("Escreva ali em cima o nome do cliente, quantas vezes e o preço de cada. O mod conta sozinho quando o boss dele morre perto de você, quando a dungeon ou a Kuudra com ele acaba, e soma o que ele pagar na troca.",
                    "Write the customer's name, how many times and the price of each above. The mod counts by itself when their boss dies near you, when the dungeon or Kuudra with them ends, and adds what they pay in a trade."), Math.min(width, 640 * s))) {
                ink.text(body, l, margin, line, Colors.argb(1, Colors.DIM));
                line += 25 * s;
            }
            furthest = 0;
            return;
        }
        window(from, bottom);
        float y = from - scroll;
        int order = 0;
        for (Carry c : List.copyOf(config.carries)) {
            float in = arrive(order);
            if (y < bottom && y + ROW * s > from) {
                ink.fade(in);
                row(c, order, margin, y, width);
                ink.fade(1);
            }
            order++;
            y += ROW * s;
        }
        noWindow();
        float content = y + scroll - from;
        furthest = Math.max(0, content - (bottom - from));
        rail(margin + width + 20 * s, from, bottom, content);
    }

    private void add(String text) {
        Carry fresh = CarryBook.read(text);
        wrong = fresh == null && !text.isBlank();
        if (fresh == null) return;
        CarryBook.add(config.carries, fresh);
        config.save();
    }

    private void row(Carry c, int n, float x, float y, float width) {
        Type name = Style.ROW.at(s);
        Type body = Style.BODY.at(s);
        float base = y + 28 * s;
        float size = 28 * s;
        float at = x + width;
        String remove = t("Tirar", "Remove");
        at -= body.width(remove);
        word("remove:" + n, remove, at, base, false, () -> change(() -> config.carries.remove(c)));
        String tell = t("Avisar", "Tell");
        at -= pillWidth(tell) + 22 * s;
        pill("tell:" + n, tell, at, y + 9 * s, pillWidth(tell), size, false, () -> KeyCommands.send(Carries.report(c)));
        at -= size + 22 * s;
        pill("more:" + n, "+", at, y + 9 * s, size, size, false, () -> change(() -> c.done = Math.min(Carry.MOST, c.done + 1)));
        String count = c.done + "/" + c.asked;
        float middle = at - 38 * s;
        ink.text(Style.VALUE.at(s), count, middle - Style.VALUE.at(s).width(count) / 2, base, Colors.argb(1, c.finished() ? Colors.READY : Colors.WHITE));
        at = middle - 38 * s - size;
        pill("less:" + n, "-", at, y + 9 * s, size, size, false, () -> change(() -> c.done = Math.max(0, c.done - 1)));
        String money = c.price <= 0 ? c.paid > 0 ? t("pagou ", "paid ") + Prices.format(c.paid) : "" : c.owes() > 0 ? t("falta pagar ", "owes ") + Prices.format(c.owes()) : t("tudo pago", "all paid");
        at -= body.width(money) + 26 * s;
        ink.text(body, money, at, base, Colors.argb(1, c.price > 0 && c.owes() <= 0 ? Colors.READY : Colors.DIM));
        ink.text(name, name.fit(c.name, at - x - 16 * s), x, base, 0xFFFFFFFF);
        bar(x, y + 50 * s, width, c.done / (float) c.asked, c.finished() ? Colors.READY : Colors.WHITE, 1);
    }

    private void change(Runnable what) {
        what.run();
        config.save();
    }
}
