package com.exemplo.paivapack.export;

import com.exemplo.paivapack.core.Config;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.text.Normalizer;
import java.util.Locale;

/** Os arquivos que o jogador pede para tirar do mod, e o que ele quer esconder neles. */
public final class Outbox {
    /** @param nick mostra o próprio nome @param money mostra patrimônio e valores @param date mostra o dia */
    public record Shown(boolean nick, boolean money, boolean date) {
        public static Shown of(Config c) { return new Shown(!c.shareNoNick, !c.shareNoMoney, !c.shareNoDate); }
    }

    private Outbox() { }

    /** Um nome que qualquer sistema aceita, sem pasta nem sinal estranho. */
    public static String safe(String name) {
        String plain = Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}+", "").replaceAll("[^A-Za-z0-9 _+-]+", " ").replaceAll("\\s+", " ").strip();
        if (plain.length() > 60) plain = plain.substring(0, 60).strip();
        return plain.isEmpty() || plain.toUpperCase(Locale.ROOT).matches("CON|PRN|AUX|NUL|COM\\d|LPT\\d") ? "PaivaSky " + plain : plain;
    }

    /** Escreve inteiro ao lado e troca: um disco cheio não deixa meio arquivo. */
    public static void write(Path to, byte[] bytes) throws IOException {
        Files.createDirectories(to.getParent());
        Path temp = to.resolveSibling(to.getFileName() + ".tmp");
        try {
            Files.write(temp, bytes);
            Files.move(temp, to, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
