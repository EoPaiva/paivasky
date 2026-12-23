package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.CombatText;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Giant;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A luta do Kuudra: suprimentos à vista, balista, chão perigoso e veneno de flecha. */
final class Kuudra {
    private static final int POISON = 32;
    private static final int LAVA = 67;

    private static final List<BlockPos> supplies = new ArrayList<>();
    private static final List<BlockPos> builds = new ArrayList<>();
    private static CombatText.Kuudra phase = CombatText.Kuudra.NONE;
    private static int danger;

    private Kuudra() { }

    static boolean here() { return SkyBlock.active() && SkyBlock.area().startsWith("Kuudra"); }

    static void register() {
        SkyBlock.onLeave(() -> {
            phase = CombatText.Kuudra.NONE;
            supplies.clear();
            builds.clear();
            danger = 0;
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !here()) return;
            CombatText.Kuudra next = CombatText.kuudra(message.getString().replaceAll("§.", ""));
            if (next == null) return;
            phase = next;
            if (phase == CombatText.Kuudra.FIGHT && PaivaPack.config().kuudra) poison();
        });
        Entities.watch(() -> PaivaPack.config().kuudra && here(), () -> {
            supplies.clear();
            builds.clear();
            ground();
        }, Kuudra::look);
        WorldDrawing.add(camera -> {
            if (!PaivaPack.config().kuudra || !here()) return;
            String name = phase == CombatText.Kuudra.FIGHT ? t("Combustível", "Fuel") : t("Suprimento", "Supply");
            for (BlockPos p : supplies) Draw.place(p, 0xFFD58A, name);
            for (BlockPos p : builds) Draw.place(p, Colors.READY, t("Montar", "Build"));
        });
    }

    private static void look(Entity e) {
        if (e instanceof Giant && e.getY() < LAVA) {
            // O gigante invisível segura a caixa na mão, um pouco para o lado
            double turn = Math.toRadians(e.getYRot() + 115);
            Vec3 box = new Vec3(e.getX() + 4.5 * Math.cos(turn), 75.5, e.getZ() + 4.5 * Math.sin(turn));
            if (sees(box)) supplies.add(BlockPos.containing(box));
        } else if (e instanceof ArmorStand && e.hasCustomName() && e.getCustomName().getString().contains("SNEAK + PUNCH")) {
            builds.add(e.blockPosition());
        }
    }

    private static boolean sees(Vec3 to) {
        Minecraft mc = Minecraft.getInstance();
        return mc.level.clip(new ClipContext(mc.player.getEyePosition(), to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player))
                .getType() == HitResult.Type.MISS;
    }

    /** O chão muda de verde a vermelho antes de o Kuudra bater ali. */
    private static void ground() {
        Minecraft mc = Minecraft.getInstance();
        int now = 0;
        for (int i = 1; i <= 5 && now == 0; i++) now = level(mc.level.getBlockState(mc.player.blockPosition().below(i)).getBlock());
        if (now >= 3 && now > danger) Alerts.show(t("Saia daí", "Get out of there"), now >= 4 ? Colors.DANGER : 0xFFD58A);
        danger = now;
    }

    private static int level(Block b) {
        var clay = Blocks.DYED_TERRACOTTA;
        if (b == clay.green()) return 1;
        if (b == clay.lime()) return 2;
        if (b == clay.yellow()) return 3;
        if (b == clay.orange()) return 4;
        return b == clay.red() || b == clay.pink() ? 5 : 0;
    }

    private static void poison() {
        var inventory = Minecraft.getInstance().player.getInventory();
        int count = 0;
        boolean bow = false;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            var item = inventory.getItem(i);
            bow |= item.getItem() instanceof BowItem;
            if (SkyBlockItem.id(item).equals("TOXIC_ARROW_POISON")) count += item.getCount();
        }
        if (bow && count < POISON) Alerts.show(count == 0 ? t("Sem veneno de flecha", "No arrow poison") : t("Pouco veneno de flecha: ", "Low arrow poison: ") + count, Colors.DANGER);
    }
}
