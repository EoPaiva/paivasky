package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Uma pergunta ao grupo que teria a mesma resposta de todos: só um responde. Cada um espera a sua vez, e quem vê a resposta de outro desiste.
 * A espera por ordem segue o Sparkling Mutuals (LGPL-2.1).
 */
public final class PartyTurn {
    static final long STEP = 500;
    static final long PATIENCE = 30_000;
    static final long AGAIN = 10_000;
    static final long BETWEEN = 1_500;

    private static final class Waiting {
        private final Pattern about;
        private final long asked;
        private final int place;
        private long ready;
        private List<String> parts;
        private boolean speaking;

        private Waiting(String about, long asked, int place) {
            this.about = Pattern.compile("(?i)(?<!\\w)" + Pattern.quote(about) + "(?!\\w)");
            this.asked = asked;
            this.place = place;
        }
    }

    private final Map<String, Waiting> waiting = new LinkedHashMap<>();
    private final Map<String, Long> recent = new HashMap<>();
    private long spoke = -BETWEEN;

    /** A vez de cada um é a mesma em todos os computadores: a ordem dos nomes. */
    public static int place(String me, Collection<String> party) {
        String own = me.toLowerCase(Locale.ROOT);
        return (int) party.stream().map(n -> n.toLowerCase(Locale.ROOT)).distinct().filter(n -> n.compareTo(own) < 0).count();
    }

    /**
     * @param about o que toda resposta a esta pergunta traz escrito, em qualquer língua
     * @return falso se a mesma pergunta acabou de ser feita
     */
    public boolean ask(String key, String about, int place, long now) {
        recent.values().removeIf(at -> now - at >= AGAIN);
        if (waiting.containsKey(key) || recent.putIfAbsent(key, now) != null) return false;
        waiting.put(key, new Waiting(about, now, place));
        return true;
    }

    /** @param text nulo quando este computador não sabe: outro ainda pode saber */
    public void ready(String key, String text, long now) {
        Waiting w = waiting.get(key);
        if (w == null || w.parts != null) return;
        if (text == null) waiting.remove(key);
        else {
            w.parts = new ArrayList<>(split(text, Brand.ROOM));
            w.ready = now;
        }
    }

    /** Um mod de outra pessoa falou no grupo. */
    public void heard(String who, String body, String me) {
        if (who.equalsIgnoreCase(me) || !body.startsWith("[")) return;
        waiting.values().removeIf(w -> !w.speaking && w.about.matcher(body).find());
    }

    /** @return o que falar agora, ou nulo */
    public String next(long now) {
        waiting.values().removeIf(w -> !w.speaking && now - w.asked > PATIENCE);
        if (now - spoke < BETWEEN) return null;
        for (var it = waiting.values().iterator(); it.hasNext();) {
            Waiting w = it.next();
            if (w.parts == null || now - w.ready < w.place * STEP) continue;
            w.speaking = true;
            spoke = now;
            String text = w.parts.removeFirst();
            if (w.parts.isEmpty()) it.remove();
            return text;
        }
        return null;
    }

    public boolean busy() { return !waiting.isEmpty(); }

    public void clear() {
        waiting.clear();
        recent.clear();
    }

    /** Uma lista comprida vai em mais de uma mensagem, sem partir um nome. O começo, até os dois-pontos, se repete em todas. */
    public static List<String> split(String text, int room) {
        if (text.length() <= room) return List.of(text);
        int colon = text.indexOf(": ");
        String head = colon < 0 ? "" : text.substring(0, colon);
        List<String> parts = new ArrayList<>();
        StringBuilder part = new StringBuilder();
        int most = Math.max(20, room - head.length() - 10);
        for (String word : text.substring(colon < 0 ? 0 : colon + 2).split(colon < 0 ? " " : ", ")) {
            String more = word.length() > most ? word.substring(0, most) : word;
            if (!part.isEmpty() && part.length() + 2 + more.length() > most) {
                parts.add(part.toString());
                part.setLength(0);
            }
            if (!part.isEmpty()) part.append(colon < 0 ? " " : ", ");
            part.append(more);
        }
        parts.add(part.toString());
        List<String> all = new ArrayList<>();
        for (int i = 0; i < parts.size(); i++) all.add((head + " " + (i + 1) + "/" + parts.size() + ": " + parts.get(i)).strip());
        return all;
    }
}
