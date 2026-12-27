package com.exemplo.paivapack.core;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Recados do jogador para ele mesmo: aparecem quando chega ao lugar que escolheu ou, sem lugar, na próxima vez que jogar. */
public final class Memos {
    public static final class Memo {
        public String text = "";
        /** O nome da ilha como o jogo escreve, ou "" para a próxima vez que jogar. */
        public String place = "";
        public long at;
        private transient long told;
    }

    /** Quem ficou menos do que isto fora só trocou de servidor. */
    private static final long GONE = 10 * 60_000;
    private static final long AGAIN = 30 * 60_000;
    private static final int KEPT = 100;
    private static final Gson GSON = new Gson();

    private static final Map<String, Set<String>> PLACES = Map.ofEntries(
            Map.entry("Hub", Set.of("hub", "vila", "village")),
            Map.entry("Private Island", Set.of("ilha", "island", "private island", "minha ilha", "home")),
            Map.entry("Garden", Set.of("garden", "jardim")),
            Map.entry("The Park", Set.of("park", "the park", "parque")),
            Map.entry("Spider's Den", Set.of("spider", "spiders", "spider's den", "spiders den", "aranha", "aranhas")),
            Map.entry("The End", Set.of("end", "the end")),
            Map.entry("Crimson Isle", Set.of("crimson", "crimson isle", "nether")),
            Map.entry("Golemforge", Set.of("gold", "gold mine", "golemforge")),
            Map.entry("Deep Caverns", Set.of("deep", "deep caverns")),
            Map.entry("Dwarven Mines", Set.of("mines", "minas", "dwarven", "dwarven mines")),
            Map.entry("Crystal Hollows", Set.of("hollows", "crystal hollows", "crystals")),
            Map.entry("Mineshaft", Set.of("mineshaft")),
            Map.entry("The Farming Islands", Set.of("barn", "farming islands", "the farming islands")),
            Map.entry("Catacombs", Set.of("dungeon", "dungeons", "catacombs", "masmorra")),
            Map.entry("Dungeon Hub", Set.of("dungeon hub", "dhub")),
            Map.entry("Kuudra", Set.of("kuudra")),
            Map.entry("The Rift", Set.of("rift", "the rift")),
            Map.entry("Galatea", Set.of("galatea")),
            Map.entry("Jerry's Workshop", Set.of("jerry", "workshop", "oficina do jerry")));

    private final List<Memo> all = new ArrayList<>();
    private String area = "";
    /** Quando o jogador foi visto pela última vez no SkyBlock. */
    private long seen;
    /** Quando esta visita começou. */
    private long came;

    public List<Memo> all() { return all; }

    /** "hub: vender pele" tem lugar; "vender pele" é para a próxima vez. */
    public boolean write(String text, long now) {
        Memo m = new Memo();
        m.text = text.strip();
        m.at = now;
        int colon = text.indexOf(':');
        String place = colon < 0 ? "" : place(text.substring(0, colon));
        if (!place.isEmpty()) {
            m.place = place;
            m.text = text.substring(colon + 1).strip();
        }
        if (m.text.isEmpty()) return false;
        all.add(m);
        if (all.size() > KEPT) all.removeFirst();
        return true;
    }

    private static String place(String word) {
        String low = Normalizer.normalize(word.strip().toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        for (var e : PLACES.entrySet()) if (e.getValue().contains(low)) return e.getKey();
        return "";
    }

    /** O jogador está nesta ilha. @return o que ele pediu para lembrar agora */
    public List<Memo> arrive(String here, long now) {
        if (here.isEmpty()) return List.of(); // a lista de jogadores ainda não chegou
        if (now - seen >= GONE) {
            came = now;
            area = "";
        }
        boolean moved = !here.equals(area);
        area = here;
        seen = now;
        List<Memo> due = new ArrayList<>();
        for (Memo m : all) {
            boolean ready = m.place.isEmpty() ? came - m.at >= GONE && m.told < came : moved && m.place.equals(here) && (m.told == 0 || now - m.told >= AGAIN);
            if (!ready) continue;
            m.told = now;
            due.add(m);
        }
        return due;
    }

    public static Memos load(Path file) throws IOException {
        Memos memos = new Memos();
        if (!Files.exists(file)) return memos;
        try {
            List<Memo> saved = GSON.fromJson(Files.readString(file), new TypeToken<List<Memo>>() { }.getType());
            if (saved != null) for (Memo m : saved) {
                if (m == null || m.text == null || m.text.isBlank()) continue;
                m.place = m.place == null ? "" : Islands.name(m.place);
                memos.all.add(m);
            }
        } catch (JsonParseException e) {
            throw new IOException(e);
        }
        return memos;
    }

    public void save(Path file) throws IOException { SafeFile.write(file, GSON.toJson(all)); }
}
