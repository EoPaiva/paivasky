package com.exemplo.paivapack.world;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Passa pelas entidades uma vez só, 5 vezes por segundo, para todas as funções que precisam. */
public final class Entities {
    private record Watcher(BooleanSupplier on, Runnable start, Consumer<Entity> each, Runnable end) { }

    private static final int EVERY = 4;
    private static final List<Watcher> watchers = new ArrayList<>();
    private static int ticks;

    private Entities() { }

    static void watch(BooleanSupplier on, Runnable start, Consumer<Entity> each) { watch(on, start, each, () -> { }); }

    static void watch(BooleanSupplier on, Runnable start, Consumer<Entity> each, Runnable end) { watchers.add(new Watcher(on, start, each, end)); }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (++ticks % EVERY != 0 || !SkyBlock.active() || mc.player == null) return;
            List<Watcher> now = watchers.stream().filter(w -> w.on.getAsBoolean()).toList();
            if (now.isEmpty()) return;
            now.forEach(w -> w.start.run());
            for (Entity e : mc.level.entitiesForRendering()) for (Watcher w : now) w.each.accept(e);
            now.forEach(w -> w.end.run());
        });
    }

    /** O jogador consegue ver: sem parede no meio e sem invisibilidade. */
    static boolean visible(Entity e) {
        return !e.isInvisible() && Minecraft.getInstance().player.hasLineOfSight(e);
    }

    /** Para o que fica em um suporte invisível, como uma cabeça voando: o que se vê é a cabeça. */
    static boolean sight(Entity e) { return Minecraft.getInstance().player.hasLineOfSight(e); }

    /** O mesmo para um ponto, como a cabeça de um suporte que não tem tamanho nenhum. */
    static boolean sees(Vec3 at) {
        var player = Minecraft.getInstance().player;
        return player.level().clip(new ClipContext(player.getEyePosition(), at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
    }

    /** A caixa no ponto em que o jogo está desenhando a entidade neste quadro. */
    static AABB box(Entity e) {
        Vec3 now = e.getPosition(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true));
        return e.getBoundingBox().move(now.subtract(e.position()));
    }
}
