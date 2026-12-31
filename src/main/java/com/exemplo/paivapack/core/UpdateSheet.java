package com.exemplo.paivapack.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** A folha assinada de cada versão: o que baixar, para quem serve e até quando vale. Sem a assinatura certa, nada é instalado. */
public final class UpdateSheet {
    /** @param loader o Fabric Loader mais antigo que serve */
    public record Item(String edition, String version, List<String> minecraft, String loader, int java, String name, long size, String sha256) { }

    /** @param number só cresce: uma folha antiga não volta a valer @param until em segundos */
    public record Sheet(long number, long until, List<Item> items) { }

    /** Quem está jogando. */
    public record Mine(boolean full, String version, String minecraft, String loader, int java) { }

    public enum No {
        SIGNATURE("A assinatura não confere. Nada foi instalado.", "The signature does not match. Nothing was installed."),
        OLD("Os dados desta versão são antigos demais para confiar.", "This version's data is too old to trust."),
        FIT("Esta versão não serve para o seu Minecraft, Fabric ou Java.", "This version does not fit your Minecraft, Fabric or Java."),
        FILE("O arquivo baixado não é o que foi publicado.", "The downloaded file is not the published one.");

        public final String pt, en;

        No(String pt, String en) {
            this.pt = pt;
            this.en = en;
        }
    }

    public static final class Refused extends Exception {
        public final No why;

        public Refused(No why) {
            super(why.name());
            this.why = why;
        }
    }

    public static final String ID = "paivapack";
    public static final long BIGGEST = 80L * 1024 * 1024;
    private static final Pattern NAME = Pattern.compile("PaivaSky-(Completa|Basica)-[0-9a-z.-]{5,40}\\.jar");

    private UpdateSheet() { }

    public static PublicKey key(String base64) throws GeneralSecurityException {
        return KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(base64.strip())));
    }

    /** A assinatura é conferida antes de qualquer leitura. */
    public static Sheet read(byte[] json, String signature, PublicKey key) throws Refused {
        try {
            Signature s = Signature.getInstance("Ed25519");
            s.initVerify(key);
            s.update(json);
            if (!s.verify(Base64.getDecoder().decode(signature.strip()))) throw new Refused(No.SIGNATURE);
            JsonObject all = JsonParser.parseString(new String(json, StandardCharsets.UTF_8)).getAsJsonObject();
            if (!all.get("id").getAsString().equals(ID)) throw new Refused(No.SIGNATURE);
            List<Item> items = new ArrayList<>();
            for (JsonElement e : all.getAsJsonArray("files")) {
                JsonObject f = e.getAsJsonObject();
                List<String> games = new ArrayList<>();
                f.getAsJsonArray("minecraft").forEach(g -> games.add(g.getAsString()));
                items.add(new Item(f.get("edition").getAsString(), f.get("version").getAsString(), games, f.get("loader").getAsString(), f.get("java").getAsInt(), f.get("name").getAsString(), f.get("size").getAsLong(), f.get("sha256").getAsString()));
            }
            return new Sheet(all.get("number").getAsLong(), all.get("until").getAsLong(), items);
        } catch (GeneralSecurityException | RuntimeException e) {
            throw new Refused(No.SIGNATURE);
        }
    }

    /** O arquivo desta pessoa: a mesma edição, mais novo e que sirva no jogo dela. @param seen a maior folha já vista @param now em segundos */
    public static Item choose(Sheet s, Mine mine, String version, long seen, long now) throws Refused {
        if (s.number < seen || now > s.until) throw new Refused(No.OLD);
        String edition = mine.full ? "Completa" : "Basica";
        for (Item i : s.items) {
            if (!i.edition.equals(edition) || !i.version.equals(version)) continue;
            if (Releases.compare(i.version, mine.version) <= 0) throw new Refused(No.OLD);
            if (!NAME.matcher(i.name).matches() || !i.name.equals("PaivaSky-" + edition + "-" + version + ".jar") || i.size <= 0 || i.size > BIGGEST || !i.sha256.matches("[0-9a-f]{64}")) throw new Refused(No.FILE);
            if (!i.minecraft.contains(mine.minecraft) || mine.java < i.java || !atLeast(mine.loader, i.loader)) throw new Refused(No.FIT);
            return i;
        }
        throw new Refused(No.FIT);
    }

    /** Números separados por ponto; o que vem depois deles não conta. */
    static boolean atLeast(String have, String need) {
        String[] a = have.replaceAll("[^0-9.].*", "").split("\\."), b = need.replaceAll("[^0-9.].*", "").split("\\.");
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int x = i < a.length && !a[i].isEmpty() ? Integer.parseInt(a[i]) : 0, y = i < b.length && !b[i].isEmpty() ? Integer.parseInt(b[i]) : 0;
            if (x != y) return x > y;
        }
        return true;
    }

    /** O arquivo é exatamente o que a folha descreve: tamanho, conteúdo, mod, versão e edição. */
    public static void inspect(Path file, Item item) throws Refused {
        try {
            if (Files.isSymbolicLink(file) || Files.size(file) != item.size || !UpdateSwap.hash(file).equals(item.sha256)) throw new Refused(No.FILE);
            try (ZipFile zip = new ZipFile(file.toFile())) {
                ZipEntry e = zip.getEntry("fabric.mod.json");
                if (e == null || e.getSize() > 65_536) throw new Refused(No.FILE);
                try (InputStream in = zip.getInputStream(e)) {
                    JsonObject mod = JsonParser.parseString(new String(in.readNBytes(65_536), StandardCharsets.UTF_8)).getAsJsonObject();
                    if (!mod.get("id").getAsString().equals(ID) || !mod.get("version").getAsString().equals(item.version)) throw new Refused(No.FILE);
                }
            }
        } catch (IOException | RuntimeException e) {
            throw new Refused(No.FILE);
        }
    }
}
