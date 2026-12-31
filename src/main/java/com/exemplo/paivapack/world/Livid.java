package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.LividWatch;
import com.exemplo.paivapack.core.MarkStyle;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.SeventhFloor;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Solver;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Countdown;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** O Livid certo no meio dos falsos, e quando ele passa a tomar dano. Segue a cor da lã a luta inteira: no M5 ela muda. */
public final class Livid {
    /** @param name o primeiro nome dele @param color a cor da lã e do nome */
    private record Shadow(Block wool, String name, String pt, String en, int color) { }

    private static final List<Shadow> SHADOWS = List.of(
            new Shadow(Blocks.WOOL.red(), "Hockey", "vermelho", "red", 0xFF8A8A),
            new Shadow(Blocks.WOOL.yellow(), "Arcade", "amarelo", "yellow", 0xFFE77A),
            new Shadow(Blocks.WOOL.lime(), "Smile", "verde-claro", "light green", 0x8CF08C),
            new Shadow(Blocks.WOOL.green(), "Frog", "verde-escuro", "dark green", 0x4FB55A),
            new Shadow(Blocks.WOOL.blue(), "Scream", "azul", "blue", 0x8AA0FF),
            new Shadow(Blocks.WOOL.magenta(), "Crossed", "rosa", "pink", 0xFF9AF0),
            new Shadow(Blocks.WOOL.purple(), "Purple", "roxo", "purple", 0xC07AF0),
            new Shadow(Blocks.WOOL.gray(), "Doctor", "cinza", "gray", 0xB8B8B8),
            new Shadow(Blocks.WOOL.white(), "Vendetta", "branco", "white", 0xFFFFFF));
    /** A lã do teto; cada mod olha um lugar dela, e o primeiro que tiver uma cor conhecida vale. */
    private static final List<BlockPos> CEILING = List.of(new BlockPos(5, 108, 43), new BlockPos(5, 110, 42), new BlockPos(5, 108, 40));
    private static final String LAST = " Livid";
    private static final int EVERY = 4;
    /** Os últimos segundos sem dano vão para o meio da tela. */
    private static final long SOON = 100;

    private static final LividWatch watch = new LividWatch();
    private static Shadow right;
    private static Entity body;
    private static int ticks;
    private static boolean waiting;

    private Livid() { }

    private static boolean on() { return Solvers.on(Solver.LIVID) && Dungeon.boss('5'); }

    static void register() {
        SkyBlock.onLeave(Livid::clear);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay && Solvers.on(Solver.LIVID) && SkyBlock.inDungeon()) watch.hear(Texts.plain(message), ServerClock.now());
        });
        BlockChanges.listen(Livid::on, (pos, state) -> {
            Shadow s = CEILING.contains(pos) ? of(state.getBlock()) : null;
            if (s != null) watch.changed(s.name);
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            boolean safe = on() && watch.safe(ServerClock.now()) > 0;
            if (waiting && !safe && on() && PaivaPack.config().lividSpray) Alerts.show(t("Ice Spray no Livid!", "Ice Spray Livid!"), 0x9CD4FF);
            waiting = safe;
            if (mc.level == null || mc.player == null || !on()) {
                right = null;
                body = null;
            } else if (++ticks % EVERY == 0) {
                look(mc);
            }
        });
        Countdown.source(() -> {
            long left = on() ? watch.safe(ServerClock.now()) : 0;
            return left == 0 || left > SOON ? null : new Countdown.Beat(t("Livid toma dano em", "Livid can be hit in"), SeventhFloor.seconds(left), Colors.WHITE, (float) left / SOON);
        });
        WorldDrawing.add(camera -> draw());
    }

    private static void clear() {
        watch.clear();
        right = null;
        body = null;
    }

    private static Shadow of(Block wool) {
        for (Shadow s : SHADOWS) if (s.wool == wool) return s;
        return null;
    }

    private static void look(Minecraft mc) {
        String ceiling = "";
        for (BlockPos p : CEILING) {
            Shadow s = of(mc.level.getBlockState(p).getBlock());
            if (s != null && ceiling.isEmpty()) ceiling = s.name;
        }
        int shadows = 0;
        for (Player p : mc.level.players()) if (p.isAlive() && shadow(p)) shadows++;
        String name = watch.look(ceiling, mc.player.hasEffect(MobEffects.BLINDNESS), shadows, ServerClock.now());
        right = null;
        for (Shadow s : SHADOWS) if (s.name.equals(name)) right = s;
        // Procurado de novo a cada vez: ele some e volta com outro corpo
        Entity found = null;
        if (right != null) for (Player p : mc.level.players()) if (p.isAlive() && Texts.plain(p.getName()).equals(name + LAST)) found = p;
        body = found;
        if (body != null && watch.news(name)) Alerts.show(t("Livid certo: ", "Right Livid: ") + name, t("o ", "the ") + t(right.pt, right.en) + t("", " one"), right.color, 1.4F);
    }

    /** Um dos nove; o nome de uma pessoa nunca tem espaço. */
    private static boolean shadow(Player p) { return Texts.plain(p.getName()).endsWith(LAST); }

    /** Os falsos, só quando o certo está ali: sem ter certeza, nenhum some. */
    public static boolean hides(Entity e) {
        return body != null && e != body && PaivaPack.config().hideLivids && e instanceof Player p && shadow(p) && body.isAlive();
    }

    /** O brilho ignora blocos: sem a opção de ver através da parede, o certo ganha só a caixa. */
    static Integer glow(Entity e) {
        if (e != body || !e.isAlive() || !StarredMobs.through()) return null;
        MarkStyle m = Draw.style(Kind.LIVID);
        return m.on && m.shape == MarkStyle.Shape.BODY && Entities.visible(e) ? (Integer) m.color(Colors.READY) : null;
    }

    private static void draw() {
        if (body == null || !body.isAlive() || !Entities.visible(body)) return;
        AABB box = Entities.box(body).inflate(0.1);
        if (Draw.style(Kind.LIVID).shape != MarkStyle.Shape.BODY || !StarredMobs.through()) Draw.visible(Kind.LIVID, box, Colors.READY);
        Vec3 top = new Vec3(box.getCenter().x, box.maxY + 0.5, box.getCenter().z);
        boolean health = PaivaPack.config().lividHealth && body instanceof LivingEntity;
        Draw.name(Kind.LIVID, top, health ? SkyTime.number(((LivingEntity) body).getHealth()) : t("este", "this one"), Colors.READY, false);
        Labels.arrow(box.getCenter(), Colors.READY, 1);
    }

    /** O que vai no painel do boss. */
    static void rows(List<Row> to) {
        if (!on()) return;
        long left = watch.safe(ServerClock.now());
        if (left > 0) to.add(Row.of(t("Sem tomar dano", "Can't be hit"), SeventhFloor.seconds(left)));
        if (right != null) to.add(Row.of("Livid", right.name, right.color));
    }
}
