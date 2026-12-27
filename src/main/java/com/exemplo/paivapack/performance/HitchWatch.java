package com.exemplo.paivapack.performance;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Hitches;
import com.exemplo.paivapack.core.Hitches.Cause;
import com.exemplo.paivapack.core.Hitches.Sum;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.SkyBlock;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

/** Mede cada quadro e guarda os que travaram, para o /travadas dizer de quem é a culpa. */
public final class HitchWatch {
    private static final int SHOWN = 3;
    /** Com menos memória do que isto o SkyBlock limpa o tempo todo. */
    private static final long LITTLE = 3500;
    private static final DateTimeFormatter HOUR = DateTimeFormatter.ofPattern("HH:mm");
    /** Só as pausas: o resto da limpeza corre ao lado do jogo. */
    private static final List<GarbageCollectorMXBean> cleaners = ManagementFactory.getGarbageCollectorMXBeans().stream()
            .filter(b -> !b.getName().contains("Cycles") && !b.getName().contains("Concurrent")).toList();
    private static final Hitches hitches = new Hitches();
    private static final long opened = System.currentTimeMillis();
    private static ClientLevel world;
    private static long before;
    private static long cleaned;
    private static int ticks;

    private HitchWatch() { }

    public static void register() {
        LevelExtractionEvents.AFTER_BLOCK_OUTLINE_EXTRACTION.register((context, hit) -> { if (PaivaPack.config().hitches) frame(); });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (++ticks % 20 == 0 && PaivaPack.config().hitches) cleaned = cleaning(); });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (String name : new String[] {"travadas", "lagreport"}) {
                dispatcher.register(ClientCommands.literal(name).requires(s -> PaivaPack.config().hitches).executes(s -> {
                    tell();
                    return 1;
                }));
            }
        });
    }

    private static long cleaning() {
        long all = 0;
        for (GarbageCollectorMXBean b : cleaners) all += Math.max(0, b.getCollectionTime());
        return all;
    }

    private static void frame() {
        Minecraft mc = Minecraft.getInstance();
        long now = System.nanoTime() / 1_000_000;
        long took = now - before;
        boolean same = world == mc.level;
        before = now;
        if (!same) {
            world = mc.level;
            hitches.arrive(System.currentTimeMillis());
            return;
        }
        // Em segundo plano o próprio mod segura o jogo em poucos quadros
        if (took < Hitches.FELT || !mc.isWindowActive()) return;
        long spent = cleaning();
        hitches.frame(System.currentTimeMillis(), took, spent - cleaned, SkyBlock.area());
        cleaned = spent;
    }

    /** O servidor voltou a falar depois deste tempo quieto. */
    public static void server(long silent) { if (PaivaPack.config().hitches) hitches.server(System.currentTimeMillis(), silent, SkyBlock.area()); }

    /** As travadas do computador desde esta hora, somadas, ou zero. */
    public static long lost(long from) {
        return hitches.causes(from).stream().filter(e -> e.getKey() != Cause.SERVER).mapToLong(e -> e.getValue().took()).sum();
    }

    public static Hitches hitches() { return hitches; }

    private static String name(Cause c) {
        return switch (c) {
            case MEMORY -> t("memória cheia", "memory full");
            case ARRIVAL -> t("carregando a ilha", "loading the island");
            case SERVER -> t("servidor parado", "server stopped");
            case GAME -> t("PC no limite", "PC at its limit");
        };
    }

    private static String advice(Cause c) {
        long memory = Runtime.getRuntime().maxMemory() >> 20;
        return switch (c) {
            case MEMORY -> memory < LITTLE ? t("O jogo tem só " + memory + " MB. No launcher, dê 4 GB a ele se o PC tiver 8 GB ou mais.", "The game only has " + memory + " MB. In the launcher, give it 4 GB if the PC has 8 GB or more.")
                    : t("Feche o navegador e outros programas enquanto joga.", "Close the browser and other programs while playing.");
            case ARRIVAL -> t("É normal ao trocar de ilha. Menos distância de renderização diminui.", "Normal when changing islands. A lower render distance shortens it.");
            case SERVER -> t("Isso é do Hypixel ou da internet. Mexer no jogo não resolve.", "That is Hypixel or your internet. Game settings will not fix it.");
            case GAME -> t("Em /ps, Desempenho, use Ligar tudo, e diminua a distância de renderização.", "In /ps, Performance, use Turn everything on, and lower the render distance.");
        };
    }

    private static String seconds(long ms) { return String.format(Locale.ROOT, "%.1f", ms / 1000.0).replace('.', t(",", ".").charAt(0)) + " s"; }

    private static void tell() {
        List<Map.Entry<Cause, Sum>> all = hitches.causes(0);
        String span = SkyTime.span(System.currentTimeMillis() - opened);
        if (all.isEmpty()) {
            Offer.say(t("Nenhuma travada em " + span + " de jogo.", "No freezes in " + span + " of play."), Colors.READY);
            return;
        }
        Offer.say(t("Travadas em " + span + " de jogo:", "Freezes in " + span + " of play:"), Colors.WHITE);
        for (Map.Entry<Cause, Sum> e : all) {
            Offer.add(Offer.text(e.getValue().times() + "x " + name(e.getKey()), e == all.getFirst() ? Colors.DANGER : Colors.WHITE).append(Offer.text("  " + seconds(e.getValue().took()), Colors.DIM)));
        }
        List<String> worst = hitches.worst(0, SHOWN).stream().map(h -> seconds(h.took()) + t(" às ", " at ") + Instant.ofEpochMilli(h.at()).atZone(ZoneId.systemDefault()).format(HOUR)
                + (h.where().isEmpty() ? "" : " (" + h.where() + ")")).toList();
        Offer.add(Offer.text(t("Piores: ", "Worst: ") + String.join(", ", worst), Colors.DIM));
        Offer.say(advice(all.getFirst().getKey()), Colors.WHITE);
    }
}
