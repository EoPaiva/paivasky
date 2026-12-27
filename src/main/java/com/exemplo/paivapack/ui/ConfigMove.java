package com.exemplo.paivapack.ui;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.ConfigFile;
import com.exemplo.paivapack.core.ConfigFile.Part;
import com.exemplo.paivapack.core.ConfigFile.Read;
import com.exemplo.paivapack.core.SafeFile;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.hud.Hud;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Guarda a configuração em um arquivo e traz outra para o jogo aberto, sem reiniciar. */
public final class ConfigMove {
    private static final Logger LOG = LoggerFactory.getLogger("PaivaPack");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");
    private static final int SHOWN = 40;

    private static Path folder;
    private static Path before;

    /** O que mudaria. @param plain sem risco nenhum @param careful têm risco, agem ou falam pelo jogador, ou deixariam de o proteger */
    record Plan(String name, Read read, List<Feature> plain, List<Feature> careful) { }

    private ConfigMove() { }

    public static void register(Path files, Path undo) {
        folder = files;
        before = undo;
    }

    static Path folder() { return folder; }

    /** @return nulo se não deu para gravar */
    static Path save() {
        Path file = folder.resolve("paivasky_" + LocalDateTime.now().format(STAMP) + ".json");
        return write(file) ? file : null;
    }

    private static boolean write(Path file) {
        String version = FabricLoader.getInstance().getModContainer("paivapack").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("");
        try {
            String text = ConfigFile.write(PaivaPack.config(), version);
            if (ConfigFile.own(text) == null) return false; // uma cópia que não abre não serve de volta
            SafeFile.write(file, text);
            return true;
        } catch (IOException e) {
            LOG.warn("Não consegui gravar a configuração", e);
            return false;
        }
    }

    /** Os mais novos primeiro. */
    static List<Path> files() {
        if (!Files.isDirectory(folder)) return List.of();
        try (var all = Files.list(folder)) {
            return all.filter(p -> p.getFileName().toString().endsWith(".json")).sorted(Comparator.comparingLong((Path p) -> p.toFile().lastModified()).reversed()).limit(SHOWN).toList();
        } catch (IOException e) {
            LOG.warn("Não consegui listar as configurações", e);
            return List.of();
        }
    }

    /** @return nulo se o arquivo não é uma configuração do mod */
    static Plan open(Path file) { return open(file, false); }

    private static Plan open(Path file, boolean own) {
        try {
            if (!Files.isRegularFile(file) || Files.size(file) > ConfigFile.LIMIT) return null;
            String text = Files.readString(file);
            Read read = own ? ConfigFile.own(text) : ConfigFile.read(text);
            return read == null ? null : plan(file.getFileName().toString().replaceFirst("\\.json$", ""), read);
        } catch (IOException e) {
            LOG.warn("Não consegui ler a configuração", e);
            return null;
        }
    }

    private static Plan plan(String name, Read read) {
        List<Feature> plain = new ArrayList<>(), careful = new ArrayList<>();
        for (Feature f : Feature.all()) {
            Boolean wanted = f.option().isEmpty() ? null : read.on(f.option());
            if (wanted == null || wanted == f.on()) continue;
            (OptionCopy.shared(f) && (wanted || !OptionCopy.GUARDS.contains(f.option())) ? plain : careful).add(f);
        }
        return new Plan(name, read, plain, careful);
    }

    /** Guarda o que vale agora e troca. @return falso se não deu para guardar: sem volta, nada muda */
    static boolean take(Plan plan, Set<Part> parts) {
        if (!write(before)) return false;
        put(plan, parts);
        return true;
    }

    private static void put(Plan plan, Set<Part> parts) {
        Config config = PaivaPack.config();
        if (parts.contains(Part.SETTINGS)) for (Feature f : plan.plain) f.set(plan.read.on(f.option()));
        if (parts.contains(Part.GUARDS)) for (Feature f : plan.careful) f.set(plan.read.on(f.option()));
        for (Part p : parts) plan.read.take(config, p);
        config.save();
        Words.use(config.language, Minecraft.getInstance().options.languageCode);
        Hud.touch();
    }

    static boolean canUndo() { return Files.isRegularFile(before); }

    /** Antes de um código de amigo, que não passa pela prévia. */
    static boolean remember() { return write(before); }

    static boolean undo() {
        Plan old = open(before, true);
        if (old == null) return false;
        put(old, Set.of(Part.values()));
        try {
            Files.deleteIfExists(before);
        } catch (IOException e) {
            LOG.warn("Não consegui apagar a cópia de antes", e);
        }
        return true;
    }
}
