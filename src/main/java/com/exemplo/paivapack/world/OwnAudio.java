package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.ReadySounds;
import com.exemplo.paivapack.core.Synth;
import com.exemplo.paivapack.hud.Alerts;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import net.fabricmc.fabric.api.client.sound.v1.FabricSoundInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.JOrbisAudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.util.valueproviders.ConstantFloat;
import org.lwjgl.BufferUtils;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;
import org.slf4j.LoggerFactory;

/** Os sons que não são do jogo: os calculados pelo mod e os arquivos que o jogador pôs na pasta dele. Nada é baixado nem enviado. */
public final class OwnAudio {
    /** Um aviso que passa disto já virou música. */
    private static final int LONGEST = 30;
    private static final long HEAVIEST = 20_000_000;
    private static Path folder;
    private static volatile boolean choosing;

    private interface Source { AudioStream open() throws IOException; }

    private static final class Playing extends AbstractSoundInstance implements FabricSoundInstance {
        private final Source source;
        private volatile boolean cut;

        Playing(Identifier name, Source source, float volume, float pitch) {
            super(name, SoundSource.UI, SoundInstance.createUnseededRandom());
            this.source = source;
            this.volume = volume;
            this.pitch = pitch;
            relative = true;
            attenuation = Attenuation.NONE;
        }

        /** O jogo não conhece este nome; sem dizer que ele é lido aos poucos, nem começaria a tocar. */
        @Override
        public WeighedSoundEvents resolve(SoundManager sounds) {
            sound = new Sound(FabricSoundInstance.EMPTY_SOUND, ConstantFloat.of(1), ConstantFloat.of(1), 1, Sound.Type.FILE, true, false, 16);
            return new WeighedSoundEvents(identifier, null);
        }

        @Override
        public CompletableFuture<AudioStream> getAudioStream(SoundBufferLibrary loader, Identifier id, boolean repeat) {
            return CompletableFuture.supplyAsync(() -> {
                try {
                    return new Cut(source.open(), this);
                } catch (IOException | RuntimeException e) {
                    LoggerFactory.getLogger("PaivaPack").warn("Não deu para tocar {}", identifier, e);
                    Minecraft.getInstance().execute(() -> Alerts.quiet(t("Não deu para ler este áudio", "Could not read this audio")));
                    return new Samples(new short[Synth.RATE / 10]);
                }
            }, Util.nonCriticalIoPool());
        }
    }

    /** Corta o que passa do limite e o que mandaram parar. */
    private static final class Cut implements AudioStream {
        private final AudioStream from;
        private final Playing of;
        private long left;

        Cut(AudioStream from, Playing of) {
            this.of = of;
            this.from = from;
            left = (long) (from.getFormat().getFrameRate() * from.getFormat().getFrameSize()) * LONGEST;
        }

        @Override public AudioFormat getFormat() { return from.getFormat(); }

        @Override
        public ByteBuffer read(int most) throws IOException {
            ByteBuffer got = left <= 0 || of.cut ? null : from.read(most);
            if (got == null || !got.hasRemaining()) return null;
            left -= got.remaining();
            return got;
        }

        @Override public void close() throws IOException { from.close(); }
    }

    private static final class Samples implements AudioStream {
        private final short[] all;
        private int at;

        Samples(short[] all) { this.all = all; }

        @Override public AudioFormat getFormat() { return new AudioFormat(Synth.RATE, 16, 1, true, false); }

        @Override
        public ByteBuffer read(int most) {
            int n = Math.min(most / 2, all.length - at);
            if (n <= 0) return null;
            ByteBuffer out = BufferUtils.createByteBuffer(n * 2).order(ByteOrder.LITTLE_ENDIAN);
            for (int i = 0; i < n; i++) out.putShort(all[at++]);
            return out.flip();
        }

        @Override public void close() { }
    }

    private static final class Wave implements AudioStream {
        private final AudioInputStream in;

        Wave(InputStream file) throws IOException {
            try {
                AudioInputStream raw = AudioSystem.getAudioInputStream(file);
                AudioFormat f = raw.getFormat();
                int channels = Math.min(2, f.getChannels());
                in = AudioSystem.getAudioInputStream(new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, f.getSampleRate(), 16, channels, channels * 2, f.getSampleRate(), false), raw);
            } catch (UnsupportedAudioFileException | IllegalArgumentException e) {
                file.close();
                throw new IOException(e);
            }
        }

        @Override public AudioFormat getFormat() { return in.getFormat(); }

        @Override
        public ByteBuffer read(int most) throws IOException {
            byte[] got = in.readNBytes(most - most % in.getFormat().getFrameSize());
            return got.length == 0 ? null : BufferUtils.createByteBuffer(got.length).order(ByteOrder.LITTLE_ENDIAN).put(got).flip();
        }

        @Override public void close() throws IOException { in.close(); }
    }

    private OwnAudio() { }

    public static void register(Path at) { folder = at; }

    /** @return o som, ou nulo se este nome é do jogo ou o arquivo não está mais na pasta */
    static SoundInstance of(String id, float volume, float pitch) {
        Synth made = Synth.of(id);
        if (made != null) return new Playing(Identifier.parse(id), () -> new Samples(made.make()), volume, pitch);
        if (!ReadySounds.file(id)) return null;
        Path file = folder.resolve(id.substring(ReadySounds.FILE.length()));
        if (!Files.isRegularFile(file)) return null;
        return new Playing(Identifier.fromNamespaceAndPath("paivasky", "arquivo"), () -> open(file), volume, pitch);
    }

    private static AudioStream open(Path file) throws IOException {
        if (Files.size(file) > HEAVIEST) throw new IOException("grande demais");
        InputStream in = new BufferedInputStream(Files.newInputStream(file));
        if (!file.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".ogg")) return new Wave(in);
        try {
            return new JOrbisAudioStream(in);
        } catch (IOException | RuntimeException e) {
            in.close();
            throw new IOException(e);
        }
    }

    /** Para este som. Se ele ainda está abrindo, o jogo ignora o pedido de parar: sem a marca, tocaria depois por cima do próximo. */
    static void stop(SoundInstance sound) {
        if (sound instanceof Playing p) p.cut = true;
        Minecraft.getInstance().getSoundManager().stop(sound);
    }

    /** Os arquivos da pasta, em ordem. */
    public static List<String> files() {
        if (folder == null || !Files.isDirectory(folder)) return List.of();
        try (Stream<Path> all = Files.list(folder)) {
            return all.map(p -> p.getFileName().toString()).filter(n -> ReadySounds.file(ReadySounds.FILE + n)).sorted(String.CASE_INSENSITIVE_ORDER).toList();
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui olhar a pasta de sons", e);
            return List.of();
        }
    }

    public static void open() {
        try {
            Files.createDirectories(folder);
            Util.getPlatform().openPath(folder);
        } catch (IOException e) {
            Alerts.quiet(t("Não consegui criar a pasta de sons", "Could not create the sound folder"));
        }
    }

    /** A janela de escolher arquivo do sistema, que já vem com o jogo. Ela espera a resposta, então fica fora da linha do jogo. */
    public static void choose(Runnable after) {
        if (choosing) return;
        choosing = true;
        Thread.ofPlatform().daemon().name("PaivaSky-audio").start(() -> {
            String got = null;
            try (MemoryStack stack = MemoryStack.stackPush()) {
                PointerBuffer kinds = stack.pointers(stack.UTF8("*.ogg"), stack.UTF8("*.wav"));
                got = TinyFileDialogs.tinyfd_openFileDialog(t("Escolha seus áudios", "Choose your audios"), null, kinds, t("Áudio (.ogg, .wav)", "Audio (.ogg, .wav)"), true);
            } catch (RuntimeException | LinkageError e) {
                LoggerFactory.getLogger("PaivaPack").warn("A janela de arquivos não abriu", e);
                Minecraft.getInstance().execute(OwnAudio::open);
            } finally {
                choosing = false;
            }
            if (got == null) return;
            List<Path> files = Stream.of(got.split("\\|")).map(Path::of).toList();
            Minecraft.getInstance().execute(() -> {
                take(files);
                after.run();
            });
        });
    }

    /** Arquivos soltos em cima da tela: uma cópia vai para a pasta. O que já está lá com o mesmo nome fica como está. */
    public static void take(List<Path> dropped) {
        int added = 0, kept = 0, other = 0;
        for (Path p : dropped) {
            String name = p.getFileName() == null ? "" : p.getFileName().toString();
            try {
                if (!Files.isRegularFile(p) || !ReadySounds.file(ReadySounds.FILE + name) || Files.size(p) > HEAVIEST) {
                    other++;
                    continue;
                }
                Files.createDirectories(folder);
                Files.copy(p, folder.resolve(name));
                added++;
            } catch (FileAlreadyExistsException e) {
                kept++;
            } catch (IOException e) {
                other++;
            }
        }
        if (other > 0) Alerts.quiet(t("Só .ogg ou .wav, até 20 MB", "Only .ogg or .wav, up to 20 MB"));
        else if (added > 0) Alerts.quiet(added == 1 ? t("Áudio adicionado", "Audio added") : added + t(" áudios adicionados", " audios added"));
        else if (kept > 0) Alerts.quiet(t("Já está na pasta", "Already in the folder"));
    }
}
