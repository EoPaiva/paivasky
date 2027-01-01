package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Festival;
import com.exemplo.paivapack.core.FishingNotice;
import com.exemplo.paivapack.core.SeaCreatures;
import com.exemplo.paivapack.core.SeaRecords;
import com.exemplo.paivapack.core.SkillLog;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.core.Weather;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;

/** O que uma pescaria longa pede: XP até o nível, a espera de cada rara da ilha, o festival, o clima e o que o jogo só avisa uma vez. */
public final class FishingWatch {
    private static final Set<String> DEEP = Set.of("Moonglade Marsh", "Torrhus Canyon");
    private static final double AIR = 0.15;
    private static final double REACH = 10;
    /** A chave do caderno que lembra que as iscas da Bait Sack estão desligadas. */
    private static final String OFF = "bait.off";

    private static final Weather weather = new Weather();
    private static final Festival festival = new Festival();
    private static final Set<Integer> seen = new HashSet<>();
    private static List<Weather.State> sky = List.of();
    private static SeaCreatures creatures;
    private static boolean breathless;
    private static boolean toldBait;
    /** Quando o Puddle Jumper termina os pulos, ou zero. */
    private static long puddle;

    private FishingWatch() { }

    static void register(SeaCreatures all) {
        creatures = all;
        Config c = PaivaPack.config();
        Hud.add(new Panel("xppesca", "XP da pesca", "Fishing XP", Stack.Side.LEFT, () -> c.fishingXp, FishingWatch::pace, () -> List.of(
                Row.big("Fishing 43", "1.2M/h", Colors.WHITE), Row.bar(t("Até o ", "To ") + 44, "62%", Colors.READY, 0.62), Row.of(t("Próximo nível", "Next level"), "49:24"),
                Row.of(t("Faltam", "Left"), "988k"), Row.of(t("Nível ", "Level ") + 50, "17h 20m"), Row.of(t("Ganho", "Gained"), "+812k"), Row.of(t("Vezes até o nível", "Times to the level"), "810"))));
        Hud.add(new Panel("rarasilha", "Raras desta ilha", "Rares of this island", Stack.Side.RIGHT, () -> c.islandRares, FishingWatch::rares, () -> List.of(
                Row.of("Thunder", t("212 · média 198", "212 · average 198"), Colors.MYTHIC), Row.of("Lord Jawbus", "61", Colors.MYTHIC))));
        Hud.add(new Panel("festival", "Fishing Festival", "Fishing Festival", Stack.Side.RIGHT, () -> c.festival, FishingWatch::sharks, () -> List.of(
                Row.big(t("tubarões", "sharks"), "42", Colors.WHITE), Row.of(t("Acaba em", "Ends in"), "18:20"), Row.of("Great White Shark", "3"), Row.of(t("Recorde", "Best"), "51"))));
        SkyBlock.onLeave(() -> {
            weather.clear();
            sky = List.of();
            seen.clear();
            toldBait = breathless = false;
            puddle = 0;
        });
        SkyBlock.onRead(FishingWatch::look);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay && SkyBlock.active()) heard(Texts.plain(message).strip());
        });
        Entities.watch(() -> c.nessieWay && SkyBlock.area().equals("Moonglade Marsh"), () -> { }, e -> {
            if (!(e instanceof ArmorStand) || seen.contains(e.getId()) || !Entities.name(e).contains("Nessie")) return;
            String way = FishingNotice.nessie(e.getX(), e.getY(), e.getZ());
            if (way != null && seen.add(e.getId())) Alerts.show(t("Nessie foi para: ", "Nessie went to: ") + way, Colors.MYTHIC);
        });
        Entities.watch(() -> c.wormFish && Texts.plain(Minecraft.getInstance().player.getMainHandItem().getHoverName()).contains("Dirt Rod"), () -> { }, e -> {
            if (!(e instanceof ItemEntity item) || seen.contains(e.getId()) || !Texts.plain(item.getItem().getHoverName()).equals("Worm the Fish")) return;
            if (item.closerThan(Minecraft.getInstance().player, REACH) && seen.add(e.getId())) Alerts.show(t("Pegue o Worm the Fish", "Pick up Worm the Fish"), Colors.READY);
        });
    }

    static List<Weather.State> sky() { return sky; }

    /** Uma criatura fisgada por este jogador. @return há quanto ela não vinha, ou vazio se não é rara */
    static String caught(SeaCreatures.Creature c, int amount, long now) {
        SeaRecords.Since since = SeaRecords.caught(Notes.book(), c, amount, now);
        if (!festival.shark(c.name(), amount, now) && c.name().equals("Puddle Jumper")) puddle = now + PaivaPack.config().puddleWait * 1000L;
        if (since == null || since.creatures() <= amount) return "";
        return t("depois de ", "after ") + Words.whole(since.creatures()) + t(" criaturas", " creatures") + (since.millis() > 0 ? ", " + SkyTime.span(since.millis()) : "");
    }

    /** O interruptor da Bait Sack, visto no menu dela. */
    public static void baits(boolean on) {
        if (on) Notes.book().remove(OFF);
        else if (!Notes.book().has(OFF)) Notes.book().set(OFF, 1);
        if (on) toldBait = false;
    }

    private static void heard(String text) {
        Config c = PaivaPack.config();
        FishingNotice notice = FishingNotice.of(text);
        if (notice != null) switch (notice) {
            case BAITS_OFF -> {
                toldBait = false;
                baits(false);
            }
            case BAITS_ON -> baits(true);
            case WORMHOLE -> { if (c.fishGone) Alerts.show(t("O Wormhole fechou", "The Wormhole closed"), Colors.DANGER); }
            case CHUM -> { if (c.fishGone) Alerts.show(t("O Chum Bucket voltou para você", "Your Chum Bucket came back"), Colors.WHITE); }
        }
        String cocoon = FishingNotice.cocoon(text);
        SeaCreatures.Creature inside = cocoon == null ? null : creatures.named(cocoon);
        if (inside != null) {
            Notes.book().add("sea.cocoons", 1);
            if (c.cocoons && inside.rare()) Alerts.show(cocoon + t(" no casulo: vai voltar", " cocooned: it comes back"), Colors.MYTHIC);
        }
        ended(festival.end(text, System.currentTimeMillis()));
    }

    private static void ended(Festival.Result r) {
        if (r == null) return;
        long before = Notes.book().get("festival.best");
        boolean best = Festival.keep(Notes.book(), r);
        if (!PaivaPack.config().festival) return;
        String each = r.sharks().entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).map(e -> e.getKey() + " " + e.getValue()).collect(Collectors.joining(", "));
        Offer.say(t("Festival de pesca: ", "Fishing Festival: ") + r.total() + t(" tubarões (", " sharks (") + each + "). "
                + (best && before > 0 ? t("Recorde novo! O anterior era ", "New best! It was ") + before + "." : best ? t("Seu primeiro recorde.", "Your first best.") : t("Seu recorde é ", "Your best is ") + before + "."),
                best ? Colors.READY : Colors.WHITE);
    }

    /** Duas vezes por segundo. */
    private static void look() {
        Config c = PaivaPack.config();
        long now = System.currentTimeMillis();
        LocalPlayer me = Minecraft.getInstance().player;
        boolean fishing = Fishing.recent();
        sky = Weather.read(SkyBlock.tab().lines());
        for (Weather.News n : weather.look(sky)) {
            if (!c.weatherAlerts || !fishing) continue;
            switch (n.what()) {
                case NOW -> Alerts.show(name(n.name()) + t(" começou", " started"), Colors.READY);
                case SOON -> Alerts.show(name(n.name()) + t(" em 1 minuto", " in 1 minute"), Colors.WHITE);
                default -> Alerts.show(name(n.name()) + t(" acabou", " ended"), Colors.DANGER);
            }
        }
        ended(festival.end("", now));
        if (puddle > 0 && now >= puddle) {
            puddle = 0;
            if (c.puddleJumper) Alerts.show(t("Puddle Jumper chegando", "Puddle Jumper arriving"), Colors.READY);
        }
        boolean low = DEEP.contains(SkyBlock.area()) && me.getMaxAirSupply() > 0 && me.getAirSupply() <= me.getMaxAirSupply() * AIR;
        if (low && !breathless && c.lowAir) Alerts.show(t("Seu ar está acabando", "You are running out of air"), Colors.DANGER);
        breathless = low;
        if (c.baitSack && !toldBait && me.fishing != null && Fishing.floating() && Notes.book().has(OFF)) {
            toldBait = true;
            Alerts.show(t("Iscas da Bait Sack desligadas", "Bait Sack baits are off"), Colors.DANGER);
            Offer.line(t("Você está pescando sem usar as iscas da Bait Sack. ", "You are fishing without the baits in your Bait Sack. "), t("[Abrir a Bait Sack]", "[Open the Bait Sack]"), "baitsack");
        }
    }

    private static String name(String weather) {
        return switch (weather) {
            case "Rain" -> t("Chuva", "Rain");
            case "Thunder" -> t("Tempestade", "Thunder");
            default -> weather;
        };
    }

    /** A linha de um clima no painel de pesca. */
    static Row row(Weather.State s) {
        return switch (s.when()) {
            case NOW -> Row.of(name(s.name()), t("agora, ", "now, ") + SkyTime.clock(s.left()), Colors.READY);
            case SOON -> Row.of(name(s.name()), t("em ", "in ") + SkyTime.clock(s.left()));
            default -> Row.of(name(s.name()), s.text());
        };
    }

    private static List<Row> pace() {
        SkillLog.Pace p = Activity.pace("Fishing", PaivaPack.config().fishingGoal);
        return p == null || p.level() < 0 && p.gains() == 0 || p.idle() && !Fishing.recent() ? List.of() : Activity.rows(p, true);
    }

    private static List<Row> rares() {
        if (!Fishing.recent()) return List.of();
        List<Row> rows = new ArrayList<>();
        for (SeaRecords.Rare r : SeaRecords.here(Notes.book(), creatures, SkyBlock.area(), System.currentTimeMillis())) {
            rows.add(Row.of(r.name(), Words.whole(r.since()) + (r.average() > 0 ? t(" · média ", " · average ") + Words.whole(r.average()) : ""), color(r.rarity())));
        }
        return rows;
    }

    private static int color(String rarity) { return rarity.equals("MYTHIC") ? Colors.MYTHIC : Colors.WHITE; }

    private static List<Row> sharks() {
        if (festival.total() == 0) return List.of();
        long now = System.currentTimeMillis();
        List<Row> rows = new ArrayList<>();
        rows.add(Row.big(t("tubarões", "sharks"), "" + festival.total(), Colors.WHITE));
        if (Festival.left(now) > 0) rows.add(Row.of(t("Acaba em", "Ends in"), SkyTime.clock(Festival.left(now))));
        festival.sharks().entrySet().stream().sorted(Comparator.comparingInt(e -> -e.getValue())).forEach(e -> rows.add(Row.of(e.getKey(), "" + e.getValue())));
        long best = Notes.book().get("festival.best");
        if (best > 0) rows.add(Row.of(t("Recorde", "Best"), "" + best, festival.total() > best ? Colors.READY : Colors.WHITE));
        return rows;
    }

    /** A resposta de "!raras" e "!pesca" no grupo. */
    public static String fact(String what, String asked) {
        if (what.equals("rares")) return SeaRecords.tell(Notes.book(), creatures, SkyBlock.area(), asked, System.currentTimeMillis(), 3);
        SkillLog.Pace p = Activity.pace("Fishing", PaivaPack.config().fishingGoal);
        if (p == null || p.level() < 0) return null;
        return "Fishing " + p.level() + (p.part() >= 0 ? " (" + (int) (p.part() * 100) + "%)" : "") + (p.next() >= 0 ? ", " + SkyTime.number(p.hour()) + " XP/h, " + t("próximo nível em ", "next level in ") + SkyTime.clock(p.next()) : "");
    }
}
