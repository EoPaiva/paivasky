package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.DungeonData.Secret;
import com.exemplo.paivapack.core.DungeonData.Step;
import java.util.ArrayList;
import java.util.List;

/** Completa uma rota gravada com os secrets da sala que quem gravou deixou para trás. */
public final class WholeRoute {
    /** Baús batem no bloco nas duas fontes; itens e morcegos mudam de lugar, e um vale pelo outro. */
    private static final double SAME_BLOCK = 2;

    private WholeRoute() { }

    /** @return a mesma lista se não faltava nada; o que faltava entra antes da saída */
    public static List<Step> of(List<Step> route, List<Secret> secrets) {
        List<Secret> left = new ArrayList<>(secrets.stream().filter(s -> type(s) != null).toList());
        List<Step> free = new ArrayList<>(route);
        while (true) {
            Step step = null;
            Secret secret = null;
            double least = Double.MAX_VALUE;
            for (Step a : free) for (Secret b : left) {
                double d = Math.sqrt(Math.pow(a.at()[0] - b.x(), 2) + Math.pow(a.at()[1] - b.y(), 2) + Math.pow(a.at()[2] - b.z(), 2));
                if (!a.type().equals(type(b)) || d >= least || a.type().equals("interact") && d > SAME_BLOCK) continue;
                least = d;
                step = a;
                secret = b;
            }
            if (step == null) break;
            free.remove(step);
            left.remove(secret);
        }
        if (left.isEmpty()) return route;
        List<Step> whole = new ArrayList<>(route);
        int at = whole.size();
        while (at > 0 && whole.get(at - 1).type().equals("exit")) at--;
        for (Secret s : left) {
            int[][] boom = secrets.stream().filter(b -> b.kind().equals("superboom") && (b.group() & s.group()) != 0).map(b -> new int[] {b.x(), b.y(), b.z()}).toArray(int[][]::new);
            whole.add(at++, new Step(null, null, null, null, boom.length == 0 ? null : boom, null, type(s), new int[] {s.x(), s.y(), s.z()}));
        }
        return whole;
    }

    private static String type(Secret s) {
        return switch (s.kind()) {
            case "chest", "wither" -> "interact";
            case "item", "bat" -> s.kind();
            default -> null;
        };
    }
}
