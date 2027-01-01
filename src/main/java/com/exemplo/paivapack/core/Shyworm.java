package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Por onde o Shyworm vai passar. Ele anda em um quadrado de sete blocos, sempre virando para o mesmo lado, e descansa oito segundos no começo dele.
 * Só entra aqui o que o jogador viu em cima da terra. Conferido no Sparkling Mutuals (LGPL-2.1).
 */
public final class Shyworm {
    /** Um lado do quadrado, no chão. @param rest quanto falta para ele sair, ou -1 se já está andando */
    public record Side(double minX, double minZ, double maxX, double maxZ, double ground, long rest) { }

    private static final Set<String> RESTS = Set.of("The Shyworm hid back into the ground.", "The Shyworm saw a player and fled!", "The Shyworm fled because it was startled!");
    static final long REST = 8_000;
    static final long MOVING = 3_000;
    /** Depois disto sem ninguém ver, já não dá para dizer nada. */
    static final long LOST = 20_000;
    private static final double SIDE = 7;
    /** Embaixo disto ele está escondido. */
    private static final double BURIED = 2;
    private static final double[] GROUNDS = {40, 43, 60};

    private static final class Worm {
        double startX, startZ, x, z, cornerX, cornerZ, ground, head;
        int dx, dz, firstX, firstZ;
        long moved = Long.MIN_VALUE / 2, seen, rest = -1;
    }

    private final Map<UUID, Worm> worms = new HashMap<>();

    /** Ele está à vista neste ponto. */
    public void seen(UUID id, double x, double y, double z, long now) {
        if (y <= BURIED) return;
        Worm w = worms.get(id);
        if (w == null) {
            worms.put(id, w = new Worm());
            w.startX = w.x = w.cornerX = x;
            w.startZ = w.z = w.cornerZ = z;
            w.ground = GROUNDS[0];
            for (double g : GROUNDS) if (Math.abs(g - y - 1.35) < Math.abs(w.ground - y - 1.35)) w.ground = g;
        }
        w.seen = now;
        w.head = y;
        double mx = x - w.x, mz = z - w.z, far = Math.max(Math.abs(mx), Math.abs(mz));
        if (far <= 0.02) return;
        boolean home = Math.abs(x - w.startX) <= 0.15 && Math.abs(z - w.startZ) <= 0.15;
        if (home || far > SIDE + 1) stop(w); // voltou ao começo ou foi levado para longe: não é um lado novo
        else {
            int dx = Math.abs(mx) > Math.abs(mz) * 3 ? (int) Math.signum(mx) : 0, dz = Math.abs(mz) > Math.abs(mx) * 3 ? (int) Math.signum(mz) : 0;
            if (dx != 0 || dz != 0) {
                w.rest = -1;
                if (w.dx * dz - w.dz * dx == 1 || w.dx == 0 && w.dz == 0) {
                    w.cornerX = w.x;
                    w.cornerZ = w.z;
                } else if (dx != w.dx || dz != w.dz) dx = dz = 0;
                w.dx = dx;
                w.dz = dz;
                w.moved = now;
                if (w.firstX == 0 && w.firstZ == 0) {
                    w.firstX = dx;
                    w.firstZ = dz;
                }
            }
        }
        w.x = x;
        w.z = z;
    }

    private static void stop(Worm w) {
        w.dx = w.dz = 0;
        w.cornerX = w.startX;
        w.cornerZ = w.startZ;
    }

    /** A frase do servidor vale para o mais perto do jogador. */
    public void heard(String text, double x, double z, long now) {
        if (!RESTS.contains(text)) return;
        Worm w = nearest(x, z, now);
        if (w == null) return;
        stop(w);
        w.rest = now;
        w.seen = now;
    }

    /** Você capturou um: o mais perto não volta. */
    public void caught(double x, double z, long now) { worms.values().remove(nearest(x, z, now)); }

    private Worm nearest(double x, double z, long now) {
        Worm best = null;
        for (Worm w : worms.values()) if (now - w.seen <= LOST && (best == null || Math.hypot(w.x - x, w.z - z) < Math.hypot(best.x - x, best.z - z))) best = w;
        return best;
    }

    /** O próximo lado de cada um que está andando, e o primeiro de quem descansa. */
    public List<Side> sides(long now) {
        List<Side> all = new ArrayList<>();
        for (Worm w : worms.values()) {
            if (now - w.seen > LOST) continue;
            if (w.rest >= 0) {
                if (w.firstX != 0 || w.firstZ != 0) all.add(side(w.startX, w.startZ, w.firstX, w.firstZ, w.ground, Math.max(0, REST - (now - w.rest))));
            } else if ((w.dx != 0 || w.dz != 0) && now - w.moved <= MOVING) all.add(side(w.cornerX + w.dx * SIDE, w.cornerZ + w.dz * SIDE, -w.dz, w.dx, w.ground, -1));
        }
        return all;
    }

    /** Onde estava a cabeça de um que entrou na terra; nulo se ele está para fora ou nunca foi visto. */
    public Double lifted(UUID id, double y) {
        Worm w = worms.get(id);
        return w == null || y > BURIED ? null : (Double) w.head;
    }

    /** Quanto falta para um que o servidor disse que entrou na terra sair, com a cor; nulo sem conta. */
    public Map.Entry<String, Integer> timer(UUID id, long now) {
        Worm w = worms.get(id);
        if (w == null || w.rest < 0) return null;
        long left = Math.max(0, REST - (now - w.rest));
        return Map.entry(left == 0 ? "moving soon..." : Litterbugs.time(left), Litterbugs.color(left));
    }

    /** Os que já não estão carregados: {x, chão, z} de onde foram vistos. @param here os que o jogo mostra */
    public List<double[]> away(Set<UUID> here) {
        List<double[]> all = new ArrayList<>();
        worms.forEach((id, w) -> { if (!here.contains(id)) all.add(new double[] {w.x, w.ground, w.z}); });
        return all;
    }

    private static Side side(double x, double z, int dx, int dz, double ground, long rest) {
        double toX = x + dx * SIDE, toZ = z + dz * SIDE, wideX = dx == 0 ? 0.5 : 0, wideZ = dz == 0 ? 0.5 : 0;
        return new Side(Math.min(x, toX) - wideX, Math.min(z, toZ) - wideZ, Math.max(x, toX) + wideX, Math.max(z, toZ) + wideZ, ground, rest);
    }

    public void clear() { worms.clear(); }
}
