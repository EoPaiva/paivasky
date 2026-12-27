package com.exemplo.paivapack.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** As travadas curtas, de menos de cinco segundos, e de quem é a culpa de cada uma. Tempos em milissegundos. */
public final class Hitches {
    public enum Cause { MEMORY, ARRIVAL, SERVER, GAME }

    /** @param at quando acabou @param where a ilha */
    public record Hit(long at, long took, Cause cause, String where) { }

    /** @param times quantas @param took quanto somaram */
    public record Sum(int times, long took) { }

    /** Menos que isto não se sente: são 7 quadros por segundo em um quadro só. */
    public static final long FELT = 150;
    /** O servidor fala uma vez por segundo; uma demora pequena é a internet. */
    static final long SILENT = 1000;
    /** Ao chegar em uma ilha o jogo carrega tudo de uma vez. */
    static final long LOADING = 5000;
    private static final int KEEP = 1000;

    private final Deque<Hit> hits = new ArrayDeque<>();
    private long arrived = Long.MIN_VALUE / 2;

    /** O jogador chegou em outro mundo. */
    public void arrive(long now) { arrived = now; }

    /** Um quadro foi desenhado. @param cleaned quanto o Java parou para limpar a memória nesse meio tempo */
    public void frame(long now, long took, long cleaned, String where) {
        if (took < FELT) return;
        add(new Hit(now, took, cleaned * 2 >= took ? Cause.MEMORY : now - took - arrived < LOADING ? Cause.ARRIVAL : Cause.GAME, where));
    }

    /** O servidor voltou a falar. @param took quanto ele ficou quieto além do normal */
    public void server(long now, long took, String where) {
        if (took < SILENT) return;
        // Com o jogo parado, o aviso do servidor também é lido tarde: a culpa não é dele
        for (Hit h : hits) if (h.cause != Cause.SERVER && h.at >= now - took - SILENT && h.took * 2 >= took) return;
        add(new Hit(now, took, Cause.SERVER, where));
    }

    private void add(Hit h) {
        hits.addLast(h);
        if (hits.size() > KEEP) hits.removeFirst();
    }

    private List<Hit> since(long from) { return hits.stream().filter(h -> h.at >= from).toList(); }

    /** Quanto cada causa tomou, da pior para a menor. */
    public List<Map.Entry<Cause, Sum>> causes(long from) {
        Map<Cause, Sum> all = new EnumMap<>(Cause.class);
        for (Hit h : since(from)) all.merge(h.cause, new Sum(1, h.took), (a, b) -> new Sum(a.times + b.times, a.took + b.took));
        List<Map.Entry<Cause, Sum>> sorted = new ArrayList<>(all.entrySet());
        sorted.sort(Comparator.comparingLong(e -> -e.getValue().took()));
        return sorted;
    }

    /** As piores, da maior para a menor. */
    public List<Hit> worst(long from, int many) {
        return since(from).stream().sorted(Comparator.comparingLong(h -> -h.took())).limit(many).toList();
    }
}
