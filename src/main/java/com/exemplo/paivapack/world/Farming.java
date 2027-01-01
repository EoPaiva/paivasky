package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.FarmText;
import com.exemplo.paivapack.core.ItemNames;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.Rate;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.core.TabInfo;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.MenuNotes;
import com.exemplo.paivapack.inventory.Visitors;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;

/** Garden, celeiro e Trapper. */
final class Farming {
    private static final long QUEST_REST = 20_000;
    private static final long HINT_LIFE = 600_000;

    private static Rate crops = new Rate(20_000);
    private static ItemStack held = ItemStack.EMPTY;
    private static String crop;
    /** Continua valendo com outra coisa na mão, como o Sprayonator. */
    private static String lastCrop;
    private static long counted = -1;
    private static float[] look = new float[2];
    private static String pestRest = "";
    private static boolean fed = true;

    private static final List<Entity> animals = new ArrayList<>();
    private static FarmText.Animal animal;
    private static long trapperAt;
    private static BlockPos treasure;
    private static long treasureUntil;

    private Farming() { }

    /** A última planta colhida, como o jogo a chama; nulo se ainda não se colheu nada. */
    static String cropName() { return lastCrop == null ? null : ItemNames.of(lastCrop); }

    static boolean inGarden() { return SkyBlock.active() && SkyBlock.area().equals("Garden"); }

    static void register() {
        Config c = PaivaPack.config();
        Hud.add(new Panel("colheita", "Colheita", "Farming", Stack.Side.LEFT, () -> c.farmPanel, Farming::farmRows, () -> List.of(
                Row.big(t("por hora", "per hour"), "1.4M", Colors.WHITE), Row.of(t("Moedas por hora", "Coins per hour"), "8.2M"),
                Row.of(t("Direção", "Direction"), "-90.0  /  4.5"))));
        Pests.register(c);
        Hud.add(new Panel("garden", "Garden", "Garden", Stack.Side.LEFT, () -> c.gardenPanel, Farming::gardenRows, () -> List.of(
                Row.of(t("Visitantes", "Visitors"), "3"), Row.of(t("Pragas", "Pests"), "2", Colors.DANGER), Row.of("Composter", "4h 12m"))));
        Hud.add(new Panel("visitantes", "Pedidos", "Requests", Stack.Side.LEFT, () -> c.visitors, Visitors::rows, () -> List.of(
                Row.of("Enchanted Potato", "0/12"), Row.of("Compost", "1/1", Colors.READY))));
        Hud.add(new Panel("trapper", "Trapper", "Trapper", Stack.Side.LEFT, () -> c.trapper, Farming::trapperRows, () -> List.of(
                Row.of(t("Ameaçado", "Endangered"), "Desert Settlement"))));
        SkyBlock.onLeave(() -> {
            animals.clear();
            animal = null;
            treasure = null;
            pestRest = "";
            fed = true;
        });
        SkyBlock.onRead(() -> {
            if (c.farmPanel || c.sprays) harvest();
            if (c.gardenAlerts && inGarden()) garden();
            if (trapperAt > 0 && System.currentTimeMillis() > trapperAt) {
                trapperAt = 0;
                if (c.trapper) Alerts.show(t("Trapper pronto", "Trapper ready"), Colors.READY);
            }
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay && SkyBlock.active()) chat(c, Texts.plain(message)); });
        Entities.watch(() -> c.trapper && animal != null, animals::clear, e -> {
            if (!(e instanceof ArmorStand) || !e.hasCustomName() || !FarmText.tracked(Texts.plain(e.getCustomName()))) return;
            Entity mob = StarredMobs.under(e);
            if (mob != null && Entities.visible(mob)) animals.add(mob);
        });
        WorldDrawing.add(camera -> {
            if (c.trapper) for (Entity e : animals) if (e.isAlive()) Draw.visible(Kind.FARM, Entities.box(e).inflate(0.05), Colors.READY);
            if (c.barnHelp && treasure != null) {
                if (System.currentTimeMillis() > treasureUntil || treasure.distToCenterSqr(camera) < 9) treasure = null;
                else Draw.place(Kind.FARM, treasure, 0xFFD58A, t("tesouro", "treasure"));
            }
        });
    }

    // ---- colheita

    /** O próprio item conta o que já colheu. */
    private static void harvest() {
        var player = Minecraft.getInstance().player;
        look = new float[] {Mth.wrapDegrees(player.getYRot()), player.getXRot()};
        ItemStack now = player.getMainHandItem();
        if (now == held) return;
        held = now;
        String kind = FarmText.crop(SkyBlockItem.id(now));
        long count = SkyBlockItem.tag(now).getLongOr("farmed_cultivating", -1);
        if (kind == null || count < 0) {
            crop = null;
            return;
        }
        if (!kind.equals(crop) || count < counted) crops = new Rate(20_000);
        else if (count > counted) crops.add(count - counted, System.currentTimeMillis());
        crop = lastCrop = kind;
        counted = count;
    }

    private static List<Row> farmRows() {
        if (crop == null || !SkyBlock.active()) return List.of();
        long now = System.currentTimeMillis();
        List<Row> rows = new ArrayList<>();
        if (!crops.idle(now) && crops.time(now) > 5000) {
            double hour = crops.perHour(now);
            rows.add(Row.big(t("por hora", "per hour"), SkyTime.number(hour), Colors.WHITE));
            double coins = hour * MenuNotes.worth(crop);
            if (coins > 0) rows.add(Row.of(t("Moedas por hora", "Coins per hour"), SkyTime.number(coins)));
        }
        rows.add(Row.of("Cultivating", SkyTime.number(counted)));
        rows.add(Row.of(t("Direção", "Direction"), String.format(java.util.Locale.ROOT, "%.1f  /  %.1f", look[0], look[1])));
        return rows;
    }

    // ---- Garden

    private static List<Row> gardenRows() {
        if (!inGarden()) return List.of();
        TabInfo tab = SkyBlock.tab();
        List<Row> rows = new ArrayList<>();
        String visitors = tab.value("Visitors");
        if (visitors != null) rows.add(Row.of(t("Visitantes", "Visitors"), visitors.replaceAll("[()]", "")));
        String next = tab.value("Next Visitor");
        if (next != null) rows.add(Row.of(t("Próximo visitante", "Next visitor"), next));
        String alive = tab.value("Alive");
        if (alive != null && !alive.equals("0")) {
            String plots = tab.value("Plots");
            rows.add(Row.of(t("Pragas", "Pests"), alive + (plots == null ? "" : t("  lote ", "  plot ") + plots), Colors.DANGER));
        }
        String rest = tab.value("Cooldown");
        if (rest != null) rows.add(rest.startsWith("READY") ? Row.of(t("Próxima praga", "Next pest"), t("a qualquer hora", "any time"), Colors.READY)
                : Row.of(t("Próxima praga", "Next pest"), rest));
        Greenhouse.rows(PaivaPack.config(), rows, cropName());
        List<String> composter = tab.section("Composter");
        for (String line : composter) if (line.startsWith("Time Left: ")) {
            boolean stopped = line.endsWith("INACTIVE");
            rows.add(Row.of("Composter", stopped ? t("parado", "stopped") : line.substring(11), stopped ? Colors.DANGER : Colors.WHITE));
        }
        for (String line : tab.section("Jacob's Contest")) rows.add(Row.text(line.replaceAll("^[^\\p{L}\\d]+", "")));
        for (String line : tab.section("Crop Milestones")) rows.add(Row.text(line));
        return rows;
    }

    private static void garden() {
        String rest = SkyBlock.tab().value("Cooldown");
        if (rest != null) {
            if (rest.startsWith("READY") && !pestRest.isEmpty() && !pestRest.startsWith("READY")) Alerts.show(t("Pragas podem nascer", "Pests can spawn"), Colors.WHITE);
            pestRest = rest;
        }
        List<String> composter = SkyBlock.tab().section("Composter");
        if (composter.isEmpty()) return;
        boolean runs = !composter.contains("Time Left: INACTIVE");
        if (!runs && fed) Alerts.show(t("Composter parado", "Composter stopped"), Colors.DANGER);
        fed = runs;
    }

    // ---- mensagens

    private static void chat(Config c, String text) {
        if (c.gardenAlerts) {
            FarmText.Pests pests = FarmText.pests(text);
            if (pests != null) {
                Alerts.show(pests.count() == 1 ? t("Praga no lote ", "Pest in plot ") + pests.plot() : pests.count() + t(" pragas no lote ", " pests in plot ") + pests.plot(), Colors.DANGER);
                Offer.line(t("Lote ", "Plot ") + pests.plot() + ". ", t("[Ir até lá]", "[Go there]"), "plottp " + pests.warp());
            }
            String visitor = FarmText.visitor(text);
            if (visitor != null) Alerts.quiet(visitor + t(" chegou", " arrived"));
        }
        if (c.trapper) {
            FarmText.Animal found = FarmText.animal(text);
            if (found != null) {
                animal = found;
                trapperAt = System.currentTimeMillis() + QUEST_REST;
            }
            if (text.strip().startsWith("Return to the Trapper soon") || text.strip().startsWith("You ran out of time and the animal")) {
                if (text.contains("Return")) Alerts.show(t("Animal abatido", "Animal hunted"), Colors.READY);
                animal = null;
                animals.clear();
            }
        }
        if (!c.barnHelp) return;
        int[] at = FarmText.treasure(text);
        if (at != null) {
            treasure = new BlockPos(at[0], at[1], at[2]);
            treasureUntil = System.currentTimeMillis() + HINT_LIFE;
            Alerts.quiet(t("Tesouro marcado", "Treasure marked"));
        }
        String food = FarmText.food(text);
        if (food != null) Offer.say(t("Ele quer: ", "He wants: ") + food, Colors.MOON);
    }

    private static List<Row> trapperRows() {
        if (animal == null) return List.of();
        List<Row> rows = new ArrayList<>(List.of(Row.of(FarmText.kind(animal.kind()), animal.place())));
        for (String line : SkyBlock.board()) if (line.strip().startsWith("Time Left: ")) rows.add(Row.of(t("Tempo", "Time"), line.strip().substring(11)));
        return rows;
    }
}
