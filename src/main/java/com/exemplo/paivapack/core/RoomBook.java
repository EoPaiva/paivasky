package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** O que o jogador já viveu em cada sala, guardado no caderno do perfil. */
public final class RoomBook {
    /** @param missed quantas vezes algum secret dela ficou para trás */
    public record Room(String name, long times, long average, long best, long missed) { }

    private static final String KEY = "sala.";
    /** Antes disto pode ter sido só azar. */
    private static final int OFTEN = 2;
    private final Notebook book;

    public RoomBook(Notebook book) { this.book = book; }

    public void visit(RunLog.Visit v) {
        String key = KEY + v.room() + ".";
        book.add(key + "vezes", 1);
        book.add(key + "tempo", v.time());
        // Uma sala deixada pela metade não vale recorde
        if (v.total() > 0 && v.found() >= v.total() && (!book.has(key + "melhor") || book.get(key + "melhor") > v.time())) book.set(key + "melhor", v.time());
    }

    /** @param place o lugar dentro da sala, como "15,70,3" */
    public void missed(String room, String place) { book.add(KEY + room + ".falta." + place, 1); }

    /** Quantas vezes este secret ficou para trás, ou zero se isso não é costume. */
    public long forgets(String room, String place) {
        long times = book.get(KEY + room + ".falta." + place);
        return times >= OFTEN && times * 3 >= book.get(KEY + room + ".vezes") ? times : 0;
    }

    public List<Room> rooms() {
        Map<String, long[]> all = new TreeMap<>();
        book.under(KEY).forEach((key, value) -> {
            int dot = key.indexOf('.');
            if (dot < 0) return;
            long[] n = all.computeIfAbsent(key.substring(0, dot), k -> new long[4]);
            String what = key.substring(dot + 1);
            if (what.equals("vezes")) n[0] = value;
            else if (what.equals("tempo")) n[1] = value;
            else if (what.equals("melhor")) n[2] = value;
            else if (what.startsWith("falta.")) n[3] += value;
        });
        List<Room> rooms = new ArrayList<>();
        all.forEach((name, n) -> { if (n[0] > 0) rooms.add(new Room(name, n[0], n[1] / n[0], n[2], n[3])); });
        rooms.sort(Comparator.comparingLong(Room::average).reversed());
        return rooms;
    }

    /** "Lava-Ravine-6" é "Lava Ravine": o número é só o de secrets. */
    public static String name(String room) { return room.replaceFirst("-\\d+$", "").replace('-', ' '); }
}
