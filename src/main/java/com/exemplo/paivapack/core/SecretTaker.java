package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.DungeonData.Secret;
import java.util.List;
import java.util.function.Predicate;

/** Tira um secret pego da lista da sala e da rota. As duas nem sempre guardam o mesmo lugar: a do morcego chega a mudar 20 blocos. */
public final class SecretTaker {
    /** O que saiu, para poder voltar. @param step se também andou a rota */
    public record Taken(Secret secret, boolean step) { }

    private SecretTaker() { }

    /**
     * @param kind  chest, wither, lever, item ou bat
     * @param reach até que distância ainda é ele
     * @return nulo se não era nenhum dos que faltam
     */
    public static Taken took(List<Secret> left, RouteRun run, String kind, double x, double y, double z, double reach) {
        Secret s = near(left, o -> o.kind().equals(kind), x, y, z, reach);
        // Morcegos voam: se só falta um na sala, é ele
        if (s == null && kind.equals("bat")) s = left.stream().filter(o -> o.kind().equals("bat")).count() == 1 ? near(left, o -> o.kind().equals("bat"), x, y, z, 1000) : null;
        return remove(left, run, s, kind, x, y, z, reach);
    }

    /** O contador da sala subiu sem outro sinal: foi o que está mais perto do jogador. */
    public static Taken nearest(List<Secret> left, RouteRun run, double x, double y, double z, double reach) {
        Secret s = near(left, o -> o.kind().matches("chest|wither|item|bat"), x, y, z, reach);
        return s == null ? null : remove(left, run, s, s.kind(), s.x(), s.y(), s.z(), reach);
    }

    public static void giveBack(List<Secret> left, RouteRun run, Taken taken) {
        if (taken.secret != null) left.add(taken.secret);
        if (taken.step && run != null) run.locked();
    }

    private static Taken remove(List<Secret> left, RouteRun run, Secret s, String kind, double x, double y, double z, double reach) {
        if (s != null) left.remove(s);
        // Umas poucas rotas têm a própria alavanca como se fosse um secret
        if (Switches.is(kind)) return s == null && (run == null || !run.took(kind, x, y, z, reach) && !run.took("interact", x, y, z, reach)) ? null
                : new Taken(s, s != null && run != null && (run.took(kind, x, y, z, reach) || run.took("interact", x, y, z, reach)));
        String type = kind.equals("chest") || kind.equals("wither") ? "interact" : kind;
        boolean step = run != null && (run.took(type, x, y, z, reach) || s != null && run.took(type, s.x(), s.y(), s.z(), reach));
        return s == null && !step ? null : new Taken(s, step);
    }

    private static Secret near(List<Secret> left, Predicate<Secret> wanted, double x, double y, double z, double reach) {
        Secret best = null;
        double least = reach * reach;
        for (Secret s : left) {
            double d = (s.x() - x) * (s.x() - x) + (s.y() - y) * (s.y() - y) + (s.z() - z) * (s.z() - z);
            if (d > least || !wanted.test(s)) continue;
            least = d;
            best = s;
        }
        return best;
    }
}
