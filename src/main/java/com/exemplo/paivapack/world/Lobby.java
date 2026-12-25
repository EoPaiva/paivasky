package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.LobbyDay;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

/** O dia do lobby e, nas Crystal Hollows, quanto falta para ele trancar e fechar. */
public final class Lobby {
    private static final int GOLD = 0xFFD58A;
    private static final long SOON = 10 * 60_000;
    /** Ligado só durante a leitura: o céu na hora escolhida pelo jogador não pode mudar a idade do lobby. */
    private static boolean real;
    /** O último aviso dado neste lobby: 1 vai trancar, 2 vai fechar. */
    private static int told;

    private Lobby() { }

    public static boolean real() { return real; }

    static void register() {
        Config c = PaivaPack.config();
        Hud.add(new Panel("lobby", "Lobby", "Lobby", Stack.Side.CORNER, () -> c.lobbyDay && !SkyBlock.inDungeon(), Lobby::rows, () -> List.of(
                Row.of(t("Dia", "Day"), "12"), Row.of(t("Tranca em", "Locks in"), "2h 20m"))));
        SkyBlock.onLeave(() -> told = 0);
        SkyBlock.onRead(Lobby::warn);
    }

    private static long ticks() {
        var level = Minecraft.getInstance().level;
        if (level == null) return 0;
        real = true;
        try {
            return level.getDefaultClockTime();
        } finally {
            real = false;
        }
    }

    private static List<Row> rows() {
        long ticks = ticks();
        int day = LobbyDay.day(ticks);
        List<Row> rows = new ArrayList<>();
        if (day < 0) return rows;
        rows.add(Row.of(t("Dia", "Day"), "" + day));
        if (!Mining.inHollows()) return rows;
        long locks = LobbyDay.until(LobbyDay.LOCKS, ticks);
        long closes = LobbyDay.until(LobbyDay.CLOSES, ticks);
        rows.add(locks > 0 ? Row.of(t("Tranca em", "Locks in"), SkyTime.clock(locks), locks < SOON ? GOLD : Colors.WHITE)
                : Row.of(t("Trancado", "Locked"), t("ninguém entra", "no one joins"), GOLD));
        if (locks == 0) rows.add(Row.of(t("Fecha em", "Closes in"), closes > 0 ? SkyTime.clock(closes) : t("já já", "any moment"), closes < SOON ? Colors.DANGER : Colors.WHITE));
        return rows;
    }

    private static void warn() {
        if (!PaivaPack.config().lobbyClose || !Mining.inHollows()) return;
        long ticks = ticks();
        if (LobbyDay.day(ticks) < 0) return;
        long locks = LobbyDay.until(LobbyDay.LOCKS, ticks);
        long closes = LobbyDay.until(LobbyDay.CLOSES, ticks);
        if (closes < SOON && told < 2) {
            told = 2;
            Alerts.show(t("Lobby quase fechando", "Lobby about to close"), closes > 0 ? t("Faltam ", "In ") + SkyTime.clock(closes) : t("Pode fechar a qualquer hora", "It can close at any time"), Colors.DANGER, 1);
        } else if (locks > 0 && locks < SOON && told < 1) {
            told = 1;
            Alerts.show(t("Lobby vai trancar", "Lobby about to lock"), t("Em ", "In ") + SkyTime.clock(locks) + t(" ninguém mais entra. Sair é não voltar.", " no one can join. If you leave, you can't return."), GOLD, 1);
        }
    }
}
