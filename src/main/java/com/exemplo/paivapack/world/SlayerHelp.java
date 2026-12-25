package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.BossOwners;
import com.exemplo.paivapack.core.CombatText;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** O que o boss do jogador está fazendo, dito com um aviso ou uma marca. Só lê placas e blocos que já estão à vista. */
public final class SlayerHelp {
    private static final String NUKEKUBI = "eb07594e2df273921a77c101d0bfdfa1115abed5b9b2029eb496ceba9bdbb4b3";
    private static final long BEACON = 5000;
    private static final long LASER = 8000;
    private static final double SOON = 0.9;
    private static final int MINI = 0x5FD0E6;

    private static final List<ArmorStand> signs = new ArrayList<>();
    private static final List<Entity> minis = new ArrayList<>();
    private static final Set<Integer> told = new HashSet<>();
    private static final List<Entity> skulls = new ArrayList<>();
    private static final Map<BlockPos, Long> beacons = new HashMap<>();
    private static LivingEntity boss;
    private static String attunement;
    private static boolean carried;
    private static long thrownAt;
    private static long laserAt;
    private static boolean riding;
    private static double most;
    private static boolean pits;
    private static boolean soon;
    /** Quando o casulo abre e quando a Vengeance bate; zero se não há. Tempos do Athen (BSD-3). */
    private static long cocoonAt;
    private static long vengeanceAt;
    private static final long WAIT = 6000;
    private static final String CALL = "call slayer";
    /** Dá tempo de o Auto-Slayer do servidor começar a próxima. */
    private static final long BEFORE_CALL = 2000;
    private static long callAt;
    private static final Set<String> DAGGERS = Set.of("HEARTFIRE_DAGGER", "BURSTFIRE_DAGGER", "FIREDUST_DAGGER");
    /** Para um aviso não repetir a cada leitura. */
    private static final Map<String, Long> quiet = new HashMap<>();

    private SlayerHelp() { }

    static LivingEntity boss() { return boss != null && boss.isAlive() ? boss : null; }

    public static void register() {
        Config c = PaivaPack.config();
        SkyBlock.onLeave(SlayerHelp::clear);
        Hud.add(new Panel("slayertempos", "Tempos do slayer", "Slayer timers", Stack.Side.RIGHT, () -> c.slayerTimers, SlayerHelp::timers,
                () -> List.of(Row.of(t("Casulo", "Cocoon"), "4.2"), Row.of("Vengeance", "3.1", Colors.DANGER))));
        SkyBlock.onRead(() -> {
            double progress = CombatText.progress(SkyBlock.board());
            boolean close = progress >= SOON && progress < 1;
            if (c.slayerAlerts && close && !soon) Alerts.show(t("Boss chegando", "Boss coming"), Colors.WHITE);
            soon = close;
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay && SkyBlock.active()) chat(Texts.plain(message).strip()); });
        BlockChanges.listen(() -> c.slayerHelp && Activity.slayer.fighting() && SkyBlock.area().equals("The End"), (pos, state) -> {
            if (state.is(Blocks.BEACON)) beacons.put(pos, System.currentTimeMillis());
            else beacons.remove(pos);
        });
        Entities.watch(() -> (c.slayerHelp || c.slayerTimers) && Activity.slayer.fighting(), () -> {
            signs.clear();
            skulls.clear();
        }, e -> {
            if (!(e instanceof ArmorStand stand)) return;
            if (stand.hasCustomName()) signs.add(stand);
            if (skull(stand) && Entities.sight(stand)) skulls.add(stand);
        }, SlayerHelp::fight);
        Entities.watch(() -> c.minibosses && CombatText.quest(SkyBlock.board()) != null, minis::clear, e -> {
            if (!(e instanceof ArmorStand) || !e.hasCustomName()) return;
            String name = CombatText.miniboss(Texts.plain(e.getCustomName()));
            Entity mob = name == null ? null : StarredMobs.under(e);
            if (mob == null || !Entities.visible(mob)) return;
            minis.add(mob);
            if (told.add(mob.getId())) Alerts.show(name, MINI);
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> call());
        WorldDrawing.add(camera -> draw());
    }

    private static void clear() {
        signs.clear();
        minis.clear();
        told.clear();
        skulls.clear();
        beacons.clear();
        quiet.clear();
        callAt = 0;
        over();
    }

    private static void over() {
        boss = null;
        attunement = null;
        carried = riding = pits = false;
        most = 0;
        laserAt = thrownAt = cocoonAt = vengeanceAt = 0;
        beacons.clear();
    }

    private static void chat(String text) {
        Config c = PaivaPack.config();
        if (c.slayerTimers && text.equals("YOU COCOONED YOUR SLAYER BOSS")) {
            cocoonAt = System.currentTimeMillis() + WAIT;
            Alerts.show(t("Boss no casulo", "Boss cocooned"), Colors.READY);
        }
        switch (text) {
            case "NICE! SLAYER BOSS SLAIN!" -> {
                over();
                if (c.slayerAlerts) best(c);
                maddox(c, t("Próximo boss. ", "Next boss. "));
            }
            case "SLAYER QUEST FAILED!" -> {
                over();
                if (c.slayerAlerts) Alerts.show(t("Missão de slayer perdida", "Slayer quest failed"), Colors.DANGER);
                maddox(c, t("Começar de novo. ", "Start again. "));
            }
            case "SLAYER QUEST STARTED!" -> callAt = 0; // o Auto-Slayer começou outra sozinho
            default -> { }
        }
    }

    /** Liga sozinho se há um telefone no inventário; senão, oferece o botão. O telefone não funciona no Rift. */
    private static void maddox(Config c, String why) {
        if (SkyBlock.area().contains("Rift")) return;
        if (c.maddoxAuto && phone()) callAt = System.currentTimeMillis() + BEFORE_CALL;
        else if (c.maddox) Offer.line(why, t("[Ligar para o Maddox]", "[Call Maddox]"), CALL);
    }

    private static boolean phone() {
        for (ItemStack stack : Minecraft.getInstance().player.getInventory().getNonEquipmentItems()) {
            String id = SkyBlockItem.id(stack);
            if (id != null && id.startsWith("ABIPHONE")) return true;
        }
        return false;
    }

    /** Uma ligação por boss. A missão quem escolhe é o jogador, no menu que abre. */
    private static void call() {
        if (callAt == 0 || System.currentTimeMillis() < callAt) return;
        callAt = 0;
        if (SkyBlock.active() && PaivaPack.config().maddoxAuto) KeyCommands.send(CALL);
    }

    /** O painel já somou esta luta, porque ele ouve o chat antes. */
    private static void best(Config c) {
        String quest = CombatText.quest(SkyBlock.board());
        long time = Activity.slayer.last();
        if (quest == null || time <= 0) return;
        Long before = c.slayerBests.get(quest);
        if (before != null && before <= time) return;
        c.slayerBests.put(quest, time);
        c.save();
        if (before != null) Offer.say(t("Novo recorde: ", "New best: ") + quest + ", " + SkyTime.clock(time) + t(" (era ", " (was ") + SkyTime.clock(before) + ")", Colors.READY);
    }

    private static void fight() {
        Minecraft mc = Minecraft.getInstance();
        String me = mc.player.getGameProfile().name();
        boss = null;
        for (ArmorStand s : signs) {
            if (!me.equals(BossOwners.owner(Texts.plain(s.getCustomName())))) continue;
            if (StarredMobs.under(s) instanceof LivingEntity mob) boss = mob;
            break;
        }
        attunement = null;
        long now = System.currentTimeMillis();
        for (ArmorStand s : signs) {
            String text = Texts.plain(s.getCustomName());
            int pillar = CombatText.pillar(text);
            if (PaivaPack.config().slayerHelp && pillar >= 0 && pillar <= 5 && mc.player.distanceToSqr(s) < 22 * 22) tell("pilar" + pillar, t("Pilar em ", "Pillar in ") + pillar, Colors.DANGER, 1500);
            if (boss == null || s.distanceToSqr(boss) > 16) continue;
            if (PaivaPack.config().slayerTimers && now >= vengeanceAt && text.contains("ASHEN ♨7") && DAGGERS.contains(SkyBlockItem.id(mc.player.getMainHandItem()))) vengeanceAt = now + WAIT;
            if (!PaivaPack.config().slayerHelp) continue;
            if (attunement == null) attunement = CombatText.attunement(text);
            if (text.contains("TWINCLAWS")) tell("gelo", t("Gelo sagrado agora", "Holy Ice now"), 0x5FD0E6, 3000);
            if (text.contains("MANIA")) tell("mania", t("Mania: pise no verde", "Mania: stand on green"), Colors.DANGER, 4000);
            if (text.contains("҉")) tell("estaca", t("Estaca agora", "Stake now"), Colors.READY, 3000);
            var health = CombatText.health(text);
            if (health != null && health.name().equals("Inferno Demonlord")) {
                most = Math.max(most, health.now());
                String quest = CombatText.quest(SkyBlock.board());
                boolean strong = quest != null && (quest.endsWith("III") || quest.endsWith("IV"));
                if (!pits && strong && health.now() < most * 0.33) {
                    pits = true;
                    Alerts.show(t("Poços de fogo", "Fire pits"), Colors.DANGER);
                }
            }
        }
        beacons.values().removeIf(at -> now - at > BEACON);
        if (!PaivaPack.config().slayerHelp || !(boss instanceof EnderMan ender)) return;
        boolean holds = ender.getCarriedBlock() != null && ender.getCarriedBlock().is(Blocks.BEACON);
        if (carried && !holds) {
            thrownAt = now;
            Alerts.show(t("Beacon lançado", "Beacon thrown"), Colors.DANGER);
        }
        carried = holds;
        boolean sits = ender.getVehicle() != null;
        if (sits && !riding && now - laserAt > 10_000) laserAt = now;
        riding = sits;
    }

    private static void tell(String key, String text, int color, long rest) {
        long now = System.currentTimeMillis();
        if (now < quiet.getOrDefault(key, 0L)) return;
        quiet.put(key, now + rest);
        Alerts.show(text, color);
    }

    private static boolean skull(ArmorStand stand) {
        ItemStack head = stand.getItemBySlot(EquipmentSlot.HEAD);
        return head.is(Items.PLAYER_HEAD) && NUKEKUBI.equals(Skins.of(head));
    }

    private static void draw() {
        Config c = PaivaPack.config();
        if (c.minibosses) for (Entity e : minis) if (e.isAlive()) Draw.visible(Entities.box(e).inflate(0.05), MINI);
        if (!c.slayerHelp || !Activity.slayer.fighting()) return;
        long now = System.currentTimeMillis();
        beacons.forEach((pos, at) -> Draw.place(pos, Colors.DANGER, "Beacon " + seconds(BEACON - (now - at))));
        for (Entity e : skulls) if (e.isAlive()) Draw.visible(Entities.box(e).inflate(0.2), 0xFFD58A);
        LivingEntity mob = boss();
        if (mob == null || !Entities.visible(mob)) return;
        if (attunement != null) Draw.visible(Entities.box(mob).inflate(0.05), CombatText.color(attunement));
        if (riding && now - laserAt < LASER) {
            Labels.add(mob.position().add(0, mob.getBbHeight() + 0.8, 0), "Laser " + seconds(LASER - (now - laserAt)), 0x5FD0E6, false);
        }
    }

    private static List<Row> timers() {
        long now = System.currentTimeMillis();
        List<Row> rows = new ArrayList<>();
        if (cocoonAt > now) rows.add(Row.of(t("Casulo", "Cocoon"), seconds(cocoonAt - now)));
        if (vengeanceAt > now) rows.add(Row.of("Vengeance", seconds(vengeanceAt - now), vengeanceAt - now < 1000 ? Colors.DANGER : Colors.WHITE));
        return rows;
    }

    static String seconds(long millis) { return Math.max(0, millis) / 1000 + "." + Math.max(0, millis) % 1000 / 100; }
}
