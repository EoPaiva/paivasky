package com.exemplo.paivapack.core;

import com.google.gson.Gson;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** As criaturas do mar e a mensagem que o jogo mostra para cada uma. */
public final class SeaCreatures {
    /** @param place a única ilha em que ela aparece, ou vazio */
    public record Creature(String name, String rarity, String place) {
        public boolean rare() { return rarity.equals("LEGENDARY") || rarity.equals("MYTHIC") || WANTED.contains(name); }
    }

    /** Não são lendárias, mas é por elas que se pesca. */
    private static final Set<String> WANTED = Set.of("Carrot King", "Magma Pillar", "Nutcracker");

    private static final Pattern TAG = Pattern.compile("(?:\\[Lv[\\d.]+k?] )?[^\\p{L}]*(?:Corrupted )?(\\p{L}.*?) [\\d.,]+[kMB]?(?:/[\\d.,]+[kMB]?)?❤.*");
    private final Map<String, Creature> byMessage = new HashMap<>();
    /** Na ordem da tabela, cada uma uma vez: o jogo já escreveu a mesma criatura de dois jeitos. */
    private final Map<String, Creature> byName = new LinkedHashMap<>();
    private final Map<String, String> messages = new HashMap<>();

    public static SeaCreatures load() {
        SeaCreatures all = new SeaCreatures();
        try (Reader in = new InputStreamReader(
                SeaCreatures.class.getResourceAsStream("/assets/paivapack/dados/criaturas.json"), StandardCharsets.UTF_8)) {
            for (String[] c : new Gson().fromJson(in, String[][].class)) {
                Creature creature = new Creature(c[0], c[2], c[3]);
                all.byMessage.put(c[1], creature);
                all.byName.putIfAbsent(c[0], creature);
                all.messages.putIfAbsent(c[0], c[1]);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return all;
    }

    /** O nome da criatura escrito em cima dela, ou nulo se é outro mob. */
    public String fromTag(String tag) {
        String name = tag(tag);
        return name != null && byName.containsKey(name) ? name : null;
    }

    /** O nome escrito em cima de um mob qualquer, sem nível nem vida, ou nulo. */
    public static String tag(String tag) {
        Matcher m = TAG.matcher(tag.strip());
        return m.matches() ? m.group(1) : null;
    }

    /** Nulo se a mensagem não é de uma criatura fisgada. */
    public Creature fromChat(String message) { return byMessage.get(message.strip()); }

    public Collection<Creature> all() { return byName.values(); }

    public Creature named(String name) { return byName.get(name); }

    /** O que o jogo escreve quando ela vem. */
    public String message(String name) { return messages.get(name); }
}
