package com.exemplo.paivasky.servidor;

/** Um pedido que não deu certo, com o código que o mod entende. */
final class Answer extends Exception {
    static final int MISSING = 404;
    static final int BUSY = 429;
    static final int BROKEN = 502;
    /** A chave do servidor falta ou não vale mais. */
    static final int CLOSED = 503;

    final int status;

    Answer(int status, String text) {
        super(text, null, false, false);
        this.status = status;
    }
}
