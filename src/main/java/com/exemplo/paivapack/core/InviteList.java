package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.SafariList.Critter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Predicate;

/** Os amigos que ainda querem cada criatura brilhante, e quem chamar primeiro. As regras seguem a Warp List do Sparkling Mutuals (LGPL-2.1). */
public final class InviteList {
    public static final int LAST = 10;
    /** Quanto tempo o que se sabe de um amigo continua valendo. */
    public static final long STALE = 24 * 3600_000L;
    /** A entrada no Safari fecha para o grupo aos 30 segundos. */
    public static final int SHORTEST = 5, LONGEST = 30, USUAL = 25;
    static final int MOST = 200;
    private static final int MOST_CSV = 1 << 20;

    public static final class Friend {
        public String name = "";
        /** Entra na lista mesmo quando se sabe que está fora do jogo. */
        public boolean always;
        /** Criatura para a vez dele: 1 é o primeiro. */
        public Map<String, Integer> wants = new TreeMap<>();
        public long checked;
    }

    public static final class Book {
        public List<Friend> friends = new ArrayList<>();
        /** Quem corre junto: sempre o primeiro a ser chamado. */
        public String duo = "";
        public boolean online = true;
        public int until = USUAL;
    }

    private InviteList() { }

    public static boolean valid(String name) { return name != null && name.matches("\\w{1,16}"); }

    /** Um arquivo mexido à mão não pode derrubar a tela. */
    public static void fix(Book b) {
        if (b.friends == null) b.friends = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        b.friends.removeIf(f -> f == null || !valid(f.name) || !seen.add(key(f.name)));
        for (Friend f : b.friends) {
            if (f.wants == null) f.wants = new TreeMap<>();
            f.wants.entrySet().removeIf(e -> SafariList.named(e.getKey()) == null || e.getValue() == null);
            f.wants.replaceAll((c, n) -> Math.clamp(n, 1, LAST));
        }
        if (!valid(b.duo)) b.duo = "";
        b.until = Math.clamp(b.until, SHORTEST, LONGEST);
    }

    public static Friend find(Book b, String name) { return b.friends.stream().filter(f -> f.name.equalsIgnoreCase(name)).findFirst().orElse(null); }

    /** @return o amigo, novo ou não; nulo se o nome não vale ou a lista encheu */
    public static Friend add(Book b, String name) {
        if (!valid(name)) return null;
        Friend f = find(b, name);
        if (f != null || b.friends.size() >= MOST) return f;
        f = new Friend();
        f.name = name;
        b.friends.add(f);
        return f;
    }

    public static void remove(Book b, String name) {
        b.friends.removeIf(f -> f.name.equalsIgnoreCase(name));
        if (b.duo.equalsIgnoreCase(name)) b.duo = "";
    }

    /** Sem vez, 1, 2... e de volta. */
    public static void step(Friend f, String critter) {
        int now = f.wants.getOrDefault(critter, 0);
        if (now >= LAST) f.wants.remove(critter);
        else f.wants.put(critter, now + 1);
    }

    /**
     * Quem chamar para esta criatura, do primeiro ao último. Quem empata fica na ordem da lista.
     *
     * @param room quantos ainda cabem no grupo
     * @param out  com certeza fora do jogo
     */
    public static List<String> next(Book b, String critter, Collection<String> party, int room, Predicate<String> out) {
        Set<String> here = new HashSet<>();
        party.forEach(n -> here.add(key(n)));
        List<String> all = new ArrayList<>();
        if (!b.duo.isEmpty() && !here.contains(key(b.duo))) all.add(b.duo);
        b.friends.stream().filter(f -> f.wants.containsKey(critter) && !here.contains(key(f.name)) && !f.name.equalsIgnoreCase(b.duo) && (f.always || !b.online || !out.test(f.name)))
                .sorted(Comparator.comparingInt(f -> f.wants.get(critter))).forEach(f -> all.add(f.name));
        return all.subList(0, Math.clamp(room, 0, all.size()));
    }

    /** O perfil mostrou o que ele já tem: sai só isso, e quem vinha depois sobe, com os empates como estavam. @return as que saíram */
    public static Set<String> found(Book b, String name, Set<String> has, long now) {
        Friend f = find(b, name);
        if (f == null) return Set.of();
        f.checked = now;
        Set<String> gone = new TreeSet<>();
        for (Critter c : SafariList.all()) if (has.contains(c.key()) && f.wants.remove(c.name()) != null) gone.add(c.name());
        for (String c : gone) {
            List<Integer> ranks = b.friends.stream().map(x -> x.wants.get(c)).filter(java.util.Objects::nonNull).distinct().sorted().toList();
            for (Friend x : b.friends) x.wants.computeIfPresent(c, (k, n) -> ranks.indexOf(n) + 1);
        }
        return gone;
    }

    // ---- planilha

    /** Uma coluna por criatura, e em cada linha quem é o 1º, o 2º... Quem empata não cabe na mesma célula, então desce uma linha. */
    public static String write(Book b) {
        List<String> names = SafariList.all().stream().map(Critter::name).filter(c -> b.friends.stream().anyMatch(f -> f.wants.containsKey(c))).toList();
        List<List<String>> columns = new ArrayList<>();
        for (String c : names) columns.add(b.friends.stream().filter(f -> f.wants.containsKey(c)).sorted(Comparator.comparingInt(f -> f.wants.get(c))).limit(LAST).map(f -> f.name).toList());
        StringBuilder out = new StringBuilder(String.join(",", names)).append('\n');
        for (int row = 0; row < LAST; row++) {
            int at = row;
            if (columns.stream().noneMatch(c -> c.size() > at)) break;
            out.append(String.join(",", columns.stream().map(c -> c.size() > at ? c.get(at) : "").toList())).append('\n');
        }
        return out.toString();
    }

    /** Junta uma planilha com a lista: nada do que já estava sai. @return quantas marcações entraram ou mudaram; -1 se não é uma planilha destas */
    public static int read(Book b, String csv) {
        if (csv == null || csv.length() > MOST_CSV) return -1;
        List<List<String>> rows = rows(csv);
        if (rows == null || rows.isEmpty()) return -1;
        Map<Integer, String> columns = new LinkedHashMap<>();
        for (int i = 0; i < rows.getFirst().size(); i++) {
            Critter c = SafariList.named(rows.getFirst().get(i).strip());
            if (c == null) continue;
            if (columns.containsValue(c.name())) return -1;
            columns.put(i, c.name());
        }
        if (columns.isEmpty()) return -1;
        int changed = 0;
        for (var column : columns.entrySet()) {
            Set<String> seen = new HashSet<>();
            for (int rank = 1; rank < rows.size(); rank++) {
                List<String> row = rows.get(rank);
                String name = column.getKey() < row.size() ? row.get(column.getKey()).strip() : "";
                if (!valid(name) || !seen.add(key(name))) continue;
                Friend f = add(b, name);
                if (f != null && !Integer.valueOf(rank).equals(f.wants.put(column.getValue(), rank))) changed++;
            }
        }
        return changed;
    }

    /** O cabeçalho e as dez linhas de nomes; nulo se uma aspa ficou aberta. */
    private static List<List<String>> rows(String csv) {
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        String text = (csv.startsWith("\uFEFF") ? csv.substring(1) : csv).replace("\r\n", "\n").replace('\r', '\n');
        if (!text.endsWith("\n")) text += "\n";
        for (int i = 0; i < text.length() && rows.size() <= LAST; i++) {
            char c = text.charAt(i);
            if (quoted) {
                if (c != '"') cell.append(c);
                else if (i + 1 < text.length() && text.charAt(i + 1) == '"') cell.append(text.charAt(i++));
                else quoted = false;
            } else if (c == '"') quoted = true;
            else if (c == ',' || c == ';' || c == '\t' || c == '\n') {
                row.add(cell.toString());
                cell.setLength(0);
                if (c == '\n') {
                    rows.add(row);
                    row = new ArrayList<>();
                }
            } else cell.append(c);
        }
        return quoted ? null : rows;
    }

    private static String key(String name) { return name.toLowerCase(Locale.ROOT); }
}
