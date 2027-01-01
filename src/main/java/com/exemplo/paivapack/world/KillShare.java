package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.PartyChat;
import com.exemplo.paivapack.core.BossOwners;
import com.exemplo.paivapack.core.CombatText;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.SlayerKills;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;

/** Quando um miniboss de slayer do jogador nasce ou morre, e quando o boss dele morre, manda o lugar ao grupo. O boss que nasce é do SlayerBoss.
 * Os do jogador também ficam marcados na tela dele. */
public final class KillShare {
    private record Mini(String name, LivingEntity mob) { }

    /** Duas mensagens juntas não saem na mesma hora: o servidor recusa mensagens coladas. */
    private static final int GAP = 20;
    private static final int MOST = 4;
    /** Chaves das marcas que não são de um mob: o boss e a última morte. */
    private static final int BOSS = -1;
    private static final int DEATH = -2;
    /** Mais longe que isso, o mob pode ter só saído do alcance. */
    private static final double SURE = 30;
    private static final SlayerKills kills = new SlayerKills();
    private static final Map<Integer, Mini> alive = new HashMap<>();
    private static final Deque<String> waiting = new ArrayDeque<>();
    private static BlockPos boss;
    /** Morreu, mas o placar e a placa dele ainda estão lá. */
    private static boolean slain;
    private static int rest;

    private KillShare() { }

    static void register() {
        Config c = PaivaPack.config();
        SkyBlock.onLeave(KillShare::clear);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay && SkyBlock.active()) chat(c, Texts.plain(message).strip());
        });
        AttackEntityCallback.EVENT.register((player, level, hand, target, at) -> {
            if (level.isClientSide()) kills.hit(target.getId());
            return InteractionResult.PASS;
        });
        Entities.watch(() -> (c.bossKillShare || c.miniKillShare || c.miniBornShare || c.slayerMarks) && (Activity.slayer.fighting() || CombatText.quest(SkyBlock.board()) != null),
                () -> {
                    if (Activity.slayer.fighting()) return;
                    boss = null;
                    slain = false;
                }, e -> look(c, e), () -> fallen(c));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (rest > 0) rest--;
            else if (!waiting.isEmpty()) {
                PartyChat.tell(waiting.poll());
                rest = GAP;
            }
        });
    }

    /** Se este miniboss é do jogador. */
    static boolean mine(int id) { return kills.mine(id); }

    private static void clear() {
        kills.reset();
        alive.clear();
        waiting.clear();
        Waypoints.forgetOwn();
        boss = null;
        slain = false;
    }

    private static void chat(Config c, String text) {
        String name = SlayerKills.spawned(text);
        if (name != null) kills.announced(name, System.currentTimeMillis());
        else if (text.equals("SLAYER QUEST FAILED!")) {
            boss = null;
            Waypoints.drop(BOSS);
        } else if (text.equals("NICE! SLAYER BOSS SLAIN!")) {
            String quest = CombatText.quest(SkyBlock.board());
            // Sem ter visto a placa do boss, vale onde o jogador está
            BlockPos at = boss == null ? Minecraft.getInstance().player.blockPosition() : boss;
            String mob = quest == null ? Waypoints.BOSS : quest;
            if (c.bossKillShare) send(mob, at);
            Waypoints.drop(BOSS);
            if (c.slayerMarks) Waypoints.own(DEATH, false, SlayerKills.fallen(mob), at);
            boss = null;
            slain = true;
        }
    }

    private static void look(Config c, Entity e) {
        if (!(e instanceof ArmorStand) || !e.hasCustomName()) return;
        String text = Texts.plain(e.getCustomName());
        Minecraft mc = Minecraft.getInstance();
        if (mc.player.getGameProfile().name().equals(BossOwners.owner(text))) {
            if (slain || !Activity.slayer.fighting()) return;
            Entity mob = StarredMobs.under(e);
            boolean first = boss == null;
            boss = (mob == null ? e : mob).blockPosition();
            if (!c.slayerMarks) return;
            if (first || Entities.sight(e)) Waypoints.own(BOSS, true, t("Seu boss", "Your boss"), boss);
            else Waypoints.keep(BOSS);
            return;
        }
        String name = CombatText.miniboss(text);
        if (name == null || !(StarredMobs.under(e) instanceof LivingEntity mob)) return;
        kills.seen(mob.getId(), name, mc.player.distanceTo(mob), System.currentTimeMillis());
        alive.putIfAbsent(mob.getId(), new Mini(name, mob));
    }

    /** Olha o próprio mob, e não a placa: ela some antes de ele cair. */
    private static void fallen(Config c) {
        alive.values().removeIf(m -> {
            int id = m.mob.getId();
            BlockPos at = m.mob.blockPosition();
            if (m.mob.isDeadOrDying()) {
                Waypoints.drop(id);
                if (kills.fell(id)) {
                    if (c.miniKillShare) send(m.name, at);
                    if (c.slayerMarks) Waypoints.own(DEATH, false, SlayerKills.fallen(m.name), at);
                }
                return m.mob.isRemoved(); // enquanto cai, continua na lista para não entrar de novo
            }
            if (m.mob.isRemoved()) {
                if (m.mob.distanceTo(Minecraft.getInstance().player) < SURE) Waypoints.drop(id);
                return true;
            }
            boolean born = kills.born(id);
            if (born && c.miniBornShare) say(SlayerKills.spot(m.name, at.getX(), at.getY(), at.getZ()));
            if (!c.slayerMarks || !kills.mine(id)) return false;
            if (born || Entities.visible(m.mob)) Waypoints.own(id, true, m.name, at);
            else Waypoints.keep(id);
            return false;
        });
    }

    private static void send(String name, BlockPos at) {
        say(SlayerKills.message(name, at.getX(), at.getY(), at.getZ()));
    }

    private static void say(String text) { if (waiting.size() < MOST) waiting.add(text); }
}
