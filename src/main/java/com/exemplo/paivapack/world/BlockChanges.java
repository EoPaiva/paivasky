package com.exemplo.paivapack.world;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Avisa quem precisa dos blocos que o servidor troca. Sem ninguém precisando, custa uma comparação. */
public final class BlockChanges {
    private record Listener(BooleanSupplier on, BiConsumer<BlockPos, BlockState> then) { }

    private static final List<Listener> listeners = new ArrayList<>();
    private static List<Listener> active = List.of();

    private BlockChanges() { }

    static void register() {
        SkyBlock.onRead(BlockChanges::check);
        SkyBlock.onLeave(() -> active = List.of());
    }

    /** @param on conferido a cada leitura do SkyBlock */
    static void listen(BooleanSupplier on, BiConsumer<BlockPos, BlockState> then) { listeners.add(new Listener(on, then)); }

    /** Para quem não pode esperar a próxima leitura. */
    static void check() {
        List<Listener> now = new ArrayList<>();
        for (Listener l : listeners) if (l.on.getAsBoolean()) now.add(l);
        active = now;
    }

    public static void changed(BlockPos pos, BlockState state) {
        for (Listener l : active) l.then.accept(pos.immutable(), state);
    }
}
