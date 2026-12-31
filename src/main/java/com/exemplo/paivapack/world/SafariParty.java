package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.chat.PartyChat;
import com.exemplo.paivapack.core.Brand;
import com.exemplo.paivapack.core.HotspotPlan;
import com.exemplo.paivapack.core.InviteList;
import com.exemplo.paivapack.core.PartyCommands;
import com.exemplo.paivapack.core.PartyTurn;
import com.exemplo.paivapack.core.SafariList;
import com.exemplo.paivapack.core.SafariList.Biome;
import com.exemplo.paivapack.core.SafariList.Critter;
import com.exemplo.paivapack.core.SafariText;
import com.exemplo.paivapack.core.Tree;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.player.PlayerSource;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;

/** O Safari em grupo: quem fica com qual hotspot, a resposta única ao que alguém pergunta e quem chamar quando aparece uma brilhante. */
public final class SafariParty {
    public static final Vault<InviteList.Book> INVITES = new Vault<>("convites", InviteList.Book.class, InviteList.Book::new);
    /** Entre a busca de um amigo e a do seguinte. */
    private static final long GAP = 2000;
    private static final Pattern PRESENCE = Pattern.compile("(?:Friend|Guild) > (?:\\[[^]]+] )?(\\w{1,16}) (joined|left)\\.");
    private static final HotspotPlan plan = new HotspotPlan();
    private static final PartyTurn turn = new PartyTurn();
    /** @param people de quem é preciso saber @param free responde sozinho; senão, aparece um botão */
    private record Question(boolean mutual, String who, List<PlayerSource.Lookup> people, boolean free) { }

    private static final Map<String, Question> questions = new LinkedHashMap<>();
    private static final Map<String, Boolean> seen = new HashMap<>();
    private static final Deque<String> queue = new ArrayDeque<>();
    private static PlayerSource.Lookup checking;
    private static long nextCheck;
    private static Map<String, Biome> shares = Map.of();
    private static boolean told;

    private SafariParty() { }

    static void register() {
        var c = PaivaPack.config();
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay && SkyBlock.active()) heard(Texts.plain(message)); });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (mc.player != null) tick(System.currentTimeMillis()); });
        SkyBlock.onLeave(() -> {
            turn.clear();
            questions.clear();
        });
        Hud.add(new Panel("safarihotspot", "Hotspots do grupo", "Party hotspots", Stack.Side.RIGHT, () -> c.safariHotspot, SafariParty::rows, () -> List.of(
                Row.of(t("Você", "You"), "Icy", Colors.READY), Row.of("Ana", "Forest (Icy)", Colors.soft(Biome.FOREST.color)), Row.of("Beto", "Haunted", Colors.soft(Biome.HAUNTED.color)))));
    }

    private static String me() { return Minecraft.getInstance().getUser().getName(); }

    /** O grupo com o jogador, mesmo quando o servidor não o cita. */
    private static List<String> party() {
        List<String> all = new ArrayList<>(PartyChat.names());
        if (all.stream().noneMatch(n -> n.equalsIgnoreCase(me()))) all.add(me());
        return all;
    }

    private static void heard(String text) {
        long now = System.currentTimeMillis();
        Matcher m = PRESENCE.matcher(text);
        if (m.matches()) seen.put(m.group(1).toLowerCase(Locale.ROOT), m.group(2).equals("joined"));
        String[] said = SafariText.party(text);
        if (said == null) return;
        turn.heard(said[0], said[1], me());
        if (!said[0].equalsIgnoreCase(me())) plan.heard(said[0], said[1], now);
        PartyCommands.Ask ask = PaivaPack.config().safariAsk ? PartyCommands.read(text) : null;
        if (ask != null) asked(ask, now);
    }

    // ---- hotspots

    static void begin(long now) {
        plan.begin(now);
        shares = Map.of();
        told = false;
    }

    /** O servidor disse o hotspot do jogador. */
    static void spot(Biome real) {
        var c = PaivaPack.config();
        plan.mine(me(), real, c.hotspotOrder, System.currentTimeMillis());
        if (c.safariHotspotTell && party().size() > 1) PartyChat.tell(HotspotPlan.write(real, c.hotspotOrder, plan.wins(me())));
    }

    private static void share(long now) {
        if (!PaivaPack.config().safariHotspot || !Critters.playing()) return;
        shares = plan.plan(party(), now);
        Biome mine = share(me());
        if (told || mine == null) return;
        told = true;
        if (PaivaPack.config().safariHotspotAll && PartyChat.mayLead() && party().size() > 1)
            PartyChat.tell(shares.entrySet().stream().map(e -> e.getKey() + ": " + e.getValue().label).collect(Collectors.joining(", ")));
        HotspotPlan.Claim own = plan.claim(me());
        Alerts.show(t("Seu bioma: ", "Your biome: ") + mine.label, own == null || own.real() == mine ? "" : t("seu hotspot é ", "your hotspot is ") + own.real().label, Colors.soft(mine.color), 1.5F);
    }

    private static Biome share(String who) { return shares.entrySet().stream().filter(e -> e.getKey().equalsIgnoreCase(who)).map(Map.Entry::getValue).findFirst().orElse(null); }

    private static List<Row> rows() {
        if (!Critters.playing() || party().size() < 2) return List.of();
        List<Row> rows = new ArrayList<>();
        for (String who : party()) {
            boolean own = who.equalsIgnoreCase(me());
            HotspotPlan.Claim c = plan.claim(who);
            Biome got = share(who);
            String name = own ? t("Você", "You") : who;
            if (c == null && got == null) rows.add(Row.of(name, t("não disse", "not said"), Colors.DIM));
            else if (got == null) rows.add(Row.of(name, c.real().label, Colors.DIM));
            else rows.add(Row.of(name, got.label + (c == null || c.real() == got ? "" : " (" + c.real().label + ")"), own ? Colors.READY : Colors.soft(got.color)));
        }
        return rows;
    }

    // ---- perguntas com a mesma resposta para todos

    private static void asked(PartyCommands.Ask ask, long now) {
        boolean mutual = Set.of("mutual", "mutuals", "mutuas", "nenhum").contains(ask.what());
        if (!mutual && !Set.of("sparkling", "sparklings", "sp", "brilhantes").contains(ask.what()) || !ask.arg().isEmpty() && !InviteList.valid(ask.arg())) return;
        String who = ask.arg().isEmpty() ? ask.who() : ask.arg();
        String key = mutual ? "" : who.toLowerCase(Locale.ROOT);
        boolean free = PaivaPack.config().partyAuto;
        if (free ? !PartyChat.freely(ask.who(), now) : !PartyChat.often(ask.who(), now)) return;
        if (!turn.ask(key, mutual ? "Mutual" : who, PartyTurn.place(me(), party()), now)) return;
        questions.put(key, new Question(mutual, who, (mutual ? party() : List.of(who)).stream().map(PlayerSource::find).toList(), free));
    }

    private static void answer(long now) {
        for (var it = questions.entrySet().iterator(); it.hasNext();) {
            var q = it.next();
            List<Set<String>> has = new ArrayList<>();
            boolean loading = false;
            for (PlayerSource.Lookup l : q.getValue().people) {
                loading |= l.state() == PlayerSource.State.LOADING;
                has.add(found(l));
            }
            if (loading) continue;
            it.remove();
            String text = null;
            if (has.stream().noneMatch(java.util.Objects::isNull)) {
                List<String> left = SafariList.all().stream().filter(x -> has.stream().noneMatch(h -> h.contains(x.key()))).map(Critter::name).toList();
                int all = SafariList.all().size();
                String list = left.isEmpty() ? t(", nada falta", ", none left") : t(", faltam: ", ", missing: ") + String.join(", ", left);
                text = q.getValue().mutual ? "Mutual sparklings " + left.size() + "/" + all + (left.isEmpty() ? "" : ": " + String.join(", ", left)) : q.getValue().who + " " + (all - left.size()) + "/" + all + " sparklings" + list;
            }
            if (!q.getValue().free && text != null) Offer.line(text + " ", t("[Responder]", "[Answer]"), Brand.party(text));
            turn.ready(q.getKey(), q.getValue().free ? text : null, now);
        }
        String say = turn.next(now);
        if (say == null) return;
        if (spoken > 0 && now - spoken < 3 * 1000 && !PartyChat.more(now)) turn.clear(); // o resto de uma resposta comprida também conta no limite
        else PartyChat.tell(say);
        spoken = now;
    }

    /** As brilhantes que o perfil mostra; nulo quando não deu para ver. */
    private static Set<String> found(PlayerSource.Lookup l) {
        return l.state() != PlayerSource.State.READY || !l.member().exists() ? null : l.member().list("safari.discovered_sparkling_critters").stream().map(Tree::text).collect(Collectors.toSet());
    }

    // ---- quem chamar

    /** Uma brilhante à vista: um botão por amigo que ainda a quer. O mod nunca convida sozinho. */
    static void sparkle(String critter, long time) {
        if (!PaivaPack.config().safariInvite || !INVITES.ready() || !PartyChat.mayLead()) return;
        InviteList.Book b = INVITES.get();
        if (time > b.until * 1000L) return;
        List<String> here = party();
        for (String who : InviteList.next(b, critter, here, 4 - here.size(), n -> Boolean.FALSE.equals(seen.get(n.toLowerCase(Locale.ROOT)))))
            Offer.line(who + (InviteList.find(b, who) == null ? "" : t(" quer ", " wants ") + critter) + " ", t("[Convidar]", "[Invite]"), "p invite " + who);
    }

    /** Verdadeiro, falso, ou nulo quando ninguém disse. */
    public static Boolean online(String name) { return seen.get(name.toLowerCase(Locale.ROOT)); }

    /** Confere, um por vez, o que os amigos já acharam. @param all mesmo os conferidos hoje */
    public static void check(boolean all) {
        long now = System.currentTimeMillis();
        if (!queue.isEmpty() || checking != null) return;
        INVITES.get().friends.stream().filter(f -> !f.wants.isEmpty() && (all || now - f.checked > InviteList.STALE)).forEach(f -> queue.add(f.name));
    }

    public static int checkingLeft() { return queue.size() + (checking == null ? 0 : 1); }

    private static void check(long now) {
        if (checking != null) {
            if (checking.state() == PlayerSource.State.LOADING) return;
            Set<String> has = found(checking);
            String name = checking.name;
            checking = null;
            nextCheck = now + GAP;
            if (has != null) INVITES.change(b -> InviteList.found(b, name, has, now));
            return;
        }
        if (queue.isEmpty() || now < nextCheck) return;
        checking = PlayerSource.find(queue.pollFirst());
    }

    private static void tick(long now) {
        if (INVITES.ready() && INVITES.get() != clean) InviteList.fix(clean = INVITES.get());
        if (!questions.isEmpty() || turn.busy()) answer(now);
        if (checking != null || !queue.isEmpty()) check(now);
        if (now / 250 != last) {
            last = now / 250;
            share(now);
        }
    }

    private static long last;
    private static long spoken;
    private static InviteList.Book clean;
}
