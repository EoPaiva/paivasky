package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Daily;
import com.exemplo.paivapack.core.Daily.Task;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.Clocks;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** O dia do jogador: o que ainda falta fazer, o que já foi e quando volta. */
public final class TodayScreen extends InkScreen {
    private static final float ROW = 52;
    private static final int LONGEST = 40;

    public TodayScreen() { super("PaivaSky", null); }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        long now = System.currentTimeMillis();
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        Config c = PaivaPack.config();
        List<Task> all = Daily.tasks(Notes.book(), c.dailyTasks, now);
        long left = all.stream().filter(Task::ready).count();
        float base = top + (tall ? 88 : 46) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, left == 0 ? t("Tudo feito", "All done") : left + (left == 1 ? t(" para hoje", " left today") : t(" para hoje", " left today")), margin, base, Colors.WHITE);
        if (c.dailyChallenges) {
            String name = t("Desafios", "Challenges");
            pill("challenges", name, w - margin - pillWidth(name), top - 21 * s, pillWidth(name), 28 * s, false, () -> minecraft.gui.setScreen(new ChallengeScreen()));
        }
        float from = base + (tall ? 52 : 32) * s;
        float bottom = h - (tall ? 56 : 24) * s;
        float gap = (wide ? 110 : 48) * s;
        float side = (wide ? 420 : 300) * s;
        float width = w - 2 * margin - side - gap;

        window(from, bottom);
        float y = from - scroll;
        for (int i = 0; i < all.size(); i++, y += ROW * s) if (y < bottom && y + ROW * s > from) row(all.get(i), margin, y, width, arrive(i), now);
        noWindow();
        float content = y + scroll - from;
        furthest = Math.max(0, content - (bottom - from));
        rail(margin + width + 18 * s, from, bottom, content);

        float x = margin + width + gap;
        Type label = Style.LABEL.at(s);
        Type small = Style.BODY.at(s);
        ink.text(label, t("Sua tarefa", "Your own task"), x, from + 6 * s, Colors.argb(1, Colors.DIM));
        field("add", "", t("Escreva e aperte Enter", "Type and press Enter"), x, from + 20 * s, side, LONGEST, text -> {
            String task = text.strip();
            if (task.isEmpty() || c.dailyTasks.contains(task)) return;
            c.dailyTasks.add(task);
            c.save();
        });
        y = from + 104 * s;
        List<Clocks.Wait> ready = c.clocks ? Clocks.mine(now).stream().filter(e -> e.ready(now)).toList() : List.of();
        if (ready.isEmpty()) return;
        ink.text(label, t("Pronto para pegar", "Ready to collect"), x, y, Colors.argb(1, Colors.DIM));
        y += 32 * s;
        for (Clocks.Wait e : ready) {
            if (y > bottom) break;
            ink.text(small, small.fit(e.name(), side), x, y, Colors.argb(1, Colors.READY));
            y += 28 * s;
        }
    }

    private void row(Task task, float x, float y, float width, float in, long now) {
        Type text = Style.ROW.at(s);
        Type value = Style.VALUE.at(s);
        float height = ROW * s;
        String go = t("Ir", "Go");
        String gone = t("Apagar", "Remove");
        boolean pillShown = task.own() || task.ready() && !task.command().isEmpty();
        float button = pillShown ? pillWidth(task.own() ? gone : go) + 14 * s : 0;
        boolean over = spot("task:" + task.id(), x, y, width - button, height, () -> {
            Daily.flip(Notes.book(), task, System.currentTimeMillis());
        });
        ink.fade(in);
        float size = 16 * s;
        float middle = y + height / 2;
        ink.ring(x, middle - size / 2, size, size, size / 2, line(), Colors.argb(task.ready() ? (over ? 1 : 0.5) : 0.25, Colors.WHITE));
        if (!task.ready()) ink.round(x + 4 * s, middle - size / 2 + 4 * s, size - 8 * s, size - 8 * s, (size - 8 * s) / 2, Colors.argb(1, Colors.READY));
        String right = !task.ready() ? t("volta em ", "back in ") + SkyTime.clock(task.back() - now) : task.of() > 1 ? task.done() + "/" + task.of() : "";
        float end = x + width - button;
        ink.text(value, right, end - value.width(right), middle + 6 * s, Colors.argb(1, task.ready() ? Colors.WHITE : Colors.DIM));
        float left = x + size + 18 * s;
        ink.text(text, text.fit(task.name(), end - value.width(right) - 24 * s - left), left, middle + 6 * s, Colors.argb(task.ready() ? 1 : 0.5, Colors.WHITE));
        ink.rect(x, y + height - line(), width, line(), Colors.argb(over ? 0.4 : 0.1, Colors.WHITE));
        ink.fade(1);
        if (task.own()) pill("remove:" + task.name(), gone, x + width - button + 14 * s, middle - 14 * s, button - 14 * s, 28 * s, false, () -> {
            Config c = PaivaPack.config();
            c.dailyTasks.remove(task.name());
            c.save();
            Daily.forget(Notes.book(), task.name());
        });
        else if (pillShown) pill("go:" + task.id(), go, x + width - button + 14 * s, middle - 14 * s, button - 14 * s, 28 * s, false, () -> {
            onClose();
            KeyCommands.send(task.command());
        });
    }
}
