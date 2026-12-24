package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.world.DungeonRooms.Room;
import java.util.IdentityHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.world.InteractionResult;

/** Mostra a resposta do enigma da sala em que o jogador está. Uma vez resolvido, some. */
public final class Puzzles {
    private static final int EVERY = 4;
    /** Valor nulo: a sala não tem enigma, ou ele já acabou. */
    private static final Map<Room, Puzzle> known = new IdentityHashMap<>();
    private static Puzzle here;
    private static int ticks;

    private Puzzles() { }

    private static boolean on() { return PaivaPack.config().puzzles; }

    /** Verdadeiro se há um enigma sendo resolvido nesta sala. */
    public static boolean solving() { return here != null; }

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
            if (!known.containsKey(room)) known.put(room, Puzzle.of(room));
            here = known.get(room);
            if (here == null) return;
            Puzzle.step(here, mc.player.blockPosition());
            if (++ticks % EVERY == 0) here.look(mc);
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (level.isClientSide() && here != null) here.clicked(here.room.inside(hit.getBlockPos()));
            return InteractionResult.PASS; // só olha; o clique segue igual
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || here == null) return;
            for (String line : Texts.plain(message).split("\n")) {
                String text = line.strip();
                if (text.startsWith("PUZZLE SOLVED!") || text.startsWith("PUZZLE FAIL!")) {
                    known.put(here.room, null);
                    here = null;
                    return;
                }
                here.message(line);
            }
        });
        WorldDrawing.add(camera -> { if (here != null) here.draw(); });
    }
}
