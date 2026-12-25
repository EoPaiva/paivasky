package com.exemplo.paivapack.core;

/** Há quantos dias do Minecraft, de 20 minutos cada, um lobby está aberto. É o "Day" do F3. */
public final class LobbyDay {
    /** Nas Crystal Hollows: a partir daqui ninguém mais entra. Segundo a wiki do Hypixel SkyBlock. */
    public static final int LOCKS = 19;
    /** E aqui o lobby fecha, com quem estiver dentro. */
    public static final int CLOSES = 35;
    /** Mais que isto, três semanas sem reiniciar, não é a idade de um lobby. */
    private static final int MOST = 1500;

    private LobbyDay() { }

    /** @return o dia, ou -1 se o relógio não serve */
    public static int day(long ticks) { return ticks <= 0 || ticks / SkyHour.DAY > MOST ? -1 : (int) (ticks / SkyHour.DAY); }

    /** Quanto falta para um dia começar, em milésimos. Zero se já começou. */
    public static long until(int day, long ticks) { return Math.max(0, ((long) day * SkyHour.DAY - ticks) * 50); }
}
