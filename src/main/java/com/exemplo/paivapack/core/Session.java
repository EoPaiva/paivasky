package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** As dungeons feitas em seguida, até a última pausa longa. */
public final class Session {
    /** Uma pausa maior do que isto começa outra sessão. */
    public static final long PAUSE = 45 * 60_000;
    /** Com menos do que isto não há o que resumir. */
    public static final int ENOUGH = 3;

    private Session() { }

    public static List<RunLog.Run> last(List<RunLog.Run> all) {
        List<RunLog.Run> session = new ArrayList<>();
        for (RunLog.Run r : all) {
            if (!session.isEmpty() && r.when - r.time - session.getLast().when > PAUSE) session.clear();
            session.add(r);
        }
        return session;
    }

    /** "8 dungeons em 1h 52min, média 5:20. Melhor: F7 em 4:58. 230k de XP, 3 mortes." */
    public static String story(List<RunLog.Run> runs) {
        long span = runs.getLast().when - runs.getFirst().when + runs.getFirst().time;
        long average = runs.stream().mapToLong(r -> r.time).sum() / runs.size();
        // A melhor é a que ficou mais abaixo da média do próprio andar: um F1 rápido não ganha de um M7
        RunLog.Run best = runs.stream().max(Comparator.comparingDouble(r -> runs.stream().filter(o -> o.floor.equals(r.floor)).mapToLong(o -> o.time).average().orElse(r.time) - r.time)).orElseThrow();
        double xp = runs.stream().mapToDouble(r -> r.xp).sum();
        int deaths = runs.stream().mapToInt(r -> r.deaths).sum();
        long minutes = Math.round(span / 60_000.0);
        String spent = minutes < 60 ? minutes + "min" : minutes / 60 + "h " + minutes % 60 + "min";
        return runs.size() + t(" dungeons em ", " dungeons in ") + spent + t(", média ", ", average ") + SkyTime.clock(average) + t(". Melhor: ", ". Best: ") + best.floor + t(" em ", " in ") + SkyTime.clock(best.time) + ". "
                + (xp > 0 ? SkyTime.number(xp) + t(" de XP, ", " XP, ") : "") + (deaths == 0 ? t("nenhuma morte", "no deaths") : deaths + (deaths == 1 ? t(" morte", " death") : t(" mortes", " deaths"))) + ".";
    }
}
