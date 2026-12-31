package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.DragonFight;
import com.exemplo.paivapack.core.FightText;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Rate;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.MenuNotes;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;

/** A Arachne, os fantasmas da névoa e o dragão do End. */
final class Fights {
    private static final BlockPos ALTAR = new BlockPos(-283, 51, -179);
    private static final long IDLE = 120_000;
    private static final long CRYSTAL_WAIT = 3000;
    private static final long PAUSE = 60;
    private static final int BIG = 20;
    private static final long NONE = Long.MIN_VALUE;

    private static long spawns;
    private static long born;
    private static long crystalAt;
    private static long lastSpark;
    private static int sparks;

    private static final Rate ghosts = new Rate(IDLE);
    private static final Map<String, Integer> drops = new LinkedHashMap<>();
    private static long total = NONE;
    private static long sinceSorrow;
    private static long coins;
    private static int combo;

    private static final DragonFight dragon = new DragonFight();

    private Fights() { }

    private static boolean nest() { return SkyBlock.active() && SkyBlock.area().equals("Spider's Den"); }

    private static boolean mist() { return SkyBlock.active() && SkyBlock.board().stream().anyMatch(l -> l.contains("The Mist")); }

    static void register(Config c) {
        Hud.add(new Panel("arachne", "Arachne", "Arachne", Stack.Side.TOP, () -> c.arachne, Fights::arachneRows, () -> List.of(
                Row.big(t("até a Arachne", "until Arachne"), "19.0", Colors.WHITE))));
        Hud.add(new Panel("fantasmas", "Fantasmas", "Ghosts", Stack.Side.LEFT, () -> c.ghosts, Fights::ghostRows, () -> List.of(
                Row.of(t("Mortos", "Killed"), "312"), Row.of(t("Desde o último Sorrow", "Since last Sorrow"), "71"), Row.of(t("Por hora", "Per hour"), "1.9k"))));
        SkyBlock.onLeave(() -> {
            spawns = born = crystalAt = 0;
            total = NONE;
            combo = 0;
            dragon.clear();
        });
        SkyBlock.onRead(() -> { if (c.ghosts && mist()) count(); });
        Particles.listen(p -> {
            if (crystalAt == 0 || !c.arachne || p.getParticle().getType() != ParticleTypes.DUST || p.getMaxSpeed() != 1) return;
            if (ALTAR.distToCenterSqr(p.getX(), p.getY(), p.getZ()) > 900 || System.currentTimeMillis() - crystalAt < CRYSTAL_WAIT) return;
            sparks++;
            lastSpark = System.currentTimeMillis();
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            // O cristal solta uma leva de partículas; o tamanho dela diz qual Arachne vem
            if (crystalAt == 0 || sparks == 0 || System.currentTimeMillis() - lastSpark < PAUSE) return;
            spawns = System.currentTimeMillis() + (sparks <= BIG ? 21_000 : 37_000);
            crystalAt = 0;
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !SkyBlock.active()) return;
            String text = Texts.plain(message).strip();
            if (c.arachne && nest()) arachne(text);
            if (c.ghosts && mist()) ghost(text);
            if (c.dragonFight && EndIsland.here()) dragon(text);
        });
        WorldDrawing.add(camera -> {
            long left = spawns - System.currentTimeMillis();
            if (c.arachne && left > 0) Draw.place(Kind.SLAYER, ALTAR, Colors.DANGER, SlayerHelp.seconds(left));
        });
    }

    private static void arachne(String text) {
        long now = System.currentTimeMillis();
        long wait = FightText.arachne(text);
        if (wait > 0) spawns = now + wait;
        if (wait < 0) {
            crystalAt = now;
            sparks = 0;
        }
        if (wait != 0) born = 0;
        if (text.startsWith("[BOSS] Arachne: The Era of Spiders begins now.") || text.startsWith("[BOSS] Arachne: Ahhhh...A Calling...")) {
            born = now;
            spawns = 0;
        } else if (text.endsWith("ARACHNE DOWN!") && born > 0) {
            Offer.say(t("Arachne derrotada em ", "Arachne down in ") + SkyTime.clock(now - born), Colors.READY);
            born = 0;
        }
    }

    private static List<Row> arachneRows() {
        long left = spawns - System.currentTimeMillis();
        return !nest() || left <= 0 ? List.of() : List.of(Row.big(t("até a Arachne", "until Arachne"), SlayerHelp.seconds(left), left < 5000 ? Colors.DANGER : Colors.WHITE));
    }

    /** O Tab diz o total; a diferença entre uma leitura e outra é o que morreu. */
    private static void count() {
        for (String line : SkyBlock.tab().lines()) {
            long now = FightText.ghosts(line);
            if (now < 0) continue;
            long more = total == NONE ? 0 : now - total;
            total = now;
            if (more <= 0 || more > 1000) return; // subir de nível recomeça a conta
            ghosts.add(more, System.currentTimeMillis());
            sinceSorrow += more;
            return;
        }
    }

    private static void ghost(String text) {
        coins += FightText.mist(text);
        if (FightText.combo(text) > 0) combo = FightText.combo(text);
        if (text.startsWith("Your Kill Combo has expired!")) combo = 0;
        FightText.Drop drop = FightText.drop(text);
        if (drop == null) return;
        drops.merge(drop.item(), 1, Integer::sum);
        if (drop.item().equals("Sorrow")) sinceSorrow = 0;
    }

    private static List<Row> ghostRows() {
        if (!mist() || ghosts.total() == 0 && drops.isEmpty()) return List.of();
        long now = System.currentTimeMillis();
        List<Row> rows = new ArrayList<>();
        rows.add(Row.of(t("Mortos", "Killed"), Prices.format(ghosts.total())));
        rows.add(Row.of(t("Desde o último Sorrow", "Since last Sorrow"), "" + sinceSorrow));
        if (ghosts.steady(now) > 0) rows.add(Row.of(t("Por hora", "Per hour"), Prices.format(ghosts.steady(now))));
        if (combo > 0) rows.add(Row.of(t("Sequência", "Combo"), "" + combo));
        drops.forEach((item, times) -> rows.add(Row.of(item, "" + times, Colors.MOON)));
        double worth = coins;
        for (var d : drops.entrySet()) worth += Math.max(0, MenuNotes.named(d.getKey())) * d.getValue();
        if (worth > 0) rows.add(Row.of(t("Lucro", "Profit"), Prices.format(worth), Colors.READY));
        return rows;
    }

    private static void dragon(String text) {
        String before = dragon.dragon();
        boolean done = dragon.message(text);
        if (!dragon.dragon().equals(before) && !dragon.dragon().isEmpty()) Alerts.show(dragon.dragon() + " Dragon", dragon.dragon().equals("Superior") ? Colors.MYTHIC : Colors.WHITE);
        if (!done) return;
        Offer.say(t("Dragão ", "Dragon ") + dragon.dragon() + t(": peso ", ": weight ") + dragon.last() + t(", olhos seus: ", ", your eyes: ") + dragon.eyes(), Colors.MOON);
        dragon.clear();
    }
}
