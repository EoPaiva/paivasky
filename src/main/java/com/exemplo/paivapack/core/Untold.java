package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/** As frases do SkyBlock que o dicionário ainda não conhece, uma vez cada. Números viram #, para a mesma frase não entrar de novo a cada valor. */
public final class Untold {
    private static final int MOST = 4000;
    private static final int LONG = 600;
    private static final Pattern WORD = Pattern.compile("(?<![\\p{L}'’/_.])\\p{Ll}{2,}(?![\\p{L}_])");
    private static final Pattern NUMBER = Pattern.compile("\\d[\\d,.]*(?<![,.])");
    /** O que um jogador escreveu: o recado do grupo no Party Finder e links. */
    private static final Pattern PLAYER = Pattern.compile("^Note:|://|^\\s*(?:\\[[^]]{1,12}] )?\\w{2,16}: ");

    private final Set<String> all = new LinkedHashSet<>();
    private final List<String> fresh = new ArrayList<>();

    /** O que já estava no arquivo, mesmo que lido depois de a primeira frase aparecer. */
    public synchronized void known(Collection<String> lines) {
        for (String l : lines) if (!l.isBlank() && !l.startsWith("//") && all.size() < MOST) all.add(l);
        fresh.removeAll(lines);
    }

    /** @param words quantas palavras comuns fazem disto uma frase, e não um nome @return verdadeiro se é nova */
    public synchronized boolean add(String text, int words) {
        String key = NUMBER.matcher(text.replaceAll("[\\s\\u00a0]+", " ").strip()).replaceAll("#");
        if (key.length() > LONG || all.size() >= MOST || PLAYER.matcher(key).find() || WORD.matcher(key).results().limit(words).count() < words || !all.add(key)) return false;
        fresh.add(key);
        return true;
    }

    /** As novas desde a última vez, para o fim do arquivo. */
    public synchronized List<String> take() {
        List<String> out = List.copyOf(fresh);
        fresh.clear();
        return out;
    }

    public synchronized int size() { return all.size(); }
}
