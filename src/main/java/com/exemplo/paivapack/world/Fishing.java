package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Brand;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Coords;
import com.exemplo.paivapack.core.FishingLog;
import com.exemplo.paivapack.core.FishingText;
import com.exemplo.paivapack.core.GoldenFish;
import com.exemplo.paivapack.core.OwnSound;
import com.exemplo.paivapack.core.SeaCap;
import com.exemplo.paivapack.core.SeaCreatures;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.core.TrophyBook;
import com.exemplo.paivapack.core.Weather;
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
import java.util.TreeMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.phys.Vec3;

/** Pesca: tempo da isca, criaturas, troféus e peixe dourado. Só informa; puxar a vara é com o jogador. */
public final class Fishing {
    /** O painel some depois deste tempo sem pescar. */
    private static final long AWAY = 180_000;

    private static final SeaCreatures creatures = SeaCreatures.load();
    private static final FishingLog log = new FishingLog();
    private static final GoldenFish golden = new GoldenFish();
    private static final Map<String, int[]> trophies = new TreeMap<>();
    /** As de todos os jogadores juntos: com tantas, ninguém no servidor fisga outra. */
    private static final int CROWD = 60;
    private static final SeaCap cap = new SeaCap();
    private static Vec3 hooked;
    private static final long OLD = 300_000;
    private static final Map<Integer, Long> near = new HashMap<>();
    private static final Set<Integer> seen = new HashSet<>();
    private static boolean crowded;
    private static boolean old;
    private static FishingHook hook;
    private static boolean inLava;
    /** A boia chegou a tocar a água ou a lava. */
    private static boolean inFluid;
    private static long reeled;
    private static final Map<String, Integer> treasures = new TreeMap<>();
    private static long cast;
    private static long lastFished;
    private static String bait = "";
    private static String lastTrophy;
    private static int ticks;

    private Fishing() { }

    public static void register() {
        Config c = PaivaPack.config();
        Hud.add(new Panel("pesca", "Pesca", "Fishing", Stack.Side.LEFT, () -> c.fishing, Fishing::rows, () -> List.of(
                Row.big(t("para fisgar", "until bite"), "1.2s", Colors.WHITE), Row.of(t("Na água há", "In water for"), "0:14"),
                Row.of(t("Criaturas", "Creatures"), "42"), Row.of(t("Por hora", "Per hour"), "310"),
                Row.of(t("Sem rara há", "Since a rare"), "17"), Row.of("Sea Walker", "12"))));
        Hud.add(new Panel("trofeus", "Troféus desta sessão", "Trophies this session", Stack.Side.LEFT, () -> c.trophies,
                Fishing::trophyRows, () -> List.of(Row.of("Lava Horse", "B3 S1 G0 D0"), Row.bar(t("Ouro de ", "Gold ") + "Lava Horse", "37/100", 0xFFD58A, 0.37))));
        Hud.add(new Panel("dourado", "Peixe dourado", "Golden Fish", Stack.Side.TOP, () -> c.goldenFish, () -> {
            String text = golden.text(System.currentTimeMillis());
            return text == null ? List.of() : List.of(Row.text(text, golden.here(System.currentTimeMillis()) ? Colors.READY : Colors.WHITE));
        }, () -> List.of(Row.text(t("pode vir em 5:12", "may come in 5:12")))));

        Hotspots.register();
        SeaBosses.register();
        FishingKit.register();
        FishingWatch.register(creatures);
        FishKeeper.register();

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null || !SkyBlock.active()) return;
            FishingHook now = mc.player.fishing;
            if (now != hook) {
                if (now == null && c.gearAlerts && bait.isEmpty() && !inFluid && System.currentTimeMillis() - cast < 5000 && System.currentTimeMillis() - reeled > 700
                        && mc.player.getMainHandItem().is(net.minecraft.world.item.Items.FISHING_ROD)) {
                    Alerts.quiet(t("O arremesso falhou", "The cast failed"));
                }
                inFluid = false;
                hook = now;
                inLava = false;
                bait = "";
                cast = System.currentTimeMillis();
            }
            if (hook != null) hooked = hook.position(); // ao puxar ela some antes de o chat dizer o que veio
            if (hook != null && !inFluid) {
                var fluid = hook.level().getFluidState(hook.blockPosition());
                inFluid = !fluid.isEmpty();
                if (inFluid) FishKeeper.cast(fluid.is(FluidTags.LAVA), System.currentTimeMillis());
            }
            if (hook == null || ++ticks % 4 != 0) return;
            lastFished = System.currentTimeMillis();
            if (!inLava && hook.level().getFluidState(hook.blockPosition()).is(FluidTags.LAVA)) {
                inLava = true;
                if (SkyBlock.area().equals("Crimson Isle")) golden.cast(lastFished);
            }
            if (c.fishing || c.fishingTrips) bait = readBait(hook);
            if (inFluid && ticks % 20 == 0) FishKeeper.waiting(inLava, lastFished);
        });
        SkyBlock.onLeave(() -> {
            near.clear();
            crowded = old = false;
            cap.clear();
            hooked = null;
            OwnSounds.stop(OwnSound.CAP);
        });
        Entities.watch(() -> (c.nearCreatures || c.seaCap) && !away(System.currentTimeMillis()), seen::clear, e -> {
            if (!(e instanceof ArmorStand) || !e.hasCustomName()) return;
            String name = SeaCreatures.tag(Entities.name(e));
            if (name == null) return;
            boolean known = creatures.named(name) != null;
            if (known || SeaCap.piece(name)) cap.look(e.getId(), name, e.getX(), e.getY(), e.getZ(), System.currentTimeMillis());
            if (!known) return;
            seen.add(e.getId());
            near.putIfAbsent(e.getId(), System.currentTimeMillis());
        }, Fishing::crowd);
        UseItemCallback.EVENT.register((player, level, hand) -> {
            if (hook != null) {
                reeled = System.currentTimeMillis();
                if (FishingText.bite(bait)) FishKeeper.caught(0, reeled);
            }
            return InteractionResult.PASS;
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay && SkyBlock.active()) chat(Texts.plain(message).strip());
        });
    }

    /** O tempo que o jogo escreve em cima da boia do próprio jogador. */
    private static String readBait(FishingHook hook) {
        for (ArmorStand s : hook.level().getEntitiesOfClass(ArmorStand.class, hook.getBoundingBox().inflate(0.5, 4, 0.5), ArmorStand::hasCustomName)) {
            String name = Texts.plain(s.getCustomName());
            if (FishingText.bite(name) || FishingText.countdown(name)) return name;
        }
        return "";
    }

    private static void chat(String text) {
        long now = System.currentTimeMillis();
        golden.message(text, now);
        if (FishingLog.isDouble(text)) OwnSounds.doubleHook();
        int caught = log.total();
        SeaCreatures.Creature c = log.message(text, now, creatures);
        if (c != null) {
            lastFished = now;
            Vec3 from = hooked != null ? hooked : Minecraft.getInstance().player.position();
            cap.caught(c.name(), log.total() - caught, from.x, from.y, from.z, now);
            FishKeeper.caught(log.total() - caught, now);
            LuckKeeper.creature(c.name(), log.total() - caught, now);
            String after = FishingWatch.caught(c, log.total() - caught, now);
            if (c.rare() && PaivaPack.config().creatureAlert) {
                int color = c.rarity().equals("MYTHIC") ? Colors.MYTHIC : Colors.WHITE;
                if (after.isEmpty()) Alerts.show(c.name() + "!", color);
                else Alerts.show(c.name() + "!", after, color, 1.3F);
            }
            if (c.rare() && PaivaPack.config().shareCreature) {
                Vec3 at = Minecraft.getInstance().player.position();
                Offer.line(t("Você fisgou: ", "You caught: ") + c.name() + ". ", t("[Chamar o grupo]", "[Call the party]"),
                        Brand.party(Coords.format((int) Math.floor(at.x), (int) Math.floor(at.y), (int) Math.floor(at.z)) + " " + c.name()));
            }
        }
        FishingText.Trophy trophy = FishingText.trophy(text);
        if (trophy != null) {
            lastFished = now;
            TrophyBook.Fish fish = TrophyBook.find(trophy.name());
            lastTrophy = fish == null ? trophy.name() : fish.name();
            trophies.computeIfAbsent(lastTrophy, k -> new int[FishingText.TIERS.size()])[FishingText.TIERS.indexOf(trophy.tier())] += trophy.count();
            FishingText.pity(Notes.book(), trophy);
            FishKeeper.caught(0, now);
        }
        String treasure = FishingText.treasure(text);
        if (treasure != null) {
            lastFished = now;
            FishKeeper.caught(0, now);
            treasures.merge(treasure.endsWith("JUNK") ? "junk" : "treasure", 1, Integer::sum);
            Notes.book().add("treasure." + treasure, 1);
        }
    }

    /** Muitas criaturas juntas ou uma velha demais: hora de matar. */
    private static void crowd() {
        near.keySet().retainAll(seen);
        mine();
        if (!PaivaPack.config().nearCreatures) return;
        boolean many = near.size() >= CROWD;
        if (many && !crowded) Alerts.show(near.size() + t(" criaturas por perto", " creatures nearby"), Colors.DANGER);
        crowded = many;
        boolean late = !near.isEmpty() && oldest() > OLD;
        if (late && !old) Alerts.show(t("Mate as criaturas: já faz 5 minutos", "Kill the creatures: it has been 5 minutes"), Colors.DANGER);
        old = late;
    }

    /** Com dez criaturas suas vivas, a pesca só dá peixe e tesouro. */
    private static void mine() {
        var player = Minecraft.getInstance().player;
        long now = System.currentTimeMillis();
        if (player == null) return;
        cap.end(player.getX(), player.getY(), player.getZ(), now);
        Config c = PaivaPack.config();
        if (!c.seaCap) return;
        if (cap.rings(c.seaCapAt, c.seaCapRepeat, now)) Alerts.cap(t("Limite de criaturas: ", "Creature limit: ") + cap.count() + t(" de ", " of ") + SeaCap.LIMIT, Colors.DANGER);
        else if (cap.count() < c.seaCapAt) OwnSounds.stop(OwnSound.CAP); // já matou: um áudio comprido não precisa terminar
    }

    /** Para os testes: quantas são suas. */
    public static int owned() { return cap.count(); }

    private static long oldest() { return System.currentTimeMillis() - near.values().stream().mapToLong(v -> v).min().orElse(0); }

    private static boolean away(long now) { return now - lastFished > AWAY; }

    /** Pescou há pouco: os painéis da pesca fazem sentido. */
    static boolean recent() { return !away(System.currentTimeMillis()); }

    /** A boia está na água ou na lava. */
    static boolean floating() { return inFluid; }

    public static FishingLog log() { return log; }

    public static SeaCreatures creatures() { return creatures; }

    static long lastFished() { return lastFished; }

    static long castAt() { return cast; }

    private static List<Row> rows() {
        long now = System.currentTimeMillis();
        if (away(now)) return List.of();
        List<Row> rows = new ArrayList<>();
        if (hook != null) {
            if (!bait.isEmpty()) {
                rows.add(FishingText.bite(bait) ? Row.big(t("puxe", "reel in"), t("Fisgou", "Bite"), Colors.READY)
                        : Row.big(t("para fisgar", "until bite"), bait + "s", Colors.WHITE));
            }
            rows.add(Row.of(inLava ? t("Na lava há", "In lava for") : t("Na água há", "In water for"), SkyTime.clock(now - cast)));
        }
        if (PaivaPack.config().seaCap && cap.count() > 0) rows.add(Row.of(t("Suas vivas", "Yours alive"), cap.count() + "/" + SeaCap.LIMIT, cap.count() >= PaivaPack.config().seaCapAt ? Colors.DANGER : Colors.WHITE));
        if (PaivaPack.config().nearCreatures && !near.isEmpty()) rows.add(Row.of(t("Por perto", "Nearby"), near.size() + "  " + SkyTime.clock(oldest()), crowded || old ? Colors.DANGER : Colors.WHITE));
        for (Weather.State s : FishingWatch.sky()) rows.add(FishingWatch.row(s));
        if (log.total() > 0) {
            rows.add(Row.of(t("Criaturas", "Creatures"), "" + log.total()));
            if (log.rate().time(now) > 60_000) rows.add(Row.of(t("Por hora", "Per hour"), SkyTime.number(log.rate().perHour(now))));
            if (PaivaPack.config().doubleHooks && log.doubles() > 0) rows.add(Row.of("Double Hook", String.format(java.util.Locale.ROOT, "%.1f%%", log.doubles() * 100)));
            if (!PaivaPack.config().islandRares) rows.add(Row.of(log.lastRare() == null ? t("Sem rara há", "Since a rare")
                    : t("Desde ", "Since ") + log.lastRare(), "" + log.sinceRare()));
            treasures.forEach((kind, n) -> rows.add(Row.of(kind.equals("junk") ? t("Lixo", "Junk") : t("Tesouros", "Treasures"), "" + n)));
            log.top(3).forEach(e -> rows.add(Row.of(e.getKey(), "" + e.getValue())));
        }
        return rows;
    }

    private static List<Row> trophyRows() {
        if (away(System.currentTimeMillis())) return List.of();
        List<Row> rows = new ArrayList<>();
        trophies.forEach((name, n) -> rows.add(Row.of(name, "B%d S%d G%d D%d".formatted(n[0], n[1], n[2], n[3]))));
        if (lastTrophy != null && PaivaPack.config().trophyPity) {
            TrophyBook.Fish fish = TrophyBook.find(lastTrophy);
            int most = fish == null ? FishingText.GOLD_PITY : fish.gold(), top = fish == null ? FishingText.DIAMOND_PITY : fish.diamond();
            long gold = Notes.book().get("pity.GOLD." + lastTrophy);
            long diamond = Notes.book().get("pity.DIAMOND." + lastTrophy);
            rows.add(Row.bar(t("Ouro de ", "Gold ") + lastTrophy, gold + "/" + most, 0xFFD58A, (double) gold / most));
            rows.add(Row.bar(t("Diamante", "Diamond"), diamond + "/" + top, 0x8FE3F2, (double) diamond / top));
        }
        return rows;
    }
}
