package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.hud.Countdown;
import com.exemplo.paivapack.core.PuzzleBook;
import com.exemplo.paivapack.world.DungeonRooms.Room;
import java.util.IdentityHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.Vec3;

/** Mostra a resposta do enigma da sala em que o jogador está. Uma vez resolvido, some. */
public final class Puzzles {
    private static final int EVERY = 4;
    /** Valor nulo: a sala não tem enigma. */
    private static final Map<Room, Puzzle> known = new IdentityHashMap<>();
    private static Puzzle here;
    private static int ticks;

    private Puzzles() { }

    private static boolean on() { return PaivaPack.config().puzzles; }

    /** Verdadeiro se há um enigma sendo resolvido nesta sala. */
    public static boolean solving() { return here != null; }

    /** A resposta que o enigma da sala mostra agora, para os testes. */
    public static String answer() { return here == null ? "" : here.answer(); }

    /** O servidor moveu o jogador, que já está no lugar novo. @param from onde ele estava */
    public static void moved(Vec3 from) {
        var player = Minecraft.getInstance().player;
        if (here != null && player != null) Puzzle.moved(here, from, player.position(), player.getYRot());
    }

    public static void register() {
        DungeonRooms.need(Puzzles::on);
        SkyBlock.onLeave(() -> {
            known.clear();
            here = null;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            Room room = on() ? DungeonRooms.here() : null;
            if (room == null || mc.player == null) {
                here = null;
                return;
            }
            char state = PuzzleBook.state(room.name(), SkyBlock.tab().lines());
            if (state == '✖') known.remove(room); // se voltar a valer, começa do zero
            if (state == '✔' || state == '✖') {
                here = null;
                return;
            }
            if (!known.containsKey(room)) known.put(room, Puzzle.of(room));
            here = known.get(room);
            if (here == null) return;
            here.tick();
            if (++ticks % EVERY == 0) here.look(mc);
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (!level.isClientSide() || here == null) return InteractionResult.PASS;
            if (PaivaPack.config().wrongPuzzle && !player.isShiftKeyDown() && here.wrong(hit.getBlockPos())) return Devices.stop();
            here.clicked(here.room.inside(hit.getBlockPos()));
            return InteractionResult.PASS; // só olha; o clique segue igual
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || here == null) return;
            // "PUZZLE SOLVED!" vale para a sala de qualquer pessoa do grupo: quem diz se é esta é a lista do Tab
            for (String line : Texts.plain(message).split("\n")) here.message(line);
        });
        Countdown.source(() -> here != null && PaivaPack.config().waterCount ? here.beat() : null);
        WorldDrawing.add(camera -> { if (here != null) here.draw(); });
    }
}
