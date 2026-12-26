package com.exemplo.paivapack.core;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Os blazes do enigma, vistos a cada batida do jogo. Quem morreu nunca volta para a fila, mesmo que o nome dele demore a sumir. */
public final class BlazeWatch {
    /** @param stand o número do nome no jogo @param body o do blaze embaixo dele, ou 0 se não chegou @param alive falso se o corpo já está caindo */
    public record Seen(int stand, int body, boolean alive, String name, double y) { }

    /** Depois de tantas olhadas sem o corpo, o nome é só um resto. */
    static final int GONE = 3;
    /** Tantas olhadas sem chegar mais nenhum: estão todos aqui. */
    static final int CALM = 10;

    private final Map<Integer, Long> known = new HashMap<>();
    private final Set<Integer> bodied = new HashSet<>();
    private final Set<Integer> dead = new HashSet<>();
    private final Map<Integer, Integer> alone = new HashMap<>();
    /** O lado que a sala diz; nulo se ela não diz, e aí vale a altura deles. */
    private final Boolean room;
    private List<Integer> order = List.of();
    private boolean below;
    private int most;
    private int calm;

    public BlazeWatch() { this(null); }

    /** @param below verdadeiro se esta sala é a do poço, nulo se não se sabe */
    public BlazeWatch(Boolean below) { room = below; }

    public void look(List<Seen> now) {
        calm++;
        for (Seen s : now) if (s.body != 0 && !s.alive) dead.add(s.stand);
        List<Seen> left = now.stream().filter(this::counts).toList();
        // Vale o lado de quando havia mais deles: no fim, um só fora do lugar enganaria
        if (room != null) below = room;
        else if (left.size() > most) {
            most = left.size();
            below = BlazeOrder.below(left.stream().mapToDouble(Seen::y).toArray());
        }
        int[] by = BlazeOrder.of(below, left.stream().mapToLong(s -> known.get(s.stand)).toArray());
        order = Arrays.stream(by).mapToObj(i -> left.get(i).stand).toList();
    }

    private boolean counts(Seen s) {
        long health = BlazeOrder.health(s.name);
        if (health < 0 || dead.contains(s.stand)) return false;
        if (known.put(s.stand, health) == null) calm = 0;
        if (s.body != 0) {
            bodied.add(s.stand);
            alone.remove(s.stand);
            return true;
        }
        return !bodied.contains(s.stand) || alone.merge(s.stand, 1, Integer::sum) < GONE;
    }

    /** Os números dos nomes, na ordem de matar. */
    public List<Integer> order() { return order; }

    /** A vida cheia de um deles. */
    public long health(int stand) { return known.getOrDefault(stand, 0L); }

    /** Quantos já apareceram, vivos ou não. São sempre dez. */
    public int seen() { return known.size(); }

    /** Falso enquanto ainda estão chegando: um que falta pode ser o primeiro. */
    public boolean settled() { return calm >= CALM; }
}
