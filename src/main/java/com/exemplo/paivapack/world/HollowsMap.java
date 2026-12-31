package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.PartyChat;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.core.Hollows;
import com.exemplo.paivapack.core.HollowsFinds;
import com.exemplo.paivapack.core.HollowsFinds.Find;
import com.exemplo.paivapack.core.HollowsFinds.Sure;
import com.exemplo.paivapack.core.HollowsPlace;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** As Crystal Hollows: o que já se achou neste lobby, por onde quer que se tenha sabido, no mapa e no mundo. */
public final class HollowsMap extends MapPanel {
    /** Mais perto que isto, a marca só atrapalharia. */
    private static final double NEAR = 30;
    private static final double THERE = 12;
    private static final int MOST_LOBBIES = 12;
    /** Do Keeper até o centro das Mines of Divan. */
    private static final Map<String, int[]> KEEPERS = Map.of("Diamond", new int[] {33, 3}, "Lapis", new int[] {-33, -3}, "Emerald", new int[] {-3, 33}, "Gold", new int[] {3, -33});

    /** O que se achou em cada lobby: voltando ao mesmo, está tudo lá. */
    private static final Map<String, HollowsFinds> lobbies = new HashMap<>();
    private static HollowsFinds finds = new HollowsFinds();
    private static String lobby = "";
    private static Find goal;

    private HollowsMap() {
        super("hollows", "Crystal Hollows", () -> PaivaPack.config().hollows, HollowsMap::list, () -> List.of(
                Row.of("1  Goblin Queen's Den", "142m", HollowsPlace.QUEEN.color), Row.of("2  Jungle Temple", "87m", HollowsPlace.TEMPLE.color)));
    }

    static void register() {
        Config c = PaivaPack.config();
        Hud.add(new HollowsMap());
        WorldDrawing.add(camera -> { if (Mining.inHollows()) draw(c); });
        SkyBlock.onLeave(() -> {
            finds = new HollowsFinds();
            lobby = "";
            goal = null;
        });
        SkyBlock.onRead(() -> {
            if (!Mining.inHollows()) return;
            lobby();
            Vec3 me = me();
            add(HollowsPlace.here(SkyBlock.board()), me.x, me.y, me.z, Sure.SEEN);
            if (goal != null && goal.far(me.x, me.y, me.z) < THERE) goal = null;
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay && Mining.inHollows()) heard(c, Texts.plain(message)); });
        Entities.watch(() -> c.hollows && Mining.inHollows(), () -> { }, HollowsMap::name);
        if (Edition.FULL) HollowsScan.register(c);
    }

    // ---- como se fica sabendo

    /** O mesmo lobby de antes traz de volta o que já se achou nele. */
    private static void lobby() {
        String now = HollowsFinds.lobby(SkyBlock.board());
        if (now.isEmpty() || now.equals(lobby)) return;
        // O placar pode ter mostrado o servidor de antes por um instante: o que é de um lobby não passa para o outro
        if (!lobby.isEmpty()) {
            finds = new HollowsFinds();
            goal = null;
            HollowsScan.restart();
        }
        lobby = now;
        HollowsFinds before = lobbies.get(lobby);
        if (before != null) {
            finds.all().forEach(f -> before.add(f.place(), f.x(), f.y(), f.z(), f.sure()));
            finds = before;
        }
        if (lobbies.size() >= MOST_LOBBIES) lobbies.clear();
        lobbies.put(lobby, finds);
    }

    private static void heard(Config c, String message) {
        Vec3 me = me();
        add(HollowsPlace.heard(message), me.x, me.y, me.z, Sure.SEEN);
        if (!c.hollowsChat) return;
        for (HollowsPlace p : finds.read(message)) told(p);
    }

    /** Um nome em cima da cabeça. Sem a busca ligada, só de quem o jogador vê. */
    private static void name(Entity e) {
        if (!e.hasCustomName()) return;
        String name = Texts.plain(e.getCustomName());
        HollowsPlace place = HollowsPlace.named(name);
        if (place == null || finds.exact(place) || !HollowsScan.on() && !Entities.sight(e)) return;
        int[] off = place == HollowsPlace.DIVAN ? KEEPERS.get(name.substring(name.lastIndexOf(' ') + 1)) : new int[2];
        if (off != null) found(place, e.getX() + off[0], e.getY(), e.getZ() + off[1]);
    }

    /** O ponto que a Wishing Compass achou, usada de onde o jogador está. */
    static void compass(double x, double y, double z) {
        if (HollowsFinds.nucleus(x, z)) return;
        Vec3 me = me();
        boolean key = false;
        for (var item : Minecraft.getInstance().player.getInventory().getNonEquipmentItems()) key |= SkyBlockItem.id(item).equals("JUNGLE_KEY");
        boolean scent = SkyBlock.tab().lines().stream().anyMatch(l -> l.strip().startsWith("King's Scent"));
        add(HollowsPlace.compass(me.x, me.y, me.z, key, scent), x, y, z, Sure.EXACT);
    }

    /** Um lugar achado sem o jogador estar nele: o mod avisa. */
    static void found(HollowsPlace place, double x, double y, double z) { if (add(place, x, y, z, Sure.EXACT)) told(place); }

    private static void told(HollowsPlace place) { Alerts.quiet(t("Achado: ", "Found: ") + place.title); }

    private static boolean add(HollowsPlace place, double x, double y, double z, Sure sure) {
        if (place == null || !finds.add(place, x, y, z, sure)) return false;
        if (sure != Sure.TOLD && PaivaPack.config().hollowsTell && PartyChat.inParty()) PartyChat.tell(HollowsFinds.say(List.of(finds.of(place, x, y, z))));
        return true;
    }

    // ---- o que a tela /hollows usa

    public static HollowsFinds finds() { return finds; }

    public static Find goal() { return goal; }

    /** Põe a linha até este lugar; o mesmo de novo tira. */
    public static void go(Find find) { goal = find == null || find.equals(goal) ? null : find; }

    static boolean knows(HollowsPlace place) { return finds.exact(place); }

    private static Vec3 me() { return Minecraft.getInstance().player.position(); }

    // ---- no mundo e no painel

    private static boolean shown(Config c, HollowsPlace p) { return c.hollowsOthers || !p.crystal.isEmpty(); }

    private static void draw(Config c) {
        Vec3 me = Lead.player();
        if (c.hollowsMarks) for (Find f : finds.all()) {
            if (shown(c, f.place()) && !f.equals(goal) && f.far(me.x, me.y, me.z) > NEAR) Draw.place(Kind.MINE_PLACE, at(f), f.place().color, f.place().title);
        }
        if (goal == null) return;
        Draw.place(Kind.MINE_PLACE, at(goal), goal.place().color, goal.place().title);
        Draw.line(Kind.WAY, me, Vec3.atCenterOf(at(goal)), goal.place().color, 2);
    }

    private static BlockPos at(Find f) { return BlockPos.containing(f.x(), f.y(), f.z()); }

    private static List<Find> seen() {
        Config c = PaivaPack.config();
        return finds.all().stream().filter(f -> shown(c, f.place())).toList();
    }

    private static List<Row> list() {
        if (!Mining.inHollows()) return List.of();
        List<Find> all = seen();
        if (all.isEmpty()) return List.of(Row.text(t("Os lugares aparecem ao andar", "Places appear as you explore")));
        Vec3 me = me();
        List<Row> rows = new ArrayList<>();
        for (Find f : all) rows.add(Row.of(rows.size() + 1 + "  " + f.place().title, Math.round(f.far(me.x, me.y, me.z)) + "m", f.place().color));
        return rows;
    }

    @Override
    boolean here() { return Mining.inHollows(); }

    @Override
    double across(double x) { return Hollows.map(x); }

    @Override
    double down(double z) { return Hollows.map(z); }

    @Override
    Iterable<double[]> points() { return seen().stream().map(f -> new double[] {Hollows.map(f.x()), Hollows.map(f.z())}).toList(); }

    @Override
    void ground(Ink ink, float x, float y, float size) {
        ink.rect(x + size / 2, y, 1, size, Colors.argb(0.2, Colors.WHITE));
        ink.rect(x, y + size / 2, size, 1, Colors.argb(0.2, Colors.WHITE));
        float core = size / 8;
        ink.round(x + size / 2 - core / 2, y + size / 2 - core / 2, core, core, core, Colors.argb(0.35, Colors.MOON));
    }
}
