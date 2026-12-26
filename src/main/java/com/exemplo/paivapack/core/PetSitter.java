package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O pet que está com a Kat, pelo que ela diz no chat. Fonte das falas: hypixelskyblock.minecraft.wiki/w/Kat */
public final class PetSitter {
    private static final String KEY = "kat.";
    private static final String KAT = "[NPC] Kat: ";
    private static final Pattern LEFT = Pattern.compile("I'll get your (.+) upgraded to (.+) in no time!");
    private static final Pattern CARE = Pattern.compile("I'm currently taking care of your (.+)!");
    private static final Pattern TIME = Pattern.compile("(?:Come back in (.+) to pick it up!|You can pick it up in (.+)\\.)");
    private static final Pattern READY = Pattern.compile("I was able to upgrade your pet .+");
    private static final Pattern PART = Pattern.compile("(\\d+) ?([dhms])[a-z]*", Pattern.CASE_INSENSITIVE);
    private static final Map<Character, Long> UNITS = Map.of('d', 86_400_000L, 'h', 3_600_000L, 'm', 60_000L, 's', 1000L);
    private static final long FLOWER = 86_400_000L;
    /** Pronto, e o jogador já sabe. */
    private static final long TOLD = 1;

    private String pet = "Pet";

    /** @return verdadeiro se mudou alguma coisa */
    public boolean hear(Notebook book, String line, long now) {
        if (!line.startsWith(KAT)) return false;
        String text = line.substring(KAT.length()).strip();
        Matcher m = LEFT.matcher(text);
        if (m.matches()) pet = m.group(1) + " " + m.group(2);
        m = CARE.matcher(text);
        if (m.matches() && !known(book, m.group(1))) pet = m.group(1);
        m = TIME.matcher(text);
        if (m.matches()) {
            long left = millis(m.group(1) == null ? m.group(2) : m.group(1));
            if (left <= 0) return false;
            clear(book); // ela cuida de um pet por vez
            book.remove(Leaving.KAT);
            book.set(KEY + pet, now + left);
            return true;
        }
        if (READY.matcher(text).matches()) {
            clear(book);
            book.set(Leaving.KAT, 1);
            return true;
        }
        long skip = text.startsWith("A flower? For me?") ? FLOWER : text.startsWith("A bouquet? For me?") ? 5 * FLOWER : 0;
        if (skip == 0) return false;
        for (Map.Entry<String, Long> e : List.copyOf(all(book))) if (e.getValue() > now) book.set(KEY + e.getKey(), Math.max(now, e.getValue() - skip));
        return true;
    }

    /** Quando ela só diz o nome do pet, o que já está guardado também tem a raridade. */
    private boolean known(Notebook book, String name) {
        for (Map.Entry<String, Long> e : all(book)) if (e.getKey().startsWith(name)) {
            pet = e.getKey();
            return true;
        }
        return false;
    }

    private static void clear(Notebook book) { for (Map.Entry<String, Long> e : all(book)) book.remove(KEY + e.getKey()); }

    /** O que ficou pronto desde a última pergunta. */
    public static List<String> done(Notebook book, long now) {
        List<String> done = new ArrayList<>();
        for (Map.Entry<String, Long> e : all(book)) {
            if (e.getValue() <= TOLD || e.getValue() > now) continue;
            book.set(KEY + e.getKey(), TOLD);
            done.add(e.getKey());
        }
        return done;
    }

    /** O pet e quando ele fica pronto. */
    public static List<Map.Entry<String, Long>> all(Notebook book) { return List.copyOf(book.under(KEY).entrySet()); }

    /** "1 day, 3 hours", "1d 3h" ou "23 hours 59 minutes"; zero se não é um tempo. */
    static long millis(String text) {
        long sum = 0;
        Matcher m = PART.matcher(text);
        while (m.find()) sum += Digits.whole(m.group(1)) * UNITS.get(Character.toLowerCase(m.group(2).charAt(0)));
        return sum;
    }
}
