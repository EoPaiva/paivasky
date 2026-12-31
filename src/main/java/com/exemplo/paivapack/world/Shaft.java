package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.Profile;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.chat.PartyChat;
import com.exemplo.paivapack.core.ColdClock;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Coords;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.core.LootText;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.MiningText;
import com.exemplo.paivapack.core.ShaftLog;
import com.exemplo.paivapack.core.ShaftMap;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.core.TabInfo;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.MenuNotes;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.paint.Colors;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.LoggerFactory;

/** O Glacite Mineshaft: qual é, onde estão os corpos e em que ordem ir, quanto falta para congelar, e o que cada visita rendeu. */
public final class Shaft {
    private static final Map<String, String> HELMETS = Map.of("LAPIS_ARMOR_HELMET", "Lapis", "ARMOR_OF_YOG_HELMET", "Umber", "MINERAL_HELMET", "Tungsten", "VANGUARD_HELMET", "Vanguard");
    /** O de Lapis abre sem chave. */
    private static final Map<String, String> KEYS = Map.of("Umber", "UMBER_KEY", "Tungsten", "TUNGSTEN_KEY", "Vanguard", "SKELETON_KEY");
    private static final Map<String, Integer> COLOURS = Map.of("Lapis", 0x7C9CFF, "Umber", 0xE0A060, "Tungsten", 0xC4CCD6, "Vanguard", 0x7FE3F0);
    private static final int GOLD = 0xFFD58A;
    private static final int LITTLE = 0x9BE88A;
    private static final int COLD_LIMIT = 70;
    private static final int HEAT_LIMIT = 85;
    /** Faltando isto para congelar, é hora de sair. */
    private static final int LEAVE = 30;
    /** O corpo está neste ponto da lista, ou é o mesmo que já foi aberto. */
    private static final double SAME = 4;
    /** Até onde um lugar vazio é visto como vazio, e quantas olhadas isso pede. */
    private static final double LOOK = 16;
    private static final int LOOKS = 3;
    private static final double OPENED = 7;
    /** Depois de entrar, a lista de corpos demora um pouco a chegar. */
    private static final long SETTLE = 2500;
    private static final long NEW_WORLD = 600;

    private static final LootText loot = new LootText();
    private static final Lead lead = new Lead();
    private static Path folder;
    private static ShaftLog log = new ShaftLog();

    private static String code = "";
    private static long since;
    private static Vec3 door;
    private static ShaftLog.Visit visit = new ShaftLog.Visit();
    /** O chão embaixo de cada corpo que o jogador já viu; eles não saem do lugar. */
    private static final Map<BlockPos, String> corpses = new LinkedHashMap<>();
    private static final Set<BlockPos> opened = new HashSet<>();
    /** Os lugares deste tipo que ainda não foram olhados. */
    private static final Map<BlockPos, Integer> maybe = new LinkedHashMap<>();
    /** Os corpos que dá para abrir, na ordem de ir. */
    private static List<BlockPos> route = List.of();
    /** Desde quando vale a conta desta sessão, e quanto se jogou nos túneis e no Mineshaft. */
    private static long begun = System.currentTimeMillis();
    private static long worked;
    private static long lastRead;
    /** Quanto o resumo espera pelo placar, que pode chegar depois do Tab. */
    private static final long LATE = 5000;
    private static long entered;
    /** O servidor recusa um comando no instante da troca de mundo. */
    private static final long ARRIVED = 1500;
    private static boolean warp;
    private static final Map<Entity, String> special = new HashMap<>();
    private static AABB fossil;
    private static Set<String> keys = Set.of();
    private static double left = -1;
    private static boolean told;
    private static boolean leaving;
    private static boolean danger;

    private Shaft() { }

    public static void register(Path saveFolder) {
        folder = saveFolder;
        Config c = PaivaPack.config();
        Profile.onChange(next -> {
            try {
                log = ShaftLog.load(file(next));
            } catch (IOException e) {
                LoggerFactory.getLogger("PaivaPack").warn("Não consegui ler os Mineshafts guardados", e);
                log = new ShaftLog();
            }
        });
        Hud.add(new Panel("mineshaft", "Mineshaft", "Mineshaft", Stack.Side.LEFT, () -> c.mineshaft, Shaft::rows, () -> List.of(
                Row.of(t("Tipo", "Type"), "Topaz 1"), Row.bar(t("Frio", "Cold"), "42", Colors.WHITE, 0.42), Row.of(t("Congela em", "Freezes in"), "2:31"),
                Row.of("Lapis", "34m"), Row.of("Umber", t("saqueado", "looted"), Colors.READY), Row.of(t("Rendeu", "Earned"), "2.4M", Colors.READY))));
        Hud.add(new Panel("corpos", "Lucro dos corpos", "Corpse profit", Stack.Side.RIGHT, () -> c.corpseProfit, Shaft::profitRows, () -> List.of(
                Row.of(t("Lucro", "Profit"), "12.4M", Colors.READY), Row.of(t("Por hora", "Per hour"), "18.2M"), Row.of(t("Corpos", "Corpses"), "9"), Row.of("Lapis  5x", "340k"), Row.of("Vanguard  1x", "8.1M"),
                Row.of(t("Chaves", "Keys"), "-2.1M", Colors.DANGER))));
        SkyBlock.onLeave(Shaft::end);
        SkyBlock.onRead(() -> read(c));
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay && SkyBlock.active()) chat(c, Texts.plain(message)); });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null) return;
            if (mc.player.tickCount == 10) door = mc.player.position(); // a entrada é onde se nasce; a ilha só é reconhecida depois
            if (!c.shaftLine || route.isEmpty() || mc.player.tickCount % 5 != 0 || !inside()) return;
            lead.go(mc, route.getFirst(), 1);
        });
        Entities.watch(() -> c.mineshaft && inside(), special::clear, e -> look(c, e));
        WorldDrawing.add(camera -> { if (c.mineshaft && since > 0) draw(c); });
    }

    public static boolean inside() { return SkyBlock.area().equals("Mineshaft"); }

    public static ShaftLog log() { return log; }

    /** Os corpos na ordem de ir, para o teste. */
    public static List<BlockPos> route() { return route; }

    /** Quantos lugares ainda não foram olhados, para o teste. */
    public static int unseen() { return maybe.size(); }

    private static boolean esp() { return Edition.FULL && PaivaPack.config().shaftEsp; }

    private static Path file(String profile) { return folder.resolve(profile + "-mineshafts.json"); }

    // ---- leitura

    private static void read(Config c) {
        warn(c);
        long now = System.currentTimeMillis();
        if (inside() || MiningMore.glacite()) worked += Math.clamp(now - lastRead, 0, 10_000);
        lastRead = now;
        if (!inside()) return;
        Minecraft mc = Minecraft.getInstance();
        if (since == 0) {
            boolean fresh = mc.player.tickCount < NEW_WORLD;
            entered = now;
            warp = fresh;
            since = fresh ? now - mc.player.tickCount * 50L : now;
            if (!fresh || door == null) door = mc.player.position();
            visit = new ShaftLog.Visit();
        }
        if (warp && now - entered > ARRIVED) {
            warp = false;
            if (c.shaftWarp && PartyChat.warp()) Offer.say(t("Trazendo a party para o Mineshaft.", "Warping the party to the Mineshaft."), Colors.DIM);
        }
        String type = ShaftMap.code(SkyBlock.board());
        if (!type.isEmpty() && !type.equals(code)) {
            // Quem já estava dentro quando o mod olhou pode ter voltado ao mesmo: só a entrada conta
            if (code.isEmpty() && since < entered) LuckKeeper.shaft(ShaftMap.name(type), now);
            code = type;
            ShaftMap.Shaft shaft = ShaftMap.of(code);
            maybe.clear();
            for (int[] s : shaft.spots()) maybe.put(new BlockPos(s[0], s[1], s[2]), 0);
            int[] f = shaft.fossil();
            fossil = f == null ? null : new AABB(f[0], f[1], f[2], f[3] + 1, f[4] + 1, f[5] + 1);
        }
        keys = keys(mc);
        int cold = MiningText.cold(SkyBlock.board());
        left = ColdClock.left(cold, ColdClock.resistance(SkyBlock.tab().lines()), (now - since) / 1000.0);
        if (c.miningAlerts && cold > 0 && left <= LEAVE && !leaving) Alerts.show(t("Saia do Mineshaft!", "Leave the Mineshaft!"), t("Congela em ", "Freezes in ") + SkyTime.clock((long) (left * 1000)), Colors.DANGER, 0.7F);
        leaving = cold > 0 && left <= LEAVE;
        places(mc);
        if (fossil != null && fossil.inflate(4).contains(mc.player.position())) fossil = null;
        if (!told && now - since > SETTLE && (!code.isEmpty() || now - entered > LATE) && !SkyBlock.tab().corpses().isEmpty()) {
            told = true;
            if (c.shaftIntro) intro();
        }
    }

    private static void warn(Config c) {
        if (!c.miningAlerts) return;
        int cold = MiningText.cold(SkyBlock.board());
        boolean now = cold >= COLD_LIMIT || MiningText.heat(SkyBlock.board()) >= HEAT_LIMIT;
        if (now && !danger) Alerts.show(cold >= COLD_LIMIT ? t("Muito frio!", "Too cold!") : t("Muito calor!", "Too hot!"), Colors.DANGER);
        danger = now;
    }

    private static Set<String> keys(Minecraft mc) {
        Set<String> all = new HashSet<>(Set.of("Lapis"));
        for (var item : mc.player.getInventory().getNonEquipmentItems()) {
            String id = SkyBlockItem.id(item);
            KEYS.forEach((kind, key) -> { if (key.equals(id)) all.add(kind); });
        }
        return all;
    }

    /** Tira da lista os lugares que já se sabe, e refaz a ordem. */
    private static void places(Minecraft mc) {
        List<TabInfo.Corpse> all = SkyBlock.tab().corpses();
        if (!all.isEmpty() && corpses.size() + opened.size() >= all.size()) maybe.clear();
        Vec3 eye = mc.player.getEyePosition();
        maybe.entrySet().removeIf(e -> {
            BlockPos at = e.getKey();
            if (near(corpses.keySet(), at) || near(opened, at)) return true;
            if (!clear(mc, eye, at)) return false;
            e.setValue(e.getValue() + 1);
            return e.getValue() > LOOKS;
        });
        List<BlockPos> open = corpses.entrySet().stream().filter(e -> keys.contains(e.getValue())).map(Map.Entry::getKey).toList();
        Vec3 me = mc.player.position();
        route = ShaftMap.order(new double[] {me.x, me.y, me.z}, open.stream().map(p -> new double[] {p.getX() + 0.5, p.getY(), p.getZ() + 0.5}).toList()).stream().map(open::get).toList();
        if (route.isEmpty()) lead.stop();
    }

    private static boolean near(Iterable<BlockPos> all, BlockPos at) {
        for (BlockPos p : all) if (p.distSqr(at) <= SAME * SAME) return true;
        return false;
    }

    /** O jogador está perto e não há parede até lá: se houvesse um corpo, já estaria na lista. */
    private static boolean clear(Minecraft mc, Vec3 eye, BlockPos at) {
        Vec3 there = Vec3.atCenterOf(at.above());
        if (eye.distanceTo(there) > LOOK) return false;
        var hit = mc.level.clip(new ClipContext(eye, there, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
        return hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceTo(there) < 1.2;
    }

    private static void intro() {
        Map<String, Integer> many = new TreeMap<>();
        for (TabInfo.Corpse corpse : SkyBlock.tab().corpses()) if (!corpse.looted()) many.merge(corpse.name(), 1, Integer::sum);
        if (many.isEmpty()) return;
        List<String> parts = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        many.forEach((kind, n) -> {
            parts.add((n > 1 ? n + " " : "") + kind);
            if (!keys.contains(kind)) missing.add(kind);
        });
        String detail = t("Corpos: ", "Corpses: ") + String.join(", ", parts) + (missing.isEmpty() ? "" : t(". Sem a chave de ", ". No key for ") + String.join(", ", missing));
        Alerts.show(code.isEmpty() ? "Mineshaft" : "Mineshaft " + ShaftMap.name(code), detail, missing.isEmpty() ? Colors.READY : GOLD, 1.2F);
    }

    private static void look(Config c, Entity e) {
        if (e.hasCustomName()) {
            String name = Texts.plain(e.getCustomName());
            boolean crystal = name.endsWith(" Crystal") || name.equals("Crystal");
            if ((name.contains("Littlefoot") || crystal) && (esp() || Entities.sight(e))) special.put(e, crystal ? name : "Littlefoot");
        }
        if (!(e instanceof ArmorStand stand)) return;
        String kind = HELMETS.get(SkyBlockItem.id(stand.getItemBySlot(EquipmentSlot.HEAD)));
        if (kind == null) return;
        BlockPos at = e.blockPosition();
        if (corpses.containsKey(at) || near(opened, at) || !(esp() || Entities.sight(e))) return;
        List<TabInfo.Corpse> all = SkyBlock.tab().corpses();
        // Quem entrou depois de alguém ter aberto: a lista diz que não sobrou nenhum deste
        if (all.stream().anyMatch(one -> one.name().equals(kind)) && all.stream().noneMatch(one -> one.name().equals(kind) && !one.looted())) return;
        corpses.put(at, kind);
        if (c.shaftTell && Entities.sight(e)) PartyChat.tell(Coords.format(at.getX(), at.getY() + 1, at.getZ()) + " | " + kind + " Corpse");
    }

    private static void chat(Config c, String text) {
        LootText.Loot got = loot.read(text);
        if (got == null) return;
        if (got.kind().equals(LootText.EXCAVATION)) Excavation.add(got);
        else if (inside()) corpse(c, got);
    }

    private static void corpse(Config c, LootText.Loot got) {
        ShaftLog.Corpse one = new ShaftLog.Corpse();
        one.kind = got.kind();
        one.when = System.currentTimeMillis();
        String key = KEYS.get(got.kind());
        one.key = key == null || got.saved() ? 0 : MenuNotes.worth(key);
        got.items().forEach((name, count) -> one.items.add(new ShaftLog.Item(name, count, MenuNotes.named(name) * count)));
        visit.corpses.add(one);
        LuckKeeper.corpse(got, one.when);
        Vec3 me = Minecraft.getInstance().player.position();
        corpses.keySet().stream().filter(p -> p.distToCenterSqr(me) < OPENED * OPENED && corpses.get(p).equals(got.kind()))
                .min(java.util.Comparator.comparingDouble(p -> p.distToCenterSqr(me))).ifPresent(p -> {
                    corpses.remove(p);
                    // A rota só se refaz na próxima leitura, e o desenho não pode achar um corpo que já saiu
                    route = route.stream().filter(q -> !q.equals(p)).toList();
                    opened.add(p);
                });
        if (c.shaftSummary && one.worth() > 0) Alerts.quiet(got.kind() + "  " + signed(one.profit()));
    }

    private static String signed(double coins) { return (coins < 0 ? "-" : "+") + SkyTime.number(Math.abs(coins)); }

    /** Ao mudar de lugar, a visita vai para o histórico. O teste chama direto. */
    public static void end() {
        if (since > 0) {
            visit.code = code;
            visit.when = since;
            visit.time = System.currentTimeMillis() - since;
            log.add(visit);
            save();
            if (PaivaPack.config().shaftSummary && !visit.corpses.isEmpty()) {
                int n = visit.corpses.size();
                Offer.say("Mineshaft " + ShaftMap.name(code) + ": " + n + (n == 1 ? t(" corpo, ", " corpse, ") : t(" corpos, ", " corpses, ")) + signed(visit.profit()) + t(" em ", " in ") + SkyTime.clock(visit.time), Colors.MOON);
            }
        }
        since = 0;
        code = "";
        door = null;
        corpses.clear();
        opened.clear();
        maybe.clear();
        special.clear();
        route = List.of();
        fossil = null;
        left = -1;
        told = leaving = false;
        loot.clear();
        lead.stop();
    }

    private static void save() {
        if (Profile.id() == null) return;
        try {
            log.save(file(Profile.id()));
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui guardar o Mineshaft", e);
        }
    }

    // ---- painel

    private static List<Row> rows() {
        List<Row> rows = new ArrayList<>();
        boolean here = inside() && since > 0;
        if (here && !code.isEmpty()) rows.add(Row.of(t("Tipo", "Type"), ShaftMap.name(code)));
        int cold = MiningText.cold(SkyBlock.board());
        int heat = MiningText.heat(SkyBlock.board());
        if (cold > 0) rows.add(Row.bar(t("Frio", "Cold"), "" + cold, cold >= COLD_LIMIT ? Colors.DANGER : Colors.WHITE, cold / 100.0));
        if (heat > 0) rows.add(Row.bar(t("Calor", "Heat"), "" + heat, heat >= HEAT_LIMIT ? Colors.DANGER : Colors.WHITE, heat / 100.0));
        if (!here) return rows;
        if (left >= 0) rows.add(Row.of(t("Congela em", "Freezes in"), SkyTime.clock((long) (left * 1000)), left <= LEAVE ? Colors.DANGER : Colors.WHITE));
        Vec3 me = Minecraft.getInstance().player.position();
        List<BlockPos> known = new ArrayList<>(corpses.keySet());
        known.sort(java.util.Comparator.comparingDouble(p -> p.distToCenterSqr(me)));
        for (TabInfo.Corpse corpse : SkyBlock.tab().corpses()) {
            if (corpse.looted()) {
                rows.add(Row.of(corpse.name(), t("saqueado", "looted"), Colors.READY));
                continue;
            }
            BlockPos at = known.stream().filter(p -> corpses.get(p).equals(corpse.name())).findFirst().orElse(null);
            known.remove(at);
            boolean key = keys.contains(corpse.name());
            String far = at == null ? t("falta", "left") : Math.round(Math.sqrt(at.distToCenterSqr(me))) + "m";
            rows.add(Row.of(corpse.name(), key ? far : t("sem chave", "no key") + (at == null ? "" : "  " + far), key ? Colors.WHITE : Colors.DANGER));
        }
        if (!visit.corpses.isEmpty()) rows.add(Row.of(t("Rendeu", "Earned"), SkyTime.number(visit.profit()), visit.profit() < 0 ? Colors.DANGER : Colors.READY));
        rows.add(Row.of(t("Tempo", "Time"), SkyTime.clock(System.currentTimeMillis() - since)));
        return rows;
    }

    /** Todas as visitas guardadas, com a de agora. */
    public static List<ShaftLog.Visit> all() {
        List<ShaftLog.Visit> all = new ArrayList<>(log.visits());
        if (since > 0) {
            visit.code = code;
            visit.when = since;
            visit.time = System.currentTimeMillis() - since;
            all.add(visit);
        }
        return all;
    }

    /** Só as desta sessão. */
    public static List<ShaftLog.Visit> session() { return ShaftLog.since(all(), begun); }

    /** Quanto se jogou nos túneis e no Mineshaft nesta sessão. */
    public static long worked() { return worked; }

    /** Recomeça a conta da sessão. O histórico fica. */
    public static void restart() {
        begun = System.currentTimeMillis();
        worked = 0;
    }

    private static List<Row> profitRows() {
        if (!inside() && !MiningMore.glacite()) return List.of();
        List<ShaftLog.Visit> all = session();
        List<ShaftLog.Line> kinds = ShaftLog.corpses(all);
        if (kinds.isEmpty()) return List.of();
        double total = all.stream().mapToDouble(ShaftLog.Visit::profit).sum(), hour = ShaftLog.perHour(all, worked), keys = ShaftLog.keys(all);
        List<Row> rows = new ArrayList<>();
        rows.add(Row.of(t("Lucro", "Profit"), SkyTime.number(total), total < 0 ? Colors.DANGER : Colors.READY));
        if (hour != 0) rows.add(Row.of(t("Por hora", "Per hour"), SkyTime.number(hour)));
        rows.add(Row.of(t("Corpos", "Corpses"), "" + kinds.stream().mapToInt(ShaftLog.Line::count).sum()));
        for (ShaftLog.Line l : kinds) rows.add(Row.of(l.key() + "  " + l.count() + "x", SkyTime.number(l.each()), l.each() < 0 ? Colors.DANGER : Colors.WHITE));
        if (keys > 0) rows.add(Row.of(t("Chaves", "Keys"), "-" + SkyTime.number(keys), Colors.DANGER));
        ShaftLog.items(all).stream().filter(i -> i.worth() > 0).limit(3).forEach(i -> rows.add(Row.of(i.name() + (i.count() > 1 ? "  " + SkyTime.number(i.count()) + "x" : ""), SkyTime.number(i.worth()))));
        return rows;
    }

    // ---- no mundo

    private static void draw(Config c) {
        Vec3 me = Lead.player();
        int order = 0;
        for (BlockPos p : route) mark(p, ++order + "  " + corpses.get(p));
        corpses.forEach((p, kind) -> { if (!route.contains(p)) mark(p, kind + t(" sem chave", " no key")); });
        if (c.shaftLine && !route.isEmpty() && me.distanceTo(Vec3.atBottomCenterOf(route.getFirst())) > 4) Draw.way(Kind.WAY, lead.line(me), COLOURS.get(corpses.get(route.getFirst())), 5);
        if (c.shaftPlaces) maybe.keySet().forEach(p -> Draw.place(Kind.MINE_PLACE, p.above(), Colors.MOON, t("talvez um corpo", "maybe a corpse")));
        special.forEach((e, name) -> {
            if (!e.isAlive()) return;
            AABB box = name.equals("Littlefoot") ? Entities.box(e).inflate(0.1) : AABB.ofSize(e.position().add(0, 1, 0), 1, 1, 1);
            int color = name.equals("Littlefoot") ? LITTLE : GOLD;
            if (esp()) Draw.through(Kind.CORPSE, box, color);
            else Draw.visible(Kind.CORPSE, box, color);
            Draw.name(Kind.CORPSE, new Vec3(box.getCenter().x, box.maxY + 0.4, box.getCenter().z), name, color, false);
        });
        if (c.shaftFossil && fossil != null) {
            Draw.wall(Kind.MINE_PLACE, fossil, GOLD);
            Draw.name(Kind.MINE_PLACE, new Vec3(fossil.getCenter().x, fossil.maxY + 0.6, fossil.getCenter().z), t("Fóssil", "Fossil"), GOLD, false);
        }
        if (c.shaftExit && door != null && me.distanceTo(door) > 12) Draw.place(Kind.MINE_PLACE, BlockPos.containing(door), leaving ? Colors.DANGER : Colors.WHITE, t("Saída", "Exit"));
    }

    private static void mark(BlockPos p, String name) { Draw.place(Kind.CORPSE, p.above(), COLOURS.get(corpses.get(p)), name); }

}
