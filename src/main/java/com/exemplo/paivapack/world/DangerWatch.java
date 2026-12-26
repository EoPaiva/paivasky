package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Danger;
import com.exemplo.paivapack.core.RoomBook;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.paint.Colors;
import java.util.HashSet;
import java.util.Set;

/** Ao entrar em uma sala da dungeon, ou no boss, diz se o jogador costuma morrer ali. Uma vez por corrida em cada lugar. */
final class DangerWatch {
    private static final Set<String> told = new HashSet<>();

    private DangerWatch() { }

    static void register() {
        SkyBlock.onRead(() -> {
            if (!PaivaPack.config().dangerRooms || !SkyBlock.inDungeon()) return;
            String place = place();
            if (place.isEmpty() || !told.add(place)) return;
            String warning = Danger.warning(Notes.book(), place);
            if (warning != null) Alerts.show(t("Cuidado aqui", "Careful here"), warning, Colors.DANGER, 0.8F);
        });
        SkyBlock.onLeave(told::clear);
    }

    /** @param by o mob, ou "" se não foi um */
    static void died(String by) {
        if (!PaivaPack.config().dangerRooms || !SkyBlock.inDungeon()) return;
        String place = place();
        Danger.died(Notes.book(), place, by);
        told.add(place); // renascer na mesma sala não é entrar nela
    }

    private static String place() {
        if (Dungeon.run.inBoss()) return "Boss " + Dungeon.run.floor();
        DungeonRooms.Room room = DungeonRooms.here();
        return room == null ? "" : RoomBook.name(room.name());
    }
}
