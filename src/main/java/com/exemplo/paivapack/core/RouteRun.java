package com.exemplo.paivapack.core;

import java.util.BitSet;
import java.util.List;

/** Em que ponto da rota o jogador está. Aceita secrets feitos fora de ordem. */
public final class RouteRun {
    private final List<DungeonData.Step> steps;
    private final BitSet done = new BitSet();
    private int index;

    public RouteRun(List<DungeonData.Step> steps) { this.steps = steps; }

    public int index() { return index; }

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
            if (s.type().equals("interact")) continue;
            double reach = s.type().equals("item") ? 2 : 3;
            if (Math.abs(s.at()[0] + 0.5 - x) <= reach && Math.abs(s.at()[1] - y) <= reach && Math.abs(s.at()[2] + 0.5 - z) <= reach) {
                // Uma saída só vale depois do resto: muitas ficam na porta por onde se entra
                if ((s.type().equals("item") || s.type().equals("bat") || i == index) && finish(i)) return true;
            }
        }
        return false;
    }

    /** Pula para o próximo (1) ou volta ao anterior (-1), pelas teclas. */
    public void move(int by) {
        if (by > 0) {
            if (index < steps.size()) finish(index);
        } else if (done.length() > 0 || index > 0) {
            index = Math.max(0, Math.min(index, steps.size()) - 1);
            done.clear(index, steps.size());
        }
    }

    private boolean finish(int i) {
        done.set(i);
        index = Math.min(done.nextClearBit(0), steps.size());
        return true;
    }
}
