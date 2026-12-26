package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** O aviso de um portal do Mineshaft no chat do grupo: onde é, e o caminho a pé para quem não tem o mod. */
public final class ShaftCall {
    public static final String NAME = "Mineshaft";
    /** O portal fecha depois disto, como conta o NoFrills. */
    public static final long OPEN = 30_000;
    private static final double[] BASE = {0.5, 128, 200.5};
    private static final String WARP = "/warp base";
    /** Os últimos lugares por onde se passa bastam para se achar. */
    private static final int STEPS = 3;

    private ShaftCall() { }

    public record Call(String who, Coords at) { }

    /** "x: 1, y: 2, z: 3 | Mineshaft | /warp base > Umber > Citrine (180 m)" */
    public static String text(MineMap map, int x, int y, int z) {
        String place = Coords.format(x, y, z) + " | " + NAME;
        MineMap.Way way = map.from(BASE[0], BASE[1], BASE[2]).to(map.around(x, y, z));
        if (way == null) return place;
        List<String> steps = new ArrayList<>(map.passes(way));
        String end = map.landmark(x, y, z);
        if (!end.isEmpty()) {
            steps.remove(end);
            steps.add(end);
        }
        while (steps.size() > STEPS) steps.removeFirst();
        steps.addFirst(WARP);
        return place + " | " + String.join(" > ", steps) + " (" + Math.round(way.length()) + " m)";
    }

    /** O portal que alguém do grupo avisou, também com outro mod ou à mão; nulo se a mensagem não é isso. */
    public static Call read(String message, Predicate<String> known, String me) {
        if (!message.toLowerCase(java.util.Locale.ROOT).contains("mineshaft")) return null;
        ChatLine line = ChatLine.read(message, known);
        if (line.channel() != ChatLine.Channel.PARTY || line.name().equals(me)) return null;
        List<Coords> at = Coords.find(message);
        return at.isEmpty() ? null : new Call(line.name(), at.getFirst());
    }
}
