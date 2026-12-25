package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.DungeonText;
import com.exemplo.paivapack.core.Legacy;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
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
    /** O que fica no chão da dungeon e quase ninguém pega. */
    private static final Pattern DROPS = Pattern.compile("(?:Blessing of .+|Superboom TNT.*|Premium Flesh|Journal Entry|Skeleton Skull|Revive Stone)");
    private static Set<Entity> junk = Set.of();
    private static Set<Entity> finding = new HashSet<>();
    private static Set<Entity> dropped = Set.of();
    private static Set<Entity> droppedNow = new HashSet<>();

    /** Os nomes que já dizem 0 de vida. */
    private static Set<Entity> dead = Set.of();
    private static Set<Entity> deadNow = new HashSet<>();
    private static final int NEXT = 3;
    private static final double NEAR = 5;

    private Clutter() { }

    static void register() {
        SkyBlock.onLeave(() -> junk = dropped = dead = Set.of());
        Entities.watch(() -> PaivaPack.config().hideDying, () -> deadNow = new HashSet<>(), e -> {
            if (e instanceof ArmorStand s && s.hasCustomName() && DungeonText.dead(Legacy.signs(Texts.plain(s.getCustomName())))) deadNow.add(e);
        }, () -> dead = deadNow);
        Entities.watch(() -> PaivaPack.config().hideClutter && SkyBlock.inDungeon(), () -> finding = new HashSet<>(), e -> {
            if (e instanceof ItemEntity i && i.getItem().is(Items.BONE_MEAL)
                    || e instanceof ArmorStand s && (WORN.contains(Skins.of(s.getItemBySlot(EquipmentSlot.HEAD))) || FAIRY.equals(Skins.of(s.getMainHandItem())))) finding.add(e);
        }, () -> junk = finding);
        Entities.watch(() -> PaivaPack.config().hideDrops && SkyBlock.inDungeon(), () -> droppedNow = new HashSet<>(), e -> {
            if (e instanceof ItemEntity i && drop(i.getItem().getHoverName())
                    || e instanceof ArmorStand s && (s.hasCustomName() && drop(s.getCustomName()) || drop(s.getItemBySlot(EquipmentSlot.HEAD).getHoverName()))) droppedNow.add(e);
        }, () -> dropped = droppedNow);
    }

    private static boolean drop(Component name) { return DROPS.matcher(Texts.plain(name).strip()).matches(); }

    /** Muitos mobs do Hypixel têm corpo de jogador; o que os separa de gente é a versão do id. */
    private static boolean dying(Entity e) {
        return e instanceof LivingEntity l && l.isDeadOrDying() && e != Minecraft.getInstance().player && !(e instanceof Player && e.getUUID().version() == 4);
    }

    /** O nome fica em um suporte criado logo depois do mob, e continua ali enquanto o corpo cai. */
    private static boolean named(ArmorStand s) {
        if (!s.hasCustomName()) return false;
        if (dead.contains(s)) return true;
        for (int back = 1; back <= NEXT; back++) {
            Entity mob = s.level().getEntity(s.getId() - back);
            if (mob instanceof LivingEntity && !(mob instanceof ArmorStand)) return dying(mob) && mob.distanceToSqr(s) < NEAR * NEAR; // o dono é o mais próximo
        }
        return false;
    }

    public static boolean hides(Entity e) {
        if (Livid.hides(e)) return true;
        if (!dropped.isEmpty() && PaivaPack.config().hideDrops && dropped.contains(e)) return true;
        if (PaivaPack.config().hideDying && SkyBlock.active() && (e instanceof ArmorStand s ? named(s) : dying(e))) return true;
        return !junk.isEmpty() && PaivaPack.config().hideClutter && junk.contains(e);
    }
}
