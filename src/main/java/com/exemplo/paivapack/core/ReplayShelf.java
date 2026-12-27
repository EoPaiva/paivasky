package com.exemplo.paivapack.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/** Os replays de um perfil: um arquivo para cada uma das últimas corridas, com a hora dela no nome. */
public final class ReplayShelf {
    public static final int KEPT = 30;
    private static final String END = ".replay";
    private final Path folder;

    public ReplayShelf(Path folder) { this.folder = folder; }

    public Path file(long when) { return folder.resolve(when + END); }

    public boolean has(long when) { return Files.exists(file(when)); }

    /** Apaga os mais antigos, menos os recordes. */
    public void prune(Collection<Long> best) throws IOException {
        List<Path> all = files();
        for (int i = KEPT; i < all.size(); i++) if (!best.contains(when(all.get(i)))) Files.deleteIfExists(all.get(i));
    }

    /** Traz da pasta comum os que são das corridas deste perfil. Os outros ficam lá até o perfil deles entrar. */
    public void adopt(ReplayShelf common, Collection<Long> runs) throws IOException {
        Set<Long> mine = new HashSet<>(runs);
        for (Path f : common.files()) {
            if (!mine.contains(when(f))) continue;
            Files.createDirectories(folder);
            Files.move(f, file(when(f)), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** Do mais novo ao mais antigo. */
    private List<Path> files() throws IOException {
        if (!Files.isDirectory(folder)) return List.of();
        try (Stream<Path> files = Files.list(folder)) {
            return files.filter(f -> when(f) >= 0).sorted(Comparator.comparingLong(ReplayShelf::when).reversed()).toList();
        }
    }

    private static long when(Path file) {
        String name = file.getFileName().toString();
        return name.matches("\\d{1,18}\\.replay") ? Long.parseLong(name.substring(0, name.length() - END.length())) : -1;
    }
}
