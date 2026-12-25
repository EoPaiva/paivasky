package com.exemplo.paivapack.core;

/**
 * Qual é o Livid certo: o da cor da lã do teto. Antes de os falsos aparecerem a lã ainda pode ser a de outra luta, por isso
 * ela só vale depois de mudar, da cegueira do começo ou de os falsos estarem ali há um tempo. O tempo é em ticks do servidor.
 */
public final class LividWatch {
    private static final String START = "[BOSS] Livid: Welcome, you've arrived right on time. I am Livid, the Master of Shadows.";
    /** Quanto ele fica sem tomar dano depois da fala. */
    public static final long SAFE = 340;
    private static final long BLIND = 40;
    private static final long CROWD = 60;
    private static final int MANY = 3;
    private static final long NEVER = Long.MIN_VALUE / 2;

    private long opens = NEVER;
    private long blind = NEVER;
    private long crowd = NEVER;
    private boolean changed;
    private String wool = "";
    private String told = "";

    public void clear() {
        opens = blind = crowd = NEVER;
        changed = false;
        wool = told = "";
    }

    /** @param line do chat, sem cores */
    public void hear(String line, long now) { if (line.strip().equals(START)) opens = now + SAFE; }

    /** A lã do teto virou outra. */
    public void changed(String livid) {
        wool = livid;
        changed = true;
    }

    /**
     * @param ceiling de quem é a cor da lã lida agora, ou vazio
     * @param shadows quantos Livids há por perto
     * @return de quem é a cor, ou vazio enquanto não dá para confiar
     */
    public String look(String ceiling, boolean blinded, int shadows, long now) {
        if (blinded && blind == NEVER) blind = now;
        if (shadows < MANY) crowd = NEVER;
        else if (crowd == NEVER) crowd = now;
        if (!changed) wool = ceiling;
        boolean sure = changed || blind != NEVER && now - blind >= BLIND || crowd != NEVER && now - crowd >= CROWD;
        return sure ? wool : "";
    }

    /** Verdadeiro uma vez por resposta: na primeira, e de novo se ela mudar. */
    public boolean news(String livid) {
        if (livid.isEmpty() || livid.equals(told)) return false;
        told = livid;
        return true;
    }

    /** Quantos ticks faltam para ele tomar dano, ou zero. */
    public long safe(long now) { return Math.max(0, opens - now); }
}
