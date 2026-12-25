package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.RoomBook;
import com.exemplo.paivapack.core.RoomNote;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.DungeonRooms.Room;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** /nota: recados que o jogador prende a um bloco da sala e voltam toda vez que ela aparece. */
final class RoomNotes {
    private static final double REACH = 40;

    private RoomNotes() { }

    static void register(Config c) {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (String name : new String[] {"nota", "roomnote"}) {
                dispatcher.register(ClientCommands.literal(name).requires(x -> c.roomNotesOn)
                        .executes(x -> say(t("Mire em um bloco da sala e use /nota seu texto. Também: /nota apagar, /nota copiar e /nota colar.",
                                "Look at a block in the room and use /roomnote your text. Also: /roomnote delete, copy and paste."), Colors.WHITE))
                        .then(ClientCommands.argument("texto", StringArgumentType.greedyString()).executes(x -> run(c, StringArgumentType.getString(x, "texto").strip()))));
            }
        });
        WorldDrawing.add(camera -> {
            Room room = c.roomNotesOn ? DungeonRooms.here() : null;
            if (room == null || Dungeon.run.inBoss()) return;
            for (RoomNote n : c.roomNotes.getOrDefault(room.name(), List.of())) Draw.place(Kind.NOTE, room.world(n.x(), n.y(), n.z()), Colors.MOON, n.text());
        });
    }

    private static int run(Config c, String text) {
        if (text.equals("colar") || text.equals("paste")) return paste(c);
        Room room = SkyBlock.inDungeon() ? DungeonRooms.here() : null;
        if (room == null) return say(t("Entre em uma sala da dungeon primeiro.", "Enter a dungeon room first."), Colors.DANGER);
        List<RoomNote> notes = c.roomNotes.getOrDefault(room.name(), List.of());
        String title = RoomBook.name(room.name());
        switch (text) {
            case "apagar", "delete" -> {
                int[] me = room.inside(Minecraft.getInstance().player.blockPosition());
                RoomNote near = notes.stream().min(Comparator.comparingDouble(n -> Math.pow(n.x() - me[0], 2) + Math.pow(n.y() - me[1], 2) + Math.pow(n.z() - me[2], 2))).orElse(null);
                if (near == null) return say(t("Esta sala não tem notas.", "This room has no notes."), Colors.DIM);
                List<RoomNote> left = new ArrayList<>(notes);
                left.remove(near);
                if (left.isEmpty()) c.roomNotes.remove(room.name());
                else c.roomNotes.put(room.name(), left);
                c.save();
                return say(t("Nota apagada: ", "Note deleted: ") + near.text(), Colors.READY);
            }
            case "copiar", "copy" -> {
                if (notes.isEmpty()) return say(t("Esta sala não tem notas.", "This room has no notes."), Colors.DIM);
                Minecraft.getInstance().keyboardHandler.setClipboard(RoomNote.share(room.name(), notes));
                return say(t("Notas de " + title + " copiadas. O seu amigo copia o código e usa /nota colar.", "Notes of " + title + " copied. Your friend copies the code and uses /roomnote paste."), Colors.READY);
            }
            default -> {
                HitResult hit = Minecraft.getInstance().player.pick(REACH, 1, false);
                if (!(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK) return say(t("Mire em um bloco da sala.", "Look at a block in the room."), Colors.DANGER);
                BlockPos at = block.getBlockPos();
                int[] p = room.inside(at);
                RoomNote note = new RoomNote(p[0], p[1], p[2], text);
                if (!note.valid()) return say(t("A nota pode ter até " + RoomNote.LONGEST + " letras.", "A note can have up to " + RoomNote.LONGEST + " letters."), Colors.DANGER);
                RoomNote.put(c.roomNotes, room.name(), note);
                c.save();
                return say(t("Nota guardada em ", "Note saved in ") + title + ".", Colors.READY);
            }
        }
    }

    private static int paste(Config c) {
        Map<String, List<RoomNote>> got = RoomNote.read(Minecraft.getInstance().keyboardHandler.getClipboard());
        if (got.isEmpty()) return say(t("O texto copiado não é um código de notas.", "The copied text is not a notes code."), Colors.DANGER);
        got.forEach((room, notes) -> {
            notes.forEach(n -> RoomNote.put(c.roomNotes, room, n));
            say(notes.size() + t(notes.size() == 1 ? " nota em " : " notas em ", notes.size() == 1 ? " note in " : " notes in ") + RoomBook.name(room) + ".", Colors.READY);
        });
        c.save();
        return 1;
    }

    private static int say(String text, int color) {
        Offer.say(text, color);
        return 1;
    }
}
