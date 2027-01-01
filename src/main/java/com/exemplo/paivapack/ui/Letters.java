package com.exemplo.paivapack.ui;

import com.exemplo.paivapack.mixin.FontAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GlyphSource;
import net.minecraft.client.gui.font.glyphs.EffectGlyph;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/**
 * A letra do mod nas telas do próprio jogo. O texto continua sendo escrito pelo jogo, com as cores, a quebra de linha e as medidas dele;
 * só a fonte é outra, e o que ela não tem (outros alfabetos, símbolos) vem da fonte de sempre. O jogo atrás da tela não muda.
 */
public final class Letters {
    private static final int SIZES = 8;
    /** Uma para cada escala da interface: desenhada no tamanho exato, a letra sai nítida. */
    private static final FontDescription[] MINE = new FontDescription[SIZES];
    /** O negrito do jogo escreve a letra duas vezes, com um espaço a mais; aqui ele é outro peso da fonte. */
    private static final FontDescription[] STRONG = new FontDescription[SIZES];
    static {
        for (int i = 0; i < SIZES; i++) {
            MINE[i] = new FontDescription.Resource(Identifier.fromNamespaceAndPath("paivapack", "tela_" + (i + 1)));
            STRONG[i] = new FontDescription.Resource(Identifier.fromNamespaceAndPath("paivapack", "tela_forte_" + (i + 1)));
        }
    }

    /** Quantas vezes se entrou em uma tela do jogo e ainda não se saiu. */
    private static int inside;
    private static Font font;
    private static Font from;

    private Letters() { }

    public static void enter() { inside++; }

    public static void leave() { inside--; }

    private static boolean on() { return inside > 0 && Minecraft.getInstance().isSameThread() && GameButtons.writes(); }

    private static FontDescription mine(boolean strong) { return (strong ? STRONG : MINE)[Math.clamp(Minecraft.getInstance().getWindow().getGuiScale(), 1, SIZES) - 1]; }

    private static boolean changes(Style style) { return inside > 0 && FontDescription.DEFAULT.equals(style.getFont()) && on(); }

    /** A fonte em que um texto é medido. */
    public static FontDescription measure(FontDescription asked, Style style) { return changes(style) ? mine(style.isBold()) : asked; }

    /** Se o negrito ainda alarga cada letra. */
    public static boolean widens(boolean bold, Style style) { return bold && !changes(style); }

    /** O texto com o negrito da fonte, no lugar do negrito do jogo. */
    public static FormattedCharSequence strong(Font by, FormattedCharSequence text) {
        if (by != Minecraft.getInstance().font && by != font || inside <= 0 || !on()) return text;
        FontDescription strong = mine(true);
        return out -> text.accept((at, style, code) -> out.accept(at, style.isBold() && FontDescription.DEFAULT.equals(style.getFont()) ? style.withBold(false).withFont(strong) : style, code));
    }

    /** Quem vai desenhar o texto. O jogo só desenha no fim do quadro, quando já se saiu da tela, e por isso a escolha vai junto com ele. */
    public static Font write(Font asked) {
        Minecraft mc = Minecraft.getInstance();
        if (inside <= 0 || asked != mc.font || !on()) return asked;
        if (from != asked) {
            from = asked;
            Font.Provider old = ((FontAccessor) asked).paivapack$provider();
            font = new Font(new Font.Provider() {
                @Override public GlyphSource glyphs(FontDescription of) { return old.glyphs(FontDescription.DEFAULT.equals(of) ? mine(false) : of); }
                @Override public EffectGlyph effect() { return old.effect(); }
            });
        }
        return font;
    }

    /** A sombra de pixel só combina com a letra de pixel. */
    public static boolean shadow(Font by, boolean asked) { return asked && by != font && write(by) == by; }
}
