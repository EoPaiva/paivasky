package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * O texto do SkyBlock em português, só com o dicionário de dentro do mod: nada sai do computador.
 * Troca frases inteiras que conhece. O que não conhece fica em inglês, nunca pela metade.
 *
 * <p>No dicionário, {@code #} é um número, {@code $} um atributo e {@code *} um nome qualquer.
 */
public final class GamePt {
    /**
     * Um pedaço da tradução.
     *
     * @param from onde, no texto original, está a cor deste pedaço
     * @param raw  é o próprio texto original a partir dali, letra por letra, com as cores que tiver
     */
    public record Piece(String text, int from, boolean raw) { }

    private record Token(char kind, int start, int end) { }

    /** @param in o que procura @param kinds o tipo de cada grupo, na ordem @param one se só vale em uma linha */
    private record Wild(Pattern in, String kinds, String out, int weight, boolean one) { }

    private record Exact(String out, boolean one) { }

    /**
     * Linhas seguidas de uma descrição.
     *
     * @param made a tradução, com as posições contadas nas linhas juntadas por uma quebra; nulo se elas ficam como estão
     */
    public record Part(int first, int last, List<Piece> made) { }

    /** Um número, com sinal e unidade, "#12" ou uma cor como "#7FFFD4". */
    private static final String NUM = "(?:#[0-9A-F]{6}\\b|(?<![\\p{L}\\d])[+\\-#]?\\d+(?:,\\d+)*(?:\\.\\d+)?(?:%|(?:[kKMBTsmhdx]\\b))?)";
    private static final Pattern NUMBER = Pattern.compile(NUM);
    private static final String ICON = "(?:[^\\p{L}\\d\\s.,:;!?()\\[\\]+\\-'\"&/#%*<>•] ?)?";
    /** Fim de frase, seguido de outra. */
    private static final Pattern STOP = Pattern.compile("(?<=[.!?])\\s+(?=[\\p{Lu}(])");
    /** Um símbolo na frente da linha, como o de requisito, não faz parte da frase. */
    private static final Pattern MARK = Pattern.compile("^(?:[^\\p{L}\\d\\[(+\\-\"/*$#]+)(?=[\\p{L}(\\[+\\-\\d])");
    private static final Pattern SPACES = Pattern.compile("[ \\n\\u00a0]+");
    private static final String GAP = "[ \\n\\u00a0]";
    /** Um nome qualquer: não passa de uma frase para a outra. */
    private static final String NAME = "((?:(?![.!?][ \\n]).)+?)";
    /** Quem joga, com ou sem o rank. */
    private static final String PLAYER = "((?:\\[[^\\]]{1,12}] )?\\w{1,16})";
    /** Uma palavra minúscula que não liga nomes: o trecho é uma frase em inglês, não um nome. */
    private static final Pattern NOT_NAME = Pattern.compile("(?<![\\p{L}'’.])(?!(?:of|the|and|in|to|a|an|or|with|for|by|from|on|at|de|la|vs|coins?)(?!\\p{L})|m(?:ini|ega)\\d)\\p{Ll}{2,}");
    private static final Pattern TIME = Pattern.compile("\\b(seconds?|minutes?|hours?|days?)\\b", Pattern.CASE_INSENSITIVE);
    private static final Map<String, String> TIMES = Map.of("second", "segundo", "minute", "minuto", "hour", "hora", "day", "dia");
    private static final Map<String, String> ICONS = Map.of("ൠ", "\uE018", "❄", "\uE006");
    private static final Pattern ENDED = Pattern.compile("[.!?)]$");
    /** A linha acaba a frase. */
    private static final Pattern OVER = Pattern.compile("[.!?:]\\W*$");
    /** A linha começa outra coisa. */
    private static final Pattern LIST = Pattern.compile("^[^\\p{L}\\d(\\[\"'\\ue000-\\uf8ff]");
    /** A linha claramente continua na de baixo. */
    private static final Pattern OPEN = Pattern.compile("\\b(?:and|or|by|of|the|a|an|for|to|in|on|with|your|from|while|which|their|its)$");
    private static final Pattern AND = Pattern.compile("(, and |, | and )");
    private static final Pattern TITLE = Pattern.compile("(?:(?:\\p{Lu}|\\d)\\S*|of|the|and|in|to|a|with|for)(?: (?:(?:\\p{Lu}|\\d)\\S*|of|the|and|in|to|a|with|for))*");
    private static final Map<String, String[]> RARITIES = Map.ofEntries(
            Map.entry("COMMON", new String[] {"COMUM", "COMUM", "COMUNS", "COMUNS"}), Map.entry("UNCOMMON", new String[] {"INCOMUM", "INCOMUM", "INCOMUNS", "INCOMUNS"}),
            Map.entry("RARE", new String[] {"RARO", "RARA", "RAROS", "RARAS"}), Map.entry("EPIC", new String[] {"ÉPICO", "ÉPICA", "ÉPICOS", "ÉPICAS"}),
            Map.entry("LEGENDARY", new String[] {"LENDÁRIO", "LENDÁRIA", "LENDÁRIOS", "LENDÁRIAS"}), Map.entry("MYTHIC", new String[] {"MÍTICO", "MÍTICA", "MÍTICOS", "MÍTICAS"}),
            Map.entry("DIVINE", new String[] {"DIVINO", "DIVINA", "DIVINOS", "DIVINAS"}), Map.entry("SPECIAL", new String[] {"ESPECIAL", "ESPECIAL", "ESPECIAIS", "ESPECIAIS"}),
            Map.entry("VERY SPECIAL", new String[] {"MUITO ESPECIAL", "MUITO ESPECIAL", "MUITO ESPECIAIS", "MUITO ESPECIAIS"}),
            Map.entry("ULTIMATE", new String[] {"SUPREMO", "SUPREMA", "SUPREMOS", "SUPREMAS"}));
    private static final Pattern RARITY = Pattern.compile("(\\S )?(?:SHINY )?(VERY SPECIAL|UNCOMMON|COMMON|RARE|EPIC|LEGENDARY|MYTHIC|DIVINE|SPECIAL|ULTIMATE)(?: ([A-Z][A-Z '\\-]*?))?( \\S| \\(ID [A-Z]\\d+\\))?");
    /** Gênero e número de cada tipo de item: a raridade concorda com ele. */
    private static final List<String> FORMS = List.of("m", "f", "mp", "fp");

    private static final Set<String> FEMALE = Set.of("Absorção", "Chance", "Cura", "Defesa", "Ferocidade", "Força", "Fortuna", "Inteligência", "Mana", "Pureza", "Puxada",
            "Regeneração", "Resistência", "Sorte", "Superflorada", "Varredura", "Velocidade", "Vida");
    private static final Map<String, String[]> PAIRS = new HashMap<>();
    private static final Pattern BEFORE;

    static {
        for (String pair : "o a,do da,no na,ao à,pelo pela,seu sua,teu tua,este esta,deste desta,neste nesta,esse essa,todo toda,muito muita,mais mais,dele dela,próprio própria,novo nova".split(",")) {
            String[] p = pair.split(" ");
            PAIRS.put(p[0], p);
            PAIRS.put(p[1], p);
        }
        String any = "(" + String.join("|", PAIRS.keySet()) + ") ";
        BEFORE = Pattern.compile("(?<!\\p{L})(?:" + any + ")?" + any + "$", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    }

    private final Map<String, String> stats = new HashMap<>();
    private final Map<String, String> terms = new HashMap<>();
    private final Map<String, String[]> types = new HashMap<>();
    private final Map<String, Exact> exact = new HashMap<>();
    /** Pela primeira palavra; as que começam com um espaço em branco ficam em "". */
    private final Map<String, List<Wild>> wild = new HashMap<>();
    private Pattern stat = Pattern.compile("(?!)");
    /** O mesmo atributo, sem grupo dentro, para entrar em outra expressão. */
    private String anyStat = "(?!)";
    private Pattern line = Pattern.compile("(?!)");

    /** O dicionário: {@code s|} atributo, {@code n|} nome ou palavra solta, {@code t|TIPO|TIPO|gênero}, e o resto é frase. */
    public static GamePt read(String file) {
        GamePt d = new GamePt();
        List<String[]> phrases = new ArrayList<>();
        file.lines().forEach(l -> {
            if (l.isBlank() || l.startsWith("// ")) return;
            String[] p = l.split("\\|");
            if (p.length == 3 && p[0].equals("s")) d.stats.put(p[1], p[2]);
            else if (p.length == 3 && p[0].equals("n")) d.terms.put(p[1], p[2]);
            else if (p.length == 4 && p[0].equals("t")) d.types.put(p[1], new String[] {p[2], p[3]});
            else if (p.length == 2) {
                phrases.add(p);
                // O mesmo ícone chega de dois jeitos, conforme o pacote de texturas do servidor. Nas frases sem nome, a chave não leva o segundo.
                boolean named = p[0].indexOf('*') >= 0 || p[0].indexOf('@') >= 0;
                ICONS.forEach((old, now) -> {
                    String from = named ? old : old + " ";
                    String to = named ? now : "";
                    if (p[0].contains(from)) phrases.add(new String[] {p[0].replace(from, to), p[1].replace(from, to)});
                });
            }
            else throw new IllegalArgumentException("linha do dicionário: " + l);
        });
        List<String> names = new ArrayList<>(d.stats.keySet());
        names.sort(Comparator.comparingInt(String::length).reversed());
        String all = String.join("|", names.stream().map(n -> n.replace(" ", GAP)).toList());
        if (!all.isEmpty()) {
            d.stat = Pattern.compile(ICON + "\\b(" + all + ")\\b(?!')");
            d.anyStat = ICON + "\\b(?:" + all + ")\\b(?!')";
            d.line = Pattern.compile("(" + ICON + ")(" + all + "): (?=[+\\-]?\\d)");
        }
        List<String> wrong = new ArrayList<>();
        for (String[] p : phrases) {
            try {
                d.phrase(p[0], p[1]);
            } catch (IllegalArgumentException e) {
                wrong.add(e.getMessage());
            }
        }
        if (!wrong.isEmpty()) throw new IllegalArgumentException(String.join("\n", wrong));
        d.wild.values().forEach(l -> l.sort(Comparator.comparingInt(Wild::weight).reversed()));
        return d;
    }

    private void phrase(String in, String out) {
        in = in.replace("# $", "#$");
        boolean one = !ENDED.matcher(in).find() && in.split(" ").length < 6;
        if (in.indexOf('*') < 0 && in.indexOf('@') < 0) {
            String key = key(in, tokens(in));
            if (!key.equals(in)) throw new IllegalArgumentException("no dicionário, " + in + " deve ser " + key);
            if (exact.put(key, new Exact(out, one)) != null) throw new IllegalArgumentException("repetida no dicionário: " + in);
            return;
        }
        StringBuilder regex = new StringBuilder();
        StringBuilder kinds = new StringBuilder();
        int weight = 0;
        for (char c : in.toCharArray()) {
            if (c == '#') regex.append('(').append(NUM).append(')');
            else if (c == ' ') regex.append(GAP + "+?");
            else if (c == '$') regex.append(" ?(").append(anyStat).append(')');
            else if (c == '*') regex.append(NAME);
            else if (c == '@') regex.append(PLAYER);
            else {
                regex.append(Pattern.quote(String.valueOf(c)));
                weight++;
                continue;
            }
            if (c != ' ') kinds.append(c);
        }
        String first = in.split(" ", 2)[0];
        wild.computeIfAbsent(first.matches("[\\p{L}'\\-]+:?") ? first : "", k -> new ArrayList<>()).add(new Wild(Pattern.compile(regex.toString(), Pattern.DOTALL), kinds.toString(), out, weight, one));
    }

    public int size() { return exact.size() + wild.values().stream().mapToInt(List::size).sum(); }

    /** Só um nome, ou algo que o dicionário traduz: uma frase desconhecida no meio deixaria metade em inglês. */
    private boolean name(String text) {
        String made = term(text);
        return !NOT_NAME.matcher(made).find() || !made.equals(text.replace('\n', ' ').replaceFirst("^the ", ""));
    }

    /** O nome ou a palavra em português; o mesmo texto se não há. */
    public String term(String text) {
        text = text.replace('\n', ' ');
        if (text.startsWith("the ")) text = text.substring(4);
        String t = terms.get(text);
        if (t != null) return t;
        if (AND.matcher(text).find()) { // uma lista de nomes
            StringBuilder all = new StringBuilder();
            Matcher a = AND.matcher(text);
            int at = 0;
            while (a.find()) {
                all.append(term(text.substring(at, a.start()))).append(a.group().contains("and") ? " e " : ", ");
                at = a.end();
            }
            return all.append(term(text.substring(at))).toString();
        }
        if (TIME.matcher(text).find() && Character.isDigit(text.charAt(0))) return TIME.matcher(text).replaceAll(x -> {
            String one = x.group().toLowerCase(Locale.ROOT);
            return one.endsWith("s") ? TIMES.get(one.substring(0, one.length() - 1)) + "s" : TIMES.get(one);
        });
        if (text.endsWith(" mobs")) return "mobs do tipo " + term(text.substring(0, text.length() - 5)).strip().toLowerCase(Locale.ROOT);
        Matcher m = MARK.matcher(text); // um símbolo antes do nome
        return m.find() && (t = terms.get(text.substring(m.end()))) != null ? m.group() + t : text;
    }

    /** Uma frase ou várias. A frase que não é conhecida fica como está; nulo se nenhuma é. */
    public List<Piece> translate(String text) { return translate(text, true); }

    /** @param some se basta uma das frases ser conhecida */
    public List<Piece> translate(String text, boolean some) {
        List<Piece> all = new ArrayList<>();
        boolean any = false;
        int at = 0;
        Matcher stop = STOP.matcher(text);
        while (at < text.length()) {
            List<Piece> one = null;
            int end = at;
            // A frase inteira primeiro: há traduções que juntam duas
            for (int next = text.length(); one == null && next > at; next = before(stop, at, next)) {
                one = sentence(text.substring(at, next).stripTrailing(), at);
                end = next;
            }
            if (one == null) {
                if (!some) return null;
                end = after(stop, at, text.length());
                one = List.of(new Piece(text.substring(at, end).stripTrailing(), at, true));
            } else any = true;
            if (at > 0) all.add(new Piece(text.charAt(at - 1) == '\n' && ended(text, at) ? "\n" : " ", at, false));
            all.addAll(one);
            at = end;
            while (at < text.length() && Character.isWhitespace(text.charAt(at))) at++;
        }
        return any ? all : null;
    }

    /** A linha de cima acabou de propósito: a próxima palavra ainda caberia nela. */
    private static boolean ended(String text, int at) {
        int longest = 0;
        for (String l : text.split("\n")) longest = Math.max(longest, l.length());
        int next = at;
        while (next < text.length() && !Character.isWhitespace(text.charAt(next))) next++;
        return at - 1 - (text.lastIndexOf('\n', at - 2) + 1) + 1 + next - at <= longest - 4;
    }

    /** Onde acaba a primeira frase. */
    private static int after(Matcher stop, int at, int end) {
        stop.reset();
        while (stop.find()) if (stop.start() > at) return stop.start();
        return end;
    }

    /** O último fim de frase entre os dois; o começo se não há. */
    private static int before(Matcher stop, int at, int end) {
        int last = at;
        stop.reset();
        while (stop.find() && stop.start() < end) if (stop.start() > at) last = stop.start();
        return last;
    }

    /**
     * Uma descrição inteira. As frases vêm quebradas em várias linhas, e uma linha vazia separa os blocos.
     *
     * @param lines sem espaços nas pontas
     */
    public List<Part> parts(List<String> lines) {
        List<Part> all = new ArrayList<>();
        int i = 0;
        while (i < lines.size()) {
            int end = i;
            while (end + 1 < lines.size() && !lines.get(i).isEmpty() && !lines.get(end + 1).isEmpty()) end++;
            Part part = null;
            for (int last = end; part == null && last >= i; last--) {
                List<Piece> made = translate(String.join("\n", lines.subList(i, last + 1)), false);
                if (made != null) part = new Part(i, last, made);
            }
            // Um título fica sozinho na linha dele, mesmo sem tradução
            if (part == null && (i == end || !TITLE.matcher(lines.get(i)).matches())) {
                List<Piece> made = translate(String.join("\n", lines.subList(i, end + 1)), true);
                if (made != null) part = new Part(i, end, made);
            }
            if (part == null) {
                int last = i; // o resto de uma frase que não é conhecida
                boolean title = TITLE.matcher(lines.get(i)).matches();
                while (last < end && (Character.isLowerCase(lines.get(last + 1).charAt(0)) || !title && !OVER.matcher(lines.get(last)).find() && (OPEN.matcher(lines.get(last)).find() || !LIST.matcher(lines.get(last + 1)).find()))) last++;
                part = new Part(i, last, null);
            }
            all.add(part);
            i = part.last + 1;
        }
        return all;
    }

    private List<Piece> sentence(String text, int at) {
        if (text.isBlank()) return null;
        List<Piece> whole = body(text, at);
        if (whole != null) return whole;
        Matcher m = MARK.matcher(text);
        if (!m.find()) return null;
        List<Piece> rest = body(text.substring(m.end()), at + m.end());
        if (rest == null) return null;
        List<Piece> all = new ArrayList<>();
        all.add(new Piece(m.group(), at, true));
        all.addAll(rest);
        return all;
    }

    private List<Piece> body(String text, int at) {
        Matcher m = line.matcher(text);
        if (m.lookingAt() && text.indexOf('\n') < 0) { // "Strength: +30 (+5)"
            return List.of(new Piece(m.group(1) + stats.get(m.group(2)), at, false), new Piece(": ", at + m.end(2), false), new Piece(text.substring(m.end()), at + m.end(), true));
        }
        m = RARITY.matcher(text);
        if (m.matches()) return rarity(m, at);
        List<Token> tokens = tokens(text);
        String key = key(text, tokens);
        boolean many = text.indexOf('\n') >= 0;
        if (terms.containsKey(text)) return List.of(new Piece(terms.get(text), at, false));
        Exact out = exact.get(key);
        if (out != null && !(out.one && many)) {
            List<Piece> made = fill(out.out, text, tokens, at);
            if (made != null) return made;
        }
        for (String bucket : new String[] {text.split("[ \\n]", 2)[0], ""}) {
            for (Wild w : wild.getOrDefault(bucket, List.of())) {
                if (w.one && many) continue;
                Matcher in = w.in.matcher(text);
                if (!in.matches()) continue;
                List<Token> found = new ArrayList<>();
                for (int i = 0; i < w.kinds.length(); i++) found.add(new Token(w.kinds.charAt(i), in.start(i + 1), in.end(i + 1)));
                if (found.stream().anyMatch(t -> t.kind == '*' && !name(text.substring(t.start, t.end)))) continue;
                List<Piece> made = fill(w.out, text, found, at);
                if (made != null) return made;
            }
        }
        return null;
    }

    private List<Piece> rarity(Matcher m, int at) {
        String[] type = m.group(3) == null ? new String[] {"", "m"} : types.get(m.group(3));
        if (type == null) return null;
        String word = RARITIES.get(m.group(2))[FORMS.indexOf(type[1])];
        List<Piece> all = new ArrayList<>();
        if (m.group(1) != null) all.add(new Piece(m.group(1), at, true));
        all.add(new Piece((type[0].isEmpty() ? "" : type[0] + " ") + word, at + m.start(2), false));
        if (m.group(4) != null) all.add(new Piece(m.group(4), at + m.start(4), true));
        return all;
    }

    private List<Token> tokens(String text) {
        List<Token> all = new ArrayList<>();
        Matcher s = stat.matcher(text);
        while (s.find()) all.add(new Token('$', s.start(), s.end()));
        Matcher n = NUMBER.matcher(text);
        while (n.find()) {
            int start = n.start();
            if (all.stream().noneMatch(t -> start >= t.start && start < t.end)) all.add(new Token('#', start, n.end()));
        }
        all.sort(Comparator.comparingInt(Token::start));
        return all;
    }

    private static String key(String text, List<Token> tokens) {
        StringBuilder key = new StringBuilder();
        int at = 0;
        for (Token t : tokens) {
            key.append(text, at, t.start).append(t.kind);
            at = t.end;
        }
        return SPACES.matcher(key.append(text.substring(at)).toString().replaceAll("[\\ue000-\\uf8ff]", " ")).replaceAll(" ").strip().replace("# $", "#$");
    }

    /** Põe cada número, atributo e nome no lugar dele. Em {@code out}, {@code {#2}} é o segundo número, para quando a ordem muda. */
    private List<Piece> fill(String out, String text, List<Token> tokens, int at) {
        List<Piece> all = new ArrayList<>();
        Map<Character, Integer> next = new HashMap<>();
        StringBuilder words = new StringBuilder();
        int from = tokens.isEmpty() || tokens.getFirst().start > 0 ? 0 : -1;
        int mark = from;
        int last = -1;
        for (int i = 0; i < out.length(); i++) {
            char c = out.charAt(i);
            int which = -1;
            if (c == '{' && i + 3 < out.length() && out.charAt(i + 3) == '}') {
                c = out.charAt(i + 1);
                which = out.charAt(i + 2) - '1';
                i += 3;
            } else if (c == '#' || c == '$' || c == '*' || c == '@') which = next.merge(c, 1, Integer::sum) - 1;
            if (which < 0) {
                words.append(c);
                continue;
            }
            Token t = nth(tokens, c, which);
            if (t == null) return null; // o texto tinha a própria marca, como em "Edition: #???"
            if (c == '$' && t.start == last && words.toString().equals(" ")) words.setLength(0); // "+5❁ Strength" vem sem espaço
            last = t.end;
            if (c == '$') agree(words, stat(text.substring(t.start, t.end)));
            if (!words.isEmpty()) all.add(new Piece(words.toString(), at + Math.max(0, mark), false));
            words.setLength(0);
            int start = c == '*' && text.startsWith("the ", t.start) ? t.start + 4 : t.start; // "Cai de: the Puck"
            String own = text.substring(start, t.end);
            String shown = c == '$' ? stat(own) : c == '*' ? term(own) : own;
            boolean same = shown.equals(own);
            all.add(new Piece(shown, at + (same ? start : firstInk(text, t)), same));
            mark = Math.min(t.end, text.length() - 1); // o que vem depois tem a cor do que vinha depois
            while (mark < text.length() - 1 && text.charAt(mark) == ' ') mark++;
        }
        if (!words.isEmpty()) all.add(new Piece(words.toString(), at + Math.max(0, mark), false));
        return all;
    }

    /** "seu Força" vira "sua Força": quem escreveu a frase não sabia qual atributo viria. */
    private static void agree(StringBuilder words, String stat) {
        Matcher m = BEFORE.matcher(words);
        if (!m.find()) return;
        Matcher first = Pattern.compile("\\p{L}+").matcher(stat);
        if (!first.find() || first.group().equals("Corações") || first.group().equals("Pontos")) return;
        int form = FEMALE.contains(first.group()) ? 1 : 0;
        for (int i = 2; i > 0; i--) { // "do seu" são duas palavras a concordar
            String word = m.group(i);
            if (word == null || word.equalsIgnoreCase("a")) continue; // "imunidade a dano": esse não é artigo
            String now = PAIRS.get(word.toLowerCase(Locale.ROOT))[form];
            if (Character.isUpperCase(word.charAt(0))) now = Character.toUpperCase(now.charAt(0)) + now.substring(1);
            words.replace(m.start(i), m.end(i), now);
        }
    }

    private static int firstInk(String text, Token t) {
        int i = t.start;
        while (i < t.end - 1 && text.charAt(i) == ' ') i++;
        return i;
    }

    private static Token nth(List<Token> tokens, char kind, int n) {
        for (Token t : tokens) if (t.kind == kind && n-- == 0) return t;
        return null;
    }

    private String stat(String own) {
        Matcher m = stat.matcher(own);
        return m.find() ? own.substring(0, m.start(1)) + stats.get(m.group(1).replace('\n', ' ')) + own.substring(m.end(1)) : own;
    }

    /** Só o texto, para os testes e a medida. */
    public String plain(String text) {
        List<Piece> made = translate(text);
        if (made == null) return null;
        StringBuilder all = new StringBuilder();
        for (Piece p : made) all.append(p.text());
        return all.toString();
    }
}
