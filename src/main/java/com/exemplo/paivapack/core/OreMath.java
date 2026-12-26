package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Qual bloco rende mais por hora, contando os vizinhos que quebram junto pelo Mining Spread (nas gemas, Gemstone Spread).
 * O jogo não explica quais vizinhos são. A regra vem de quebras gravadas no Hypixel: só o mesmo minério, só quem encosta no ar,
 * no máximo um bloco acima ou abaixo, nunca abaixo dos pés de quem minera na altura deles para cima, e o anel mais perto primeiro.
 */
public final class OreMath {
    /** Além deste anel nada quebrou junto. */
    public static final int RINGS = 3;
    /** Tiques entre um bloco e outro, com a mira já no lugar. */
    private static final double PAUSE = 3;
    /** Tiques por radiano de giro, depois do primeiro pedaço, que não custa nada. */
    private static final double TURN = 10.8;
    private static final double FREE = Math.toRadians(30);
    private static final double FASTEST = 4;
    private static final Pattern STAT = Pattern.compile("(Mining Spread|Gemstone Spread|Mining Speed):?\\s*[^\\p{L}\\d\\s+]{0,3}\\s*([\\d,]+(?:\\.\\d+)?)");

    private OreMath() { }

    /** O que há em volta, em blocos do mundo. */
    public interface Rock {
        /** O minério deste lugar; zero se não é minério. */
        int ore(int x, int y, int z);

        /** Se algum lado dele encosta no ar. */
        boolean open(int x, int y, int z);
    }

    /** Os vizinhos que podem quebrar junto, do anel mais perto ao mais longe. @param feet a altura exata dos pés */
    public static List<List<int[]>> rings(Rock rock, int x, int y, int z, double feet) {
        int ore = rock.ore(x, y, z);
        List<List<int[]>> all = new ArrayList<>();
        for (int ring = 1; ring <= RINGS; ring++) {
            List<int[]> here = new ArrayList<>();
            for (int dx = -ring; dx <= ring; dx++) for (int dz = -ring; dz <= ring; dz++) for (int dy = -1; dy <= 1; dy++) {
                if (Math.max(Math.max(Math.abs(dx), Math.abs(dz)), Math.abs(dy)) != ring || y >= feet && y + dy < feet) continue;
                if (rock.ore(x + dx, y + dy, z + dz) == ore && rock.open(x + dx, y + dy, z + dz)) here.add(new int[] {x + dx, y + dy, z + dz});
            }
            all.add(here);
        }
        return all;
    }

    /** Quantos blocos a mais em média: cada 100 é um garantido, e o resto é a chance de mais um. @param free quantos vizinhos podem quebrar */
    public static double extra(double spread, int free) {
        int sure = (int) (spread / 100);
        double chance = spread / 100 - sure;
        return Math.min(sure, free) * (1 - chance) + Math.min(sure + 1, free) * chance;
    }

    /** Os que mais devem quebrar junto: anéis inteiros, porque dentro de um anel a chance é igual. */
    public static List<int[]> likely(List<List<int[]>> rings, double spread) {
        List<int[]> all = new ArrayList<>();
        int most = (int) Math.ceil(spread / 100);
        for (List<int[]> ring : rings) if (all.size() < most) all.addAll(ring);
        return all;
    }

    /** Tiques para quebrar. @param strength a dureza do bloco */
    public static double ticks(double strength, double speed) {
        return speed > 60 * strength ? 1 : Math.max(FASTEST, Math.round(30 * strength / Math.max(1, speed)));
    }

    /** Blocos por hora se todos fossem como este. @param turn quanto a mira precisa girar até ele, em radianos */
    public static double perHour(double blocks, double ticks, double turn) {
        return blocks * 72_000 / (ticks + PAUSE + TURN * Math.max(0, turn - FREE));
    }

    /** O valor de um atributo em uma linha do Tab ou do menu de atributos; negativo se ela não fala dele. */
    public static double stat(String line, String name) {
        Matcher m = STAT.matcher(line);
        while (m.find()) if (m.group(1).equals(name)) return Digits.real(m.group(2).replace(",", ""));
        return -1;
    }
}
