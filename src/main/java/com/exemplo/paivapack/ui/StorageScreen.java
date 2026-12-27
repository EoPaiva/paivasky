package com.exemplo.paivapack.ui;

import com.exemplo.paivapack.world.Texts;
import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Search;
import com.exemplo.paivapack.core.Storage;
import com.exemplo.paivapack.inventory.OtherChests;
import com.exemplo.paivapack.inventory.StoragePreview;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/** Todas as páginas do Ender Chest e as mochilas em uma tela só, com busca. Mostra o que o jogador viu da última vez. */
public final class StorageScreen extends InkScreen {
    private static final int COLUMNS = 9;
    private static final float ROW = 46;
    private static String query = "";
    private boolean started;

    public StorageScreen() { super("PaivaSky", null); }

    /** /achar: a tela já aberta na busca. */
    public StorageScreen(String find) {
        this();
        query = find;
    }

    @Override
    protected void typed(String text) { query = text; }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        if (!started) {
            started = true;
            focus(query, 40, done -> { });
        }
        boolean tall = h / s >= 860;
        float margin = (w / s >= 1500 ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        float base = top + (tall ? 88 : 46) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, t("Guardado", "Storage"), margin, base, Colors.WHITE);
        float fieldW = Math.min(360 * s, w * 0.34F);
        field("find", query, t("Buscar item", "Search items"), w - margin - fieldW, base - 30 * s, fieldW, 40, text -> query = text);
        if (PaivaPack.config().idleItems) {
            String idle = t("Parados", "Idle");
            pill("idle", idle, w - margin - pillWidth(idle), top - 21 * s, pillWidth(idle), 28 * s, false, () -> minecraft.gui.setScreen(new IdleScreen()));
        }
        float from = base + 34 * s;
        float bottom = h - (tall ? 60 : 24) * s;
        Map<String, List<ItemStack>> pages = StoragePreview.all();
        List<Storage.Hit> island = PaivaPack.config().islandChests ? OtherChests.island(query) : List.of();
        if (pages.isEmpty() && island.isEmpty()) {
            furthest = 0;
            ink.text(Style.ROW.at(s), t("Abra o Storage e cada mochila uma vez para elas aparecerem aqui.", "Open your Storage and each backpack once to see them here."),
                    margin, from + 24 * s, Colors.argb(1, Colors.DIM));
            return;
        }
        float gap = 46 * s;
        float width = w - 2 * margin;
        int across = Math.max(1, (int) ((width + gap) / (330 * s + gap)));
        float page = (width - (across - 1) * gap) / across;
        float cell = page / COLUMNS;
        float[] ends = new float[across];
        boolean asking = !Search.isEmpty(query);
        window(from, bottom);
        int order = 0;
        for (var e : pages.entrySet()) {
            List<ItemStack> items = e.getValue();
            if (asking && items.stream().noneMatch(StorageScreen::matches)) continue;
            int at = 0;
            for (int i = 1; i < across; i++) if (ends[i] < ends[at] - 1) at = i;
            float in = arrive(order++);
            float x = margin + at * (page + gap);
            float y = from + ends[at] - scroll + (1 - in) * 12 * s;
            int rows = (items.size() + COLUMNS - 1) / COLUMNS;
            ink.fade(in);
            boolean over = spot("page:" + e.getKey(), x, y, page, 30 * s, () -> open(e.getKey()));
            Type head = Style.VALUE.at(s);
            ink.text(head, StoragePreview.label(e.getKey()), x, y + 21 * s, Colors.argb(1, over ? Colors.WHITE : 0xD0D0D0));
            String side = over ? t("Abrir", "Open") : items.stream().filter(i -> !i.isEmpty()).count() + "/" + items.size();
            ink.text(Style.DETAIL.at(s), side, x + page - Style.DETAIL.at(s).width(side), y + 21 * s, Colors.argb(1, over ? Colors.WHITE : Colors.DIM));
            for (int i = 0; i < items.size(); i++) {
                ItemStack item = items.get(i);
                float cx = x + i % COLUMNS * cell;
                float cy = y + 34 * s + i / COLUMNS * cell;
                if (cy > bottom || cy + cell < from) continue;
                boolean match = !asking || matches(item);
                boolean on = !item.isEmpty() && over(cx, cy, cell, cell);
                ink.round(cx + s, cy + s, cell - 2 * s, cell - 2 * s, 7 * s, Colors.argb(on ? 0.2 : asking && match && !item.isEmpty() ? 0.24 : 0.045, Colors.WHITE));
                if (item.isEmpty() || !match) continue;
                float size = cell * 0.72F;
                item(item, cx + (cell - size) / 2, cy + (cell - size) / 2, size, true);
                if (on) tip(item);
            }
            ends[at] += 34 * s + rows * cell + 30 * s;
        }
        ink.fade(1);
        float content = 0;
        for (float end : ends) content = Math.max(content, end);
        if (!island.isEmpty()) {
            ink.text(Style.VALUE.at(s), t("Na sua ilha", "On your island"), margin, from + content - scroll + 21 * s, Colors.argb(1, 0xD0D0D0));
            content += 34 * s;
            for (Storage.Hit hit : island) {
                chest(hit, margin, from + content - scroll, Math.min(width, 640 * s));
                content += ROW * s;
            }
            order++;
        }
        noWindow();
        furthest = Math.max(0, content - (bottom - from));
        if (order == 0) ink.text(Style.ROW.at(s), t("Nada guardado com esse nome.", "Nothing stored with that name."), margin, from + 24 * s, Colors.argb(1, Colors.DIM));
        rail(w - margin + 22 * s, from, bottom, content);
    }

    private void chest(Storage.Hit hit, float x, float y, float width) {
        String mark = t("Marcar", "Mark");
        float at = x + width - pillWidth(mark);
        pill("mark:" + hit.page(), mark, at, y + 8 * s, pillWidth(mark), 28 * s, false, () -> open(hit.page()));
        Type value = Style.VALUE.at(s);
        String count = hit.count() + "x";
        ink.text(value, count, at - 22 * s - value.width(count), y + 28 * s, 0xFFFFFFFF);
        ink.text(Style.ROW.at(s), StoragePreview.label(hit.page()), x, y + 28 * s, Colors.argb(1, Colors.WHITE));
        ink.rect(x, y + ROW * s - line(), width, line(), Colors.argb(0.1, Colors.WHITE));
    }

    private static boolean matches(ItemStack item) { return !item.isEmpty() && Search.matches(Texts.plain(item.getHoverName()), query); }

    private void open(String page) {
        onClose();
        OtherChests.go(page);
    }
}
