package com.exemplo.paivapack.performance;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.world.Forest;
import com.exemplo.paivapack.world.Hotspots;
import com.exemplo.paivapack.world.PetTags;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import java.util.Set;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/** O que o modo desempenho deixa de desenhar. Nada disso muda o jogo no servidor. */
public final class Performance {
    private static final double PLAYER_RANGE = 24;
    private static final double SMALL_RANGE = 20;
    private static final double BLOCK_RANGE = 32;
    private static final int BACKGROUND_FPS = 15;

    /** Só enfeite. Partículas que indicam algo no SkyBlock, como poeira, fogo e notas, continuam. */
    private static final Set<ParticleType<?>> DECORATION = Set.of(ParticleTypes.BLOCK, ParticleTypes.CRIT,
            ParticleTypes.ENCHANTED_HIT, ParticleTypes.DAMAGE_INDICATOR, ParticleTypes.SWEEP_ATTACK, ParticleTypes.POOF,
            ParticleTypes.EXPLOSION, ParticleTypes.EXPLOSION_EMITTER, ParticleTypes.SMOKE, ParticleTypes.LARGE_SMOKE,
            ParticleTypes.EFFECT, ParticleTypes.INSTANT_EFFECT, ParticleTypes.ENTITY_EFFECT, ParticleTypes.ITEM,
            ParticleTypes.RAIN, ParticleTypes.SPLASH, ParticleTypes.UNDERWATER, ParticleTypes.CAMPFIRE_COSY_SMOKE,
            ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, ParticleTypes.ASH, ParticleTypes.WHITE_ASH, ParticleTypes.CHERRY_LEAVES,
            ParticleTypes.PALE_OAK_LEAVES, ParticleTypes.TINTED_LEAVES, ParticleTypes.SPORE_BLOSSOM_AIR,
            ParticleTypes.FALLING_SPORE_BLOSSOM, ParticleTypes.CRIMSON_SPORE, ParticleTypes.WARPED_SPORE,
            ParticleTypes.MYCELIUM, ParticleTypes.FALLING_DUST);

    private Performance() { }

    public static boolean hides(ParticleType<?> type) {
        return PaivaPack.config().fewerParticles && DECORATION.contains(type);
    }

    /** As coordenadas são as da câmera. */
    public static boolean hides(Entity e, double x, double y, double z) {
        Config c = PaivaPack.config();
        if (c.hideHooks && e instanceof FishingHook hook) return hook.getPlayerOwner() != Minecraft.getInstance().player;
        if (c.petNames && PetTags.hides(e)) return true;
        if (Hotspots.hides(e)) return true;
        if (c.cleanTrees && Forest.flying(e)) return true;
        if (!c.hidePlayers && !c.hideEntities) return false;
        if (e instanceof AbstractClientPlayer) {
            // NPCs do Hypixel também são jogadores, mas o id deles não é da versão 4
            return c.hidePlayers && e != Minecraft.getInstance().player && e.getUUID().version() == 4
                    && far(e, x, y, z, PLAYER_RANGE);
        }
        if (!c.hideEntities) return false;
        if (e instanceof LightningBolt || e instanceof FallingBlockEntity) return true;
        boolean small = e instanceof ItemEntity || e instanceof ExperienceOrb || e instanceof HangingEntity
                || e instanceof ArmorStand && !e.hasCustomName();
        return small && far(e, x, y, z, SMALL_RANGE);
    }

    private static boolean far(Entity e, double x, double y, double z, double range) {
        return e.distanceToSqr(x, y, z) > range * range;
    }

    /** Baús, cabeças e placas longe da câmera. */
    public static boolean hides(BlockEntity block) {
        if (!PaivaPack.config().hideBlocks || block instanceof BeaconBlockEntity) return false;
        Vec3 camera = Minecraft.getInstance().gameRenderer.mainCamera().position();
        return block.getBlockPos().distToCenterSqr(camera) > BLOCK_RANGE * BLOCK_RANGE;
    }

    public static int limitFps(int limit) {
        return PaivaPack.config().saveInBackground && !Minecraft.getInstance().isWindowActive()
                ? Math.min(limit, BACKGROUND_FPS) : limit;
    }

    /** Troca as opções de vídeo por valores leves; ao desligar, devolve as de antes. */
    public static void setLightVideo(boolean on) {
        Config c = PaivaPack.config();
        if (c.lightVideo == on) return;
        c.lightVideo = on;
        Options o = Minecraft.getInstance().options;
        if (on) {
            c.videoBackup.clear();
            set("renderDistance", o.renderDistance(), Math.min(6, o.renderDistance().get()));
            set("simulationDistance", o.simulationDistance(), Math.min(5, o.simulationDistance().get()));
            set("entityDistance", o.entityDistanceScaling(), Math.min(0.75, o.entityDistanceScaling().get()));
            set("biomeBlend", o.biomeBlendRadius(), 0);
            set("blur", o.menuBackgroundBlurriness(), 0);
            set("clouds", o.cloudStatus(), CloudStatus.OFF);
            set("particles", o.particles(), ParticleStatus.DECREASED);
            set("leaves", o.cutoutLeaves(), false);
            set("vignette", o.vignette(), false);
            set("transparency", o.improvedTransparency(), false);
            set("smoothLight", o.ambientOcclusion(), false);
            set("shadows", o.entityShadows(), false);
            set("vsync", o.enableVsync(), false);
        } else {
            restore("renderDistance", o.renderDistance());
            restore("simulationDistance", o.simulationDistance());
            restore("entityDistance", o.entityDistanceScaling());
            restore("biomeBlend", o.biomeBlendRadius());
            restore("blur", o.menuBackgroundBlurriness());
            restore("clouds", o.cloudStatus());
            restore("particles", o.particles());
            restore("leaves", o.cutoutLeaves());
            restore("vignette", o.vignette());
            restore("transparency", o.improvedTransparency());
            restore("smoothLight", o.ambientOcclusion());
            restore("shadows", o.entityShadows());
            restore("vsync", o.enableVsync());
            c.videoBackup.clear();
        }
        c.save();
        o.save();
    }

    private static <T> void set(String name, OptionInstance<T> option, T light) {
        option.codec().encodeStart(JsonOps.INSTANCE, option.get()).result()
                .ifPresent(old -> PaivaPack.config().videoBackup.put(name, old));
        option.set(light);
    }

    private static <T> void restore(String name, OptionInstance<T> option) {
        JsonElement old = PaivaPack.config().videoBackup.get(name);
        if (old != null) option.codec().parse(JsonOps.INSTANCE, old).result().ifPresent(option::set);
    }
}
