package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.OptionCode;
import com.exemplo.paivapack.core.SafeFile;
import com.exemplo.paivapack.paint.Colors;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.minecraft.client.Minecraft;
import org.slf4j.LoggerFactory;

/** Suas opções em um código para um amigo: o que está ligado, tamanhos, cores e lugares. Nada de nomes, atalhos ou mensagens. */
public final class OptionCopy {
    /** O que cada um precisa ligar por conta própria. */
    private static final Pattern RISK = Pattern.compile("\\bregras?\\b|risco|\\bban\\b", Pattern.CASE_INSENSITIVE);

    /** Agem ou falam pelo jogador, ou mandam texto para fora: nunca mudam por um código. */
    private static final Set<String> OWN = Set.of("safariAsk", "safariDoneTell", "safariStartTell", "safariAwardTell", "safariHotspotAll", "safariTicketTell", "safariHotspotTell", "safariSparkTell", "safariContestHold", "safariCountTell", "partyCommands", "partyAuto", "partyAutoStrangers", "partyBack", "translate", "translateAll", "translateNpc", "autoGg", "autoTip", "scoreTell", "mimicTell", "melodyTell", "simonTell", "leapTell", "bossBornShare", "bossKillShare", "miniBornShare", "miniKillShare", "maddoxAuto",
            "npcTalk", "shiftSweep", "shaftTell", "shaftWarp", "shaftShare", "hollowsTell", "dropShareAuto", "rngPost", "discordCard", "discordPlace", "discordButtons", "freeCamera", "cameraLook", "lightVideo", "minVideo", "clipVideo", "clipClean",
            "luckLog", "momentLog", "shareNoNick", "shareNoMoney", "shareNoDate");
    /** Protegem o jogador: um código pode ligar, mas não desligar. */
    static final Set<String> GUARDS = Set.of("scamNotice", "tradeGuard", "protectItems", "protectStars", "protectRecomb", "slotLocks", "rerollGuard", "reforgeHelp", "priceWarning", "coinReserve", "outfitCheck", "soulGuard", "clipPanel");

    private OptionCopy() { }

    public static void register(Path before) {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (String name : new String[] {"copiaropcoes", "copyoptions"}) dispatcher.register(ClientCommands.literal(name).executes(c -> {
                Minecraft.getInstance().keyboardHandler.setClipboard(code());
                Offer.say(t("Código copiado. Seu amigo copia ele e usa /colaropcoes.", "Code copied. Your friend copies it and uses /pasteoptions."), Colors.WHITE);
                return 1;
            }));
            for (String name : new String[] {"colaropcoes", "pasteoptions"}) dispatcher.register(ClientCommands.literal(name)
                    .executes(c -> paste(Minecraft.getInstance().keyboardHandler.getClipboard(), before))
                    .then(ClientCommands.literal("desfazer").executes(c -> undo(before)))
                    .then(ClientCommands.literal("undo").executes(c -> undo(before))));
        });
    }

    static boolean shared(Feature f) { return !f.option().isEmpty() && !OWN.contains(f.option()) && !RISK.matcher(f.detailPt()).find(); }

    static String code() {
        Map<String, Boolean> on = new LinkedHashMap<>();
        for (Feature f : Feature.all()) if (shared(f)) on.put(f.option(), f.on());
        return OptionCode.write(PaivaPack.config(), on, com.exemplo.paivapack.hud.Hud.fixedRows());
    }

    private static int paste(String text, Path before) {
        String old = code();
        if (!apply(text)) {
            Offer.say(t("Copie primeiro o código que seu amigo mandou.", "Copy the code your friend sent first."), Colors.DANGER);
            return 0;
        }
        try {
            Files.createDirectories(before.getParent());
            SafeFile.write(before, old);
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui guardar as opções de antes", e);
        }
        Offer.line(t("Pronto: as opções do seu amigo estão valendo. As que têm risco, falam por você ou protegem você ficaram como estavam. ", "Done: your friend's options are on. The ones that are risky, speak for you or protect you stayed as they were. "),
                t("[Desfazer]", "[Undo]"), t("colaropcoes desfazer", "pasteoptions undo"));
        return 1;
    }

    private static int undo(Path before) {
        try {
            if (Files.exists(before) && apply(Files.readString(before))) Offer.say(t("Suas opções voltaram.", "Your options are back."), Colors.WHITE);
            else Offer.say(t("Não há o que desfazer.", "There is nothing to undo."), Colors.DIM);
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui ler as opções de antes", e);
        }
        return 1;
    }

    static boolean valid(String text) { return OptionCode.read(text) != null; }

    static boolean apply(String text) {
        OptionCode.Read read = OptionCode.read(text);
        if (read == null) return false;
        for (Feature f : Feature.all()) {
            Boolean wanted = shared(f) ? read.on().get(f.option()) : null;
            if (wanted != null && wanted != f.on() && (wanted || !GUARDS.contains(f.option()))) f.set(wanted);
        }
        read.dress(PaivaPack.config());
        PaivaPack.config().save();
        return true;
    }
}
