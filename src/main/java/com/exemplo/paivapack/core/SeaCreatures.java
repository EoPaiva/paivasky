package com.exemplo.paivapack.core;

import com.google.gson.Gson;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** As criaturas do mar e a mensagem que o jogo mostra para cada uma. */
public final class SeaCreatures {
    public record Creature(String name, String rarity) {
        public boolean rare() { return rarity.equals("LEGENDARY") || rarity.equals("MYTHIC"); }
    }

    private static final Pattern TAG = Pattern.compile("(?:\\[Lv[\\d.]+k?] )?[^\\p{L}]*(?:Corrupted )?(\\p{L}.*?) [\\d.,]+[kMB]?(?:/[\\d.,]+[kMB]?)?❤.*");
    private final Map<String, Creature> byMessage = new HashMap<>();
    private final Set<String> names = new HashSet<>();

    public static SeaCreatures load() {
        SeaCreatures all = new SeaCreatures();
        try (Reader in = new InputStreamReader(
                SeaCreatures.class.getResourceAsStream("/assets/paivapack/dados/criaturas.json"), StandardCharsets.UTF_8)) {
            for (String[] c : new Gson().fromJson(in, String[][].class)) {
                all.byMessage.put(c[1], new Creature(c[0], c[2]));
                all.names.add(c[0]);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return all;
    }

    /** O nome da criatura escrito em cima dela, ou nulo se é outro mob. */
    public String fromTag(String tag) {
        Matcher m = TAG.matcher(tag.strip());
        return m.matches() && names.contains(m.group(1)) ? m.group(1) : null;
    }

    /** Nulo se a mensagem não é de uma criatura fisgada. */
    public Creature fromChat(String message) { return byMessage.get(message.strip()); }
}
