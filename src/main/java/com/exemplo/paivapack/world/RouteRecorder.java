package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.DungeonData.Step;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.MyRoutes;
import com.exemplo.paivapack.core.RoomBook;
import com.exemplo.paivapack.core.RouteTape;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.DungeonRooms.Room;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.phys.Vec3;
import org.slf4j.LoggerFactory;

/** /rota gravar: guarda o caminho que o jogador faz em uma sala, até cada secret. Só anota o que ele mesmo faz. */
public final class RouteRecorder {
    /** Mais do que isto em um tique é um teletransporte. */
    private static final double JUMP = 4;
    /** O número da sala sobe um pouco depois do clique no baú. */
    private static final long AFTER_CLICK = 2500;
    private static final double BAT_NEAR = 12;
    private static final long BAT_GONE = 1500;
    private static MyRoutes mine = new MyRoutes();
    private static Path file;
    private static RouteTape tape;
    private static Room room;
    private static Vec3 before;
    private static int crouched;
    private static long clicked;
    /** O que o jogador acabou de quebrar. O servidor pode devolver o bloco, e aí ele não faz parte da rota. */
    private static final Map<BlockPos, Integer> broken = new LinkedHashMap<>();
    /** Em tiques e não em tempo: se o jogo trava, a resposta também espera. */
    private static final int ANSWER = 20;
    private static int ticks;
    private static BlockPos bat;
    private static long batAt;

    private RouteRecorder() { }

    /** A rota do jogador nesta sala, ou nulo. */
    public static List<Step> of(String name) { return PaivaPack.config().routeRecorder ? mine.get(name) : null; }

    static boolean recording() { return tape != null; }

    /** Quantos secrets a gravação já tem, ou -1 se nada está sendo gravado. */
    public static int recorded() { return tape == null ? -1 : tape.size(); }

    public static void register(Path savedIn) {
        file = savedIn;
        Config c = PaivaPack.config();
        try {
            mine = MyRoutes.load(file);
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui ler as rotas gravadas", e);
        }
        DungeonRooms.need(() -> c.routeRecorder);
        SkyBlock.onLeave(RouteRecorder::stop);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (tape != null && mc.player != null) follow(mc.player); });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (level.isClientSide() && here()) {
                BlockPos pos = hit.getBlockPos();
                int[] p = room.inside(pos);
                Block block = level.getBlockState(pos).getBlock();
                if (SkyBlockItem.id(player.getMainHandItem()).endsWith("SUPERBOOM_TNT")) tape.tnt(p[0], p[1], p[2]);
                else if (block instanceof LeverBlock) tape.use(p[0], p[1], p[2]);
                else if (block instanceof ChestBlock || block instanceof SkullBlock) {
                    clicked = System.currentTimeMillis();
                    secret("interact", p);
                }
            }
            return InteractionResult.PASS; // só olha; o clique segue igual
        });
        ClientPlayerBlockBreakEvents.AFTER.register((level, player, pos, state) -> {
            if (here()) broken.put(pos.immutable(), ticks);
        });
        WorldDrawing.add(camera -> { if (here()) draw(); });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (String name : new String[] {"rota", "route"}) {
                dispatcher.register(ClientCommands.literal(name).requires(s -> c.routeRecorder).executes(s -> help())
                        .then(ClientCommands.argument("o que", StringArgumentType.greedyString()).executes(s -> run(StringArgumentType.getString(s, "o que").strip().toLowerCase(Locale.ROOT)))));
            }
        });
    }

    private static boolean here() { return tape != null && DungeonRooms.here() == room; }

    private static void stop() {
        tape = null;
        room = null;
        before = null;
        bat = null;
        broken.clear();
    }

    /** @param all sem esperar a resposta do servidor: o secret já foi pego */
    private static void confirm(boolean all) {
        broken.entrySet().removeIf(e -> {
            if (!all && ticks - e.getValue() < ANSWER) return false;
            int[] p = room.inside(e.getKey());
            if (Minecraft.getInstance().level.getBlockState(e.getKey()).isAir()) tape.mine(p[0], p[1], p[2]);
            return true;
        });
    }

    private static void follow(LocalPlayer player) {
        ticks++;
        crouched = player.isShiftKeyDown() ? 10 : Math.max(0, crouched - 1); // o servidor responde depois que a tecla já foi solta
        Vec3 now = player.position();
        boolean jumped = before != null && now.distanceTo(before) > JUMP;
        before = now;
        if (!here()) return;
        if (!broken.isEmpty()) confirm(false);
        for (Bat near : player.level().getEntitiesOfClass(Bat.class, player.getBoundingBox().inflate(BAT_NEAR))) {
            bat = near.blockPosition();
            batAt = System.currentTimeMillis();
        }
        int[] p = room.inside(player.blockPosition());
        if (jumped && crouched > 0 && Etherwarp.range(player.getMainHandItem()) > 0) tape.ether(p[0], p[1] - 1, p[2]);
        else if (jumped || player.onGround() || player.isInWater()) tape.walk(p[0], p[1], p[2]);
    }

    /** A sala contou mais um secret. Se não foi o baú de agora, foi um item ou um morcego. */
    static void counted() {
        long now = System.currentTimeMillis();
        if (!here() || now - clicked < AFTER_CLICK) return;
        boolean flew = bat != null && now - batAt < BAT_GONE;
        secret(flew ? "bat" : "item", room.inside(flew ? bat : Minecraft.getInstance().player.blockPosition()));
        bat = null;
    }

    private static void secret(String type, int[] p) {
        confirm(true);
        if (tape.secret(type, p[0], p[1], p[2])) Offer.say(t("Rota: secret ", "Route: secret ") + tape.size() + t(" gravado.", " recorded."), Colors.READY);
    }

    private static void draw() {
        for (Step s : tape.steps()) {
            path(s.path() == null ? List.of() : List.of(s.path()), 3);
            Draw.place(Kind.SECRET, room.world(s.at()), DungeonRoute.SECRET, null);
        }
        path(tape.open(), 6);
    }

    private static void path(List<int[]> points, float width) {
        for (int i = 1; i < points.size(); i++) Draw.line(Kind.ROUTE, at(points.get(i - 1)), at(points.get(i)), Colors.MOON, width);
    }

    private static Vec3 at(int[] p) { return Vec3.atBottomCenterOf(room.world(p)).add(0, 0.15, 0); }

    // ---- /rota

    private static MutableComponent press(String text, String command) { return Offer.button(" " + text, Colors.READY, "rota " + command, null); }

    private static int help() {
        if (tape != null) {
            Offer.add(Offer.text(t("Gravando ", "Recording ") + RoomBook.name(room.name()) + ", " + tape.size() + (tape.size() == 1 ? " secret." : " secrets."), Colors.WHITE).append(press(t("[Salvar]", "[Save]"), "salvar"))
                    .append(press(t("[Voltar um]", "[Undo]"), "voltar")).append(press(t("[Cancelar]", "[Cancel]"), "cancelar")));
            return 1;
        }
        Room now = SkyBlock.inDungeon() ? DungeonRooms.here() : null;
        if (now == null) return say(t("Entre em uma sala da dungeon para gravar a sua rota. Para usar a de um amigo, copie o código e use /rota colar.", "Enter a dungeon room to record your route. To use a friend's, copy the code and use /route paste."), Colors.WHITE);
        MutableComponent line = Offer.text(RoomBook.name(now.name()) + ": " + (of(now.name()) == null ? t("você usa a rota do mod.", "you use the mod's route.") : t("você usa a sua rota.", "you use your own route.")), Colors.WHITE).append(press(t("[Gravar]", "[Record]"), "gravar"));
        if (of(now.name()) != null) line.append(press(t("[Copiar]", "[Copy]"), "copiar")).append(press(t("[Apagar]", "[Delete]"), "apagar"));
        Offer.add(line);
        return 1;
    }

    private static int run(String what) {
        Room now = SkyBlock.inDungeon() ? DungeonRooms.here() : null;
        String name = now == null ? "" : RoomBook.name(now.name());
        switch (what) {
            case "colar", "paste" -> {
                MyRoutes.Shared got = MyRoutes.read(Minecraft.getInstance().keyboardHandler.getClipboard());
                if (got == null) return say(t("O texto copiado não é um código de rota.", "The copied text is not a route code."), Colors.DANGER);
                mine.put(got.room(), got.steps());
                save();
                return say(t("Rota recebida: ", "Route received: ") + RoomBook.name(got.room()) + ", " + got.steps().size() + t(" passos. Veja em /salas.", " steps. See it in /rooms."), Colors.READY);
            }
            case "gravar", "record" -> {
                if (now == null) return say(t("Entre em uma sala da dungeon primeiro.", "Enter a dungeon room first."), Colors.DANGER);
                stop();
                tape = new RouteTape();
                room = now;
                Offer.add(Offer.text(t("Gravando ", "Recording ") + name + t(". Faça a sala do seu jeito.", ". Do the room your way."), Colors.WHITE).append(press(t("[Salvar]", "[Save]"), "salvar"))
                        .append(press(t("[Voltar um]", "[Undo]"), "voltar")).append(press(t("[Cancelar]", "[Cancel]"), "cancelar")));
                return 1;
            }
            case "copiar", "copy" -> {
                if (now == null || of(now.name()) == null) return say(t("Você não tem uma rota gravada nesta sala.", "You have no recorded route in this room."), Colors.DIM);
                Minecraft.getInstance().keyboardHandler.setClipboard(MyRoutes.share(now.name(), of(now.name())));
                return say(t("Rota copiada. O seu amigo copia o código e usa /rota colar.", "Route copied. Your friend copies the code and uses /route paste."), Colors.READY);
            }
            case "apagar", "delete" -> {
                if (now == null || !mine.remove(now.name())) return say(t("Você não tem uma rota gravada nesta sala.", "You have no recorded route in this room."), Colors.DIM);
                save();
                return say(t("Rota apagada. Volta a do mod.", "Route deleted. The mod's is back."), Colors.READY);
            }
            default -> { }
        }
        if (tape == null) return help();
        switch (what) {
            case "salvar", "save" -> {
                List<Step> steps = tape.finish();
                if (steps.isEmpty()) return say(t("Nenhum secret gravado ainda.", "No secrets recorded yet."), Colors.DIM);
                String saved = room.name();
                mine.put(saved, steps);
                stop();
                save();
                return say(t("Rota salva: ", "Route saved: ") + RoomBook.name(saved) + ", " + steps.size() + t(" passos. Ela vale no lugar da rota do mod.", " steps. It replaces the mod's route."), Colors.READY);
            }
            case "voltar", "undo" -> {
                broken.clear();
                tape.undo();
                return say(t("Voltei. Secrets gravados: ", "Undone. Secrets recorded: ") + tape.size(), Colors.WHITE);
            }
            case "cancelar", "cancel" -> {
                stop();
                return say(t("Gravação cancelada.", "Recording cancelled."), Colors.WHITE);
            }
            default -> { return help(); }
        }
    }

    private static void save() {
        DungeonRoute.reload();
        try {
            mine.save(file);
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui guardar as rotas", e);
        }
    }

    private static int say(String text, int color) {
        Offer.say(text, color);
        return 1;
    }
}
