package com.exemplo.paivapack.paint;

import com.exemplo.paivapack.PaivaPack;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.font.providers.FreeTypeUtil;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.freetype.FT_Bitmap;
import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FT_GlyphSlot;
import org.lwjgl.util.freetype.FreeType;

/** Uma fonte em um tamanho exato de pontos da tela. Cada letra é desenhada uma vez e fica guardada na imagem única. */
public final class Type {
    /** As fontes Inter, com licença OFL. */
    enum Family {
        REGULAR("Inter-Regular"), MEDIUM("Inter-Medium"), LIGHT("InterDisplay-Light"), /** A média, engrossada ao desenhar. */ BOLD("Inter-Medium");

        final String file;
        private FT_Face face;
        private int size;

        Family(String file) { this.file = file; }

        FT_Face at(int px) {
            if (face == null) face = open(file);
            if (size != px) FreeTypeUtil.assertError(FreeType.FT_Set_Pixel_Sizes(face, 0, px), "tamanho da fonte");
            size = px;
            return face;
        }
    }

    record Glyph(Atlas.Spot spot, int w, int h, int left, int top, float advance) { }

    /** Letras latinas; o resto é raro e vai no mapa. */
    private static final int COMMON = 0x250;
    /** Letras pequenas são desenhadas em quatro posições entre um ponto e outro, para o espaço entre elas ficar igual. */
    private static final int STEPS = 4;
    private static final int SMALL = 24;

    private static int allGeneration;
    private static final Map<Long, Type> all = new HashMap<>();

    final int px;
    private final Family family;
    /** Quanto o traço cresce, em pontos. */
    private final float heavier;
    private final float track;
    private final int steps;
    private final int madeWith;
    private final Glyph[][] common;
    private final Glyph[] shadows = new Glyph[COMMON];
    private final Map<Integer, Glyph> rare = new HashMap<>();
    private final float digit;

    private Type(Family family, int px, float track) {
        this.family = family;
        heavier = family == Family.BOLD ? px * 0.03F : 0;
        this.px = px;
        this.track = track;
        steps = px < SMALL ? STEPS : 1;
        madeWith = Atlas.generation();
        common = new Glyph[steps][COMMON];
        float widest = 0;
        for (char c = '0'; c <= '9'; c++) widest = Math.max(widest, advance(c));
        digit = widest;
    }

    /** A mesma letra, menor se for preciso para a linha mais larga caber. @param room quanto há, em pontos @param least o menor tamanho aceito */
    public Type within(float room, float widest, int least) {
        return widest <= room || px <= least ? this : get(family, Math.max(least, (int) (px * room / widest)), track * room / widest);
    }

    /** A imagem em que estão as letras já desenhadas. */
    int madeWith() { return madeWith; }

    static Type get(Family family, int px, float track) {
        if (allGeneration != Atlas.generation()) {
            all.clear();
            allGeneration = Atlas.generation();
        }
        return all.computeIfAbsent((long) family.ordinal() << 48 | (long) px << 32 | Float.floatToIntBits(track) & 0xFFFFFFFFL,
                k -> new Type(family, px, track));
    }

    /** Os símbolos que a letra do mod não tem (caveira, coração, estrelas) vêm de uma fonte do próprio computador. */
    private static final String[] SYMBOLS = {System.getenv("WINDIR") + "/Fonts/seguisym.ttf", "/System/Library/Fonts/Apple Symbols.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", "/usr/share/fonts/TTF/DejaVuSans.ttf", "/usr/share/fonts/dejavu-sans-fonts/DejaVuSans.ttf"};
    private static FT_Face symbols;
    private static boolean looked;
    private static int symbolSize;

    private static FT_Face symbols(int px) {
        if (!looked) {
            looked = true;
            for (String path : SYMBOLS) {
                Path file = Path.of(path);
                if (!Files.isReadable(file)) continue;
                try {
                    symbols = face(Files.readAllBytes(file));
                    break;
                } catch (IOException | RuntimeException e) {
                    symbols = null; // sem ela, o chat usa a letra do jogo
                }
            }
        }
        if (symbols != null && symbolSize != px) FreeTypeUtil.assertError(FreeType.FT_Set_Pixel_Sizes(symbols, 0, px), "tamanho dos símbolos");
        symbolSize = px;
        return symbols;
    }

    private static FT_Face face(byte[] bytes) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer kept = MemoryUtil.memAlloc(bytes.length).put(bytes).flip(); // a fonte lê daqui enquanto o jogo estiver aberto
            PointerBuffer pointer = stack.mallocPointer(1);
            FreeTypeUtil.assertError(FreeType.FT_New_Memory_Face(FreeTypeUtil.getLibrary(), kept, 0, pointer), "abrir a fonte");
            return FT_Face.create(pointer.get(0));
        }
    }

    /** Se dá para escrever essa letra; as outras precisam da letra do jogo. */
    public boolean knows(int code) { return code == ' ' || code == 0xFE0F || glyph(code, 0).advance > 0; }

    private static FT_Face open(String file) {
        try (InputStream in = PaivaPack.class.getResourceAsStream("/assets/paivapack/fontes/" + file + ".ttf")) {
            return face(in.readAllBytes());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private float advance(int code) {
        FT_Face face = family.at(px);
        int index = FreeType.FT_Get_Char_Index(face, code);
        if (index == 0 || FreeType.FT_Load_Glyph(face, index, FreeType.FT_LOAD_NO_HINTING) != 0) return 0;
        return face.glyph().linearHoriAdvance() / 65536F + heavier * 0.6F;
    }

    /** Nulo se a fonte não tem o símbolo: ele é pulado. */
    Glyph glyph(int code, int step) {
        if (code >= COMMON) return rare.computeIfAbsent(code * (STEPS + 1) + step, k -> draw(code, step, false));
        Glyph g = common[step][code];
        if (g == null) common[step][code] = g = draw(code, step, false);
        return g;
    }

    Glyph shadow(int code) {
        if (code >= COMMON) return rare.computeIfAbsent(code * (STEPS + 1) + STEPS, k -> draw(code, 0, true));
        Glyph g = shadows[code];
        if (g == null) shadows[code] = g = draw(code, 0, true);
        return g;
    }

    private Glyph draw(int code, int step, boolean shadow) {
        FT_Face face = family.at(px);
        int index = FreeType.FT_Get_Char_Index(face, code);
        if (index == 0 && code > ' ') {
            FT_Face other = symbols(px);
            int found = other == null ? 0 : FreeType.FT_Get_Char_Index(other, code);
            if (found != 0) {
                face = other;
                index = found;
            }
        }
        if (index == 0 || FreeType.FT_Load_Glyph(face, index, FreeType.FT_LOAD_NO_HINTING) != 0) {
            return new Glyph(Atlas.NOTHING, 0, 0, 0, 0, 0);
        }
        FT_GlyphSlot slot = face.glyph();
        float advance = slot.linearHoriAdvance() / 65536F + (code == ' ' ? 0 : heavier * 0.6F);
        if (heavier > 0) {
            FreeType.FT_Outline_Embolden(slot.outline(), Math.round(heavier * 64));
            FreeType.FT_Outline_Translate(slot.outline(), 0, -Math.round(heavier * 32));
        }
        if (step > 0) FreeType.FT_Outline_Translate(slot.outline(), step * 64L / STEPS, 0);
        FreeType.FT_Render_Glyph(slot, FreeType.FT_RENDER_MODE_NORMAL);
        FT_Bitmap bitmap = slot.bitmap();
        int w = bitmap.width();
        int h = bitmap.rows();
        if (w == 0 || h == 0) return new Glyph(Atlas.NOTHING, 0, 0, 0, 0, advance);
        byte[] alpha = new byte[w * h];
        ByteBuffer pixels = bitmap.buffer(Math.abs(bitmap.pitch()) * h);
        for (int y = 0; y < h; y++) pixels.get(y * bitmap.pitch(), alpha, y * w, w);
        if (!shadow) return new Glyph(Atlas.put(alpha, w, h), w, h, slot.bitmap_left(), slot.bitmap_top(), advance);
        int margin = Shadow.margin(px);
        byte[] soft = Shadow.of(alpha, w, h, px);
        int sw = w + margin * 2;
        int sh = h + margin * 2;
        return new Glyph(Atlas.put(soft, sw, sh), sw, sh, slot.bitmap_left() - margin, slot.bitmap_top() + margin, advance);
    }

    /** Algarismos ocupam todos a mesma largura: um número que muda não faz o texto tremer. */
    float step(int code, Glyph g) { return (code >= '0' && code <= '9' ? digit : g.advance) + (g.advance == 0 ? 0 : track); }

    float inset(int code, Glyph g) { return code >= '0' && code <= '9' ? (digit - g.advance) / 2 : 0; }

    int steps() { return steps; }

    /** A mesma letra, mais grossa. */
    Type bold() { return family == Family.MEDIUM || family == Family.BOLD ? this : get(Family.MEDIUM, px, track); }

    /** O que vem depois de um "§": cor nova desfaz o negrito, como no jogo. */
    Type after(char code, Type now) { return code == 'l' || code == 'L' ? bold() : code == 'r' || code == 'R' || Colors.code(code) >= 0 ? this : now; }

    static boolean code(String text, int i) { return text.charAt(i) == '§' && i + 1 < text.length(); }

    public float width(String text) {
        float w = 0;
        Type now = this;
        for (int i = 0; i < text.length(); i++) {
            if (code(text, i)) {
                now = after(text.charAt(++i), now);
                continue;
            }
            int code = text.codePointAt(i);
            if (code > 0xFFFF) i++;
            w += now.step(code, now.glyph(code, 0));
        }
        return w == 0 ? 0 : w - track;
    }

    /** Quebra uma frase em linhas que cabem na largura. */
    public List<String> wrap(String text, float room) {
        List<String> lines = new ArrayList<>();
        String line = "";
        for (String word : text.split(" ")) {
            String longer = line.isEmpty() ? word : line + " " + word;
            if (line.isEmpty() || width(longer) <= room) line = longer;
            else {
                lines.add(line);
                line = word;
            }
        }
        lines.add(line);
        return lines;
    }

    /** Corta com reticências o que não cabe. */
    public String fit(String text, float room) {
        if (width(text) <= room) return text;
        float dots = width("…");
        int end = text.length();
        while (end > 0 && (width(text.substring(0, end)) + dots > room || text.charAt(end - 1) == '§')) end--;
        return text.substring(0, end).stripTrailing() + "…";
    }
}
