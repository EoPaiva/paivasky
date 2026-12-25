package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * De quem foi cada abate. Bater com a mão é certeza; arco, habilidade e o resto aparecem pelo XP de Combat,
 * que o jogo só dá a quem matou. Por isso nenhum jeito de matar fica de fora, e o abate do vizinho não entra.
 */
public final class KillCredit {
    private static final Pattern GAIN = Pattern.compile("\\+([\\d,.]+) Combat \\((?:([\\d,.]+)/[\\d,.]+[kMB]?|[\\d,.]+%)\\)");
    /** O XP e a morte chegam quase juntos, em qualquer ordem. */
    private static final long BEFORE = 1500;
    private static final long AFTER = 700;
    private static final long TOUCH = 15_000;
    private static final long CAST = 2000;
    private static final double REACH = 15;
    /** Depois de tantos abates na mão sem nenhum XP na barra, o jogador desligou essa mensagem. */
    private static final int SILENT = 2;

    private record Death(double away, long at, boolean sure, boolean cast) { }

    private record Gain(double xp, long at) { }

    private final Map<Integer, Long> touched = new HashMap<>();
    private final List<Death> deaths = new ArrayList<>();
    private final List<Gain> gains = new ArrayList<>();
    private String shown;
    private double total = -1;
    /** O XP de um abate só, aprendido quando morre um de cada vez. Zero enquanto não se sabe. */
    private double unit;
    private long castAt = Long.MIN_VALUE / 2;
    private boolean heard;
    private int sure;
    private int kills;

    /** Bateu nele com a mão. */
    public void touched(int id, long now) { touched.put(id, now); }

    /** Usou o item da mão: tiro, magia, qualquer clique. */
    public void used(long now) { castAt = now; }

    /** A barra em cima da hotbar. */
    public void bar(String text, long now) {
        Matcher m = GAIN.matcher(text);
        if (!m.find()) {
            shown = null;
            return;
        }
        if (m.group().equals(shown)) return;
        shown = m.group();
        double said = number(m.group(1));
        double full = m.group(2) == null ? -1 : number(m.group(2));
        // Dois abates no mesmo instante podem virar uma mensagem só: a diferença do total não engana
        double xp = full > total && total >= 0 && full - total < said * 30 ? Math.max(said, full - total) : said;
        total = full;
        heard = true;
        gains.add(new Gain(xp, now));
    }

    /** @param away a distância até o jogador */
    public void died(int id, double away, long now) {
        Long hit = touched.remove(id);
        boolean mine = hit != null && now - hit <= TOUCH;
        deaths.add(new Death(away, now, mine, now - castAt <= CAST && away <= REACH));
        if (!mine) return;
        kills++;
        sure++;
    }

    /** Os abates novos desde a última pergunta. */
    public int take(long now) {
        while (!gains.isEmpty() && now - gains.getFirst().at >= AFTER) settle(gains.removeFirst());
        deaths.removeIf(d -> {
            if (now - d.at < BEFORE + 2 * AFTER) return false;
            if (!d.sure && !heard && sure >= SILENT && d.cast) kills++;
            return true;
        });
        touched.values().removeIf(at -> now - at > TOUCH);
        int fresh = kills;
        kills = 0;
        return fresh;
    }

    private void settle(Gain gain) {
        List<Death> near = deaths.stream().filter(d -> d.at >= gain.at - BEFORE && d.at <= gain.at + AFTER).toList();
        if (near.isEmpty()) return;
        if (near.size() == 1) unit = gain.xp;
        long paid = unit <= 0 ? near.size() : Math.max(1, Math.round(gain.xp / unit));
        List<Death> order = new ArrayList<>(near);
        order.sort(Comparator.comparing((Death d) -> !d.sure).thenComparing(d -> !d.cast).thenComparingDouble(Death::away));
        for (Death d : order.subList(0, (int) Math.min(paid, order.size()))) {
            deaths.remove(d);
            if (!d.sure) kills++;
        }
    }

    /** Outro lobby: as mortes de lá não valem aqui. */
    public void leave() {
        touched.clear();
        deaths.clear();
        gains.clear();
    }

    private static double number(String text) {
        try {
            return Double.parseDouble(text.replace(",", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
