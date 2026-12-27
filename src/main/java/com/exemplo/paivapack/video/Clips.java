package com.exemplo.paivapack.video;

import com.exemplo.paivapack.core.Mp4;
import com.exemplo.paivapack.core.Yuv;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;
import javax.imageio.ImageIO;

/** A pasta dos vídeos de um perfil. */
public final class Clips {
    private Clips() { }

    public static long size(Path folder) {
        try (Stream<Path> files = Files.list(folder)) {
            long sum = 0;
            for (Path f : files.toList()) sum += Files.size(f);
            return sum;
        } catch (IOException e) {
            return 0; // a pasta só nasce com o primeiro vídeo
        }
    }

    /** Procura entre os exportados o vídeo inteiro com esta data no nome, e traz de volta. */
    public static boolean recover(Path exported, String stamp, Path to) {
        try (Stream<Path> files = Files.list(exported)) {
            List<Path> all = files.filter(f -> f.getFileName().toString().endsWith(stamp + ".mp4")).toList();
            for (Path f : all) {
                Mp4.read(f);
                Files.createDirectories(to.getParent());
                Files.copy(f, to);
                return true;
            }
        } catch (IOException e) {
            return false;
        }
        return false;
    }

    /** Escreve ao lado, abre do começo ao fim como um player faria, e só então o arquivo ganha o nome de verdade. */
    static String publish(Path folder, byte[] bytes, int frames, long length, long mark) throws IOException, Com.Refused {
        Path temp = Files.createTempFile(folder, "gravando-", ".tmp");
        Path ready = null;
        try {
            Files.write(temp, bytes);
            // O leitor do Windows escolhe pela extensão
            ready = Files.move(temp, temp.resolveSibling(temp.getFileName().toString().replace(".tmp", ".mp4")));
            Reader.Seen seen = Reader.read(ready, mark);
            if (seen.frames() < frames - 1 || Math.abs(seen.last() - length) > 1000) throw new IOException("o vídeo saiu com " + seen.frames() + " de " + frames + " quadros");
            String name = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH-mm-ss"));
            Path to = folder.resolve(name + ".mp4");
            for (int i = 2; Files.exists(to); i++) to = folder.resolve(name + " " + i + ".mp4");
            still(seen, folder.resolve(to.getFileName().toString().replace(".mp4", ".png")));
            Files.move(ready, to);
            return to.getFileName().toString();
        } finally {
            Files.deleteIfExists(temp);
            if (ready != null) Files.deleteIfExists(ready);
        }
    }

    /** A foto do momento, que a galeria e o card mostram. */
    private static void still(Reader.Seen seen, Path to) throws IOException {
        if (seen.still() == null) return;
        int w = seen.width();
        int h = seen.height();
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        image.setRGB(0, 0, w, h, Yuv.back(seen.still(), w, h), 0, w);
        ImageIO.write(image, "png", to.toFile());
    }

    /**
     * Há lugar para mais este? Com a limpeza ligada, os mais antigos saem primeiro, mas só se isso resolver. Os favoritos nunca saem.
     * @param gone recebe o nome de cada vídeo apagado
     */
    static boolean fits(Path folder, long bytes, long quota, boolean clean, Set<String> kept, Consumer<String> gone) throws IOException {
        if (folder.toFile().getUsableSpace() < bytes + (64L << 20)) return false;
        List<Path> all;
        try (Stream<Path> files = Files.list(folder)) {
            all = files.filter(f -> f.toString().endsWith(".mp4")).sorted(Comparator.comparing(f -> f.getFileName().toString())).toList();
        }
        long used = 0;
        long stays = 0;
        for (Path f : all) {
            used += Files.size(f);
            if (kept.contains(f.getFileName().toString())) stays += Files.size(f);
        }
        if (used + bytes <= quota) return true;
        if (!clean || stays + bytes > quota) return false;
        for (Path f : all) {
            String name = f.getFileName().toString();
            if (kept.contains(name)) continue;
            used -= Files.size(f);
            Files.delete(f);
            Files.deleteIfExists(folder.resolve(name.replace(".mp4", ".png")));
            gone.accept(name);
            if (used + bytes <= quota) return true;
        }
        return false;
    }
}
