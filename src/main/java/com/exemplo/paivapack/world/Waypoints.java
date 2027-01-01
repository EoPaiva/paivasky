package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Brand;
import com.exemplo.paivapack.core.Coords;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.SavedPlace;
import com.exemplo.paivapack.core.SlayerKills;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.paint.Colors;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Marcas no mundo, feitas a partir de coordenadas do chat. Só existem no jogo de quem marcou. */
public final class Waypoints {
    /** @param alive a marca é de um mob vivo: ele tem o feixe dele, no {@link BossBeam} */
    private record Mark(String name, Vec3 pos, long until, boolean alive) { }

    private static final String COMMAND = "paivamarcar";
    /** A quantos blocos se chegou ao lugar salvo, e a quantos se saiu dele. */
    private static final double THERE = 6;
    private static final double GONE = 12;
    private static final Set<SavedPlace> inside = new HashSet<>();
    private static final long LIFE = 180_000;
    private static final int MAX = 20;
    /** A marca de um boss é renovada enquanto ele está à vista. */
    private static final long BOSS_LIFE = 5_000;
    static final String BOSS = SlayerKills.BOSS;
    private static final double ARRIVED = 4;
    /** Os do jogador: de perto ele já vê o mob, e a marca só atrapalha. */
    private static final double OWN_NEAR = 10;
    private static final long OWN_LIFE = 60_000;

    private static final List<Mark> marks = new ArrayList<>();
    private static final Map<Integer, Mark> own = new HashMap<>();
    private static Level world;

    private Waypoints() { }

    public static int count() { return marks.size(); }

    /** Os nomes das marcas do próprio jogador, em ordem. */
    public static List<String> own() { return own.values().stream().map(Mark::name).sorted().toList(); }

    /** O boss ou miniboss do próprio jogador. A chave é o mob: marcar de novo muda o lugar. */
    static void own(int key, boolean alive, String name, BlockPos at) {
        own.put(key, new Mark(name, new Vec3(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5), System.currentTimeMillis() + OWN_LIFE, alive));
    }

    /** Continua vivo, mas fora da vista: a marca fica onde ele foi visto. */
    static void keep(int key) { own.computeIfPresent(key, (k, m) -> new Mark(m.name, m.pos, System.currentTimeMillis() + OWN_LIFE, m.alive)); }

    static void drop(int key) { own.remove(key); }

    public static void forgetOwn() { own.clear(); }

    public static void register() {
        ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) ->
                overlay || !PaivaPack.config().coords ? message : clickable(message));
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay && PaivaPack.config().coords) fromChat(Texts.plain(message));
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            dispatcher.register(ClientCommands.literal(COMMAND)
                    .then(ClientCommands.argument("onde", StringArgumentType.greedyString()).executes(c -> {
                        String[] p = StringArgumentType.getString(c, "onde").split(" ", 4);
                        try {
                            add(p.length > 3 ? p[3] : t("Marca", "Mark"),
                                    Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]));
                        } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
                            c.getSource().sendError(Component.literal("/" + COMMAND + " x y z"));
                        }
                        return 1;
                    })));
            for (String name : new String[] {"limparwaypoints", "clearwaypoints"}) {
                dispatcher.register(ClientCommands.literal(name).executes(c -> {
                    int many = marks.size();
                    marks.clear();
                    c.getSource().sendFeedback(Offer.marked(Component.literal(many == 0 ? t("Nenhuma marca do chat para limpar.", "No chat marks to clear.")
                            : many + (many == 1 ? t(" marca do chat limpa.", " chat mark cleared.") : t(" marcas do chat limpas.", " chat marks cleared.")))));
                    return 1;
                }));
            }
            dispatcher.register(ClientCommands.literal("coords").executes(c -> {
                if (!PaivaPack.config().coords) {
                    c.getSource().sendError(Component.literal(t("Ligue \"Coordenadas\" no menu /paiva.", "Turn on \"Coordinates\" in the /paiva menu.")));
                } else {
                    share(c.getSource().getPlayer().blockPosition(), "");
                }
                return 1;
            }));
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.level != world) { // outra ilha: as coordenadas não valem mais
                world = mc.level;
                marks.clear();
                own.clear();
                inside.clear();
            }
            arrivals(mc);
            if (!own.isEmpty()) own.values().removeIf(m -> System.currentTimeMillis() > m.until);
            if (marks.isEmpty() || mc.player == null) return;
            long now = System.currentTimeMillis();
            marks.removeIf(m -> now > m.until || m.pos.distanceToSqr(mc.player.position()) < ARRIVED * ARRIVED);
        });
        Labels.source(() -> each((name, at, edge, alive) -> Labels.add(Kind.WAYPOINT, at, name, Colors.MOON, edge)));
        // O nome fica um bloco acima do chão; o feixe sai do chão
        WorldDrawing.add(camera -> each((name, at, edge, alive) -> {
            if (!alive) Draw.beam(Kind.WAYPOINT, at.add(0, -1, 0), Colors.MOON);
        }));
    }

    private interface Shower { void show(String name, Vec3 at, boolean edge, boolean alive); }

    /** Todas as marcas de agora. Os lugares que ficam para sempre só aparecem na direção deles: na borda da tela, muitos juntos atrapalhariam. */
    private static void each(Shower to) {
        for (Mark m : marks) to.show(m.name, m.pos, true, m.alive);
        if (PaivaPack.config().placesOn) {
            String here = SkyBlock.area();
            for (SavedPlace p : PaivaPack.config().places) if (p.area.equals(here)) to.show(p.name, new Vec3(p.x + 0.5, p.y + 1, p.z + 0.5), false, false);
        }
        if (own.isEmpty() || !PaivaPack.config().slayerMarks) return;
        Vec3 me = Minecraft.getInstance().player.position();
        for (Mark m : own.values()) if (m.pos.distanceToSqr(me) > OWN_NEAR * OWN_NEAR) to.show(m.name, m.pos, true, m.alive);
    }

    /** O nome do lugar salvo, uma vez a cada chegada: é preciso se afastar para ele aparecer de novo. */
    private static void arrivals(Minecraft mc) {
        if (!PaivaPack.config().placeAlert || mc.player == null || mc.player.tickCount % 5 != 0) return;
        String here = SkyBlock.area();
        for (SavedPlace p : PaivaPack.config().places) {
            double far = mc.player.position().distanceToSqr(p.x + 0.5, p.y, p.z + 0.5);
            if (!p.area.equals(here) || far > GONE * GONE) inside.remove(p);
            else if (far < THERE * THERE && inside.add(p)) Alerts.show(p.name, Colors.MOON);
        }
    }

    /** Põe uma marca num lugar que o jogador escolheu numa tela. */
    public static void mark(String name, int x, int y, int z) { add(name, x, y, z); }

    /** Manda para o grupo. */
    static void share(BlockPos pos, String note) {
        KeyCommands.send(Brand.party(Coords.format(pos.getX(), pos.getY(), pos.getZ()) + (note.isEmpty() ? "" : " | " + note)));
    }

    private static void add(String name, int x, int y, int z) {
        Vec3 pos = new Vec3(x + 0.5, y + 1, z + 0.5);
        marks.removeIf(m -> m.pos.equals(pos) || name.endsWith(BOSS) && m.name.equals(name) || SlayerKills.replaces(name, m.name)); // cada pessoa tem um boss só
        put(new Mark(name, pos, System.currentTimeMillis() + LIFE, false));
        ding();
    }

    /** Boss de outra pessoa que está à vista: a marca anda com ele e some quando ele morre. */
    static void boss(String owner, BlockPos at, boolean isNew) {
        String name = name(owner, BOSS);
        Vec3 pos = new Vec3(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5);
        marks.removeIf(m -> m.name.equals(name));
        if (pos.distanceToSqr(Minecraft.getInstance().player.position()) < ARRIVED * ARRIVED) return;
        put(new Mark(name, pos, System.currentTimeMillis() + BOSS_LIFE, true));
        if (isNew) ding();
    }

    private static void put(Mark mark) {
        if (marks.size() >= MAX) marks.removeFirst();
        marks.add(mark);
    }

    static void ding() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING, 1.4F));
    }

    private static String sender(String text) {
        var connection = Minecraft.getInstance().getConnection();
        return Coords.sharedBy(text, name -> connection != null && connection.getPlayerInfo(name) != null);
    }

    private static void fromChat(String text) {
        String sender = sender(text);
        Minecraft mc = Minecraft.getInstance();
        if (sender == null || mc.player == null || sender.equals(mc.player.getGameProfile().name())) return;
        for (Coords c : Coords.find(text)) add(name(sender, c.note(text)), c.x(), c.y(), c.z());
    }

    private static String name(String sender, String note) { return note.isEmpty() ? sender : sender + ": " + note; }

    /** Deixa clicável só o trecho da coordenada; o resto da mensagem fica igual. */
    private static Component clickable(Component message) {
        // Do fim para o começo, para não mudar a posição das que faltam
        for (Coords c : Coords.find(Texts.plain(message)).reversed()) message = clickable(message, c);
        return message;
    }

    private static Component clickable(Component message, Coords c) {
        String text = Texts.plain(message);
        String sender = sender(text);
        String command = "/" + COMMAND + " " + c.x() + " " + c.y() + " " + c.z()
                + " " + (sender == null ? t("Marca", "Mark") : name(sender, c.note(text)));
        Style link = Style.EMPTY.withColor(Colors.MOON).withUnderlined(true)
                .withClickEvent(new ClickEvent.RunCommand(command))
                .withHoverEvent(new HoverEvent.ShowText(Component.literal(t("Clique para marcar no mundo", "Click to mark it in the world"))));
        MutableComponent result = Component.empty();
        int[] at = {0};
        message.visit((style, part) -> {
            int start = Math.clamp(c.start() - at[0], 0, part.length());
            int end = Math.clamp(c.end() - at[0], 0, part.length());
            if (start > 0) result.append(Component.literal(part.substring(0, start)).withStyle(style));
            if (end > start) result.append(Component.literal(part.substring(start, end)).withStyle(link));
            if (end < part.length()) result.append(Component.literal(part.substring(end)).withStyle(style));
            at[0] += part.length();
            return Optional.empty();
        }, Style.EMPTY);
        return result;
    }
}
