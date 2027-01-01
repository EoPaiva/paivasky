package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.DungeonText;
import com.exemplo.paivapack.core.OwnSound;
import com.exemplo.paivapack.core.ReadySounds;
import com.exemplo.paivapack.performance.Background;
import java.util.List;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;

/** Os sons do jeito do jogador: o volume de cada um e os que ele troca. Nada disto sai do computador dele. */
public final class OwnSounds {
    /** Quanto o som do servidor pode demorar depois do que já tocou no clique, em milissegundos. */
    private static final long LATE = 1500;
    /** O número da sala anterior ainda chega por um tempo depois da porta. */
    private static final long SETTLED = 1000;
    private static final long TWICE = 3000;
    private static final OwnSound.Heard recent = new OwnSound.Heard(80);
    private static boolean listening = true;
    private static boolean own;
    private static long warped;
    private static long found;
    private static DungeonRooms.Room room;
    private static long entered;
    private static int counted = -1;
    /** O último de cada um: um áudio comprido não toca por cima dele mesmo. */
    private static final java.util.Map<OwnSound, SoundInstance> last = new java.util.EnumMap<>(OwnSound.class);
    private static SoundInstance heard;

    private OwnSounds() { }

    static void register() {
        UseItemCallback.EVENT.register((player, level, hand) -> {
            if (level.isClientSide()) clicked();
            return InteractionResult.PASS; // só olha; o clique segue igual
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (level.isClientSide()) clicked();
            return InteractionResult.PASS;
        });
        DungeonRooms.need(() -> PaivaPack.config().secretSound);
        SkyBlock.onLeave(() -> {
            room = null;
            counted = -1;
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay && PaivaPack.config().secretSound && SkyBlock.inDungeon()) counter(DungeonText.secrets(Texts.plain(message)));
        });
    }

    // ---- os sons escolhidos

    private static boolean on(OwnSound sound) {
        Config c = PaivaPack.config();
        return switch (sound) {
            case ARROW -> c.arrowSound;
            case ETHERWARP -> c.etherSound;
            case SECRET -> c.secretSound;
            case CAP -> c.seaCap;
            case RNG -> c.rngSound;
            case DOUBLE -> c.doubleSound;
            case MEDAL -> c.medalSound;
        };
    }

    public static void play(OwnSound sound) {
        OwnSound.Pick pick = PaivaPack.config().own(sound);
        SoundInstance made = make(pick.sound, (float) pick.volume, (float) pick.pitch);
        if (made == null) made = make(sound.normal, (float) pick.volume, (float) pick.pitch); // o arquivo saiu da pasta: melhor outro som que nenhum
        if (sound == OwnSound.CAP || sound == OwnSound.RNG || sound == OwnSound.DOUBLE || sound == OwnSound.MEDAL) {
            stop(sound);
            last.put(sound, Background.loud(made));
        }
        start(made);
    }

    /** O que este ainda estiver tocando para. */
    static void stop(OwnSound sound) {
        SoundInstance was = last.remove(sound);
        if (was != null) OwnAudio.stop(was);
    }

    /** O drop raro com o som do jogador. @return falso se fica o de fábrica */
    public static boolean drop() {
        if (!on(OwnSound.RNG)) return false;
        play(OwnSound.RNG);
        return true;
    }

    /** A medalha ou o ticket da Miria. @return falso se fica o som de fábrica */
    public static boolean medal() {
        if (!on(OwnSound.MEDAL)) return false;
        play(OwnSound.MEDAL);
        return true;
    }

    public static void doubleHook() { if (on(OwnSound.DOUBLE)) play(OwnSound.DOUBLE); }

    /** Para ouvir na tela de sons; o que estava sendo ouvido para. */
    public static void hear(String id, double volume, double pitch) {
        quiet();
        SoundInstance made = make(id, (float) volume, (float) pitch);
        if (made != null) start(heard = made);
    }

    /** Para os testes: o que está sendo ouvido agora. */
    public static SoundInstance heard() { return heard; }

    public static void quiet() {
        if (heard != null) OwnAudio.stop(heard);
        heard = null;
    }

    /** Nulo se o arquivo não está na pasta ou o nome não vale. */
    private static SoundInstance make(String id, float volume, float pitch) {
        if (ReadySounds.file(id)) return OwnAudio.of(id, volume * PaivaPack.config().soundVolumes.getOrDefault(id, 1.0).floatValue(), pitch);
        SoundInstance made = OwnAudio.of(id, volume, pitch);
        Identifier name = Identifier.tryParse(id);
        return made != null || name == null ? made : SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(name), pitch, volume);
    }

    private static void start(SoundInstance made) {
        own = true;
        try {
            Minecraft.getInstance().getSoundManager().play(made);
        } finally {
            own = false;
        }
    }

    /** O som de agora é um dos escolhidos. */
    public static boolean playing() { return own; }

    /** O som que ia tocar dá lugar ao do jogador? */
    public static boolean replaces(SoundInstance sound) {
        if (listening) recent.add(sound.getIdentifier().toString());
        // Só aqui dentro: o tom de um som ainda não existe antes de o jogo escolher o arquivo dele
        if (!on(OwnSound.ARROW) || !SkyBlock.active() || !OwnSound.ARROW.hears(sound.getIdentifier().getPath(), 1)) return false;
        play(OwnSound.ARROW);
        return true;
    }

    /** O mesmo para o Etherwarp, que se reconhece pelo tom que o servidor manda. */
    public static boolean replaces(ClientboundSoundPacket packet) {
        if (!on(OwnSound.ETHERWARP) || !SkyBlock.active() || !OwnSound.ETHERWARP.hears(Sounds.name(packet), packet.getPitch())) return false;
        if (System.currentTimeMillis() - warped > LATE) play(OwnSound.ETHERWARP);
        warped = 0;
        return true;
    }

    /** Agachado, com o item certo e um bloco livre na mira: o Etherwarp vai acontecer. */
    private static void clicked() {
        Config c = PaivaPack.config();
        if (!c.etherSound || !c.etherEarly || !SkyBlock.active()) return;
        long now = System.currentTimeMillis();
        if (now - warped < 100) return; // um clique em um bloco avisa duas vezes
        Etherwarp.Aim aim = Etherwarp.aim(Minecraft.getInstance(), 1);
        if (aim == null || !aim.free()) return;
        warped = now;
        play(OwnSound.ETHERWARP);
    }

    /** A rota viu um secret ser pego na sala, antes do contador. */
    static void secret() {
        if (!on(OwnSound.SECRET)) return;
        found = System.currentTimeMillis();
        play(OwnSound.SECRET);
    }

    private static void counter(String secrets) {
        long now = System.currentTimeMillis();
        if (DungeonRooms.here() != room) {
            room = DungeonRooms.here();
            entered = now;
            counted = -1;
        }
        if (secrets == null || now - entered < SETTLED) return;
        int got = Digits.whole(secrets.split("/")[0]);
        boolean more = counted >= 0 && got > counted;
        counted = got;
        if (!more) return;
        if (now - found < TWICE) found = 0; // já tocou
        else play(OwnSound.SECRET);
    }

    // ---- o volume de cada som

    public static float volume(SoundInstance sound, float volume) {
        var all = PaivaPack.config().soundVolumes;
        if (all.isEmpty()) return volume;
        Double part = all.get(sound.getIdentifier().toString());
        return part == null ? volume : volume * part.floatValue();
    }

    public static void volume(String sound, double volume) {
        OwnSound.volume(PaivaPack.config().soundVolumes, sound, volume);
        Minecraft.getInstance().getSoundManager().refreshCategoryVolume(SoundSource.MASTER); // o que já está tocando também muda
    }

    /** Do mais novo para o mais velho. */
    public static List<String> recent() { return recent.list(); }

    /** Os sons da própria tela de sons não entram na lista dela. */
    public static void listen(boolean on) { listening = on; }
}
