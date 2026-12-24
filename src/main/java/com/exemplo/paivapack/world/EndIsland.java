package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.SmallText;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Zealots, Protector e Ender Nodes. */
final class EndIsland {
    private record Head(int x, int z, String pt, String en) { }

    private static final class Node {
        int portal;
        int witch;
        long at;
    }

    private static final List<Head> HEADS = List.of(new Head(-649, -219, "esquerda", "left"), new Head(-644, -269, "frente", "front"),
            new Head(-689, -273, "centro", "center"), new Head(-727, -284, "fundo", "back"),
            new Head(-639, -328, "direita, na frente", "right front"), new Head(-678, -332, "direita, no fundo", "right back"));
    private static final int NODE = 0x5FD0E6;
    private static final int EYE = 0xF5B3EC;
    private static final long NODE_LIFE = 4000;

    private static final Set<EnderMan> hit = new HashSet<>();
    private static final List<Entity> special = new ArrayList<>();
    private static final Map<BlockPos, Node> nodes = new HashMap<>();
    private static int session;
    private static int dragons;
    private static int stage;
    private static Head head;
    private static boolean unsaved;

    private EndIsland() { }

    static boolean here() { return SkyBlock.active() && SkyBlock.area().equals("The End"); }

    static int zealots() { return session; }

    static void register() {
        Config c = PaivaPack.config();
        Hud.add(new Panel("end", "The End", "The End", Stack.Side.LEFT, () -> c.endPanel, EndIsland::rows, () -> List.of(
                Row.of("Zealots", "312"), Row.of(t("Desde o último olho", "Since last eye"), "148"), Row.of("Protector", "3/5"))));
        SkyBlock.onLeave(() -> {
            hit.clear();
            special.clear();
            nodes.clear();
            stage = 0;
            head = null;
            if (unsaved) c.save();
            unsaved = false;
        });
        AttackEntityCallback.EVENT.register((player, level, hand, target, at) -> {
            if (c.endPanel && target instanceof EnderMan e && here() && zealot(e)) hit.add(e);
            return InteractionResult.PASS;
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay && here()) chat(c, Texts.plain(message).strip()); });
        SkyBlock.onRead(() -> {
            if (here() && c.endPanel) heads();
            long now = System.currentTimeMillis();
            nodes.values().removeIf(n -> now - n.at > NODE_LIFE);
        });
        Entities.watch(() -> c.endPanel && here(), () -> {
            special.clear();
            hit.removeIf(e -> {
                if (!e.isDeadOrDying()) return e.isRemoved();
                session++;
                c.zealots[0]++;
                c.zealots[1]++;
                return unsaved = true;
            });
        }, e -> {
            if (e instanceof EnderMan m && m.getCarriedBlock() != null && m.getCarriedBlock().is(Blocks.END_PORTAL_FRAME) && Entities.visible(m)) special.add(m);
        });
        Particles.listen(p -> { if (c.enderNodes && here()) node(p); });
        WorldDrawing.add(camera -> {
            if (!here()) return;
            if (c.endPanel) {
                for (Entity e : special) if (e.isAlive()) Draw.visible(Entities.box(e).inflate(0.05), EYE);
                if (head != null && stage == 5) Draw.place(new BlockPos(head.x, 5, head.z), Colors.DANGER, "Protector");
            }
            if (c.enderNodes) nodes.forEach((pos, n) -> {
                if (n.portal >= 5 && n.witch >= 5 && seen(camera, pos)) Draw.visible(new AABB(pos).inflate(0.01), NODE);
            });
        });
    }

    private static boolean zealot(EnderMan e) {
        return !e.level().getEntitiesOfClass(ArmorStand.class, e.getBoundingBox().inflate(1),
                s -> s.hasCustomName() && Texts.plain(s.getCustomName()).contains("Zealot")).isEmpty();
    }

    private static void chat(Config c, String text) {
        if (text.equals("A special Zealot has spawned nearby!")) {
            c.zealots[1] = 0;
            c.zealots[2]++;
            c.save();
            if (c.endPanel) Alerts.show(t("Zealot especial", "Special Zealot"), EYE);
        } else if (text.equals("You feel a tremor from beneath the earth!")) {
            stage = Math.min(5, stage + 1);
            heads();
        } else if (text.equals("The ground begins to shake as an End Stone Protector rises from below!")) {
            heads();
            stage = 5;
            if (c.endPanel) Alerts.show(t("Protector nascendo", "Protector rising") + (head == null ? "" : ": " + t(head.pt, head.en)), Colors.DANGER);
        } else if (text.matches("BEWARE - An (?:Endstone|End Stone) Protector has risen!")) {
            stage = 0;
            head = null;
        } else if (c.protectorSummary && SmallText.damage(text) != null) {
            SmallText.Damage damage = SmallText.damage(text);
            Offer.say("Protector: " + SkyTime.number(damage.amount()) + t(" de dano, posição ", " damage, position ") + damage.position(), Colors.MOON);
        } else if (c.protectorSummary && SmallText.zealots(text) >= 0) {
            Offer.say(t("Zealots que você matou: ", "Zealots you killed: ") + SmallText.zealots(text) + "/100", Colors.MOON);
        } else if (text.endsWith("DRAGON DOWN!")) {
            dragons++;
        }
    }

    /** A cabeça do Protector sobe um bloco por fase. */
    private static void heads() {
        var level = Minecraft.getInstance().level;
        for (Head h : HEADS) {
            if (!level.hasChunkAt(h.x, h.z)) continue;
            for (int i = 0; i < 5; i++) {
                var block = level.getBlockState(new BlockPos(h.x, 5 + i, h.z));
                if (!block.is(Blocks.PLAYER_HEAD) && !block.is(Blocks.PLAYER_WALL_HEAD)) continue;
                head = h;
                stage = Math.max(stage, i + 1);
                return;
            }
        }
    }

    /** As partículas saem um quarto de bloco para fora de cada face. */
    private static void node(ClientboundLevelParticlesPacket p) {
        var type = p.getParticle().getType();
        boolean portal = type == ParticleTypes.PORTAL;
        if (!portal && type != ParticleTypes.WITCH) return;
        BlockPos at = face(p.getX(), p.getY(), p.getZ());
        if (at == null) return;
        Node n = nodes.computeIfAbsent(at, k -> new Node());
        if (portal) n.portal++;
        else n.witch++;
        n.at = System.currentTimeMillis();
    }

    static BlockPos face(double x, double y, double z) {
        double[] rest = {y - Math.floor(y), x - Math.floor(x), z - Math.floor(z)};
        int[][] ways = {{0, 1, 0}, {1, 0, 0}, {0, 0, 1}};
        for (int i = 0; i < 3; i++) {
            int side = rest[i] == 0.25 ? -1 : rest[i] == 0.75 ? 1 : 0;
            if (side != 0) return BlockPos.containing(x + side * ways[i][0], y + side * ways[i][1], z + side * ways[i][2]);
        }
        return null;
    }

    private static boolean seen(Vec3 eye, BlockPos pos) {
        var hit = Minecraft.getInstance().level.clip(new ClipContext(eye, Vec3.atCenterOf(pos), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE,
                Minecraft.getInstance().player));
        return hit.getBlockPos().equals(pos);
    }

    private static List<Row> rows() {
        Config c = PaivaPack.config();
        if (!here()) return List.of();
        List<Row> rows = new ArrayList<>();
        if (session > 0) {
            rows.add(Row.of("Zealots", "" + session));
            rows.add(Row.of(t("Desde o último olho", "Since last eye"), "" + c.zealots[1]));
            if (c.zealots[2] > 0) rows.add(Row.of(t("Média por olho", "Average per eye"), "" + (c.zealots[0] - c.zealots[1]) / c.zealots[2]));
        }
        if (dragons > 0) rows.add(Row.of(t("Dragões", "Dragons"), "" + dragons));
        String soulflow = SkyBlock.tab().value("Soulflow");
        if (soulflow != null) rows.add(Row.of("Soulflow", soulflow));
        if (stage > 0) rows.add(Row.of("Protector", stage + "/5" + (head == null ? "" : "  " + t(head.pt, head.en)), stage >= 4 ? Colors.DANGER : Colors.WHITE));
        return rows;
    }
}
