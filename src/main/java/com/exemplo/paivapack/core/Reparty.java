package com.exemplo.paivapack.core;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Desfaz o grupo e chama todo mundo de volta; e, para quem foi chamado, volta ao grupo do mesmo líder. */
public final class Reparty {
    /** Como acabou o pedido de refazer o grupo. */
    public enum End { NONE, ALONE, NOT_LEADER, SILENCE }

    private static final Pattern PEOPLE = Pattern.compile("Party (Leader|Moderators|Members): (.+)");
    private static final Pattern NOBODY = Pattern.compile("You are not (?:currently )?in a party.*");
    private static final Pattern DISBANDED = Pattern.compile("(?:\\[[^]]+] )?(\\w{1,16}) has disbanded the party!");
    private static final Pattern INVITED = Pattern.compile("(?:\\[[^]]+] )?(\\w{1,16}) has invited you to join their party!");
    /** A lista vem em várias mensagens seguidas; quando para de vir, acabou. */
    private static final long QUIET = 400;
    private static final long SILENCE = 5000;
    /** Tempo entre um comando e o outro, para o servidor não reclamar. */
    private static final long GAP = 600;
    /** Um convite do mesmo líder depois disso já é outra história. */
    private static final long BACK = 60_000;

    private final Set<String> others = new LinkedHashSet<>();
    private final Deque<String> commands = new ArrayDeque<>();
    private String leader;
    private long asked = -1;
    private long heard;
    private long sent;
    private End end = End.NONE;
    private String gone;
    private long goneAt;

    public boolean busy() { return asked >= 0 || !commands.isEmpty(); }

    /** Começa: quem chama manda "/p list" logo depois. */
    public void ask(long now) {
        others.clear();
        commands.clear();
        leader = null;
        asked = heard = now;
        end = End.NONE;
    }

    /** @param trusted se este líder já era de confiança antes desta mensagem; o convite de um desconhecido nunca é aceito sozinho */
    public void hear(String text, long now, Predicate<String> trusted) {
        for (String line : text.split("\n")) {
            Matcher m = DISBANDED.matcher(line.strip());
            if (m.matches()) {
                gone = trusted.test(m.group(1)) ? m.group(1) : null;
                goneAt = now;
            }
            if (asked < 0) continue;
            if (NOBODY.matcher(line.strip()).matches()) {
                asked = -1;
                end = End.ALONE;
                continue;
            }
            Matcher people = PEOPLE.matcher(line.strip());
            if (!people.matches()) continue;
            heard = now;
            for (String word : people.group(2).replaceAll("\\[[^]]+]", " ").split("[^\\w]+")) {
                if (word.isEmpty()) continue;
                if (people.group(1).equals("Leader")) leader = word;
                else others.add(word);
            }
        }
    }

    /** O próximo comando a mandar, sem a barra, ou nulo se ainda não é hora. */
    public String next(String me, long now) {
        if (asked >= 0) {
            if (leader == null) {
                if (now - asked < SILENCE) return null;
                asked = -1;
                end = End.SILENCE;
                return null;
            }
            if (now - heard < QUIET) return null;
            asked = -1;
            if (!leader.equalsIgnoreCase(me)) {
                end = End.NOT_LEADER;
                return null;
            }
            others.remove(me);
            if (others.isEmpty()) {
                end = End.ALONE;
                return null;
            }
            commands.add("p disband");
            for (String name : others) commands.add("p invite " + name);
            sent = now - GAP;
        }
        if (commands.isEmpty() || now - sent < GAP) return null;
        sent = now;
        return commands.poll();
    }

    /** O que contar ao jogador quando não deu certo; só uma vez. */
    public End end() {
        End last = end;
        end = End.NONE;
        return last;
    }

    public int people() { return others.size(); }

    /** O líder que desfez o grupo há pouco e agora chama de volta, ou nulo. */
    public String back(String text, long now) {
        if (gone == null || now - goneAt > BACK) return null;
        for (String line : text.split("\n")) {
            Matcher m = INVITED.matcher(line.strip());
            if (!m.matches() || !m.group(1).equals(gone)) continue;
            String name = gone;
            gone = null;
            return name;
        }
        return null;
    }
}
