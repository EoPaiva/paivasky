package com.exemplo.paivapack.core;

/** A barra do boss só tem uma parte de 0 a 1; a vida inteira de cada um é conhecida. Números do NoammAddons (GPL-3.0). */
public final class BossBarText {
    private static final double MILLION = 1e6;

    private BossBarText() { }

    /** @param floor como em "F7" @return "250M/1B", ou nulo se este boss não é conhecido */
    public static String health(String name, String floor, double part) {
        if (floor.length() != 2) return null;
        boolean master = floor.charAt(0) == 'M';
        int number = floor.charAt(1) - '0';
        double all = 0;
        if (name.contains("The Watcher")) all = 8 + number;
        else if (number == 4 && name.contains("Thorn")) all = master ? 6 : 4;
        else if (number == 7) {
            if (name.contains("Maxor")) all = (master ? 800 : 100) * MILLION;
            else if (name.contains("Storm")) all = (master ? 1000 : 400) * MILLION;
            else if (name.contains("Goldor")) all = (master ? 1200 : 750) * MILLION;
            else if (name.contains("Necron")) all = (master ? 1400 : 1000) * MILLION;
        }
        return all == 0 ? null : SkyTime.number(all < 100 ? Math.ceil(all * part) : all * part) + "/" + SkyTime.number(all);
    }
}
