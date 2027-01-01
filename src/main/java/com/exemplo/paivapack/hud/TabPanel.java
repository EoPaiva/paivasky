package com.exemplo.paivapack.hud;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Legacy;
import com.exemplo.paivapack.core.MarkStyle;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.Size;
import com.exemplo.paivapack.core.TabGrid;
import com.exemplo.paivapack.core.TabGrid.Cell;
import com.exemplo.paivapack.mixin.PlayerTabAccessor;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Kit;
import com.exemplo.paivapack.world.GameText;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.scores.PlayerTeam;

/**
 * A lista do Tab como a do Hypixel: a letra do jogo, as faixas, as colunas e os textos em volta. Muda só o que atrapalha nela: nenhum texto passa
 * por cima do outro, o rosto fica só em quem é jogador e as barras de conexão, que o Hypixel sempre manda cheias, saem.
 */
public final class TabPanel {
    /** As medidas do jogo, em pontos da letra dele. */
    private static final int STEP = 9;
    private static final int CELL = 8;
    private static final int FACE = 9;
    private static final int GAP = 5;
    private static final int TOP = 10;
    private static final int EDGE = 6;
    /** O quanto o título e o fim do texto ficam longe da borda da faixa. */
    private static final int ROOM = 3;

    private static List<List<Cell>> columns = List.of();
    private static List<Component> lines = List.of();
    private static List<PlayerInfo> players = List.of();
    private static Component header;
    private static Component footer;
    private static boolean changed = true;

    // O último arranjo
    private static int drawnWidth;
    private static int drawnHeight;
    /** Quantos pontos da tela vale um ponto da letra. */
    private static float dot;
    private static int[] wide = {};
    private static int left;
    private static int width;
    private static int rows;
    private static List<FormattedCharSequence> above = List.of();
    private static List<FormattedCharSequence> below = List.of();

    private TabPanel() { }

    public static void register() {
        Config c = PaivaPack.config();
        SkyBlock.onRead(() -> { if (c.cleanTab && Minecraft.getInstance().options.keyPlayerList.isDown()) read(); });
        HudElementRegistry.replaceElement(VanillaHudElements.PLAYER_LIST, before -> (g, delta) -> {
            if (!c.cleanTab || !SkyBlock.active() || !Minecraft.getInstance().options.keyPlayerList.isDown()) {
                columns = List.of();
                Hud.behind(null);
                before.extractRenderState(g, delta);
                return;
            }
            if (columns.isEmpty()) read();
            draw(g);
        });
    }

    private static void read() {
        players = SkyBlock.tabPlayers();
        List<String> plain = new ArrayList<>(players.size());
        List<Component> shown = new ArrayList<>(players.size());
        for (PlayerInfo i : players) {
            Component name = i.getTabListDisplayName() == null ? PlayerTeam.formatNameForTeam(i.getTeam(), Component.literal(i.getProfile().name())) : GameText.tab(i.getTabListDisplayName());
            plain.add(Texts.plain(name));
            shown.add(name);
        }
        columns = TabGrid.of(plain);
        // O título vem com espaços para parecer no meio; aqui ele fica mesmo
        for (List<Cell> c : columns) if (c.getFirst().kind() == TabGrid.Kind.TITLE) shown.set(c.getFirst().at(), Component.literal(Legacy.trim(Texts.coded(Texts.clean(shown.get(c.getFirst().at()))))));
        lines = shown;
        PlayerTabAccessor tab = (PlayerTabAccessor) Minecraft.getInstance().gui.hud.getTabList();
        boolean pages = PaivaPack.config().tabPages;
        header = pages ? GameText.tabPage(tab.paivapack$header()) : null;
        footer = pages ? GameText.tabPage(tab.paivapack$footer()) : null;
        changed = true;
    }

    private static int lead(Cell c) { return c.kind() == TabGrid.Kind.PLAYER && PaivaPack.config().tabHeads ? FACE : 0; }

    private static void arrange(Font font, int w, int h) {
        int[] needs = new int[columns.size()];
        rows = 0;
        for (int i = 0; i < needs.length; i++) {
            rows = Math.max(rows, columns.get(i).size());
            for (Cell c : columns.get(i)) needs[i] = Math.max(needs[i], lead(c) + font.width(lines.get(c.at())) + ROOM);
        }
        float most = Math.max(1, Minecraft.getInstance().getWindow().getGuiScale() * (float) (PaivaPack.config().size(Size.TAB) * PaivaPack.config().mark(Kind.TAB).letters));
        // Cada ponto da letra em pontos inteiros da tela: fora disso ela fica torta. Só em uma tela muito pequena não há como
        for (dot = Math.round(most); dot > 1 && !fits(font, needs, w, h); dot--) { }
        if (dot < 2 && most >= 2) for (dot = 1.9F; dot > 1 && !fits(font, needs, w, h); dot -= 0.1F) { }
        fits(font, needs, w, h);
    }

    /** Arruma tudo com a letra deste tamanho. @return se coube na tela */
    private static boolean fits(Font font, int[] needs, int w, int h) {
        int screen = (int) (w / dot);
        int gaps = (needs.length - 1) * GAP;
        wide = TabGrid.widths(needs, screen - 2 * EDGE - gaps);
        int list = Arrays.stream(wide).sum() + gaps;
        above = header == null ? List.of() : font.split(header, screen - 50);
        below = footer == null ? List.of() : font.split(footer, screen - 50);
        width = list;
        for (FormattedCharSequence l : above) width = Math.max(width, font.width(l));
        for (FormattedCharSequence l : below) width = Math.max(width, font.width(l));
        left = (screen - width) / 2;
        return list <= screen - 2 * EDGE && (TOP + tall() + 2) * dot <= h;
    }

    private static int tall() { return (above.isEmpty() ? 0 : above.size() * STEP + 1) + rows * STEP + (below.isEmpty() ? 0 : below.size() * STEP + 1); }

    private static void draw(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        int w = mc.getWindow().getWidth();
        int h = mc.getWindow().getHeight();
        if (changed || w != drawnWidth || h != drawnHeight) {
            changed = false;
            drawnWidth = w;
            drawnHeight = h;
            arrange(font, w, h);
            Hud.behind(new float[] {(left - 1) * dot, (TOP - 1) * dot, (left + width + 1) * dot, (TOP + tall()) * dot});
        }
        MarkStyle look = PaivaPack.config().mark(Kind.TAB);
        double fade = PaivaPack.config().fade(Size.TAB);
        int text = Colors.argb(fade * look.line, Colors.WHITE);
        int cell = Colors.argb(fade * 0.13, look.color(Colors.MOON));
        float unit = dot / mc.getWindow().getGuiScale();
        g.pose().pushMatrix();
        g.pose().scale(unit, unit);
        g.fill(left - 1, TOP - 1, left + width + 1, TOP + tall(), Colors.argb(fade * look.fill, Kit.back()));
        int y = TOP;
        if (!above.isEmpty()) y = page(g, font, above, y, text) + 1;
        int x = left + (width - Arrays.stream(wide).sum() - (wide.length - 1) * GAP) / 2;
        for (int i = 0; i < wide.length; i++) {
            List<Cell> column = columns.get(i);
            for (int r = 0; r < rows; r++) {
                int at = y + r * STEP;
                g.fill(x, at, x + wide[i], at + CELL, cell);
                if (r >= column.size() || column.get(r).kind() == TabGrid.Kind.EMPTY) continue;
                Cell c = column.get(r);
                Component line = lines.get(c.at());
                if (lead(c) > 0) PlayerFaceExtractor.extractRenderState(g, players.get(c.at()).getSkin(), x, at, 8, text);
                g.text(font, line, c.kind() == TabGrid.Kind.TITLE ? x + (wide[i] - font.width(line)) / 2 : x + lead(c) + (lead(c) > 0 ? 1 : 2), at, text, true);
            }
            x += wide[i] + GAP;
        }
        if (!below.isEmpty()) page(g, font, below, y + rows * STEP + 1, text);
        g.pose().popMatrix();
    }

    /** @return onde o texto acaba */
    private static int page(GuiGraphicsExtractor g, Font font, List<FormattedCharSequence> page, int y, int color) {
        for (FormattedCharSequence l : page) {
            g.text(font, l, left + (width - font.width(l)) / 2, y, color, true);
            y += STEP;
        }
        return y;
    }

    /** Para os testes: as colunas, sem as cores, e o que vai em volta. */
    public static String tab() {
        StringBuilder all = new StringBuilder();
        for (List<Cell> c : columns) all.append(c.stream().map(k -> Texts.plain(lines.get(k.at())).strip()).toList());
        return all + " " + (header == null ? "" : Texts.plain(header)) + (footer == null ? "" : Texts.plain(footer));
    }

    /** Para os testes: quantos rostos são desenhados. */
    public static int heads() { return (int) columns.stream().flatMap(List::stream).filter(c -> lead(c) > 0).count(); }

    /** Para os testes: o tamanho da letra, e quantas linhas não cabem na coluna delas. */
    public static float[] fit() {
        Font font = Minecraft.getInstance().font;
        int over = 0;
        for (int i = 0; i < wide.length; i++) for (Cell c : columns.get(i)) if (lead(c) + font.width(lines.get(c.at())) > wide[i]) over++;
        return new float[] {dot, over, (left - 1) * dot, (left + width + 1) * dot, (TOP + tall()) * dot};
    }
}
