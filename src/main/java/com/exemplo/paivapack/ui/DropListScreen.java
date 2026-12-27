package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.core.DropList;
import com.exemplo.paivapack.core.DropList.Got;
import com.exemplo.paivapack.core.DropList.Section;
import com.exemplo.paivapack.core.DropList.Thing;
import com.exemplo.paivapack.core.Rarity;
import com.exemplo.paivapack.inventory.ItemDrawer;
import com.exemplo.paivapack.inventory.OtherChests;
import com.exemplo.paivapack.inventory.PetPanel;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.Drops;
import com.exemplo.paivapack.world.RunCoach;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Os drops raros que existem: quais já vieram, quais faltam e o que um amigo tem. */
public final class DropListScreen extends InkScreen {
    private enum Show { ALL, MISSING, MINE }

    private static final float ROW = 54;
    private static final float HEAD = 58;
    private Map<Thing, Got> got = Map.of();
    /** Os que faltam, mas há um guardado: pode ter sido comprado, então só avisa. */
    private final Map<Thing, String> stored = new HashMap<>();
    private Show show = Show.ALL;
    private static ItemStack book;
    /** Nulo quando não há com quem comparar. */
    private Set<Thing> friend;
    private String said = "";

    public DropListScreen() {
        super("PaivaSky", null);
        read();
        for (Thing t : DropList.all()) {
            if (got.containsKey(t) || t.pet() || t.book()) continue;
            String page = OtherChests.where(t.name());
            if (page != null) stored.put(t, page);
        }
    }

    private void read() { got = DropList.got(Drops.log(), RunCoach.log().loot("", 0), Notes.book()); }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        String[] names = {t("Todos", "All"), t("Faltam", "Missing"), t("Tenho", "Mine")};
        float at = w - margin;
        for (int i = names.length - 1; i >= 0; i--) {
            Show one = Show.values()[i];
            at -= pillWidth(names[i]);
            pill("show:" + one, names[i], at, top - 20 * s, pillWidth(names[i]), 28 * s, show == one, () -> {
                show = one;
                scroll = scrollTo = 0;
                enter();
            });
            at -= 10 * s;
        }
        float base = top + (tall ? 88 : 46) * s;
        int all = (int) DropList.all().stream().filter(this::listed).count();
        title(tall ? Style.TITLE : Style.TITLE_SMALL, got.size() + t(" de ", " of ") + all + " drops", margin, base, Colors.WHITE);
        Type body = Style.BODY.at(s);
        float y = base + (tall ? 40 : 26) * s;
        float x = word("copy", t("Copiar meu código", "Copy my code"), margin, y, false, this::copy) + 28 * s;
        x = word("compare", friend == null ? t("Comparar com um amigo", "Compare with a friend") : t("Parar de comparar", "Stop comparing"), x, y, friend != null, this::compare) + 28 * s;
        String story = !said.isEmpty() ? said : friend != null ? versus()
                : t("Marca sozinho quando cai. O que veio antes, clique para marcar.", "Marks itself when it drops. Click to mark what came before.");
        ink.text(body, body.fit(story, w - margin - x), x, y, Colors.argb(1, Colors.DIM));
        float from = y + (tall ? 26 : 14) * s;
        list(margin, from, w - 2 * margin, h - (tall ? 56 : 22) * s);
    }

    private String versus() {
        long both = friend.stream().filter(got::containsKey).count();
        return t("Seu amigo tem " + friend.size() + ". Os dois têm " + both + ", só o amigo " + (friend.size() - both) + ", só você " + (got.size() - both) + ".",
                "Your friend has " + friend.size() + ". Both have " + both + ", only they have " + (friend.size() - both) + ", only you have " + (got.size() - both) + ".");
    }

    private void copy() {
        minecraft.keyboardHandler.setClipboard(DropList.code(got.keySet()));
        said = t("Código copiado. Mande para o seu amigo.", "Code copied. Send it to your friend.");
    }

    private void compare() {
        said = "";
        if (friend != null) {
            friend = null;
            return;
        }
        friend = DropList.read(minecraft.keyboardHandler.getClipboard());
        if (friend == null) said = t("Copie primeiro o código que seu amigo mandou.", "Copy the code your friend sent first.");
    }

    private boolean listed(Thing t) { return DropList.listed(t, got.keySet(), friend == null ? Set.of() : friend); }

    private void list(float x, float from, float width, float bottom) {
        int columns = Math.max(1, (int) (width / (340 * s)));
        float gap = 40 * s;
        float cell = (width - gap * (columns - 1)) / columns;
        window(from, bottom);
        float y = from - scroll;
        int order = 0;
        for (Section section : DropList.sections()) {
            List<Thing> open = section.things().stream().filter(this::listed).toList();
            List<Thing> things = open.stream().filter(t -> show == Show.ALL || got.containsKey(t) == (show == Show.MINE)).toList();
            if (things.isEmpty()) continue;
            float in = arrive(order++);
            if (y < bottom && y + HEAD * s > from) {
                Type head = Style.ROW.at(s);
                Type value = Style.VALUE.at(s);
                long mine = open.stream().filter(got::containsKey).count();
                String count = mine + t(" de ", " of ") + open.size();
                ink.fade(in);
                ink.text(head, section.title(), x, y + 40 * s, Colors.argb(1, Colors.WHITE));
                ink.text(value, count, x + width - value.width(count), y + 40 * s, Colors.argb(1, mine == open.size() ? Colors.READY : Colors.DIM));
                ink.rect(x, y + HEAD * s - line(), width, line(), Colors.argb(0.16, Colors.WHITE));
                ink.fade(1);
            }
            y += (HEAD + 6) * s;
            for (int i = 0; i < things.size(); i++) {
                float cy = y + i / columns * ROW * s;
                if (cy < bottom && cy + ROW * s > from) cell(things.get(i), x + i % columns * (cell + gap), cy, cell, in);
            }
            y += ((things.size() + columns - 1) / columns * ROW + 10) * s;
        }
        noWindow();
        if (order == 0) {
            Type body = Style.BODY.at(s);
            ink.text(body, show == Show.MINE ? t("Nenhum ainda. Quando cair um drop raro, ele aparece aqui.", "None yet. When a rare one drops, it shows up here.")
                    : t("Você já tem todos.", "You have them all."), x, from + 40 * s, Colors.argb(1, Colors.DIM));
        }
        float content = y + scroll - from;
        furthest = Math.max(0, content - (bottom - from));
        rail(x + width + 14 * s, from, bottom, content);
    }

    private void cell(Thing thing, float x, float y, float width, float in) {
        Type name = Style.ROW.at(s);
        Type detail = Style.DETAIL.at(s);
        Got mine = got.get(thing);
        // O que o mod viu cair não se desmarca
        boolean over = mine != null && !mine.hand() ? over(x, y, width, ROW * s) : spot("drop:" + thing.number(), x, y, width, ROW * s, () -> {
            DropList.mark(Notes.book(), thing, System.currentTimeMillis());
            read();
        });
        ink.fade(in);
        float size = 30 * s;
        ItemStack icon = icon(thing);
        if (!icon.isEmpty()) item(icon, x, y + (ROW * s - size) / 2, size, false);
        float text = x + size + 14 * s;
        float room = x + width - text;
        int color = mine == null ? Colors.DIM : thing.pet() ? Rarity.soft(thing.tier()) : Colors.WHITE;
        ink.text(name, name.fit(thing.name(), room), text, y + 24 * s, Colors.argb(over ? 1 : 0.9, over && mine == null ? Colors.WHITE : color));
        boolean good = friend == null ? mine != null : mine != null && friend.contains(thing);
        ink.text(detail, detail.fit(state(thing, mine), room), text, y + 43 * s, Colors.argb(good ? 1 : 0.8, good ? Colors.READY : Colors.DIM));
        ink.fade(1);
    }

    private String state(Thing thing, Got mine) {
        if (friend != null) {
            boolean theirs = friend.contains(thing);
            return mine != null ? theirs ? t("os dois têm", "you both have it") : t("só você tem", "only you have it") : theirs ? t("só o seu amigo tem", "only your friend has it") : t("falta para os dois", "you both lack it");
        }
        if (mine != null && mine.hand()) return t("marcado por você", "marked by you");
        if (mine != null) return (mine.times() > 1 ? mine.times() + "x, " : "") + DropScreen.ago(System.currentTimeMillis() - mine.when());
        String page = stored.get(thing);
        return page == null ? t("ainda não", "not yet") : t("há um guardado em ", "you keep one in ") + page;
    }

    static ItemStack icon(Thing thing) {
        if (thing.book()) return book == null ? book = new ItemStack(Items.ENCHANTED_BOOK) : book;
        if (thing.pet()) return PetPanel.find(thing.name());
        String id = ItemDrawer.id(thing.name());
        return id == null ? ItemStack.EMPTY : ItemDrawer.of(id);
    }
}
