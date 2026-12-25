package com.exemplo.paivapack.core;

/** Um cliente de carry: quantas ele pediu, quantas já foram e quanto pagou. */
public final class Carry {
    public static final int MOST = 999;
    public String name = "";
    public int asked = 1;
    public int done;
    /** Por vez; zero se não foi combinado. */
    public double price;
    public double paid;

    Carry() { }

    public Carry(String name, int asked, double price) {
        this.name = name;
        this.asked = asked;
        this.price = price;
    }

    public boolean finished() { return done >= asked; }

    public double cost() { return price * asked; }

    /** Quanto ainda falta pagar; nunca negativo. */
    public double owes() { return Math.max(0, cost() - paid); }

    boolean fix() {
        if (name == null || !name.matches("\\w{1,16}")) return false;
        asked = Math.clamp(asked, 1, MOST);
        done = Math.clamp(done, 0, MOST);
        if (!(price >= 0) || Double.isInfinite(price)) price = 0;
        if (!(paid >= 0) || Double.isInfinite(paid)) paid = 0;
        return true;
    }
}
