package com.exemplo.paivapack.core;

/** Os passos do Fire Freeze Staff, em ticks do servidor: assim a conta não erra quando ele trava. */
public final class FreezeClock {
    /** WAIT: ainda não. USE: agora. CHARGE: usado, vai congelar. FROZEN: congelado. */
    public enum Step { WAIT, USE, CHARGE, FROZEN }

    /** @param left quantos ticks faltam para o próximo passo, de {@code all} */
    public record State(Step step, long left, long all) {
        public String seconds() { return left / 20 + "." + left % 20 / 2 + "s"; }
    }

    private static final String WEAKNESS = "[BOSS] The Professor: Oh? You found my Guardians' one weakness?";
    private static final long CHARGE = 100;
    private static final long FROZEN = 200;
    /** O som do gelo só é o deste círculo perto da hora dele. */
    private static final long LEAST = 70;
    private static final long NEVER = Long.MIN_VALUE / 2;

    private long heard = NEVER;
    private long placed = NEVER;
    private long froze = NEVER;

    /** @param line do chat, sem cores */
    public void hear(String line, long now) { if (line.strip().equals(WEAKNESS)) heard = now; }

    /** O texto do gasto de mana fica alguns segundos na barra; o círculo é um só. */
    public void used(long now) {
        if (now < placed + CHARGE) return;
        placed = now;
        froze = now + CHARGE;
    }

    /** O som de quando congela, que vale mais que a conta. */
    public void rang(long now) { if (now >= placed + LEAST && now < froze) froze = now; }

    public void clear() { heard = placed = froze = NEVER; }

    /** @param wait quantos ticks depois da fala do Professor é a hora de usar @return nulo se não há nada */
    public State at(long now, long wait) {
        if (heard > placed) {
            if (now < heard + wait) return new State(Step.WAIT, heard + wait - now, wait);
            if (now < heard + wait + CHARGE) return new State(Step.USE, heard + wait + CHARGE - now, CHARGE);
        }
        if (now < froze) return new State(Step.CHARGE, froze - now, CHARGE);
        if (now < froze + FROZEN) return new State(Step.FROZEN, froze + FROZEN - now, FROZEN);
        return null;
    }
}
