package com.exemplo.paivapack.core;

import java.util.ArrayDeque;
import java.util.BitSet;
import java.util.Deque;
import java.util.List;

/** Em que ponto da rota o jogador está. Aceita secrets feitos fora de ordem. */
public final class RouteRun {
    private final List<DungeonData.Step> steps;
    private final BitSet done = new BitSet();
    /** O que foi feito, do primeiro ao último, para a tecla de voltar. */
    private final Deque<Integer> history = new ArrayDeque<>();
    /** O próximo; igual ao tamanho quando a rota acabou. */
    private int index;

    /** Que alavanca abre qual secret, ou nulo. */
    private final int[] groups;
    /** Alavancas sem mais nada para abrir. */
    private final BitSet useless = new BitSet();

    public RouteRun(List<DungeonData.Step> steps) {
        this.steps = steps;
        this.groups = null;
    }

    public RouteRun(Switches.Plan plan) {
        steps = plan.steps();
        groups = plan.groups();
    }

    private static boolean counts(DungeonData.Step s) { return !Switches.is(s.type()) && !s.type().equals("exit"); }

    /** Quantos passos são secrets: alavancas e a saída não contam. */
    public int secrets() { return (int) steps.stream().filter(RouteRun::counts).count(); }

    public int found() { return (int) done.stream().filter(i -> counts(steps.get(i))).count(); }

    private boolean blocked(int i) {
        if (groups != null) for (int j = done.nextClearBit(0); j < steps.size(); j = done.nextClearBit(j + 1)) if (Switches.before(groups[j], groups[i])) return true;
        return false;
    }

    /** Uma alavanca só importa enquanto falta o que ela abre. */
    private void forget() {
        if (groups == null) return;
        done.andNot(useless);
        useless.clear();
        for (int i = done.nextClearBit(0); i < steps.size(); i = done.nextClearBit(i + 1)) {
            if (!Switches.is(steps.get(i).type())) continue;
            boolean opens = false;
            for (int j = done.nextClearBit(0); j < steps.size(); j = done.nextClearBit(j + 1)) opens |= Switches.before(groups[i], groups[j]);
            if (!opens) useless.set(i);
        }
        done.or(useless);
    }

    /** O último baú estava trancado: ele e o que o abre voltam. */
    public void locked() {
        if (history.isEmpty()) return;
        int chest = history.peekLast();
        move(-1);
        if (groups == null) return;
        for (int i = 0; i < steps.size(); i++) {
            if (!done.get(i) || !Switches.is(steps.get(i).type()) || !Switches.before(groups[i], groups[chest])) continue;
            done.clear(i);
            history.remove(i);
            index = Math.min(index, i);
        }
    }

    /** Quantos já foram. */
    public int index() { return done.cardinality(); }

    /** Refaz a ordem do que falta a partir de onde o jogador está (posição dentro da sala). */
    public void plan(double x, double y, double z) {
        int[] left = java.util.stream.IntStream.range(0, steps.size()).filter(i -> !done.get(i)).toArray();
        if (left.length > 0) index = RoutePlan.order(steps, groups, left, x, y, z)[0];
    }

    /** O jogador foi para outro lado: um secret que falta está bem mais perto do que o próximo da rota. */
    public boolean strayed(double x, double y, double z) {
        DungeonData.Step now = current();
        if (now == null) return false;
        double far = RoutePlan.far(x, y, z, now);
        for (int i = done.nextClearBit(0); i < steps.size(); i = done.nextClearBit(i + 1)) {
            if (!steps.get(i).type().equals("exit") && !blocked(i) && RoutePlan.far(x, y, z, steps.get(i)) * 2.5 < far) return true;
        }
        return false;
    }

    public List<DungeonData.Step> steps() { return steps; }

    public int size() { return steps.size(); }

    /** Nulo quando a rota acabou. */
    public DungeonData.Step current() { return index < steps.size() ? steps.get(index) : null; }

    /** O jogador clicou neste bloco (posição dentro da sala). Verdadeiro se era um secret da rota. */
    public boolean clicked(int x, int y, int z) {
        for (int i = done.nextClearBit(0); i < steps.size(); i = done.nextClearBit(i + 1)) {
            DungeonData.Step s = steps.get(i);
            if (s.type().equals("interact") && s.at()[0] == x && s.at()[1] == y && s.at()[2] == z) return finish(i);
        }
        return false;
    }

    /** O jogador está aqui: itens são pegos ao passar, e morcegos e saídas também contam pela distância. */
    public boolean near(double x, double y, double z) {
        for (int i = done.nextClearBit(0); i < steps.size(); i = done.nextClearBit(i + 1)) {
            DungeonData.Step s = steps.get(i);
            if (s.type().equals("interact") || Switches.is(s.type()) && !s.type().equals("plate")) continue;
            double reach = s.type().equals("item") ? 2 : s.type().equals("plate") ? 1 : 3;
            if (Math.abs(s.at()[0] + 0.5 - x) <= reach && Math.abs(s.at()[1] - y) <= reach && Math.abs(s.at()[2] + 0.5 - z) <= reach) {
                // Uma saída só vale depois do resto: muitas ficam na porta por onde se entra
                if ((!s.type().equals("exit") || i == index) && finish(i)) return true;
            }
        }
        return false;
    }

    /** Um secret deste tipo foi pego aqui perto. O morcego voa: se só falta um, é ele. */
    public boolean took(String type, double x, double y, double z, double reach) {
        int best = -1;
        int same = 0;
        double least = Double.MAX_VALUE;
        for (int i = done.nextClearBit(0); i < steps.size(); i = done.nextClearBit(i + 1)) {
            DungeonData.Step s = steps.get(i);
            if (!s.type().equals(type)) continue;
            same++;
            double d = Math.sqrt(Math.pow(s.at()[0] - x, 2) + Math.pow(s.at()[1] - y, 2) + Math.pow(s.at()[2] - z, 2));
            if (d >= least) continue;
            least = d;
            best = i;
        }
        return best >= 0 && (least <= reach || same == 1 && type.equals("bat")) && finish(best);
    }

    /** O último que saiu, ou nulo. */
    public DungeonData.Step last() { return history.isEmpty() ? null : steps.get(history.peekLast()); }

    /** Não falta nenhum secret: no máximo a saída. */
    public boolean collected() {
        for (int i = done.nextClearBit(0); i < steps.size(); i = done.nextClearBit(i + 1)) if (counts(steps.get(i))) return false;
        return true;
    }

    /** Pula para o próximo (1) ou volta ao anterior (-1), pelas teclas. */
    public void move(int by) {
        if (by > 0) {
            if (index < steps.size()) finish(index);
        } else if (!history.isEmpty()) {
            index = history.pollLast();
            done.clear(index);
            forget();
        }
    }

    private boolean finish(int i) {
        done.set(i);
        history.addLast(i);
        forget();
        if (i == index || done.get(Math.min(index, steps.size() - 1))) index = Math.min(done.nextClearBit(0), steps.size());
        return true;
    }
}
