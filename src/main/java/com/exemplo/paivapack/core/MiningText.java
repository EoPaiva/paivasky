package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Mensagens e placar das minas. */
public final class MiningText {
    private static final Pattern POWDER = Pattern.compile("\\s+(Mithril|Gemstone|Glacite) Powder x([\\d,]+)");
    private static final Pattern READY = Pattern.compile("(Mining Speed Boost|Pickobulus|Maniac Miner|Gemstone Infusion|Hazardous Miner|"
            + "Anomalous Desire|Sheer Force|Tunnel Vision|Guided Sheep) is now available!");
    private static final Pattern FETCHUR = Pattern.compile("\\[NPC] Fetchur: (?:its|theyre) (.+)");
    private static final Pattern PUZZLER = Pattern.compile("\\[NPC] Puzzler: ([▲▶◀▼]{10})");
    private static final Pattern COLD = Pattern.compile("Cold: -?(\\d+)");
    private static final Pattern HEAT = Pattern.compile("Heat: (\\d+)");
    /** Começo da mensagem do jogo e o aviso, em português e inglês. */
    private static final String[][] ALERTS = {
            {"A Golden Goblin has spawned!", "Goblin dourado!", "Golden Goblin!"},
            {"A Diamond Goblin has spawned!", "Goblin de diamante!", "Diamond Goblin!"},
            {"WOW! You found a Glacite Mineshaft portal!", "Portal do Mineshaft!", "Mineshaft portal!"},
            {"EXCAVATOR! You found a Suspicious Scrap!", "Suspicious Scrap!", "Suspicious Scrap!"}};
    /** O que o Fetchur diz e o item que ele quer: português e o nome no jogo. */
    private static final String[][] ANSWERS = {
            {"yellow and see through", "Vidro amarelo", "Yellow Stained Glass"},
            {"circular and sometimes moves", "Bússola", "Compass"},
            {"expensive minerals", "Mithril", "Mithril"},
            {"useful during celebrations", "Fogo de artifício", "Firework Rocket"},
            {"hot and gives energy", "Café", "Cheap, Decent or Black Coffee"},
            {"tall and can be opened", "Porta de madeira ou de ferro", "Door"},
            {"brown and fluffy", "Pé de coelho", "Rabbit's Foot"},
            {"explosive but more than usual", "Superboom TNT", "Superboom TNT"},
            {"wearable and grows", "Abóbora", "Pumpkin"},
            {"shiny and makes sparks", "Isqueiro", "Flint and Steel"},
            {"green and some dudes trade stuff for it", "Esmeralda", "Emerald"},
            {"red and soft", "Lã vermelha", "Red Wool"}};

    private static final Pattern EVENT = Pattern.compile("\\s+(2X POWDER|RAFFLE|GONE WITH THE WIND|BETTER TOGETHER|MITHRIL GOURMAND|GOBLIN RAID) (STARTED|ENDED)!");
    private static final Pattern MALL = Pattern.compile("New buff: (?:Gain )?(.+(?:Mining Speed|Mining Fortune|Powder while mining|Ability cooldowns|Goblins|Titanium drops))\\.?");
    private static final Pattern LOOT = Pattern.compile("    (?:\\P{ASCII} )?([A-Z].*?)(?: x([\\d,]+))?");
    private static final Pattern TANK = Pattern.compile("Fuel: [\\d,]+/([\\d,.]+)([kM]?)");

    private MiningText() { }

    /** O que esta mensagem conta para o lucro da mineração, ou nulo. */
    public static String counted(String message) {
        String text = message.strip();
        if (text.contains("Commission Complete!") && !text.contains(": ")) return "commission";
        if (text.equals("CHEST LOCKPICKED")) return "chest";
        if (text.matches("(LAPIS|UMBER|TUNGSTEN|VANGUARD) CORPSE LOOT!")) return "corpse";
        if (text.startsWith("CRYSTAL NUCLEUS LOOT BUNDLE")) return "nucleus";
        if (text.startsWith("WOW! You found a Glacite Mineshaft portal!")) return "portal";
        return text.matches("A (Golden|Diamond) Goblin has spawned!") ? "goblin" : null;
    }

    /** Um item de baú de tesouro, ou nulo. */
    public static Map.Entry<String, Integer> loot(String message) {
        Matcher m = LOOT.matcher(message.stripTrailing());
        return m.matches() ? Map.entry(m.group(1), m.group(2) == null ? 1 : Digits.whole(m.group(2))) : null;
    }

    /** Quanto cabe no tanque da broca, segundo a descrição. */
    public static double tank(List<String> lore) {
        for (String line : lore) {
            Matcher m = TANK.matcher(line);
            if (m.find()) return Digits.real(m.group(1)) * (m.group(2).equals("k") ? 1e3 : m.group(2).equals("M") ? 1e6 : 1);
        }
        return 0;
    }

    /** O bônus do dia do Sky Mall, ou nulo. */
    public static String mall(String message) {
        Matcher m = MALL.matcher(message.strip());
        return m.matches() ? m.group(1) : null;
    }

    /** O Sky Mall de hoje traz dez vezes mais goblins dourados e de diamante. */
    public static boolean goblins(String message) {
        String today = mall(message);
        return today != null && today.contains("Goblins");
    }

    /** Tipo e quantidade de pó de um baú, ou nulo. */
    public static Map.Entry<String, Integer> powder(String message) {
        Matcher m = POWDER.matcher(message);
        return m.matches() ? Map.entry(m.group(1), Digits.whole(m.group(2))) : null;
    }

    public static String alert(String message) {
        String text = message.strip();
        for (String[] a : ALERTS) if (text.startsWith(a[0])) return t(a[1], a[2]);
        if (text.matches("[^:]+ Commission Complete! Visit the King.*")) return t("Comissão pronta!", "Commission complete!");
        if (text.startsWith("You hear the sound of something approaching")) return t("Verme chegando!", "Worm coming!");
        Matcher event = EVENT.matcher(message.stripTrailing());
        if (event.matches()) {
            String name = event.group(1).charAt(0) + event.group(1).substring(1).toLowerCase();
            return name + (event.group(2).equals("STARTED") ? t(" começou", " started") : t(" acabou", " ended"));
        }
        Matcher ready = READY.matcher(text);
        return ready.matches() ? ready.group(1) + t(" voltou", " is ready") : null;
    }

    public static String fetchur(String message) {
        Matcher m = FETCHUR.matcher(message.strip());
        if (!m.matches()) return null;
        for (String[] a : ANSWERS) if (a[0].equals(m.group(1))) return a[1].equals(a[2]) ? a[2] : t(a[1] + " (" + a[2] + ")", a[2]);
        return null;
    }

    /** O bloco que o Puzzler quer que seja minerado, ou nulo. */
    public static int[] puzzler(String message) {
        Matcher m = PUZZLER.matcher(message.strip());
        if (!m.matches()) return null;
        int[] at = {181, 195, 135};
        for (char c : m.group(1).toCharArray()) {
            switch (c) {
                case '▲' -> at[2]++;
                case '▼' -> at[2]--;
                case '◀' -> at[0]++;
                default -> at[0]--;
            }
        }
        return at;
    }

    public static int cold(List<String> board) { return number(COLD, board); }

    public static int heat(List<String> board) { return number(HEAT, board); }

    private static int number(Pattern pattern, List<String> board) {
        for (String line : board) {
            Matcher m = pattern.matcher(line);
            if (m.find()) return Digits.whole(m.group(1));
        }
        return 0;
    }
}
