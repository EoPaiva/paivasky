package com.exemplo.paivapack.hud;

import com.exemplo.paivapack.core.Feast;
import com.google.gson.Gson;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * A música da comemoração, tocada com os blocos de nota do próprio jogo. As partituras são do SafariUtils, (c) 2026 Serkosea e MrCloudy2 (MIT);
 * o aviso da licença está em AVISOS.md.
 */
final class FeastMusic {
    private static final String FILE = "/assets/paivapack/dados/festa.json";
    private static final long LOOP = 30_000;
    /** Uma nota atrasada por uma travada não toca: viriam todas juntas. */
    private static final int LATE = 150;
    private static final float[] STEMS = {1, 0.76F, 0.72F, 0.78F, 0.88F, 0.82F, 1.04F, 0.9F, 0.72F, 0.76F, 0.66F, 0.86F, 0.8F};
    /** O instrumento agudo, o do meio e o grave de cada voz, e a nota que cada um toca sem mudar o tom. */
    private static final int HIGH = 90, SECOND = 78, MIDDLE = 66, LOW = 54, DEEP = 42;

    private static final class Score { float[][][][] songs = {}; }

    private static volatile Score score;
    private static boolean asked;
    private static Feast now;
    private static long round = -1;
    private static final int[] next = new int[STEMS.length];

    private FeastMusic() { }

    static void start(Feast of) {
        now = of.volume() == 0 || of.song() >= Feast.SONGS ? null : of;
        round = -1;
        if (now == null || asked) return;
        asked = true;
        Thread t = new Thread(() -> {
            try (var in = new InputStreamReader(FeastMusic.class.getResourceAsStream(FILE), StandardCharsets.UTF_8)) {
                score = new Gson().fromJson(in, Score.class);
            } catch (java.io.IOException | RuntimeException e) {
                org.slf4j.LoggerFactory.getLogger("PaivaPack").warn("Sem a música da comemoração: {}", e.toString());
            }
        }, "PaivaSky-musica");
        t.setDaemon(true);
        t.start();
    }

    static void stop() { now = null; }

    /** Chamado a cada quadro: a cada tick, as notas sairiam tortas. */
    static void play(long age) {
        Feast f = now;
        if (f == null || score == null || f.song() >= score.songs.length) return;
        long within = age % LOOP;
        if (age / LOOP != round) {
            round = age / LOOP;
            java.util.Arrays.fill(next, 0);
        }
        float[][][] song = score.songs[f.song()];
        for (int stem = 0; stem < Math.min(song.length, STEMS.length) && stem <= f.instruments(); stem++) {
            float gain = f.volume() / 100F * 3.2F * STEMS[stem] * (0.58F + Math.min(4, f.instruments() - stem) * 0.12F);
            for (; next[stem] < song[stem].length && song[stem][next[stem]][0] <= within; next[stem]++) {
                float[] e = song[stem][next[stem]];
                if (within - e[0] < LATE) note((int) e[1], (int) e[2], gain * e[4]);
            }
        }
    }

    private static void note(int kind, int note, float volume) {
        if (kind >= 9) {
            switch (kind) {
                case 9 -> sound(SoundEvents.NOTE_BLOCK_BASEDRUM, 0.9F, volume);
                case 10 -> sound(SoundEvents.NOTE_BLOCK_BASEDRUM, 1.5F, volume);
                case 11 -> sound(SoundEvents.NOTE_BLOCK_HAT, 0.6F, volume);
                case 12 -> sound(SoundEvents.NOTE_BLOCK_HAT, 1.4F, volume);
                default -> sound(SoundEvents.NOTE_BLOCK_SNARE, 1, volume);
            }
            return;
        }
        boolean high = note > 72, low = note < 55;
        switch (kind) {
            case 0 -> tone(high ? SoundEvents.NOTE_BLOCK_BELL : SoundEvents.NOTE_BLOCK_IRON_XYLOPHONE, high ? HIGH : MIDDLE, note, volume);
            case 1, 5 -> tone(high ? SoundEvents.NOTE_BLOCK_CHIME : low ? SoundEvents.NOTE_BLOCK_GUITAR : SoundEvents.NOTE_BLOCK_HARP, high ? HIGH : low ? LOW : MIDDLE, note, volume);
            case 2, 8 -> tone(high ? SoundEvents.NOTE_BLOCK_FLUTE : low ? SoundEvents.NOTE_BLOCK_DIDGERIDOO : SoundEvents.NOTE_BLOCK_HARP, high ? SECOND : low ? DEEP : MIDDLE, note, volume);
            case 3 -> tone(high ? SoundEvents.NOTE_BLOCK_FLUTE : low ? SoundEvents.NOTE_BLOCK_GUITAR : SoundEvents.NOTE_BLOCK_HARP, high ? SECOND : low ? LOW : MIDDLE, note, volume);
            case 4 -> tone(high ? SoundEvents.NOTE_BLOCK_BELL : low ? SoundEvents.NOTE_BLOCK_DIDGERIDOO : SoundEvents.NOTE_BLOCK_PLING, high ? HIGH : low ? DEEP : MIDDLE, note, volume);
            case 6 -> tone(note > 54 ? SoundEvents.NOTE_BLOCK_GUITAR : SoundEvents.NOTE_BLOCK_BASS, note > 54 ? LOW : DEEP, note, volume);
            default -> tone(high ? SoundEvents.NOTE_BLOCK_XYLOPHONE : low ? SoundEvents.NOTE_BLOCK_GUITAR : SoundEvents.NOTE_BLOCK_BANJO, high ? HIGH : low ? LOW : MIDDLE, note, volume);
        }
    }

    /** Um instrumento do jogo alcança uma oitava para cada lado: o que passa disso toca na oitava mais perto. */
    private static void tone(Holder<SoundEvent> sound, int base, int note, float volume) {
        int away = note - base;
        while (away > 12) away -= 12;
        while (away < -12) away += 12;
        sound(sound, (float) Math.pow(2, away / 12.0), volume);
    }

    private static void sound(Holder<SoundEvent> sound, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound.value(), pitch, Math.min(1, volume)));
    }
}
