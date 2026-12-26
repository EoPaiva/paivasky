package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Party;
import com.exemplo.paivapack.core.PartyMember;
import com.exemplo.paivapack.core.People.Person;
import com.exemplo.paivapack.core.People;
import com.exemplo.paivapack.core.RunLog;
import com.exemplo.paivapack.world.Texts;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.player.PartyArrivals;
import com.exemplo.paivapack.ui.PeopleScreen;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import org.slf4j.LoggerFactory;

/** Lembra com quem o jogador já fez dungeon e conta como foi quando a pessoa volta ao grupo. Nada disso sai do computador dele. */
public final class Teammates {
    private static final Pattern JOINED = Pattern.compile("(?:\\[[^]]+] )?(\\w{1,16}) joined the party\\.");
    /** Quem já foi apresentado não é apresentado de novo por este tempo. */
    private static final long AGAIN = 30 * 60_000;
    private static final Set<String> team = new LinkedHashSet<>();
    private static final Map<String, Long> told = new HashMap<>();
    private static People people = new People();
    private static Path file;

    private Teammates() { }

    public static People people() { return people; }

    public static void register(Path savedIn, Consumer<PeopleScreen> open) {
        file = savedIn;
        Config c = PaivaPack.config();
        try {
            people = People.load(file);
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui ler a memória de jogadores", e);
        }
        SkyBlock.onLeave(team::clear);
        SkyBlock.onRead(() -> {
            if (!c.teammates || !SkyBlock.inDungeon() || Dungeon.run().ended()) return;
            Set<String> now = Party.classes(SkyBlock.tab().lines()).keySet();
            if (team.addAll(now) && !Dungeon.run().started()) now.forEach(Teammates::tell);
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !c.teammates || !SkyBlock.active()) return;
            String text = Texts.plain(message).strip();
            PartyMember found = PartyMember.joined(text);
            Matcher m = JOINED.matcher(text);
            if (found != null && PartyArrivals.on()) return; // o cartão de quem entrou já conta
            if (found != null) tell(found.name());
            else if (m.matches()) tell(m.group(1));
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (String name : new String[] {"gente", "people"}) {
                dispatcher.register(ClientCommands.literal(name).requires(s -> c.teammates).executes(s -> {
                    open.accept(new PeopleScreen(null));
                    return 1;
                }).then(ClientCommands.argument("quem", StringArgumentType.greedyString()).executes(s -> {
                    String[] parts = StringArgumentType.getString(s, "quem").strip().split("\\s+", 2);
                    if (parts.length == 1) open.accept(new PeopleScreen(parts[0]));
                    else {
                        note(parts[0], parts[1]);
                        Offer.say(parts[0] + ": " + parts[1], Colors.READY);
                    }
                    return 1;
                })));
            }
        });
    }

    /** Como o jogador vai com cada pessoa, contra as corridas sem ela; vazio com a opção desligada. */
    public static Map<String, com.exemplo.paivapack.core.Duo> duos() {
        return !PaivaPack.config().bestPartner ? Map.of() : com.exemplo.paivapack.core.Duo.all(RunCoach.log().runs(), Minecraft.getInstance().getUser().getName());
    }

    private static boolean me(String name) { return name.equals(Minecraft.getInstance().getUser().getName()); }

    public static void tell(String name) {
        String story = known(name);
        if (!story.isEmpty()) Offer.line(people.get(name).name + ": " + story + " ", t("[Anotar]", "[Note]"), "gente " + people.get(name).name);
    }

    /** O que lembrar dessa pessoa, ou vazio se é nova ou se foi apresentada há pouco. */
    public static String known(String name) {
        Person p = !PaivaPack.config().teammates || me(name) ? null : people.get(name);
        long now = System.currentTimeMillis();
        if (p == null || now - told.getOrDefault(p.name, 0L) < AGAIN) return "";
        told.put(p.name, now);
        return p.story() + "." + (p.note.isEmpty() ? "" : t(" Sua nota: ", " Your note: ") + p.note);
    }

    static void finished(RunLog.Run run) {
        if (!PaivaPack.config().teammates) return;
        team.removeIf(Teammates::me);
        if (team.isEmpty()) return;
        Map<String, Integer> deaths = new HashMap<>();
        for (RunLog.Fall f : run.falls) deaths.merge(f.who(), 1, Integer::sum);
        people.met(team, deaths, run.floor, run.score, run.when);
        long now = System.currentTimeMillis();
        team.forEach(name -> told.put(name, now)); // acabaram de jogar juntos
        save();
    }

    public static void note(String name, String text) {
        people.note(name, text, System.currentTimeMillis());
        save();
    }

    public static void forget(String name) {
        people.forget(name);
        save();
    }

    private static void save() {
        try {
            people.save(file);
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui guardar a memória de jogadores", e);
        }
    }
}
