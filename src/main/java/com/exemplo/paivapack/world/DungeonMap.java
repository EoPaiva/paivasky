package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.DoorWay;
import com.exemplo.paivapack.core.DungeonGrid;
import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Mark;
import com.exemplo.paivapack.core.DungeonRun;
import com.exemplo.paivapack.core.DungeonText;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.core.MapLook;
import com.exemplo.paivapack.core.MapSample;
import com.exemplo.paivapack.core.MapShapes;
import com.exemplo.paivapack.core.NextRoom;
import com.exemplo.paivapack.core.Party;
import com.exemplo.paivapack.core.Replay;
import com.exemplo.paivapack.core.RoomBook;
import com.exemplo.paivapack.core.RoomProgress;
import com.exemplo.paivapack.core.RunLog;
import com.exemplo.paivapack.core.SecretHunt;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.core.TeamPlan;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.HudEditor;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.hud.Sheet;
import com.exemplo.paivapack.inventory.MenuHelp;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.Vec3;

/**
 * O mapa que o jogador carrega na dungeon, redesenhado sem fundo: salas, portas, sinais, secrets e o rosto de cada um.
 * Mostra só o que o servidor já pôs nele; sala que ninguém achou continua fora.
 */
public final class DungeonMap extends Panel {
    private static final int EVERY = 5;
    private static final int POINTS = 128;
    private static final float SIZE = 200;
    private static final float ABOVE = 6;
    private static final int SLOT = 8;
    private static final float FACE = 13;
    private static final byte PUZZLE = 66;
    /** Com um destes na mão o jogador está escolhendo para quem pular. */
    private static final Set<String> LEAPS = Set.of("SPIRIT_LEAP", "INFINITE_SPIRIT_LEAP", "HAUNT_ABILITY");

    private record Mate(String name, int color, PlayerSkin skin) { }

    /** Alguém no mapa: o ponto e para onde olha, em graus. */
    private record Person(Mate mate, boolean me, float x, float y, float turn) { }

    /** De um ponto do mapa para a tela. */
    private record View(float midX, float midY, float atX, float atY, float unit, float cos, float sin) implements GridPaint.Spot {
        @Override
        public float[] at(float px, float py) {
            float dx = (px - midX) * unit;
            float dy = (py - midY) * unit;
            return new float[] {atX + dx * cos - dy * sin, atY + dx * sin + dy * cos};
        }
    }

    private final Ink over = new Ink();
    private final Map<DungeonRooms.Room, String> found = new HashMap<>();
    private DungeonGrid grid;
    /** O mapa completado com o que ainda não foi descoberto; o mesmo de cima se nada disso está ligado. */
    private DungeonGrid whole;
    private int scanned;
    /** O nome de cada sala do mapa completo, para não procurar a cada quadro. */
    private final Map<DungeonGrid.Room, String> names = new IdentityHashMap<>();
    private List<MapShapes.Shape> shapes = List.of();
    private List<Mate> mates = List.of();
    private int hash;
    private int known;
    private boolean changed;
    private int ticks;
    private final RoomProgress progress = new RoomProgress();
    private static NextRoom next;
    /** A corrida de agora, para assistir depois; nula fora dela. */
    private static Replay tape;
    /** A melhor corrida deste andar, para comparar as salas prontas; nula se nenhuma tem replay. */
    private static Replay best;
    /** O quadrado de cada companheiro que aparece no mapa, pelo nome. */
    private static Map<String, Cell> places = Map.of();
    private static DungeonGrid shown;
    /** O quadrado de cada um do grupo pelo nome, com o jogador; vazio enquanto o mapa não diz quem é quem. */
    private static Map<String, Cell> party = Map.of();
    private static final TeamPlan plan = new TeamPlan();
    /** As salas que o plano deu ao jogador, na ordem. */
    private static List<DungeonGrid.Room> mine = List.of();
    /** Mais salas do que isto no mapa só confundem. */
    private static final int AHEAD = 3;
    private static DungeonMap only;
    private int taped;
    /** O canto do mapa na tela, o lado dele e quantos pixels tem um ponto, sem a aproximação. */
    private float x;
    private float y;
    private float side;
    private float unit;
    /** Com o mapa em movimento: as salas prontas, desenhadas a partir do zero, e o que se escreve nelas. */
    private final Ink base = new Ink();
    private final Ink marks = new Ink();

    /** Quantos mobs com estrela vivos há na sala do jogador, e a conta em andamento. */
    private int stars;
    private int counting;

    private DungeonMap() {
        super("mapa", "Mapa", "Map", Stack.Side.RIGHT, () -> PaivaPack.config().dungeonMap,
                () -> !showing() ? List.of() : List.of(Row.text(DungeonRooms.here() == null ? " " : DungeonRooms.here().name())),
                () -> List.of(Row.text("Altar-6")));
    }

    public static void register() {
        DungeonMap map = new DungeonMap();
        only = map;
        DungeonRooms.need(() -> PaivaPack.config().dungeonMap);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (++map.ticks % EVERY == 0 && (PaivaPack.config().dungeonMap || PaivaPack.config().roomAlerts || PaivaPack.config().nextRoom || PaivaPack.config().teamPlan || PaivaPack.config().runReplay || PaivaPack.config().leapAdvice || PaivaPack.config().secretHunt || PaivaPack.config().dungeonDoors || PaivaPack.config().doorRoute || PaivaPack.config().runTeam || PaivaPack.config().bloodRusher || PaivaPack.config().clearMode || PaivaPack.config().clearFirst || AheadScan.on())) map.read(mc);
        });
        SkyBlock.onLeave(() -> {
            next = null;
            tape = null;
            shown = null;
            places = Map.of();
            party = Map.of();
            mine = List.of();
            plan.clear();
            map.found.clear();
            map.progress.clear();
            map.mates = List.of();
            map.grid = map.whole = null;
            map.shapes = List.of();
            map.hash = 0;
        });
        // O texto muda na hora em que o secret é pego; o resto é lido quatro vezes por segundo
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            String now = overlay && SkyBlock.inDungeon() && !Dungeon.run.inBoss() ? DungeonText.secrets(Texts.plain(message)) : null;
            if (now != null) map.count(now);
        });
        Entities.watch(() -> minds() && SkyBlock.inDungeon() && !Dungeon.run.inBoss(), () -> map.counting = 0, map::star, () -> map.stars = map.counting);
        Hud.add(map);
    }

    private static MapItemSavedData data() {
        Minecraft mc = Minecraft.getInstance();
        if (!SkyBlock.inDungeon() || Dungeon.run.inBoss() || mc.player == null) return null;
        return MapItem.getSavedData(mc.player.getInventory().getItem(SLOT), mc.level);
    }

    @Override
    protected boolean moved() {
        boolean now = changed;
        changed = false;
        return now;
    }

    /** Quatro vezes por segundo, mesmo com o painel desligado: os avisos de sala também precisam. */
    private void read(Minecraft mc) {
        MapItemSavedData map = data();
        next = null;
        if (AheadScan.on() && SkyBlock.inDungeon() && mc.player != null) findMates();
        if (map == null) {
            if (grid == null || Dungeon.run.inBoss() || !SkyBlock.inDungeon()) complete(); // o mapa ainda não veio
            return;
        }
        if (!AheadScan.on()) findMates();
        DungeonRooms.Room here = DungeonRooms.here();
        String secrets = Activity.roomSecrets();
        // O texto do jogo demora a trocar de sala: só vale se o total for o desta
        if (here != null && secrets.endsWith("/" + here.data.secrets())) found.put(here, secrets);
        int rooms = 31 * DungeonRooms.count() + found.hashCode();
        int now = Arrays.hashCode(map.colors);
        if (now == hash && rooms == known && scanned == AheadScan.version()) {
            place(map);
            guide(mc);
            film(mc, map);
            tell(mc);
            return;
        }
        if (now != hash) {
            grid = DungeonGrid.of(map.colors, POINTS);
            shapes = grid == null ? MapShapes.of(map.colors, POINTS) : List.of();
        }
        hash = now;
        known = rooms;
        complete();
        changed = true;
        place(map);
        guide(mc);
        film(mc, map);
        tell(mc);
    }

    private void complete() {
        if (scanned == AheadScan.version() && grid == null) return;
        scanned = AheadScan.version();
        whole = AheadScan.on() && !Dungeon.run.inBoss() && SkyBlock.inDungeon() ? AheadScan.map().with(grid) : grid;
        names.clear();
        if (whole != null) for (DungeonGrid.Room r : whole.rooms()) names.put(r, AheadScan.map().name(r.cells().getFirst()));
        changed = true;
    }

    /** Se há algum mapa para mostrar: o do jogo, ou o que já dá para ver antes dele. */
    private static boolean showing() { return data() != null || Edition.FULL && PaivaPack.config().dungeonAhead && doors() != null; }

    /** O mapa com as portas que ninguém descobriu ainda, para quem ligou isso; nulo sem mapa nenhum. */
    public static DungeonGrid doors() { return only == null || Dungeon.run.inBoss() || !SkyBlock.inDungeon() ? null : AheadScan.on() ? only.whole : only.grid; }

    private void place(MapItemSavedData map) {
        shown = grid;
        Map<String, Cell> now = new LinkedHashMap<>();
        int other = 1;
        for (MapDecoration d : map.getDecorations()) {
            if (grid == null || d.type().equals(MapDecorationTypes.FRAME)) continue;
            now.put(other < mates.size() ? mates.get(other).name : "" + other, grid.at(d.x() / 2F + 64, d.y() / 2F + 64));
            other++;
        }
        places = now;
        party = Map.of();
        mine = List.of();
        if (grid == null || mates.isEmpty()) return;
        Map<String, Cell> team = new LinkedHashMap<>();
        Map<String, Integer> colors = new HashMap<>();
        var me = Minecraft.getInstance().player;
        team.put(mates.getFirst().name, DungeonGrid.cell(me.getX(), me.getZ()));
        now.forEach((name, cell) -> { if (!name.matches("\\d")) team.put(name, cell); });
        for (Mate m : mates) colors.put(m.name, m.color);
        RunTeam.map(grid, team, colors);
        party = team;
        share();
    }

    /** Sozinho não há o que dividir: vale a sala mais perto. */
    private void share() {
        if (!planning()) return;
        plan.update(grid, party);
        mine = plan.next(grid, mates.getFirst().name, party);
    }

    private static boolean planning() { return PaivaPack.config().teamPlan && party.size() > 1 && Dungeon.run.running() && !Dungeon.run.inBoss(); }

    /** O caminho até a primeira sala que o plano deu ao jogador; nulo sem plano. */
    static NextRoom planned(DungeonGrid grid, Cell me) { return mine.isEmpty() ? null : NextRoom.to(grid, me, mine.getFirst().cells().getFirst()); }

    /** "Ana: Altar, Cages" para cada um, com a cor da classe; vazio sem plano. */
    public static Map<String, String> plans() {
        Map<String, String> all = new LinkedHashMap<>();
        if (only == null || only.grid == null || !planning()) return all;
        for (String name : plan.all().keySet()) {
            DungeonGrid.Room here = only.grid.rooms().stream().filter(r -> party.get(name) != null && r.cells().contains(party.get(name))).findFirst().orElse(null);
            List<String> rooms = new ArrayList<>();
            if (here != null && plan.all().get(name).contains(here)) rooms.add(label(here));
            plan.next(only.grid, name, party).forEach(r -> rooms.add(label(r)));
            all.put(name, rooms.isEmpty() ? t("livre", "free") : TeamPlan.list(rooms));
        }
        return all;
    }

    public static int color(String name) { return only == null ? Colors.WHITE : only.mates.stream().filter(m -> m.name.equals(name)).mapToInt(m -> m.color).findFirst().orElse(Colors.WHITE); }

    /** As salas do jogador depois da próxima, ou nulo. */
    static String later() { return next == null || mine.size() < 2 ? null : TeamPlan.list(mine.stream().skip(1).limit(AHEAD - 1).map(DungeonMap::label).toList()); }

    /**
     * Onde está um companheiro, para o menu de pulo.
     *
     * @param room a sala, ou nulo se ela ainda não foi reconhecida
     * @param best se pular nele deixa o jogador mais perto de uma sala livre do que andar
     * @param doors quantas portas há de lá até essa sala, ou -1 se não há nenhuma livre
     */
    public record Where(String room, boolean best, int doors) { }

    /** Vazio fora da dungeon, no boss ou enquanto o mapa não tem a entrada. */
    public static Map<String, Where> leaps() {
        Minecraft mc = Minecraft.getInstance();
        if (shown == null || places.isEmpty() || Dungeon.run.inBoss() || !SkyBlock.inDungeon()) return Map.of();
        List<Cell> team = List.copyOf(places.values());
        int best = NextRoom.leap(shown, DungeonGrid.cell(mc.player.getX(), mc.player.getZ()), team);
        Map<String, Where> all = new HashMap<>();
        int i = 0;
        for (Map.Entry<String, Cell> e : places.entrySet()) {
            DungeonRooms.Room seen = DungeonRooms.at(e.getValue().col(), e.getValue().row());
            NextRoom next = NextRoom.near(shown, e.getValue(), team);
            all.put(e.getKey(), new Where(seen == null ? null : RoomBook.name(seen.name()), i++ == best, next == null ? -1 : next.doors()));
        }
        return all;
    }

    /** Anota o mapa e onde cada um está. */
    private void film(Minecraft mc, MapItemSavedData map) {
        if (grid == null || !PaivaPack.config().runReplay || !Dungeon.run.running()) return;
        long time = Dungeon.run.time(System.currentTimeMillis());
        if (tape == null) {
            tape = new Replay();
            RunLog.Run fastest = PaivaPack.config().roomPace ? RunReplays.best(Dungeon.run.floor()) : null;
            best = fastest == null ? null : RunReplays.of(fastest);
            taped = 0;
        }
        if (taped != hash) {
            taped = hash;
            tape.scene(time, grid);
        }
        for (DungeonGrid.Room r : grid.rooms()) {
            Cell first = r.cells().getFirst();
            DungeonRooms.Room seen = tape.name(first) == null ? seen(r) : null;
            if (seen != null) for (Cell c : r.cells()) tape.name(c, seen.name());
        }
        List<Replay.Person> people = new ArrayList<>();
        for (Mate m : mates) people.add(new Replay.Person(m.name, m.color));
        float[][] points = new float[people.size()][];
        int other = 1;
        for (MapDecoration d : map.getDecorations()) {
            boolean me = d.type().equals(MapDecorationTypes.FRAME);
            int who = me ? 0 : other++;
            if (who >= points.length) continue;
            points[who] = me ? new float[] {grid.x(mc.player.getX()), grid.y(mc.player.getZ())} : new float[] {d.x() / 2F + 64, d.y() / 2F + 64};
        }
        tape.frame(time, people, Arrays.asList(points));
    }

    /** Quantas salas estão prontas agora e quantas estavam nesta hora da melhor corrida. */
    static Row pace() {
        if (tape == null || best == null || tape.scenes().isEmpty() || !Dungeon.run.running() || !PaivaPack.config().roomPace) return null;
        long time = Dungeon.run.time(System.currentTimeMillis());
        if (time > best.length()) return null; // a melhor já estava no boss
        int now = tape.done(time);
        int then = best.done(time);
        return Row.of(t("Salas prontas", "Rooms done"), now + t(", na melhor ", ", in your best ") + then, now > then ? Colors.READY : now < then ? Colors.DANGER : Colors.WHITE);
    }

    /** O mapa de agora; nulo fora da dungeon, no boss ou antes de a entrada aparecer nele. */
    /** Se já não há mobs para matar neste quadrado. Sem o mapa não dá para saber, e vale que sim. */
    public static boolean cleared(int col, int row) {
        DungeonGrid grid = grid();
        if (grid == null) return false; // sem mapa não se sabe, e na dúvida nada é mostrado
        Cell at = new Cell(col, row);
        for (DungeonGrid.Room r : grid.rooms()) if (r.cells().contains(at)) return r.color() == DungeonGrid.ENTRANCE || only.progress.clean(r);
        return false;
    }

    /** O mapa que está na tela, com o que o jogador ligou para ver antes da hora. */
    static DungeonGrid seen() { return Edition.FULL && PaivaPack.config().dungeonAhead ? doors() : grid(); }

    /** Quantas chaves faltam até a sala do sangue; negativo quando não se sabe ou ela já abriu. */
    public static int keysToBlood() { return DungeonDoors.blood() == null ? -1 : DungeonDoors.blood().keys(); }

    /** Os quadrados em que estão os outros do time. */
    static List<Cell> team() { return List.copyOf(places.values()); }

    static DungeonGrid grid() { return only == null || Dungeon.run.inBoss() || !SkyBlock.inDungeon() ? null : only.grid; }

    /** Onde buscar os secrets que faltam: "Altar 2, Cages 1", ou vazio. */
    static String hunt(int need) {
        DungeonMap map = only;
        Minecraft mc = Minecraft.getInstance();
        if (map == null || map.grid == null || Dungeon.run.inBoss() || mc.player == null) return "";
        Cell me = DungeonGrid.cell(mc.player.getX(), mc.player.getZ());
        List<SecretHunt.Place> all = new ArrayList<>();
        for (DungeonGrid.Room r : map.grid.rooms()) {
            DungeonRooms.Room seen = r.mark() == Mark.DONE ? seen(r) : null;
            if (seen == null) continue;
            String count = map.found.get(seen);
            int got = count == null ? 0 : Digits.whole(count.substring(0, count.indexOf('/')));
            all.add(new SecretHunt.Place(RoomBook.name(seen.name()), seen.data.secrets() - got, NextRoom.doors(map.grid, me, r)));
        }
        return SecretHunt.text(SecretHunt.pick(all, need));
    }

    /** A corrida que acabou, uma vez só; nulo se não deu para gravar. */
    static Replay take() {
        Replay done = tape;
        tape = null;
        return done == null || done.empty() ? null : done;
    }

    /** A sala aberta mais perto em que ninguém está. */
    private void guide(Minecraft mc) {
        if (grid == null || !PaivaPack.config().nextRoom || !Dungeon.run.started()) return;
        next = NextRoom.of(grid, DungeonGrid.cell(mc.player.getX(), mc.player.getZ()), List.copyOf(places.values()), r -> {
            DungeonRooms.Room seen = BloodRush.clearing() ? null : seen(r);
            return seen != null && seen.data.secrets() > 0 && !(seen.data.secrets() + "/" + seen.data.secrets()).equals(found.get(seen));
        });
        Cell me = DungeonGrid.cell(mc.player.getX(), mc.player.getZ());
        NextRoom planned = next == null ? null : planned(grid, me); // dentro de uma sala por limpar, ela vem antes
        if (planned != null) next = planned;
    }

    /** A sala reconhecida pelos blocos, se o jogador já chegou perto dela. */
    private static DungeonRooms.Room seen(DungeonGrid.Room r) {
        for (Cell c : r.cells()) {
            DungeonRooms.Room seen = DungeonRooms.at(c.col(), c.row());
            if (seen != null) return seen;
        }
        return null;
    }

    /** Para o painel da dungeon: "Altar, 2 portas", ou nulo. */
    static String nextRoom() {
        NextRoom to = next;
        if (to == null) return null;
        return label(to.room()) + ", " + to.doors() + (to.doors() == 1 ? t(" porta", " door") : t(" portas", " doors"));
    }

    /** O nome da sala, ou o que ela é enquanto ninguém chegou perto. */
    private static String label(DungeonGrid.Room room) {
        DungeonRooms.Room seen = seen(room);
        return seen != null ? RoomBook.name(seen.name()) : switch (room.color()) {
            case 66 -> t("enigma", "puzzle");
            case 62 -> t("armadilha", "trap");
            case 74 -> t("miniboss", "miniboss");
            default -> room.mark() == Mark.CLOSED ? t("sala nova", "new room") : t("sala aberta", "open room");
        };
    }

    /** Um mob com estrela, vivo, na sala do jogador. */
    private void star(Entity e) { if (grid != null && e instanceof ArmorStand && DungeonText.starred(Entities.name(e)) && withMe(e.getX(), e.getZ())) counting++; }

    /** Se este lugar é da mesma sala em que o jogador está. */
    static boolean withMe(double x, double z) {
        Cell its = DungeonGrid.cell(x, z);
        Cell here = DungeonGrid.cell(Minecraft.getInstance().player.getX(), Minecraft.getInstance().player.getZ());
        if (here.equals(its)) return true;
        DungeonGrid grid = seen();
        if (grid != null) for (DungeonGrid.Room r : grid.rooms()) if (r.cells().contains(here)) return r.cells().contains(its);
        DungeonRooms.Room room = DungeonRooms.here();
        return room != null && DungeonRooms.at(its.col(), its.row()) == room;
    }

    /** Saber na hora que a sala ficou limpa serve aos avisos e à rota que espera por isso. */
    private static boolean minds() {
        Config c = PaivaPack.config();
        return c.roomAlerts || c.routeAfterClear && (c.secretRoute || c.allSecrets) || c.clearFirst || c.clearMode;
    }

    private void count(String secrets) {
        Minecraft mc = Minecraft.getInstance();
        if (grid == null || !minds() || mc.player == null) return;
        DungeonRooms.Room seen = DungeonRooms.here();
        tell(progress.secrets(grid, DungeonGrid.cell(mc.player.getX(), mc.player.getZ()), secrets, seen == null ? 0 : seen.data.secrets(), System.currentTimeMillis()), secrets);
    }

    private void tell(Minecraft mc) {
        if (grid == null || !minds()) return;
        Cell here = DungeonGrid.cell(mc.player.getX(), mc.player.getZ());
        long now = System.currentTimeMillis();
        count(Activity.roomSecrets());
        tell(progress.stars(grid, here, DungeonRun.cleared(SkyBlock.board()), stars, now), Activity.roomSecrets());
        tell(progress.map(grid, here, now), Activity.roomSecrets());
    }

    private void tell(RoomProgress.Told told, String secrets) {
        if (told == null || !PaivaPack.config().roomAlerts) return;
        DungeonRooms.Room seen = seen(told.room());
        List<String> parts = new ArrayList<>();
        if (seen != null) parts.add(RoomBook.name(seen.name()));
        if (told.news() == RoomProgress.News.SECRETS) {
            parts.add(progress.clean(told.room()) ? t("tudo pronto", "all done") : t("falta limpar a sala", "the room is not cleared yet"));
            Alerts.show(t("Segredos completos", "Secrets complete"), String.join(", ", parts), Colors.READY, 1.6F);
            return;
        }
        String got = seen == null ? "" : found.getOrDefault(seen, "0/" + seen.data.secrets());
        int left = seen == null || seen.data.secrets() == 0 ? 0 : seen.data.secrets() - Digits.whole(got.substring(0, got.indexOf('/')));
        if (progress.complete(told.room())) parts.add(t("tudo pronto", "all done"));
        else if (left > 0) parts.add(left == 1 ? t("falta 1 secret", "1 secret left") : t("faltam " + left + " secrets", left + " secrets left"));
        Alerts.show(t("Sala limpa", "Room cleared"), String.join(", ", parts), Colors.WHITE, 1);
    }

    /** O jogador e depois os outros, na ordem da lista do Tab, que é a ordem das marcas no mapa. */
    private void findMates() {
        Minecraft mc = Minecraft.getInstance();
        String me = mc.player.getGameProfile().name();
        List<Mate> now = new ArrayList<>();
        now.add(new Mate(me, Colors.WHITE, mc.player.getSkin()));
        for (Map.Entry<String, String> e : Party.classes(SkyBlock.tab().lines()).entrySet()) {
            int color = MenuHelp.color(e.getValue());
            if (e.getKey().equals(me)) {
                now.set(0, new Mate(me, color, mc.player.getSkin()));
                continue;
            }
            PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(e.getKey());
            now.add(new Mate(e.getKey(), color, info == null ? null : info.getSkin()));
        }
        mates = now;
    }

    private static MapLook map() { return PaivaPack.config().map; }

    @Override
    protected float extra() { return SIZE * (float) map().size + ABOVE; }

    @Override
    protected boolean skips(Row row) { return !map().here; }

    @Override
    protected boolean named() { return false; }

    /** No editor, fora da dungeon, um mapa de mentira mostra como ficam os ajustes. */
    private static boolean sample() { return Minecraft.getInstance().gui.screen() instanceof HudEditor && data() == null; }

    private DungeonGrid drawn() { return sample() ? MapSample.grid() : Edition.FULL && PaivaPack.config().dungeonAhead && whole != null ? whole : grid; }

    private static Type letters(float u) { return Style.LABEL.at(u * (float) (map().size * map().textSize)); }

    @Override
    protected void drawExtra(Ink ink, float left, float top, float u) {
        MapLook look = map();
        x = left;
        y = top + ABOVE * u;
        side = SIZE * (float) look.size * u;
        unit = side / POINTS;
        if (look.back > 0) ink.round(x, y, side, side, 4 * unit, Colors.argb(look.back, look.color(MapLook.Part.BACK)));
        if (look.frame > 0) ink.ring(x, y, side, side, 4 * unit, Math.max(1, Math.round((float) look.frame * u)), Colors.argb(0.7, look.color(MapLook.Part.FRAME)));
        DungeonGrid grid = drawn();
        if (grid == null) {
            GridPaint plain = new GridPaint(ink, x, y, unit, null);
            for (MapShapes.Shape s : shapes) plain.block(s.x(), s.y(), s.w(), s.h(), 0, Colors.argb(0.92, MapColor.getColorFromPackedId(s.color()) & 0xFFFFFF));
        } else if (look.moves()) {
            base.start();
            new GridPaint(base, 0, 0, unit * (float) look.zoom, grid).blocks();
        } else {
            new GridPaint(ink, x, y, unit, grid).all(letters(u), this::text);
        }
    }

    /** O nome da sala e quantos secrets ela tem, ou quantos já foram achados nela. */
    private String text(DungeonGrid.Room r) {
        MapLook look = map();
        String name = "";
        String count = "";
        if (sample()) {
            String[] fake = MapSample.room(r);
            name = r.mark() == Mark.CLOSED ? "" : fake[0];
            count = fake[1];
        } else {
            DungeonRooms.Room seen = seen(r);
            if (seen != null) {
                name = RoomBook.name(seen.name());
                if (seen.data.secrets() > 0) count = found.getOrDefault(seen, seen.data.secrets() + "");
            } else if (r.color() != DungeonGrid.UNKNOWN && Edition.FULL && PaivaPack.config().dungeonAhead) {
                String ahead = names.getOrDefault(r, "");
                name = ahead.isEmpty() ? "" : RoomBook.name(ahead);
                int secrets = ahead.isEmpty() ? 0 : DungeonRooms.data().count(ahead);
                if (secrets > 0) count = secrets + "";
            }
        }
        if (look.puzzleNames && !look.roomNames && r.color() == PUZZLE && r.mark() != Mark.PERFECT && !name.isEmpty()) return name.replace(' ', '\n');
        if (!look.secrets || r.mark() == Mark.PERFECT || r.mark() == Mark.FAILED) count = "";
        if (!look.roomNames || name.isEmpty()) return !count.isEmpty() ? count : look.questions && r.mark() == Mark.CLOSED && r.color() == DungeonGrid.UNKNOWN ? "?" : "";
        return name.replace(' ', '\n') + (count.isEmpty() ? "" : "\n" + count);
    }

    // ---- as pessoas andam a cada quadro; o resto do desenho fica pronto

    private List<Person> people(Minecraft mc, DungeonGrid grid) {
        List<Person> all = new ArrayList<>();
        if (sample()) {
            PlayerSkin skin = mc.player.getSkin();
            all.add(new Person(new Mate(mc.player.getGameProfile().name(), Colors.WHITE, skin), true, 33, 30, 215));
            all.add(new Person(new Mate("Ana", MenuHelp.color("Healer"), skin), false, 73, 44, 130));
            all.add(new Person(new Mate("Bia", MenuHelp.color("Archer"), skin), false, 14, 74, 270));
            return all;
        }
        MapItemSavedData map = data();
        if (map == null || this.grid == null && grid != null) {
            // Antes do mapa do jogo só dá para saber onde está quem o jogo já desenha
            for (Mate m : mates) {
                Player near = grid == null ? null : m == mates.getFirst() ? mc.player : named(mc, m.name);
                if (near == null) continue;
                float delta = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
                Vec3 at = near.getPosition(delta);
                all.add(new Person(m, near == mc.player, grid.x(at.x), grid.y(at.z), near.getViewYRot(delta)));
            }
            return all;
        }
        if (mates.isEmpty()) return all;
        int other = 1;
        for (MapDecoration d : map.getDecorations()) {
            boolean me = d.type().equals(MapDecorationTypes.FRAME);
            Mate mate = me ? mates.getFirst() : other < mates.size() ? mates.get(other++) : null;
            float px = d.x() / 2F + 64;
            float py = d.y() / 2F + 64;
            float turn = d.rot() * 22.5F;
            Player near = me ? mc.player : mate == null ? null : named(mc, mate.name);
            if (near != null && grid != null) { // o mapa atualiza aos saltos; quem está perto anda liso
                float delta = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
                Vec3 at = near.getPosition(delta);
                float nx = grid.x(at.x);
                float ny = grid.y(at.z);
                if (Math.hypot(nx - px, ny - py) < 2 * grid.step()) {
                    px = nx;
                    py = ny;
                    turn = near.getViewYRot(delta);
                }
            }
            all.add(new Person(mate, me, px, py, turn));
        }
        return all;
    }

    private View view(List<Person> people) {
        MapLook look = map();
        Person me = look.moves() ? people.stream().filter(Person::me).findFirst().orElse(null) : null;
        boolean centered = me != null && (look.follow || look.zoom > 1);
        double turn = me != null && look.turn ? Math.toRadians(180 - me.turn) : 0;
        return new View(centered ? me.x : POINTS / 2F, centered ? me.y : POINTS / 2F, x + side / 2, y + side / 2, unit * (float) look.zoom, (float) Math.cos(turn), (float) Math.sin(turn));
    }

    @Override
    protected void over(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (unit == 0 || mc.player == null || !sample() && !showing()) return;
        MapLook look = map();
        DungeonGrid grid = drawn();
        List<Person> people = people(mc, grid);
        View view = view(people);
        float u = side / SIZE;
        float opacity = opacity();
        float screen = 1F / mc.getWindow().getGuiScale();
        marks.start();
        marks.fade(opacity);
        ScreenRectangle square = null;
        if (grid != null && look.moves()) {
            square = new ScreenRectangle(Math.round(x * screen), Math.round(y * screen), Math.round(side * screen), Math.round(side * screen));
            g.pose().pushMatrix();
            g.pose().translate(view.atX * screen, view.atY * screen);
            g.pose().rotate((float) Math.atan2(view.sin, view.cos));
            g.pose().translate(-view.midX * view.unit * screen, -view.midY * view.unit * screen);
            base.show(g, square);
            g.pose().popMatrix();
            new GridPaint(marks, 0, 0, view.unit, grid).signs(letters(drawnUnit()), this::text, view);
        }
        if (grid != null && !sample() && DungeonDoors.blood() != null) {
            trail(grid, view, u, DungeonDoors.blood().cells(), Colors.argb(0.5, Colors.DANGER));
            for (DungeonGrid.Door d : DungeonDoors.blood().doors()) dot(grid, view, u, d);
        }
        if (look.path && grid != null) way(grid, view, u);
        marks.show(g, square);
        faces(g, mc, people, view, u, opacity, screen);
    }

    private void faces(GuiGraphicsExtractor g, Minecraft mc, List<Person> people, View view, float u, float opacity, float screen) {
        MapLook look = map();
        boolean names = look.names == MapLook.ALWAYS || look.names == MapLook.LEAPING && LEAPS.contains(SkyBlockItem.id(mc.player.getMainHandItem()));
        float face = Math.max(2, Math.round(FACE * u * (float) look.heads));
        float part = u * (float) look.heads;
        Type small = Style.LABEL.at(u * (float) look.nameSize);
        List<Face> faces = new ArrayList<>();
        over.start();
        over.fade(opacity);
        for (Person p : people) {
            if (!p.me && !look.others) continue;
            float[] at = view.at(p.x, p.y);
            float cx = at[0];
            float cy = at[1];
            if (cx < x || cy < y || cx > x + side || cy > y + side) continue;
            int color = Colors.argb(1, p.mate == null || !look.classColors ? Colors.WHITE : p.mate.color);
            if (look.pointers) {
                double way = Math.toRadians(p.turn) + Math.atan2(view.sin, view.cos);
                float dx = -(float) Math.sin(way);
                float dy = (float) Math.cos(way);
                float edge = face * 0.62F;
                over.line(cx + dx * edge, cy + dy * edge, cx + dx * (edge + 5 * part), cy + dy * (edge + 5 * part), 3 * part, color);
            }
            if (look.faces) {
                float rim = look.rims <= 0 ? 0 : Math.max(1, Math.round(1.6F * part * (float) look.rims));
                over.round(cx - face / 2 - rim, cy - face / 2 - rim, face + 2 * rim, face + 2 * rim, 3 * part, color);
                if (p.mate != null && p.mate.skin != null) faces.add(new Face(p.mate.skin, Math.round(cx - face / 2), Math.round(cy - face / 2)));
            } else {
                over.round(cx - face / 2, cy - face / 2, face, face, face / 2, color);
            }
            if (names && p.mate != null && !p.me) over.shaded(small, p.mate.name, cx - small.width(p.mate.name) / 2, cy + face / 2 + 12 * u * (float) look.nameSize, color);
        }
        over.show(g);
        g.pose().pushMatrix();
        g.pose().scale(screen);
        for (Face f : faces) PlayerFaceExtractor.extractRenderState(g, f.skin, f.x, f.y, (int) face);
        g.pose().popMatrix();
    }

    /** O caminho até a próxima sala, por cima do mapa e por baixo dos rostos. */
    private void way(DungeonGrid grid, View view, float u) {
        DoorWay door = sample() ? null : DungeonDoors.way();
        if (door != null) { // com a chave na mão, a porta vem antes da próxima sala
            float[] end = trail(grid, view, u, door.cells(), Colors.argb(1, Colors.READY));
            float[] at = view.at(grid.x(door.points().getLast()[0]), grid.y(door.points().getLast()[1]));
            marks.line(end[0], end[1], at[0], at[1], Math.max(1.5F, 2 * u), Colors.argb(1, Colors.READY));
            float dot = 6 * u;
            marks.round(at[0] - dot / 2, at[1] - dot / 2, dot, dot, dot / 2, Colors.argb(1, Colors.READY));
            return;
        }
        NextRoom to = sample() ? null : next;
        if (to == null) return;
        int color = Colors.argb(0.9, map().color(MapLook.Part.PATH));
        for (int i = 1; i < Math.min(AHEAD, mine.size()); i++) GridPaint.outline(marks, grid, mine.get(i), view, Math.max(1, 1.2F * u), Colors.argb(0.5 / i, map().color(MapLook.Part.PATH)));
        trail(grid, view, u, to.way(), color);
        GridPaint.outline(marks, grid, to.room(), view, Math.max(1.5F, 1.6F * u), color);
    }

    /** Uma porta trancada no caminho até o sangue. */
    private void dot(DungeonGrid grid, View view, float u, DungeonGrid.Door d) {
        float[] at = view.at(grid.x(d.corner()[0] + 1.5), grid.y(d.corner()[1] + 1.5));
        float size = 6 * u;
        marks.round(at[0] - size / 2, at[1] - size / 2, size, size, size / 2, Colors.argb(0.9, Colors.DANGER));
    }

    /** @return onde a linha acabou */
    private float[] trail(DungeonGrid grid, View view, float u, List<Cell> cells, int color) {
        float[] before = null;
        for (Cell c : cells) {
            float[] at = view.at(grid.left() + c.col() * grid.step() + grid.room() / 2F, grid.top() + c.row() * grid.step() + grid.room() / 2F);
            if (before != null) marks.line(before[0], before[1], at[0], at[1], Math.max(1.5F, 2 * u), color);
            before = at;
        }
        return before;
    }

    @Override
    protected void forget() { PaivaPack.config().map = new MapLook(); }

    @Override
    protected void settings(Sheet to) {
        MapLook m = map();
        to.head(t("Mapa", "Map"))
                .percent(t("Tamanho do mapa", "Map size"), 0.5, 3, () -> m.size, v -> m.size = v)
                .slider(t("Aproximação", "Zoom"), 1, 4, 0.1, () -> m.zoom, v -> m.zoom = v, v -> Sheet.number(v) + "x")
                .toggle(t("Girar com o jogador", "Turn with the player"), () -> m.turn, v -> m.turn = v)
                .toggle(t("Jogador sempre no meio", "Player always centered"), () -> m.follow, v -> m.follow = v)
                .toggle(t("Nome da sala em cima", "Room name on top"), () -> m.here, v -> m.here = v)
                .slider(t("Contorno do mapa", "Map border"), 0, 6, 0.5, () -> m.frame, v -> m.frame = v, Sheet::number)
                .percent(t("Fundo do mapa", "Map background"), 0, 1, () -> m.back, v -> m.back = v);
        to.head(t("Salas", "Rooms"))
                .percent(t("Força das cores", "Color strength"), 0.1, 1, () -> m.rooms, v -> m.rooms = v)
                .percent(t("Salas ainda não abertas", "Rooms not opened yet"), 0.05, 1, () -> m.ahead, v -> m.ahead = v)
                .slider(t("Cantos redondos", "Round corners"), 0, 8, 0.5, () -> m.corners, v -> m.corners = v, Sheet::number)
                .slider(t("Largura das portas", "Door width"), 2, 14, 0.5, () -> m.doors, v -> m.doors = v, Sheet::number)
                .toggle(t("Sinal de sala pronta", "Finished room mark"), () -> m.marks, v -> m.marks = v)
                .toggle(t("Apagar salas prontas", "Dim finished rooms"), () -> m.dimDone, v -> m.dimDone = v)
                .toggle(t("Secrets de cada sala", "Secrets in each room"), () -> m.secrets, v -> m.secrets = v)
                .toggle(t("Nome de cada sala", "Name of each room"), () -> m.roomNames, v -> m.roomNames = v)
                .toggle(t("Salas ainda fechadas", "Rooms still closed"), () -> m.closed, v -> m.closed = v)
                .toggle(t("Caminho da próxima sala", "Path to the next room"), () -> m.path, v -> m.path = v)
                .toggle(t("Caminho até o sangue", "Path to blood"), () -> PaivaPack.config().bloodWay, v -> PaivaPack.config().bloodWay = v)
                .toggle(t("Nome dos enigmas", "Puzzle names"), () -> m.puzzleNames, v -> m.puzzleNames = v)
                .toggle(t("? nas desconhecidas", "? on unknown rooms"), () -> m.questions, v -> m.questions = v)
                .percent(t("Letras das salas", "Room text size"), 0.5, 2.5, () -> m.textSize, v -> m.textSize = v)
                .percent(t("Tamanho dos sinais", "Mark size"), 0.5, 2.5, () -> m.signSize, v -> m.signSize = v);
        to.head(t("Pessoas", "People"))
                .percent(t("Tamanho dos rostos", "Face size"), 0.5, 2.5, () -> m.heads, v -> m.heads = v)
                .toggle(t("Rosto (senão, um ponto)", "Face (otherwise a dot)"), () -> m.faces, v -> m.faces = v)
                .percent(t("Borda dos rostos", "Face border"), 0, 4, () -> m.rims, v -> m.rims = v)
                .toggle(t("Cor da classe", "Class color"), () -> m.classColors, v -> m.classColors = v)
                .toggle(t("Para onde cada um olha", "Where each one looks"), () -> m.pointers, v -> m.pointers = v)
                .toggle(t("Mostrar o time", "Show the team"), () -> m.others, v -> m.others = v)
                .choice(t("Nomes do time", "Team names"), List.of(t("Nunca", "Never"), t("Ao pular", "When leaping"), t("Sempre", "Always")), () -> m.names, v -> m.names = v)
                .percent(t("Letras dos nomes", "Name text size"), 0.5, 2.5, () -> m.nameSize, v -> m.nameSize = v);
        to.head(t("Cores do mapa", "Map colors"));
        for (MapLook.Part part : MapLook.Part.values()) to.color(part.label(), part.normal, () -> m.color(part), v -> m.color(part, v < 0 ? part.normal : v));
    }

    private record Face(PlayerSkin skin, int x, int y) { }

    private static Player named(Minecraft mc, String name) {
        for (Player p : mc.level.players()) if (p.getGameProfile().name().equals(name)) return p;
        return null;
    }
}
