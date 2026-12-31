package com.exemplo.paivapack.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Passa pelas entidades uma vez só, 5 vezes por segundo, para todas as funções que precisam. */
public final class Entities {
    private static final class Watcher {
        final BooleanSupplier on;
        final Runnable start;
        final Consumer<Entity> each;
        final Runnable end;
        boolean was;

        Watcher(BooleanSupplier on, Runnable start, Consumer<Entity> each, Runnable end) {
            this.on = on;
            this.start = start;
            this.each = each;
            this.end = end;
        }

        /** Desligada, ela para de olhar e esquece na hora o que já tinha achado. */
        boolean now() {
            boolean is = on.getAsBoolean();
            if (was && !is) start.run();
            return was = is;
        }
    }

    private record Named(Component from, String plain) { }

    private static final int EVERY = 4;
    private static final List<Watcher> watchers = new ArrayList<>();
    private static int ticks;
    /** O nome de cada suporte só muda quando a vida do mob muda: várias funções leem o mesmo, e sem cores ele é feito uma vez só. */
    private static final Map<Entity, Named> names = new WeakHashMap<>();

    private Entities() { }

    /** @param start roda antes de cada passada, e uma vez quando a função é desligada: é onde se esquece o que foi achado */
    static void watch(BooleanSupplier on, Runnable start, Consumer<Entity> each) { watch(on, start, each, () -> { }); }

    static void watch(BooleanSupplier on, Runnable start, Consumer<Entity> each, Runnable end) { watchers.add(new Watcher(on, start, each, end)); }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (++ticks % EVERY != 0 || !SkyBlock.active() || mc.player == null) return;
            List<Watcher> now = watchers.stream().filter(Watcher::now).toList();
            if (now.isEmpty()) return;
            now.forEach(w -> w.start.run());
            for (Entity e : mc.level.entitiesForRendering()) for (Watcher w : now) w.each.accept(e);
            now.forEach(w -> w.end.run());
        });
    }

    /** O nome escrito em cima desta entidade, sem cores, ou vazio. */
    static String name(Entity e) {
        Component is = e.getCustomName();
        if (is == null) return "";
        Named old = names.get(e);
        if (old == null || old.from != is) names.put(e, old = new Named(is, Texts.plain(is)));
        return old.plain;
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

    /** Se o olho alcança este bloco: ele mesmo não conta como parede. */
    static boolean sees(BlockPos pos) {
        var player = Minecraft.getInstance().player;
        var hit = player.level().clip(new ClipContext(player.getEyePosition(), Vec3.atCenterOf(pos), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(pos);
    }

    /** A caixa no ponto em que o jogo está desenhando a entidade neste quadro. */
    static AABB box(Entity e) {
        Vec3 now = e.getPosition(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true));
        return e.getBoundingBox().move(now.subtract(e.position()));
    }
}
