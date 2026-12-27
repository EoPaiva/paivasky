package com.exemplo.paivapack.core;

import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O que pôr na Forge para estar pronto quando o jogador voltar. */
public final class ForgePlan {
    private static final Pattern CLOCK = Pattern.compile("(?:(?:às|as|at) ?(\\d{1,2})(?:(?:h|:)(\\d{2})?)?|(\\d{1,2}):(\\d{2}))");
    private static final long DAY = 24 * 3_600_000L;

    private ForgePlan() { }

    /** "8h" e "1h30" são quanto falta; "19:00" e "às 19h" são a hora de voltar. @return em ms, ou zero se não dá para entender */
    public static long until(String text, LocalTime now) {
        String asked = text.strip().toLowerCase(java.util.Locale.ROOT);
        Matcher m = CLOCK.matcher(asked);
        if (m.matches()) {
            int hour = Digits.whole(m.group(1) != null ? m.group(1) : m.group(3));
            String minutes = m.group(1) != null ? m.group(2) : m.group(4);
            int minute = minutes == null ? 0 : Digits.whole(minutes);
            if (hour > 23 || minute > 59) return 0;
            long left = now.until(LocalTime.of(hour, minute), ChronoUnit.MILLIS);
            return left > 0 ? left : left + DAY;
        }
        Reminders.Asked span = Reminders.read(asked.replace(" ", "").replaceFirst("^(\\d+h)(\\d+)$", "$1$2m"));
        return span == null || !span.text().isEmpty() ? 0 : span.after();
    }

    /** O que fica pronto a tempo e cabe na bolsa, do maior lucro para o menor: ninguém volta antes para pôr outro. @param purse zero se não se sabe */
    public static List<ForgeFlips.Flip> best(List<ForgeFlips.Flip> all, long time, double purse) {
        return all.stream().filter(f -> f.seconds() * 1000 <= time && (purse <= 0 || f.cost() <= purse)).sorted(Comparator.comparingDouble(f -> -f.profit())).toList();
    }
}
