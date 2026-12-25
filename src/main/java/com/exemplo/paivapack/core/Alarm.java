package com.exemplo.paivapack.core;

/** Um lembrete que o jogador pediu. Continua valendo depois de fechar o jogo. */
public final class Alarm {
    public long at;
    public String text = "";

    Alarm() { }

    public Alarm(long at, String text) {
        this.at = at;
        this.text = text;
    }
}
