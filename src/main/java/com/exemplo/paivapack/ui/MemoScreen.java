package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Memos;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.MemoWatch;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Os recados que o jogador deixou para ele mesmo, e quando cada um aparece. */
public final class MemoScreen extends InkScreen {
    private static final float ROW = 66;

    public MemoScreen() { super("PaivaSky", null); }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        List<Memos.Memo> all = List.copyOf(MemoWatch.memos().all());
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        float base = top + (tall ? 88 : 46) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, t("Recados", "Notes to self"), margin, base, Colors.WHITE);
        float fieldW = Math.min(420 * s, w * 0.46F);
        field("add", "", t("hub: vender pele", "hub: sell pelts"), w - margin - fieldW, base - 30 * s, fieldW, 40, text -> { if (!text.isBlank()) MemoWatch.write(text); });
        float from = base + (tall ? 52 : 34) * s;
        float bottom = h - (tall ? 56 : 24) * s;
        float width = w - 2 * margin;
        Type body = Style.BODY.at(s);
        if (all.isEmpty()) {
            float line = from + 22 * s;
            for (String l : body.wrap(t("Escreva o lugar, dois pontos e o recado: ele aparece quando você chegar lá. Vale hub, ilha, jardim, minas, dungeon, crimson, rift e as outras ilhas. Sem lugar, aparece na próxima vez que você jogar.",
                    "Write the place, a colon and the note: it shows when you get there. Use hub, island, garden, mines, dungeon, crimson, rift or any other island. Without a place, it shows the next time you play."), Math.min(width, 640 * s))) {
                ink.text(body, l, margin, line, Colors.argb(1, Colors.DIM));
                line += 25 * s;
            }
            furthest = 0;
            return;
        }
        window(from, bottom);
        float y = from - scroll;
        Type name = Style.ROW.at(s);
        String done = t("Feito", "Done");
        for (int i = 0; i < all.size(); i++) {
            Memos.Memo m = all.get(i);
            if (y < bottom && y + ROW * s > from) {
                ink.fade(arrive(i));
                float at = margin + width - pillWidth(done);
                pill("done:" + i, done, at, y + 19 * s, pillWidth(done), 28 * s, false, () -> MemoWatch.remove(m));
                ink.text(name, name.fit(m.text, at - margin - 24 * s), margin, y + 28 * s, 0xFFFFFFFF);
                ink.text(body, body.fit(MemoWatch.when(m), at - margin - 24 * s), margin, y + 50 * s, Colors.argb(1, Colors.DIM));
                ink.rect(margin, y + ROW * s - line(), width, line(), Colors.argb(0.1, Colors.WHITE));
                ink.fade(1);
            }
            y += ROW * s;
        }
        noWindow();
        float content = all.size() * ROW * s;
        furthest = Math.max(0, content - (bottom - from));
        rail(margin + width + 20 * s, from, bottom, content);
    }
}
