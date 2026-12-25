package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;

/** Um item que o jogador está juntando material para fabricar. */
public final class CraftGoal {
    public static final int MOST = 64;
    public String id = "";
    public int amount = 1;
    /** Os ingredientes em que o jogador trocou a escolha do mod entre comprar e fabricar. */
    public List<String> turned = new ArrayList<>();

    CraftGoal() { }

    public CraftGoal(String id) { this.id = id; }

    public void turn(String part) { if (!turned.remove(part)) turned.add(part); }

    boolean fix() {
        if (id == null || !Cofl.known(id)) return false;
        amount = Math.clamp(amount, 1, MOST);
        if (turned == null) turned = new ArrayList<>();
        turned.removeIf(t -> t == null);
        return true;
    }
}
