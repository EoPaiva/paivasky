package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.DungeonGrid;
import com.exemplo.paivapack.core.DungeonText;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.MarkStyle;
import com.exemplo.paivapack.core.Sightings;
import com.exemplo.paivapack.hud.Labels;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Giant;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Contorna os mobs com estrela, os minibosses e os morcegos da dungeon, só quando o jogador os vê. Quando um some, a marca fica no lugar em que ele
 * foi visto, parada: a posição de um mob escondido nunca é usada.
 */
public final class StarredMobs {
    private static final int STARRED = 0xFFC08A;
    private static final int BAT = 0x8FB8FF;
    private static final int FEL = 0xFF9ECF;
    private static final int WITHER = 0xFFFFFF;
    /** O Wither da armadura tem este número, e não é o boss. */
    private static final int ARMOR_WITHER = 800;
    private static final Map<String, Integer> MINIBOSSES = Map.of("Lost Adventurer", 0xFEE15C, "Shadow Assassin", 0xA06CFF,
            "Diamond Guy", 0x57C2F7, "King Midas", 0xFFB02E);
    /** As mesmas cores, mais vivas. */
    private static final Map<Integer, Integer> VIVID = Map.of(STARRED, 0xFF8A1F, BAT, 0x3D8BFF, 0xFEE15C, 0xFFD400, 0xA06CFF, 0x9A3DFF, 0x57C2F7, 0x12B5FF, 0xFFB02E, 0xFF9500);
    /** Metade da tela, mais ou menos: o que está fora dela o jogador não viu. */
    private static final double IN_VIEW = Math.cos(Math.toRadians(50));
    /** O nome acompanha o mob: mais longe que isto, ao quadrado, é de outro. */
    private static final double NEAR = 4;
    private static final double BAT_NEAR = 24;
    private static final Map<Entity, Integer> marked = new LinkedHashMap<>();
    private static final Sightings<Entity> sightings = new Sightings<>();

    private StarredMobs() { }

    /** Um mob da dungeon que se esconde: Fel no chão, Shadow Assassin e os que o Watcher deixa invisíveis. Como o HiddenMobs do NoammAddons (GPL-3.0). */
    public static boolean reveals(Entity e) {
        if (!Edition.FULL || !PaivaPack.config().hiddenMobs || !SkyBlock.inDungeon() || !e.isInvisible()) return false;
        if (e instanceof EnderMan) return Texts.plain(e.getName()).equals("Dinnerbone");
        if (e instanceof Giant g) return g.hasItemInSlot(EquipmentSlot.FEET);
        return e instanceof Player && e != Minecraft.getInstance().player && e.getUUID().version() != 4; // pessoas têm id da versão 4
    }

    public static int count() { return marked.size(); }

    /** Os lugares marcados agora. */
    public static List<Sightings.Mark> lost() { return sightings.lost(System.currentTimeMillis()); }

    public static void register() {
        SkyBlock.onLeave(() -> {
            marked.clear();
            sightings.clear();
        });
        Entities.watch(() -> (on() || BloodRush.active()) && SkyBlock.inDungeon(), marked::clear, StarredMobs::look, StarredMobs::settle);
        WorldDrawing.add(camera -> {
            if (!on()) return;
            boolean strong = PaivaPack.config().strongOutline;
            boolean lines = PaivaPack.config().batLines && SkyBlock.inDungeon();
            // Um pouco à frente do olho, bem no meio da tela
            Vec3 aim = camera.add(new Vec3(Minecraft.getInstance().gameRenderer.mainCamera().forwardVector()).scale(0.5));
            marked.forEach((e, color) -> {
                if (!e.isAlive()) return;
                boolean through = through(color);
                int shade = strong ? vivid(color) : color;
                Kind kind = kind(color);
                if (lines && color == BAT) {
                    Vec3 bat = Entities.box(e).getCenter();
                    if (through) Draw.line(Kind.BAT_LINE, aim, bat, shade, 2.5F);
                    else Draw.sight(Kind.BAT_LINE, aim, bat, shade, 1);
                }
                if (!through) Draw.visible(kind, Entities.box(e).inflate(0.05), shade);
                else if (Draw.style(kind).shape != MarkStyle.Shape.BODY) Draw.through(kind, Entities.box(e).inflate(0.05), shade);
            });
            if (SkyBlock.inDungeon()) spots();
        });
    }

    /** Onde estão os mobs com estrela e os minibosses que o jogador vê, ou viu há pouco. Com a opção de ver através da parede, todos. */
    static List<Vec3> known() {
        List<Vec3> all = new java.util.ArrayList<>();
        marked.forEach((e, color) -> { if (e.isAlive() && color != BAT && color != WITHER) all.add(e.position()); });
        if (!through()) for (Sightings.Mark m : lost()) all.add(new Vec3(m.x(), m.y(), m.z()));
        return all;
    }

    /** O brilho em volta do corpo, que atravessa blocos: só para quem ligou isso. Nulo se este não brilha. */
    static Integer glow(Entity e) {
        if (marked.isEmpty()) return null;
        Integer color = marked.get(e);
        if (color == null || !on() || !through(color)) return null;
        MarkStyle m = Draw.style(kind(color));
        return m.on && m.shape == MarkStyle.Shape.BODY ? (Integer) m.color(PaivaPack.config().strongOutline ? vivid(color) : color) : null;
    }

    private static Kind kind(int color) { return color == STARRED ? Kind.STAR : color == BAT ? Kind.BAT : color == FEL ? Kind.FEL : color == WITHER ? Kind.WITHER : Kind.MINIBOSS; }

    /** Quem ligou vê os mobs atrás de blocos. Como o StarMobESP do NoammAddons (GPL-3.0). */
    static boolean through() { return Edition.FULL && PaivaPack.config().mobsThroughWalls; }

    private static boolean through(int color) { return through() || Edition.FULL && color == BAT && PaivaPack.config().batsThroughWalls; }

    /** Só os morcegos também funcionam sozinhos, sem os mobs com estrela. */
    private static boolean on() { return PaivaPack.config().starredMobs || Edition.FULL && PaivaPack.config().batsThroughWalls; }

    private static int vivid(int color) { return VIVID.getOrDefault(color, color); }

    private static void spots() {
        Config c = PaivaPack.config();
        if (through() || !c.lastSeen && !c.lastSeenArrow) return; // vendo o mob, o lugar antigo não serve para nada
        long now = System.currentTimeMillis();
        for (Sightings.Mark m : sightings.lost(now)) {
            Vec3 at = new Vec3(m.x(), m.y(), m.z());
            float alpha = 0.35F + 0.65F * m.left(now);
            int color = c.strongOutline ? vivid(m.color()) : m.color();
            if (c.lastSeen) {
                Draw.floor(Kind.LAST_SEEN, at, color, alpha);
                Draw.name(Kind.LAST_SEEN, at.add(0, 1, 0), t("visto há ", "seen ") + (now - m.at()) / 1000 + t(" s", " s ago"), color, false);
            }
            if (c.lastSeenArrow) Labels.arrow(at.add(0, 1, 0), color, alpha);
        }
    }

    private static void settle() {
        for (Entity e : sightings.keys()) if (!e.isAlive()) sightings.forget(e);
        Vec3 me = Minecraft.getInstance().player.position();
        sightings.clean(System.currentTimeMillis(), me.x, me.y, me.z);
    }

    private static boolean inView(Entity e) {
        var player = Minecraft.getInstance().player;
        return e.getBoundingBox().getCenter().subtract(player.getEyePosition()).normalize().dot(player.getViewVector(1)) > IN_VIEW;
    }

    private static void look(Entity e) {
        if (!PaivaPack.config().starredMobs && !BloodRush.active() && !(e instanceof Bat)) return;
        Integer color = null;
        Entity mob = e;
        if (e instanceof ArmorStand) {
            if (!e.hasCustomName() || !DungeonText.starred(Texts.plain(e.getCustomName()))) return;
            mob = owner(e);
            color = STARRED;
        } else if (e instanceof Bat) {
            color = BAT;
        } else if (e instanceof Player && e != Minecraft.getInstance().player) {
            color = MINIBOSSES.get(Texts.plain(e.getName()).strip());
        } else if (through() && e instanceof EnderMan && Texts.plain(e.getName()).equals("Dinnerbone")) {
            color = FEL; // a cabeça no chão, antes de ele levantar
        } else if (through() && e instanceof WitherBoss w && Dungeon.boss('7') && w.getInvulnerableTicks() != ARMOR_WITHER) {
            color = WITHER;
        }
        if (mob == null || color == null || color == BAT && !near(mob)) return;
        if (through(color)) {
            // Morcego invisível ou montado é enfeite de outra coisa
            if (color == STARRED || color == FEL || !mob.isInvisible() && !mob.isPassenger()) marked.putIfAbsent(mob, color);
            return;
        }
        if (!Entities.visible(mob)) return;
        marked.put(mob, color);
        // Morcegos voam sem parar: o lugar antigo não ajuda
        if (color != BAT && inView(mob)) sightings.see(mob, new Sightings.Mark(mob.getX(), mob.getY(), mob.getZ(), color, System.currentTimeMillis()));
    }

    /** Morcego só interessa de perto e na sala em que o jogador está. Fora das salas conhecidas, basta a distância. */
    private static boolean near(Entity bat) {
        var player = Minecraft.getInstance().player;
        if (bat.distanceToSqr(player) > BAT_NEAR * BAT_NEAR) return false;
        DungeonRooms.Room here = DungeonRooms.here();
        if (here != null) return DungeonRooms.at(bat.position()) == here;
        return DungeonGrid.cell(bat.getX(), bat.getZ()).equals(DungeonGrid.cell(player.getX(), player.getZ()));
    }

    /** O suporte do nome é criado logo depois do mob; entre o Withermancer e o nome dele vêm as duas caveiras. */
    private static Entity owner(Entity stand) {
        int before = Texts.plain(stand.getCustomName()).contains("Withermancer") ? 3 : 1;
        Entity mob = stand.level().getEntity(stand.getId() - before);
        return mob instanceof LivingEntity && !(mob instanceof ArmorStand) && mob != Minecraft.getInstance().player && flat(mob, stand) < NEAR ? mob : under(stand);
    }

    /** O nome fica em um suporte de armadura logo acima do mob. */
    static Entity under(Entity stand) {
        Entity best = null;
        for (Entity e : stand.level().getEntities(stand, stand.getBoundingBox().inflate(0.3, 2, 0.3), e -> e instanceof LivingEntity
                && !(e instanceof ArmorStand) && e != Minecraft.getInstance().player)) {
            if (best == null || flat(e, stand) < flat(best, stand)) best = e;
        }
        return best;
    }

    private static double flat(Entity a, Entity b) {
        Vec3 d = a.position().subtract(b.position());
        return d.x * d.x + d.z * d.z;
    }
}
