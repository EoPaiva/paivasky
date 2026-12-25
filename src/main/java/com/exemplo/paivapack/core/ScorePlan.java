package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.ArrayList;
import java.util.List;

/**
 * O caminho mais curto até a nota, contando que as salas que faltam vão ficar limpas.
 *
 * @param secrets quantos secrets ainda faltam
 * @param possible falso quando nem fazendo tudo dá mais
 */
public record ScorePlan(int goal, int secrets, int crypts, boolean mimic, boolean possible) {
    /**
     * @param base    pontos já certos, sem os de secrets: salas, enigmas, mortes, tempo e bônus
     * @param found   secrets achados
     * @param percent quanto isso é do total, de 0 a 100
     * @param need    a porcentagem que o andar pede
     */
    public record Facts(int base, int found, double percent, int need, int crypts, boolean mimicLeft) { }

    /** @return nulo enquanto o jogo não disse quantos secrets existem */
    public static ScorePlan of(Facts f, int goal) {
        if (f.found == 0 || f.percent <= 0) return null;
        double each = f.percent / f.found;
        int all = (int) Math.ceil(f.need / each - 1e-6);
        int score = f.base + points(f.percent, f.need);
        int crypts = 0;
        boolean mimic = false;
        if (score < goal && f.mimicLeft) {
            mimic = true;
            score += 2;
        }
        while (score < goal && f.crypts + crypts < 5) {
            crypts++;
            score++;
        }
        int without = score - points(f.percent, f.need);
        int secrets = 0;
        while (without + points(f.percent + secrets * each, f.need) < goal && f.found + secrets < all) secrets++;
        return new ScorePlan(goal, secrets, crypts, mimic, without + points(f.percent + secrets * each, f.need) >= goal);
    }

    static int points(double percent, int need) { return (int) (40 * Math.min(need, percent + 1e-6) / need); }

    public boolean done() { return possible && secrets == 0 && crypts == 0 && !mimic; }

    /** "3 secrets, 2 criptas", ou vazio quando não falta nada. */
    public String text() {
        List<String> parts = new ArrayList<>();
        if (secrets > 0) parts.add(secrets + (secrets == 1 ? " secret" : " secrets"));
        if (crypts > 0) parts.add(crypts + t(crypts == 1 ? " cripta" : " criptas", crypts == 1 ? " crypt" : " crypts"));
        if (mimic) parts.add("Mimic");
        return String.join(", ", parts);
    }
}
