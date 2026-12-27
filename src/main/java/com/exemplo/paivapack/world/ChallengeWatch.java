package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Challenges;
import com.exemplo.paivapack.core.Challenges.Challenge;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.paint.Colors;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import net.minecraft.client.Minecraft;

/** Diz na hora em que um desafio do dia é cumprido. */
public final class ChallengeWatch {
    /** Um desafio e como ele está. @param best o melhor de hoje, na medida do alvo */
    public record State(Challenge what, double best, boolean ready) { }

    private static final long EVERY = 5000;
    private static final String DONE = "desafio.feito.";
    private static long looked;
    /** Os que o mod viu por fazer. */
    private static final java.util.Set<String> open = new java.util.HashSet<>();

    private ChallengeWatch() { }

    public static void register() {
        SkyBlock.onRead(() -> {
            long now = System.currentTimeMillis();
            if (!PaivaPack.config().dailyChallenges || !SkyBlock.active() || now - looked < EVERY) return;
            looked = now;
            long day = Purse.today();
            for (State s : today()) {
                String key = DONE + s.what.kind();
                if (!s.ready) open.add(day + key);
                if (!s.ready || Notes.book().get(key) == day) continue;
                Notes.book().set(key, day);
                // Um que já estava feito quando o jogo abriu não é um momento de agora
                if (open.contains(day + key)) Highlights.goal(s.what.text(), 0, 0);
                long row = Challenges.finished(Notes.book(), day);
                Alerts.show(t("Desafio feito", "Challenge done"), s.what.text() + (row > 1 ? t(". " + row + " dias seguidos", ". " + row + " days in a row") : ""), Colors.READY, 1.2F);
            }
        });
    }

    public static List<State> today() {
        long day = Purse.today();
        long since = LocalDate.ofEpochDay(day).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
        String me = Minecraft.getInstance().getUser().getName();
        var runs = RunCoach.log().runs();
        double earned = Challenges.earned(Notes.book(), day);
        return Challenges.today(runs, me, PaivaPack.config().coinLedger ? Challenges.usual(Notes.book(), day) : 0, since).stream()
                .map(c -> new State(c, c.done(runs, me, earned, since), c.ready(runs, me, earned, since))).toList();
    }
}
