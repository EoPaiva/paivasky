package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.Clocks;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** O que já está pronto, o que ainda corre e os próximos eventos. */
public final class ClockScreen extends InkScreen {
    private static final float ROW = 40;
    private float y;

    public ClockScreen() { super("PaivaSky", null); }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        long now = System.currentTimeMillis();
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        List<Clocks.Wait> mine = Clocks.mine(now);
        long ready = mine.stream().filter(m -> m.ready(now)).count();
        float base = top + (tall ? 88 : 46) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, ready == 0 ? t("Esperando", "Waiting on") : ready + (ready == 1 ? t(" pronto", " ready") : t(" prontos", " ready")), margin, base, Colors.WHITE);
        float from = base + (tall ? 52 : 32) * s;
        float bottom = h - (tall ? 56 : 24) * s;
        float gap = (wide ? 110 : 48) * s;
        float side = (wide ? 420 : 300) * s;
        float width = w - 2 * margin - side - gap;

        window(from, bottom);
        y = from - scroll;
        if (mine.isEmpty()) empty(margin, width);
        int order = 0;
        for (Clocks.Wait wait : mine) row(wait, "mine:" + order, margin, width, arrive(order++), now, from, bottom);
        float content = y + scroll - from;
        noWindow();
        furthest = Math.max(0, content - (bottom - from));
        rail(margin + width + 18 * s, from, bottom, content);

        float x = margin + width + gap;
        ink.text(Style.LABEL.at(s), t("Eventos", "Events"), x, from + 6 * s, Colors.argb(1, Colors.DIM));
        y = from + 18 * s;
        order = 0;
        for (Clocks.Wait wait : Clocks.events(now)) row(wait, "event:" + order, x, side, arrive(order++), now, 0, h);
        Type small = Style.BODY.at(s);
        String how = t("/lembrar 10m texto cria um aviso", "/remind 10m text sets a reminder");
        ink.text(small, small.fit(how, side), x, y + 34 * s, Colors.argb(1, Colors.DIM));
    }

    private void empty(float x, float width) {
        Type body = Style.BODY.at(s);
        y += 22 * s;
        ink.text(Style.ROW.at(s), t("Nada correndo agora.", "Nothing running right now."), x, y, 0xFFFFFFFF);
        y += 32 * s;
        for (String l : body.wrap(t("Passe uma vez nas minas e no Garden. O mod guarda quando cada forja e cada fase da estufa acaba, e avisa em qualquer ilha.",
                "Visit the mines and the Garden once. The mod remembers when each forge and greenhouse stage ends, and tells you on any island."), Math.min(width, 560 * s))) {
            ink.text(body, l, x, y, Colors.argb(1, Colors.DIM));
            y += 25 * s;
        }
    }

    private void row(Clocks.Wait wait, String name, float x, float width, float in, long now, float from, float bottom) {
        float height = ROW * s;
        float at = y;
        y += height;
        if (at > bottom || at + height < from) return;
        Type text = Style.ROW.at(s);
        Type small = Style.BODY.at(s);
        boolean ready = wait.ready(now);
        boolean goes = !wait.command().isEmpty();
        boolean over = goes ? spot(name, x, at, width, height, () -> {
            onClose();
            KeyCommands.send(wait.command());
        }) : over(x, at, width, height);
        ink.fade(in);
        String right = over && goes ? t("Ir até lá", "Go there") : ready ? t("pronto", "ready") : SkyTime.clock(wait.at() - now);
        float line = at + 26 * s;
        float kind = wait.kind().isEmpty() ? 0 : Math.min(130 * s, width * 0.24F);
        ink.text(text, right, x + width - text.width(right), line, Colors.argb(1, over && goes ? Colors.WHITE : ready ? Colors.READY : Colors.WHITE));
        ink.text(small, small.fit(wait.kind(), kind), x, line, Colors.argb(1, Colors.DIM));
        ink.text(text, text.fit(wait.name(), width - kind - text.width(right) - 28 * s), x + kind + (kind > 0 ? 14 * s : 0), line, Colors.argb(over ? 1 : 0.86, Colors.WHITE));
        ink.rect(x, at + height - line(), width, line(), Colors.argb(over ? 0.4 : 0.1, Colors.WHITE));
        ink.fade(1);
    }
}
