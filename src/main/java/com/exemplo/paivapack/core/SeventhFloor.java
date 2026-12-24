package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A luta do andar 7 contada em batidas do servidor. Falas e tempos vêm do NoammAddons (GPL-3.0) e do Odin (BSD-3-Clause). */
public final class SeventhFloor {
    public enum News { STUNNED, CRUSHED, STORM_DOWN, CORE, NECRON_DOWN, GATE, SECTION }

    /** Na ordem em que aparecem no painel. */
    public enum What { START, CRYSTALS, PILLAR, PAD, LIGHTNING, TERMINALS, GOLDOR, RELICS }

    /** @param left em batidas; vinte são um segundo */
    public record Timer(What what, long left) { }

    /** @param loop recomeça sozinho quando chega ao fim */
    private record Clock(long from, long lasts, boolean loop) { }

    /** Quanto cada um fez na parte dos terminais. */
    public record Work(int terminals, int levers, int devices) {
        public int all() { return terminals + levers + devices; }
    }

    private static final Pattern RELIC = Pattern.compile("(\\w{2,16}) picked the Corrupted (\\w{3,6}) Relic!");
    public static final int LEVERS = 2;

    private final Map<What, Clock> clocks = new EnumMap<>(What.class);
    private final Map<String, Work> work = new LinkedHashMap<>();
    private final List<Long> took = new ArrayList<>();
    private boolean pillar;
    private int section;
    private long sectionFrom;
    private int terminals;
    private int levers;
    private boolean device;
    private boolean gate;
    private boolean complete;
    private boolean first;
    private int last;

    public void leave() {
        clocks.clear();
        work.clear();
        took.clear();
        pillar = false;
        section = 0;
        clean();
    }

    private void clean() {
        terminals = levers = last = 0;
        device = gate = complete = first = false;
    }

    private void once(What what, long now, long lasts) { clocks.put(what, new Clock(now, lasts, false)); }

    /** @return o que acabou de acontecer, ou nulo */
    public News hear(String chat, long now, boolean master) {
        String text = chat.strip();
        switch (text) {
            case "[BOSS] Maxor: WELL! WELL! WELL! LOOK WHO'S HERE!" -> once(What.START, now, 83);
            case "[BOSS] Maxor: YOU TRICKED ME!", "[BOSS] Maxor: THAT BEAM! IT HURTS! IT HURTS!!" -> {
                once(What.CRYSTALS, now, 34);
                return News.STUNNED;
            }
            case "[BOSS] Storm: Pathetic Maxor, just like expected." -> {
                clocks.clear();
                clocks.put(What.PAD, new Clock(now, 20, true));
                once(What.LIGHTNING, now, 520);
            }
            case "[BOSS] Storm: ENERGY HEED MY CALL!", "[BOSS] Storm: THUNDER LET ME BE YOUR CATALYST!" -> {
                if (!pillar) once(What.PILLAR, now, 62);
                pillar = true;
            }
            case "[BOSS] Storm: Oof", "[BOSS] Storm: Ouch, that hurt!" -> { return News.CRUSHED; }
            case "[BOSS] Storm: I should have known that I stood no chance." -> {
                clocks.clear();
                once(What.TERMINALS, now, 64);
                return News.STORM_DOWN;
            }
            case "[BOSS] Goldor: Who dares trespass into my domain?" -> {
                clocks.clear();
                clocks.put(What.GOLDOR, new Clock(now, 60, true));
                work.clear();
                took.clear();
                clean();
                section = 1;
                sectionFrom = now;
            }
            case "The Core entrance is opening!" -> {
                clocks.remove(What.GOLDOR);
                if (section > 0) took.add(now - sectionFrom);
                section = 0;
                return News.CORE;
            }
            case "The gate has been destroyed!" -> {
                if (section == 0) return null;
                if (complete) next(now);
                else gate = true;
                return News.GATE;
            }
            case "[BOSS] Necron: All this, for nothing..." -> {
                if (master) once(What.RELICS, now, 61);
                return News.NECRON_DOWN;
            }
            default -> { return step(FightText.step(text), now); }
        }
        return null;
    }

    private News step(FightText.Step s, long now) {
        if (s == null || section == 0) return null;
        Work before = work.getOrDefault(s.name(), new Work(0, 0, 0));
        work.put(s.name(), switch (s.what()) {
            case "terminal" -> new Work(before.terminals + 1, before.levers, before.devices);
            case "lever" -> new Work(before.terminals, before.levers + 1, before.devices);
            default -> new Work(before.terminals, before.levers, before.devices + 1);
        });
        if (s.done() == 1) first = true;
        switch (s.what()) {
            case "terminal" -> terminals++;
            case "lever" -> levers++;
            // O aparelho de outra seção não muda a conta desta
            default -> device |= !first || last != s.done();
        }
        last = s.done();
        if (s.done() < s.all()) return null;
        complete = true;
        if (gate) next(now);
        return News.SECTION;
    }

    private void next(long now) {
        took.add(now - sectionFrom);
        sectionFrom = now;
        section = Math.min(4, section + 1);
        clean();
    }

    /** De 1 a 4 durante os terminais, ou zero. */
    public int section() { return section; }

    public int terminals() { return terminals; }

    /** A segunda seção tem um terminal a mais. */
    public int terminalsAll() { return section == 2 ? 5 : 4; }

    public int levers() { return levers; }

    public boolean device() { return device; }

    public boolean gate() { return gate; }

    /** Quanto durou cada seção já terminada, em batidas. */
    public List<Long> took() { return List.copyOf(took); }

    public long sectionTime(long now) { return section == 0 ? 0 : now - sectionFrom; }

    /** Quem fez mais vem primeiro. */
    public List<Map.Entry<String, Work>> work() {
        return work.entrySet().stream().sorted((a, b) -> b.getValue().all() - a.getValue().all()).toList();
    }

    public List<Timer> timers(long now) {
        clocks.values().removeIf(c -> !c.loop && now - c.from >= c.lasts);
        List<Timer> all = new ArrayList<>();
        clocks.forEach((what, c) -> all.add(new Timer(what, c.lasts - (c.loop ? Math.floorMod(now - c.from, c.lasts) : now - c.from))));
        return all;
    }

    /** O jogador e a cor da relíquia que ele pegou, ou nulo. */
    public static String[] relic(String chat) {
        Matcher m = RELIC.matcher(chat.strip());
        return m.matches() ? new String[] {m.group(1), m.group(2)} : null;
    }

    /** Batidas em segundos: 25 vira "1.25". */
    public static String seconds(long ticks) { return ticks / 20 + "." + (ticks % 20 * 5 < 10 ? "0" : "") + ticks % 20 * 5; }
}
