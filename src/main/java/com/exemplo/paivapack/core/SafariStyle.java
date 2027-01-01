package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.SafariList.Critter;
import com.exemplo.paivapack.core.SafariRun.Mode;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * O jeito de cada um no Critter Safari: como cada aviso aparece, o que some do chat, o nome que cada criatura ganha e quando as marcas
 * valem. As escolhas e o que vem de fábrica seguem o Sparkling Mutuals (LGPL-2.1).
 */
public final class SafariStyle {
    /** Cada aviso do Safari, com a cor e o som que vêm de fábrica. */
    public enum Notice {
        FULL_PARTY(0x9BE8BF, "chime", 1.2), BIOME(-1, "chime", 1.2), RUN(0x9BE8BF, "level", 1), FOOD(0x9BE8BF, "chime", 1.2), GEMS(0xFFC08A, "chime", 1.2), LAKE(0x9BE8BF, "chime", 1.2),
        COINS(0x9BE8BF, "chime", 1.2), INCENSE(0xD0A6FF, "chime", 1.2), FEEDER(0xFF8A8A, "chime", 0.8), HIDEYHO(0xB48CFF, "chime", 1.2), SPARKLING(0xFFD75E, "amethyst", 1.5),
        CONTEST(0x9BE8BF, "bell", 1.2), FIVE(0xFEE15C, "bell", 1), THREE(0xFFD58A, "bell", 1), ONE(0xFFC08A, "bell", 1.2), CONTEST_END(0xFF8A8A, "bell", 0.8), MEDAL(0xFFFFFF, "level", 1), TICKET(0x9BE8BF, "level", 1.2), PARTY_READY(0x9BE8BF, "level", 1.4);

        /** Negativa quando é a do bioma. */
        public final int color;
        public final String sound;
        public final double pitch;

        Notice(int color, String sound, double pitch) {
            this.color = color;
            this.sound = sound;
            this.pitch = pitch;
        }

        public String label() {
            return switch (this) {
                case FULL_PARTY -> t("Grupo completo", "Full party");
                case BIOME -> t("Bioma completo", "Biome complete");
                case RUN -> t("Partida completa", "Run complete");
                case FOOD -> t("Toda a comida de ave", "All bird food");
                case GEMS -> t("As três gemas", "All three gems");
                case LAKE -> t("Lago completo", "Lake complete");
                case COINS -> t("Todas as moedas", "All coins");
                case INCENSE -> t("Os quatro incensos", "All four incense");
                case FEEDER -> t("Comedouro vazio", "Birdfeeder empty");
                case HIDEYHO -> t("Lugar do Hideyho", "Hideyho's place");
                case SPARKLING -> t("Sparkling à vista", "Sparkling in sight");
                case CONTEST -> t("Concurso começou", "Contest started");
                case FIVE -> t("Faltam 5 minutos", "5 minutes left");
                case THREE -> t("Faltam 3 minutos", "3 minutes left");
                case ONE -> t("Falta 1 minuto", "1 minute left");
                case CONTEST_END -> t("Concurso acabou", "Contest ended");
                case MEDAL -> t("Medalha Common garantida", "Common medal secured");
                case TICKET -> t("Ticket garantido", "Ticket secured");
                case PARTY_READY -> t("Grupo com ticket", "Party has tickets");
            };
        }

        /** O que sai escrito quando o jogador não escreveu nada. */
        public String usual() {
            return switch (this) {
                case BIOME -> t("{biome} completo", "{biome} complete");
                case HIDEYHO -> "Hideyho";
                case SPARKLING -> "Sparkling {critter}";
                case FIVE, THREE, ONE -> t("Miria: falta o ticket", "Miria: no ticket yet");
                case CONTEST -> t("Concurso da Miria começou", "Miria's contest started");
                case CONTEST_END -> t("Concurso da Miria acabou", "Miria's contest ended");
                case TICKET -> t("Ticket {ticket} garantido", "{ticket} ticket secured");
                case PARTY_READY -> t("Todos do grupo têm ticket", "Everyone in the party has a ticket");
                default -> label();
            };
        }
    }

    /** Escrito e com som, só escrito ou só o som. */
    public static final int BOTH = 0, SILENT = 1, SOUND = 2;

    /** Os sons de um aviso, pelo nome curto e pelo do jogo. */
    public static final Map<String, String> SOUNDS = sounds();

    private static Map<String, String> sounds() {
        Map<String, String> all = new LinkedHashMap<>();
        all.put("chime", "block.note_block.chime");
        all.put("pling", "block.note_block.pling");
        all.put("bell", "block.note_block.bell");
        all.put("harp", "block.note_block.harp");
        all.put("flute", "block.note_block.flute");
        all.put("bit", "block.note_block.bit");
        all.put("xylophone", "block.note_block.xylophone");
        all.put("cow bell", "block.note_block.cow_bell");
        all.put("amethyst", "block.amethyst_block.chime");
        all.put("level", "entity.player.levelup");
        all.put("orb", "entity.experience_orb.pickup");
        all.put("church bell", "block.bell.use");
        all.put("beacon", "block.beacon.activate");
        all.put("anvil", "block.anvil.land");
        all.put("dragon", "entity.ender_dragon.growl");
        all.put("challenge", "ui.toast.challenge_complete");
        return java.util.Collections.unmodifiableMap(all);
    }

    private static final Pattern SOUND_ID = Pattern.compile("(?:[a-z0-9_.-]+:)?[a-z0-9_./-]+");
    static final int TEXT = 80;
    static final int NAME = 24;

    /** Como um aviso aparece. Vazio ou negativo é o que vem de fábrica. */
    public static final class Look {
        public boolean off;
        public String text = "";
        public int color = -1;
        public double seconds = 3.5;
        public String sound = "";
        public int volume = 100;
        public double pitch;
        public int mode = BOTH;

        private boolean plain() { return !off && text.isEmpty() && color < 0 && seconds == 3.5 && sound.isEmpty() && volume == 100 && pitch == 0 && mode == BOTH; }

        private void fix() {
            text = clean(text, TEXT);
            sound = sound == null ? "" : sound.strip().toLowerCase(java.util.Locale.ROOT);
            if (!SOUNDS.containsKey(sound) && !SOUND_ID.matcher(sound).matches()) sound = "";
            color = color < 0 ? -1 : color & 0xFFFFFF;
            seconds = HandLook.within(seconds, 1, 15, 3.5);
            pitch = !Double.isFinite(pitch) || pitch <= 0 ? 0 : Math.clamp(pitch, 0.5, 2);
            volume = Math.clamp(volume, 0, 100);
            mode = Math.clamp(mode, BOTH, SOUND);
        }
    }

    /** Só os que fogem do que vem de fábrica. */
    public Map<Notice, Look> notices = new EnumMap<>(Notice.class);
    /** As que ficam só com o contorno. */
    public Set<String> nameless = new LinkedHashSet<>(Set.of("Litterbug"));
    public boolean pity;
    /** Com um Eagle incomum ou melhor, a incomum nunca escapa. */
    public boolean eagle;
    /** De que cor sai o nome: {@link #MARK}, {@link #FIRST}, {@link #TIER} ou {@link #FIXED}. */
    public int nameColor;
    public int nameFixed = 0xFFFFFF;
    /** Só marca o que está no bioma do jogador. */
    public boolean onlyHere = true;
    /** Os biomas em que nada é marcado. */
    public Set<SafariList.Biome> skip = EnumSet.noneOf(SafariList.Biome.class);
    public Map<SafariList.Biome, Integer> biomeColors = new EnumMap<>(SafariList.Biome.class);
    /** Os modos em que as marcas de criatura, e as do chão, descansam. */
    public Set<Mode> noCritters = EnumSet.noneOf(Mode.class);
    public Set<Mode> noDrops = EnumSet.noneOf(Mode.class);
    /** As que ainda pedem conferência no Unique depois da primeira captura. */
    public Set<String> checks = new LinkedHashSet<>(SafariRun.EXTRA);
    /** Casas depois do segundo, nos tempos: 0 a 3. */
    public int decimals;
    public boolean session = true;
    public boolean bars = true;
    /** Os recordes que não vão para o chat. */
    public Set<Best> noBests = EnumSet.noneOf(Best.class);
    /** Comemora também a sparkling que o jogador já tinha. */
    public boolean feastAlways;
    public Feast feast = Feast.preset(0);
    public Map<String, Feast> feasts = new LinkedHashMap<>();

    public static final int MARK = 0, FIRST = 1, TIER = 2, FIXED = 3;
    public static final int FEASTS = 12;

    /** Cada tipo de recorde que pode ir para o chat. */
    public enum Best { SOLO, DUO, SEEN_SOLO, SEEN_DUO, UNIQUE, FULL, PARTY;
        public String label() {
            return switch (this) {
                case SOLO -> t("Wumpa e Doomspiral, sozinho", "Wumpa and Doomspiral, solo");
                case DUO -> t("Wumpa e Doomspiral, em dupla", "Wumpa and Doomspiral, duo");
                case SEEN_SOLO -> t("Os do grupo, sozinhos", "Party members', solo");
                case SEEN_DUO -> t("Os do grupo, em dupla", "Party members', duo");
                case UNIQUE -> t("Bioma no Unique, só seu", "Unique biome, on your own");
                case FULL -> t("Bioma no Full Clear", "Full Clear biome");
                case PARTY -> t("Bioma no Unique, do grupo", "Unique biome, as a party");
            };
        }
    }

    // ---- avisos

    public Look look(Notice n) {
        Look l = notices.get(n);
        return l == null ? new Look() : l;
    }

    /** Muda um aviso; o que volta ao normal sai do arquivo. */
    public void change(Notice n, java.util.function.Consumer<Look> job) {
        Look l = look(n);
        job.accept(l);
        l.fix();
        if (l.plain()) notices.remove(n);
        else notices.put(n, l);
    }

    /** O texto do aviso com o bioma, a criatura, o lugar ou o ticket no lugar da palavra entre chaves. */
    public String text(Notice n, Map<String, String> words) {
        String s = look(n).text;
        if (s.isEmpty()) s = n.usual();
        for (var w : words.entrySet()) s = s.replace("{" + w.getKey() + "}", w.getValue());
        return s.replaceAll("\\{\\w+}", "").replaceAll(" {2,}", " ").strip();
    }

    /** O nome do som no jogo. */
    public String sound(Notice n) {
        String s = look(n).sound;
        if (s.isEmpty()) s = n.sound;
        return SOUNDS.getOrDefault(s, s);
    }

    public double pitch(Notice n) {
        double p = look(n).pitch;
        return p > 0 ? p : n.pitch;
    }

    // ---- nomes

    /** Quantas cápsulas garantem esta raridade; 1 é sempre na primeira. */
    public static int sure(String tier) {
        return switch (tier) {
            case "UNCOMMON" -> 2;
            case "RARE" -> 3;
            case "EPIC" -> 5;
            case "LEGENDARY" -> 20;
            default -> 1;
        };
    }

    /**
     * O que vai escrito em cima da criatura.
     *
     * @param name o nome que aparece na tela
     * @param tries cápsulas jogadas nela desde a última captura
     */
    public String label(Critter c, String name, int tries) {
        int sure = sure(c.tier());
        boolean count = pity && sure > 1 && !(eagle && c.tier().equals("UNCOMMON")) && !c.name().equals("Hideyho");
        return name + (count ? " " + Math.max(0, tries) + "/" + sure : "");
    }

    /** @param mark a cor do contorno @param caught se alguém do grupo já pegou uma */
    public int nameColor(Critter c, int mark, boolean caught) {
        return switch (nameColor) {
            case FIRST -> caught ? 0x9BE8BF : 0xFF8A8A;
            case TIER -> Rarity.soft(c.tier());
            case FIXED -> nameFixed;
            default -> mark;
        };
    }

    public static String clean(String text, int most) {
        if (text == null) return "";
        String s = text.replaceAll("§.", "").replaceAll("[\\p{Cntrl}\\p{Cf}]", "").strip();
        return s.codePointCount(0, s.length()) <= most ? s : s.substring(0, s.offsetByCodePoints(0, most)).strip();
    }

    // ---- o arquivo

    /** Um arquivo mexido à mão, ou de outra pessoa, não pode trazer escolhas que não existem. */
    void fill() {
        notices = notices == null ? new EnumMap<>(Notice.class) : notices;
        notices.entrySet().removeIf(e -> e.getKey() == null || e.getValue() == null);
        notices.values().forEach(Look::fix);
        notices.values().removeIf(Look::plain);
        nameless = critters(nameless);
        checks = checks == null ? new LinkedHashSet<>(SafariRun.EXTRA) : critters(checks);
        checks.retainAll(SafariRun.OPEN_CHECKS);
        nameColor = Math.clamp(nameColor, MARK, FIXED);
        nameFixed &= 0xFFFFFF;
        skip = kept(SafariList.Biome.class, skip);
        biomeColors = biomeColors == null ? new EnumMap<>(SafariList.Biome.class) : biomeColors;
        biomeColors.entrySet().removeIf(e -> e.getKey() == null || e.getValue() == null);
        biomeColors.replaceAll((k, v) -> v & 0xFFFFFF);
        noCritters = kept(Mode.class, noCritters);
        noDrops = kept(Mode.class, noDrops);
        noBests = kept(Best.class, noBests);
        decimals = Math.clamp(decimals, 0, 3);
        feast = feast == null ? Feast.preset(0) : feast.fixed();
        Map<String, Feast> made = new LinkedHashMap<>();
        if (feasts != null) feasts.forEach((k, v) -> {
            String name = clean(k, NAME);
            if (!name.isEmpty() && v != null && made.size() < FEASTS) made.put(name, v.fixed());
        });
        feasts = made;
    }

    /** O Gson devolve um conjunto comum, e um nome que não existe vira nulo. */
    static <E extends Enum<E>> Set<E> kept(Class<E> type, Set<E> from) {
        Set<E> all = EnumSet.noneOf(type);
        if (from != null) for (E e : new ArrayList<>(from)) if (e != null) all.add(e);
        return all;
    }

    private static Set<String> critters(Set<String> from) {
        Set<String> all = new LinkedHashSet<>();
        if (from != null) for (String s : from) if (s != null && SafariList.named(s) != null) all.add(SafariList.named(s).name());
        return all;
    }

    /** A cor do bioma que o jogador escolheu, ou a de fábrica. */
    public int tint(SafariList.Biome b, int usual) { return biomeColors.getOrDefault(b, usual); }

    /** Um tempo com as casas escolhidas. */
    public String clock(long ms) {
        long s = Math.max(0, ms) / 1000;
        String main = s >= 3600 ? s / 3600 + ":" + two(s / 60 % 60) + ":" + two(s % 60) : s / 60 + ":" + two(s % 60);
        if (decimals == 0) return main;
        return main + "." + String.format(java.util.Locale.ROOT, "%03d", Math.max(0, ms) % 1000).substring(0, decimals);
    }

    private static String two(long n) { return (n < 10 ? "0" : "") + n; }

    /** As que dá para pedir conferência, na ordem do mapa. */
    public static List<String> open() { return SafariList.all().stream().map(Critter::name).filter(SafariRun.OPEN_CHECKS::contains).toList(); }
}
