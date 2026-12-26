package com.exemplo.paivapack.core;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** As argolas da corrida da galinha, no Jerry's Workshop. Ninguém publica onde elas ficam: o mod aprende cada uma quando o contador do jogo sobe. */
public final class Hoops {
    private static final Pattern BAR = Pattern.compile(".*CHICKEN RACING\\s+(\\d+):(\\d+)\\.(\\d+)\\s+(\\d+)/(\\d+).*");
    private long clock = -1;
    /** O contador pode voltar ao zero no meio da corrida, em cada Cluckpoint. */
    private int part;
    private int done = -1;
    private int of;

    /** @param bar a barra de ação @return se ela é desta corrida */
    public boolean hear(String bar, double x, double y, double z, Map<String, double[]> known) {
        Matcher m = BAR.matcher(bar);
        if (!m.matches()) return false;
        long now = (Digits.whole(m.group(1)) * 60L + Digits.whole(m.group(2))) * 1000 + Math.round(Digits.real("0." + m.group(3)) * 1000);
        int count = Digits.whole(m.group(4));
        if (clock < 0 || now < clock) { // outra tentativa
            part = 0;
            done = -1;
        }
        if (done >= 0 && count < done) part++;
        else if (done >= 0 && count == done + 1) learn(known, x, y, z, count);
        clock = now;
        done = count;
        of = Digits.whole(m.group(5));
        return true;
    }

    /** Cada passagem corrige um pouco a anterior: o aviso do servidor chega sempre um pouco depois da argola. */
    private void learn(Map<String, double[]> known, double x, double y, double z, int count) {
        known.merge(key(part, count), new double[] {x, y, z}, (a, b) -> new double[] {(a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2});
    }

    private static String key(int part, int count) { return part + "." + count; }

    public int next() { return done + 1; }

    /** @param after quantas depois da próxima @return nulo se ele ainda não passou por ela em nenhuma tentativa */
    public double[] ahead(Map<String, double[]> known, int after) {
        int count = next() + after;
        return done < 0 || count > of ? null : known.get(key(part, count));
    }
}
