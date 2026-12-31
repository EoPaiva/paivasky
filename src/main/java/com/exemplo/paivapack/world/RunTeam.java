package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Brand;
import com.exemplo.paivapack.core.DungeonGrid;
import com.exemplo.paivapack.core.DungeonRun;
import com.exemplo.paivapack.core.RunLog;
import com.exemplo.paivapack.core.SameRoom;
import com.exemplo.paivapack.core.SecretShare;
import com.exemplo.paivapack.core.TeamRun;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.player.PlayerSource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.MutableComponent;

/**
 * Quantas salas e quantos secrets cada um do time fez, no fim da corrida. As salas vêm do mapa. Os secrets o jogo não conta por pessoa: vêm do
 * total que o Hypixel guarda de cada jogador, lido uma vez no começo e uma no fim. Sem ele, vale a estimativa de {@link SecretShare}.
 */
public final class RunTeam {
    /** O nosso servidor guarda cada resposta por cinco minutos: antes disso, o número do fim seria o mesmo do começo. */
    public static long kept = 5 * 60_000 + 5000;
    /** O Hypixel leva um instante para somar os últimos. */
    private static final long SETTLED = 2000;
    /** Mais que isto depois do fim, as salas saem na frente. */
    private static final long PATIENCE = 9000;

    /** Uma corrida que já acabou e ainda espera os secrets. */
    private static final class Ending {
        private final RunLog.Run run;
        private final Map<String, Long> before;
        private final Map<String, UUID> ids;
        private final long over;
        private final long ask;
        private final Runnable saved;
        private int waiting = -1;
        private boolean told;
        /** Algum número veio do Hypixel. */
        private boolean exact;

        private Ending(RunLog.Run run, long over, long ask, Runnable saved) {
            this.run = run;
            this.before = new HashMap<>(start);
            this.ids = new HashMap<>(RunTeam.ids);
            this.over = over;
            this.ask = ask;
            this.saved = saved;
        }
    }

    private static final Map<String, UUID> ids = new HashMap<>();
    /** O total de cada um quando a corrida começou. */
    private static final Map<String, Long> start = new HashMap<>();
    private static final List<Ending> endings = new ArrayList<>();
    private static TeamRun team = new TeamRun();
    private static SameRoom same = new SameRoom();
    private static SecretShare share = new SecretShare();
    private static long asked;

    private RunTeam() { }

    static void register() {
        SkyBlock.onLeave(RunTeam::clear);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (!endings.isEmpty()) endings.removeIf(RunTeam::step); });
    }

    private static void clear() {
        ids.clear();
        start.clear();
        team = new TeamRun();
        same = new SameRoom();
        share = new SecretShare();
        asked = 0;
    }

    /** Chamado quando o mapa é lido. @param where o quadrado de cada um, com o jogador; @param colors a cor da classe de cada um */
    static void map(DungeonGrid grid, Map<String, DungeonGrid.Cell> where, Map<String, Integer> colors) {
        if (!Dungeon.run.running()) return;
        long now = System.currentTimeMillis();
        String mate = PaivaPack.config().sameRoom ? same.look(grid, where, Minecraft.getInstance().getUser().getName(), now) : null;
        if (mate != null) Alerts.show(t("Dois na mesma sala", "Two in the same room"), mate + t(" também está aqui", " is here too"), Colors.WHITE, 0.9F);
        if (!PaivaPack.config().runTeam && !PaivaPack.config().myRun) return;
        team.update(grid, where, now);
        share.update(grid, where, me(), Activity.roomSecrets(), DungeonRun.found(SkyBlock.tab()), now);
        colors.forEach((name, color) -> team.part(name).color = color);
        if (PaivaPack.config().runTeam) for (String name : where.keySet()) if (!ids.containsKey(name)) meet(name);
    }

    private static String me() { return Minecraft.getInstance().getUser().getName(); }

    /** O que o jogador já fez nesta corrida, para o painel; nulo antes de o mapa aparecer. */
    static Row row() {
        if (!PaivaPack.config().myRun || team.parts().isEmpty()) return null;
        TeamRun.Part p = new TeamRun.Part();
        p.shared = team.part(me()).rooms();
        p.secrets = share.mine(me());
        p.guess = !share.sure();
        return Row.of(t("Você fez", "You did"), p.story());
    }

    private static void meet(String name) {
        Minecraft mc = Minecraft.getInstance();
        boolean me = name.equals(mc.getUser().getName());
        PlayerInfo info = me || mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(name);
        UUID id = me ? mc.getUser().getProfileId() : info == null ? null : info.getProfile().id();
        if (id == null) return;
        ids.put(name, id);
        if (id.version() != 4 || !PlayerSource.linked()) return;
        if (asked == 0) asked = System.currentTimeMillis();
        PlayerSource.secrets(id, total -> { if (total >= 0 && id.equals(ids.get(name)) && Dungeon.run.running()) start.putIfAbsent(name, total); });
    }

    /** O próprio jogo conta os secrets de quem joga, quando ele abre os números extras do fim. */
    static void mine(RunLog.Run run, int secrets) {
        for (TeamRun.Part p : run.team) if (p.name.equals(me())) {
            p.secrets = secrets;
            p.guess = false;
        }
    }

    /** @param saved guarda a corrida de novo, quando os secrets chegam */
    static void finish(RunLog.Run run, Runnable saved) {
        if (team.parts().isEmpty()) return;
        boolean all = PaivaPack.config().runTeam; // sem ele, só o que o próprio jogador fez entra no histórico
        boolean sure = share.sure();
        Map<String, Integer> found = share.result(me());
        for (TeamRun.Part p : team.parts()) {
            if (!all && !p.name.equals(me())) continue;
            p.secrets = found.getOrDefault(p.name, -1);
            p.guess = !(sure && p.name.equals(me()));
            run.team.add(p);
        }
        long now = System.currentTimeMillis();
        if (all) endings.add(new Ending(run, now, Math.max(now + SETTLED, asked == 0 ? 0 : asked + kept), saved));
        clear();
    }

    /** @return se não há mais o que esperar */
    private static boolean step(Ending e) {
        long now = System.currentTimeMillis();
        if (e.before.isEmpty()) {
            tell(e.run.team);
            return true;
        }
        if (!e.told && e.ask - e.over > PATIENCE || !e.told && now - e.over > PATIENCE) {
            e.told = true;
            tell(e.run.team);
        }
        if (now < e.ask) return false;
        if (e.waiting < 0) {
            e.waiting = e.before.size();
            e.before.forEach((name, first) -> PlayerSource.secrets(e.ids.get(name), total -> {
                e.waiting--;
                if (total < first) return;
                e.exact = true;
                for (TeamRun.Part p : e.run.team) if (p.name.equals(name)) {
                    p.secrets = (int) (total - first);
                    p.guess = false;
                }
            }));
        }
        if (e.waiting > 0) return false;
        e.saved.run();
        List<TeamRun.Part> known = e.run.team.stream().filter(p -> p.secrets >= 0 && !p.guess).toList();
        if (!e.told) tell(e.run.team);
        else if (e.exact) {
            MutableComponent line = Offer.text(t("Secrets da última dungeon: ", "Secrets in the last dungeon: "), Colors.DIM);
            for (int i = 0; i < known.size(); i++) line.append(Offer.text((i > 0 ? ", " : "") + known.get(i).name + " " + known.get(i).secrets, color(known.get(i))));
            Offer.add(line);
        }
        return true;
    }

    private static int color(TeamRun.Part p) { return p.color == 0 ? Colors.WHITE : p.color; }

    private static void tell(List<TeamRun.Part> team) {
        for (TeamRun.Part p : team) Offer.add(Offer.text(p.name, color(p)).append(Offer.text("  " + p.story(), Colors.WHITE)));
        if (team.stream().anyMatch(p -> p.secrets >= 0 && p.guess)) Offer.add(Offer.text(t("~ é uma estimativa pelo mapa.", "~ is an estimate from the map."), Colors.DIM));
        Offer.line("", t("[Mandar o resumo na party]", "[Send the summary to party]"), Brand.party(TeamRun.line(team)));
    }
}
