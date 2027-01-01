package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Os Litterbug que entraram na toca: o jogo os deixa no fundo do mapa, e aqui se lembra a altura em que cada um estava e quanto falta para ele
 * sair. Os lugares e os tempos foram conferidos no Sparkling Mutuals (LGPL-2.1).
 */
public final class Litterbugs {
    static final long HIDES = 8_000;
    /** Depois disto fora do alcance, já não dá para dizer nada. */
    static final long LOST = 60_000;
    /** A altura do que está escondido, com a folga que o jogo dá. */
    private static final double BURIED = 1, SLACK = 0.01, GROUND = 2;

    /** @param away já não está no que o jogo carregou: só sobra o lugar */
    public record Spot(UUID id, double x, double y, double z, String text, int color, boolean away) { }

    private static final class Bug {
        double x, z;
        Double height;
        long since = -1;
        boolean here;
    }

    private final Map<UUID, Bug> bugs = new HashMap<>();

    /** Antes de cada passada pelo que o jogo carregou. */
    public void pass() { bugs.values().forEach(b -> b.here = false); }

    public void seen(UUID id, double x, double y, double z, long now) {
        Bug b = bugs.computeIfAbsent(id, k -> new Bug());
        b.here = true;
        b.x = x;
        b.z = z;
        if (Math.abs(y - BURIED) <= SLACK) {
            if (b.since < 0) b.since = now;
            if (b.height == null) b.height = known(x, z);
        } else {
            b.since = -1;
            if (y > GROUND) b.height = y;
        }
    }

    /** O chão da toca, para quem nunca foi visto do lado de fora. */
    static Double known(double x, double z) {
        if (x >= 13 && x < 20 && z >= -67 && z <= -66) return 73.0;
        if (x >= 7 && x <= 16 && z >= -81 && z <= -66) return 69.0;
        if (x >= -11 && x <= 9 && z >= -67 && z <= -60) return 85.0;
        return null;
    }

    /** @return a altura em que desenhar um escondido, ou nulo se ele está à mostra ou não se sabe */
    public Double lifted(UUID id) {
        Bug b = bugs.get(id);
        return b == null || b.since < 0 ? null : b.height;
    }

    /** Alguém capturou um: o mais perto daqui não volta. */
    public void caught(double x, double z) {
        bugs.entrySet().stream().min(java.util.Comparator.comparingDouble(e -> Math.hypot(e.getValue().x - x, e.getValue().z - z))).map(Map.Entry::getKey).ifPresent(bugs::remove);
    }

    public List<Spot> spots(long now) {
        List<Spot> all = new ArrayList<>();
        bugs.forEach((id, b) -> {
            if (b.since < 0 || b.height == null || !b.here && now - b.since > LOST) return;
            long left = Math.max(0, HIDES - (now - b.since));
            all.add(new Spot(id, b.x, b.height, b.z, left == 0 ? "Moving soon.." : time(left), color(left), !b.here));
        });
        return all;
    }

    /** Segundos com uma casa: 7.4s. */
    static String time(long left) { return String.format(Locale.ROOT, "%d.%ds", left / 1000, left % 1000 / 100); }

    /** Verde com folga, amarelo perto, vermelho no fim e branco na hora. */
    static int color(long left) { return left <= 0 ? 0xFFFFFF : left > 5_000 ? 0x55FF55 : left > 2_000 ? 0xFFFF55 : 0xFF5555; }

    public void clear() { bugs.clear(); }
}
