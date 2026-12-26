package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Door;
import java.util.List;
import java.util.function.Predicate;

/** Para quem só limpa salas: a próxima, sem ligar para os secrets que ficaram. */
public final class ClearWay {
    private ClearWay() { }

    /** Verdadeiro se a sala deste lugar ainda não tem o sinal de limpa. */
    public static boolean left(DungeonGrid grid, Cell me) {
        DungeonGrid.Room here = NextRoom.at(grid, me);
        return here != null && NextRoom.open(here);
    }

    /** Até tantas portas uma sala por limpar ainda é perto. */
    private static final int NEAR = 3;

    /** A porta da sala por limpar que vale a pena antes dos secrets daqui: perto, aberta e sem ninguém. Nulo se não há: é a hora dos secrets. */
    public static DoorWay first(DungeonGrid grid, Cell me, List<Cell> team) {
        NextRoom next = NextRoom.near(grid, me, team);
        return near(next) ? next.door(grid) : null;
    }

    private static boolean near(NextRoom next) { return next != null && next.doors() <= NEAR; }

    /** A porta da sala que o plano do time deu ao jogador; nula se não há, ou se ele está pegando secrets e ela fica longe. */
    public static DoorWay planned(DungeonGrid grid, NextRoom mine, boolean secretsWait) { return mine != null && (secretsWait || near(mine)) ? mine.door(grid) : null; }

    /**
     * A porta da sala por limpar mais perto em que ninguém está. Se só sobraram as dos outros, a mais perto delas; sem nenhuma ao alcance, a porta
     * trancada.
     *
     * @param shut se esta porta ainda está fechada
     * @return nulo se não há mais para onde ir
     */
    public static DoorWay of(DungeonGrid grid, Cell me, List<Cell> team, Predicate<Door> shut) {
        NextRoom next = NextRoom.of(grid, me, team, r -> false);
        if (next == null) next = NextRoom.near(grid, me, team);
        if (next == null) next = NextRoom.near(grid, me, List.of());
        DoorWay way = next == null ? null : next.door(grid);
        return way != null ? way : DoorWay.of(grid, me, d -> d.locked() && shut.test(d));
    }
}
