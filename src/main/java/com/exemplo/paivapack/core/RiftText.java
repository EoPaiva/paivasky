package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O que o Rift escreve na barra, no chat e nos itens. */
public final class RiftText {
    /** @param done de 0 a goal */
    public record Crux(String name, int done, int goal) {
        public boolean full() { return done >= goal; }
    }

    /** @param color nome que o jogo usa para o terminal */
    public record Terminal(String color, int rgb, double x, double y, double z) { }

    public static final int PUNCHES = 20;
    /** Onde ficam as seis efígies de sangue, na ordem em que o placar mostra. */
    public static final int[][] EFFIGIES = {{150, 79, 95}, {193, 93, 119}, {235, 110, 147}, {293, 96, 134}, {262, 99, 94}, {240, 129, 118}};
    public static final long EFFIGY_BACK = 20 * 60_000;
    public static final List<Terminal> TERMINALS = List.of(new Terminal("RED", 0xFF8A8A, -69, 65, -63), new Terminal("ORANGE", 0xFFC08A, -44, 71, -62),
            new Terminal("YELLOW", 0xFFE79A, -39, 71, -95), new Terminal("GREEN", 0x9BE8BF, -62, 71, -83), new Terminal("AQUA", 0x9FE3EE, -33, 70, -134.5),
            new Terminal("BLUE", 0x9DBBFF, -66.5, 72, -119), new Terminal("PURPLE", 0xC9B8FF, -89, 73, -115), new Terminal("PINK", 0xF5B3EC, -110, 73, -107));

    // O símbolo do tempo do Rift é o antigo ф ou o novo, da fonte do Hypixel
    private static final Pattern TIME = Pattern.compile("(?:(\\d{1,3})m ?)?(?:(\\d{1,4})s)? ?[\\uE020ф]");
    private static final Pattern MOTES = Pattern.compile("Motes: ([\\d,]+).*");
    private static final Pattern CRUX = Pattern.compile(".*?[IV\\d-]+\\s+(\\w+):\\s*(?:(MAXED)|(\\d{1,5})/(\\d{1,5})).*");
    private static final Pattern STACKS = Pattern.compile("You have (\\d) Grubber Stacks.*");
    private static final Pattern PUNCH = Pattern.compile("PUNCHCARD! You punched (?:\\[[^]]+] )?(\\w+) and both regained .*Rift Time!");
    private static final Pattern ARENA = Pattern.compile("⚠ Get back in the arena or you will DIE(!+) ⚠");
    private static final Pattern GROW = Pattern.compile("(B[acte]*) is growing into (B[acte]*)!");
    private static final Pattern TERMINAL = Pattern.compile("You've set the color of this terminal to (\\w+)!");
    private static final Pattern RACE = Pattern.compile("RIFT RACING Race finished in (\\d{1,3}):(\\d{2}\\.\\d{1,3})!.*");
    private static final Pattern COMBO = Pattern.compile(".*\\[([⬛⬜]+) x(\\d{1,4}) ([⬛⬜]+)].*");
    private static final List<String> SHY = List.of("I'm ugly! :(", "Eek!", "Don't look at me!", "Look away!");

    private RiftText() { }

    /** @return segundos que restam, ou -1 */
    public static int time(String bar) {
        for (Matcher m = TIME.matcher(bar); m.find();) {
            if (m.group(1) == null && m.group(2) == null) continue;
            return Digits.whole(m.group(1)) * 60 + Digits.whole(m.group(2));
        }
        return -1;
    }

    public static long motes(List<String> board) {
        for (String line : board) {
            Matcher m = MOTES.matcher(line.strip());
            if (m.matches()) return Digits.large(m.group(1));
        }
        return -1;
    }

    /** @param cells cada marca do placar: verdadeiro se está quebrada */
    public static List<Integer> standing(List<Boolean> cells) {
        List<Integer> up = new ArrayList<>();
        for (int i = 0; i < Math.min(cells.size(), EFFIGIES.length); i++) if (!cells.get(i)) up.add(i);
        return up;
    }

    public static List<Crux> cruxes(List<String> lore) {
        List<Crux> all = new ArrayList<>();
        for (String line : lore) {
            Matcher m = CRUX.matcher(line);
            if (m.matches()) all.add(m.group(2) != null ? new Crux(m.group(1), 1, 1) : new Crux(m.group(1), Digits.whole(m.group(3)), Math.max(1, Digits.whole(m.group(4)))));
        }
        return all;
    }

    /** @return quantos hambúrgueres já deram bônus, ou -1 */
    public static int stacks(String text) {
        Matcher m = STACKS.matcher(text.strip());
        return m.matches() ? Digits.whole(m.group(1)) : -1;
    }

    /** O que o NPC paga em Motes: cada hambúrguer do McGrubber vale mais 5%. */
    public static double price(double base, long stacks) { return base * (1 + 0.05 * stacks); }

    public static String punched(String text) {
        Matcher m = PUNCH.matcher(text.strip());
        return m.matches() ? m.group(1) : null;
    }

    /** @return milissegundos até morrer fora da arena, ou -1 */
    public static long arena(String text) {
        Matcher m = ARENA.matcher(text.strip());
        return m.matches() ? Math.max(0, 250L * (12 - m.group(1).length())) : -1;
    }

    /** O nome novo do Bacte: cada letra é uma fase. */
    public static String grows(String text) {
        Matcher m = GROW.matcher(text.strip());
        return m.matches() ? m.group(2) : null;
    }

    public static String terminal(String text) {
        Matcher m = TERMINAL.matcher(text.strip());
        return m.matches() ? m.group(1) : null;
    }

    /** @return milissegundos da corrida, ou -1 */
    public static long race(String text) {
        Matcher m = RACE.matcher(text.strip());
        return m.matches() ? Math.round((Digits.whole(m.group(1)) * 60 + Digits.real(m.group(2))) * 1000) : -1;
    }

    public static boolean shy(String name) { return SHY.contains(name.strip()); }

    /** @return {acertos, combo} do Sun Gecko, ou nulo */
    public static int[] combo(String bar) {
        Matcher m = COMBO.matcher(bar);
        if (!m.matches()) return null;
        return new int[] {(int) (m.group(1) + m.group(3)).chars().filter(c -> c == '⬛').count(), Digits.whole(m.group(2))};
    }

    public static Terminal nearest(double x, double y, double z, double within) {
        Terminal best = null;
        for (Terminal t : TERMINALS) {
            double away = Math.sqrt((t.x - x) * (t.x - x) + (t.y - y) * (t.y - y) + (t.z - z) * (t.z - z));
            if (away >= within) continue;
            within = away;
            best = t;
        }
        return best;
    }

    /**
     * O menu do Kloon: a resposta de cada linha está no topo, e o botão da linha i fica na diagonal.
     * @param names o nome em cada espaço do menu
     * @param answers as cinco respostas, lidas quando o menu abriu
     * @return pares {espaço, 1 se o botão já está certo, 0 se ainda não, 2 se é o nome que falta}
     */
    public static List<int[]> hack(List<String> names, List<String> answers) {
        List<int[]> marks = new ArrayList<>();
        for (int row = 0; row < answers.size(); row++) {
            int button = 11 + 10 * row;
            if (button >= names.size() || answers.get(row).isEmpty()) continue;
            boolean right = names.get(button).equals(answers.get(row));
            marks.add(new int[] {button, right ? 1 : 0});
            for (int s = row * 9 + 9; s < Math.min(row * 9 + 18, names.size()); s++) {
                if (s != button && !right && names.get(s).equals(answers.get(row))) marks.add(new int[] {s, 2});
            }
        }
        return marks;
    }
}
