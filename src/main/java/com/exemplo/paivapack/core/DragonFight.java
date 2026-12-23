package com.exemplo.paivapack.core;

import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A luta do dragão do End: os olhos postos, a posição e o peso, que decide o que se pode ganhar. */
public final class DragonFight {
    private static final Pattern EYE = Pattern.compile("☬ You placed a Summoning Eye! .*");
    private static final Pattern SPAWN = Pattern.compile("☬ The (\\w+) Dragon has spawned!");
    private static final Pattern DOWN = Pattern.compile("(\\w+) DRAGON DOWN!");
    private static final Pattern FIRST = Pattern.compile("1st Damager - (?:\\[[^]]+] )?\\S+ - ([\\d,.]+)");
    private static final Pattern MINE = Pattern.compile("Your Damage: ([\\d,.]+)(?: \\(NEW RECORD!\\))? \\(Position #(\\d+)\\)");
    private static final Set<Integer> TOP = Set.of(1, 2, 3, 4, 5);
    private static final int[] PLACES = {200, 175, 150, 125, 110, 100, 100, 100, 90, 90, 80, 80};

    private String dragon = "";
    private int eyes;
    private double first;
    private int weight = -1;
    private boolean over;

    public String dragon() { return dragon; }

    public int eyes() { return eyes; }

    /** Verdadeiro quando a mensagem fecha a luta e o peso está pronto. */
    public boolean message(String chat) {
        String text = chat.strip();
        if (EYE.matcher(text).matches()) {
            if (!dragon.isEmpty()) clear();
            eyes++;
        } else if (text.equals("You recovered a Summoning Eye!")) {
            eyes = Math.max(0, eyes - 1);
        }
        Matcher m = SPAWN.matcher(text);
        if (m.matches()) dragon = m.group(1);
        if (DOWN.matcher(text).matches()) {
            over = true;
            first = 0;
        }
        m = FIRST.matcher(text);
        if (over && m.matches()) first = Digits.real(m.group(1));
        m = MINE.matcher(text);
        if (!over || !m.matches()) return false;
        weight = weight(eyes, Digits.whole(m.group(2)), first, Digits.real(m.group(1)));
        over = false;
        return true;
    }

    public int last() { return weight; }

    public void clear() {
        dragon = "";
        eyes = 0;
        first = 0;
        over = false;
    }

    /** A conta é a do SkyHanni: posição, 100 por olho e 100 vezes o seu dano sobre o do primeiro. */
    public static int weight(int eyes, int place, double first, double mine) {
        int base = mine == 0 ? 10 : place >= 1 && place <= PLACES.length ? PLACES[place - 1] : 70;
        return (int) Math.round(base + 100 * (eyes + (first > 0 ? Math.min(1, mine / first) : TOP.contains(place) ? 1 : 0)));
    }
}
