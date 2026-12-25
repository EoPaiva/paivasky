package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Os eventos das minas: qual está acontecendo, onde e até quando. A barra do topo manda; o chat chega antes e cobre o que ela não mostra. */
public final class MineEvents {
    /** Quanto dura cada um, segundo a wiki, e quanto é preciso fazer sozinho para levar o prêmio bom. */
    public enum Kind {
        RAID("Goblin Raid", 300, true, 25), RAFFLE("Raffle", 180, true, 10), GOURMAND("Mithril Gourmand", 600, true, 10),
        POWDER("2x Powder", 900, false, 0), TOGETHER("Better Together", 1080, false, 0),
        STAR("Fallen Star", 340, true, 0), GHAST("Powder Ghast", 60, true, 0);

        public final String title;
        public final int seconds;
        /** Se acontece em um lugar só. */
        public final boolean placed;
        public final int need;

        Kind(String title, int seconds, boolean placed, int need) {
            this.title = title;
            this.seconds = seconds;
            this.placed = placed;
            this.need = need;
        }

        /** Os que o servidor marca de tempos em tempos, um por vez. O Garry só leva até os que têm lugar. */
        public boolean planned() { return this != STAR && this != GHAST; }

        static Kind of(String name) {
            for (Kind k : values()) if (k.title.equalsIgnoreCase(name.strip())) return k;
            return null;
        }
    }

    /** @param place vazio enquanto não se sabe, ou se é na ilha inteira */
    public record Event(Kind kind, String place, long from, long until) {
        public long left(long now) { return Math.max(0, until - now); }

        public double part(long now) { return Math.clamp(left(now) / (kind.seconds * 1000.0), 0, 1); }
    }

    /** O que o placar conta. Negativo se ele não diz. @param full se a meta de todos já foi batida */
    public record Progress(int mine, int left, boolean full) { }

    private static final Pattern PASSIVE = Pattern.compile("PASSIVE EVENT (.+?) RUNNING FOR (\\S+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern ACTIVE = Pattern.compile("EVENT (.+?) ACTIVE IN (.+) FOR (\\S+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern CLOCK = Pattern.compile("(?:(\\d+):)?(\\d+):(\\d\\d)|(?:(\\d+)m)?(?:(\\d+)s)?");
    private static final Pattern SOON = Pattern.compile("⚑ ?The (.+) event starts in (\\d+) seconds!");
    private static final Pattern TURN = Pattern.compile("\\s+([A-Z0-9 ]+) (STARTED|ENDED)!");
    private static final Pattern GO = Pattern.compile("(?:Go to|wants some Tasty Mithril from) (.+?)(?: ?\\(or talk to Garry\\).*|\\.)?$");
    private static final Pattern STAR = Pattern.compile("A Fallen Star has crashed at (.+?)!");
    private static final Pattern GHAST = Pattern.compile("Find the Powder Ghast near (.+?)!");
    private static final Pattern MINE = Pattern.compile("(?:Tickets|Your kills|Your Tasty Mithril): ([\\d,]+)");
    private static final Pattern LEFT = Pattern.compile("Remaining: (?:([\\d,]+)|(FULL)).*");
    /** O chat manda o lugar algumas linhas depois do começo. */
    private static final long LINES = 3000;
    private static final long LOST = 5000;
    private static final long DRIFT = 1500;

    private final Map<Kind, Event> events = new EnumMap<>(Kind.class);
    private final Map<Kind, Long> barred = new EnumMap<>(Kind.class);
    private final List<Kind> told = new ArrayList<>();
    private final UnaryOperator<String> placeName;

    /** @param placeName o nome certo de um lugar, como o mapa escreve */
    public MineEvents(UnaryOperator<String> placeName) { this.placeName = placeName; }

    /** O evento que começa em instantes, ou nulo. */
    public static Kind soon(String message) {
        Matcher m = SOON.matcher(message);
        return m.find() ? Kind.of(m.group(1)) : null;
    }

    /** Quantos segundos diz um relógio como 4:32, 12m ou 45s; negativo se não é um. */
    static int seconds(String clock) {
        Matcher m = CLOCK.matcher(clock);
        if (clock.isEmpty() || !m.matches()) return -1;
        if (m.group(3) != null) return number(m.group(1)) * 3600 + number(m.group(2)) * 60 + number(m.group(3));
        return number(m.group(4)) * 60 + number(m.group(5));
    }

    private static int number(String text) { return text == null ? 0 : Digits.whole(text); }

    /** @return o evento que acabou de terminar, ou nulo */
    public Kind hear(String message, long now) {
        Kind over = null;
        for (String line : message.split("\n")) {
            Matcher turn = TURN.matcher(line.stripTrailing());
            Kind kind = turn.matches() ? Kind.of(turn.group(1)) : null;
            if (kind != null && turn.group(2).equals("STARTED")) start(kind, "", now, now + kind.seconds * 1000L);
            else if (kind != null && events.containsKey(kind)) {
                drop(kind);
                over = kind;
            }
            Matcher star = STAR.matcher(line);
            if (star.find() && ours(line, star.start())) again(Kind.STAR, star.group(1), now);
            Matcher ghast = GHAST.matcher(line);
            if (ghast.find() && ours(line, ghast.start())) again(Kind.GHAST, ghast.group(1), now);
            Matcher go = GO.matcher(line.strip());
            Event open = main();
            if (open != null && open.kind.placed && open.place.isEmpty() && now - open.from <= LINES && go.find()) place(open, go.group(1));
            if (line.contains("Don Expresso is leaving in 1 minute!")) until(Kind.GOURMAND, now + 60_000);
            if (line.contains("Don Expresso is leaving in 20 seconds!")) until(Kind.GOURMAND, now + 20_000);
        }
        return over;
    }

    /** Uma barra do topo da tela. */
    public void bar(String text, long now) {
        Matcher m = PASSIVE.matcher(text);
        boolean passive = m.find();
        if (!passive && !(m = ACTIVE.matcher(text)).find()) return;
        Kind kind = Kind.of(m.group(1));
        int seconds = seconds(m.group(passive ? 2 : 3));
        if (kind == null || seconds < 0) return;
        long until = now + seconds * 1000L;
        Event known = events.get(kind);
        if (known == null) start(kind, passive ? "" : placeName.apply(m.group(2)), now, until);
        else {
            if (!passive && known.place.isEmpty()) place(known, m.group(2));
            if (Math.abs(known.until - until) > DRIFT) until(kind, until);
        }
        barred.put(kind, now);
    }

    /** Antes do aviso do jogo só há um símbolo. Com dois-pontos, foi um jogador que escreveu a frase. */
    private static boolean ours(String line, int from) { return line.lastIndexOf(':', from) < 0; }

    private void again(Kind kind, String place, long now) {
        drop(kind);
        start(kind, placeName.apply(place), now, now + kind.seconds * 1000L);
    }

    private void start(Kind kind, String place, long now, long until) {
        if (kind.planned()) for (Kind k : Kind.values()) if (k.planned()) drop(k);
        events.put(kind, new Event(kind, place, now, until));
    }

    private void drop(Kind kind) {
        events.remove(kind);
        barred.remove(kind);
        told.remove(kind);
    }

    private void place(Event e, String place) { events.put(e.kind, new Event(e.kind, placeName.apply(place), e.from, e.until)); }

    private void until(Kind kind, long until) { events.computeIfPresent(kind, (k, e) -> new Event(k, e.place, e.from, until)); }

    /** O Ghast está à vista: cada flecha que acerta faz ele ficar mais. */
    public void seen(Kind kind, long now) {
        Event e = events.get(kind);
        if (e != null && e.left(now) < 15_000) until(kind, now + 15_000);
    }

    /** O que está acontecendo, o marcado pelo servidor primeiro. */
    public List<Event> now(long now) {
        for (Event e : List.copyOf(events.values())) {
            Long bar = barred.get(e.kind);
            if (e.left(now) == 0 || bar != null && now - bar > LOST) drop(e.kind);
        }
        return List.copyOf(events.values());
    }

    public Event main() {
        for (Event e : events.values()) if (e.kind.planned()) return e;
        return null;
    }

    public Event get(Kind kind) { return events.get(kind); }

    /** Os que já dá para anunciar: o lugar vem depois do nome, então espera por ele um instante. */
    public List<Event> fresh(long now) {
        List<Event> all = now(now).stream().filter(e -> !told.contains(e.kind) && (!e.kind.placed || !e.place.isEmpty() || now - e.from > LINES)).toList();
        all.forEach(e -> told.add(e.kind));
        return all;
    }

    public void clear() {
        events.clear();
        barred.clear();
        told.clear();
    }

    public static Progress progress(List<String> board) {
        int mine = -1;
        int left = -1;
        boolean full = false;
        for (String line : board) {
            Matcher m = MINE.matcher(line);
            if (m.find()) mine = Digits.whole(m.group(1));
            Matcher l = LEFT.matcher(line);
            if (!l.find()) continue;
            full = l.group(2) != null;
            left = full ? 0 : Digits.whole(l.group(1));
        }
        return new Progress(mine, left, full);
    }

    /** Entregar tudo no fim rende mais: o prêmio de cada um cresce com o que ele leva. @param walk quantos blocos até lá */
    public static boolean deliver(Event e, int held, double walk, long now) {
        return e.kind == Kind.GOURMAND && held > 0 && e.left(now) < 60_000 + walk / 5 * 1000;
    }
}
