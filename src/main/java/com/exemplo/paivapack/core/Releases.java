package com.exemplo.paivapack.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Lê a lista de versões publicadas no GitHub e diz se há uma mais nova que a deste jogador. */
public final class Releases {
    /**
     * @param behind quantas versões saíram depois da dele
     * @param file   o arquivo da edição dele
     * @param notes  os nomes das primeiras novidades
     */
    public record News(String version, int behind, String file, List<String> notes) {
        /** Montado aqui, e não lido da resposta: o botão só abre a página do próprio mod. */
        public String page() { return PAGE + version; }
    }

    private static final String PAGE = "https://github.com/EoPaiva/paivasky/releases/tag/v";
    private static final Pattern VERSION = Pattern.compile("(\\d{1,5})\\.(\\d{1,5})\\.(\\d{1,5})(?:-([a-z]{1,12}))?");
    private static final Pattern NOTE = Pattern.compile("(?m)^- ([^:\\n]{2,60}):");
    private static final int NOTES = 5;

    private Releases() { }

    /** Nulo se a dele é a mais nova. @param full se é a edição Completa @throws RuntimeException se a resposta não é a lista */
    public static News newer(String json, String mine, boolean full) {
        Matcher own = VERSION.matcher(mine);
        if (!own.matches()) return null; // uma versão de quem desenvolve
        JsonArray all = JsonParser.parseString(json).getAsJsonArray();
        String best = null;
        JsonObject from = null;
        int behind = 0;
        for (JsonElement e : all) {
            JsonObject r = e.getAsJsonObject();
            String version = r.get("tag_name").getAsString().replaceFirst("^v", "");
            Matcher m = VERSION.matcher(version);
            if (r.get("draft").getAsBoolean() || !m.matches() || compare(version, mine) <= 0) continue;
            if (own.group(4) == null && m.group(4) != null) continue; // quem está em uma versão final não é chamado para testar
            if (!has(r, file(version, full))) continue; // ainda subindo os arquivos
            behind++;
            if (best != null && compare(version, best) <= 0) continue;
            best = version;
            from = r;
        }
        if (best == null) return null;
        List<String> notes = new ArrayList<>();
        JsonElement body = from.get("body");
        Matcher m = NOTE.matcher(body == null || body.isJsonNull() ? "" : body.getAsString().replace("\r", ""));
        while (notes.size() < NOTES && m.find()) notes.add(m.group(1).strip());
        return new News(best, behind, file(best, full), List.copyOf(notes));
    }

    private static String file(String version, boolean full) { return "PaivaSky-" + (full ? "Completa" : "Basica") + "-" + version + ".jar"; }

    private static boolean has(JsonObject release, String file) {
        for (JsonElement a : release.getAsJsonArray("assets")) {
            JsonObject o = a.getAsJsonObject();
            if (o.get("name").getAsString().equals(file) && o.get("state").getAsString().equals("uploaded")) return true;
        }
        return false;
    }

    /** Maior que zero se a primeira é mais nova. Sem sufixo é a final, que vem depois de alpha e beta. */
    static int compare(String a, String b) {
        Matcher x = VERSION.matcher(a);
        Matcher y = VERSION.matcher(b);
        if (!x.matches() || !y.matches()) throw new IllegalArgumentException(a + ", " + b);
        for (int i = 1; i <= 3; i++) {
            int c = Integer.compare(Integer.parseInt(x.group(i)), Integer.parseInt(y.group(i)));
            if (c != 0) return c;
        }
        String s = x.group(4);
        String t = y.group(4);
        return s == null || t == null ? Boolean.compare(s == null, t == null) : s.compareTo(t);
    }
}
