package com.exemplo.paivapack.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Os últimos segundos do jogo, já comprimidos, só na memória. */
public final class ClipRing {
    /** @param at o relógio do computador em milissegundos, que nunca volta @param key dá para começar a ver daqui */
    public record Frame(byte[] data, long at, boolean key) { }

    private final Deque<Frame> frames = new ArrayDeque<>();
    private final long most;
    private long bytes;

    /** @param most o máximo de bytes guardados */
    public ClipRing(long most) { this.most = most; }

    /** @param since o que veio antes disto não serve mais */
    public void add(Frame f, long since) {
        frames.addLast(f);
        bytes += f.data.length;
        while (frames.size() > 1 && (bytes > most || spare(since))) bytes -= frames.pollFirst().data.length;
        while (!frames.isEmpty() && !frames.peekFirst().key) bytes -= frames.pollFirst().data.length;
    }

    /** O primeiro trecho inteiro já passou: há outro começo antes do instante pedido. */
    private boolean spare(long since) {
        boolean first = true;
        for (Frame f : frames) {
            if (!first && f.key) return f.at <= since;
            first = false;
        }
        return false;
    }

    /** Do começo utilizável mais perto de "from" até "to". */
    public List<Frame> cut(long from, long to) {
        List<Frame> out = new ArrayList<>();
        for (Frame f : frames) {
            if (f.at > to) break;
            if (f.key && f.at <= from) out.clear();
            if (out.isEmpty() && !f.key) continue;
            out.add(f);
        }
        return out;
    }

    public void clear() {
        frames.clear();
        bytes = 0;
    }

    public long bytes() { return bytes; }

    /** O instante mais antigo guardado, ou -1. */
    public long first() { return frames.isEmpty() ? -1 : frames.peekFirst().at; }

    public long last() { return frames.isEmpty() ? -1 : frames.peekLast().at; }
}
