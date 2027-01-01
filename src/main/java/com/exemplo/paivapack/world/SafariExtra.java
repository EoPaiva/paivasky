package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.chat.PartyChat;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.CritterMarks;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.core.EntryHold;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.Miria;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.core.SafariList;
import com.exemplo.paivapack.core.SafariList.Biome;
import com.exemplo.paivapack.core.SafariList.Critter;
import com.exemplo.paivapack.core.SafariStyle.Notice;
import com.exemplo.paivapack.core.SafariText;
import com.exemplo.paivapack.core.ScrappyFoods;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * O que completa o Safari em volta da contagem: avisos de bioma e de partida, onde uma criatura vai reaparecer, os Scrappy, o que rende mais,
 * o que dizer ao grupo e por quem esperar na entrada. As regras seguem o Sparkling Mutuals (LGPL-2.1). Nada aqui clica, anda nem entra
 * sozinho: a trava só segura o clique do próprio jogador, que passa com o Shift.
 */
public final class SafariExtra {
    private static final long WAIT = 30_000;
    private static final long BACK = 8_000;
    private static final long HELD = 60_000;
    private static final long SAY = 3_000;
    private static final long START = 4_000;
    private static final long READY = 20_000;
    private static final int SCRAPPY = 3;
    private static final Pattern JOINED = Pattern.compile("(?:Party Finder > (\\w{1,16}) joined the .+|(?:\\[[^]]+] )?(\\w{1,16}) joined the party\\.)");

    private static final EntryHold hold = new EntryHold();
    private static final ScrappyFoods foods = new ScrappyFoods();
    /** Onde cada Scrappy foi visto pela última vez. */
    private static final Map<UUID, Vec3> scrappies = new LinkedHashMap<>();
    /** Os que o grupo já capturou: o lugar fica no painel, marcado. */
    private static final Set<UUID> taken = new java.util.HashSet<>();
    private static final long FRESH = 15_000;
    private static long scrappyAt;
    private static final Set<Biome> done = EnumSet.noneOf(Biome.class);
    private static boolean allDone, full, started, late;
    private static int fed = -1;
    private static long cooldown, said;
    private static AABB box;
    private static String boxed = "";
    private static long boxUntil;
    private static int ticks;

    private SafariExtra() { }

    static void register() {
        Config c = PaivaPack.config();
        Hud.add(new Panel("safariespera", "Entrada do Safari", "Safari entry", Stack.Side.RIGHT, () -> c.safariWait, SafariExtra::cooling, () -> List.of(Row.big(t("tente em", "try in"), "24s", Colors.WHITE))));
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay && SkyBlock.active()) for (String line : Texts.plain(message).split("\n")) heard(c, line.strip()); });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (mc.player != null && ++ticks % 20 == 0 && SkyBlock.active()) second(c); });
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> held(player, manager(entity)));
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> held(player, manager(entity)));
        UseItemCallback.EVENT.register((player, level, hand) -> held(player, ticket(player.getItemInHand(hand))));
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> held(player, ticket(player.getItemInHand(hand))));
    }

    /** @param counts vista desde o começo */
    static void begin(boolean counts) {
        done.clear();
        foods.clear();
        scrappies.clear();
        taken.clear();
        scrappyAt = 0;
        hold.clear();
        allDone = full = started = false;
        late = !counts;
        fed = -1;
        box = null;
        cooldown = 0;
    }

    private static String me() { return Minecraft.getInstance().getUser().getName(); }

    private static List<String> others() { return PartyChat.names().stream().filter(n -> !n.equalsIgnoreCase(me())).toList(); }

    /** Quem está neste servidor, pelo Tab. */
    private static Set<String> here() {
        var net = Minecraft.getInstance().getConnection();
        return net == null ? Set.of() : net.getListedOnlinePlayers().stream().map(p -> p.getProfile().name().toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
    }

    /** A ilha de onde se entra, ou o próprio Safari. */
    private static boolean near() { return Forest.safari() || Forest.torrhus(); }

    // ---- o que o servidor e o grupo dizem

    private static void heard(Config c, String text) {
        long now = System.currentTimeMillis();
        if (text.equals("You cannot join this instance!") && near() && now > cooldown) cooldown = now + WAIT;
        String[] party = SafariText.party(text);
        if (party != null && !party[0].equalsIgnoreCase(me())) hold.heard(party[0], party[1], contest());
        Matcher m = c.safariJoin && near() ? JOINED.matcher(text) : null;
        if (m == null || !m.matches()) return;
        String who = m.group(1) == null ? m.group(2) : m.group(1);
        if (!who.equalsIgnoreCase(me())) Offer.line(who + t(" entrou. ", " joined. "), t("[Ver perfil]", "[View profile]"), "pv " + who);
    }

    private static long contest() { return Miria.window(SafariKeeper.clock.get()); }

    /** O ticket do jogador ficou garantido. */
    static void ticket(Config c, boolean first) {
        String which = first ? "First-Class" : "Basic";
        Alerts.safari(Notice.TICKET, "", Colors.READY, Map.of("ticket", which));
        if (!c.safariTicketTell || others().isEmpty()) return;
        String own = first ? c.safariTicketBest : c.safariTicketText;
        PartyChat.tell(own.isEmpty() ? first ? "First-Class Ticket earned!" : "Ticket earned!" : own);
    }

    private static void second(Config c) {
        if (c.miriaAlerts && c.safariNotices && hold.ready(contest(), others(), SafariKeeper.ticket())) Alerts.safari(Notice.PARTY_READY, "", Colors.READY, Map.of());
        if (full || !Critters.playing() || !Forest.safari()) return;
        List<String> others = others();
        if (others.isEmpty() || !here().containsAll(others.stream().map(n -> n.toLowerCase(Locale.ROOT)).toList())) return;
        full = true;
        if (c.safariNotices && !late) Alerts.safari(Notice.FULL_PARTY, "", Colors.READY, Map.of());
    }

    // ---- a partida

    /** @param left o que falta em cada bioma; sem um bioma, ainda não se sabe @param bag o que está com o jogador */
    static void read(Config c, Biome where, Map<Biome, List<Critter>> left, Map<String, Integer> bag, int food, Set<String> wanted, java.util.function.Function<Biome, Long> split) {
        long time = Critters.time();
        for (Biome b : Biome.values()) {
            if (left.get(b) == null || !left.get(b).isEmpty() || !done.add(b)) continue;
            if (time < READY) continue; // já estava pronto quando a contagem começou
            if (c.safariNotices) Alerts.safari(Notice.BIOME, "", Colors.soft(c.safariStyle.tint(b, b.color)), Map.of("biome", b.label));
            if (c.safariDoneTell && b == where && !others().isEmpty()) PartyChat.tell(b.label.toLowerCase(Locale.ROOT).charAt(0) + "d");
        }
        if (!allDone && done.size() == Biome.values().length) {
            allDone = true;
            if (c.safariNotices && time > READY) Alerts.safari(Notice.RUN, "", Colors.READY, Map.of());
        }
        if (where == Biome.FOREST) {
            if (fed > 0 && food == 0 && c.safariNotices && left.containsKey(Biome.FOREST) && left.get(Biome.FOREST).stream().anyMatch(x -> SafariList.BIRDS.contains(x.name()))) Alerts.safari(Notice.FEEDER, "", Colors.DANGER, Map.of());
            fed = food;
        } else fed = -1;
        if (started || time < START) return;
        started = true;
        if (late || !c.safariStartTell || time > READY || others().isEmpty()) return;
        List<String> items = new ArrayList<>();
        Set<String> who = new java.util.LinkedHashSet<>();
        CritterMarks.DROPS.forEach((item, uses) -> {
            int n = bag.getOrDefault(item, 0);
            if (n == 0) return;
            items.add(n + "x " + item);
            if (wanted != null) uses.stream().map(SafariList::named).filter(x -> wanted.contains(x.key())).forEach(x -> who.add(x.name()));
        });
        if (!items.isEmpty()) PartyChat.tell(t("Preciso usar: ", "Need to use: ") + String.join(", ", items) + (who.isEmpty() ? "" : t(". Alguém quer sparkling de ", ". Someone needs sparkling ") + String.join(", ", who)) + t(". Esperem, por favor.", ". Please wait."));
    }

    // ---- a cápsula

    /** Guarda onde a criatura estava: se ela escapar, volta para lá. */
    static void thrown(AABB at, String name) {
        box = AABB.ofSize(new Vec3(at.getCenter().x, at.minY + 0.35, at.getCenter().z), 0.55, 0.55, 0.55);
        boxed = name;
        boxUntil = System.currentTimeMillis() + HELD;
    }

    static void escaped() { if (box != null) boxUntil = System.currentTimeMillis() + BACK; }

    static void caught(String name, long now) {
        if (name.equals(boxed)) box = null;
        if (name.equals("Scrappy")) scrappyAt = now;
    }

    static void draw(Config c) {
        if (c.safariRecatch && box != null && System.currentTimeMillis() < boxUntil && (Critters.esp(c) || Entities.sees(box.getCenter()))) {
            Critter critter = SafariList.named(boxed);
            int color = critter == null ? Colors.MOON : Critters.color(c, critter);
            if (Critters.esp(c)) Draw.through(Kind.CRITTER, box, color);
            else Draw.visible(Kind.CRITTER, box, color);
            Draw.tag(Kind.CRITTER, box.getCenter().add(0, 0.5, 0), t("Recapturar · ", "Recatch · ") + Critters.called(c, boxed), color, false, 1);
        }
    }

    // ---- Scrappy

    /** @param bodies os que o jogo mostra @param around os números do resto que está carregado */
    static void scrappies(Config c, List<Entity> bodies, java.util.Collection<Integer> around, boolean over) {
        if (!c.safariScrappy) return;
        Map<UUID, Integer> ids = new HashMap<>();
        boolean esp = Edition.FULL && c.safariEsp;
        for (Entity e : bodies) {
            ids.put(e.getUUID(), e.getId());
            // Só entra na lista depois de visto; o resto é do ESP, que é da Completa e vem desligado
            if (scrappies.containsKey(e.getUUID()) || esp || Entities.sees(e.getBoundingBox().getCenter())) scrappies.put(e.getUUID(), e.position());
        }
        foods.see(ids, around);
        var player = Minecraft.getInstance().player;
        // Perto do lugar e sem ele lá: foi capturado ou andou
        taken.removeIf(ids::containsKey);
        for (UUID id : List.copyOf(scrappies.keySet())) {
            if (ids.containsKey(id) || taken.contains(id) || player.position().distanceTo(scrappies.get(id)) >= 24) continue;
            if (over || System.currentTimeMillis() - scrappyAt < FRESH) taken.add(id);
            else scrappies.remove(id);
        }
    }

    /** O que ele come, para escrever no lugar do nome; nulo enquanto não se sabe. */
    static ScrappyFoods.Food food(Config c, Entity body) { return c.safariScrappy ? foods.food(body.getUUID()) : null; }

    /** Os lugares em que um armadillo foi visto, em ordem. */
    record Spot(Vec3 at, ScrappyFoods.Food food, boolean taken) { }

    static List<Spot> spots() {
        return scrappies.entrySet().stream().map(e -> new Spot(e.getValue(), foods.food(e.getKey()), taken.contains(e.getKey())))
                .sorted(Comparator.comparingDouble((Spot p) -> p.at.x).thenComparingDouble(p -> p.at.y).thenComparingDouble(p -> p.at.z)).toList();
    }

    // ---- painéis

    private static List<Row> cooling() {
        long left = cooldown - System.currentTimeMillis();
        return left <= 0 ? List.of() : List.of(Row.big(t("tente em", "try in"), (left + 999) / 1000 + "s", Colors.WHITE));
    }

    // ---- a entrada

    private static boolean ticket(net.minecraft.world.item.ItemStack held) { return !held.isEmpty() && Texts.plain(held.getHoverName()).contains("Critter Safari Ticket"); }

    /** O dono do balcão pode ser um boneco com o nome flutuando por perto. */
    private static boolean manager(Entity e) {
        if (!guards(PaivaPack.config()) || !SkyBlock.active() || !near()) return false;
        if (named(e)) return true;
        return e.level().getEntities(e, e.getBoundingBox().inflate(0.5, 2, 0.5), SafariExtra::named).size() > 0;
    }

    private static boolean named(Entity e) { return e.hasCustomName() && Texts.plain(e.getCustomName()).strip().equalsIgnoreCase("Safari Manager"); }

    private static boolean guards(Config c) { return c.safariGuard || c.safariPause || c.safariContestHold; }

    /** O concurso começou ou acabou. O líder avisa o grupo e passa a esperar o ticket de cada um. */
    static void contest(Config c, boolean open) {
        hold.forgive();
        List<String> others = others();
        if (!open || !c.safariContestHold || !c.miria || others.isEmpty() || !PartyChat.mayLead()) return;
        hold.owe(others);
        PartyChat.tell("New Contest Started!");
    }

    private static InteractionResult held(Player player, boolean entry) {
        Config c = PaivaPack.config();
        if (!entry || !guards(c) || player != Minecraft.getInstance().player || !SkyBlock.active() || !near()) return InteractionResult.PASS;
        if (Minecraft.getInstance().hasShiftDown()) {
            hold.forgive();
            return InteractionResult.PASS;
        }
        // Na ilha, os outros podem estar em outro servidor: lá só conta quem pediu pausa
        List<String> others = others();
        List<String> wait = hold.waiting(others, c.safariGuard && Forest.safari() ? here() : null, c.safariPause);
        if (wait.isEmpty()) return InteractionResult.PASS;
        long now = System.currentTimeMillis();
        if (now - said > SAY) {
            said = now;
            Offer.say(t("Falta esperar: ", "Still waiting for: ") + String.join(", ", wait) + t(". Segure Shift para entrar assim mesmo.", ". Hold Shift to enter anyway."), 0xFFD58A);
        }
        return InteractionResult.FAIL;
    }
}
