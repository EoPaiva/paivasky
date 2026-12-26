package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.CarryBook;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Loans;
import com.exemplo.paivapack.core.PartyMember;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.ui.LoanScreen;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import org.slf4j.LoggerFactory;

/** Depois de uma troca em que só um lado deu, pergunta se foi empréstimo; tira da lista quando volta e lembra quando a pessoa entra no grupo. */
public final class LoanWatch {
    private static final Pattern JOINED = Pattern.compile("(?:\\[[^]]+] )?(\\w{1,16}) joined the party\\.");
    /** A lista da troca vem em várias mensagens; depois deste tempo quieto ela acabou. */
    private static final long QUIET = 400;
    private static final long AGAIN = 30 * 60_000;
    private static final Map<String, Long> told = new HashMap<>();
    /** As trocas que ainda podem virar empréstimo pelo botão do chat; o número é o lugar na lista. */
    private static final List<Loans.Trade> offered = new ArrayList<>();
    private static Loans loans = new Loans();
    private static Path file;
    private static long heard;

    private LoanWatch() { }

    public static Loans loans() { return loans; }

    public static void register(Path savedIn, Consumer<LoanScreen> open) {
        file = savedIn;
        Config c = PaivaPack.config();
        try {
            loans = Loans.load(file);
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui ler os empréstimos", e);
        }
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !c.loanBook || !SkyBlock.active()) return;
            String text = Texts.plain(message).strip();
            loans.hear(text);
            heard = System.currentTimeMillis();
            PartyMember found = PartyMember.joined(text);
            Matcher m = JOINED.matcher(text);
            if (found != null) remind(found.name());
            else if (m.matches()) remind(m.group(1));
        });
        SkyBlock.onRead(() -> {
            if (!c.loanBook || System.currentTimeMillis() - heard < QUIET) return;
            Loans.Trade trade = loans.finished();
            if (trade != null) traded(trade);
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (String name : new String[] {"emprestimo", "loan"}) {
                dispatcher.register(ClientCommands.literal(name).requires(s -> c.loanBook).executes(s -> {
                    open.accept(new LoanScreen());
                    return 1;
                }).then(ClientCommands.literal("marcar").then(ClientCommands.argument("troca", IntegerArgumentType.integer(0)).executes(s -> mark(IntegerArgumentType.getInteger(s, "troca")))))
                        .then(ClientCommands.argument("quem", StringArgumentType.greedyString()).executes(s -> {
                    if (!loans.write(StringArgumentType.getString(s, "quem"), System.currentTimeMillis())) {
                        Offer.say(t("Escreva quem e o quê. Exemplo: /emprestimo Bia Hyperion", "Write who and what. Example: /loan Bia Hyperion"), Colors.DANGER);
                        return 0;
                    }
                    save();
                    Offer.say(loans.story(loans.all().getLast().who, System.currentTimeMillis()), Colors.READY);
                    return 1;
                })));
            }
        });
    }

    private static void traded(Loans.Trade trade) {
        List<Loans.Loan> back = loans.settle(trade);
        if (!back.isEmpty()) {
            save();
            for (Loans.Loan l : back) Offer.say(l.mine ? l.who + t(" devolveu ", " returned ") + l.what() + "." : t("Você devolveu ", "You returned ") + l.what() + t(" para ", " to ") + l.who + ".", Colors.READY);
            return;
        }
        Config c = PaivaPack.config();
        // O pagamento de um carry também vem de um lado só
        if (!trade.oneSided() || c.carryCount && CarryBook.find(c.carries, trade.who()) != null) return;
        offered.add(trade);
        Offer.line(trade.gave().isEmpty() ? t("Foi emprestado por ", "Was it lent by ") + trade.who() + "? " : t("Foi um empréstimo para ", "Was it a loan to ") + trade.who() + "? ",
                t("[Lembrar]", "[Remember]"), t("emprestimo marcar ", "loan marcar ") + (offered.size() - 1));
    }

    private static int mark(int number) {
        Loans.Trade trade = number < offered.size() ? offered.get(number) : null;
        if (trade == null) return 0;
        offered.set(number, null); // o segundo clique não anota de novo
        loans.add(trade, System.currentTimeMillis());
        save();
        Offer.say(t("Anotado. ", "Noted. ") + loans.story(trade.who(), System.currentTimeMillis()), Colors.READY);
        return 1;
    }

    private static void remind(String name) {
        long now = System.currentTimeMillis();
        String story = loans.story(name, now);
        if (story.isEmpty() || now - told.getOrDefault(name, 0L) < AGAIN) return;
        told.put(name, now);
        Offer.line(story + " ", t("[Empréstimos]", "[Loans]"), t("emprestimo", "loan"));
    }

    public static void save() {
        try {
            loans.save(file);
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui guardar os empréstimos", e);
        }
    }
}
