package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.hud.Alerts;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.sound.v1.FabricSoundInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.JOrbisAudioStream;
import net.minecraft.client.sounds.LoopingAudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.util.valueproviders.ConstantFloat;
import org.slf4j.LoggerFactory;

/** A música do próprio jogador em cada ilha: um arquivo .ogg com o nome dela, em uma pasta do mod. Nada é baixado nem enviado. */
public final class AreaMusic {
    /** Trocar de ilha passa por uma tela vazia; sem esperar, a música cortaria e voltaria. */
    private static final int SETTLE = 40;
    private static final int RETRY = 100;
    private static final float STEP = 0.05F;
    private static final String ANYWHERE = "padrao";
    private static Path folder;
    private static Map<String, Path> files = Map.of();
    private static Song song;
    private static String wanted = "";
    private static int still;
    private static int silent;

    private static final class Song extends AbstractTickableSoundInstance implements FabricSoundInstance {
        final Path file;
        private boolean leaving;

        Song(Path file) {
            super(SoundEvent.createVariableRangeEvent(FabricSoundInstance.EMPTY_SOUND), SoundSource.MUSIC, SoundInstance.createUnseededRandom());
            this.file = file;
            volume = 0.01F; // zero não chega a começar
            relative = true;
            attenuation = Attenuation.NONE;
        }

        /** O som vazio do Fabric não está em nenhuma lista do jogo; sem dizer que ele é lido aos poucos, o jogo nem começa a tocar. */
        @Override
        public WeighedSoundEvents resolve(SoundManager sounds) {
            sound = new Sound(FabricSoundInstance.EMPTY_SOUND, ConstantFloat.of(1), ConstantFloat.of(1), 1, Sound.Type.FILE, true, false, 16);
            return new WeighedSoundEvents(identifier, null);
        }

        @Override
        public void tick() {
            float to = leaving ? 0 : (float) PaivaPack.config().musicVolume;
            volume += Math.clamp(to - volume, -STEP, STEP);
            if (leaving && volume <= 0.001F) stop();
        }

        @Override
        public CompletableFuture<AudioStream> getAudioStream(SoundBufferLibrary loader, Identifier id, boolean repeat) {
            return CompletableFuture.supplyAsync(() -> {
                try {
                    return new LoopingAudioStream(JOrbisAudioStream::new, Files.newInputStream(file));
                } catch (IOException e) {
                    throw new CompletionException(e);
                }
            }, Util.nonCriticalIoPool());
        }
    }

    private AreaMusic() { }

    public static void register(Path at) {
        folder = at;
        look();
        ClientTickEvents.END_CLIENT_TICK.register(AreaMusic::tick);
    }

    /** Os arquivos que estão na pasta agora. */
    public static void look() {
        Map<String, Path> found = new HashMap<>();
        if (Files.isDirectory(folder)) {
            try (Stream<Path> all = Files.list(folder)) {
                all.filter(AreaMusic::plays).forEach(p -> found.put(p.getFileName().toString().replaceFirst("\\.[^.]+$", "").toLowerCase(Locale.ROOT), p));
            } catch (IOException e) {
                LoggerFactory.getLogger("PaivaPack").warn("Não consegui olhar a pasta de músicas", e);
            }
        }
        files = found;
    }

    /** O jogo só toca Ogg Vorbis: um .mp3 com o nome trocado derrubaria o som. */
    private static boolean plays(Path p) {
        if (!p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".ogg")) return false;
        try (InputStream in = Files.newInputStream(p)) {
            String start = new String(in.readNBytes(64), java.nio.charset.StandardCharsets.ISO_8859_1);
            return start.startsWith("OggS") && start.contains("vorbis");
        } catch (IOException e) {
            return false;
        }
    }

    private static void tick(Minecraft mc) {
        boolean on = PaivaPack.config().areaMusic && SkyBlock.active() && mc.player != null;
        String area = on ? SkyBlock.area().toLowerCase(Locale.ROOT) : "";
        still = area.equals(wanted) ? still + 1 : 0;
        wanted = area;
        if (on && still < SETTLE) return;
        Path file = on ? files.getOrDefault(area, files.get(ANYWHERE)) : null;
        if (song != null && (song.isStopped() || !song.file.equals(file))) {
            song.leaving = true;
            if (song.isStopped() || !mc.getSoundManager().isActive(song)) song = null;
        }
        // O volume de música em zero ou os sons recarregados derrubam a nossa sem avisar: tenta de novo de tempos em tempos
        silent = song == null || song.leaving || mc.getSoundManager().isActive(song) ? 0 : silent + 1;
        if (silent > RETRY) song = null;
        if (song != null) {
            mc.getMusicManager().stopPlaying(); // as duas ao mesmo tempo viram barulho
            return;
        }
        if (file == null) return;
        song = new Song(file);
        mc.getSoundManager().play(song);
    }

    /** O arquivo que está tocando, ou vazio. */
    public static String playing() { return song == null || song.leaving ? "" : song.file.getFileName().toString(); }

    /** Abre a pasta; o jogador põe os arquivos lá e chama de novo. */
    public static int open() {
        try {
            Files.createDirectories(folder);
        } catch (IOException e) {
            Alerts.quiet(t("Não consegui criar a pasta de músicas", "Could not create the music folder"));
            return 0;
        }
        look();
        com.exemplo.paivapack.chat.Offer.say(files.isEmpty()
                ? t("Ponha na pasta arquivos .ogg com o nome da ilha, como \"Dwarven Mines.ogg\", ou \"padrao.ogg\" para todas. Depois use /musica de novo.", "Put .ogg files in the folder named after the island, like \"Dwarven Mines.ogg\", or \"padrao.ogg\" for all. Then use /music again.")
                : files.size() + (files.size() == 1 ? t(" música encontrada.", " song found.") : t(" músicas encontradas.", " songs found.")) + (PaivaPack.config().areaMusic ? "" : t(" Ligue \"Música por ilha\" no /paiva.", " Turn on \"Music by island\" in /paiva.")), 0xFFFFFF);
        Util.getPlatform().openPath(folder);
        return 1;
    }
}
