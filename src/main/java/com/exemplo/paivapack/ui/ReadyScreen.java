package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Ready;
import com.exemplo.paivapack.core.Ready.Verdict;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.ReadyWatch;
import com.exemplo.paivapack.world.RunCoach;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Dá para eu passar? Cada andar e cada slayer, pela conta do que o jogador já fez. */
public final class ReadyScreen extends PlainScreen {
    private static final int CARE = 0xFFD58A;
    private static final List<String> TIERS = List.of("I", "II", "III", "IV", "V");

    private record Slayer(String name, Ready.Fight fight) { }

    private final List<Ready.Floor> floors;
    private final List<Slayer> slayers = new ArrayList<>();

    public ReadyScreen() {
        String me = Minecraft.getInstance().getUser().getName();
        floors = Ready.FLOORS.stream().map(f -> Ready.floor(RunCoach.log().runs(), f, me)).toList();
        for (String kind : Ready.SLAYERS) {
            Slayer safe = null;
            for (String tier : TIERS) {
                String name = kind + " " + tier;
                if (!ReadyWatch.known(name)) continue;
                Slayer s = new Slayer(name, ReadyWatch.fight(name));
                if (s.fight.verdict() == Verdict.EASY) {
                    safe = s;
                    continue;
                }
                if (safe != null) slayers.add(safe); // o último tranquilo e o primeiro que não é
                safe = null;
                slayers.add(s);
                break;
            }
            if (safe != null) slayers.add(safe);
        }
    }

    public static String word(Verdict v) {
        return switch (v) {
            case EASY -> t("Tranquilo", "Easy");
            case CAREFUL -> t("Dá, com cuidado", "Doable, be careful");
            case NOT_YET -> t("Ainda não", "Not yet");
            case UNKNOWN -> t("Sem dados", "No data");
        };
    }

    public static int color(Verdict v) {
        return switch (v) {
            case EASY -> Colors.READY;
            case CAREFUL -> CARE;
            case NOT_YET -> Colors.DANGER;
            case UNKNOWN -> Colors.DIM;
        };
    }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        float y = header(t("Dá para passar?", "Can I beat it?"), t("Uma estimativa pelas suas últimas corridas e pelo dano que você já deu. Pare o mouse em uma linha para ver a conta.",
                "An estimate from your latest runs and the damage you already dealt. Hover a line to see the math."));
        float gap = 72 * s;
        float width = (w - 2 * margin - gap) / 2;
        float right = margin + width + gap;
        float left = head("Dungeons", "", Colors.WHITE, margin, y, width);
        float step = Math.min(34 * s, (bottom - left) / floors.size());
        for (int i = 0; i < floors.size(); i++) {
            Ready.Floor f = floors.get(i);
            row("floor:" + Ready.FLOORS.get(i), Ready.FLOORS.get(i), f.verdict() == Verdict.UNKNOWN ? Colors.DIM : Colors.WHITE, word(f.verdict()), color(f.verdict()), about(Ready.FLOORS.get(i), f), margin, left, width, i, null);
            left += step;
        }
        float at = head("Slayers", "", Colors.WHITE, right, y, width);
        if (slayers.isEmpty()) {
            words(t("Abra o menu de um slayer uma vez para o mod ler a vida dos bosses, e mate um. Depois disso ele diz se o próximo nível já dá.",
                    "Open a slayer's menu once so the mod reads the bosses' health, and kill one. After that it tells you if the next tier is doable."), right, at, width);
            return;
        }
        int order = 0;
        for (Slayer l : slayers) {
            if (at > bottom) return;
            String time = l.fight.verdict() == Verdict.UNKNOWN ? "" : "  " + SkyTime.clock(Math.round(l.fight.time() * 1000));
            row("slayer:" + l.name, l.name, Colors.WHITE, word(l.fight.verdict()) + time, color(l.fight.verdict()), about(l), right, at, width, order++, null);
            at += 34 * s;
        }
    }

    private static List<String> about(String floor, Ready.Floor f) {
        if (f.verdict() == Verdict.UNKNOWN) return List.of(floor, t("Faça três corridas neste andar ou no anterior", "Do three runs on this floor or the one before"));
        List<String> lines = new ArrayList<>(List.of(f.from().equals(floor) ? floor : floor + t(", pelo que você faz no ", ", from how you do on ") + f.from()));
        lines.add(t("Pontuação média: ", "Average score: ") + Math.round(f.score()));
        lines.add(t("Tempo médio: ", "Average time: ") + SkyTime.clock(f.time()));
        lines.add(t("Suas mortes por corrida: ", "Your deaths per run: ") + SkyTime.number(f.deaths()));
        lines.add(f.runs() + t(" corridas no histórico", " runs in the history"));
        return lines;
    }

    private static List<String> about(Slayer l) {
        List<String> lines = new ArrayList<>(List.of(l.name, t("Vida: ", "Health: ") + com.exemplo.paivapack.core.Prices.format(ReadyWatch.health(l.name))));
        if (l.fight.verdict() == Verdict.UNKNOWN) lines.add(t("Mate um deste tipo para o mod medir o seu dano", "Kill one of this kind so the mod measures your damage"));
        else lines.add(t("Luta estimada: ", "Estimated fight: ") + SkyTime.clock(Math.round(l.fight.time() * 1000)));
        lines.add(l.fight.alive() > 0 ? t("Sem se curar você aguenta ", "Without healing you last ") + Math.round(l.fight.alive()) + " s"
                : t("Abra o /stats para contar também a sua defesa", "Open /stats to count your defense too"));
        return lines;
    }
}
