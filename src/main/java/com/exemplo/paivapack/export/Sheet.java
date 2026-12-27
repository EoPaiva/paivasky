package com.exemplo.paivapack.export;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.font.TextAttribute;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;

/** Uma imagem desenhada do zero, no tamanho final e com a letra do mod. Não é um recorte da tela, e não usa a placa de vídeo. */
public final class Sheet {
    public enum Face { LIGHT("InterDisplay-Light"), REGULAR("Inter-Regular"), MEDIUM("Inter-Medium");

        private final String file;

        Face(String file) { this.file = file; }
    }

    public static final int WHITE = 0xFFFFFF;
    public static final int DIM = 0x9A9A9A;
    private static final FontRenderContext PLAIN = new FontRenderContext(null, true, true);
    private static final Map<Face, Font> faces = new ConcurrentHashMap<>();
    private static final Map<String, Font> sized = new ConcurrentHashMap<>();

    public final int width;
    public final int height;
    private final BufferedImage image;
    private final Graphics2D g;

    public Sheet(int width, int height) {
        System.setProperty("java.awt.headless", "true"); // só papel: nunca abre janela
        this.width = width;
        this.height = height;
        image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, width, height);
    }

    private static Font face(Face f) {
        return faces.computeIfAbsent(f, one -> {
            try (InputStream in = Sheet.class.getResourceAsStream("/assets/paivapack/fontes/" + one.file + ".ttf")) {
                return Font.createFont(Font.TRUETYPE_FONT, in);
            } catch (IOException | FontFormatException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    private static Font font(Face f, float size) {
        return sized.computeIfAbsent(f + ":" + size, k -> face(f).deriveFont(size).deriveFont(Map.of(TextAttribute.KERNING, TextAttribute.KERNING_ON, TextAttribute.TRACKING, f == Face.LIGHT ? -0.035F : 0F)));
    }

    private record Run(Font font, String text) {
        float width() { return (float) font.getStringBounds(text, PLAIN).getWidth(); }
    }

    /** A letra do mod não tem todos os sinais: só o que falta sai com a do sistema. */
    private static List<Run> runs(Face f, float size, String text) {
        Font mine = font(f, size);
        if (mine.canDisplayUpTo(text) < 0) return text.isEmpty() ? List.of() : List.of(new Run(mine, text));
        Font other = new Font(Font.SANS_SERIF, Font.PLAIN, 1).deriveFont(size);
        List<Run> all = new ArrayList<>();
        int from = 0;
        while (from < text.length()) {
            boolean has = mine.canDisplay(text.codePointAt(from));
            int to = from;
            while (to < text.length() && mine.canDisplay(text.codePointAt(to)) == has) to = text.offsetByCodePoints(to, 1);
            all.add(new Run(has ? mine : other, text.substring(from, to)));
            from = to;
        }
        return all;
    }

    public static float width(Face f, float size, String text) {
        float all = 0;
        for (Run r : runs(f, size, text)) all += r.width();
        return all;
    }

    public static String fit(Face f, float size, String text, float room) {
        if (width(f, size, text) <= room) return text;
        int end = text.length();
        while (end > 0 && width(f, size, text.substring(0, end).stripTrailing() + "…") > room) end = text.offsetByCodePoints(end, -1);
        return text.substring(0, end).stripTrailing() + "…";
    }

    /** O maior tamanho, de "most" até "least", em que o texto cabe em "lines" linhas. */
    public static float grow(Face f, float most, float least, String text, float room, int lines) {
        for (float size = most; size > least; size -= 2) if (wrap(f, size, text, room, 99).size() <= lines) return size;
        return least;
    }

    /** Quebra nas palavras; o que passa do limite de linhas termina em reticências. */
    public static List<String> wrap(Face f, float size, String text, float room, int lines) {
        List<String> out = new ArrayList<>();
        String line = "";
        for (String word : text.strip().split("\\s+")) {
            while (width(f, size, word) > room) { // uma palavra sozinha maior que a página
                int cut = word.length();
                while (cut > 1 && width(f, size, word.substring(0, cut)) > room) cut = word.offsetByCodePoints(cut, -1);
                if (!line.isEmpty()) out.add(line);
                line = "";
                if (cut >= word.length()) break;
                out.add(word.substring(0, cut));
                word = word.substring(cut);
            }
            String next = line.isEmpty() ? word : line + " " + word;
            if (width(f, size, next) <= room) line = next;
            else {
                out.add(line);
                line = word;
            }
        }
        if (!line.isEmpty()) out.add(line);
        if (out.size() <= lines) return out;
        List<String> kept = new ArrayList<>(out.subList(0, lines - 1));
        kept.add(fit(f, size, String.join(" ", out.subList(lines - 1, out.size())), room));
        return kept;
    }

    public float text(Face f, float size, String text, float x, float base, int color) { return text(f, size, text, x, base, color, 1); }

    public float text(Face f, float size, String text, float x, float base, int color, double alpha) {
        g.setColor(color(color, alpha));
        float at = x;
        for (Run r : runs(f, size, text)) {
            g.setFont(r.font);
            g.drawString(r.text, at, base);
            at += r.width();
        }
        return at - x;
    }

    public void right(Face f, float size, String text, float end, float base, int color) { text(f, size, text, end - width(f, size, text), base, color); }

    private static Color color(int rgb, double alpha) { return new Color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) Math.round(Math.clamp(alpha, 0, 1) * 255)); }

    public void rect(double x, double y, double w, double h, int color, double alpha) {
        g.setColor(color(color, alpha));
        g.fill(new Rectangle2D.Double(x, y, w, h));
    }

    public void round(double x, double y, double w, double h, double r, int color, double alpha) {
        g.setColor(color(color, alpha));
        g.fill(new RoundRectangle2D.Double(x, y, w, h, r * 2, r * 2));
    }

    public void ring(double x, double y, double w, double h, double r, double thick, int color, double alpha) {
        g.setColor(color(color, alpha));
        g.setStroke(new BasicStroke((float) thick));
        g.draw(new RoundRectangle2D.Double(x, y, w, h, r * 2, r * 2));
    }

    public void line(double x0, double y0, double x1, double y1, double thick, int color, double alpha) {
        g.setColor(color(color, alpha));
        g.setStroke(new BasicStroke((float) thick, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new java.awt.geom.Line2D.Double(x0, y0, x1, y1));
    }

    /** Uma foto que cobre a área toda, sem deformar. */
    public void picture(BufferedImage photo, double x, double y, double w, double h, double alpha) {
        double scale = Math.max(w / photo.getWidth(), h / photo.getHeight());
        double pw = photo.getWidth() * scale;
        double ph = photo.getHeight() * scale;
        Shape before = g.getClip();
        var mix = g.getComposite();
        g.clip(new Rectangle2D.Double(x, y, w, h));
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) alpha));
        g.drawImage(photo, (int) Math.round(x + (w - pw) / 2), (int) Math.round(y + (h - ph) / 2), (int) Math.round(pw), (int) Math.round(ph), null);
        g.setComposite(mix);
        g.setClip(before);
    }

    /** Escurece de um lado para o outro, para o texto se ler por cima da foto. */
    public void shade(double x, double y, double w, double h, boolean across, double from, double to) {
        g.setPaint(new GradientPaint((float) x, (float) y, color(0, from), (float) (across ? x + w : x), (float) (across ? y : y + h), color(0, to)));
        g.fill(new Rectangle2D.Double(x, y, w, h));
    }

    /** O PNG sai sem nenhum dado além da imagem. */
    public byte[] png() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    public BufferedImage image() { return image; }
}
