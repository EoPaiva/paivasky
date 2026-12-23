package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

/** O peixe dourado pode vir entre 8 e 12 minutos de pesca na lava, e some se ninguém mexe com ele por um minuto. */
public final class GoldenFish {
    private static final long EARLIEST = 8 * 60_000;
    private static final long LATEST = 12 * 60_000;
    private static final long LEAVES = 60_000;
    /** Sem arremessar por este tempo, a contagem do jogo recomeça. */
    private static final long GIVE_UP = 3 * 60_000;
    private static final long NONE = -1;

    private long start = NONE;
    private long lastCast = NONE;
    private long leaves = NONE;
    private int hits;
    private boolean weak;

    public void cast(long now) {
        if (start == NONE || now - lastCast > GIVE_UP) start = now;
        lastCast = now;
    }

    public void message(String text, long now) {
        if (text.startsWith("You spot a Golden Fish surface")) {
            hits = 0;
            weak = false;
            leaves = now + LEAVES;
        } else if (text.startsWith("The Golden Fish escapes your hook")) {
            hits++;
            leaves = now + LEAVES;
        } else if (text.startsWith("The Golden Fish is weak")) {
            weak = true;
            leaves = now + LEAVES;
        } else if (text.startsWith("The Golden Fish swims back") || text.contains("TROPHY FISH! You caught") && text.contains("Golden Fish")) {
            leaves = NONE;
            start = now;
            lastCast = now;
        }
    }

    public boolean here(long now) { return leaves != NONE && now < leaves; }

    /** Nulo se o jogador não está pescando. */
    public String text(long now) {
        if (here(now)) {
            if (weak) return t("PUXE AGORA!", "REEL IN NOW!");
            String left = SkyTime.clock(leaves - now);
            return hits == 0 ? t("apareceu! ", "it is here! ") + left
                    : t("fraco ", "weak ") + hits + t("/3, some em ", "/3, leaves in ") + left;
        }
        if (start == NONE || now - lastCast > GIVE_UP) return null;
        long time = now - start;
        if (time < EARLIEST) return t("pode vir em ", "may come in ") + SkyTime.clock(EARLIEST - time);
        return "chance " + Math.min(100, (time - EARLIEST) * 100 / (LATEST - EARLIEST)) + "%";
    }
}
