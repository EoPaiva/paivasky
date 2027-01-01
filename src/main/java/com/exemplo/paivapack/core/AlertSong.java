package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** As melodias curtas dos avisos do Safari, para os blocos de nota do jogo. As notas são do Sparkling Mutuals 6.1.0 (LGPL-2.1-only). */
public final class AlertSong {
    /** O começo do nome de um som que é melodia, e não um som do jogo. */
    public static final String MARK = "melody:";

    /** @param tick quantos ticks depois do começo @param sound o bloco de nota, sem o "note_block" */
    public record Note(int tick, String sound, float pitch) { }

    private static final Map<String, List<Note>> ALL = all();

    private AlertSong() { }

    /** Os nomes, na ordem do original. */
    public static List<String> names() { return List.copyOf(ALL.keySet()); }

    /** @return vazio quando não é uma melodia */
    public static List<Note> notes(String sound) {
        if (!sound.startsWith(MARK)) return List.of();
        String name = sound.substring(MARK.length());
        return ALL.entrySet().stream().filter(e -> id(e.getKey()).equals(name)).map(Map.Entry::getValue).findFirst().orElse(List.of());
    }

    public static String id(String name) { return name.toLowerCase(Locale.ROOT).replace(' ', '_'); }

    private static List<Note> read(String text) {
        List<Note> notes = new ArrayList<>();
        String[] parts = text.split(" ");
        for (int i = 1; i < parts.length; i++) {
            String[] one = parts[i].split(":");
            notes.add(new Note(Integer.parseInt(one[0]), parts[0], Float.parseFloat(one[1])));
        }
        return List.copyOf(notes);
    }

    private static Map<String, List<Note>> all() {
        Map<String, List<Note>> all = new LinkedHashMap<>();
        all.put("Ascending Chime", read("chime 0:0.75 4:0.94 8:1.12 12:1.5 18:1.88"));
        all.put("Celebration", read("harp 0:1 3:1 7:1.5 12:1.26 16:1.5 23:2"));
        all.put("Gentle Arpeggio", read("harp 0:0.75 7:1.12 14:1.5 21:1.12 28:0.94 35:0.75"));
        all.put("Major Fanfare", read("bell 0:0.75 3:0.75 8:1.5 14:2"));
        all.put("Mystery", read("chime 0:1 7:0.75 13:0.84 22:0.63 30:0.94"));
        all.put("Safari Adventure", read("didgeridoo 0:0.75 5:1.12 11:0.94 16:1.5 24:1.12 31:1.88"));
        all.put("Success", read("xylophone 0:1 4:1.5 10:2"));
        all.put("Warning Pulse", read("bass 0:0.7 6:0.7 16:0.9 22:0.9"));
        all.put("Bright Discovery", read("pling 0:1 5:1.5 9:1.26 16:2"));
        all.put("Canyon Call", read("didgeridoo 0:1.5 7:1.12 14:0.94 23:0.7"));
        all.put("Enchanted Waltz", read("harp 0:0.75 4:1.12 8:1.5 14:0.84 18:1.26 22:1.68 28:1 32:1.5 36:2"));
        all.put("Rare Find", read("xylophone 0:1.12 7:1.88 15:1.5"));
        all.put("Sparkle Cascade", read("chime 0:2 3:1.88 6:1.68 9:1.5 12:1.26 15:1.12 18:0.94 22:0.75"));
        all.put("Victory March", read("bell 0:0.75 3:0.75 7:1.12 12:1.5 16:1.12 20:1.5 27:2"));
        all.put("Clockwork Waltz", read("xylophone 0:1 4:1.26 9:1.5 14:1.26 20:1.68 27:1.5"));
        all.put("Desert Caravan", read("guitar 0:0.75 7:1.12 11:0.94 19:1.26 26:0.84 34:1.12"));
        all.put("Moonlit Lullaby", read("flute 0:1.5 10:1.26 20:1.12 32:0.94 44:1.12 56:0.75"));
        all.put("Ocean Voyage", read("chime 0:0.63 8:0.84 17:1.12 25:0.94 36:1.26 48:1.5"));
        all.put("Playful Steps", read("banjo 0:1.5 3:1.88 8:1.26 13:1.68 17:1.12 23:2"));
        all.put("Royal Arrival", read("bell 0:0.75 5:1 10:1.26 18:1.5 24:1.26 31:1.68 40:2"));
        return java.util.Collections.unmodifiableMap(all);
    }
}
