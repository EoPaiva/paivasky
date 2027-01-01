package com.exemplo.paivapack.paint;

import com.exemplo.paivapack.PaivaPack;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/**
 * O visual das telas do PaivaSky: a noite roxa do logo, violeta no que está ligado, a cor da lua no que está escolhido e ouro só na estrela.
 * As medidas são em unidades do desenho, vezes {@link #unit}. A organização e os desenhos de pontos vêm do sb-ui-kit (MIT, SB Mod Menu).
 */
public final class Kit {
    public static final int SCRIM = 0x70070312;
    public static final int GLASS = 0xF5120926;
    /** O que abre por cima da janela. */
    public static final int MENU = 0xFF261548;
    /** O fundo da coluna de detalhes. */
    public static final int PANE = 0xFF0D061C;
    /** O clarão no alto da janela. */
    private static final int DAWN = 0x8A2E1A5C;
    public static final int RIM = 0xB36D43D6;
    /** O fundo dos quadros sobre o jogo: quase neutro, para a cor ficar com o assunto. */
    public static final int NIGHT = 0x0D0A14;
    public static final int RECESS = 0x66060210;
    public static final int FIELD = 0x8C070312;
    public static final int LINE = 0x1FC9B8FF;
    public static final int EDGE = 0x40C9B8FF;
    public static final int SELECTED = 0x4D6D43D6;
    public static final int CONTROL = 0x1FC9B8FF;
    public static final int CONTROL_HOVER = 0x3DC9B8FF;
    public static final int TEXT = 0xFFF1ECFF;
    public static final int SOFT = 0xFFC2B5E0;
    public static final int FAINT = 0xFF978ABA;
    public static final int VIOLET = 0xFF7D52EA;
    public static final int ACCENT = 0xFFC9B8FF;
    public static final int ON_ACCENT = 0xFF120926;
    public static final int ACCENT_WASH = 0x4D7D52EA;
    public static final int GOLD = 0xFFFFC95C;
    public static final int WARN = 0xFFFF8F86;
    /** Os cantos da janela e das peças dentro dela. */
    private static final float ROUND = 8;
    private static final float SOFTLY = 4;
    /** Até onde desce o clarão. */
    private static final float GLOW = 96;
    /** Altura das maiúsculas da Inter: com ela, o texto fica no meio da linha. */
    private static final float CAPS = 0.727F;
    /** Em quantas faixas uma cor vira outra. */
    private static final int STEPS = 12;

    /** Um desenho feito de pontos do menu: "#" é um ponto cheio. */
    public enum Glyph {
        UP("..#..", ".###.", "##.##"), DOWN("##.##", ".###.", "..#.."), RIGHT("##..", ".##.", "..##", ".##.", "##.."), LEFT("..##", ".##.", "##..", ".##.", "..##"), CROSS("#...#", ".#.#.", "..#..", ".#.#.", "#...#"),
        CHECK("....#", "#..##", "####.", ".##.."), PLUS("..#..", "..#..", "#####", "..#..", "..#.."),
        STAR("...#...", "..###..", "#######", ".#####.", "..###..", ".##.##.", ".#...#."),
        SEARCH("..###....", ".#...#...", "#.....#..", "#.....#..", "#.....#..", ".#...#...", "..###.#..", ".......#.", "........#"),
        AIM("....#....", "..#####..", ".#..#..#.", ".#.....#.", "###...###", ".#.....#.", ".#..#..#.", "..#####..", "....#...."),
        BOLT("..##.", ".##..", "#####", "..##.", ".##..", "#....");

        final int wide;
        final int tall;
        /** De cada traço deitado: esquerda, linha e comprimento. */
        final int[] runs;

        Glyph(String... rows) {
            wide = rows[0].length();
            tall = rows.length;
            var found = java.util.stream.IntStream.builder();
            for (int y = 0; y < tall; y++) {
                for (int x = 0; x < wide; x++) {
                    int from = x;
                    while (x < wide && rows[y].charAt(x) == '#') x++;
                    if (x > from) found.add(from).add(y).add(x - from);
                }
            }
            runs = found.build().toArray();
        }
    }

    public final Ink ink;
    private float unit = 2;
    /** Um ponto do desenho, em pontos da tela. */
    private int block = 2;

    public Kit() { this(new Ink()); }

    /** @param ink a tinta de quem já está desenhando outra coisa */
    public Kit(Ink ink) { this.ink = ink; }

    public void start(float unit) {
        size(unit);
        ink.start();
    }

    /** Muda a medida sem apagar o que já foi desenhado. */
    public void size(float unit) {
        this.unit = unit;
        block = Math.max(1, Math.round(unit));
    }

    public float unit() { return unit; }

    /** Um ponto do desenho, em unidades. */
    public float block() { return block / unit; }

    private int px(float at) { return Math.round(at * unit); }

    public void clip(float x, float y, float w, float h) { ink.clip(px(x), px(y), px(x + w) - px(x), px(y + h) - px(y)); }

    // ---- cores

    public static int faded(int argb, float alpha) { return Math.round((argb >>> 24) * Math.clamp(alpha, 0, 1)) << 24 | argb & 0xFFFFFF; }

    public static int mix(int a, int b, float t) {
        int out = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int from = a >>> shift & 255;
            out |= Math.round(from + ((b >>> shift & 255) - from) * t) << shift;
        }
        return out;
    }

    // ---- formas, sempre em pontos inteiros da tela

    private void fill(int left, int top, int right, int bottom, int argb) { ink.rect(left, top, right - left, bottom - top, argb); }

    public void box(float x, float y, float w, float h, int argb) { fill(px(x), px(y), Math.max(px(x) + 1, px(x + w)), Math.max(px(y) + 1, px(y + h)), argb); }

    /** Uma peça de cantos lisos; as baixas viram pílula. */
    public void plate(float x, float y, float w, float h, int argb) { if (argb >>> 24 != 0) ink.round(px(x), px(y), px(x + w) - px(x), px(y + h) - px(y), SOFTLY * unit, argb); }

    public void border(float x, float y, float w, float h, int argb) {
        if (argb >>> 24 != 0) ink.ring(px(x), px(y), px(x + w) - px(x), px(y + h) - px(y), SOFTLY * unit, Math.max(1, block / 2), argb);
    }

    /** Toda superfície que flutua: a noite, com o clarão roxo descendo do alto. */
    public void window(float x, float y, float w, float h, int ground, float alpha) {
        int l = px(x), t = px(y), wide = px(x + w) - l, tall = px(y + h) - t;
        int r = Math.min(Math.round(ROUND * unit), Math.min(wide, tall) / 2);
        ink.round(l, t, wide, tall, r, faded(ground, alpha));
        int down = Math.min(px(GLOW), tall - r);
        for (int row = 0; row < down;) {
            int next = row < r ? row + 1 : Math.min(down, row + Math.max(1, down / 32));
            double up = r - row - 0.5;
            int in = row < r ? (int) Math.ceil(r - Math.sqrt(r * (double) r - up * up)) : 0;
            float left = 1 - row / (float) down;
            fill(l + in, t + row, l + wide - in, t + next, faded(DAWN, alpha * left * left));
            row = next;
        }
        ink.ring(l, t, wide, tall, r, Math.max(1, block / 2), faded(RIM, alpha));
    }

    /** Os quadros sobre o jogo têm moldura e a cor do assunto; desligado, são só escuros. */
    public static boolean themed() { return PaivaPack.config().panelFrame; }

    /** O fundo de um quadro flutuante, sem a transparência. */
    public static int back() { return themed() ? NIGHT : Colors.BLACK; }

    /** Um quadro flutuante, em pontos da tela. @param dark quanto ele cobre quando a moldura está desligada */
    public static void sheet(Ink ink, float x, float y, float w, float h, float r, double dark) {
        if (themed()) card(ink, x, y, w, h, r, Math.max(dark, PaivaPack.config().panelGlass));
        else ink.round(x, y, w, h, r, Colors.argb(dark, Colors.BLACK));
    }

    /** Um quadro sobre o jogo: fundo escuro e uma linha fina em volta. */
    public static void card(Ink ink, float x, float y, float w, float h, float r, double alpha) {
        if (alpha <= 0) return;
        float round = r / 2;
        ink.round(x, y, w, h, round, Colors.argb(alpha, NIGHT));
        ink.ring(x, y, w, h, round, 1, RIM);
    }

    /** O interruptor. @param at de 0, desligado, a 1 */
    public void toggle(float x, float y, float at, boolean over) {
        plate(x, y, 20, 11, mix(FIELD, VIOLET, at));
        border(x, y, 20, 11, over ? faded(ACCENT, 0.8F) : faded(EDGE, 1 - at));
        plate(x + 2 + 9 * at, y + 2, 7, 7, mix(FAINT, TEXT, at));
    }

    /** Uma linha cheia até um ponto. @param pin com a bola de quem se arrasta */
    public void track(float x, float y, float w, float part, boolean pin, boolean over) {
        plate(x, y, w, 3, CONTROL_HOVER);
        if (part > 0) plate(x, y, Math.max(3, w * part), 3, pin ? ACCENT : VIOLET);
        float size = over ? 9 : 7;
        if (pin) plate(x + (w - 7) * part + 3.5F - size / 2, y + 1.5F - size / 2, size, size, TEXT);
    }

    /** O fim de uma lista que continua: some no fundo em vez de ser cortado. */
    public void fadeOut(float x, float y, float w, float h, int ground, float strength, boolean up) {
        int t = px(y), b = px(y + h);
        for (int i = 0; i < STEPS; i++) {
            float part = (i + 0.5F) / STEPS;
            fill(px(x), t + (b - t) * i / STEPS, px(x + w), t + (b - t) * (i + 1) / STEPS, faded(ground, strength * (up ? 1 - part : part)));
        }
    }

    /** @param cx o meio do desenho */
    public void glyph(Glyph g, float cx, float cy, int argb) {
        int left = Math.round(cx * unit - g.wide * block / 2F), top = Math.round(cy * unit - g.tall * block / 2F);
        for (int i = 0; i < g.runs.length; i += 3) {
            int x = left + g.runs[i] * block, y = top + g.runs[i + 1] * block;
            fill(x, y, x + g.runs[i + 2] * block, y + block, argb);
        }
    }

    /** O mesmo desenho em pontos da tela, com um contorno escuro para aparecer em cima de qualquer item. */
    public static void badge(Ink ink, Glyph g, int right, int top, int block, int argb) {
        int left = right - g.wide * block, edge = Math.max(1, block / 2), dark = (argb >>> 24) * 4 / 5 << 24;
        for (int pass = 0; pass < 2; pass++) for (int i = 0; i < g.runs.length; i += 3) {
            int x = left + g.runs[i] * block, y = top + g.runs[i + 1] * block, e = pass == 0 ? edge : 0;
            ink.rect(x - e, y - e, g.runs[i + 2] * block + 2 * e, block + 2 * e, pass == 0 ? dark : argb);
        }
    }

    /** Um item do jogo, em pontos da tela. */
    public static void item(GuiGraphicsExtractor g, ItemStack stack, float left, float top, float size, float gui) {
        g.pose().pushMatrix();
        g.pose().translate(left / gui, top / gui);
        g.pose().scale(size / gui / 16);
        g.item(stack, 0, 0);
        g.pose().popMatrix();
    }

    // ---- texto

    private Type type(float size, boolean bold) { return Type.get(bold ? Type.Family.BOLD : Type.Family.REGULAR, Math.max(11, Math.round(size * unit)), 0); }

    public float width(String text, float size, boolean bold) { return type(size, bold).width(text) / unit; }

    /** @param y o alto da linha; as maiúsculas ficam no meio dela. @return a largura */
    public float text(String text, float x, float y, int argb, float size, boolean bold) {
        ink.text(type(size, bold), text, px(x), Math.round((y + size * (1 + CAPS) / 2) * unit), argb);
        return width(text, size, bold);
    }

    /** O mesmo, cortado com reticências para caber. */
    public float label(String text, float x, float y, float room, int argb, float size, boolean bold) { return text(fit(text, room, size, bold), x, y, argb, size, bold); }

    public String fit(String text, float room, float size, boolean bold) { return type(size, bold).fit(text, room * unit + 0.5F); }

    public List<String> wrap(String text, float room, float size, boolean bold) { return type(size, bold).wrap(text, room * unit); }

    /** Um texto em várias linhas. @return a altura */
    public float paragraph(String text, float x, float y, float room, int argb, float size, boolean bold) {
        List<String> lines = wrap(text, room, size, bold);
        for (int i = 0; i < lines.size(); i++) text(lines.get(i), x, y + i * (size + 2.5F), argb, size, bold);
        return lines.size() * (size + 2.5F);
    }
}
