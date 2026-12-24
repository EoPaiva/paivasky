package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Places;
import com.exemplo.paivapack.core.Places.Spot;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

/** As Fairy Souls que faltam nesta ilha. O mod lembra as que o jogador já pegou, por perfil. */
final class FairySouls {
    private static final int SHOWN = 4;
    private static final double REACH = 8;
    private static List<Spot> left = List.of();
    private static int all;

    private FairySouls() { }

    static void register() {
        Hud.add(new Panel("almas", "Fairy Souls", "Fairy Souls", Stack.Side.LEFT, () -> PaivaPack.config().fairySouls, FairySouls::rows, () -> List.of(
                Row.bar("Hub", "64/81", Colors.WHITE, 0.79))));
        SkyBlock.onLeave(() -> left = List.of());
        SkyBlock.onRead(FairySouls::read);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !SkyBlock.active()) return;
            String text = Texts.plain(message).strip();
            // Vale mesmo com a função desligada: quem ligar depois já começa com as que pegou
            if (text.startsWith("SOUL! You found a Fairy Soul!") || text.equals("You have already found that Fairy Soul!")) found();
        });
        WorldDrawing.add(camera -> {
            if (PaivaPack.config().fairySouls) for (Spot s : left) Draw.place(new BlockPos(s.x(), s.y(), s.z()), Colors.MYTHIC, "Fairy Soul");
        });
    }

    private static String key(Spot s) { return "soul." + SkyBlock.area() + "." + s.key(); }

    private static void read() {
        if (!PaivaPack.config().fairySouls) return;
        List<Spot> here = Places.souls(SkyBlock.area());
        all = here.size();
        var me = Minecraft.getInstance().player;
        var book = Notes.book();
        left = here.stream().filter(s -> !book.has(key(s))).sorted(Comparator.comparingDouble(s -> s.away(me.getX(), me.getY(), me.getZ()))).limit(SHOWN).toList();
    }

    private static void found() {
        var me = Minecraft.getInstance().player;
        Places.souls(SkyBlock.area()).stream().filter(s -> s.away(me.getX(), me.getY(), me.getZ()) < REACH)
                .min(Comparator.comparingDouble(s -> s.away(me.getX(), me.getY(), me.getZ()))).ifPresent(s -> Notes.book().set(key(s), 1));
        read();
    }

    private static List<Row> rows() {
        if (all == 0 || Places.souls(SkyBlock.area()).isEmpty()) return List.of();
        int done = Notes.book().under("soul." + SkyBlock.area() + ".").size();
        return List.of(done >= all ? Row.of(SkyBlock.area(), t("completo", "complete"), Colors.READY) : Row.bar(SkyBlock.area(), done + "/" + all, Colors.WHITE, (double) done / all));
    }
}
