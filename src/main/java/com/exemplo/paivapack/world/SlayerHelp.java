package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.BossOwners;
import com.exemplo.paivapack.core.CarryBook;
import com.exemplo.paivapack.core.CombatText;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.MarkStyle;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.SlayerSigns.Kind;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** O que o boss do jogador está fazendo, dito com um aviso ou uma marca. Só lê placas e blocos que já estão à vista. */
public final class SlayerHelp {
    private static final double SOON = 0.9;
    private static final int MINI = 0x5FD0E6;

    private static final List<ArmorStand> signs = new ArrayList<>();
    private static final List<Entity> minis = new ArrayList<>();
    private static final Set<Integer> told = new HashSet<>();
    /** Os suportes que vestem algo na cabeça: beacons no ar, cabeças que perseguem, molas de velas. */
    private static final List<ArmorStand> heads = new ArrayList<>();
    private static final Map<Kind, SlayerTactic> tactics = new EnumMap<>(Kind.class);
    private static Kind kind;
    private static LivingEntity boss;
    private static Vec3 last;
    /** A pessoa que o jogador está ajudando, ou nulo. O boss dele mesmo vem sempre antes. */
    private static String helping;
    private static long helpedAt;
    private static boolean soon;
    /** Quando o casulo abre e quando a Vengeance bate; zero se não há. Tempos do Athen (BSD-3). */
    private static long cocoonAt;
    private static long vengeanceAt;
    private static final long WAIT = 6000;
    private static final String CALL = "call slayer";
    /** Dá tempo de o Auto-Slayer do servidor começar a próxima. */
    private static final long BEFORE_CALL = 2000;
    private static long callAt;
    private static final Set<String> DAGGERS = Set.of("STARRED_HEARTFIRE_DAGGER", "HEARTFIRE_DAGGER", "BURSTFIRE_DAGGER", "FIREDUST_DAGGER");
    /** Sem ver a placa de quem ele ajuda por este tempo, a ajuda acaba. */
    private static final long LEFT = 10_000;
    /** O boss pisca e se teleporta: a placa some por instantes e o alvo continua o mesmo. */
    private static final double SAME = 40;
    /** Quantas leituras seguidas outro mob precisa ficar embaixo da placa para ser ele o boss: 1 segundo. */
    private static final int DOUBTS = 5;
    /** Quem usa /nick não acha a placa com o próprio nome: depois deste tempo vale a do boss mais perto. */
    private static final long NICKED = 3000;
    private static final double NICK_NEAR = 12;
    private static int doubts;
    private static long fightAt;
    private static boolean named;
    private static String mission = "";
    /** A última pessoa que ele ajudou: o boss dela nunca é o dele. */
    private static String friend;
    /** O jogador bateu no boss deste cliente com o dele mesmo vivo: a ajuda fica nesse. */
    private static boolean chosen;
    /** A ajuda começou por ser um cliente, e acaba quando o carry dele acaba. */
    private static boolean hired;
    /** Até onde procurar o boss de um cliente de carry. */
    private static final double CARRY = 32;

    /** O boss de um cliente que luta ao lado do principal. */
    private static final class Ally {
        LivingEntity body;
        Vec3 at;
        long seen;
        int doubts;
    }

    private static final Map<String, Ally> allies = new HashMap<>();

    private SlayerHelp() { }

    static LivingEntity boss() { return boss != null && boss.isAlive() ? boss : null; }

    public static void register() {
        Config c = PaivaPack.config();
        SkyBlock.onLeave(SlayerHelp::clear);
        DaggerMode.register();
        tactics.put(Kind.ZOMBIE, new RevenantHelp());
        tactics.put(Kind.SPIDER, new BroodfatherHelp());
        tactics.put(Kind.WOLF, new PackmasterHelp());
        tactics.put(Kind.ENDERMAN, new VoidgloomHelp());
        tactics.put(Kind.BLAZE, new DemonlordHelp());
        tactics.put(Kind.VAMPIRE, new BloodfiendHelp());
        Hud.add(new Panel("slayertempos", "Luta de slayer", "Slayer fight", Stack.Side.RIGHT, () -> c.slayerTimers || c.slayerHelp, SlayerHelp::timers,
                () -> List.of(Row.big("Beacon", "3.2", Colors.DANGER), Row.bar(t("Escudo", "Shield"), t("57 golpes", "57 hits"), SlayerTactic.BODY, 0.57), Row.of("Vengeance", "3.1"))));
        SkyBlock.onRead(() -> {
            double progress = CombatText.progress(SkyBlock.board());
            boolean close = progress >= SOON && progress < 1;
            if (c.slayerAlerts && close && !soon) Alerts.show(t("Boss chegando", "Boss coming"), Colors.WHITE);
            soon = close;
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay && SkyBlock.active()) chat(Texts.plain(message).strip()); });
        SkyBlock.onRead(() -> { if (kind != null && !on()) over(); });
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (SkyBlock.active() && c.slayerHelp && entity instanceof LivingEntity mob) help(c, mob);
            return InteractionResult.PASS;
        });
        Entities.watch(SlayerHelp::on, () -> {
            signs.clear();
            heads.clear();
        }, e -> {
            if (!(e instanceof ArmorStand stand)) return;
            if (stand.hasCustomName()) signs.add(stand);
            if (!stand.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) heads.add(stand);
        }, SlayerHelp::fight);
        Entities.watch(() -> c.minibosses && CombatText.quest(SkyBlock.board()) != null, minis::clear, e -> {
            if (!(e instanceof ArmorStand) || !e.hasCustomName()) return;
            String name = CombatText.miniboss(Texts.plain(e.getCustomName()));
            Entity mob = name == null ? null : StarredMobs.under(e);
            if (mob == null || !Entities.visible(mob)) return;
            minis.add(mob);
            if (told.add(mob.getId())) Alerts.show(name, MINI);
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            call();
            SlayerTactic now = kind == null || mc.player == null || mc.level == null ? null : tactic();
            if (now != null) now.tick(System.currentTimeMillis());
        });
        WorldDrawing.add(SlayerHelp::draw);
    }

    private static void clear() {
        signs.clear();
        minis.clear();
        told.clear();
        callAt = 0;
        friend = null;
        over();
    }

    private static void over() {
        boss = null;
        last = null;
        kind = null;
        helping = null;
        doubts = 0;
        fightAt = 0;
        named = chosen = hired = false;
        mission = "";
        allies.clear();
        cocoonAt = vengeanceAt = 0;
        heads.clear();
        signs.clear();
        tactics.values().forEach(SlayerTactic::clear);
    }

    /** A missão do jogador acabou. Se um cliente ainda luta por perto, o que o boss dele lançou continua valendo. */
    private static void done() {
        if (helping == null ? allies.isEmpty() : !client(helping)) {
            over();
            return;
        }
        if (helping == null) turn(null, Minecraft.getInstance().player.position());
        allies.remove(me());
        cocoonAt = vengeanceAt = fightAt = 0;
        named = false;
    }

    private static boolean on() {
        Config c = PaivaPack.config();
        return (c.slayerHelp || c.slayerTimers || c.slayerOutline) && (Activity.slayer.fighting() || helping != null || carrying(c));
    }

    private static boolean carrying(Config c) { return c.slayerCarry && c.carryCount && c.carries.stream().anyMatch(k -> !k.finished()); }

    private static boolean client(String name) {
        Config c = PaivaPack.config();
        return c.slayerCarry && c.carryCount && CarryBook.waits(c.carries, name);
    }

    private static String me() { return Minecraft.getInstance().player.getGameProfile().name(); }

    /** Se o boss desta pessoa conta como o do jogador: o dele mesmo ou o de um cliente de carry. */
    static boolean ally(String name) { return client(name) || Activity.slayer.fighting() && name.equals(me()); }

    /** A ajuda desta luta, ou nulo se ela está desligada. */
    private static SlayerTactic tactic() {
        Config c = PaivaPack.config();
        SlayerTactic now = kind == null || !c.slayerHelp || !on() ? null : tactics.get(kind);
        return now != null && now.on(c) ? now : null;
    }

    static boolean running(SlayerTactic one) { return tactic() == one; }

    /** De quem é o boss desta luta. */
    static String owner() { return helping != null ? helping : me(); }

    /** O jogador bateu em um boss: a ajuda passa a valer nesse, se é o dele, o de um cliente ou o de um amigo. */
    private static void help(Config c, LivingEntity mob) {
        if (mob == boss) {
            if (helping != null) helpedAt = System.currentTimeMillis();
            return;
        }
        for (Entity e : mob.level().getEntities(mob, mob.getBoundingBox().inflate(0.6, 3, 0.6), e -> e instanceof ArmorStand && e.hasCustomName())) {
            String owner = BossOwners.owner(Texts.plain(e.getCustomName()));
            if (owner == null || owner.equals(owner())) continue;
            boolean mine = owner.equals(me());
            if (mine ? !Activity.slayer.fighting() : !client(owner) && (!c.slayerFriends || Activity.slayer.fighting())) continue;
            if (helping != null && !client(helping) || !mine && !client(owner)) over();
            turn(mine ? null : owner, mob.position());
            chosen = !mine;
            return;
        }
    }

    /** Muda de boss sem esquecer o que os outros já lançaram: um beacon no chão continua valendo. */
    private static void turn(String to, Vec3 at) {
        if (kind == Kind.WOLF) tactics.get(kind).clear();
        helping = to;
        hired = to != null && client(to);
        helpedAt = System.currentTimeMillis();
        chosen = false;
        mission = "";
        boss = null;
        last = at;
        doubts = 0;
        allies.remove(to == null ? me() : to);
    }

    private static void chat(String text) {
        Config c = PaivaPack.config();
        if (c.slayerTimers && text.equals("YOU COCOONED YOUR SLAYER BOSS")) {
            cocoonAt = System.currentTimeMillis() + WAIT;
            Alerts.show(t("Boss no casulo", "Boss cocooned"), Colors.READY);
        }
        SlayerTactic now = tactic();
        if (now != null) now.chat(text, System.currentTimeMillis());
        switch (text) {
            case "NICE! SLAYER BOSS SLAIN!" -> {
                done();
                if (c.slayerAlerts) best(c);
                maddox(c, t("Próximo boss. ", "Next boss. "));
            }
            case "SLAYER QUEST FAILED!" -> {
                done();
                if (c.slayerAlerts) Alerts.show(t("Missão de slayer perdida", "Slayer quest failed"), Colors.DANGER);
                maddox(c, t("Começar de novo. ", "Start again. "));
            }
            case "SLAYER QUEST STARTED!" -> callAt = 0; // o Auto-Slayer começou outra sozinho
            default -> { }
        }
    }

    /** Liga sozinho se há um telefone no inventário; senão, oferece o botão. O telefone não funciona no Rift. */
    private static void maddox(Config c, String why) {
        if (SkyBlock.area().contains("Rift")) return;
        if (c.maddoxAuto && phone()) callAt = System.currentTimeMillis() + BEFORE_CALL;
        else if (c.maddox) Offer.line(why, t("[Ligar para o Maddox]", "[Call Maddox]"), CALL);
    }

    private static boolean phone() {
        for (ItemStack stack : Minecraft.getInstance().player.getInventory().getNonEquipmentItems()) {
            String id = SkyBlockItem.id(stack);
            if (id != null && id.startsWith("ABIPHONE")) return true;
        }
        return false;
    }

    /** Uma ligação por boss. A missão quem escolhe é o jogador, no menu que abre. */
    private static void call() {
        if (callAt == 0 || System.currentTimeMillis() < callAt) return;
        callAt = 0;
        if (SkyBlock.active() && PaivaPack.config().maddoxAuto) KeyCommands.send(CALL);
    }

    /** O painel já somou esta luta, porque ele ouve o chat antes. */
    private static void best(Config c) {
        String quest = CombatText.quest(SkyBlock.board());
        long time = Activity.slayer.last();
        if (quest == null || time <= 0) return;
        Long before = c.slayerBests.get(quest);
        if (before != null && before <= time) return;
        c.slayerBests.put(quest, time);
        c.save();
        if (before != null) Offer.say(t("Novo recorde: ", "New best: ") + quest + ", " + SkyTime.clock(time) + t(" (era ", " (was ") + SkyTime.clock(before) + ")", Colors.READY);
    }

    private static void fight() {
        Minecraft mc = Minecraft.getInstance();
        Config c = PaivaPack.config();
        long now = System.currentTimeMillis();
        boolean fighting = Activity.slayer.fighting();
        if (hired && !client(helping)) over();
        if (helping != null && fighting && !(chosen && client(helping))) { // o do próprio jogador nasceu
            friend = helping;
            if (client(helping)) turn(null, mc.player.position());
            else over();
        }
        if (!fighting && (helping == null || client(helping) && boss() == null && now - helpedAt > 1500)) {
            ArmorStand next = closest(s -> client(BossOwners.owner(Texts.plain(s.getCustomName()))), CARRY);
            if (next != null) {
                String name = BossOwners.owner(Texts.plain(next.getCustomName()));
                if (!name.equals(helping)) turn(name, next.position());
            } else if (helping == null) {
                if (kind != null) over();
                return;
            }
        }
        String owner = owner();
        List<Vec3> rivals = new ArrayList<>();
        ArmorStand mine = null;
        for (ArmorStand s : signs) {
            String of = BossOwners.owner(Texts.plain(s.getCustomName()));
            if (of == null) continue;
            if (!of.equals(owner)) {
                if (!ally(of)) rivals.add(s.position());
            }
            else if (mine == null || last != null && s.distanceToSqr(last) < mine.distanceToSqr(last)) mine = s;
        }
        if (helping == null) {
            if (fightAt == 0) fightAt = now;
            named |= mine != null;
            if (!named && now - fightAt > NICKED) {
                long age = now - fightAt + 2000;
                mine = closest(s -> {
                    String of = BossOwners.owner(Texts.plain(s.getCustomName()));
                    // Só um boss que nasceu junto com a luta: o que já estava ali é de outra pessoa
                    return !of.equals(friend) && !client(of) && !other(of) && s.tickCount * 50L <= age;
                }, NICK_NEAR);
            }
            if (mine != null) rivals.remove(mine.position());
        } else {
            // Dividido em dois demônios, o Blaze fica um bom tempo sem placa nenhuma com o nome da pessoa
            if (mine != null) helpedAt = now;
            else if (now - helpedAt > (kind == Kind.BLAZE ? LEFT * 6 : LEFT)) {
                over();
                return;
            }
        }
        String read = quest(mine);
        if (!read.isEmpty()) mission = read; // a placa pode chegar atrasada
        String quest = mission;
        Kind found = Kind.of(quest);
        if (found != null && found != kind) {
            if (kind != null) tactics.get(kind).clear();
            kind = found;
            boss = null;
            allies.clear();
        }
        if (kind == null) return;
        LivingEntity seen = mine == null ? null : mob(mine, e -> fits(kind, e));
        // No teleporte a placa chega depois do boss, e embaixo dela pode estar outro mob: só vale trocar se ele continuar lá. No Sven 5
        // a placa vai com o lobo possuído, e o boss continua sendo o primeiro que ela mostrou
        boolean kept = boss != null && boss.isAlive() && !boss.isRemoved();
        doubts = seen != null && kept && seen != boss && kind != Kind.WOLF ? doubts + 1 : 0;
        if (seen != null && (!kept || doubts >= DOUBTS)) {
            if (kept) tactics.get(kind).clear();
            boss = seen;
            doubts = 0;
        }
        else if (boss != null && (!boss.isAlive() || boss.isRemoved() || boss.distanceToSqr(mc.player) > SAME * SAME)) boss = null;
        if (boss != null) last = boss.position();
        else if (mine != null) last = mine.position();
        else if (last == null) last = mc.player.position();
        together(now);
        List<LivingEntity> bosses = new ArrayList<>();
        if (boss != null) bosses.add(boss);
        for (Ally a : allies.values()) if (a.body != null && a.body != boss) bosses.add(a.body);
        // Os que estão no mesmo lugar são placas de outra pessoa que passou por cima, não outro boss
        LivingEntity body = boss;
        if (body != null) rivals.removeIf(r -> r.subtract(body.position()).horizontalDistanceSqr() < 0.25);
        if (c.slayerTimers && boss != null && now >= vengeanceAt && DAGGERS.contains(SkyBlockItem.id(mc.player.getMainHandItem()))) {
            for (ArmorStand s : signs) if (flat(s, boss) < 2.25 && Texts.plain(s.getCustomName()).contains("ASHEN ♨7")) vengeanceAt = now + WAIT;
        }
        SlayerTactic tactic = tactic();
        if (tactic != null) tactic.read(new SlayerTactic.Scene(boss, last, quest, signs, heads, bosses, allies.values().stream().map(a -> a.at).toList(), rivals), now);
    }

    /** A placa de dono mais perto do jogador. */
    private static ArmorStand closest(Predicate<ArmorStand> fits, double range) {
        Entity to = Minecraft.getInstance().player;
        ArmorStand best = null;
        for (ArmorStand s : signs) {
            if (s.distanceToSqr(to) > range * range || BossOwners.owner(Texts.plain(s.getCustomName())) == null || !fits.test(s)) continue;
            if (best == null || s.distanceToSqr(to) < best.distanceToSqr(to)) best = s;
        }
        return best;
    }

    /** Os bosses dos clientes que lutam ao mesmo tempo, e o do próprio jogador se a ajuda está no de um cliente. */
    private static void together(long now) {
        String owner = owner();
        for (ArmorStand s : signs) {
            String of = BossOwners.owner(Texts.plain(s.getCustomName()));
            if (of == null || of.equals(owner) || !ally(of)) continue;
            LivingEntity seen = mob(s, e -> fits(kind, e));
            Ally a = allies.get(of);
            if (a == null) {
                if (seen == null) continue; // outro tipo de boss
                allies.put(of, a = new Ally());
            }
            boolean kept = a.body != null && a.body.isAlive() && !a.body.isRemoved();
            a.doubts = seen != null && kept && seen != a.body ? a.doubts + 1 : 0;
            if (seen != null && (!kept || a.doubts >= DOUBTS)) {
                a.body = seen;
                a.doubts = 0;
            }
            a.at = a.body == null ? s.position() : a.body.position();
            a.seen = now;
        }
        allies.values().removeIf(a -> now - a.seen > (kind == Kind.BLAZE ? LEFT * 6 : LEFT) || kind != Kind.BLAZE && a.body != null && a.body.isDeadOrDying());
        allies.keySet().removeIf(n -> n.equals(owner) || !ally(n));
        for (Ally a : allies.values()) if (a.body != null && (!a.body.isAlive() || a.body.isRemoved())) a.body = null;
    }

    /** Se há outro jogador com este nome por perto. */
    private static boolean other(String name) {
        Minecraft mc = Minecraft.getInstance();
        return mc.level.players().stream().anyMatch(p -> p != mc.player && p.getGameProfile().name().equals(name));
    }

    /** O boss e o nível: do placar se é o do jogador, da placa do nome se é o de outra pessoa. */
    private static String quest(ArmorStand mine) {
        String own = CombatText.quest(SkyBlock.board());
        if (helping == null && own != null) return own;
        if (mine != null) for (ArmorStand s : signs) {
            if (flat(s, mine) > 2.25 || Math.abs(s.getY() - mine.getY()) > 2) continue;
            String text = Texts.plain(s.getCustomName());
            if (Kind.of(text) == null) continue;
            String full = CombatText.quest(List.of(text));
            return full == null ? text : full;
        }
        return "";
    }

    private static boolean fits(Kind kind, LivingEntity e) {
        return switch (kind) {
            case ZOMBIE -> e instanceof Zombie;
            case SPIDER -> e instanceof Spider;
            case WOLF -> e instanceof Wolf;
            case ENDERMAN -> e instanceof EnderMan;
            case BLAZE -> e instanceof Blaze;
            case VAMPIRE -> e instanceof Avatar;
        };
    }

    /** O mob embaixo desta placa. No aperto, o que nasceu junto com ela. */
    static LivingEntity mob(ArmorStand sign, Predicate<LivingEntity> fits) {
        LivingEntity best = null;
        for (Entity e : sign.level().getEntities(sign, sign.getBoundingBox().inflate(0.8, 3.5, 0.8), e -> e instanceof LivingEntity l && l.isAlive() && !(e instanceof ArmorStand)
                && e != Minecraft.getInstance().player && fits.test(l))) {
            if (best == null || worse(best, sign) > worse(e, sign)) best = (LivingEntity) e;
        }
        return best;
    }

    /** Quanto menor, mais a placa é deste mob: perto, criada logo depois dele e com a mesma idade. */
    static double worse(Entity e, Entity sign) {
        int after = sign.getId() - e.getId();
        return Math.round(flat(e, sign) * 2) * 1000.0 + (after > 0 && after < 6 ? 0 : 1500) + Math.min(900, Math.abs(e.tickCount - sign.tickCount));
    }

    static double flat(Entity a, Entity b) {
        double x = a.getX() - b.getX();
        double z = a.getZ() - b.getZ();
        return x * x + z * z;
    }

    /** Quanto acima dos pés do mob acaba a pilha de placas dele: uma dica só se lê acima dela. */
    static double top(LivingEntity mob) {
        double top = mob.getBbHeight() + 0.4;
        for (ArmorStand s : signs) if (!s.isRemoved() && flat(s, mob) < 2.25 && Math.abs(s.getY() - mob.getY()) < 5) top = Math.max(top, s.getY() - mob.getY() + s.getBbHeight() + 0.5);
        return top + 0.6;
    }

    /** O meio da cabeça que o suporte veste. O suporte em si não tem tamanho e fica bem embaixo dela. */
    static Vec3 head(ArmorStand e) {
        return e.getPosition(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true)).add(0, e.isSmall() ? 0.95 : 1.7, 0);
    }

    private static void draw(Vec3 camera) {
        Config c = PaivaPack.config();
        if (c.minibosses) for (Entity e : minis) if (e.isAlive()) Draw.visible(MarkStyle.Kind.SLAYER, Entities.box(e).inflate(0.05), MINI);
        if (kind == null || !on()) return;
        SlayerTactic tactic = tactic();
        LivingEntity mob = boss();
        if (c.slayerOutline && mob != null && Entities.visible(mob) && !(tactic instanceof DemonlordHelp blaze && blaze.paints(mob))) {
            Draw.visible(MarkStyle.Kind.SLAYER, Entities.box(mob).inflate(0.05), tactic == null ? SlayerTactic.BODY : tactic.color());
        }
        if (c.slayerOutline) for (Ally a : allies.values()) {
            if (a.body == null || !a.body.isAlive() || !Entities.visible(a.body) || tactic instanceof DemonlordHelp blaze && blaze.paints(a.body)) continue;
            Draw.visible(MarkStyle.Kind.SLAYER, Entities.box(a.body).inflate(0.05), SlayerTactic.BODY);
        }
        // Um pouco à frente do olho, bem no meio da tela
        if (tactic != null) tactic.draw(camera.add(new Vec3(Minecraft.getInstance().gameRenderer.mainCamera().forwardVector()).scale(0.5)), System.currentTimeMillis());
    }

    private static List<Row> timers() {
        long now = System.currentTimeMillis();
        List<Row> rows = new ArrayList<>();
        SlayerTactic tactic = tactic();
        if (tactic != null) tactic.rows(rows, now);
        if (!PaivaPack.config().slayerTimers) return rows;
        if (cocoonAt > now) rows.add(Row.of(t("Casulo", "Cocoon"), seconds(cocoonAt - now)));
        if (vengeanceAt > now) rows.add(Row.of("Vengeance", seconds(vengeanceAt - now), vengeanceAt - now < 1000 ? Colors.DANGER : Colors.WHITE));
        return rows;
    }

    static String seconds(long millis) { return Math.max(0, millis) / 1000 + "." + Math.max(0, millis) % 1000 / 100; }
}
