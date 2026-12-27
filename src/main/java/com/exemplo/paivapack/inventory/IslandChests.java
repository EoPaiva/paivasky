package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Storage;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import com.exemplo.paivapack.world.Waypoints;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

/** Os baús que o jogador pôs na própria ilha: qual foi aberto, quais saíram do lugar e o caminho até um deles. */
public final class IslandChests {
    private static final String ISLAND = "Private Island";
    /** Entre o clique no baú e a tela dele, em milissegundos. */
    private static final long CLICK = 3000;
    /** Até onde o bloco com certeza já foi recebido do servidor. */
    private static final double NEAR = 24;

    private static BlockPos clicked;
    private static long clickedAt;
    /** O baú pedido de fora da ilha: a marca aparece quando o jogador chega. */
    private static String going;

    private IslandChests() { }

    public static void register() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (home() && level.getBlockState(hit.getBlockPos()).getBlock() instanceof ChestBlock) {
                clicked = whole(level, hit.getBlockPos());
                clickedAt = System.currentTimeMillis();
            }
            return InteractionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null || mc.player.tickCount % 20 != 10 || !home()) return;
            if (going != null) mark(going);
            going = null;
            if (mc.gui.screen() != null) return;
            for (String page : OtherChests.chests()) {
                int[] at = Storage.spot(page);
                BlockPos pos = new BlockPos(at[0], at[1], at[2]);
                if (pos.distToCenterSqr(mc.player.position()) > NEAR * NEAR || !mc.level.hasChunkAt(pos)) continue;
                // Quebrado, ou virou a metade de um baú duplo que se lembra pelo outro lado
                if (!(mc.level.getBlockState(pos).getBlock() instanceof ChestBlock) || !whole(mc.level, pos).equals(pos)) OtherChests.forget(page);
            }
        });
    }

    private static boolean home() { return PaivaPack.config().islandChests && SkyBlock.active() && !SkyBlock.guest() && SkyBlock.area().equals(ISLAND); }

    /** Um baú duplo é um lugar só: vale a metade de menor coordenada. */
    private static BlockPos whole(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof ChestBlock) || state.getValue(ChestBlock.TYPE) == ChestType.SINGLE) return pos;
        BlockPos other = pos.relative(ChestBlock.getConnectedDirection(state));
        return other.compareTo(pos) < 0 ? other : pos;
    }

    /** A página do baú da ilha que acabou de abrir; nulo se a tela é outra coisa. */
    static String opened(AbstractContainerScreen<?> screen) {
        if (clicked == null || System.currentTimeMillis() - clickedAt > CLICK || !home() || !Texts.plain(screen.getTitle()).strip().matches("(?:Large |Trapped )?Chest")) return null;
        String page = Storage.island(clicked.getX(), clicked.getY(), clicked.getZ());
        clicked = null;
        return page;
    }

    /** Um clique: marca o baú, ou manda o comando que leva à ilha. */
    static void go(String page) {
        if (home()) {
            mark(page);
            return;
        }
        going = page;
        KeyCommands.send("is");
    }

    private static void mark(String page) {
        int[] at = Storage.spot(page);
        Waypoints.mark(t("Baú", "Chest"), at[0], at[1], at[2]);
    }
}
