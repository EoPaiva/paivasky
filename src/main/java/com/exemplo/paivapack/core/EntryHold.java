package com.exemplo.paivapack.core;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** Por quem esperar antes de entrar em outra partida: quem pediu pausa, quem ainda não chegou e quem não tem o ticket. */
public final class EntryHold {
    private static final Pattern PAUSE = Pattern.compile("[!.]?(?:dt|downtime|pausa)\\b.*", Pattern.CASE_INSENSITIVE);
    private static final Set<String> BACK = Set.of("r", "rr", "rdy", "ready", "back", "pronto", "pronta", "voltei", "bora", "!r", "!ready", "!pronto");
    private static final Pattern TICKET = Pattern.compile("(?:(?:basic |first[- ]class )?ticket earned|ticket|(?:i )?got (?:my |a |the )?(?:basic |first[- ]class )?ticket|(?:peguei|tenho) (?:o )?(?:meu )?ticket|ticket garantido)[!.]*",
            Pattern.CASE_INSENSITIVE);

    private final Set<String> paused = new LinkedHashSet<>();
    private final Set<String> tickets = new LinkedHashSet<>();
    /** Quem ainda não disse que tem o ticket deste concurso. */
    private final Set<String> owed = new LinkedHashSet<>();
    private long window = -1;
    private boolean told;

    /** @param text o que a pessoa escreveu no grupo @param contest o concurso de agora */
    public void heard(String who, String text, long contest) {
        String name = who.toLowerCase(Locale.ROOT), said = text.strip();
        if (PAUSE.matcher(said).matches()) paused.add(name);
        else if (BACK.contains(said.toLowerCase(Locale.ROOT))) paused.remove(name);
        if (!TICKET.matcher(said).matches()) return;
        paused.remove(name);
        owed.remove(name);
        turn(contest);
        tickets.add(name);
    }

    private void turn(long contest) {
        if (contest == window) return;
        window = contest;
        tickets.clear();
        told = false;
    }

    /** Uma vez por concurso, quando o jogador e todos os outros já têm. @param others o grupo sem o jogador */
    public boolean ready(long contest, Collection<String> others, boolean mine) {
        turn(contest);
        if (told || !mine || others.isEmpty() || !others.stream().allMatch(o -> tickets.contains(o.toLowerCase(Locale.ROOT)))) return false;
        return told = true;
    }

    /** O concurso começou, e o jogador lidera o grupo. */
    public void owe(Collection<String> others) { others.forEach(o -> owed.add(o.toLowerCase(Locale.ROOT))); }

    /** O concurso acabou, ou o jogador decidiu não esperar por ele. */
    public void forgive() { owed.clear(); }

    /**
     * @param present quem está neste servidor, em minúsculas; nulo quando não se espera por quem está fora
     * @param pauses  se quem pediu pausa segura a entrada
     * @return os nomes de quem falta esperar
     */
    public List<String> waiting(Collection<String> others, Set<String> present, boolean pauses) {
        return others.stream().filter(o -> {
            String name = o.toLowerCase(Locale.ROOT);
            return owed.contains(name) || pauses && paused.contains(name) || present != null && !present.contains(name);
        }).toList();
    }

    /** Outra partida começou: quem pediu pausa já voltou. */
    public void clear() { paused.clear(); }
}
