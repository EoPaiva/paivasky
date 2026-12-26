package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.DungeonData.Secret;
import com.exemplo.paivapack.core.DungeonData.Step;
import java.util.ArrayList;
import java.util.List;

/**
 * Alavancas, caveiras de redstone e placas que abrem um secret. Quem fez a lista numerou cada uma com o número do secret que ela abre; as rotas
 * gravadas quase nunca falam delas.
 */
public final class Switches {
    static final int OPENS = 1 << 20;
    static final int SKULL = 1 << 21;
    static final int PLACE = 1 << 22;
    private static final int NUMBERS = OPENS - 1;

    /** Os passos com as alavancas no meio. @param groups de cada passo, os números que ele tem e o que ele é */
    public record Plan(List<Step> steps, int[] groups) { }

    private Switches() { }

    public static boolean is(String kind) { return kind.equals("lever") || kind.equals("skull") || kind.equals("place") || kind.equals("plate"); }

    /** Verdadeiro se {@code from} tem que ser feito antes de {@code to}. */
    static boolean before(int from, int to) {
        if ((from & OPENS) == 0) return false;
        if ((to & PLACE) != 0) return (from & PLACE) == 0 && ((from & SKULL) != 0 || (from & to & NUMBERS) != 0);
        return (to & OPENS) == 0 && (from & to & NUMBERS) != 0;
    }

    private static int flags(Secret s) {
        if (!is(s.kind())) return s.group();
        return s.group() | OPENS | (s.kind().equals("skull") ? SKULL : s.kind().equals("place") ? PLACE : 0);
    }

    /** Ainda falta algo que esta alavanca ou esta parede de superboom abre. @param all todos os da sala @param left os que faltam */
    public static boolean needed(List<Secret> all, List<Secret> left, Secret s) {
        if (s.kind().equals("superboom")) {
            java.util.function.Predicate<Secret> behind = o -> !is(o.kind()) && !o.kind().equals("superboom") && (o.group() & s.group()) != 0;
            return all.stream().noneMatch(behind) || left.stream().anyMatch(behind);
        }
        boolean known = false;
        for (Secret o : all) known |= before(flags(s), flags(o));
        if (!known) return true;
        for (Secret o : left) if (before(flags(s), flags(o))) return true;
        return false;
    }

    /** Põe na rota as alavancas que ela não conhece, cada uma logo antes do primeiro secret que ela abre. */
    public static Plan into(List<Step> route, List<Secret> secrets) {
        int[] own = new int[route.size()];
        for (int i = 0; i < own.length; i++) own[i] = group(route.get(i), secrets);
        List<Step> steps = new ArrayList<>(route);
        List<Integer> groups = new ArrayList<>();
        for (int g : own) groups.add(g);
        for (Secret s : secrets) {
            if (!is(s.kind()) || s.group() == 0 || known(route, s)) continue;
            int at = -1;
            for (int i = 0; i < steps.size() && at < 0; i++) if (before(flags(s), groups.get(i))) at = i;
            if (at < 0) continue;
            steps.add(at, new Step(null, null, null, null, null, null, s.kind(), new int[] {s.x(), s.y(), s.z()}));
            groups.add(at, flags(s));
        }
        return new Plan(steps, groups.stream().mapToInt(g -> g).toArray());
    }

    private static boolean known(List<Step> route, Secret s) {
        for (Step step : route) {
            if (step.type().equals("interact") && far(step.at(), s) <= 1) return true;
            if (step.use() != null) for (int[] p : step.use()) if (far(p, s) <= 2.5) return true;
        }
        return false;
    }

    /** O secret da lista que este passo pega. Baús batem no bloco; itens e morcegos mudam um pouco de lugar entre as duas fontes. */
    private static int group(Step step, List<Secret> secrets) {
        if (step.type().equals("exit")) return 0;
        boolean click = step.type().equals("interact");
        double reach = click ? 1.5 : step.type().equals("item") ? 5 : 16;
        Secret best = null;
        Secret same = null;
        int count = 0;
        double least = Double.MAX_VALUE;
        for (Secret s : secrets) {
            if (click ? !is(s.kind()) && !s.kind().equals("chest") && !s.kind().equals("wither") : !s.kind().equals(step.type())) continue;
            count++;
            same = s;
            double d = far(step.at(), s);
            if (d >= least) continue;
            least = d;
            best = s;
        }
        if (best != null && least <= reach) return flags(best);
        return !click && count == 1 ? flags(same) : 0;
    }

    private static double far(int[] p, Secret s) { return Math.sqrt(Math.pow(p[0] - s.x(), 2) + Math.pow(p[1] - s.y(), 2) + Math.pow(p[2] - s.z(), 2)); }
}
