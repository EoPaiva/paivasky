package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Room;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Divide as salas que faltam entre o grupo. A conta usa só o mapa e a ordem dos nomes: com o mesmo mapa e todos no mesmo lugar, a divisão é a
 * mesma em qualquer computador. O mapa pode chegar um instante depois para alguém, e por isso o /plano também manda a divisão na party.
 */
public final class TeamPlan {
    /** Limpar uma sala custa isto, em quadrados andados, mais o tamanho dela. */
    private static final int WORK = 3;
    private static final int EACH = 2;

    private Map<String, List<Room>> plan = Map.of();
    private List<Object> made = List.of();

    /** @param team o quadrado de cada um, pelo nome @return as salas de cada um, na ordem de fazer */
    public static Map<String, List<Room>> of(DungeonGrid grid, Map<String, Cell> team) {
        Map<String, List<Room>> plan = new LinkedHashMap<>();
        Map<String, Integer> busy = new HashMap<>();
        Map<String, Map<Cell, Integer>> far = new HashMap<>();
        List<Room> left = new ArrayList<>(grid.rooms().stream().filter(NextRoom::open).sorted(TeamPlan::order).toList());
        for (Map.Entry<String, Cell> e : new TreeMap<>(team).entrySet()) {
            Room here = NextRoom.at(grid, e.getValue());
            if (here == null) continue; // ainda não está no mapa
            plan.put(e.getKey(), new ArrayList<>());
            busy.put(e.getKey(), 0);
            far.put(e.getKey(), NextRoom.walk(grid, e.getValue(), new HashMap<>()));
            if (!left.remove(here)) continue; // quem já está em uma sala por limpar termina ela
            plan.get(e.getKey()).add(here);
            busy.put(e.getKey(), work(here));
        }
        while (!left.isEmpty()) {
            String who = null;
            Room room = null;
            Cell door = null;
            int soonest = Integer.MAX_VALUE;
            for (String name : plan.keySet()) for (Room r : left) for (Cell c : r.cells()) {
                Integer steps = far.get(name).get(c);
                if (steps == null) continue;
                int end = busy.get(name) + steps + work(r);
                if (end >= soonest) continue;
                soonest = end;
                who = name;
                room = r;
                door = c;
            }
            if (who == null) break; // o que sobrou está atrás de porta trancada
            plan.get(who).add(room);
            busy.put(who, soonest);
            far.put(who, NextRoom.walk(grid, door, new HashMap<>()));
            left.remove(room);
        }
        return plan;
    }

    private static int work(Room r) { return WORK + EACH * r.cells().size(); }

    private static int order(Room a, Room b) {
        Cell x = first(a);
        Cell y = first(b);
        return x.row() != y.row() ? Integer.compare(x.row(), y.row()) : Integer.compare(x.col(), y.col());
    }

    private static Cell first(Room r) { return r.cells().stream().min((a, b) -> a.row() != b.row() ? Integer.compare(a.row(), b.row()) : Integer.compare(a.col(), b.col())).orElseThrow(); }

    /** Refaz a divisão só quando o mapa ou o grupo muda: se fosse a cada passo, as salas trocariam de dono o tempo todo. */
    public void update(DungeonGrid grid, Map<String, Cell> team) {
        List<Object> now = List.of(grid.rooms().stream().map(r -> r.cells() + " " + r.mark()).toList(), grid.doors(), new TreeMap<>(team).keySet().toString());
        if (now.equals(made)) return;
        made = now;
        plan = of(grid, team);
    }

    public void clear() {
        plan = Map.of();
        made = List.of();
    }

    public Map<String, List<Room>> all() { return plan; }

    /** "Altar, 2x sala aberta": as que ainda não têm nome não se repetem uma a uma. */
    public static String list(List<String> rooms) {
        Map<String, Integer> times = new LinkedHashMap<>();
        for (String r : rooms) times.merge(r, 1, Integer::sum);
        return String.join(", ", times.entrySet().stream().map(e -> (e.getValue() > 1 ? e.getValue() + "x " : "") + e.getKey()).toList());
    }

    /** O plano em uma linha que o chat aceita: quem não couber fica de fora inteiro, e nunca pela metade. */
    public static String line(Map<String, String> all, int most) {
        StringBuilder line = new StringBuilder();
        for (Map.Entry<String, String> e : all.entrySet()) {
            String part = (line.isEmpty() ? "" : " | ") + e.getKey() + ": " + e.getValue();
            if (line.length() + part.length() <= most) line.append(part);
        }
        return line.toString();
    }

    /** As salas deste jogador que faltam, sem a que ele já está e sem as que outro adiantou. */
    public List<Room> next(DungeonGrid grid, String me, Map<String, Cell> team) {
        Room here = team.get(me) == null ? null : NextRoom.at(grid, team.get(me));
        return plan.getOrDefault(me, List.of()).stream().filter(NextRoom::open)
                .filter(r -> r != here && team.entrySet().stream().noneMatch(e -> !e.getKey().equals(me) && r.cells().contains(e.getValue()))).toList();
    }
}
