package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Keys;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.DungeonData;
import com.exemplo.paivapack.core.DungeonText;
import com.exemplo.paivapack.core.Guide;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.RoomBook;
import com.exemplo.paivapack.core.RouteRun;
import com.exemplo.paivapack.core.SecretTaker;
import com.exemplo.paivapack.core.Switches;
import com.exemplo.paivapack.core.Walk;
import com.exemplo.paivapack.core.WholeRoute;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.DungeonRooms.Room;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Mostra o caminho até cada secret, um por vez. Não anda nem clica por ele. */
public final class DungeonRoute {
    /** O andamento em uma sala. */
    private static final class Trip {
        final Room room;
        /** Os que faltam: aparecem todos quando a sala não tem rota pronta, ou quando o jogador quer ver todos. */
        final List<DungeonData.Secret> secrets;
        RouteRun run;
        boolean cleared;
        /** Quantos secrets o jogo já contou aqui; -1 antes de dizer. */
        int counted = -1;
        /** Baús e essências que já estavam no lugar: quando somem, alguém pegou. */
        final Set<DungeonData.Secret> present = new HashSet<>();
        final Map<DungeonData.Secret, Boolean> switches = new HashMap<>();
        /** Todos os da sala, também os que já saíram da lista. */
        final List<DungeonData.Secret> all;
        /** A rota gravada pelo jogador segue a ordem que ele escolheu. */
        boolean own;
        boolean planned;
        /** Há quanto tempo o jogador está indo para outro lado. */
        int astray;
        /** Do lugar em que o jogador estava até o secret, e para qual passo foi feito. */
        List<Vec3> way;
        DungeonData.Step wayTo;
        int wayAt;
        Map<DungeonData.Secret, Long> forgets;
        /** Cada parede de superboom, com os blocos em volta dela que já foram vistos inteiros. */
        final Map<BlockPos, Set<BlockPos>> walls = new HashMap<>();
        final Set<BlockPos> opened = new HashSet<>();

        Trip(Room room) {
            this.room = room;
            this.all = DungeonRooms.data().secrets(room.name());
            this.secrets = new ArrayList<>(all);
            for (DungeonData.Secret s : all) if (s.kind().equals("superboom")) watch(new int[] {s.x(), s.y(), s.z()});
        }

        /** O caminho que estava feito não vale mais; o que já foi pego continua pego. */
        void rest() {
            planned = false;
            way = null;
            wayTo = null;
            astray = 0;
        }

        BlockPos world(int[] p) { return room.world(p); }

        int[] inside(BlockPos p) { return room.inside(p); }

        /** Esta parede já foi aberta, com superboom ou com a Dungeonbreaker. Os blocos quebrados voltam; ela continua valendo como aberta. */
        boolean open(int[] p) {
            BlockPos at = world(p);
            return opened.stream().anyMatch(o -> o.distManhattan(at) <= 3);
        }

        /** As paredes que só a rota conhece. */
        void watch() { for (DungeonData.Step s : run.steps()) if (s.tnt() != null) for (int[] p : s.tnt()) watch(p); }

        void watch(int[] p) { walls.computeIfAbsent(world(p), k -> new HashSet<>()); }
    }

    private static final int EVERY = 5;
    /** Um segundo indo para outro lado já é uma escolha. */
    private static final int STRAY = 4;
    /** O caminho a pé é refeito no máximo a cada meio segundo. */
    private static final int AGAIN = 10;
    private static final int LOOK = 5000;
    public static final int SECRET = Colors.READY;
    /** Os outros da sala, enquanto a rota mostra o próximo. */
    private static final int OTHER = 0xB6E3C6;
    public static final int ETHERWARP = 0x8FB8FF;
    public static final int BREAK = 0xFFD58A;
    public static final int CLICK = Colors.WHITE;
    public static final int BOOM = Colors.DANGER;
    public static final int PEARL = 0x5FD0E6;
    private static final Map<Room, Trip> trips = new IdentityHashMap<>();
    private static Trip here;
    private static final Pattern CHARGES = Pattern.compile("Charges: (\\d+)/(\\d+)");
    private static ItemStack read;
    private static int[] charges;
    private static int ticks;
    /** Um item cai um pouco longe do lugar marcado. */
    private static final double ITEM = 5;
    private static final double BAT = 16;
    /** O lugar do morcego só aparece de perto. */
    private static final double BAT_NEAR = 24;
    private static final double EXACT = 1.8;
    /** Os morcegos de enfeite e os do Spirit Sceptre têm menos vida que isto. */
    private static final float SECRET_BAT = 50;
    /** Mais longe, o morcego que some só saiu da vista do jogo. */
    private static final double SEEN_DYING = 40;
    /** O número da sala anterior ainda chega por um tempo depois da porta. */
    private static final int SETTLED = 20;
    /** Quanto esperar por outro sinal depois que o contador sobe. */
    private static final int WHY = 12;
    private static final Map<Bat, Vec3> bats = new IdentityHashMap<>();
    private static int entered;
    private static int took;
    private static int rose;
    private static SecretTaker.Taken clicked;

    private DungeonRoute() { }

    /** Nome da sala atual, ou nulo. */
    public static String room() { return DungeonRooms.here() == null ? null : DungeonRooms.here().name(); }

    /** Os secrets de uma sala que o jogador não pegou. */
    static List<DungeonData.Secret> left(String room) {
        return trips.values().stream().filter(f -> f.room.name().equals(room)).findFirst()
                .map(f -> f.secrets.stream().filter(s -> !s.kind().equals("superboom")).toList()).orElse(List.of());
    }

    /** Andamento da rota, como "2/6", ou nulo se a sala não tem rota. */
    public static String progress() {
        return here == null || here.run == null ? null : Math.min(here.run.found() + 1, here.run.secrets()) + "/" + here.run.secrets();
    }

    /** O lugar do secret que a rota mostra agora, ou nulo. */
    public static BlockPos target() { return here == null || here.run == null || here.run.current() == null ? null : here.world(here.run.current().at()); }

    /** Não falta nenhum secret na sala do jogador. */
    static boolean done() { return here != null && here.room == DungeonRooms.here() && here.cleared; }

    public static boolean finished() { return here != null && (here.cleared || here.run != null && here.run.collected()); }

    public static void register(KeyMapping.Category category) {
        KeyMapping next = Keys.add("proximo", InputConstants.KEY_RIGHT, category);
        KeyMapping back = Keys.add("anterior", InputConstants.KEY_LEFT, category);
        SkyBlock.onLeave(() -> {
            trips.clear();
            bats.clear();
            here = null;
            clicked = null;
            rose = 0;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!on()) {
                here = null;
                return;
            }
            while (next.consumeClick()) move(1);
            while (back.consumeClick()) move(-1);
            if (mc.player == null) return;
            boolean left = DungeonRooms.here() != (here == null ? null : here.room); // saiu da sala: a rota some na hora
            if (++ticks % EVERY != 0 && !left) return;
            enter(mc);
            if (left) {
                entered = ticks;
                rose = 0; // o que subiu era da sala de onde ele saiu
            }
            if (here == null) return;
            look(mc, here);
            walls(mc, here);
            if (rose > 0 && ticks - rose >= WHY) {
                if (rose - took > WHY * 2) done(here, SecretTaker.nearest(here.secrets, here.run, here.inside(mc.player.blockPosition())[0], mc.player.getY(), here.inside(mc.player.blockPosition())[2], ITEM));
                rose = 0;
            }
            double[] at = {mc.player.getX(), mc.player.getY(), mc.player.getZ()};
            int[] in = here.inside(BlockPos.containing(at[0], at[1], at[2]));
            if (here.run != null) {
                if (here.run.near(in[0] + 0.5, at[1], in[2] + 0.5)) {
                    DungeonData.Step last = here.run.last();
                    // O lugar da lista é um pouco diferente do lugar da rota
                    if (!last.type().equals("exit")) here.secrets.removeIf(s -> s.kind().equals(last.type()) && Math.abs(s.x() - last.at()[0]) <= 4 && Math.abs(s.y() - last.at()[1]) <= 4 && Math.abs(s.z() - last.at()[2]) <= 4);
                    here.planned = false;
                }
                follow(mc, here, in);
            }
            here.secrets.removeIf(s -> s.kind().matches("item|bat")
                    && Math.abs(s.x() - in[0]) <= 2 && Math.abs(s.y() - in[1]) <= 2 && Math.abs(s.z() - in[2]) <= 2);
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (level.isClientSide() && here != null && on()) {
                int[] p = here.inside(hit.getBlockPos());
                for (String kind : new String[] {"chest", "wither", "lever", "skull", "place"}) {
                    SecretTaker.Taken taken = SecretTaker.took(here.secrets, here.run, kind, p[0], p[1], p[2], 0.5);
                    if (taken == null) continue;
                    if (kind.equals("chest")) clicked = taken;
                    done(here, taken);
                    break;
                }
            }
            return InteractionResult.PASS; // só olha; o clique segue igual
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (here == null) return;
            if (!overlay) {
                // O clique não valeu: o baú ainda precisa da alavanca
                if (clicked != null && ticks - took < 40 && DungeonText.locked(Texts.plain(message))) {
                    SecretTaker.giveBack(here.secrets, here.run, clicked);
                    clicked = null;
                }
                return;
            }
            String secrets = DungeonText.secrets(Texts.plain(message));
            if (secrets == null || ticks - entered < SETTLED) return;
            String[] n = secrets.split("/");
            int found = Digits.whole(n[0]);
            if (here.counted >= 0 && found > here.counted) rose = ticks;
            here.counted = found;
            here.cleared = found >= Digits.whole(n[1]);
        });
        DungeonRooms.need(() -> PaivaPack.config().secretRoute || PaivaPack.config().allSecrets);
        WorldDrawing.add(DungeonRoute::draw);
        Entities.watch(DungeonRoute::on, () -> { }, e -> { if (e instanceof Bat b && Math.max(b.getHealth(), b.getMaxHealth()) >= SECRET_BAT && b.isAlive()) bats.put(b, b.position()); }, DungeonRoute::bats);
    }

    private static void bats() {
        Vec3 me = Minecraft.getInstance().player.position();
        bats.entrySet().removeIf(b -> {
            if (b.getKey().isAlive() && !b.getKey().isRemoved()) return false;
            if (b.getValue().distanceTo(me) < SEEN_DYING) gone("bat", b.getValue(), BAT);
            return true;
        });
    }

    /** Alguém pegou um item do chão: o jogador ou um companheiro. */
    public static void picked(Entity item) { if (on() && item != null) gone("item", item.position(), ITEM); }

    /** Vale para qualquer sala por onde o jogador já passou. */
    private static void gone(String kind, Vec3 at, double reach) {
        Room room = DungeonRooms.at(at);
        Trip f = room == null ? null : trips.get(room);
        if (f == null) return;
        int[] p = f.inside(BlockPos.containing(at));
        done(f, SecretTaker.took(f.secrets, f.run, kind, p[0], p[1], p[2], reach));
    }

    private static void done(Trip f, SecretTaker.Taken taken) {
        if (taken == null) return;
        if (taken.secret() == null || !Switches.is(taken.secret().kind())) took = ticks; // uma alavanca não sobe o contador
        if (taken.step()) f.planned = false;
        // O baú pode estar trancado: esse espera o contador
        if (f == here && taken.secret() != null && !Switches.is(taken.secret().kind()) && !taken.secret().kind().equals("chest")) OwnSounds.secret();
    }

    /** Baú com a tampa aberta, ou essência que não está mais lá, já foi pego por alguém. */
    private static void look(Minecraft mc, Trip f) {
        if (f.cleared) return;
        for (DungeonData.Secret s : List.copyOf(f.secrets)) {
            boolean opens = Switches.is(s.kind());
            if (!opens && !s.kind().equals("chest") && !s.kind().equals("wither")) continue;
            BlockPos pos = f.world(new int[] {s.x(), s.y(), s.z()});
            if (!mc.level.getChunkSource().hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) continue;
            BlockState state = mc.level.getBlockState(pos);
            if (opens) {
                // Puxada por um companheiro: mudou desde que apareceu. A caveira some de um lugar e aparece no outro
                boolean on = state.getBlock() instanceof LeverBlock ? state.getValue(LeverBlock.POWERED) : state.isAir();
                Boolean was = f.switches.putIfAbsent(s, on);
                if (was != null && was != on && !s.kind().equals("plate")) done(f, SecretTaker.took(f.secrets, f.run, s.kind(), s.x(), s.y(), s.z(), 0.5));
                continue;
            }
            boolean open = mc.level.getBlockEntity(pos) instanceof ChestBlockEntity c && c.getOpenNess(1) > 0;
            if (!state.isAir()) f.present.add(s);
            if (open || state.isAir() && f.present.contains(s)) done(f, SecretTaker.took(f.secrets, f.run, s.kind(), s.x(), s.y(), s.z(), EXACT));
        }
    }

    /** Uma parede abriu quando some um bloco dela, ou encostado nela, que antes estava lá. */
    private static void walls(Minecraft mc, Trip f) {
        for (var wall : f.walls.entrySet()) {
            BlockPos at = wall.getKey();
            if (f.opened.contains(at) || !mc.level.getChunkSource().hasChunk(at.getX() >> 4, at.getZ() >> 4)) continue;
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
                if (!mc.level.getChunkSource().hasChunk(p.getX() >> 4, p.getZ() >> 4)) continue;
                if (mc.level.getBlockState(p).isSolidRender()) wall.getValue().add(p.immutable());
                else if (mc.level.getBlockState(p).isAir() && wall.getValue().contains(p)) {
                    f.opened.add(at);
                    f.wayTo = null; // agora dá para passar
                    break;
                }
            }
        }
    }

    /** As paredes de superboom que ainda estão marcadas nesta sala, para os testes. */
    public static long booms() {
        return here == null ? 0 : here.secrets.stream().filter(s -> s.kind().equals("superboom") && Switches.needed(here.all, here.secrets, s) && !here.open(new int[] {s.x(), s.y(), s.z()})).count();
    }

    /** Quantas vezes a linha troca de lado, para os testes: em zigue-zague são muitas. */
    public static int bends() {
        if (here == null || here.way == null) return -1;
        int count = 0;
        double side = 0;
        for (int i = 2; i < here.way.size(); i++) {
            Vec3 a = here.way.get(i - 1).subtract(here.way.get(i - 2));
            Vec3 b = here.way.get(i).subtract(here.way.get(i - 1));
            double turn = a.x * b.z - a.z * b.x;
            if (Math.abs(turn) < 1e-6) continue;
            if (turn * side < 0) count++;
            side = turn;
        }
        return count;
    }

    /** Os tipos que ainda estão marcados nesta sala, para os testes. */
    public static String left() { return here == null ? "" : String.join(" ", here.secrets.stream().filter(s -> !Switches.is(s.kind()) || Switches.needed(here.all, here.secrets, s)).map(DungeonData.Secret::kind).toList()); }

    private static boolean on() { return (PaivaPack.config().secretRoute || PaivaPack.config().allSecrets) && SkyBlock.inDungeon(); }

    /** As rotas gravadas mudaram. */
    static void reload() { trips.values().forEach(trip -> {
            trip.run = null;
            trip.own = trip.planned = false;
            trip.wayTo = null;
        }); }

    private static void move(int by) {
        if (here == null || here.run == null) return;
        here.run.move(by);
        here.planned = by < 0; // quem voltou quer aquele, e não o melhor
        here.astray = 0;
    }

    /** Escolhe o próximo e acha o caminho a pé até ele. */
    private static void follow(Minecraft mc, Trip f, int[] in) {
        if (!Guides.is(Guide.SECRETS)) {
            f.rest(); // ainda não é a hora dos secrets: a conta é feita quando ela chegar, de onde o jogador estiver
            return;
        }
        if (!PaivaPack.config().secretRoute) return;
        if (PaivaPack.config().routeBest && !f.own) {
            f.astray = f.run.strayed(in[0], in[1], in[2]) ? f.astray + 1 : 0;
            if (!f.planned || f.astray > STRAY) {
                f.run.plan(in[0], in[1], in[2]);
                f.planned = true;
                f.astray = 0;
            }
        }
        DungeonData.Step step = f.run.current();
        if (step == null || step == f.wayTo && ticks - f.wayAt < AGAIN) return;
        if (step == f.wayTo && f.way != null && Lead.off(f.way, mc.player.position()) < 2.5) return;
        f.wayTo = step;
        f.wayAt = ticks;
        f.way = PaivaPack.config().routeBest ? walk(mc, f, step) : null;
    }

    /** A pé até o secret, ou até onde vale a pena entrar no caminho gravado. Nulo se não há como. */
    private static List<Vec3> walk(Minecraft mc, Trip f, DungeonData.Step step) {
        List<Vec3> recorded = new ArrayList<>();
        if (step.path() != null) for (int[] p : step.path()) recorded.add(Vec3.atBottomCenterOf(f.world(p)));
        BlockPos end = f.world(step.at());
        List<Walk.Goal> goals = new ArrayList<>();
        double rest = recorded.isEmpty() ? 0 : recorded.getLast().distanceTo(Vec3.atBottomCenterOf(end));
        for (int i = recorded.size() - 1; i >= 0; i--) {
            BlockPos p = f.world(step.path()[i]);
            goals.add(new Walk.Goal(p.getX(), p.getY(), p.getZ(), rest));
            if (i > 0) rest += recorded.get(i).distanceTo(recorded.get(i - 1));
        }
        boolean walled = step.tnt() != null && !Arrays.stream(step.tnt()).allMatch(f::open);
        // Sem precisar quebrar nem abrir nada, dá para ir direto
        if (!walled && step.mine() == null && step.use() == null) for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int dy = -2; dy <= 1; dy++) {
            goals.add(new Walk.Goal(end.getX() + dx, end.getY() + dy, end.getZ() + dz, Math.abs(dx) + Math.abs(dy) + Math.abs(dz)));
        }
        // Só se sabe onde fica o superboom: leva até ele, e o secret está logo atrás
        if (recorded.isEmpty() && walled) for (int[] p : step.tnt()) for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int dy = -2; dy <= 0; dy++) {
            BlockPos wall = f.world(p);
            goals.add(new Walk.Goal(wall.getX() + dx, wall.getY() + dy, wall.getZ() + dz, Math.abs(dx) + Math.abs(dz) + wall.distManhattan(end)));
        }
        Walk.Blocks blocks = Lead.blocks(mc);
        List<int[]> path = Walk.to(blocks, Lead.feet(mc, blocks), goals, LOOK);
        if (path == null) return null;
        List<double[]> points = Walk.line(Walk.corners(blocks, path));
        int[] last = path.getLast();
        int joined = recorded.size();
        for (int i = 0; i < recorded.size(); i++) if (f.world(step.path()[i]).equals(new BlockPos(last[0], last[1], last[2]))) joined = i + 1;
        for (Vec3 p : recorded.subList(joined, recorded.size())) points.add(new double[] {p.x, p.y + 0.15, p.z});
        points.add(new double[] {end.getX() + 0.5, end.getY() + 0.5, end.getZ() + 0.5});
        return Walk.soften(points).stream().map(p -> new Vec3(p[0], p[1], p[2])).toList();
    }

    private static void enter(Minecraft mc) {
        Room room = DungeonRooms.here();
        Trip before = here;
        here = room == null ? null : trips.computeIfAbsent(room, Trip::new);
        if (here != before && here != null) here.rest(); // de volta a esta sala: a rota sai daqui, só com os que faltam
        if (here == null || here.run != null) return;
        List<DungeonData.Step> own = RouteRecorder.of(room.name());
        if (own != null) {
            here.run = new RouteRun(own);
            here.watch();
            here.own = true;
            return;
        }
        List<List<DungeonData.Step>> routes = DungeonRooms.data().routes(room.name());
        // Nas salas de enigma o baú só existe depois da resposta: a marca dele basta
        if (routes.isEmpty() && (room.name().startsWith("Blaze-Room") || room.name().startsWith("Tic-Tac-Toe"))) return;
        int[] p = here.inside(mc.player.blockPosition());
        List<DungeonData.Step> whole = WholeRoute.of(routes.isEmpty() ? List.of() : DungeonData.nearest(routes, p[0], p[1], p[2]), here.all);
        if (whole.isEmpty()) return;
        here.run = new RouteRun(Switches.into(whole, here.all));
        here.watch();
    }

    // ---- desenho

    private static void draw(Vec3 camera) {
        Trip f = here;
        if (f == null || f.cleared || !on() || !Guides.is(Guide.SECRETS) || RouteRecorder.recording()) return;
        DungeonData.Step step = f.run == null || !PaivaPack.config().secretRoute || f.run.collected() ? null : f.run.current();
        if (PaivaPack.config().allSecrets || f.run == null) {
            for (DungeonData.Secret s : f.secrets) {
                boolean wall = s.kind().equals("superboom");
                if ((wall || Switches.is(s.kind())) && !Switches.needed(f.all, f.secrets, s)) continue;
                if (wall && (f.open(new int[] {s.x(), s.y(), s.z()}) || step != null && marks(step.tnt(), s))) continue;
                if (wall) { // tem a mesma marca da rota, para o jogador poder tirar as duas de uma vez
                    Draw.place(Kind.BOOM, f.world(new int[] {s.x(), s.y(), s.z()}), step == null ? BOOM : OTHER, "superboom");
                    continue;
                }
                if (s.kind().equals("bat") && f.world(new int[] {s.x(), s.y(), s.z()}).distToCenterSqr(camera) > BAT_NEAR * BAT_NEAR) continue;
                long forgets = PaivaPack.config().roomMemory ? forgotten(f, s) : 0;
                if (forgets > 0) {
                    Draw.place(Kind.OTHER_SECRET, f.world(new int[] {s.x(), s.y(), s.z()}), Colors.MYTHIC, name(s.kind()) + t(", esquecido " + forgets + "x", ", missed " + forgets + "x"));
                    continue;
                }
                boolean marked = step != null && Math.abs(step.at()[0] - s.x()) <= 1 && Math.abs(step.at()[1] - s.y()) <= 1 && Math.abs(step.at()[2] - s.z()) <= 1;
                if (!marked) Draw.place(step == null ? Kind.SECRET : Kind.OTHER_SECRET, f.world(new int[] {s.x(), s.y(), s.z()}), step == null ? SECRET : OTHER, name(s.kind()));
            }
        }
        if (step == null) return;
        path(f, step);
        boxes(f, Kind.ETHERWARP, step.ether(), ETHERWARP, "etherwarp");
        boxes(f, Kind.CLICK, step.use(), CLICK, t("clicar", "click"));
        if (step.tnt() != null) for (int[] p : step.tnt()) if (!f.open(p)) Draw.place(Kind.BOOM, f.world(p), BOOM, "superboom");
        breaks(f, step);
        if (step.pearl() != null) for (double[] p : step.pearl()) pearl(f, p);
        boolean opens = Switches.is(step.type());
        Draw.place(opens ? Kind.CLICK : Kind.SECRET, f.world(step.at()), opens ? CLICK : SECRET, name(step.type()));
    }

    /** O passo de agora já marca esta parede. */
    private static boolean marks(int[][] tnt, DungeonData.Secret s) {
        if (tnt != null) for (int[] p : tnt) if (Math.abs(p[0] - s.x()) <= 1 && Math.abs(p[1] - s.y()) <= 1 && Math.abs(p[2] - s.z()) <= 1) return true;
        return false;
    }

    /** A conta é feita uma vez por sala: isto roda a cada quadro. */
    private static long forgotten(Trip f, DungeonData.Secret s) {
        if (f.forgets == null) {
            f.forgets = new HashMap<>();
            RoomBook book = RunCoach.book();
            for (DungeonData.Secret each : f.secrets) f.forgets.put(each, book.forgets(f.room.name(), RunCoach.place(each)));
        }
        return f.forgets.getOrDefault(s, 0L);
    }

    /** Com a Dungeonbreaker na mão, os blocos ganham a ordem e o resto da sala aparece fraco, para saber se as cargas dão. */
    private static void breaks(Trip f, DungeonData.Step step) {
        Minecraft mc = Minecraft.getInstance();
        ItemStack held = mc.player.getMainHandItem();
        boolean breaker = PaivaPack.config().breakerRoute && SkyBlockItem.id(held).equals("DUNGEONBREAKER");
        int left = 0;
        BlockPos next = null;
        if (step.mine() != null) for (int i = 0; i < step.mine().length; i++) {
            BlockPos pos = f.world(step.mine()[i]);
            if (mc.level.getBlockState(pos).isAir()) continue;
            left++;
            if (next == null) next = pos;
            Draw.place(Kind.BREAK, pos, breaker && pos == next ? Colors.READY : BREAK, null);
            if (breaker && pos != next) Labels.note(Vec3.atCenterOf(pos), String.valueOf(i + 1), BREAK);
        }
        if (!breaker) return;
        if (next != null) {
            int[] charges = charges(held);
            String text = t("quebrar ", "break ") + left;
            if (charges != null) text += " · " + charges[0] + "/" + charges[1];
            Labels.note(Vec3.atCenterOf(next), text, charges != null && charges[0] < left ? Colors.DANGER : Colors.WHITE);
        }
        for (DungeonData.Step other : f.run.steps()) {
            if (other == step || other.mine() == null) continue;
            for (int[] p : other.mine()) {
                BlockPos pos = f.world(p);
                if (!mc.level.getBlockState(pos).isAir()) Draw.faint(Kind.BREAK, pos, BREAK);
            }
        }
    }

    /** Quantas cargas a picareta tem, ou nulo se a descrição não diz. */
    private static int[] charges(ItemStack breaker) {
        if (breaker != read) {
            read = breaker;
            charges = null;
            for (String line : SkyBlockItem.lore(breaker)) {
                Matcher m = CHARGES.matcher(line);
                if (m.find()) charges = new int[] {Digits.whole(m.group(1)), Digits.whole(m.group(2))};
            }
        }
        return charges;
    }

    public static String name(String kind) {
        return switch (kind) {
            case "interact" -> t("abrir", "open");
            case "bat" -> t("morcego", "bat");
            case "exit" -> t("saída", "exit");
            case "prince" -> "Prince";
            case "chest" -> t("baú", "chest");
            case "wither" -> t("essência", "essence");
            case "lever" -> t("alavanca", "lever");
            case "skull" -> t("pegar caveira", "take skull");
            case "place" -> t("pôr caveira", "place skull");
            case "plate" -> t("pisar aqui", "step here");
            default -> kind;
        };
    }

    private static void boxes(Trip f, Kind kind, int[][] all, int color, String name) {
        if (all != null) for (int[] p : all) Draw.place(kind, f.world(p), color, name);
    }

    /** Liga o jogador ao ponto mais perto do caminho e segue dali em diante. */
    private static void path(Trip f, DungeonData.Step step) {
        if (f.wayTo != step && (step.path() == null || step.path().length == 0) && !Switches.is(step.type())) return;
        Vec3 player = Minecraft.getInstance().player.getPosition(
                Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true)).add(0, 0.15, 0);
        if (f.wayTo == step && f.way != null) {
            Draw.way(Kind.ROUTE, Lead.ahead(player, f.way), Colors.MOON, 5);
            return;
        }
        if (step.path() == null || step.path().length == 0) {
            // Atrás de uma cripta não há caminho a pé: a linha diz para que lado ir
            Draw.way(Kind.ROUTE, List.of(player, Vec3.atCenterOf(f.world(step.at()))), Colors.MOON, 5);
            return;
        }
        List<Vec3> points = new ArrayList<>();
        int nearest = 0;
        for (int[] p : step.path()) {
            points.add(Vec3.atBottomCenterOf(f.world(p)).add(0, 0.15, 0));
            if (points.getLast().distanceToSqr(player) < points.get(nearest).distanceToSqr(player)) nearest = points.size() - 1;
        }
        List<Vec3> left = new ArrayList<>(List.of(player));
        left.addAll(points.subList(nearest, points.size()));
        left.add(Vec3.atCenterOf(f.world(step.at())));
        Draw.way(Kind.ROUTE, left, Colors.MOON, 5);
    }

    /** Onde ficar e para onde mirar a pérola. */
    private static void pearl(Trip f, double[] p) {
        double[] at = f.room.rotation.toWorld((double) f.room.x, f.room.z, p[0], p[2]);
        Draw.place(Kind.PEARL, BlockPos.containing(at[0], p[1] - 0.5, at[1]), PEARL, t("pérola", "pearl"));
        Vec3 eye = new Vec3(at[0], p[1] + 1.62, at[1]);
        Draw.line(Kind.PEARL, eye, eye.add(Vec3.directionFromRotation((float) p[3], (float) p[4] + f.room.rotation.yaw() + 90).scale(10)), PEARL, 3);
    }
}
