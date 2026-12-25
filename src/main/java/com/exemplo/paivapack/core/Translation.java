package com.exemplo.paivapack.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O que vai para o MyMemory, um tradutor grátis e sem cadastro, e o que volta dele. */
public final class Translation {
    /** O serviço dá 5000 letras por dia para cada internet. */
    public static final class Finished extends IOException {
        Finished() { super("acabaram as traduções de hoje"); }
    }

    /** O serviço descobre sozinho o idioma de quem escreveu. */
    public static final String ANY = "autodetect";
    private static final int MOST = 500;
    private static final Pattern TALK = Pattern.compile("/(?:pc|pchat|gc|gchat|oc|ochat|ac|achat|cc|coopchat|r|reply|(?:p|party|g|guild) chat|(?:msg|w|tell|whisper|message) \\w{2,16}) +", Pattern.CASE_INSENSITIVE);
    private static final Pattern WORD = Pattern.compile("[\\p{L}\\d']+");
    private static final Pattern LETTERS = Pattern.compile("\\p{L}{2,}");
    private static final Set<String> PORTUGUESE = Set.of("que", "nao", "não", "pra", "vou", "voce", "você", "vc", "vcs", "um", "uma", "tem", "sim", "ta", "tá", "to", "tô", "eu", "ele", "ela", "com", "agora", "quem", "alguem", "alguém",
            "entra", "entrar", "bora", "obrigado", "valeu", "vlw", "mano", "cara", "aqui", "ai", "aí", "tudo", "bem", "isso", "meu", "minha", "faz", "fazer", "quer", "quero", "preciso", "falta", "já", "ja", "mas", "por", "na", "no", "do", "da");
    private static final Set<String> ENGLISH = Set.of("the", "is", "are", "you", "i", "we", "to", "for", "need", "anyone", "someone", "any", "have", "has", "can", "want", "it", "and", "of", "my", "your", "what", "how", "please", "pls", "thanks", "ty",
            "yes", "with", "this", "that", "was", "not", "dont", "selling", "buying", "join", "in", "on", "at", "just", "do", "u", "im", "ready", "good", "get", "got", "go");

    private static final Set<String> SPANISH = Set.of("el", "los", "las", "una", "por", "quien", "quién", "tengo", "necesito", "alguien", "hola", "gracias", "como", "cómo", "esta", "está", "estoy", "eres", "soy", "vamos", "donde", "dónde", "cuanto", "cuánto", "pero", "muy", "de", "la", "es", "puedo", "quiero");
    /** Estas existem nas duas línguas e não dizem nada sozinhas. */
    private static final Set<String> EITHER = Set.of("to", "so", "no", "do", "la", "ai", "n", "a", "e", "s", "q", "pt", "por", "me", "pf", "sla", "td", "na", "da", "dps", "dms", "ate", "tds", "tao");

    private Translation() { }

    /**
     * O idioma de uma mensagem do chat. No Hypixel quase todo mundo escreve em inglês, e mensagem curta engana o serviço:
     * sem sinal de outra língua, para quem lê em português é inglês.
     *
     * @param english o jogador lê em inglês
     */
    public static String language(String text, boolean english) {
        String low = text.toLowerCase(Locale.ROOT);
        int en = 0;
        int pt = low.matches(".*[ãõ].*") ? 2 : 0;
        int es = low.matches(".*[ñ¿¡].*") ? 2 : 0;
        Matcher m = WORD.matcher(low);
        while (m.find()) {
            String word = m.group();
            if (ENGLISH.contains(word) || GameTalk.slang(word, true)) en++;
            if (!EITHER.contains(word) && (PORTUGUESE.contains(word) || GameTalk.slang(word, false))) pt++;
            if (SPANISH.contains(word)) es++;
        }
        if (es > pt && es > en) return ANY;
        if (pt > en) return "pt-br";
        return en > 0 || !english && low.chars().allMatch(c -> c < 128) ? "en" : ANY;
    }

    /** Onde começa a conversa no que foi digitado, depois de /pc ou /msg Nome. -1 se não há conversa: comandos ficam como estão. */
    public static int start(String typed) {
        int at = 0;
        if (typed.startsWith("/")) {
            Matcher m = TALK.matcher(typed);
            if (!m.lookingAt()) return -1;
            at = m.end();
        }
        String said = typed.substring(at);
        return said.startsWith("!") || !LETTERS.matcher(said).find() ? -1 : at;
    }

    public static boolean fits(String text) { return text.getBytes(StandardCharsets.UTF_8).length <= MOST; }

    public static String url(String text, String from, String to) {
        return "https://api.mymemory.translated.net/get?q=" + URLEncoder.encode(text, StandardCharsets.UTF_8) + "&langpair=" + from + "%7C" + to;
    }

    /** @return nulo se o serviço não achou tradução */
    public static String read(String json) throws IOException {
        String text;
        try {
            JsonObject all = JsonParser.parseString(json).getAsJsonObject();
            String status = all.has("responseStatus") ? all.get("responseStatus").getAsString() : "";
            JsonElement done = all.get("quotaFinished");
            JsonElement said = all.getAsJsonObject("responseData").get("translatedText");
            text = said == null || said.isJsonNull() ? "" : said.getAsString();
            if (status.equals("429") || text.startsWith("MYMEMORY WARNING") || done != null && !done.isJsonNull() && done.getAsBoolean()) throw new Finished();
            if (!status.equals("200")) throw new IOException("o tradutor respondeu " + status);
        } catch (JsonParseException | IllegalStateException | ClassCastException | NullPointerException | UnsupportedOperationException e) {
            throw new IOException("resposta estranha do tradutor", e);
        }
        text = clean(text);
        return text.isEmpty() ? null : text;
    }

    /** O texto vem de fora: não pode virar comando nem trazer cor. Tirar as barras é o último passo, com todo tipo de espaço já igual. */
    private static String clean(String text) {
        return text.replace("&#39;", "'").replace("&#10;", " ").replace("&quot;", "\"").replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")
                .replaceAll("§.?", "").replaceAll("[\\p{Cc}\\p{Cf}\\p{Z}\\s]+", " ").replaceFirst(" $", "").replaceFirst("^[ /]+", "");
    }

    /**
     * Vale perguntar? Só o que tem frase e não parece já estar no idioma do jogador. Na dúvida, pergunta.
     *
     * @param english o jogador lê em inglês
     */
    public static boolean foreign(String text, boolean english) {
        if (text.startsWith("!") || text.contains("://")) return false;
        String low = text.toLowerCase(Locale.ROOT);
        if (!english && low.matches(".*[ãõç].*")) return false;
        int words = 0;
        int mine = 0;
        int others = 0;
        Matcher m = Pattern.compile("\\p{L}+").matcher(low);
        while (m.find()) {
            if (m.end() - m.start() > 1) words++;
            if ((english ? ENGLISH : PORTUGUESE).contains(m.group())) mine++;
            if ((english ? PORTUGUESE : ENGLISH).contains(m.group())) others++;
        }
        return words >= 2 && (mine == 0 || others > mine);
    }
}
