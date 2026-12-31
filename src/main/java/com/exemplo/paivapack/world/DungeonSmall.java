package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.DungeonText;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.RunText;
import com.exemplo.paivapack.core.SeventhFloor;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.paint.Colors;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.SkullBlock;

/** Coisas pequenas da dungeon: Ragnarock, Tactical Insertion, secret já clicado, botões do fim e a espera para entrar de novo. */
final class DungeonSmall {
    private static final long WARP = 30_000;
    private static final long REJOIN = 60_000;
    private static final long CLICKED = 5000;
    /** Um fogo que acende com este tom é o do item, não o de um isqueiro. */
    private static final float TACTICAL_PITCH = 0.74603176F;
    private static final float RAGNAROCK_PITCH = 1.4920635F;
    private static final int TACTICAL = 60;

    private static final Map<BlockPos, Long> clicked = new LinkedHashMap<>();
    private static BlockPos back;
    private static long backAt;
    private static long rejoinAt;

    private DungeonSmall() { }

    static void register(Config c) {
        SkyBlock.onLeave(() -> {
            clicked.clear();
            back = null;
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay) hear(c, Texts.plain(message)); });
        Sounds.listen(p -> {
            String name = Sounds.name(p);
            if (c.ragnarock && name.startsWith("mob.wolf_howl") && Math.abs(p.getPitch() - RAGNAROCK_PITCH) < 0.001 && holds("RAGNAROCK_AXE")) {
                int strength = RunText.ragnarock(SkyBlockItem.lore(Minecraft.getInstance().player.getMainHandItem()));
                if (strength > 0) Alerts.show(t("+" + strength + " de força", "+" + strength + " strength"), Colors.READY);
            }
            if (c.tactical && name.equals("item.flintandsteel.use") && Math.abs(p.getPitch() - TACTICAL_PITCH) < 0.001 && holds("TACTICAL_INSERTION")) {
                back = Minecraft.getInstance().player.blockPosition();
                backAt = ServerClock.now() + TACTICAL;
            }
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (level.isClientSide() && c.clickedSecrets && SkyBlock.inDungeon() && !Dungeon.run.inBoss()) {
                Block block = level.getBlockState(hit.getBlockPos()).getBlock();
                if (block instanceof ChestBlock || block instanceof LeverBlock || block instanceof SkullBlock) {
                    clicked.put(hit.getBlockPos().immutable(), System.currentTimeMillis() + CLICKED);
                }
            }
            return InteractionResult.PASS;
        });
        WorldDrawing.add(camera -> {
            if (back != null) {
                long left = backAt - ServerClock.now();
                if (left <= 0) back = null;
                else Draw.place(Kind.DUNGEON_PLACE, back, 0xD0A6FF, t("Volta em ", "Back in ") + SeventhFloor.seconds(left));
            }
            if (clicked.isEmpty()) return;
            long now = System.currentTimeMillis();
            clicked.values().removeIf(until -> now > until);
            clicked.keySet().forEach(p -> Draw.faint(Kind.CLICKED, p, Colors.READY));
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (rejoinAt == 0 || mc.player == null || System.currentTimeMillis() < rejoinAt) return;
            rejoinAt = 0;
            if (!SkyBlock.active()) Offer.line(t("Já dá para voltar ao SkyBlock. ", "You can go back to SkyBlock. "), t("[Entrar]", "[Join]"), "skyblock");
        });
    }

    private static boolean holds(String id) {
        return Minecraft.getInstance().player != null && SkyBlockItem.id(Minecraft.getInstance().player.getMainHandItem()).equals(id);
    }

    private static void hear(Config c, String text) {
        if (c.rejoinTimer && rejoinAt == 0 && RunText.kicked(text)) {
            rejoinAt = System.currentTimeMillis() + REJOIN;
            Offer.say(t("O Hypixel pede um minuto antes de entrar de novo. Eu aviso.", "Hypixel asks for a minute before joining again. I will tell you."), Colors.DIM);
        }
        if (!SkyBlock.active()) return;
        if (c.warpCooldown && RunText.entered(text)) Notes.book().set("timer.Warp", System.currentTimeMillis() + WARP);
        if (c.ragnarock && RunText.ragnarockLost(text)) Alerts.show(t("Ragnarock cancelado", "Ragnarock cancelled"), Colors.DANGER);
        if (!SkyBlock.inDungeon()) return;
        String me = Minecraft.getInstance().getUser().getName();
        if (c.draftButton && me.equals(DungeonText.failed(text))) {
            Offer.line(t("Você errou o enigma. ", "You failed the puzzle. "), t("[Pegar o Architect's First Draft]", "[Get Architect's First Draft]"), "gfs ARCHITECT_FIRST_DRAFT 1");
        }
        if (c.endButtons && RunText.over(text)) {
            Offer.add(Offer.text(t("Fim. ", "Done. "), Colors.DIM)
                    .append(Offer.button(t("[Outra corrida]", "[Run again]"), Colors.READY, "instancerequeue", t("Entra na mesma dungeon com o grupo", "Joins the same dungeon with the party")))
                    .append("  ").append(Offer.button(t("[Números da corrida]", "[Run stats]"), Colors.MOON, "showextrastats", null)));
        }
    }
}
