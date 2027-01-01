package com.exemplo.paivapack.chat;

import com.exemplo.paivapack.core.Brand;
import com.exemplo.paivapack.world.Texts;
import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Coords;
import com.exemplo.paivapack.core.PartyCommands;
import com.exemplo.paivapack.core.PartyRoster;
import com.exemplo.paivapack.core.Reparty;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.hud.ScreenExtras;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.SkyBlock;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

/**
 * Alguém do grupo pede com "!warp" ou "!coords" e aparece um botão pronto. Nada é mandado sem o clique ou a tecla do jogador; só o drop
 * caro pode sair sozinho, e só para quem ligou essa opção.
 */
public final class PartyChat {
    private static final long REPEAT = 3000;
    private static final PartyCommands party = new PartyCommands();
    /** Quantos cabem no painel. */
    private static final int SHOWN = 10;
    private static final int GOLD = 0xFFD58A;
    private static final PartyRoster roster = new PartyRoster();
    private static final Reparty again = new Reparty();
    private static final PartyCommands.Pace pace = new PartyCommands.Pace();
    /** Uma pessoa sozinha não gasta a vez das outras. */
    private static final java.util.Map<String, PartyCommands.Pace> each = new java.util.HashMap<>();
    private static final int EACH = 4;
    private static PartyCommands.Ask last;
    private static long at;
    private static String told;
    private static long toldAt;
    private static boolean tried;

    private PartyChat() { }

    public static boolean inParty() { return party.inParty(); }

    /** Fala no grupo sem clique. Sem saber se há um, tenta uma vez só: a resposta do servidor ensina ao mod. Falso se não falou. */
    public static boolean tell(String text) {
        if (!KeyCommands.onHypixel() || !party.inParty() && (party.outside() || tried)) return false;
        tried = !party.inParty();
        KeyCommands.send(Brand.party(text));
        return true;
    }

    /** Traz o grupo sem clique. Só quando é certo que o líder sou eu; falso se não trouxe. */
    public static boolean warp() {
        if (!KeyCommands.onHypixel() || !party.inParty() || !party.leads(Minecraft.getInstance().getUser().getName())) return false;
        KeyCommands.send("p warp");
        return true;
    }

    static void register() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !KeyCommands.onHypixel()) return;
            String text = Texts.plain(message);
            // Antes de party.message: o fim do grupo apaga a lista de quem é de confiança
            again.hear(text, System.currentTimeMillis(), who -> !party.stranger(who, Minecraft.getInstance().getUser().getName()));
            learn(text);
            String back = PaivaPack.config().partyBack ? again.back(text, System.currentTimeMillis()) : null;
            if (back != null) KeyCommands.send("p accept " + back);
            PartyCommands.Ask ask = PaivaPack.config().partyCommands ? PartyCommands.read(text) : null;
            if (ask != null) asked(ask);
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (again.busy()) remake(); });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (String name : new String[] {"reparty", "rp"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> KeyCommands.onHypixel()).executes(c -> {
                    if (again.busy()) return 0;
                    again.ask(System.currentTimeMillis());
                    KeyCommands.send("p list");
                    return 1;
                }));
            }
        });
        PartyReply.register();
        Hud.add(new Panel("grupo", "Grupo", "Party", Stack.Side.LEFT, () -> PaivaPack.config().partyPanel && !SkyBlock.inDungeon(), PartyChat::rows, () -> List.of(
                Row.of(t("Pessoas", "People"), "3"), Row.of("Ana", t("líder", "leader"), GOLD), Row.text("Beto"), Row.of("Caio", t("caiu", "offline"), Colors.DANGER))));
    }

    /** Um passo do /reparty: a lista, desfazer e um convite de cada vez. */
    private static void remake() {
        String command = again.next(Minecraft.getInstance().getUser().getName(), System.currentTimeMillis());
        if (command != null) KeyCommands.send(command);
        if ("p disband".equals(command)) Offer.say(t("Refazendo o grupo com " + again.people() + (again.people() == 1 ? " pessoa." : " pessoas."), "Remaking the party with " + again.people() + (again.people() == 1 ? " person." : " people.")), Colors.READY);
        switch (again.end()) {
            case ALONE -> Offer.say(t("Você não tem um grupo para refazer.", "You have no party to remake."), Colors.DANGER);
            case NOT_LEADER -> Offer.say(t("Só o líder pode refazer o grupo.", "Only the leader can remake the party."), Colors.DANGER);
            case SILENCE -> Offer.say(t("O servidor não mostrou o grupo. Tente de novo.", "The server did not show the party. Try again."), Colors.DANGER);
            case NONE -> { }
        }
    }

    /** Uma mensagem que outra parte do chat escondeu. */
    static void heard(String text) { learn(text); }

    private static void learn(String text) {
        party.message(text);
        roster.message(text, Minecraft.getInstance().getUser().getName(), System.currentTimeMillis());
    }

    /** Quem está no grupo agora, sem os convidados; vazio se o jogador está sozinho. */
    public static List<String> names() {
        return roster.list(System.currentTimeMillis()).stream().filter(m -> m.role() != PartyRoster.Role.INVITED).map(PartyRoster.Member::name).toList();
    }

    private static List<Row> rows() {
        List<Row> rows = new ArrayList<>();
        List<PartyRoster.Member> all = roster.list(System.currentTimeMillis());
        if (all.isEmpty()) return rows;
        rows.add(Row.of(t("Pessoas", "People"), "" + roster.size()));
        for (PartyRoster.Member m : all.subList(0, Math.min(SHOWN, all.size()))) rows.add(row(m));
        if (all.size() > SHOWN) rows.add(Row.text(t("mais ", "") + (all.size() - SHOWN) + t("", " more"), Colors.DIM));
        return rows;
    }

    private static Row row(PartyRoster.Member m) {
        if (m.role() == PartyRoster.Role.INVITED) return Row.of(m.name(), t("convite", "invited"), Colors.DIM);
        if (!m.online()) return Row.of(m.name(), t("caiu", "offline"), Colors.DANGER);
        return switch (m.role()) {
            case LEADER -> Row.of(m.name(), t("líder", "leader"), GOLD);
            case MODERATOR -> Row.of(m.name(), t("moderador", "moderator"));
            default -> Row.text(m.name());
        };
    }

    /** Sou o líder, ou ainda não se sabe quem é. */
    public static boolean mayLead() { return party.mayLead(Minecraft.getInstance().getUser().getName()); }

    /** Um drop caro: oferece contar ao grupo. O mesmo texto não sai duas vezes seguidas. */
    public static void drop(String what) {
        if (!PaivaPack.config().dropShare) return;
        long now = System.currentTimeMillis();
        if (what.equals(told) && now - toldAt < REPEAT) return;
        told = what;
        boolean soon = now - toldAt < REPEAT;
        toldAt = now;
        String command = Brand.party(t("Dropei ", "I got ") + what);
        if (PaivaPack.config().dropShareAuto && !soon && (party.inParty() || SkyBlock.inDungeon())) KeyCommands.send(command);
        else Offer.line(what + " ", t("[Contar ao grupo]", "[Tell the party]"), command);
    }

    private static void asked(PartyCommands.Ask ask) {
        long now = System.currentTimeMillis();
        if (ask.equals(last) && now - at < REPEAT) return;
        String me = Minecraft.getInstance().getUser().getName();
        PartyCommands.Answer answer = PartyCommands.answer(ask, me, party.mayLead(me), PartyChat::fact);
        if (answer == null) return;
        last = ask;
        at = now;
        if (answer.command() == null) Alerts.show(ask.who() + " " + answer.button(), Colors.MOON);
        else if (alone(answer.command(), ask.who(), party.leads(me), party.stranger(ask.who(), me), now)) {
            KeyCommands.send(answer.command());
            Offer.say(ask.who() + ": !" + ask.what() + " " + ask.arg(), Colors.DIM);
        } else Offer.line(ask.who() + ": !" + ask.what() + " ", answer.button(), answer.command(), !PartyCommands.careful(answer.command()));
    }

    /** Falso quando esta pessoa já pediu demais. */
    public static boolean often(String who, long now) {
        if (each.size() > 50) each.clear();
        return each.computeIfAbsent(who.toLowerCase(java.util.Locale.ROOT), k -> new PartyCommands.Pace(EACH)).take(now);
    }

    /** O mod pode responder a esta pessoa sem clique; é a mesma regra dos outros pedidos do grupo. */
    public static boolean freely(String who, long now) { return PaivaPack.config().partyAuto && often(who, now) && pace.take(now); }

    /** Mais uma parte de uma resposta comprida. */
    public static boolean more(long now) { return pace.take(now); }

    private static boolean alone(String command, String who, boolean leads, boolean stranger, long now) {
        var c = PaivaPack.config();
        return c.partyAuto && (!stranger || c.partyAutoStrangers || !PartyCommands.careful(command)) && PartyCommands.alone(command, leads) && often(who, now) && pace.take(now);
    }

    private static String fact(String what) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return null;
        ThreadLocalRandom random = ThreadLocalRandom.current();
        return switch (what) {
            case "coords" -> {
                BlockPos pos = mc.player.blockPosition();
                yield Coords.format(pos.getX(), pos.getY(), pos.getZ());
            }
            case "ping" -> ScreenExtras.ping() > 1 ? "Ping: " + ScreenExtras.ping() + " ms" : null;
            case "tps" -> ScreenExtras.tps() == null ? null : "TPS: " + ScreenExtras.tps();
            case "fps" -> "FPS: " + mc.getFps();
            case "area" -> SkyBlock.area();
            case "item" -> mc.player.getMainHandItem().isEmpty() ? null : Texts.plain(mc.player.getMainHandItem().getHoverName());
            case "time" -> LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
            case "cf" -> random.nextBoolean() ? t("Cara", "Heads") : t("Coroa", "Tails");
            case "dice" -> t("Dado: ", "Dice: ") + random.nextInt(1, 7);
            case "8ball" -> new String[] {t("Sim", "Yes"), t("Não", "No"), t("Talvez", "Maybe"), t("Com certeza", "For sure"), t("Nem pensar", "No way")}[random.nextInt(5)];
            case String s when s.equals("fishing") || s.startsWith("rares") -> com.exemplo.paivapack.world.FishingWatch.fact(s.split(" ")[0], s.contains(" ") ? s.substring(s.indexOf(' ') + 1) : "");
            default -> com.exemplo.paivapack.world.SafariKeeper.fact(what);
        };
    }
}
