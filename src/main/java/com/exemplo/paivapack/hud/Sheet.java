package com.exemplo.paivapack.hud;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Ease;
import com.exemplo.paivapack.core.Hsb;
import com.exemplo.paivapack.core.Layouts;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Kit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** A folha ao lado do editor, com os ajustes do que foi escolhido. Tudo muda na hora, à vista. As medidas são em unidades do {@link Kit}. */
public final class Sheet {
    /** A coluna que ela ocupa, com a folga em volta, nas medidas de {@link Ink#scale()}. */
    static final float WIDTH = 380;
    private static final float WIDE = WIDTH / 2;
    private static final float MARGIN = 6;
    private static final float PAD = 13;
    private static final float TOP = 34;
    private static final float LINE = 20;
    private static final float SLIDER = 28;
    private static final float HEAD = 22;
    private static final float FADE = 12;
    /** Prontas para clicar; a primeira posição da fila é a normal. */
    private static final int[] READY = {0xFFFFFF, 0xB4B4B4, 0x121116, 0x9BEFBE, 0x8FC0FF, 0xB79CFF, 0xFFB3D1, 0xFF8A8A, 0xFFC98A, 0xF4E08A};

    private interface Item {
        float tall();

        void draw(float y);
    }

    /** Um pedaço que recebe o mouse. O valor é a posição dentro dele, de 0 a 1. */
    private record Hit(String name, float x, float y, float w, float h, boolean drag, DoubleConsumer run) {
        /** O pino do ajuste passa um pouco das pontas da linha, e ali também dá para pegar. */
        boolean has(double px, double py) { return px >= x - (drag ? h / 3 : 0) && px < x + w + (drag ? h / 3 : 0) && py >= y && py < y + h; }
    }

    private final String title;
    private final Runnable changed;
    private final Runnable close;
    private final List<Item> items = new ArrayList<>();
    private final List<Hit> hits = new ArrayList<>();
    private Map<String, Float> eases = new HashMap<>();
    private long opened = System.currentTimeMillis();
    private long lastFrame = System.nanoTime();
    private float seconds;
    private Kit k;
    private float u;
    private float left;
    private float top;
    private float bottom;
    private float scroll;
    private float furthest;
    private double mx;
    private double my;
    private Hit held;
    /** O ajuste que está recebendo um número escrito. */
    private String writingName = "";
    private Consumer<String> writing;
    private boolean digits;
    private String typed = "";
    /** A cor que está aberta para escolher. */
    private String picking = "";
    /** Guarda o matiz: em um cinza ou no preto ele se perderia ao voltar da cor. */
    private Hsb picked;

    Sheet(String title, Runnable changed, Runnable close) {
        this.title = title;
        this.changed = changed;
        this.close = close;
    }

    public static String number(double v) { return Math.abs(v - Math.rint(v)) < 0.001 ? String.valueOf((int) Math.rint(v)) : String.format(Locale.ROOT, "%.1f", v).replace('.', t(",", ".").charAt(0)); }

    String title() { return title; }

    // ---- o que a folha tem

    private Sheet add(float tall, Consumer<Float> draw) {
        items.add(new Item() {
            public float tall() { return tall; }

            public void draw(float y) { draw.accept(y); }
        });
        return this;
    }

    public Sheet head(String text) { return add(text.isEmpty() ? 8 : HEAD, y -> k.label(text.toUpperCase(Locale.ROOT), left, y + 10, wide(), Kit.FAINT, 7, true)); }

    public Sheet percent(String label, double least, double most, DoubleSupplier get, DoubleConsumer set) {
        return slider(label, label, least, most, 0.05, 100, get, set, v -> Math.round(v * 100) + "%");
    }

    public Sheet slider(String label, double least, double most, double step, DoubleSupplier get, DoubleConsumer set, DoubleFunction<String> show) {
        return slider(label, label, least, most, step, get, set, show);
    }

    /** @param name o que o separa de outro ajuste com o mesmo texto na folha */
    Sheet slider(String label, String name, double least, double most, double step, DoubleSupplier get, DoubleConsumer set, DoubleFunction<String> show) {
        return slider(label, name, least, most, step, 1, get, set, show);
    }

    /** @param times quanto o número escrito é maior que o guardado: 100 em uma porcentagem */
    private Sheet slider(String label, String name, double least, double most, double step, double times, DoubleSupplier get, DoubleConsumer set, DoubleFunction<String> show) {
        return add(SLIDER, y -> {
            String value = typing(name) ? typed + "|" : show.apply(get.getAsDouble());
            float side = k.width(value, 8.5F, true);
            if (hit(name + "#", left + wide() - side - 4, y + 1, side + 8, 13, false, v -> write(name, wrote -> set.accept(Math.clamp(wrote / times, least, most)))) || typing(name)) {
                k.plate(left + wide() - side - 4, y + 2, side + 8, 12, Kit.CONTROL);
            }
            k.label(label, left, y + 4, wide() - side - 8, Kit.TEXT, 8.5F, false);
            k.text(value, left + wide() - side, y + 4, Kit.TEXT, 8.5F, true);
            float at = (float) Math.clamp((get.getAsDouble() - least) / (most - least), 0, 1);
            boolean over = hit(name, left, y + 14, wide(), 12, true, part -> {
                double v = least + Math.round(part * (most - least) / step) * step;
                set.accept(Math.clamp(Math.round(v * 1000) / 1000.0, least, most));
            });
            k.track(left, y + 18.5F, wide(), at, true, over);
        });
    }

    /** Um texto que se digita. */
    Sheet text(String label, String name, Supplier<String> get, Consumer<String> set) {
        return add(SLIDER + 4, y -> {
            k.label(label, left, y + 3, wide(), Kit.FAINT, 7.5F, false);
            boolean over = hit(name + "#", left, y + 14, wide(), 15, false, v -> {
                write(name, null, set);
                typed = get.get();
            });
            k.plate(left, y + 14, wide(), 15, over || typing(name) ? Kit.CONTROL_HOVER : Kit.CONTROL);
            k.label(typing(name) ? typed + "|" : get.get(), left + 6, y + 17.5F, wide() - 12, Kit.TEXT, 8.5F, false);
        });
    }

    /** Um recado, em quantas linhas precisar. */
    Sheet note(String text, int color) {
        Kit measure = k == null ? new Kit(new Ink()) : k;
        if (k == null) measure.start(u == 0 ? 2 * Ink.scale() : u);
        List<String> lines = measure.wrap(text, wide(), 8, false);
        return add(lines.size() * 11 + 6, y -> {
            for (int i = 0; i < lines.size(); i++) k.text(lines.get(i), left, y + 3 + i * 11, color, 8, false);
        });
    }

    /** Um número que só se digita. */
    Sheet amount(String label, String name, DoubleSupplier get, DoubleConsumer set) {
        return add(LINE, y -> {
            String value = typing(name) ? typed + "|" : number(get.getAsDouble());
            float side = Math.max(34, k.width(value, 8.5F, true) + 10);
            boolean over = hit(name + "#", left + wide() - side, y + 3, side, 14, false, v -> write(name, set));
            k.label(label, left, y + 5.75F, wide() - side - 8, Kit.TEXT, 8.5F, false);
            k.plate(left + wide() - side, y + 3, side, 14, over || typing(name) ? Kit.CONTROL_HOVER : Kit.CONTROL);
            k.text(value, left + wide() - side + (side - k.width(value, 8.5F, true)) / 2, y + 5.75F, Kit.TEXT, 8.5F, true);
        });
    }

    // ---- digitar um valor

    private boolean typing(String name) { return writing != null && name.equals(writingName); }

    private void write(String name, DoubleConsumer number) {
        write(name, number, text -> {
            try {
                number.accept(Double.parseDouble(text.replace(',', '.')));
            } catch (NumberFormatException e) {
                // vazio ou pela metade: fica como estava
            }
        });
    }

    /** @param number nulo se é um texto livre */
    private void write(String name, DoubleConsumer number, Consumer<String> set) {
        writingName = name;
        writing = set;
        digits = number != null;
        typed = "";
    }

    /** @return se a letra era para um número aberto */
    boolean type(String letter) {
        if (writing == null) return false;
        if (digits ? typed.length() < 7 && letter.matches("[0-9.,-]") : typed.length() < Layouts.LONGEST) typed += letter;
        return true;
    }

    /** Enter guarda, Esc deixa como estava. @return se havia um número aberto */
    boolean typeKey(int key) {
        if (writing == null) return false;
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE && !typed.isEmpty()) typed = typed.substring(0, typed.offsetByCodePoints(typed.length(), -1));
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER || key == org.lwjgl.glfw.GLFW.GLFW_KEY_KP_ENTER) finish();
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) writing = null;
        return true;
    }

    /** O que foi escrito vale também ao clicar em outro lugar. */
    void finish() {
        if (writing == null) return;
        Consumer<String> set = writing;
        writing = null;
        set.accept(typed);
        changed.run();
    }

    public Sheet toggle(String label, BooleanSupplier get, Consumer<Boolean> set) { return toggle(label, label, get, set); }

    /** @param name o que o separa de outro ajuste com o mesmo texto na folha */
    Sheet toggle(String label, String name, BooleanSupplier get, Consumer<Boolean> set) {
        return add(LINE, y -> {
            boolean on = get.getAsBoolean();
            boolean over = hit(name, left - 6, y, wide() + 12, LINE, false, v -> set.accept(!on));
            hover(name, over, left - 6, y + 1, wide() + 12, LINE - 2);
            k.label(label, left, y + 5.75F, wide() - 28, over || on ? Kit.TEXT : Kit.SOFT, 8.5F, false);
            knob(name, left + wide() - 20, y + 4.5F, on, over);
        });
    }

    /** Um painel na lista: o nome abre os ajustes, e o interruptor o tira da tela ou o traz de volta. */
    Sheet entry(String label, String id, BooleanSupplier get, Consumer<Boolean> set, Runnable open) {
        return add(LINE, y -> {
            boolean on = get.getAsBoolean();
            float x = left + wide() - 20;
            boolean name = hit("open:" + id, left - 6, y, wide() - 20, LINE, false, v -> open.run());
            boolean over = hit("panel:" + id, x - 6, y, 32, LINE, false, v -> set.accept(!on));
            hover(id, name, left - 6, y + 1, wide() + 12, LINE - 2);
            k.label(label, left, y + 5.75F, wide() - 28, name || on ? Kit.TEXT : Kit.FAINT, 8.5F, false);
            knob("panel:" + id, x, y + 4.5F, on, over);
        });
    }

    /** Uma linha do painel: aparece ou não, e sobe ou desce. */
    Sheet row(String label, BooleanSupplier get, Consumer<Boolean> set, java.util.function.IntConsumer move) {
        return add(LINE, y -> {
            boolean on = get.getAsBoolean();
            float x = left + wide() - 20;
            boolean over = hit(label, left - 6, y, wide() - 50, LINE, false, v -> set.accept(!on)) | hit(label, x - 4, y, 30, LINE, false, v -> set.accept(!on));
            hover(label, over, left - 6, y + 1, wide() + 12, LINE - 2);
            k.label(label, left, y + 5.75F, wide() - 64, over || on ? Kit.TEXT : Kit.SOFT, 8.5F, false);
            k.glyph(Kit.Glyph.UP, x - 29, y + 10, hit("up:" + label, x - 36, y, 15, LINE, false, v -> move.accept(-1)) ? Kit.TEXT : Kit.FAINT);
            k.glyph(Kit.Glyph.DOWN, x - 14, y + 10, hit("down:" + label, x - 21, y, 15, LINE, false, v -> move.accept(1)) ? Kit.TEXT : Kit.FAINT);
            knob(label, x, y + 4.5F, on, over);
        });
    }

    /** A linha debaixo do mouse acende aos poucos. */
    private void hover(String name, boolean over, float x, float y, float w, float h) {
        k.plate(x, y, w, h, Kit.faded(Kit.SELECTED, ease(name + ":over", over ? 0.55F : 0)));
    }

    /** O interruptor, igual ao do menu. */
    private void knob(String name, float x, float y, boolean on, boolean over) {
        k.toggle(x, y, ease(name + ":on", on ? 1 : 0), over);
    }

    private float ease(String id, float target) {
        float now = Ease.follow(eases.getOrDefault(id, target), target, seconds, 25);
        eases.put(id, now);
        return now;
    }

    /** Uma linha que leva a outro lugar. @param end o que acontece ao clicar, escrito no fim dela */
    Sheet link(String label, String name, String end, Runnable run) {
        return add(LINE, y -> {
            boolean over = hit(name, left - 6, y, wide() + 12, LINE, false, v -> run.run());
            hover(name, over, left - 6, y + 1, wide() + 12, LINE - 2);
            float w = k.width(end, 7.5F, false);
            k.label(label, left, y + 5.75F, wide() - w - 8, over ? Kit.TEXT : Kit.FAINT, 8.5F, false);
            k.text(end, left + wide() - w, y + 6.25F, over ? Kit.ACCENT : Kit.FAINT, 7.5F, false);
        });
    }

    public Sheet choice(String label, List<String> words, IntSupplier get, IntConsumer set) {
        items.add(new Item() {
            /** Quantas linhas as palavras tomaram no último quadro. */
            private int lines = 1;

            public float tall() { return 16 + lines * 18; }

            public void draw(float y) {
                k.label(label, left, y + 4, wide(), Kit.TEXT, 8.5F, false);
                float x = left;
                int line = 1;
                y += 16;
                for (int i = 0; i < words.size(); i++) {
                    int n = i;
                    boolean now = get.getAsInt() == i;
                    float w = k.width(words.get(i), 8, true) + 12;
                    if (x > left && x + w > left + wide()) {
                        x = left;
                        y += 18;
                        line++;
                    }
                    boolean over = hit(label + ":" + i, x, y - 1, w, 17, false, v -> set.accept(n));
                    if (now) k.plate(x, y, w, 15, Kit.CONTROL_HOVER);
                    else k.plate(x, y, w, 15, over ? Kit.CONTROL : Kit.FIELD);
                    k.text(words.get(i), x + (w - k.width(words.get(i), 8, now)) / 2, y + 3.5F, now ? Kit.ACCENT : over ? Kit.TEXT : Kit.SOFT, 8, now);
                    x += w + 3;
                }
                lines = line;
            }
        });
        return this;
    }

    /** @param normal a cor de quando nada foi escolhido; {@code get} negativo quer dizer isso, e {@code set} o recebe ao voltar ao normal */
    public Sheet color(String label, int normal, IntSupplier get, IntConsumer set) {
        items.add(new Item() {
            private boolean open() { return picking.equals(label); }

            public float tall() { return open() ? LINE + 76 : LINE; }

            public void draw(float y) {
                int now = get.getAsInt() < 0 ? normal : get.getAsInt();
                boolean over = hit(label, left - 6, y, wide() + 12, LINE, false, v -> {
                    picking = open() ? "" : label;
                    picked = Hsb.of(now);
                });
                hover(label, over, left - 6, y + 1, wide() + 12, LINE - 2);
                k.label(label, left, y + 5.75F, wide() - 28, Kit.TEXT, 8.5F, false);
                swatch(left + wide() - 20, y + 4.5F, 20, 11, now, open() || over);
                if (!open()) return;
                if (picked.rgb() != now) picked = Hsb.of(now);
                bar(label + ":0", y + 29, picked.hue(), part -> new Hsb(part, 1, 1), part -> pick(new Hsb(Math.min(part, 0.999F), picked.saturation(), picked.brightness())));
                bar(label + ":1", y + 42, picked.saturation(), part -> new Hsb(picked.hue(), part, Math.max(0.35F, picked.brightness())), part -> pick(new Hsb(picked.hue(), part, picked.brightness())));
                bar(label + ":2", y + 55, picked.brightness(), part -> new Hsb(picked.hue(), picked.saturation(), part), part -> pick(new Hsb(picked.hue(), picked.saturation(), part)));
                float gap = (wide() - 12) / READY.length;
                for (int i = 0; i <= READY.length; i++) {
                    int rgb = i == 0 ? normal : READY[i - 1];
                    int next = i == 0 ? -1 : rgb;
                    boolean here = hit(label + ":=" + i, left + i * gap - 1, y + 65, 14, 15, false, v -> set.accept(next));
                    swatch(left + i * gap, y + 66, 12, 12, rgb, here || rgb == now);
                }
                k.label(t("A primeira cor é a normal", "The first color is the normal one"), left, y + 82, wide(), Kit.FAINT, 7.5F, false);
            }

            private void pick(Hsb next) {
                picked = next;
                set.accept(next.rgb());
            }
        });
        return this;
    }

    public Sheet button(String label, Runnable run) { return add(LINE, y -> press(label, label, left, y + 2, wide(), run)); }

    /** Dois botões lado a lado. */
    Sheet pair(String nameA, String a, Runnable runA, String nameB, String b, Runnable runB) {
        return add(LINE, y -> {
            press(nameA, a, left, y + 2, (wide() - 5) / 2, runA);
            press(nameB, b, left + (wide() + 5) / 2, y + 2, (wide() - 5) / 2, runB);
        });
    }

    private void press(String name, String text, float x, float y, float w, Runnable run) {
        boolean over = hit(name, x, y, w, 15, false, v -> run.run());
        k.plate(x, y, w, 15, Kit.mix(Kit.CONTROL, Kit.CONTROL_HOVER, ease(name + ":over", over ? 1 : 0)));
        String shown = k.fit(text, w - 10, 8, false);
        k.text(shown, x + (w - k.width(shown, 8, false)) / 2, y + 3.5F, Kit.TEXT, 8, false);
    }

    /** Toma o lugar de outra folha sem entrar de novo e sem perder a rolagem. */
    Sheet follow(Sheet old) {
        opened = old.opened;
        scroll = old.scroll;
        eases = old.eases;
        lastFrame = old.lastFrame;
        return this;
    }

    // ---- o desenho

    private float wide() { return WIDE - 2 * (MARGIN + PAD); }

    /** Uma faixa que já mostra a cor de cada ponto. */
    private void bar(String name, float y, float part, java.util.function.Function<Float, Hsb> shade, Consumer<Float> set) {
        boolean over = hit(name, left, y - 6, wide(), 12, true, v -> set.accept((float) v));
        int steps = 48;
        for (int i = 0; i < steps; i++) k.box(left + wide() * i / steps, y - 2, wide() / steps, 4, 0xFF000000 | shade.apply((i + 0.5F) / steps).rgb());
        k.plate(left + (wide() - 4) * Math.clamp(part, 0, 1), y - 4, 4, 8, over ? 0xFFFFFFFF : Kit.TEXT);
    }

    private void swatch(float x, float y, float w, float h, int rgb, boolean strong) {
        k.ink.exact(true);
        k.plate(x, y, w, h, 0xFF000000 | rgb);
        k.ink.exact(false);
        k.border(x, y, w, h, strong ? Kit.TEXT : Kit.EDGE);
    }

    /** @return se o mouse está em cima */
    private boolean hit(String name, float x, float y, float w, float h, boolean drag, DoubleConsumer run) {
        Hit next = new Hit(name, x, y, w, h, drag, run);
        hits.add(next);
        return held != null ? held.name.equals(name) : my >= top && my < bottom && next.has(mx, my);
    }

    /** @param right de que lado da tela ela fica; @param w e tudo o mais em pontos da tela */
    void draw(Ink on, boolean right, int w, int h, float scale, double mouseX, double mouseY) {
        if (k == null || k.ink != on) k = new Kit(on);
        u = 2 * scale;
        k.size(u);
        mx = mouseX / u;
        my = mouseY / u;
        long now = System.nanoTime();
        seconds = Math.min(0.1F, (now - lastFrame) / 1e9F);
        lastFrame = now;
        hits.clear();
        float in = Ease.expoOut(Math.min(1, (System.currentTimeMillis() - opened) / 420F));
        float from = right ? w / u - WIDE * in : WIDE * (in - 1);
        float tall = h / u;
        on.fade(1);
        k.window(from + MARGIN, MARGIN, WIDE - 2 * MARGIN, tall - 2 * MARGIN, Kit.GLASS, 1);
        left = from + MARGIN + PAD;
        k.label(title, left, 17, wide() - 18, Kit.TEXT, 11, true);
        top = 0;
        bottom = tall;
        boolean over = hit("close", left + wide() - 12, 14, 17, 17, false, v -> close.run());
        k.glyph(Kit.Glyph.CROSS, left + wide() - 4, 22.5F, over ? Kit.TEXT : Kit.FAINT);
        top = TOP;
        bottom = tall - MARGIN - 4;
        float room = bottom - top;
        float all = 6;
        for (Item i : items) all += i.tall();
        furthest = Math.max(0, all - room);
        scroll = Math.clamp(scroll, 0, furthest);
        float x = from + MARGIN + 3, wide = WIDE - 2 * MARGIN - 6;
        k.clip(x, top, wide, room);
        float y = top - Math.round(scroll * u) / u;
        for (Item i : items) {
            i.draw(y);
            y += i.tall();
        }
        if (scroll > 0) k.fadeOut(x, top, wide, FADE, Kit.GLASS, Math.min(1, scroll / FADE), true);
        if (scroll < furthest) k.fadeOut(x, bottom - FADE, wide, FADE, Kit.GLASS, Math.min(1, (furthest - scroll) / FADE), false);
        on.noClip();
        if (furthest <= 0) return;
        float thumb = Math.max(18, room * room / all);
        k.plate(from + WIDE - MARGIN - 5, top + (room - thumb) * scroll / furthest, 2.5F, thumb, Kit.EDGE);
    }

    // ---- o mouse, em pontos da tela

    boolean covers(double x) { return k != null && x / u >= left - PAD - MARGIN && x / u < left - PAD - MARGIN + WIDE; }

    void press(double x, double y) {
        finish();
        for (Hit h : List.copyOf(hits)) {
            boolean fixed = h.name.equals("close");
            if (!h.has(x / u, y / u) || !fixed && (y / u < top || y / u >= bottom)) continue;
            if (h.drag) held = h;
            use(h, x);
            return;
        }
    }

    boolean drag(double x) {
        if (held == null) return false;
        use(held, x);
        return true;
    }

    private void use(Hit h, double x) {
        h.run.accept(Math.clamp((x / u - h.x) / h.w, 0, 1));
        changed.run();
    }

    /** O mouse ainda segura um ajuste. */
    boolean busy() { return held != null; }

    void release() { held = null; }

    void scroll(double by) { scroll = Math.clamp(scroll - (float) by * 40, 0, furthest); }

    /** Para os testes: rola até o ajuste. O lugar dele é lido no próximo quadro, com {@link #spot}. */
    public void reveal(String name) {
        for (Hit h : hits) if (h.name.equals(name) && !name.equals("close")) scroll = Math.clamp(scroll + h.y - top - (bottom - top) / 3, 0, furthest);
    }

    /** Para os testes: dois controles diferentes no mesmo lugar, em que só o primeiro recebe o clique; vazio se não há. */
    public String clash() {
        for (int i = 0; i < hits.size(); i++) for (int j = i + 1; j < hits.size(); j++) {
            Hit a = hits.get(i), b = hits.get(j);
            if (a.name.equals("close") || b.name.equals("close") || a.name.equals(b.name)) continue;
            if (Math.min(a.x + a.w, b.x + b.w) - Math.max(a.x, b.x) > 0.5 && Math.min(a.y + a.h, b.y + b.h) - Math.max(a.y, b.y) > 0.5) return a.name + " / " + b.name;
        }
        return "";
    }

    /** Para os testes: esquerda, alto, largura e altura de um ajuste, em pontos da tela; nulo se não existe. */
    public float[] spot(String name) {
        for (Hit h : hits) if (h.name.equals(name)) return new float[] {h.x * u, h.y * u, h.w * u, h.h * u};
        return null;
    }
}
