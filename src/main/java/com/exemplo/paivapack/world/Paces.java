package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Earning;
import com.exemplo.paivapack.core.MineLedger;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Reminders;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.TeamPlan;
import com.exemplo.paivapack.paint.Colors;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;

/** O que o histórico do jogador diz sobre o tempo dele: o que rende mais em meia hora, e quantas horas custa um item. Também o /plano do time. */
public final class Paces {
    private static final long HOUR = 3_600_000;
    /** O histórico muda devagar e a descrição do item é pedida a cada quadro. */
    private static final long KEPT = 30_000;
    private static final int SHOWN = 3;
    /** O jogo derruba quem manda mais de 256 letras. */
    private static final int CHAT = 240;
    private static List<Earning> known = List.of();
    private static long counted;

    private Paces() { }

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (String name : new String[] {"tenho", "ihave"}) {
                dispatcher.register(ClientCommands.literal(name).requires(s -> PaivaPack.config().timePlan).executes(s -> {
                    ask();
                    return 1;
                }).then(ClientCommands.argument("tempo", StringArgumentType.greedyString()).executes(s -> {
                    String text = StringArgumentType.getString(s, "tempo").strip().replace(" ", "").replace(",", "");
                    Reminders.Asked asked = Reminders.read(text.matches("\\d+") ? text + "m" : text.replaceFirst("(\\dh)(\\d+)$", "$1$2m"));
                    if (asked == null) ask();
                    else answer(asked.after());
                    return 1;
                })));
            }
            for (String name : new String[] {"plano", "plan"}) {
                dispatcher.register(ClientCommands.literal(name).requires(s -> PaivaPack.config().teamPlan).executes(s -> {
                    team();
                    return 1;
                }));
            }
        });
    }

    private static void ask() { Offer.say(t("Diga quanto tempo você tem: /tenho 30m ou /tenho 1h30m", "Say how much time you have: /ihave 30m or /ihave 1h30m"), Colors.WHITE); }

    /** O que o jogador faz e que dá lucro; o mais feito vem primeiro. */
    public static List<Earning> all() {
        long now = System.currentTimeMillis();
        if (now - counted < KEPT) return known;
        counted = now;
        List<Earning> all = new ArrayList<>(Earning.of(RunCoach.log(), Notes.book()));
        MineLedger.Report mine = PaivaPack.config().mineProfit ? MineLedger.report(Notes.book(), "", MineProfit::price) : null;
        double hourly = mine == null || mine.time() < HOUR ? 0 : mine.perHour(mine.coins(), 0);
        if (hourly > 0) all.add(new Earning(t("Mineração", "Mining"), hourly, HOUR, false));
        return known = List.copyOf(all);
    }

    /** Um preço em horas do que o jogador mais faz, ou vazio. */
    public static String hours(double coins) { return all().isEmpty() ? "" : all().getFirst().hours(coins); }

    /** O histórico mudou: conta de novo na próxima vez. */
    public static void forget() { counted = 0; }

    private static void answer(long time) {
        forget();
        List<Earning.Fit> fits = Earning.fit(all(), time);
        long now = System.currentTimeMillis();
        List<String> ready = PaivaPack.config().clocks ? Clocks.mine(now).stream().filter(w -> w.ready(now)).map(Clocks.Wait::name).toList() : List.of();
        String span = SkyTime.span(time);
        if (all().isEmpty()) Offer.say(t("Ainda não sei o que rende para você. Abra os baús de pelo menos 3 dungeons do mesmo andar, ou minere por 1 hora.",
                "I don't know what pays you yet. Open the chests of at least 3 dungeons on the same floor, or mine for 1 hour."), Colors.WHITE);
        else if (fits.isEmpty()) {
            Earning least = all().stream().min(java.util.Comparator.comparingLong(Earning::cycle)).orElseThrow();
            Offer.say(t("Em " + span + " não cabe nada do que você costuma fazer. Uma " + least.what() + " leva " + SkyTime.clock(least.cycle()) + ".",
                    "Nothing you usually do fits in " + span + ". One " + least.what() + " takes " + SkyTime.clock(least.cycle()) + "."), Colors.WHITE);
        } else {
            Offer.say(t("Em " + span + ", pelo seu histórico:", "In " + span + ", from your own history:"), Colors.WHITE);
            for (int i = 0; i < Math.min(SHOWN, fits.size()); i++) {
                Earning.Fit f = fits.get(i);
                Offer.add(Offer.text((f.times() > 0 ? f.times() + "x " : "") + f.of().what(), i == 0 ? Colors.READY : Colors.WHITE)
                        .append(Offer.text("  +" + Prices.format(f.coins()), i == 0 ? Colors.READY : Colors.WHITE))
                        .append(Offer.text(f.of().whole() ? t("  (uma a cada ", "  (one every ") + SkyTime.clock(f.of().cycle()) + ")" : "", Colors.DIM)));
            }
        }
        if (!ready.isEmpty()) Offer.say(t("Antes, já dá para pegar: ", "Before that, ready to collect: ") + String.join(", ", ready.subList(0, Math.min(SHOWN, ready.size()))), Colors.MOON);
    }

    private static void team() {
        Map<String, String> all = DungeonMap.plans();
        if (all.isEmpty()) {
            Offer.say(t("O plano aparece na dungeon, com mais alguém no grupo e o mapa aberto.", "The plan shows up in a dungeon, with someone else in the party and the map open."), Colors.WHITE);
            return;
        }
        all.forEach((name, rooms) -> Offer.add(Offer.text(name, DungeonMap.color(name)).append(Offer.text("  " + rooms, Colors.WHITE))));
        Offer.line("", t("[Mandar na party]", "[Send to party]"), "pc " + TeamPlan.line(all, CHAT));
    }
}
