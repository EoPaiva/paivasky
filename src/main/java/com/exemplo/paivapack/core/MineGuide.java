package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Para qual comissão ir agora. Não fica trocando de ideia no meio do caminho, e se cala quando o jogador já chegou. */
public final class MineGuide {
    /** @param name a comissão, ou o emissário @param hand se é para entregar @param warp o comando que corta boa parte do caminho, ou vazio */
    public record Target(String name, boolean hand, MineMap.Way way, String warp) { }

    public static final String GARRY = "Old Man Garry";
    /** Falar com ele e esperar o teleporte custa mais ou menos isto de caminhada. */
    private static final double TALK = 40;
    private static final String HAND = "\0";
    /** Outra só toma o lugar se ficar bem mais perto. */
    private static final double BETTER = 0.6;
    /** Entregar libera a próxima comissão: vale andar um pouco mais. */
    private static final double HAND_FIRST = 0.5;
    private static final double HERE = 12;
    private static final double AWAY = 30;
    /** Dá para fazer em qualquer veio, então anda junto com as outras: só serve de destino se não houver mais nenhuma. */
    private static final Set<String> ANYWHERE = Set.of("Mithril Miner", "Titanium Miner");
    private static final double LAST = 10_000;
    /** Um teleporte só vale a pena se poupa isto de caminhada. */
    private static final double SPARES = 120;
    private static final Map<String, double[]> WARPS = Map.of("/warp mines", new double[] {-48.5, 200, -121.5}, "/warp base", new double[] {0.5, 128, 200.5});
    private final Map<String, MineMap.Reach> warps = new TreeMap<>();
    private final MineMap map;
    private String chosen;
    private boolean arrived;
    private String visiting;
    private boolean there;

    public MineGuide(MineMap map) { this.map = map; }

    public static boolean anywhere(String commission) { return ANYWHERE.contains(commission); }

    private String warp(List<Integer> goals, double walk) {
        String best = "";
        double least = walk - SPARES;
        if (least <= 0) return best;
        for (var w : WARPS.entrySet()) {
            MineMap.Way way = warps.computeIfAbsent(w.getKey(), k -> map.from(w.getValue()[0], w.getValue()[1], w.getValue()[2])).to(goals);
            if (way == null || way.length() >= least) continue;
            least = way.length();
            best = w.getKey();
        }
        return best;
    }

    /**
     * @param deliver se é preciso ir até um emissário para entregar; com o pombo real, não
     * @return nulo sem comissão com lugar, ou com o jogador já nele
     */
    public Target choose(List<TabInfo.Commission> commissions, boolean deliver, double x, double y, double z) {
        record Option(String name, List<Integer> goals, double worth, MineMap.Way way) { }
        List<Option> options = new ArrayList<>();
        MineMap.Reach reach = null;
        for (TabInfo.Commission c : commissions) {
            boolean hand = c.done();
            if (hand && (!deliver || options.stream().anyMatch(o -> o.name.equals(HAND)))) continue;
            List<Integer> goals = hand ? map.emissaries() : map.goals(c.name());
            if (goals.isEmpty()) continue;
            if (reach == null) reach = map.from(x, y, z);
            MineMap.Way way = reach.to(goals);
            if (way != null) options.add(new Option(hand ? HAND : c.name(), goals, way.length() * (hand ? HAND_FIRST : 1) + (anywhere(c.name()) && !hand ? LAST : 0), way));
        }
        if (options.isEmpty()) {
            chosen = null;
            return null;
        }
        Option best = options.stream().min(java.util.Comparator.comparingDouble(Option::worth)).get();
        Option kept = options.stream().filter(o -> o.name.equals(chosen)).findFirst().orElse(null);
        if (kept == null || !arrived && best.worth < kept.worth * BETTER || kept != best && best.name.equals(HAND)) {
            chosen = best.name;
            arrived = false;
            kept = best;
        }
        double far = map.straight(kept.goals, x, y, z);
        if (far < HERE) arrived = true;
        else if (far > AWAY) arrived = false;
        if (arrived) return null;
        boolean hand = kept.name.equals(HAND);
        return new Target(hand ? map.name(kept.way.goal()) : kept.name, hand, kept.way, warp(kept.goals, kept.way.length()));
    }

    /**
     * O caminho até um evento. Falar com o Garry teleporta até ele: quando ele está bem mais perto, a linha vai até o Garry.
     *
     * @param name muda quando o destino muda @param garry se ele leva até lá @param inside se o jogo diz que o jogador já está na área
     * @return nulo se já chegou, ou se não há como ir
     */
    public Target visit(String name, List<Integer> goals, boolean garry, boolean inside, double x, double y, double z) {
        if (goals.isEmpty()) return null;
        // O mesmo nome em outro lugar é outro destino: o próximo veio pode estar perto deste
        String where = name + goals;
        if (!where.equals(visiting)) {
            visiting = where;
            there = false;
        }
        double far = map.straight(goals, x, y, z);
        if (inside || far < HERE) there = true;
        else if (far > AWAY) there = false;
        if (there) return null;
        MineMap.Reach reach = map.from(x, y, z);
        MineMap.Way way = reach.to(goals);
        if (way == null) return null;
        if (!garry) return new Target(name, false, way, warp(goals, way.length()));
        MineMap.Way his = reach.to(map.person(GARRY));
        if (his != null) {
            String quick = warp(map.person(GARRY), his.length());
            // Com o /warp, o que falta andar é só do lugar onde ele deixa
            double walk = quick.isEmpty() ? his.length() : warps.get(quick).to(map.person(GARRY)).length() + TALK;
            if (walk + TALK < way.length()) return new Target(GARRY, false, his, quick);
        }
        return new Target(name, false, way, "");
    }

    public void forget() {
        visiting = null;
        there = false;
        chosen = null;
        arrived = false;
    }
}
