package com.exemplo.paivapack.ui;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.slf4j.LoggerFactory;

/** As fotos que uma tela mostra: lidas fora do desenho, já pequenas, e soltas quando ela fecha. */
public final class Pictures implements AutoCloseable {
    public record Photo(Identifier id, int width, int height) { }

    private static final int MOST = 24;
    private static int count;
    private final Map<String, Photo> photos = new LinkedHashMap<>(16, 0.75F, true);
    private boolean closed;

    /** @param width a largura em que ela vai aparecer @return nulo enquanto é lida, ou se não existe */
    public Photo get(Path file, int width) {
        String key = file + "|" + width;
        if (photos.containsKey(key)) return photos.get(key);
        photos.put(key, null);
        Util.ioPool().execute(() -> {
            NativeImage image = null;
            try {
                if (Files.exists(file)) image = read(file, width);
            } catch (IOException | RuntimeException e) {
                LoggerFactory.getLogger("PaivaPack").warn("Não consegui ler a foto", e);
            }
            NativeImage done = image;
            if (done != null) Minecraft.getInstance().execute(() -> put(key, done));
        });
        return null;
    }

    /** O arquivo mudou ou voltou: lê de novo. */
    public void forget() { photos.values().removeIf(p -> p == null); }

    private static NativeImage read(Path file, int width) throws IOException {
        try (var in = ImageIO.createImageInputStream(file.toFile())) {
            var readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) throw new IOException("não é uma imagem");
            ImageReader reader = readers.next();
            try {
                reader.setInput(in, true, true);
                var how = reader.getDefaultReadParam();
                int step = Math.max(1, reader.getWidth(0) / Math.max(1, width));
                how.setSourceSubsampling(step, step, 0, 0);
                BufferedImage all = reader.read(0, how);
                NativeImage out = new NativeImage(all.getWidth(), all.getHeight(), false);
                for (int y = 0; y < all.getHeight(); y++) for (int x = 0; x < all.getWidth(); x++) out.setPixel(x, y, all.getRGB(x, y) | 0xFF000000);
                return out;
            } finally {
                reader.dispose();
            }
        }
    }

    private void put(String key, NativeImage image) {
        if (closed) {
            image.close();
            return;
        }
        Identifier id = Identifier.fromNamespaceAndPath("paivapack", "foto/" + ++count);
        int w = image.getWidth();
        int h = image.getHeight();
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "PaivaPack foto", image));
        photos.put(key, new Photo(id, w, h));
        var all = photos.values().iterator();
        for (int over = photos.size() - MOST; over > 0 && all.hasNext(); over--) {
            Photo old = all.next();
            all.remove();
            if (old != null) Minecraft.getInstance().getTextureManager().release(old.id);
        }
    }

    @Override
    public void close() {
        closed = true;
        for (Photo p : photos.values()) if (p != null) Minecraft.getInstance().getTextureManager().release(p.id);
        photos.clear();
    }
}
