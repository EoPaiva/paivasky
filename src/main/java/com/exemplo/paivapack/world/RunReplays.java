package com.exemplo.paivapack.world;

import com.exemplo.paivapack.core.Replay;
import com.exemplo.paivapack.core.ReplayShelf;
import com.exemplo.paivapack.core.RunLog;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import org.slf4j.LoggerFactory;

/** Os replays guardados: cada perfil tem a sua pasta, para um não apagar os recordes do outro. */
public final class RunReplays {
    private static Path folder;
    /** Onde ficam as corridas de antes de o Hypixel dizer o perfil, e as de antes de cada um ter a sua pasta. */
    private static ReplayShelf common;
    private static ReplayShelf shelf;

    private RunReplays() { }

    public static void register(Path savedIn) {
        folder = savedIn;
        common = new ReplayShelf(savedIn);
        shelf = common;
    }

    /** @param log as corridas deste perfil, já lidas */
    static void enter(String profile, RunLog log) {
        shelf = new ReplayShelf(folder.resolve(profile));
        try {
            shelf.adopt(common, log.runs().stream().map(r -> r.when).toList());
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui trazer os replays deste perfil", e);
        }
    }

    public static void save(RunLog.Run run, Replay replay) {
        if (replay == null) return;
        try {
            replay.save(shelf.file(run.when));
            if (shelf == common) return; // aqui há os de outros perfis: não dá para saber quais são recordes
            Set<Long> best = new HashSet<>();
            for (String floor : RunCoach.log().floors()) {
                RunLog.Run fastest = best(floor);
                if (fastest != null) best.add(fastest.when);
            }
            shelf.prune(best);
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui guardar o replay", e);
        }
    }

    public static boolean has(RunLog.Run run) { return shelf.has(run.when); }

    /** A corrida mais rápida do andar que tem replay, ou nulo. */
    static RunLog.Run best(String floor) {
        return RunCoach.log().runs(floor).stream().sorted(Comparator.comparingLong(r -> r.time)).filter(RunReplays::has).findFirst().orElse(null);
    }

    /** Nulo se a corrida não tem replay. */
    public static Replay of(RunLog.Run run) { return Replay.load(shelf.file(run.when)); }
}
