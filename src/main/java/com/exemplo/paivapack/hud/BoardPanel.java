package com.exemplo.paivapack.hud;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.BoardView;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.paint.Atlas;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.SkyBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** O placar do SkyBlock e a lista do Tab, com a letra e o espaço do resto do mod. */
public final class BoardPanel {
    private record Entry(String label, String value, int color, boolean head) { }

    private static final int GOLD = 0xFFD58A;
    private static final float LINE = 21;
    private static final float GAP = 38;
    private static final int COLUMN = 24;
    private static final float WIDEST = 330;
    /** Quem segura o Tab está lendo só isso. */
    private static final float BIG = 1.2F;
    /** O respiro antes de cada seção, em linhas. */
    private static final float SPACE = 0.6F;
    private static final Pattern PLAYER = Pattern.compile("\\[(\\d+)] (.+)");
    private static final Pattern PAIR = Pattern.compile("([^:]{1,30}): (.+)");
    private static final Ink ink = new Ink();
    private static List<List<Entry>> columns = List.of();
    private static boolean changed = true;
    private static int drawnWidth;
    private static int drawnHeight;
    private static int drawnWith = -1;

    private BoardPanel() { }

    static boolean board() { return PaivaPack.config().cleanBoard && SkyBlock.active(); }

    public static void register() {
        Config c = PaivaPack.config();
        Hud.addFirst(new Panel("placar", "SkyBlock", "SkyBlock", Stack.Side.RIGHT, () -> c.cleanBoard, BoardPanel::rows, () -> List.of(
                Row.of("Late Winter 4th", "10:30pm"), Row.text("Village"), Row.of("Purse", "1,234,567", GOLD), Row.of("Bits", "3,200"))));
        SkyBlock.onRead(() -> { if (c.cleanTab && Minecraft.getInstance().options.keyPlayerList.isDown()) read(); });
        HudElementRegistry.replaceElement(VanillaHudElements.PLAYER_LIST, before -> (g, delta) -> {
            if (!c.cleanTab || !SkyBlock.active() || !Minecraft.getInstance().options.keyPlayerList.isDown()) {
                columns = List.of();
                before.extractRenderState(g, delta);
                return;
            }
            if (columns.isEmpty()) read();
            draw(g);
        });
    }

    private static List<Row> rows() {
        if (!board()) return List.of();
        List<Row> rows = new ArrayList<>();
        for (BoardView.Line line : BoardView.of(SkyBlock.board())) {
            boolean coins = line.label().equals("Purse") || line.label().equals("Piggy");
            rows.add(line.value().isEmpty() ? Row.text(line.label(), soft(SkyBlock.boardText().get(line.at()))) : Row.of(line.label(), line.value(), coins ? GOLD : Colors.WHITE));
        }
        return rows;
    }

    /** A cor que o servidor deu, clara o bastante para ler sem caixa atrás. */
    private static int soft(Component text) {
        int most = 0;
        int color = Colors.WHITE;
        for (Component part : text.toFlatList()) {
            int length = part.getString().strip().length();
            if (length <= most) continue;
            most = length;
            color = part.getStyle().getColor() == null ? Colors.WHITE : part.getStyle().getColor().getValue();
        }
        int mixed = 0;
        for (int shift = 16; shift >= 0; shift -= 8) mixed |= Math.round((color >> shift & 255) * 0.5F + 127.5F) << shift;
        return mixed;
    }

    // ---- Tab

    private static void read() {
        List<List<Entry>> sections = new ArrayList<>();
        for (Component name : SkyBlock.tabText()) {
            String raw = name.getString();
            String text = BoardView.clean(raw);
            if (text.isEmpty() || text.equals("Info")) continue;
            Matcher player = PLAYER.matcher(text);
            boolean head = !raw.startsWith(" ") && !player.matches() || text.startsWith("Players (");
            // O título dos jogadores se repete em cada coluna do jogo
            if (text.startsWith("Players (") && sections.stream().anyMatch(s -> s.getFirst().label.startsWith("Players ("))) continue;
            if (head || sections.isEmpty()) sections.add(new ArrayList<>());
            Matcher pair = PAIR.matcher(text);
            Entry entry = player.matches() ? new Entry(player.group(2), player.group(1), soft(name), false)
                    : pair.matches() ? new Entry(pair.group(1), pair.group(2), soft(name), head)
                    : new Entry(head ? text.replaceFirst(":$", "") : text, "", head ? Colors.WHITE : soft(name), head);
            sections.getLast().add(entry);
        }
        List<List<Entry>> fresh = new ArrayList<>();
        fresh.add(new ArrayList<>());
        for (List<Entry> section : sections) {
            if (!fresh.getLast().isEmpty() && fresh.getLast().size() + Math.min(section.size(), 6) > COLUMN) fresh.add(new ArrayList<>());
            for (Entry e : section) {
                if (fresh.getLast().size() >= COLUMN) fresh.add(new ArrayList<>());
                fresh.getLast().add(e);
            }
        }
        changed |= !fresh.equals(columns);
        columns = fresh;
    }

    private static void draw(GuiGraphicsExtractor g) {
        var window = Minecraft.getInstance().getWindow();
        int w = window.getWidth();
        int h = window.getHeight();
        if (changed || w != drawnWidth || h != drawnHeight || drawnWith != Atlas.generation()) {
            changed = false;
            drawnWidth = w;
            drawnHeight = h;
            ink.start();
            drawnWith = Atlas.generation();
            float s = Math.min(Ink.scale() * BIG, h * 0.9F / (COLUMN * LINE * 1.25F));
            Type label = Style.DETAIL.at(s);
            Type value = Style.VALUE.at(s);
            float[] wide = new float[columns.size()];
            float all = -GAP * s;
            for (int i = 0; i < wide.length; i++) {
                for (Entry e : columns.get(i)) wide[i] = Math.max(wide[i], (e.head ? value : label).width(e.label) + (e.value.isEmpty() ? 0 : 22 * s + value.width(e.value)));
                wide[i] = Math.min(wide[i], WIDEST * s);
                all += wide[i] + GAP * s;
            }
            float squeeze = Math.min(1, w * 0.94F / all);
            if (squeeze < 1) for (int i = 0; i < wide.length; i++) wide[i] = wide[i] * squeeze;
            float most = 1;
            for (List<Entry> c : columns) most = Math.max(most, c.size() + SPACE * c.stream().skip(1).filter(e -> e.head).count());
            float top = Math.max(h * 0.05F, h * 0.44F - most * LINE * s / 2);
            float x = (w - all * squeeze) / 2;
            ink.rect(0, 0, w, h, Colors.argb(0.84, Colors.BLACK));
            for (int i = 0; i < wide.length; i++) {
                float y = top;
                for (Entry e : columns.get(i)) {
                    y += LINE * s * (e.head && y > top ? 1 + SPACE : 1);
                    float room = wide[i];
                    if (!e.value.isEmpty()) {
                        String text = value.fit(e.value, room * 0.7F);
                        ink.text(value, text, x + wide[i] - value.width(text), y, Colors.argb(1, e.head ? Colors.WHITE : 0xD6D6D6));
                        room -= value.width(text) + 10 * s;
                    }
                    Type type = e.head ? value : label;
                    ink.text(type, type.fit(e.label, room), x, y, Colors.argb(1, e.value.isEmpty() || !e.head ? e.color : Colors.DIM));
                }
                x += wide[i] + GAP * s * squeeze;
            }
        }
        ink.show(g);
    }

    /** Para os testes. */
    public static String tab() { return columns.toString(); }
}
