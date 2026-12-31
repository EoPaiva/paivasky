package com.exemplo.paivapack.performance;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.inventory.Figure;
import com.exemplo.paivapack.inventory.LeapMenu;
import com.exemplo.paivapack.world.Clutter;
import com.exemplo.paivapack.world.Forest;
import com.exemplo.paivapack.world.Glow;
import com.exemplo.paivapack.world.Hotspots;
import com.exemplo.paivapack.world.SafariView;
import com.exemplo.paivapack.world.MageBeam;
import com.exemplo.paivapack.world.PetTags;
import com.exemplo.paivapack.world.SkyBlock;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.TextureFilteringMethod;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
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
    /** Em blocos. */
    private static final double FADE = 4;
    private static final double PLAYER_RANGE = 24;
    private static final double SMALL_RANGE = 20;
    private static final double BLOCK_RANGE = 32;
    private static final double NAME_RANGE = 20;
    /** Ticks até um suporte novo receber tudo o que o servidor manda sobre ele. */
    private static final int SETTLED = 20;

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

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(Walls::tick);
        Background.register();
        Outside.register();
    }

    public static boolean hides(ParticleType<?> type) {
        Config c = PaivaPack.config();
        return c.noParticles || c.fewerParticles && DECORATION.contains(type);
    }

    /** A Jerry Rune espalha ovos de aldeão; o resto é pelo tipo. */
    public static boolean drops(ParticleOptions options) {
        return PaivaPack.config().hideJerryRune && options instanceof ItemParticleOption item && item.getItem().item().value() == net.minecraft.world.item.Items.VILLAGER_SPAWN_EGG
                || MageBeam.hides(options.getType()) || hides(options.getType());
    }

    /** As coordenadas são as da câmera. */
    public static boolean hides(Entity e, double x, double y, double z) {
        Config c = PaivaPack.config();
        if (c.hideHooks && e instanceof FishingHook hook) return hook.getPlayerOwner() != Minecraft.getInstance().player;
        if (c.petNames && PetTags.hides(e)) return true;
        if (LeapMenu.hides(e)) return true;
        if (Hotspots.hides(e) || Clutter.hides(e) || SafariView.hides(e, x, y, z)) return true;
        if (c.cleanTrees && Forest.flying(e)) return true;
        if (c.skipBehindWalls && Glow.of(e) == null && Walls.hide(e, x, y, z)) return true;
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

    /** Um jogador de verdade em cima de mim, que taparia a tela. */
    public static boolean fades(Entity e) {
        var me = Minecraft.getInstance().player;
        return PaivaPack.config().fadePlayers && me != null && e != me && e instanceof AbstractClientPlayer && e.getUUID().version() == 4
                && SkyBlock.active() && e.distanceToSqr(me) < FADE * FADE;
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

    /** Suportes de armadura parados são centenas em cada ilha. Sem nada para fazer, o jogo não precisa passar por eles 20 vezes por segundo. */
    public static boolean still(Entity e) {
        return PaivaPack.config().stillStands && e instanceof ArmorStand && !e.isInterpolating() && !e.isVehicle()
                && e.getX() == e.xo && e.getY() == e.yo && e.getZ() == e.zo && e.getYRot() == e.yRotO && e.getXRot() == e.xRotO
                && e.tickCount > SETTLED && e.getDeltaMovement().lengthSqr() < 1e-6;
    }

    /** Nomes de longe custam caro, letra por letra. Na dungeon eles são a vida dos mobs, e ficam. */
    public static boolean hidesName(double distance) {
        return PaivaPack.config().hideNames && distance > NAME_RANGE * NAME_RANGE && !SkyBlock.inDungeon();
    }

    /** Os outros jogadores, sem armadura nem enfeites. Os bonecos das nossas telas existem para mostrar a armadura. */
    public static boolean plain(Entity e) {
        return PaivaPack.config().plainPlayers && !(e instanceof Figure) && e != Minecraft.getInstance().player && e.getUUID().version() == 4;
    }

    /** Troca as opções de vídeo por valores leves; ao desligar, devolve as de antes. */
    public static void setVideo(boolean light, boolean least) {
        Config c = PaivaPack.config();
        if (c.lightVideo == light && c.minVideo == least) return;
        c.lightVideo = light;
        c.minVideo = least;
        Options o = Minecraft.getInstance().options;
        Map<String, OptionInstance<?>> all = new HashMap<>();
        all.put("renderDistance", o.renderDistance());
        all.put("simulationDistance", o.simulationDistance());
        all.put("entityDistance", o.entityDistanceScaling());
        all.put("biomeBlend", o.biomeBlendRadius());
        all.put("blur", o.menuBackgroundBlurriness());
        all.put("clouds", o.cloudStatus());
        all.put("particles", o.particles());
        all.put("leaves", o.cutoutLeaves());
        all.put("vignette", o.vignette());
        all.put("transparency", o.improvedTransparency());
        all.put("smoothLight", o.ambientOcclusion());
        all.put("shadows", o.entityShadows());
        all.put("vsync", o.enableVsync());
        all.put("filtering", o.textureFiltering());
        all.put("fade", o.chunkSectionFadeInTime());
        all.put("bob", o.bobView());
        all.put("screenEffects", o.screenEffectScale());
        all.put("fovEffects", o.fovEffectScale());
        all.put("tilt", o.damageTiltStrength());
        // Volta tudo ao que o jogador tinha e só então aplica o que está ligado, em qualquer ordem que ele clique
        all.forEach(Performance::restore);
        c.videoBackup.clear();
        if (light || least) {
            set("renderDistance", o.renderDistance(), Math.min(least ? 4 : 6, o.renderDistance().get()));
            set("simulationDistance", o.simulationDistance(), Math.min(5, o.simulationDistance().get()));
            set("entityDistance", o.entityDistanceScaling(), Math.min(least ? 0.5 : 0.75, o.entityDistanceScaling().get()));
            set("biomeBlend", o.biomeBlendRadius(), 0);
            set("blur", o.menuBackgroundBlurriness(), 0);
            set("clouds", o.cloudStatus(), CloudStatus.OFF);
            set("particles", o.particles(), least ? ParticleStatus.MINIMAL : ParticleStatus.DECREASED);
            set("leaves", o.cutoutLeaves(), false);
            set("vignette", o.vignette(), false);
            set("transparency", o.improvedTransparency(), false);
            set("smoothLight", o.ambientOcclusion(), false);
            set("shadows", o.entityShadows(), false);
            set("vsync", o.enableVsync(), false);
            set("filtering", o.textureFiltering(), TextureFilteringMethod.NONE);
            set("fade", o.chunkSectionFadeInTime(), 0.0);
        }
        if (least) {
            set("bob", o.bobView(), false);
            set("screenEffects", o.screenEffectScale(), 0.0);
            set("fovEffects", o.fovEffectScale(), 0.0);
            set("tilt", o.damageTiltStrength(), 0.0);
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
