package com.exemplo.paivapack.hud;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Ease;
import com.exemplo.paivapack.core.Hsb;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** A folha ao lado do editor, com os ajustes do que foi escolhido. Tudo muda na hora, à vista. */
public final class Sheet {
    static final float WIDTH = 380;
    private static final float PAD = 30;
    private static final float TOP = 108;
    private static final float LINE = 40;
    private static final float SLIDER = 54;
    private static final float WORDS = 66;
    private static final float HEAD = 52;
    /** Prontas para clicar; a primeira posição da fila é a normal. */
    private static final int[] READY = {0xFFFFFF, 0xB4B4B4, 0x121116, 0x9BEFBE, 0x8FC0FF, 0xB79CFF, 0xFFB3D1, 0xFF8A8A, 0xFFC98A, 0xF4E08A};

    private interface Item {
        float tall();

        void draw(float y);
    }

    /** Um pedaço que recebe o mouse. O valor é a posição dentro dele, de 0 a 1. */
    private record Hit(String name, float x, float y, float w, float h, boolean drag, DoubleConsumer run) {
        /** A bola do ajuste passa um pouco das pontas da linha, e ali também dá para pegar. */
        boolean has(double px, double py) { return px >= x - (drag ? h / 3 : 0) && px < x + w + (drag ? h / 3 : 0) && py >= y && py < y + h; }
    }

    private final String title;
    private final Runnable changed;
    private final Runnable close;
    private final List<Item> items = new ArrayList<>();
    private final List<Hit> hits = new ArrayList<>();
    private long opened = System.currentTimeMillis();
    private Ink ink;
    private float s;
    private float left;
    private float top;
    private float bottom;
    private float scroll;
    private float furthest;
    private double mx;
    private double my;
    private Hit held;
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

    // ---- o que a folha tem

    public Sheet head(String text) {
        items.add(new Item() {
            public float tall() { return HEAD; }

            public void draw(float y) { ink.text(Style.LABEL.at(s), Style.LABEL.at(s).fit(text, wide()), left, y + 36 * s, Colors.argb(0.5, Colors.WHITE)); }
        });
        return this;
    }

    public Sheet percent(String label, double least, double most, DoubleSupplier get, DoubleConsumer set) {
        return slider(label, least, most, 0.05, get, set, v -> Math.round(v * 100) + "%");
    }

    public Sheet slider(String label, double least, double most, double step, DoubleSupplier get, DoubleConsumer set, DoubleFunction<String> show) {
        return slider(label, label, least, most, step, get, set, show);
    }

    /** @param name o que o separa de outro ajuste com o mesmo texto na folha */
    Sheet slider(String label, String name, double least, double most, double step, DoubleSupplier get, DoubleConsumer set, DoubleFunction<String> show) {
        items.add(new Item() {
            public float tall() { return SLIDER; }

            public void draw(float y) {
                names(label, show.apply(get.getAsDouble()), y);
                track(name, y + 38 * s, (get.getAsDouble() - least) / (most - least), part -> {
                    double v = least + Math.round(part * (most - least) / step) * step;
                    set.accept(Math.clamp(Math.round(v * 1000) / 1000.0, least, most));
                });
            }
        });
        return this;
    }

    public Sheet toggle(String label, BooleanSupplier get, Consumer<Boolean> set) {
        items.add(new Item() {
            public float tall() { return LINE; }

            public void draw(float y) {
                boolean on = get.getAsBoolean();
                boolean over = hit(label, left - 12 * s, y, wide() + 24 * s, LINE * s, false, v -> set.accept(!on));
                float w = 34 * s;
                ink.text(Style.BODY.at(s), Style.BODY.at(s).fit(label, wide() - w - 12 * s), left, y + 25 * s, Colors.argb(over || on ? 1 : 0.62, Colors.WHITE));
                float h = 18 * s;
                float x = left + wide() - w;
                float at = y + 11 * s;
                if (on) ink.round(x, at, w, h, h / 2, 0xFFFFFFFF);
                else ink.ring(x, at, w, h, h / 2, Math.max(1, Math.round(1.2F * s)), Colors.argb(over ? 0.8 : 0.45, Colors.WHITE));
                float dot = 12 * s;
                ink.round(on ? x + w - dot - 3 * s : x + 3 * s, at + 3 * s, dot, dot, dot / 2, on ? 0xFF000000 : Colors.argb(over ? 1 : 0.7, Colors.WHITE));
            }
        });
        return this;
    }

    public Sheet choice(String label, List<String> words, IntSupplier get, IntConsumer set) {
        items.add(new Item() {
            public float tall() { return WORDS; }

            public void draw(float y) {
                Type type = Style.BODY.at(s);
                ink.text(type, label, left, y + 23 * s, Colors.argb(0.88, Colors.WHITE));
                float x = left;
                for (int i = 0; i < words.size(); i++) {
                    int n = i;
                    float w = type.width(words.get(i));
                    boolean over = hit(label + ":" + i, x - 8 * s, y + 30 * s, w + 16 * s, 30 * s, false, v -> set.accept(n));
                    ink.text(type, words.get(i), x, y + 49 * s, Colors.argb(over || get.getAsInt() == i ? 1 : 0.5, Colors.WHITE));
                    if (get.getAsInt() == i) ink.rect(x, y + 56 * s, w, Math.max(1, Math.round(s)), 0xFFFFFFFF);
                    x += w + 22 * s;
                }
            }
        });
        return this;
    }

    /** @param normal a cor de quando nada foi escolhido; {@code get} negativo quer dizer isso, e {@code set} o recebe ao voltar ao normal */
    public Sheet color(String label, int normal, IntSupplier get, IntConsumer set) {
        items.add(new Item() {
            private boolean open() { return picking.equals(label); }

            public float tall() { return open() ? LINE + 150 : LINE; }

            public void draw(float y) {
                int now = get.getAsInt() < 0 ? normal : get.getAsInt();
                boolean over = hit(label, left - 12 * s, y, wide() + 24 * s, LINE * s, false, v -> {
                    picking = open() ? "" : label;
                    picked = Hsb.of(now);
                });
                ink.text(Style.BODY.at(s), label, left, y + 25 * s, Colors.argb(over || open() ? 1 : 0.88, Colors.WHITE));
                swatch(left + wide() - 22 * s, y + 9 * s, 22 * s, now, open() || over);
                if (!open()) return;
                if (picked.rgb() != now) picked = Hsb.of(now);
                bar(label + ":0", y + 58 * s, picked.hue(), part -> new Hsb(part, 1, 1), part -> pick(new Hsb(Math.min(part, 0.999F), picked.saturation(), picked.brightness())));
                bar(label + ":1", y + 84 * s, picked.saturation(), part -> new Hsb(picked.hue(), part, Math.max(0.35F, picked.brightness())), part -> pick(new Hsb(picked.hue(), part, picked.brightness())));
                bar(label + ":2", y + 110 * s, picked.brightness(), part -> new Hsb(picked.hue(), picked.saturation(), part), part -> pick(new Hsb(picked.hue(), picked.saturation(), part)));
                float gap = (wide() - 22 * s) / READY.length;
                for (int i = 0; i <= READY.length; i++) {
                    int rgb = i == 0 ? normal : READY[i - 1];
                    int next = i == 0 ? -1 : rgb;
                    boolean here = hit(label + ":=" + i, left + i * gap - 2 * s, y + 134 * s, 26 * s, 30 * s, false, v -> set.accept(next));
                    swatch(left + i * gap, y + 138 * s, 22 * s, rgb, here || rgb == now);
                }
                ink.text(Style.LABEL.at(s), t("A primeira cor é a normal", "The first color is the normal one"), left, y + 179 * s, Colors.argb(0.5, Colors.WHITE));
            }

            private void pick(Hsb next) {
                picked = next;
                set.accept(next.rgb());
            }
        });
        return this;
    }

    public Sheet button(String label, Runnable run) {
        items.add(new Item() {
            public float tall() { return 56; }

            public void draw(float y) {
                Type type = Style.VALUE.at(s);
                float w = type.width(label) + 40 * s;
                boolean over = hit(label, left, y + 12 * s, w, 38 * s, false, v -> run.run());
                ink.round(left, y + 12 * s, w, 38 * s, 19 * s, over ? 0xFFFFFFFF : Colors.argb(0.13, Colors.WHITE));
                ink.text(type, label, left + 20 * s, y + 36 * s, over ? 0xFF000000 : 0xFFFFFFFF);
            }
        });
        return this;
    }

    /** Dois botões lado a lado. */
    Sheet pair(String nameA, String a, Runnable runA, String nameB, String b, Runnable runB) {
        items.add(new Item() {
            public float tall() { return 56; }

            public void draw(float y) { pill(nameB, b, left + pill(nameA, a, left, y, runA) + 10 * s, y, runB); }

            private float pill(String name, String text, float x, float y, Runnable run) {
                Type type = Style.VALUE.at(s);
                float w = type.width(text) + 36 * s;
                boolean over = hit(name, x, y + 12 * s, w, 34 * s, false, v -> run.run());
                ink.round(x, y + 12 * s, w, 34 * s, 17 * s, over ? 0xFFFFFFFF : Colors.argb(0.13, Colors.WHITE));
                ink.text(type, text, x + 18 * s, y + 34 * s, over ? 0xFF000000 : 0xFFFFFFFF);
                return w;
            }
        });
        return this;
    }

    /** Toma o lugar de outra folha sem entrar de novo e sem perder a rolagem. */
    Sheet follow(Sheet old) {
        opened = old.opened;
        scroll = old.scroll;
        return this;
    }

    // ---- o desenho

    private float wide() { return (WIDTH - 2 * PAD) * s; }

    private void names(String label, String value, float y) {
        Type type = Style.BODY.at(s);
        Type number = Style.VALUE.at(s);
        ink.text(type, label, left, y + 23 * s, Colors.argb(0.88, Colors.WHITE));
        ink.text(number, value, left + wide() - number.width(value), y + 23 * s, 0xFFFFFFFF);
    }

    private void track(String name, float y, double part, DoubleConsumer set) {
        float at = (float) Math.clamp(part, 0, 1);
        boolean over = hit(name, left, y - 13 * s, wide(), 26 * s, true, set);
        int thick = Math.max(1, Math.round(2 * s));
        ink.rect(left, y - thick / 2F, wide(), thick, Colors.argb(0.24, Colors.WHITE));
        ink.rect(left, y - thick / 2F, wide() * at, thick, 0xFFFFFFFF);
        float dot = (over ? 15 : 12) * s;
        ink.round(left + wide() * at - dot / 2, y - dot / 2, dot, dot, dot / 2, 0xFFFFFFFF);
    }

    /** Uma faixa que já mostra a cor de cada ponto. */
    private void bar(String name, float y, float part, java.util.function.Function<Float, Hsb> shade, Consumer<Float> set) {
        hit(name, left, y - 13 * s, wide(), 26 * s, true, v -> set.accept((float) v));
        int steps = 48;
        for (int i = 0; i < steps; i++) {
            float from = Math.round(left + wide() * i / steps);
            ink.rect(from, y - 4 * s, Math.round(left + wide() * (i + 1) / steps) - from, 8 * s, 0xFF000000 | shade.apply((i + 0.5F) / steps).rgb());
        }
        float dot = 16 * s;
        float at = left + wide() * Math.clamp(part, 0, 1) - dot / 2;
        ink.round(at, y - dot / 2, dot, dot, dot / 2, 0xFFFFFFFF);
        ink.round(at + 2.5F * s, y - dot / 2 + 2.5F * s, dot - 5 * s, dot - 5 * s, dot / 2 - 2.5F * s, 0xFF000000 | shade.apply(Math.clamp(part, 0, 1)).rgb());
    }

    private void swatch(float x, float y, float size, int rgb, boolean strong) {
        ink.exact(true);
        ink.round(x + 2 * s, y + 2 * s, size - 4 * s, size - 4 * s, size / 2 - 2 * s, 0xFF000000 | rgb);
        ink.exact(false);
        ink.ring(x, y, size, size, size / 2, Math.max(1, Math.round(s)), Colors.argb(strong ? 1 : 0.35, Colors.WHITE));
    }

    /** @return se o mouse está em cima */
    private boolean hit(String name, float x, float y, float w, float h, boolean drag, DoubleConsumer run) {
        Hit next = new Hit(name, x, y, w, h, drag, run);
        hits.add(next);
        return held != null ? held.name.equals(name) : my >= top && my < bottom && next.has(mx, my);
    }

    /** @param right de que lado da tela ela fica */
    void draw(Ink on, boolean right, int w, int h, float scale, double mouseX, double mouseY) {
        ink = on;
        s = scale;
        mx = mouseX;
        my = mouseY;
        hits.clear();
        float in = Ease.expoOut(Math.min(1, (System.currentTimeMillis() - opened) / 420F));
        float from = right ? w - WIDTH * s * in : WIDTH * s * (in - 1);
        ink.fade(1);
        ink.rect(from, 0, WIDTH * s, h, Colors.argb(0.9, Colors.BLACK));
        ink.rect(right ? from : from + WIDTH * s - 1, 0, 1, h, Colors.argb(0.2, Colors.WHITE));
        left = from + PAD * s;
        Type name = Style.MARK.at(s);
        String shut = t("Fechar", "Close");
        Type small = Style.BODY.at(s);
        float shutX = left + wide() - small.width(shut);
        ink.text(name, name.fit(title, shutX - left - 16 * s), left, 62 * s, 0xFFFFFFFF);
        top = 0;
        bottom = h;
        boolean over = hit("close", shutX - 12 * s, 36 * s, small.width(shut) + 24 * s, 40 * s, false, v -> close.run());
        ink.text(small, shut, shutX, 62 * s, Colors.argb(over ? 1 : 0.6, Colors.WHITE));
        top = TOP * s * 0.8F;
        float all = 0;
        for (Item i : items) all += i.tall() * s;
        furthest = Math.max(0, all + 24 * s - (bottom - top));
        scroll = Math.clamp(scroll, 0, furthest);
        ink.clip(from, top, WIDTH * s, bottom - top);
        float y = top - scroll;
        for (Item i : items) {
            float tall = i.tall() * s;
            i.draw(y);
            y += tall;
        }
        ink.noClip();
        if (furthest <= 0) return;
        float track = bottom - top - 24 * s;
        float size = track * (bottom - top) / (all + 24 * s);
        ink.round(from + WIDTH * s - 10 * s, top + (track - size) * scroll / furthest, Math.max(2, 3 * s), size, 1.5F * s, Colors.argb(0.4, Colors.WHITE));
    }

    // ---- o mouse

    boolean covers(double x) { return ink != null && x >= left - PAD * s && x < left - PAD * s + WIDTH * s; }

    void press(double x, double y) {
        for (Hit k : hits) {
            boolean fixed = k.name.equals("close");
            if (!k.has(x, y) || !fixed && y < top) continue;
            if (k.drag) held = k;
            use(k, x);
            return;
        }
    }

    boolean drag(double x) {
        if (held == null) return false;
        use(held, x);
        return true;
    }

    private void use(Hit k, double x) {
        k.run.accept(Math.clamp((x - k.x) / k.w, 0, 1));
        changed.run();
    }

    void release() { held = null; }

    void scroll(double by) { scroll = Math.clamp(scroll - (float) by * 60 * s, 0, furthest); }

    /** Para os testes: rola até o ajuste. O lugar dele é lido no próximo quadro, com {@link #spot}. */
    public void reveal(String name) {
        for (Hit k : hits) if (k.name.equals(name)) scroll = Math.clamp(scroll + k.y - top - (bottom - top) / 3, 0, furthest);
    }

    /** Para os testes: esquerda, alto, largura e altura de um ajuste, em pontos da tela; nulo se não existe. */
    public float[] spot(String name) {
        for (Hit k : hits) if (k.name.equals(name)) return new float[] {k.x, k.y, k.w, k.h};
        return null;
    }
}
