package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.SafariBook.Run;
import com.exemplo.paivapack.core.SafariBook.Sparkle;
import com.exemplo.paivapack.core.SafariRun.Mode;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;

/**
 * Partidas antigas do Safari, tiradas dos logs do jogo ou de um chat guardado em .json. Só lê: nada é mudado nem sai do computador.
 * As regras de começo, fim e dono seguem o Sparkling Mutuals (LGPL-2.1).
 */
public final class SafariLogs {
    /** @param own a conta de quem é o arquivo: verdadeiro, falso ou nulo quando nada no arquivo diz */
    record File(String name, List<Line> lines, Boolean own, Boolean hypixel, long first, long last) { }

    record Line(long at, String text) { }

    /** @param broken arquivos que não abriram @param others de outra conta @param unknown com Safari, mas sem dizer de quem */
    public record Found(List<Run> runs, List<Sparkle> sparkles, int files, int broken, int others, int unknown) { }

    private static final Pattern NAME = Pattern.compile("^(\\d{4})-(\\d{2})-(\\d{2})-(\\d+).*\\.(?:log.*|json)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern TIME = Pattern.compile("^\\[(?:[^\\s\\]]+ )?(\\d{2}):(\\d{2}):(\\d{2})(?:[.,]\\d+)?] ?(.*)$");
    private static final Pattern USER = Pattern.compile("Setting user: (\\w{1,16})$");
    private static final Pattern SERVER = Pattern.compile("Connecting to ([\\w.-]+)(?:\\.)?, \\d+$");
    private static final String CHAT = "[CHAT] ";
    private static final String HEADER = "SAFARI REWARD SUMMARY";
    private static final int DEEP = 6;
    private static final int MOST_FILES = 5_000;
    private static final long MOST_BYTES = 256L << 20;
    /** Um chat em .json vai inteiro para a memória. */
    private static final long MOST_JSON = 32L << 20;
    /** Em uma leitura, somando todos os arquivos já abertos. */
    private static final long MOST_ALL = 4L << 30;
    private static final int LONGEST_LINE = 1 << 20;
    private static final int MOST_LINES = 200_000;
    /** O log troca de arquivo à meia-noite com o jogo aberto: o seguinte é do mesmo dono. */
    private static final long JOINED = 5 * 60_000;
    /** O resumo pode chegar um pouco depois do fim. */
    private static final long LATE = 15_000;

    private SafariLogs() { }

    public static boolean readable(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        return n.endsWith(".log") || n.endsWith(".log.gz") || n.matches(".*\\.log \\(\\d+\\)\\.gz") || n.endsWith(".json");
    }

    /** Abrir uma pasta de rede manda o usuário e a senha do Windows, cifrados, para quem a serve: um texto no chat poderia pedir isso. */
    static boolean local(Path path) {
        String all = path.toAbsolutePath().toString();
        return !path.toString().startsWith("\\\\") && !path.toString().startsWith("//") && !all.startsWith("\\\\") && !all.startsWith("//");
    }

    /** Os arquivos de uma escolha: pastas e arquivos soltos. Atalhos de pasta não são seguidos. */
    static List<Path> files(List<Path> chosen) throws IOException {
        Set<Path> all = new HashSet<>();
        for (Path root : chosen) {
            if (!local(root)) throw new IOException("só pastas deste computador");
            if (Files.isSymbolicLink(root)) continue;
            Files.walkFileTree(root, Set.of(), DEEP, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes a) { return a.isOther() || a.isSymbolicLink() ? FileVisitResult.SKIP_SUBTREE : FileVisitResult.CONTINUE; }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes a) {
                    if (a.isRegularFile() && readable(file.getFileName().toString())) all.add(file.toAbsolutePath().normalize());
                    return all.size() >= MOST_FILES ? FileVisitResult.TERMINATE : FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFileFailed(Path file, IOException e) { return FileVisitResult.CONTINUE; }
            });
        }
        return List.copyOf(all);
    }

    /** @param me o nome da conta @param active o log do jogo aberto, onde a última partida ainda pode estar no meio; pode ser nulo */
    public static Found read(List<Path> chosen, String me, Path active, ZoneId zone) throws IOException {
        List<File> files = new ArrayList<>();
        int broken = 0;
        List<Path> paths = files(chosen);
        long[] left = {MOST_ALL};
        for (Path p : paths) {
            try {
                files.add(open(p, me, zone, left));
            } catch (IOException | RuntimeException e) {
                broken++; // nada do que foi lido de um arquivo estragado vale
            }
            if (left[0] <= 0) throw new IOException("grande demais");
        }
        Path now = active == null ? null : active.toAbsolutePath().normalize();
        return join(files, me, now == null ? "" : now.toString(), paths.size(), broken);
    }

    private static File open(Path path, String me, ZoneId zone, long[] left) throws IOException {
        String name = path.toString();
        String low = name.toLowerCase(Locale.ROOT);
        boolean json = low.endsWith(".json");
        long changed = Files.getLastModifiedTime(path).toMillis();
        Matcher m = NAME.matcher(path.getFileName().toString());
        LocalDate day = m.matches() ? LocalDate.of(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3))) : null;
        try (InputStream raw = Files.newInputStream(path);
             InputStream in = new Bounded(low.endsWith(".gz") ? new GZIPInputStream(raw) : raw, json, left);
             BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPLACE).onUnmappableCharacter(CodingErrorAction.REPLACE)))) {
            return json ? json(name, r, me) : log(name, r, me, day, changed, zone);
        }
    }

    /** Um arquivo pequeno pode abrir em um enorme. */
    private static final class Bounded extends FilterInputStream {
        private final long[] all;
        private final boolean oneLine;
        private long left;
        private int line;

        /** @param oneLine um .json inteiro cabe em uma linha @param all o que resta para a leitura toda */
        Bounded(InputStream in, boolean oneLine, long[] all) {
            super(in);
            this.oneLine = oneLine;
            this.all = all;
            left = oneLine ? MOST_JSON : MOST_BYTES;
        }

        @Override
        public int read() throws IOException {
            byte[] one = new byte[1];
            return read(one, 0, 1) < 0 ? -1 : one[0] & 0xFF;
        }

        @Override
        public int read(byte[] b, int off, int len) throws IOException {
            int n = super.read(b, off, len);
            if (n < 0) return n;
            all[0] -= n;
            if ((left -= n) < 0 || all[0] < 0) throw new IOException("grande demais");
            for (int i = off; i < off + n && !oneLine; i++) if ((line = b[i] == '\n' ? 0 : line + 1) > LONGEST_LINE) throw new IOException("linha grande demais");
            return n;
        }
    }

    /** @param day o dia no nome do arquivo; sem ele, vale o dia em que o arquivo mudou pela última vez */
    static File log(String name, BufferedReader in, String me, LocalDate day, long changed, ZoneId zone) throws IOException {
        record Raw(int days, LocalTime time, String text) { }
        List<Raw> kept = new ArrayList<>();
        Boolean own = null;
        Boolean hypixel = null;
        LocalTime before = null;
        LocalTime first = null;
        int days = 0;
        for (String line; (line = in.readLine()) != null; ) {
            if (kept.size() > MOST_LINES) throw new IOException("grande demais");
            Matcher m = TIME.matcher(line);
            if (!m.matches()) continue;
            LocalTime at;
            try {
                at = LocalTime.of(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3)));
            } catch (java.time.DateTimeException e) {
                continue;
            }
            if (before != null && at.toSecondOfDay() < before.toSecondOfDay() - 3600) days++;
            before = at;
            if (first == null) first = at;
            String rest = m.group(4);
            int chat = rest.indexOf(CHAT);
            if (chat < 0) {
                Matcher user = USER.matcher(rest);
                if (user.find()) own = user.group(1).equalsIgnoreCase(me);
                Matcher server = SERVER.matcher(rest);
                if (server.find()) {
                    hypixel = main(server.group(1));
                    kept.add(new Raw(days, at, null));
                }
                continue;
            }
            String text = clean(rest.substring(chat + CHAT.length()));
            if (Boolean.FALSE.equals(hypixel) || !useful(text)) continue;
            kept.add(new Raw(days, at, text));
            String who = SafariText.entered(text);
            if (own == null && who != null && who.equalsIgnoreCase(me)) own = true;
        }
        LocalDate start = day;
        if (start == null) {
            ZonedDateTime end = Instant.ofEpochMilli(changed).atZone(zone);
            // Mexido depois da meia-noite, mas escrito antes dela
            start = end.toLocalDate().minusDays(days + (before != null && before.toSecondOfDay() > end.toLocalTime().toSecondOfDay() + 3600 ? 1 : 0));
        }
        LocalDate from = start;
        List<Line> lines = new ArrayList<>();
        for (Raw r : kept) lines.add(new Line(from.plusDays(r.days).atTime(r.time).atZone(zone).toInstant().toEpochMilli(), r.text));
        long a = first == null ? changed : from.atTime(first).atZone(zone).toInstant().toEpochMilli();
        long b = before == null ? changed : from.plusDays(days).atTime(before).atZone(zone).toInstant().toEpochMilli();
        return new File(name, lines, own, hypixel, a, b);
    }

    /** Um chat guardado por outro mod: uma lista, ou um objeto com "entries". Só o que tem hora e texto conta. */
    static File json(String name, BufferedReader in, String me) {
        JsonElement root = JsonParser.parseReader(in);
        if (root.isJsonObject()) root = root.getAsJsonObject().get("entries");
        List<Line> lines = new ArrayList<>();
        Boolean own = null;
        if (root != null && root.isJsonArray()) for (JsonElement e : root.getAsJsonArray()) {
            if (!e.isJsonObject()) continue;
            JsonObject o = e.getAsJsonObject();
            long at = time(first(o, "timestamp", "time", "date", "at"));
            JsonElement said = first(o, "message", "text", "content", "line");
            if (at <= 0 || said == null || !said.isJsonPrimitive()) continue;
            JsonElement server = o.get("server");
            if (server != null && server.isJsonPrimitive() && !main(server.getAsString())) continue;
            for (String one : said.getAsString().split("\n")) {
                String text = clean(one);
                if (!useful(text)) continue;
                lines.add(new Line(at, text));
                String who = SafariText.entered(text);
                if (who != null && who.equalsIgnoreCase(me)) own = true;
            }
        }
        lines.sort(Comparator.comparingLong(Line::at));
        return new File(name, lines, own, true, lines.isEmpty() ? 0 : lines.getFirst().at, lines.isEmpty() ? 0 : lines.getLast().at);
    }

    private static JsonElement first(JsonObject o, String... names) {
        for (String n : names) if (o.has(n) && !o.get(n).isJsonNull()) return o.get(n);
        return null;
    }

    private static long time(JsonElement e) {
        if (e == null || !e.isJsonPrimitive()) return 0;
        String s = e.getAsString();
        try {
            if (!s.matches("\\d+(?:\\.\\d+)?")) return OffsetDateTime.parse(s).toInstant().toEpochMilli();
            double n = Double.parseDouble(s);
            return (long) (n < 100_000_000_000.0 ? n * 1000 : n);
        } catch (RuntimeException x) {
            return 0;
        }
    }

    private static boolean main(String host) {
        String h = host.toLowerCase(Locale.ROOT);
        return (h.equals("hypixel.net") || h.endsWith(".hypixel.net")) && !h.startsWith("alpha");
    }

    private static String clean(String text) { return text.replaceAll("§.", "").strip(); }

    /** O que conta uma partida; o resto do chat nem fica na memória. */
    private static boolean useful(String text) {
        return !SafariText.player(text) && (text.equals(HEADER) || text.startsWith("+") || text.startsWith("CAPTURE! ") || text.startsWith("LOOT SHARE! ") || text.startsWith("SPARKLING! ") || text.startsWith("MACAW! ")
                || text.startsWith("HOTSPOT! ") || text.startsWith("Sending to server ") || SafariText.entered(text) != null);
    }

    private static Found join(List<File> files, String me, String active, int seen, int broken) {
        List<File> sorted = files.stream().filter(f -> f.last > 0).sorted(Comparator.comparingLong(File::first).thenComparing(File::name)).toList();
        List<Run> runs = new ArrayList<>();
        List<Sparkle> sparkles = new ArrayList<>();
        int others = 0;
        int unknown = 0;
        File before = null;
        Boolean own = null;
        Boolean hypixel = null;
        Reader reader = new Reader(me, runs, sparkles);
        for (File f : sorted) {
            boolean joined = before != null && f.first >= before.last && f.first - before.last <= JOINED;
            own = f.own != null ? f.own : joined ? own : null;
            Boolean main = f.hypixel != null ? f.hypixel : joined ? hypixel : null;
            hypixel = main;
            before = f;
            boolean safari = f.lines.stream().anyMatch(l -> l.text != null && !l.text.startsWith("Sending") && !l.text.startsWith("+"));
            if (!joined) reader.leave(0);
            if (Boolean.FALSE.equals(own) || own == null || Boolean.FALSE.equals(main)) {
                if (safari && Boolean.FALSE.equals(own)) others++;
                else if (safari && own == null) unknown++;
                reader.leave(0);
                continue;
            }
            for (Line l : f.lines) reader.read(l);
            if (f.name.equals(active)) reader.drop();
        }
        reader.leave(0);
        return new Found(List.copyOf(runs), List.copyOf(sparkles), seen, broken, others, unknown);
    }

    /** Refaz as partidas, uma frase por vez. */
    private static final class Reader {
        private final String me;
        private final List<Run> runs;
        private final List<Sparkle> sparkles;
        private final Set<String> people = new HashSet<>();
        private Run run;
        private SafariRun live;
        private List<Sparkle> found = new ArrayList<>();
        private boolean summary;
        private long ended;

        Reader(String me, List<Run> runs, List<Sparkle> sparkles) {
            this.me = me;
            this.runs = runs;
            this.sparkles = sparkles;
        }

        void read(Line l) {
            if (l.text == null) { // outro servidor
                leave(l.at);
                return;
            }
            String text = l.text;
            var hotspot = SafariText.hotspot(text);
            String who = SafariText.entered(text);
            if (hotspot != null || who != null && who.equalsIgnoreCase(me)) {
                // A entrada e o hotspot são duas frases da mesma partida
                if (run == null || ended > 0 || l.at - run.start > 60_000 || hotspot != null && !run.hotspot.isEmpty()) {
                    leave(l.at);
                    run = new Run();
                    run.start = l.at;
                    run.old = true;
                    live = new SafariRun(l.at);
                }
                if (hotspot != null) run.hotspot = hotspot.label;
            }
            if (run == null) return;
            if (who != null) people.add(who.toLowerCase(Locale.ROOT));
            if (text.equals(HEADER)) {
                summary = true;
                finish(l.at);
                return;
            }
            if (ended > 0 && l.at - ended > LATE) {
                leave(l.at);
                return;
            }
            if (summary) SafariBook.summary(run, text);
            if (text.startsWith("Sending to server ") && l.at - run.start > 20_000) finish(l.at);
            if (ended > 0) return;
            run.feathers += SafariBook.feathers(text);
            var bright = SafariBook.sparkling(text);
            if (bright != null) {
                Sparkle s = new Sparkle();
                s.at = l.at;
                s.player = bright.player();
                s.critter = bright.critter();
                s.mine = bright.player().equalsIgnoreCase(me);
                found.add(s);
                run.sparklings.add(bright.player() + ":" + bright.critter());
                if (s.mine) run.mine++;
            }
            SafariText.Catch caught = SafariText.caught(text);
            if (caught == null) return;
            String name = caught.critter().name();
            live.caught(caught, l.at);
            run.all.merge(name, 1, Integer::sum);
            if (caught.own()) run.own.merge(name, 1, Integer::sum);
            else people.add(caught.by().toLowerCase(Locale.ROOT));
            if (caught.shards() > 0) run.shards.merge(name, caught.shards(), Integer::sum);
            if (run.full == 0 && run.all.size() == SafariList.all().size()) run.full = l.at - run.start;
        }

        private void finish(long at) {
            if (ended > 0) return;
            ended = at;
            run.time = at - run.start;
        }

        /** @param at zero quando o fim não foi visto: o tempo fica sem valor */
        void leave(long at) {
            if (run != null) {
                if (ended == 0 && at > 0 && at - run.start <= SafariBook.LONGEST) finish(at);
                people.add(me.toLowerCase(Locale.ROOT));
                run.size = Math.min(4, people.size());
                for (var b : SafariList.Biome.values()) {
                    Long split = live.split(b, Mode.UNIQUE);
                    if (split != null) run.splits.put(b.label, split);
                }
                if (!run.all.isEmpty() || run.essence > 0) {
                    runs.add(run);
                    sparkles.addAll(found);
                }
            }
            forget();
        }

        /** O jogo aberto ainda está escrevendo este arquivo: o que não terminou é da partida de agora. */
        void drop() {
            if (run != null && ended == 0) forget();
        }

        private void forget() {
            run = null;
            live = null;
            found = new ArrayList<>();
            people.clear();
            summary = false;
            ended = 0;
        }
    }
}
