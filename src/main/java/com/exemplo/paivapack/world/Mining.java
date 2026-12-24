package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Commissions;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.MetalDetector;
import com.exemplo.paivapack.core.MiningText;
import com.exemplo.paivapack.core.PlayerPages;
import com.exemplo.paivapack.core.Rate;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.core.TabInfo;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

/** Dwarven Mines, Glacite e Crystal Hollows. */
public final class Mining {
    private static final int COLD_LIMIT = 70;
    private static final int HEAT_LIMIT = 85;
    private static final Map<String, String> CORPSES = Map.of("LAPIS_ARMOR_HELMET", "Lapis", "ARMOR_OF_YOG_HELMET", "Umber",
            "MINERAL_HELMET", "Tungsten", "VANGUARD_HELMET", "Vanguard");

    private static final Map<String, Rate> earned = new LinkedHashMap<>();
    private static final MetalDetector detector = new MetalDetector();
    /** Corpos que o jogador já viu; eles não saem do lugar. */
    private static final Map<BlockPos, String> corpses = new LinkedHashMap<>();
    private static Set<String> cooking = new HashSet<>();
    private static BlockPos puzzle;
    private static Vec3 lastPosition = Vec3.ZERO;
    private static double lastDistance;
    private static boolean freezing;

    private Mining() { }

    public static List<int[]> treasures() { return detector.possible(); }

    public static BlockPos puzzle() { return puzzle; }

    public static void register() {
        Config c = PaivaPack.config();
        Hud.add(new Panel("comissoes", "Comissões", "Commissions", Stack.Side.LEFT, () -> c.commissions, Mining::commissionRows, () -> List.of(
                Row.bar("Mithril Miner", "36%", Colors.WHITE, 0.36), Row.bar("Goblin Slayer", t("pronta", "done"), Colors.READY, 1))));
        Hud.add(new Panel("po", "Pó", "Powder", Stack.Side.LEFT, () -> c.powder, Mining::powderRows, () -> List.of(
                Row.of("Mithril", "1.2M"), Row.of("Gemstone", "834.1k"), Row.of(t("Gemstone por hora", "Gemstone per hour"), "+96k"))));
        Hud.add(new Panel("forja", "Forja", "Forge", Stack.Side.LEFT, () -> c.forge, Mining::forgeRows, () -> List.of(
                Row.of("Refined Diamond", t("pronto", "ready"), Colors.READY), Row.of("Drill Motor", "3h 5m"))));
        Hud.add(new Panel("mineshaft", "Mineshaft", "Mineshaft", Stack.Side.LEFT, () -> c.mineshaft, Mining::mineshaftRows, () -> List.of(
                Row.bar(t("Frio", "Cold"), "42", Colors.WHITE, 0.42), Row.of("Lapis", t("falta", "left")),
                Row.of("Umber", t("saqueado", "looted"), Colors.READY))));
        HollowsMap.register();

        SkyBlock.onLeave(() -> {
            detector.leave();
            corpses.clear();
            cooking = new HashSet<>();
            puzzle = null;
        });
        SkyBlock.onRead(Mining::read);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!SkyBlock.active()) return;
            if (overlay) measure(Texts.plain(message));
            else chat(Texts.plain(message));
        });
        Entities.watch(() -> c.metalDetector && !detector.ready() && inHollows() || c.mineshaft && inMineshaft(), () -> { }, Mining::look);
        WorldDrawing.add(Mining::draw);
    }

    static boolean inHollows() { return SkyBlock.area().equals("Crystal Hollows"); }

    private static boolean inMineshaft() { return SkyBlock.area().equals("Mineshaft"); }

    // ---- painéis

    private static List<Row> commissionRows() {
        List<Row> rows = new ArrayList<>();
        for (TabInfo.Commission c : SkyBlock.tab().commissions()) {
            rows.add(Row.bar(c.name(), c.done() ? t("pronta", "done") : Math.round(c.progress() * 100) + "%", c.done() ? Colors.READY : Colors.WHITE, c.progress()));
        }
        return rows;
    }

    private static List<Row> powderRows() {
        List<Row> rows = new ArrayList<>();
        SkyBlock.tab().powder().forEach((name, amount) -> {
            if (amount > 0) rows.add(Row.of(name, SkyTime.number(amount)));
        });
        long now = System.currentTimeMillis();
        earned.forEach((name, rate) -> {
            if (!rate.idle(now) && rate.time(now) > 60_000) {
                rows.add(Row.of(name + t(" por hora", " per hour"), "+" + SkyTime.number(rate.perHour(now))));
            }
        });
        return rows;
    }

    private static List<Row> forgeRows() {
        return SkyBlock.tab().forges().stream()
                .map(f -> f.left().isEmpty() ? Row.of(f.item(), t("pronto", "ready"), Colors.READY) : Row.of(f.item(), f.left())).toList();
    }

    private static List<Row> mineshaftRows() {
        List<Row> rows = new ArrayList<>();
        int cold = MiningText.cold(SkyBlock.board());
        int heat = MiningText.heat(SkyBlock.board());
        if (cold > 0) rows.add(Row.bar(t("Frio", "Cold"), "" + cold, cold >= COLD_LIMIT ? Colors.DANGER : Colors.WHITE, cold / 100.0));
        if (heat > 0) rows.add(Row.bar(t("Calor", "Heat"), "" + heat, heat >= HEAT_LIMIT ? Colors.DANGER : Colors.WHITE, heat / 100.0));
        SkyBlock.tab().corpses().forEach((name, looted) ->
                rows.add(Row.of(name, looted ? t("saqueado", "looted") : t("falta", "left"), looted ? Colors.READY : Colors.WHITE)));
        return rows;
    }

    // ---- leitura

    private static void read() {
        Config c = PaivaPack.config();
        if (c.forge) {
            Set<String> now = new HashSet<>();
            for (TabInfo.Forge f : SkyBlock.tab().forges()) {
                if (!f.left().isEmpty()) now.add(f.item());
                else if (cooking.contains(f.item())) Alerts.show(t("Forja pronta: ", "Forge ready: ") + f.item(), Colors.READY);
            }
            cooking = now;
        }
        if (c.miningAlerts) {
            boolean danger = MiningText.cold(SkyBlock.board()) >= COLD_LIMIT || MiningText.heat(SkyBlock.board()) >= HEAT_LIMIT;
            if (danger && !freezing) Alerts.show(MiningText.cold(SkyBlock.board()) >= COLD_LIMIT ? t("Muito frio!", "Too cold!") : t("Muito calor!", "Too hot!"), Colors.DANGER);
            freezing = danger;
        }
        if (puzzle != null && Minecraft.getInstance().level.getBlockState(puzzle).isAir()) puzzle = null;
    }

    private static void chat(String text) {
        Config c = PaivaPack.config();
        Map.Entry<String, Integer> powder = MiningText.powder(text);
        if (powder != null) {
            earned.computeIfAbsent(powder.getKey(), k -> new Rate(180_000)).add(powder.getValue(), System.currentTimeMillis());
            return;
        }
        if (c.miningAlerts) {
            String alert = MiningText.alert(text);
            if (alert != null) Alerts.show(alert, Colors.WHITE);
        }
        // Os outros bônus do dia não valem um aviso
        if (c.mallGoblin && MiningText.goblins(text)) Alerts.big(t("10x Goblin no Sky Mall!", "10x Goblin on Sky Mall!"), PlayerPages.GOLD);
        if (c.mineSolvers) {
            String answer = MiningText.fetchur(text);
            if (answer != null) {
                Minecraft mc = Minecraft.getInstance();
                // A pergunta ainda não foi escrita no chat; a resposta vem depois dela
                mc.schedule(() -> mc.gui.hud.getChat().addClientSystemMessage(
                        Component.literal(t("Fetchur quer: ", "Fetchur wants: ") + answer).withColor(Colors.MOON)));
            }
            int[] at = MiningText.puzzler(text);
            if (at != null) puzzle = new BlockPos(at[0], at[1], at[2]);
        }
        if (inHollows() && text.strip().startsWith("You found")) detector.found();
        if (text.contains("CORPSE LOOT!")) {
            Vec3 me = Minecraft.getInstance().player.position();
            corpses.keySet().removeIf(p -> p.distToCenterSqr(me) < 36);
        }
    }

    /** A distância muda enquanto se anda; só vale quando duas leituras seguidas são iguais. */
    private static void measure(String bar) {
        double distance = MetalDetector.distance(bar);
        if (distance < 0 || !PaivaPack.config().metalDetector || !inHollows()) return;
        Vec3 at = Minecraft.getInstance().player.position();
        if (distance == lastDistance && at.equals(lastPosition)) detector.measure(distance, at.x, at.y, at.z);
        lastDistance = distance;
        lastPosition = at;
    }

    private static void look(Entity e) {
        if (!(e instanceof ArmorStand stand)) return;
        if (inHollows()) {
            if (e.hasCustomName()) detector.keeper(Texts.plain(e.getCustomName()), e.getBlockX(), e.getBlockY(), e.getBlockZ());
            return;
        }
        String name = CORPSES.get(SkyBlockItem.id(stand.getItemBySlot(EquipmentSlot.HEAD)));
        if (name != null && !Boolean.TRUE.equals(SkyBlock.tab().corpses().get(name)) && Entities.visible(e)) {
            corpses.put(e.blockPosition().above(), name);
        }
    }

    private static void draw(Vec3 camera) {
        Config c = PaivaPack.config();
        if (c.metalDetector) {
            List<int[]> places = detector.possible();
            if (places.size() <= 8) for (int[] p : places) {
                Draw.place(new BlockPos(p[0], p[1], p[2]), places.size() == 1 ? Colors.READY : Colors.MOON,
                        places.size() == 1 ? t("tesouro", "treasure") : t("talvez aqui", "maybe here"));
            }
        }
        if (c.mineSolvers && puzzle != null) Draw.place(puzzle, Colors.READY, t("minere este", "mine this one"));
        if (c.mineshaft) corpses.forEach((pos, name) -> Draw.place(pos, Colors.MOON, name));
        if (!c.commissionPlaces || !SkyBlock.area().equals("Dwarven Mines")) return;
        boolean done = false;
        for (TabInfo.Commission commission : SkyBlock.tab().commissions()) {
            done |= commission.done();
            int[] at = commission.done() ? null : Commissions.place(commission.name());
            if (at != null) Draw.place(new BlockPos(at[0], at[1], at[2]), Colors.MOON, commission.name());
        }
        if (done) {
            int[] at = Commissions.emissary(camera.x, camera.y, camera.z);
            Draw.place(new BlockPos(at[0], at[1], at[2]), Colors.READY, t("entregar comissão", "hand in commission"));
        }
    }
}
