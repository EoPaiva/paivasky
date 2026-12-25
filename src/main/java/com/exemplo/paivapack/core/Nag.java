package com.exemplo.paivapack.core;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** Lembretes que o servidor repete: os números mudam, o texto não. Nunca vale para o que outra pessoa escreveu. */
public final class Nag {
    private static final class Seen {
        int times;
        long last;
    }

    private static final Pattern ASKS = Pattern.compile("\\b(?:claim|unclaimed|collect|stash|stashed|pick ?up|reminder|don't forget|remember to|click here|expire[sd]?|is waiting|are waiting)\\b", Pattern.CASE_INSENSITIVE);
    /** Conversa: quem escreve tem nome e dois-pontos. */
    private static final Pattern SAID = Pattern.compile("^(?:(?:From|To|Party >|Guild >|Officer >|Co-op >) .*|(?:\\[\\d{1,3}] )?(?:\\S )?(?:\\[[A-Z+]+] )?\\w{2,16}: .*)");
    private static final int TIRING = 3;
    private static final long APART = 60_000;
    private static final int KEPT = 60;
    private final Map<Integer, Seen> seen = new HashMap<>();

    /** O mesmo número para o mesmo lembrete, ou zero se a mensagem não é um. */
    public static int key(String message) {
        String text = message.strip();
        if (text.isEmpty() || SAID.matcher(text).matches() || !ASKS.matcher(text).find()) return 0;
        int key = text.replaceAll("[\\d,.]+", "#").hashCode();
        return key == 0 ? 1 : key;
    }

    /** @return verdadeiro só na vez em que ele passa da conta, para o botão aparecer uma vez */
    public boolean tires(int key, long now) {
        if (key == 0) return false;
        if (seen.size() > KEPT) seen.clear();
        Seen s = seen.computeIfAbsent(key, k -> new Seen());
        if (s.times > 0 && now - s.last < APART) return false; // várias linhas juntas contam como uma vez
        s.last = now;
        return ++s.times == TIRING;
    }

    public void forget(int key) { seen.remove(key); }
}
