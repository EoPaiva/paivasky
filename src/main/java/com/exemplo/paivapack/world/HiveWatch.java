package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Hives;
import com.exemplo.paivapack.core.Hives.Hive;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** As colmeias do Torrhus Canyon: qual está cheia, quando a próxima enche e onde fica a mais perto. */
final class HiveWatch {
    private static final int HONEY = 0xFFB52E;
    private static final double SIGN = 3;
    /** O relógio das vazias só aparece de perto: de longe ele cobre o nome das cheias. */
    private static final double SEEN = 24;
    private static final long LOOK = 250;
    private static final Vault<Hives.Book> BOOK = new Vault<>("colmeias", Hives.Book.class, Hives.Book::new);
    private static final Hives hives = new Hives();

    private HiveWatch() { }

    static void register(Config c) {
        Hud.add(new Panel("colmeias", "Colmeias", "Honeyhives", Stack.Side.RIGHT, () -> c.hives, HiveWatch::rows, () -> List.of(
                Row.big(t("cheias", "full"), "12/19", Colors.WHITE), Row.of(t("Próxima", "Next"), "8:20"), Row.of(t("Mais perto", "Nearest"), "34 m", HONEY))));
        SkyBlock.onLeave(hives::leave);
        SkyBlock.onRead(() -> {
            long now = System.currentTimeMillis();
            if (!c.hives || BOOK.get().told || Hives.next(BOOK.get(), now) > 0) return;
            BOOK.change(b -> { if (Hives.allFull(b, now)) Alerts.show(t("As colmeias do Torrhus encheram", "Torrhus Honeyhives are full"), HONEY); });
        });
        AttackBlockCallback.EVENT.register((player, level, hand, pos, side) -> touched(c, level, pos));
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> touched(c, level, hit.getBlockPos()));
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !c.hives || !Forest.torrhus()) return;
            long now = System.currentTimeMillis();
            for (String line : Texts.plain(message).split("\n")) {
                String text = line.strip();
                if (text.startsWith("HIVE!") || text.startsWith("QUEEN BEE!") || text.startsWith("You stick your hand into the honeyhive")) BOOK.change(b -> hives.hear(b, text, now));
            }
        });
        Entities.watch(() -> c.hives && Forest.torrhus(), () -> { }, HiveWatch::sign, () -> { });
        WorldDrawing.add(camera -> { if (c.hives && Forest.torrhus()) draw(c, camera); });
    }

    private static InteractionResult touched(Config c, Level level, BlockPos pos) {
        if (c.hives && level.isClientSide() && Forest.torrhus()) {
            Hive h = Hives.at(pos.getX(), pos.getY(), pos.getZ());
            if (h != null) hives.click(h, System.currentTimeMillis());
        }
        return InteractionResult.PASS;
    }

    /** O texto que o servidor põe em cima de cada uma. */
    private static void sign(Entity e) {
        String label = e instanceof Display.TextDisplay d && d.textRenderState() != null ? Texts.plain(d.textRenderState().text()) : e.hasCustomName() ? Texts.plain(e.getCustomName()) : "";
        if (!label.startsWith("Refill in") && !label.startsWith("Click to loot")) return;
        Hives.ALL.stream().filter(h -> away(h, e.position()) <= SIGN).min(Comparator.comparingDouble(h -> away(h, e.position()))).ifPresent(h -> {
            long now = System.currentTimeMillis();
            // Quase sempre o relógio só confirma o que já se sabe; aí não há o que guardar
            if (hives.read(BOOK.get(), h, label, now) >= 0) BOOK.change(b -> hives.see(b, h, label, now));
        });
    }

    private static double away(Hive h, Vec3 at) { return h.away(at.x, at.y, at.z); }

    /** Uma colmeia que o mapa diz não existir mais não é um lugar para ir. */
    private static boolean there(Hive h) {
        Level level = Minecraft.getInstance().level;
        BlockPos at = new BlockPos(h.x(), h.y(), h.z());
        return !level.isLoaded(at) || level.getBlockState(at).is(Blocks.BEE_NEST);
    }

    private static Hive nearest(long now) {
        Vec3 me = Minecraft.getInstance().player.position();
        return Hives.ALL.stream().filter(h -> Hives.full(BOOK.get(), h, now) && there(h)).min(Comparator.comparingDouble(h -> away(h, me))).orElse(null);
    }

    private static List<Row> rows() {
        if (!Forest.torrhus() || Minecraft.getInstance().player == null) return List.of();
        long now = System.currentTimeMillis();
        List<Row> rows = new ArrayList<>();
        int full = Hives.full(BOOK.get(), now);
        rows.add(Row.big(t("cheias", "full"), full + "/" + Hives.ALL.size(), full == Hives.ALL.size() ? Colors.READY : Colors.WHITE));
        long next = Hives.next(BOOK.get(), now);
        if (next > 0) rows.add(Row.of(t("Próxima", "Next"), SkyTime.clock(next - now)));
        Hive h = nearest(now);
        if (h != null) rows.add(Row.of(t("Mais perto", "Nearest"), Math.round(away(h, Minecraft.getInstance().player.position())) + " m", HONEY));
        return rows;
    }

    /** As cheias, e os lugares delas: não mudam de um quadro para o outro. */
    private static List<Hive> ready = List.of();
    private static List<Hives.Spot> spots = List.of();
    private static long looked;

    private static void look(Vec3 camera, long now) {
        if (now - looked < LOOK && now >= looked) return;
        looked = now;
        ready = Hives.ALL.stream().filter(h -> Hives.full(BOOK.get(), h, now) && there(h)).toList();
        spots = Hives.spots(ready, camera.x, camera.y, camera.z);
    }

    /** Lugares fixos do mapa, e só as que estão cheias para este jogador. */
    private static void draw(Config c, Vec3 camera) {
        if (c.hivesTicket && SafariKeeper.ticket()) return;
        long now = System.currentTimeMillis();
        look(camera, now);
        for (Hive h : ready) Draw.place(Kind.HIVE, new BlockPos(h.x(), h.y(), h.z()), HONEY, null);
        for (Hives.Spot s : spots) Draw.name(Kind.HIVE, top(s.nearest()), s.amount() > 1 ? "Honeyhive ×" + s.amount() : "Honeyhive", HONEY, false);
        for (Hive h : Hives.ALL) {
            if (away(h, camera) > SEEN || Hives.full(BOOK.get(), h, now) || !there(h) || !Entities.sees(top(h))) continue;
            Draw.name(Kind.HIVE, top(h), SkyTime.clock(Hives.left(BOOK.get(), h, now)), Colors.DIM, false);
        }
    }

    private static Vec3 top(Hive h) { return new Vec3(h.x() + 0.5, h.y() + 1.5, h.z() + 0.5); }

    /** Quando a próxima enche, ou zero. */
    static long next() { return Hives.next(BOOK.get(), System.currentTimeMillis()); }
}
