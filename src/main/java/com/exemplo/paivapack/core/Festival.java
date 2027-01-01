package com.exemplo.paivapack.core;

import java.util.LinkedHashMap;
import java.util.Map;

/** Os tubarões de um Fishing Festival, que dura os três primeiros dias de cada mês do SkyBlock quando a Marina o traz. */
public final class Festival {
    public record Result(Map<String, Integer> sharks, int total) { }

    private static final long START = 1_560_275_700_000L;
    private static final long DAY = 20 * 60_000;
    private static final long MONTH = 31 * DAY;
    private static final long LASTS = 3 * DAY;
    /** Depois do fim, quem está longe não recebe a mensagem. */
    private static final long LATE = 60_000;

    private final Map<String, Integer> sharks = new LinkedHashMap<>();
    private long ends;

    /** Milésimos até o fim dos três dias, ou zero. Diz só a hora: se há festival, quem conta são os tubarões. */
    public static long left(long now) { return Math.max(0, LASTS - Math.floorMod(now - START, MONTH)); }

    /** @return se era um tubarão */
    public boolean shark(String creature, int amount, long now) {
        if (!creature.endsWith(" Shark")) return false;
        if (sharks.isEmpty()) ends = now + Math.max(left(now), LATE);
        sharks.merge(creature, amount, Integer::sum);
        return true;
    }

    public int total() { return sharks.values().stream().mapToInt(n -> n).sum(); }

    public Map<String, Integer> sharks() { return sharks; }

    /** @param message uma linha do chat, ou vazio só para olhar a hora. @return o resultado, uma vez, quando acaba */
    public Result end(String message, long now) {
        if (sharks.isEmpty() || !message.startsWith("FISHING FESTIVAL The festival has concluded!") && now < ends + LATE) return null;
        Result r = new Result(Map.copyOf(sharks), total());
        sharks.clear();
        return r;
    }

    /** @return se bateu o recorde */
    public static boolean keep(Notebook book, Result r) {
        book.add("festival.count", 1);
        return book.best("festival.best", r.total);
    }
}
