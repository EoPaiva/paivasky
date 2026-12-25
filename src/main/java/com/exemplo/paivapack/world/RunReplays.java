package com.exemplo.paivapack.world;

import com.exemplo.paivapack.core.Replay;
import com.exemplo.paivapack.core.RunLog;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.slf4j.LoggerFactory;

/** Os replays guardados: um arquivo para cada uma das últimas corridas. */
public final class RunReplays {
    private static final int KEPT = 30;
    private static final String END = ".replay";
    private static Path folder;

    private RunReplays() { }

    public static void register(Path savedIn) { folder = savedIn; }

    private static Path file(RunLog.Run run) { return folder.resolve(run.when + END); }

    public static void save(RunLog.Run run, Replay replay) {
        if (replay == null) return;
        try {
            replay.save(file(run));
            List<Path> all;
            try (Stream<Path> files = Files.list(folder)) {
                all = files.filter(f -> f.getFileName().toString().endsWith(END)).sorted(Comparator.comparing((Path f) -> f.getFileName().toString()).reversed()).toList();
            }
            Set<Path> best = new HashSet<>();
            for (String floor : RunCoach.log().floors()) {
                RunLog.Run fastest = best(floor);
                if (fastest != null) best.add(file(fastest));
            }
            for (int i = KEPT; i < all.size(); i++) if (!best.contains(all.get(i))) Files.deleteIfExists(all.get(i));
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui guardar o replay", e);
        }
    }

    public static boolean has(RunLog.Run run) { return Files.exists(file(run)); }

    /** A corrida mais rápida do andar que tem replay, ou nulo. */
    static RunLog.Run best(String floor) {
        return RunCoach.log().runs(floor).stream().sorted(Comparator.comparingLong(r -> r.time)).filter(RunReplays::has).findFirst().orElse(null);
    }

    /** Nulo se a corrida não tem replay. */
    public static Replay of(RunLog.Run run) { return Replay.load(file(run)); }
}
