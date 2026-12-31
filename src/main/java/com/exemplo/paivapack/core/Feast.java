package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * A receita de uma comemoração de sparkling: a força de cada efeito, o texto, a música e quanto dura. Os 41 estilos prontos e a conta que os
 * faz crescer vêm do SafariUtils, (c) 2026 Serkosea e MrCloudy2 (MIT); o aviso da licença está em AVISOS.md.
 */
public record Feast(List<Integer> effects, int pulse, int frame, int callout, int shake, int gradient, int song, int instruments, int seconds, int volume, int detail, String caption) {
    public static final int EFFECTS = 57;
    public static final int MOST = 6;
    public static final int SONGS = 11;
    public static final int STEMS = 12;
    public static final String CAPTION = "SPARKLING CAPTURE";

    public static final List<String> STYLES = List.of("Prismatic Whisper", "Prismatic Gleam", "Starlight Drift", "Starlight Waltz", "Aurora Rise", "Aurora Cascade", "Comet Shower", "Comet Tempest", "Firework Bloom",
            "Firework Symphony", "Celestial Chorus", "Celestial Carnival", "Nebula Surge", "Nebula Rhapsody", "Galactic Pulse", "Galactic Tempest", "Astral Reverie", "Astral Ascension", "Supernova", "Hypernova",
            "Cosmic Jubilee", "Cosmic Overdrive", "Radiant Singularity", "Celestial Transcendence", "Event Horizon", "Infinite Radiance", "Endless Cosmos", "Chromatic Zenith", "Ethereal Genesis",
            "Ethereal Ascendance", "Mythic Dominion", "Mythic Eternity", "Celestial Genesis", "Celestial Ascendance", "Infinite Transcendence", "Infinite Apotheosis", "Eternal Dawn", "Eternal Resonance",
            "Eternal Dominion", "Eternal Transcendence", "Eternal Apotheosis");
    public static final List<String> SONG_NAMES = List.of("Glimmering Discovery", "Faelight Dance", "Starlight Ascent", "Enchanted Voyage", "Celestial Awakening", "Mythic Triumph", "Infinite Wonder", "Astral Jubilee",
            "Empyrean Revelation", "Arcane Tempest", "Crown of Stars");
    private static final String[] PT = {"Estrelas", "Cometas", "Explosões", "Órbitas", "Confete", "Fitas", "Cantos", "Raios", "Ondas de choque", "Ondas de brilho", "Prismas", "Fogos", "Halos", "Nebulosas", "Espirais",
            "Cortinas", "Chuva de cores", "Diamantes", "Horizonte", "Constelações", "Treliça", "Brasas", "Caleidoscópio", "Eclipses", "Runas", "Coroa de raios", "Corações", "Cometas gêmeos", "Varreduras", "Hélice dupla",
            "Relâmpagos", "Leques", "Satélites", "Ampulheta", "Chuva de símbolos", "Cruzes de nova", "Portais", "Cristais", "Infinito", "Poços de gravidade", "Degraus de cor", "Colunas de estrelas", "Círculo mágico",
            "Constelação revelada", "Asas", "Aurora boreal", "Relógio celeste", "Cristal em flor", "Vórtice", "Cometa caindo", "Selo arcano", "Pilares de luz", "Fenda", "Asas celestes", "Meteoros", "Coroa", "Ondulação"};
    private static final String[] EN = {"Stars", "Comets", "Bursts", "Orbits", "Confetti", "Ribbons", "Corners", "Rays", "Shockwaves", "Glitter waves", "Prisms", "Fireworks", "Halos", "Nebulae", "Spirals", "Curtains",
            "Color rain", "Diamonds", "Horizon", "Constellations", "Lattice", "Embers", "Kaleidoscope", "Eclipses", "Runes", "Crown rays", "Hearts", "Mirror comets", "Sweeps", "Twin helix", "Lightning", "Prism fans",
            "Satellites", "Hourglass", "Glyph rain", "Nova crosses", "Portal gates", "Crystal shards", "Infinity", "Gravity wells", "Color steps", "Starfall", "Magic circle", "Constellation reveal", "Wings",
            "Northern lights", "Celestial clock", "Crystal bloom", "Vortex", "Comet impact", "Arcane seal", "Light pillars", "Dimensional tear", "Celestial wings", "Meteor shower", "Crown formation", "Reality ripple"};

    private static final String CODE = "PSF1:";
    private static final int LONGEST = 400;
    /** A ordem em que os efeitos entram nos estilos: 42 é o pulso, 43 a moldura e 44 as chamadas. */
    private static final int[] ORDER = {0, 5, 43, 3, 1, 6, 9, 44, 7, 12, 2, 8, 10, 11, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 28, 4, 42};

    public static String effect(int i) { return t(PT[i], EN[i]); }

    /** A força de um efeito, de 0 a 6. */
    public int at(int i) { return i < effects.size() ? effects.get(i) : 0; }

    /** Cada estilo tem um pouco mais de tudo que o anterior. */
    public static Feast preset(int index) {
        int n = Math.clamp(index, 0, STYLES.size() - 1);
        int[] e = new int[45];
        int base = Math.min(n, 27);
        give(e, 3 + base * (ORDER.length * MOST - 3) / 27, 0, ORDER.length, true);
        if (n >= 28) give(e, Math.min(48, (n - 27) * 6), 29, 8, false);
        if (n >= 36) give(e, (n - 35) * 6, 37, 5, false);
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < 42; i++) all.add(e[i]);
        for (int i = 0; i < EFFECTS - 42; i++) {
            int start = 8 + i * 2;
            all.add(n > start ? Math.min(MOST, 1 + (n - start) * 5 / Math.max(1, STYLES.size() - 1 - start)) : 0);
        }
        int stems = Math.min(STEMS, n * 13 / 41);
        int seconds = new int[] {5, 5, 8, 8, 12, 12, 16, 16, 20, 20, 24, 24, 30}[stems];
        return new Feast(List.copyOf(all), e[42], e[43], Math.min(2, e[44]), n < 4 ? 0 : Math.min(MOST, 1 + (n - 4) * 6 / 37), Math.min(MOST, 2 + n * 5 / 41), Math.min(SONGS - 1, n * 11 / 41), stems, seconds, 100, 1, CAPTION);
    }

    private static void give(int[] to, int points, int from, int many, boolean ordered) {
        for (int p = 0; p < points; p++) {
            int i = ordered ? ORDER[p % many] : from + p % many;
            to[i] = Math.min(MOST, to[i] + 1);
        }
    }

    /** O estilo pronto igual a este, ou -1. */
    public int style() {
        for (int i = 0; i < STYLES.size(); i++) if (preset(i).equals(this)) return i;
        return -1;
    }

    /** O que veio de um arquivo ou de um código, dentro do que existe. */
    public Feast fixed() {
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < EFFECTS; i++) all.add(effects == null || i >= effects.size() || effects.get(i) == null ? 0 : Math.clamp(effects.get(i), 0, MOST));
        return new Feast(List.copyOf(all), Math.clamp(pulse, 0, MOST), Math.clamp(frame, 0, MOST), Math.clamp(callout, 0, 2), Math.clamp(shake, 0, MOST), Math.clamp(gradient, 0, MOST), Math.clamp(song, 0, SONGS),
                Math.clamp(instruments, 0, STEMS), Math.clamp(seconds, 1, 30), Math.clamp(volume, 0, 100), Math.clamp(detail, 0, 2), caption == null ? CAPTION : SafariStyle.clean(caption, 40));
    }

    public Feast with(int effect, int level) {
        List<Integer> all = new ArrayList<>(effects);
        while (all.size() < EFFECTS) all.add(0);
        all.set(effect, level);
        return new Feast(all, pulse, frame, callout, shake, gradient, song, instruments, seconds, volume, detail, caption).fixed();
    }

    /** Muda um dos números que não são efeitos. */
    public Feast with(String what, int n) {
        return new Feast(effects, what.equals("pulse") ? n : pulse, what.equals("frame") ? n : frame, what.equals("callout") ? n : callout, what.equals("shake") ? n : shake, what.equals("gradient") ? n : gradient,
                what.equals("song") ? n : song, what.equals("stems") ? n : instruments, what.equals("seconds") ? n : seconds, what.equals("volume") ? n : volume, what.equals("detail") ? n : detail, caption).fixed();
    }

    public Feast named(String text) { return new Feast(effects, pulse, frame, callout, shake, gradient, song, instruments, seconds, volume, detail, text).fixed(); }

    public long life() { return seconds * 1000L; }

    /** Um código curto, para mandar a um amigo. */
    public String write() {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < EFFECTS; i++) s.append(at(i));
        for (int n : new int[] {pulse, frame, callout, shake, gradient}) s.append(n);
        s.append(',').append(song).append(',').append(instruments).append(',').append(seconds).append(',').append(volume).append(',').append(detail).append(',').append(caption);
        return CODE + Base64.getUrlEncoder().withoutPadding().encodeToString(s.toString().getBytes(StandardCharsets.UTF_8));
    }

    /** @return nulo se não é um código de comemoração */
    public static Feast read(String code) {
        String s = code == null ? "" : code.strip();
        if (!s.startsWith(CODE) || s.length() > LONGEST) return null;
        try {
            String[] p = new String(Base64.getUrlDecoder().decode(s.substring(CODE.length())), StandardCharsets.UTF_8).split(",", 7);
            if (p.length != 7 || !p[0].matches("[0-6]{" + (EFFECTS + 5) + "}")) return null;
            List<Integer> all = new ArrayList<>();
            for (char c : p[0].toCharArray()) all.add(c - '0');
            return new Feast(all.subList(0, EFFECTS), all.get(EFFECTS), all.get(EFFECTS + 1), all.get(EFFECTS + 2), all.get(EFFECTS + 3), all.get(EFFECTS + 4), Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]),
                    Integer.parseInt(p[4]), Integer.parseInt(p[5]), p[6]).fixed();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
