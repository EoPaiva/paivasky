package com.exemplo.paivapack.world;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.CombatText;
import com.exemplo.paivapack.core.Notebook;
import com.exemplo.paivapack.core.Ready;
import com.exemplo.paivapack.core.SlayerLog;
import com.exemplo.paivapack.inventory.Upgrader;
import java.util.List;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;

/** Aprende quanto dano o jogador dá em cada tipo de boss de slayer, para dizer se o próximo já dá. */
public final class ReadyWatch {
    private static final String HEALTH = "boss.vida.";
    private static final String HIT = "boss.golpe.";
    private static final String DAMAGE = "boss.dano.";
    private static final String LIFE = "vida.efetiva";

    private static final SlayerLog log = new SlayerLog();
    private static String boss = "";
    private static long since;

    private ReadyWatch() { }

    static void register() {
        SkyBlock.onLeave(() -> since = 0);
        SkyBlock.onRead(() -> {
            if (!PaivaPack.config().readyCheck) return;
            List<String> board = SkyBlock.board();
            if (!log.board(board, System.currentTimeMillis())) return;
            String quest = CombatText.quest(board);
            boss = quest == null ? "" : quest;
            since = System.currentTimeMillis();
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || since == 0 || !PaivaPack.config().readyCheck || !Texts.plain(message).strip().equals("NICE! SLAYER BOSS SLAIN!")) return;
            fought(boss, (System.currentTimeMillis() - since) / 1000.0);
            since = 0;
        });
    }

    /** @param seconds quanto a luta durou */
    public static void fought(String name, double seconds) {
        long health = Notes.book().get(HEALTH + name);
        if (health <= 0 || seconds < 1) return;
        String kind = kind(name);
        Notes.book().set(DAMAGE + kind, Math.round(Ready.learn(Notes.book().get(DAMAGE + kind), health / seconds)));
    }

    private static String kind(String name) { return name.replaceFirst(" [IV]+$", ""); }

    /** O menu do slayer disse quanto o boss tem. */
    public static void saw(Ready.Boss b) {
        Notebook book = Notes.book();
        if (book.get(HEALTH + b.name()) != (long) b.health()) book.set(HEALTH + b.name(), (long) b.health());
        if (book.get(HIT + b.name()) != (long) b.hit()) book.set(HIT + b.name(), (long) b.hit());
    }

    public static boolean known(String name) { return Notes.book().has(HEALTH + name); }

    public static double health(String name) { return Notes.book().get(HEALTH + name); }

    public static Ready.Fight fight(String name) {
        long now = Math.round(Upgrader.life());
        if (now > 0 && Notes.book().get(LIFE) != now) Notes.book().set(LIFE, now);
        return Ready.fight(health(name), Notes.book().get(HIT + name), Notes.book().get(DAMAGE + kind(name)), Notes.book().get(LIFE));
    }
}
