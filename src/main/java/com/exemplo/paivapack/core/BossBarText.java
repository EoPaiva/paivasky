package com.exemplo.paivapack.core;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A barra do boss só tem uma parte de 0 a 1; a vida inteira de cada um é conhecida. Números do NoammAddons (GPL-3.0). */
public final class BossBarText {
    private static final double MILLION = 1e6;

    /** Só maiúsculas: a fala de um jogador, com nick ou cargo na frente, não vale. */
    private static final Pattern DOWN = Pattern.compile("([A-Z][A-Z' ]*) DOWN!");
    private static final Pattern DEFEATED = Pattern.compile("☠ Defeated (.+) in \\d+[hms].*");
    private static final Pattern BOSS = Pattern.compile("(?i)dragon|watcher|bonzo|scarf|professor|thorn|livid|sadan|maxor|storm|goldor|necron|wither king|arachne|broodmother"
            + "|bladesoul|ashfang|magma boss|magma cube|barbarian duke|mage outlaw|vanquisher|protector|horseman|kuudra");

    private BossBarText() { }

    /** Os bosses que a mensagem diz que morreram, em minúsculas. */
    public static List<String> dead(String chat) {
        String text = chat.strip();
        Matcher m = DOWN.matcher(text);
        if (!m.matches()) m = DEFEATED.matcher(text);
        if (!m.matches()) return List.of();
        return Arrays.stream(m.group(1).toLowerCase(Locale.ROOT).split(",? and |, ")).map(n -> n.replaceFirst("^the ", "").strip()).filter(n -> n.length() > 2).toList();
    }

    /** O dragão do End pode ter só "Dragon" na barra, sem o tipo. */
    public static boolean of(String bar, String dead) {
        String name = bar.toLowerCase(Locale.ROOT);
        return name.contains(dead) || dead.endsWith("dragon") && name.contains("dragon");
    }

    /** Uma barra vazia só é de um morto se for de um boss: objetivos e eventos também começam em zero. */
    public static boolean boss(String bar) { return BOSS.matcher(bar).find(); }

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
