package com.exemplo.paivapack.core;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Que opção continua uma conversa com um NPC. O que gasta, troca, sai do lugar ou é uma pergunta de verdade fica para o jogador. As exceções vêm do
 * NoammAddons (GPL-3.0), que as trouxe do quoi (GPL-3.0), de jcnlk.
 */
public final class Dialogue {
    /** Uma conversa que volta ao mesmo ponto antes disto está andando em círculos. */
    private static final long AGAIN = 30_000;
    private static final Pattern RISKY = Pattern.compile("\\b(?:buy|sell|trade|deal|give|pay|purchase|coins?|bits|gems|donate|sacrifice|leave|quit|exit|cancel|enter|teleport|warp|travel"
            + "|contest|reset|delete|remove|forfeit|the high level|never ?mind|no|nope|not now|bye|goodbye)\\b");
    private static final Pattern QUESTION = Pattern.compile("they go from 0 to|from first to last they are|❈|barbarians|mages");
    /** Perguntas com resposta conhecida: a primeira opção, a segunda, e qual delas é a certa. */
    private static final List<String[]> KNOWN = List.of(new String[] {"chocolate?", "caramel?"}, new String[] {"30", "40"},
            new String[] {"i'm here to cause trouble!", "i have a letter of recommendation"});

    private final Map<List<String>, Long> answered = new HashMap<>();

    /** @return qual opção responder, ou -1 para deixar com o jogador */
    public int answer(List<String> options, long now) {
        int pick = pick(options);
        if (pick < 0) return -1;
        answered.values().removeIf(at -> now - at > AGAIN);
        return answered.putIfAbsent(List.copyOf(options), now) == null ? pick : -1;
    }

    public void forget() { answered.clear(); }

    static int pick(List<String> options) {
        if (options.isEmpty()) return -1;
        List<String> clean = options.stream().map(o -> o.strip().replaceAll("^\\[|]$", "").strip().toLowerCase(Locale.ROOT)).toList();
        for (String[] pair : KNOWN) if (clean.size() > 1 && clean.get(0).equals(pair[0]) && clean.get(1).equals(pair[1])) return 1;
        String first = clean.getFirst();
        boolean choice = clean.size() > 1 && first.equals("yes") && clean.get(1).equals("no");
        boolean trouble = first.contains("here to cause trouble");
        if (choice || trouble || first.isEmpty() || first.chars().anyMatch(Character::isDigit) || RISKY.matcher(first).find() || QUESTION.matcher(first).find()) return -1;
        return 0;
    }
}
