package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Memos;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.ui.MemoScreen;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import org.slf4j.LoggerFactory;

/** /recado: o que o jogador deixou escrito para quando chegar a um lugar, ou para a próxima vez que jogar. */
public final class MemoWatch {
    private static Memos memos = new Memos();
    private static Path file;

    private MemoWatch() { }

    public static Memos memos() { return memos; }

    public static void register(Path savedIn, Consumer<MemoScreen> open) {
        file = savedIn;
        try {
            memos = Memos.load(file);
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui ler os recados", e);
        }
        SkyBlock.onRead(() -> {
            if (!PaivaPack.config().memoBook || !SkyBlock.active()) return;
            List<Memos.Memo> due = memos.arrive(SkyBlock.area(), System.currentTimeMillis());
            if (due.isEmpty()) return;
            for (Memos.Memo m : due) Offer.line(t("Seu recado: ", "Your note: ") + m.text + " ", t("[Feito]", "[Done]"), t("recado feito ", "memo feito ") + m.at);
            Alerts.show(due.size() == 1 ? due.getFirst().text : due.size() + t(" recados seus no chat", " notes of yours in chat"), Colors.MOON);
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (String name : new String[] {"recado", "memo"}) {
                dispatcher.register(ClientCommands.literal(name).requires(s -> PaivaPack.config().memoBook).executes(s -> {
                    open.accept(new MemoScreen());
                    return 1;
                }).then(ClientCommands.argument("texto", StringArgumentType.greedyString()).executes(s -> {
                    String text = StringArgumentType.getString(s, "texto");
                    if (text.matches("feito \\d{10,15}")) return done(Long.parseLong(text.substring(6)));
                    if (!write(text)) {
                        Offer.say(t("Escreva o recado. Exemplo: /recado hub: vender pele", "Write the note. Example: /memo hub: sell pelts"), Colors.DANGER);
                        return 0;
                    }
                    Offer.say(t("Anotado: ", "Noted: ") + when(memos.all().getLast()) + ".", Colors.READY);
                    return 1;
                })));
            }
        });
    }

    /** Quando o recado aparece. */
    public static String when(Memos.Memo m) { return m.place.isEmpty() ? t("aparece na próxima vez que você jogar", "shows the next time you play") : t("aparece quando você chegar em ", "shows when you reach ") + place(m.place); }

    private static String place(String area) { return area.equals("Catacombs") ? t("uma dungeon", "a dungeon") : area; }

    public static boolean write(String text) {
        boolean done = memos.write(text, System.currentTimeMillis());
        if (done) save();
        return done;
    }

    public static void remove(Memos.Memo m) {
        memos.all().remove(m);
        save();
    }

    private static int done(long at) {
        if (!memos.all().removeIf(m -> m.at == at)) return 0;
        save();
        Offer.say(t("Feito.", "Done."), Colors.READY);
        return 1;
    }

    private static void save() {
        try {
            memos.save(file);
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui guardar os recados", e);
        }
    }
}
