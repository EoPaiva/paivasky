package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.SafariList;
import com.exemplo.paivapack.core.SafariList.Biome;
import com.exemplo.paivapack.core.SafariWater;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** O que tapa a vista no Safari: água, névoa, gelo, escuridão, quadros e cápsulas. Fora dele, tudo é como o jogo desenha. Conferido no Sparkling Mutuals (LGPL-2.1). */
public final class SafariView {
    /** Enquanto o jogador arrasta o número, o mundo não é refeito a cada passo. */
    private static final int SETTLED = 8;
    private static final int LOOK = 10;
    private static final int REACH = 6;
    private static final int CANDLE = 0xFF8A8A;

    /** Nula com a água do jogo. É lida pelas threads que montam o mundo. */
    private static volatile SafariWater water;
    private static SafariWater asked;
    private static int same;
    private static ClientLevel seen;
    private static boolean safari;
    private static Biome biome;
    private static BlockPos candle;
    private static int ticks;

    private SafariView() { }

    static void register() {
        Config c = PaivaPack.config();
        ClientTickEvents.END_CLIENT_TICK.register(mc -> tick(mc, c));
    }

    private static void tick(Minecraft mc, Config c) {
        var player = mc.player;
        safari = player != null && Forest.safari();
        biome = safari ? SafariList.at(player.getX(), player.getY(), player.getZ()) : null;
        if (mc.level != seen) { // o mundo novo ainda vai ser montado: não há o que refazer
            seen = mc.level;
            water = null;
            candle = null;
        }
        SafariWater next = safari && Edition.FULL && c.safariWater ? new SafariWater(c.waterForest, c.waterCavern, c.waterIcy, c.waterHaunted) : null;
        same = java.util.Objects.equals(next, asked) ? same + 1 : 0;
        asked = next;
        boolean dragged = next != null && water != null;
        if (mc.level != null && !java.util.Objects.equals(next, water) && (!dragged || same >= SETTLED)) {
            water = next;
            mc.levelExtractor.allChanged();
        }
        if (++ticks % LOOK == 0) candle = c.safariCandle && biome == Biome.HAUNTED && incense(player) ? candle(mc.level, player.blockPosition()) : null;
    }

    private static boolean incense(Entity player) {
        return player instanceof net.minecraft.world.entity.player.Player p && List.of(p.getMainHandItem(), p.getOffhandItem()).stream().anyMatch(s -> Texts.plain(s.getHoverName()).strip().equals("Soothing Incense"));
    }

    /** A vela vermelha mais perto. */
    private static BlockPos candle(ClientLevel level, BlockPos from) {
        BlockPos best = null;
        for (BlockPos at : BlockPos.betweenClosed(from.offset(-REACH, -3, -REACH), from.offset(REACH, 3, REACH)))
            if (level.isLoaded(at) && level.getBlockState(at).is(Blocks.DYED_CANDLE.red()) && (best == null || at.distSqr(from) < best.distSqr(from))) best = at.immutable();
        return best;
    }

    static void draw() {
        if (candle == null) return;
        Vec3 middle = Vec3.atCenterOf(candle);
        if (!Entities.sees(middle)) return;
        Draw.visible(Kind.CRITTER, new AABB(candle).deflate(0.25, 0, 0.25), CANDLE);
        Draw.name(Kind.CRITTER, middle.add(0, 0.8, 0), "Soothing Incense", CANDLE, false);
    }

    /** A cor da água neste bloco. */
    public static int water(int argb, BlockPos at) {
        SafariWater now = water;
        return now == null ? argb : now.color(argb, at.getX(), at.getY(), at.getZ());
    }

    /** Sem a névoa e o azul de quando se está embaixo dela. */
    public static boolean clear() {
        SafariWater now = water;
        return now != null && now.changes(biome);
    }

    public static boolean thaws() { return biome == Biome.ICY && PaivaPack.config().safariFrost; }

    public static boolean lights() { return safari && PaivaPack.config().safariDark; }

    /** As coordenadas são as da câmera. */
    public static boolean hides(Entity e, double x, double y, double z) {
        if (!safari) return false;
        Config c = PaivaPack.config();
        if (e instanceof Painting) return c.safariPaintings && biome == Biome.HAUNTED;
        if (e instanceof ItemEntity i) return c.safariGround && SkyBlockItem.id(i.getItem()).equals("CRITTER_CAPSULE");
        return c.safariFlying && e instanceof Display.ItemDisplay d && e.distanceToSqr(x, y, z) <= c.capsuleNear * c.capsuleNear
                && d.itemRenderState() != null && SkyBlockItem.id(d.itemRenderState().itemStack()).endsWith("CRITTER_CAPSULE");
    }
}
