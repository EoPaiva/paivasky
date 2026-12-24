package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;

/** O que só atrapalha na dungeon: mobs caindo mortos e os enfeites das classes. A ideia veio do Odin (BSD-3-Clause). */
public final class Clutter {
    private static final String FAIRY = "2eedcffc6a11a3834a28849cc316af7a2752a376d536cf84039cf79108b167ae";
    private static final Set<String> WORN = Set.of("2f24ed6875304fa4a1f0c785b2cb6a6a72563e9f3e24ea55e18178452119aa66",
            "37d83674926b89714e6b5a55470501c04b066dd87bf6c335cddc6e60a1a1a5f5");
    private static Set<Entity> junk = Set.of();
    private static Set<Entity> finding = new HashSet<>();

    private Clutter() { }

    static void register() {
        SkyBlock.onLeave(() -> junk = Set.of());
        Entities.watch(() -> PaivaPack.config().hideClutter && SkyBlock.inDungeon(), () -> finding = new HashSet<>(), e -> {
            if (e instanceof ItemEntity i && i.getItem().is(Items.BONE_MEAL)
                    || e instanceof ArmorStand s && (WORN.contains(Skins.of(s.getItemBySlot(EquipmentSlot.HEAD))) || FAIRY.equals(Skins.of(s.getMainHandItem())))) finding.add(e);
        }, () -> junk = finding);
    }

    public static boolean hides(Entity e) {
        if (PaivaPack.config().hideDying && e instanceof LivingEntity l && l.deathTime > 0 && !(e instanceof Player)) return true;
        return !junk.isEmpty() && PaivaPack.config().hideClutter && junk.contains(e);
    }
}
