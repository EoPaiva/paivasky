package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.PartyChat;
import com.exemplo.paivapack.core.BossOwners;
import com.exemplo.paivapack.core.CombatText;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.FirstHit;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Um feixe de beacon até o primeiro golpe em cima do boss de slayer do jogador, dos minibosses dele, dos bosses de quem está no grupo ou no /carry,
 * e do Special Zealot.
 * As paredes tapam o feixe, como tapam o de um beacon.
 */
final class BossBeam {
    private static final FirstHit first = new FirstHit();
    private static final Map<LivingEntity, Kind> bosses = new LinkedHashMap<>();
    private static final Set<String> friends = new HashSet<>();
    private static boolean met;

    private BossBeam() { }

    static void register() {
        Config c = PaivaPack.config();
        SkyBlock.onLeave(() -> {
            bosses.clear();
            first.clear();
        });
        AttackEntityCallback.EVENT.register((player, level, hand, target, at) -> {
            if (level.isClientSide() && target instanceof LivingEntity mob) {
                first.hit(mob.getId(), System.currentTimeMillis());
                bosses.remove(mob);
            }
            return InteractionResult.PASS;
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !SkyBlock.active()) return;
            String text = Texts.plain(message).strip();
            if (text.equals("NICE! SLAYER BOSS SLAIN!") || text.equals("SLAYER QUEST FAILED!")) first.over(me());
        });
        Entities.watch(() -> c.bossBeam || c.zealotBeam, () -> {
            bosses.clear();
            friends.clear();
            friends.addAll(PartyChat.names());
            met = false;
        }, e -> look(c, e), () -> {
            // Com /nick, a placa não tem o nome do jogador: vale o boss que a ajuda da luta reconheceu
            LivingEntity mine = met || !c.bossBeam || !Activity.slayer.fighting() || !SlayerHelp.owner().equals(me()) ? null : SlayerHelp.boss();
            if (mine != null) add(Kind.BOSS, me(), mine, true);
        });
        WorldDrawing.add(camera -> {
            for (var one : bosses.entrySet()) {
                LivingEntity b = one.getKey();
                if (b.isRemoved() || b.isDeadOrDying()) continue;
                AABB box = Entities.box(b);
                Draw.over(one.getValue(), new Vec3(box.getCenter().x, box.maxY + 0.1, box.getCenter().z), one.getValue().sample);
            }
        });
    }

    private static String me() { return Minecraft.getInstance().player.getGameProfile().name(); }

    private static void look(Config c, Entity e) {
        if (c.zealotBeam && e instanceof EnderMan m && m.getCarriedBlock() != null && m.getCarriedBlock().is(Blocks.END_PORTAL_FRAME) && EndIsland.here()) {
            add(Kind.ZEALOT, "#" + m.getId(), m, false);
            return;
        }
        if (!c.bossBeam || !(e instanceof ArmorStand) || !e.hasCustomName()) return;
        String text = Entities.name(e);
        String owner = BossOwners.owner(text);
        if (owner != null) {
            boolean mine = owner.equals(me());
            if (mine ? !Activity.slayer.fighting() : !friends.contains(owner) && !SlayerHelp.ally(owner)) return;
            if (!(StarredMobs.under(e) instanceof LivingEntity boss)) return;
            met |= mine;
            add(Kind.BOSS, owner, boss, mine);
        } else if (CombatText.miniboss(text) != null && StarredMobs.under(e) instanceof LivingEntity mini && KillShare.mine(mini.getId())) {
            add(Kind.BOSS, "#" + mini.getId(), mini, true);
        }
    }

    /** @param mine o próprio boss só apanha de quem o chamou: flecha e magia também contam como o primeiro golpe */
    private static void add(Kind kind, String owner, LivingEntity boss, boolean mine) {
        long now = System.currentTimeMillis();
        boolean waits = first.waits(owner, boss.getId(), now);
        if (waits && mine && boss.hurtTime > 0) first.hit(boss.getId(), now);
        else if (waits && !boss.isDeadOrDying()) bosses.put(boss, kind);
    }
}
