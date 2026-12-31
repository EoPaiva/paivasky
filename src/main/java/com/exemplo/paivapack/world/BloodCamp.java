package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.BloodFlight;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.core.WatcherClock;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Countdown;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.hud.ScreenExtras;
import com.exemplo.paivapack.paint.Colors;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Na sala do sangue: onde bater e em quanto tempo, para cada mob que o Watcher joga, e a hora de matar a primeira leva. */
final class BloodCamp {
    /** Longe assim do Watcher só valem as cabeças conhecidas; colado nele, qualquer uma. */
    private static final double ROOM = 20;
    private static final double NEAR = 2.5;
    private static final int EVERY = 4;
    private static final int SOON = 10;
    /** Os últimos segundos até matar a primeira leva vão para o meio da tela. */
    private static final int LAST = 60;
    private static final int MAX_PING = 400;
    private static final int FLYING = 0xFFC08A;
    /** Começo do código da imagem da cabeça do Watcher. */
    private static final Set<String> WATCHER = Set.of("2739d7f4e66a", "4cec40008e1c", "51967db5e319", "5662b6fb4b8b", "9fd61e8055f6", "b37dd18b5983", "bf6e1e7ed365", "e5c1dc47a04c",
            "f5f0d78fe38d");
    /** E das que ele joga. */
    private static final Set<String> HEADS = Set.of("5a79860aca79", "4774871190c8", "f4624a9a8c69", "c919e5b8d56f", "a89f6303af85", "67237eddaebd",
            "ff184c19e725", "5cccd53f5191", "b5ba76e02cab", "aa23c8cde294", "9171f35b8f50", "7d12b2ade413", "96c3e31cfc66", "8421ba5b8e35", "ad22772f7690",
            "ad67f97d7f82", "fb3973a752b2", "12716ecbf5b8", "3260325171a7", "62d8fd3aa561", "56fc854bb84c", "7de7bbbdf22b", "c1007c5b7114", "3b48ec9c3e23",
            "49f7cec00afe", "69198f410a10", "fb156cee3707");

    private static final WatcherClock clock = new WatcherClock();
    private static final Map<ArmorStand, BloodFlight> flights = new HashMap<>();
    private static Zombie watcher;
    private static boolean told;
    private static int ticks;

    private BloodCamp() { }

    private static boolean on() { return PaivaPack.config().bloodCamp && SkyBlock.inDungeon() && !Dungeon.run().inBoss() && !clock.done(); }

    static void register() {
        Hud.add(new Panel("sangue", "Sala do sangue", "Blood room", Stack.Side.RIGHT, () -> PaivaPack.config().bloodCamp, BloodCamp::rows,
                () -> List.of(Row.of(t("Matar em", "Kill in"), "12.4s"))));
        SkyBlock.onLeave(() -> {
            flights.clear();
            clock.clear();
            watcher = null;
            told = false;
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay && SkyBlock.inDungeon()) clock.hear(Texts.plain(message).strip(), Dungeon.run().floor(), ServerClock.now());
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.level == null || mc.player == null || !on()) {
                flights.clear();
                watcher = null;
                return;
            }
            if (watcher != null && (watcher.isRemoved() || !watcher.isAlive())) watcher = null;
            if (watcher == null && ++ticks % EVERY == 0) watcher = find(mc);
            follow(mc, ServerClock.now());
            if (clock.sure() && !told && clock.left(ServerClock.now()) == 0) {
                told = true;
                Alerts.show(t("Mate os mobs!", "Kill the mobs!"), Colors.DANGER);
            }
        });
        Countdown.source(() -> {
            long left = on() && clock.sure() ? clock.left(ServerClock.now()) : 0;
            return left == 0 || left > LAST ? null : new Countdown.Beat(t("Mate os mobs em", "Kill the mobs in"), seconds(left), Colors.WHITE, (float) left / LAST);
        });
        WorldDrawing.add(camera -> draw());
    }

    /** Pela cabeça; se o Hypixel mudar a imagem, o primeiro zumbi com cabeça de jogador depois que ele falou. */
    private static Zombie find(Minecraft mc) {
        Zombie maybe = null;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof Zombie z) || z.isBaby() || !z.isAlive() || !z.getItemBySlot(EquipmentSlot.HEAD).is(Items.PLAYER_HEAD)) continue;
            if (is(z, WATCHER)) return z;
            if (maybe == null && clock.open() && !is(z, HEADS)) maybe = z;
        }
        return maybe;
    }

    private static boolean is(LivingEntity e, Set<String> skins) {
        String skin = Skins.of(e.getItemBySlot(EquipmentSlot.HEAD));
        return skin.length() > 12 && skins.contains(skin.substring(0, 12));
    }

    private static void follow(Minecraft mc, long now) {
        if (watcher != null) {
            for (ArmorStand s : mc.level.getEntitiesOfClass(ArmorStand.class, watcher.getBoundingBox().inflate(ROOM), s -> !flights.containsKey(s) && s.getItemBySlot(EquipmentSlot.HEAD).is(Items.PLAYER_HEAD))) {
                double reach = is(s, HEADS) ? ROOM : NEAR;
                if (s.distanceToSqr(watcher) > reach * reach) continue;
                Vec3 at = place(s);
                flights.put(s, new BloodFlight(at.x, at.y, at.z));
            }
        }
        if (flights.isEmpty()) return;
        flights.keySet().removeIf(s -> s.isRemoved() || !s.isAlive());
        flights.forEach((s, f) -> {
            Vec3 at = place(s);
            f.see(at.x, at.y, at.z, now, clock.first());
        });
    }

    /** O lugar que o servidor disse, e não o do desenho, que chega nele aos poucos. */
    private static Vec3 place(ArmorStand s) { return s.getPositionCodec().decode(0, 0, 0); }

    /** Para o golpe chegar na hora em que ele nasce, é preciso bater antes. */
    private static int ahead() { return Math.clamp(ScreenExtras.ping(), 0, MAX_PING) / 50; }

    /** Como tudo que é mob, só com o lugar à vista. */
    private static void draw() {
        if (flights.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        long now = ServerClock.now();
        int ahead = ahead();
        long least = Long.MAX_VALUE;
        Vec3 next = null;
        for (var e : flights.entrySet()) {
            BloodFlight f = e.getValue();
            if (f.to() == null || f.over(now)) continue;
            Vec3 at = new Vec3(f.to()[0], f.to()[1] + 2, f.to()[2]);
            if (mc.level.clip(new ClipContext(mc.player.getEyePosition(), at, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player)).getType() != HitResult.Type.MISS) continue;
            long left = f.left(now) - ahead;
            int color = left <= 0 ? Colors.READY : left <= SOON ? Colors.DANGER : FLYING;
            Draw.visible(Kind.BLOOD_MOB, new AABB(at, at).inflate(0.5), color);
            Draw.sight(Kind.BLOOD_LINE, e.getKey().position().add(0, 2, 0), at, color, 0.5F);
            Labels.note(at.add(0, 0.9, 0), left > 0 ? seconds(left) : t("bata", "hit"), color);
            if (left < least) {
                least = left;
                next = at;
            }
        }
        if (next != null) Labels.arrow(next, least <= 0 ? Colors.READY : FLYING, 1); // o próximo, se estiver fora da tela
    }

    private static String seconds(long ticks) { return String.format(Locale.ROOT, "%.1fs", ticks / 20.0); }

    private static List<Row> rows() {
        long left = on() ? clock.left(ServerClock.now()) : 0;
        if (left == 0) return List.of();
        // Antes da segunda fala é só a média do andar
        return List.of(Row.of(t("Matar em", "Kill in"), clock.sure() ? seconds(left) : t("cerca de ", "about ") + (left + 10) / 20 + "s"));
    }

    /** Para o teste: para onde vão as cabeças que estão no ar, e em quantos ticks. */
    static List<double[]> spots() {
        long now = ServerClock.now();
        return flights.values().stream().filter(f -> f.to() != null && !f.over(now)).map(f -> new double[] {f.to()[0], f.to()[1], f.to()[2], f.left(now)}).toList();
    }
}
