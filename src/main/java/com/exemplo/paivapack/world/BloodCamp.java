package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.BloodSpawn;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Na sala do sangue: onde e em quanto tempo nasce cada mob que o Watcher joga, e a hora de matar a primeira leva. */
final class BloodCamp {
    private static final class Fall {
        final Vec3 from;
        final boolean first;
        long started = -1;
        Vec3 to;

        Fall(Vec3 from, boolean first) {
            this.from = from;
            this.first = first;
        }
    }

    private static final String SECOND_WAVE = "[BOSS] The Watcher: Let's see how you can handle this.";
    private static final double NEAR = 2.5;
    private static final double ROOM = 20;
    private static final double MOVED = 0.05;
    private static final int SOON = 10;
    private static final int GONE = -10;
    private static final int FLYING = 0xFFC08A;
    /** Começo do código da imagem das cabeças que o Watcher joga. */
    private static final Set<String> HEADS = Set.of("5a79860aca79", "4774871190c8", "f4624a9a8c69", "c919e5b8d56f", "a89f6303af85", "67237eddaebd",
            "ff184c19e725", "5cccd53f5191", "b5ba76e02cab", "aa23c8cde294", "9171f35b8f50", "7d12b2ade413", "96c3e31cfc66", "8421ba5b8e35", "ad22772f7690",
            "ad67f97d7f82", "fb3973a752b2", "12716ecbf5b8", "3260325171a7", "62d8fd3aa561", "56fc854bb84c", "7de7bbbdf22b", "c1007c5b7114");
    private static final Map<Entity, Fall> falls = new HashMap<>();
    private static boolean first = true;
    private static long moveAt;
    private static boolean open;

    private BloodCamp() { }

    private static boolean on() { return PaivaPack.config().bloodCamp && SkyBlock.inDungeon(); }

    static void register() {
        Hud.add(new Panel("sangue", "Sala do sangue", "Blood room", Stack.Side.RIGHT, () -> PaivaPack.config().bloodCamp, BloodCamp::rows,
                () -> List.of(Row.of(t("Matar em", "Kill in"), "12.4s"))));
        SkyBlock.onLeave(() -> {
            falls.clear();
            first = true;
            open = false;
            moveAt = 0;
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay && Texts.plain(message).strip().equals(SECOND_WAVE)) first = false;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!on() || mc.level == null) return;
            boolean now = Dungeon.run.phase().equals("watcher");
            if (!now) {
                if (open) falls.clear();
                open = false;
                moveAt = 0;
                return;
            }
            long tick = mc.level.getGameTime();
            if (!open) {
                open = first = true;
                moveAt = tick + BloodSpawn.move(Dungeon.run.floor());
            }
            if (moveAt > 0 && tick >= moveAt) {
                moveAt = 0;
                Alerts.show(t("Mate os mobs!", "Kill the mobs!"), Colors.DANGER);
            }
            follow(mc, tick);
        });
        WorldDrawing.add(camera -> {
            if (falls.isEmpty() || !on()) return;
            falls.forEach(BloodCamp::draw);
        });
    }

    private static void follow(Minecraft mc, long tick) {
        List<Entity> watchers = new ArrayList<>();
        List<ArmorStand> heads = new ArrayList<>();
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Zombie z && !z.isBaby() && z.getItemBySlot(EquipmentSlot.HEAD).is(Items.PLAYER_HEAD)) watchers.add(z);
            else if (e instanceof ArmorStand s && !falls.containsKey(s) && s.getItemBySlot(EquipmentSlot.HEAD).is(Items.PLAYER_HEAD)) heads.add(s);
        }
        for (ArmorStand s : heads) {
            double reach = known(s.getItemBySlot(EquipmentSlot.HEAD)) ? ROOM : NEAR;
            for (Entity w : watchers) {
                if (w.distanceToSqr(s) > reach * reach) continue;
                falls.put(s, new Fall(s.position(), first));
                break;
            }
        }
        falls.entrySet().removeIf(e -> !e.getKey().isAlive() || e.getValue().started >= 0 && BloodSpawn.left(e.getValue().started, tick, e.getValue().first) < GONE);
        falls.forEach((stand, f) -> {
            Vec3 way = stand.position().subtract(f.from);
            if (way.horizontalDistanceSqr() < MOVED * MOVED) return;
            if (f.started < 0) f.started = tick;
            // Quanto mais ela anda, mais certa fica a direção
            f.to = f.from.add(way.normalize().scale(BloodSpawn.reach(f.first)));
        });
    }

    private static boolean known(ItemStack head) {
        String skin = Skins.of(head);
        return skin.length() > 12 && HEADS.contains(skin.substring(0, 12));
    }

    /** Como tudo que é mob, só com o lugar à vista. */
    private static void draw(Entity stand, Fall f) {
        if (f.to == null) return;
        Minecraft mc = Minecraft.getInstance();
        Vec3 at = f.to.add(0, 2, 0);
        Vec3 eye = mc.player.getEyePosition();
        if (mc.level.clip(new ClipContext(eye, at, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player)).getType() != HitResult.Type.MISS) return;
        long left = BloodSpawn.left(f.started, mc.level.getGameTime(), f.first);
        int color = left <= SOON ? Colors.DANGER : FLYING;
        Draw.visible(new AABB(at, at).inflate(0.5), color);
        Labels.note(at.add(0, 0.9, 0), left > 0 ? seconds(left) : t("agora", "now"), color);
    }

    private static String seconds(long ticks) { return String.format(Locale.ROOT, "%.1fs", ticks / 20.0); }

    private static List<Row> rows() {
        Minecraft mc = Minecraft.getInstance();
        if (moveAt == 0 || !on() || mc.level == null) return List.of();
        return List.of(Row.of(t("Matar em", "Kill in"), seconds(Math.max(0, moveAt - mc.level.getGameTime()))));
    }
}
