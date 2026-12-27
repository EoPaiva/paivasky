package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * O que o jogador tem, dividido entre os itens que ele está montando, na ordem da lista: o que um usa não serve para o outro.
 *
 * @param uses quanto cada item da lista usa do que já existe
 * @param partial alguma receita ainda não chegou ou é grande demais, então pode ser preciso mais do que aparece
 */
public record CraftShare(List<CraftPlan> plans, List<Map<String, Long>> uses, Map<String, Long> have, boolean partial) {
    public static final CraftShare NONE = new CraftShare(List.of(), List.of(), Map.of(), false);

    /** @param goals como fazer o plano de cada um com o que sobrou dos de antes */
    public static CraftShare of(Map<String, Long> have, List<Function<Map<String, Long>, CraftPlan>> goals) {
        List<CraftPlan> plans = new ArrayList<>();
        List<Map<String, Long>> uses = new ArrayList<>();
        boolean partial = false;
        Map<String, Long> left = have;
        for (var goal : goals) {
            CraftPlan plan = goal.apply(left);
            Map<String, Long> used = new HashMap<>();
            for (CraftPlan.Step s : plan.steps()) if (s.have() > 0) used.merge(s.id(), s.have(), Long::sum);
            Map<String, Long> next = new HashMap<>(left);
            used.forEach((id, n) -> next.merge(id, -n, Long::sum));
            left = next;
            plans.add(plan);
            uses.add(used);
            partial |= plan.waiting() || plan.cut();
        }
        return new CraftShare(plans, uses, have, partial);
    }

    public long kept(String id) { return uses.stream().mapToLong(u -> u.getOrDefault(id, 0L)).sum(); }

    /** O que se pode vender sem atrasar nada da lista. */
    public long free(String id) { return have.getOrDefault(id, 0L) - kept(id); }

    /** Quais itens da lista usam isto, pela ordem dela. */
    public List<Integer> users(String id) {
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < uses.size(); i++) if (uses.get(i).containsKey(id)) all.add(i);
        return all;
    }

    /** Se as contas são as mesmas, para não refazer o que está na tela. */
    public boolean same(CraftShare o) { return uses.equals(o.uses) && have.equals(o.have) && partial == o.partial; }
}
