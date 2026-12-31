package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.DungeonGrid;
import com.exemplo.paivapack.core.DungeonText;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.core.Guide;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.MarkStyle;
import com.exemplo.paivapack.core.Sightings;
import com.exemplo.paivapack.hud.Labels;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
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
    /** De quem é cada nome. Depois que o mob morre, o nome ainda fica no ar por um instante: ele não pode passar para quem estiver por perto. */
    private static final Map<Entity, Entity> owners = new WeakHashMap<>();
    /** Os que já saíram do mundo, para o nome que chega atrasado; e os que o nome já diz que morreram. */
    private static final Set<Integer> gone = new HashSet<>();
    private static final Set<Entity> fallen = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Sightings<Entity> sightings = new Sightings<>();

    private StarredMobs() { }

    /** Um mob da dungeon que se esconde: Fel no chão, Shadow Assassin e os que o Watcher deixa invisíveis. Como o HiddenMobs do NoammAddons (GPL-3.0). */
    public static boolean reveals(Entity e) {
        if (!Edition.FULL || !PaivaPack.config().hiddenMobs || !SkyBlock.inDungeon() || !e.isInvisible() || !alive(e)) return false;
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
            owners.clear();
            gone.clear();
            fallen.clear();
        });
        Entities.watch(() -> watching() && SkyBlock.inDungeon(), marked::clear, StarredMobs::look, StarredMobs::settle);
        // Na hora em que o servidor tira o mob do mundo, e não só na próxima passada
        ClientEntityEvents.ENTITY_UNLOAD.register((e, level) -> {
            if (!(e instanceof LivingEntity) || !SkyBlock.inDungeon()) return;
            forget(e);
            if (!(e instanceof ArmorStand)) gone.add(e.getId());
        });
        ClientEntityEvents.ENTITY_LOAD.register((e, level) -> gone.remove(e.getId()));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (!marked.isEmpty()) for (Entity e : List.copyOf(marked.keySet())) if (!alive(e)) forget(e); });
        WorldDrawing.add(camera -> {
            if (!on() || !SkyBlock.inDungeon()) return;
            boolean strong = PaivaPack.config().strongOutline;
            boolean lines = PaivaPack.config().batLines && !Guides.is(Guide.BLOOD);
            // Um pouco à frente do olho, bem no meio da tela
            Vec3 aim = camera.add(new Vec3(Minecraft.getInstance().gameRenderer.mainCamera().forwardVector()).scale(0.5));
            marked.forEach((e, color) -> {
                if (!alive(e) || SkeletonMasters.marks(e)) return;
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
            if (!Guides.is(Guide.BLOOD)) spots(); // correndo até o sangue, um mob que ficou para trás não importa
        });
    }

    /**
     * Para onde os modos de limpar podem levar: só mob com estrela e miniboss, nesta sala. Nunca um Fel escondido, um morcego ou um Wither, que são só
     * marcas.
     */
    static List<Vec3> targets() {
        List<Vec3> all = new ArrayList<>();
        marked.forEach((e, color) -> { if (alive(e) && target(color) && DungeonMap.withMe(e.getX(), e.getZ())) all.add(e.position()); });
        if (!through()) for (Sightings.Mark m : lost()) if (target(m.color()) && DungeonMap.withMe(m.x(), m.z())) all.add(new Vec3(m.x(), m.y(), m.z()));
        return all;
    }

    private static boolean target(int color) { return color == STARRED || MINIBOSSES.containsValue(color); }

    static boolean alive(Entity e) { return e.isAlive() && !e.isRemoved() && !fallen.contains(e); }

    /** O nome dele já diz zero de vida: não é mais marcado, mesmo que o corpo ainda esteja caindo. */
    static void fell(Entity mob) {
        fallen.add(mob);
        forget(mob);
    }

    private static void forget(Entity e) {
        marked.remove(e);
        sightings.forget(e);
    }

    /** Para os testes: quantos Fels escondidos estão marcados. */
    public static long fels() { return marked.values().stream().filter(c -> c == FEL).count(); }

    /** O brilho em volta do corpo, que atravessa blocos: só para quem ligou isso. Nulo se este não brilha. */
    static Integer glow(Entity e) {
        if (marked.isEmpty()) return null;
        Integer color = marked.get(e);
        if (color == null || !on() || !through(color) || !alive(e)) return null;
        MarkStyle m = Draw.style(kind(color));
        return m.on && m.shape == MarkStyle.Shape.BODY ? (Integer) m.color(PaivaPack.config().strongOutline ? vivid(color) : color) : null;
    }

    private static Kind kind(int color) { return color == STARRED ? Kind.STAR : color == BAT ? Kind.BAT : color == FEL ? Kind.FEL : color == WITHER ? Kind.WITHER : Kind.MINIBOSS; }

    /** Quem ligou vê os mobs atrás de blocos. Como o StarMobESP do NoammAddons (GPL-3.0). */
    static boolean through() { return Edition.FULL && PaivaPack.config().mobsThroughWalls; }

    private static boolean through(int color) { return through() || color == FEL || Edition.FULL && color == BAT && PaivaPack.config().batsThroughWalls; }

    /** Só os morcegos também funcionam sozinhos, sem os mobs com estrela. */
    private static boolean on() { return PaivaPack.config().starredMobs || Edition.FULL && (PaivaPack.config().batsThroughWalls || PaivaPack.config().felEsp); }

    /** Os modos de limpar precisam saber onde eles estão mesmo sem marca nenhuma na tela. */
    private static boolean watching() { return on() || BloodRush.clearing(); }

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
        for (Entity e : sightings.keys()) if (!alive(e)) sightings.forget(e);
        Vec3 me = Minecraft.getInstance().player.position();
        sightings.clean(System.currentTimeMillis(), me.x, me.y, me.z);
    }

    private static boolean inView(Entity e) {
        var player = Minecraft.getInstance().player;
        return e.getBoundingBox().getCenter().subtract(player.getEyePosition()).normalize().dot(player.getViewVector(1)) > IN_VIEW;
    }

    private static void look(Entity e) {
        Config c = PaivaPack.config();
        if (e instanceof ArmorStand) {
            String name = Entities.name(e);
            if (name.indexOf('✯') < 0) return;
            Entity mob = owner(e, name);
            if (mob != null && DungeonText.dead(name)) {
                fell(mob);
            } else if (mob != null && (c.starredMobs || BloodRush.clearing())) mark(mob, STARRED);
            return;
        }
        if (!alive(e)) return;
        if (e instanceof Bat) {
            if (near(e)) mark(e, BAT);
            return;
        }
        if (e instanceof EnderMan) { // a cabeça no chão, antes de ele levantar: uma marca à parte, e só na sala do jogador
            if (Edition.FULL && c.felEsp && Texts.plain(e.getName()).equals("Dinnerbone") && DungeonMap.withMe(e.getX(), e.getZ())) marked.putIfAbsent(e, FEL);
            return;
        }
        if (!c.starredMobs && !BloodRush.clearing()) return;
        if (e instanceof Player && e != Minecraft.getInstance().player) {
            Integer color = MINIBOSSES.get(Texts.plain(e.getName()).strip());
            if (color != null) mark(e, color);
        } else if (through() && e instanceof WitherBoss w && Dungeon.boss('7') && w.getInvulnerableTicks() != ARMOR_WITHER) mark(e, WITHER);
    }

    private static void mark(Entity mob, int color) {
        if (through(color)) {
            // Morcego invisível ou montado é enfeite de outra coisa
            if (color == STARRED || !mob.isInvisible() && !mob.isPassenger()) marked.put(mob, color);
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

    /**
     * O suporte do nome é criado logo depois do mob; entre o Withermancer e o nome dele vêm as duas caveiras.
     *
     * @return nulo se o dono deste nome já morreu, mesmo que outro mob ou jogador esteja no lugar dele
     */
    static Entity owner(Entity stand, String name) {
        Entity old = owners.get(stand);
        if (old != null && !alive(old)) {
            Entity again = stand.level().getEntity(old.getId()); // saiu de vista e voltou
            if (again == null || again == old || !alive(again)) return null;
            owners.put(stand, again);
            return again;
        }
        int id = stand.getId() - (name.contains("Withermancer") ? 3 : 1);
        Entity mob = stand.level().getEntity(id);
        if (!(mob instanceof LivingEntity) || mob instanceof ArmorStand || person(mob) || flat(mob, stand) >= NEAR) mob = gone.contains(id) ? null : old != null ? old : under(stand);
        if (mob == null || person(mob) || !alive(mob)) return null;
        owners.put(stand, mob);
        return mob;
    }

    /** Uma pessoa tem id da versão 4; os mobs com corpo de jogador, não. */
    private static boolean person(Entity e) { return e instanceof Player && (e == Minecraft.getInstance().player || e.getUUID().version() == 4); }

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
