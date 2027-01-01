package com.exemplo.paivapack.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.util.Set;
import java.util.stream.Stream;

/**
 * A configuração inteira em um arquivo, para guardar, levar para outro PC ou mandar para alguém.
 * Quem lê escolhe as partes: o arquivo pode ter vindo de outra pessoa.
 */
public final class ConfigFile {
    public enum Part {
        /** Tamanhos, cores, lugares dos painéis e ajustes. Os liga e desliga são lidos à parte, com {@link Read#on}. */
        SETTINGS(Set.of("language", "panelBackground", "panelGlass", "fireFreezeWait", "momentWorth", "momentMargin", "clipBefore", "clipAfter", "clipQuota", "musicVolume", "tooltipSize", "cursorMode", "darkness", "skyTime", "hand", "zoomTimes",
                "cameraDistance", "cameraFov", "ownSounds", "soundVolumes", "seaCapAt", "chatSize", "chatWide", "chatTall", "panels", "looks", "hiddenPanels", "lockedPanels", "layouts", "layoutNow", "map", "debug", "marks", "solvers", "grindRange", "sizes", "fades", "tints", "menuDark", "textShadow", "alertTime",
                "alertHeight", "backgroundFps", "chestDark", "chestLines", "chestColor")),
        /** O que manda comandos em nome do jogador. */
        COMMANDS(Set.of("shortcuts", "inventory", "aliases")),
        /** O que o jogador escreveu ou escolheu para a conta dele. */
        LISTS(Set.of("slotPairs", "dailyTasks", "places", "alarms", "priceWatches", "crafts", "goals", "pageNames", "itemNames", "itemLooks", "tunnelOre", "hoops", "roomNotes",
                "upgradeGoal", "upgradeMode", "safariMode", "critterWhich", "critterPaint", "critterShow", "critterColors", "safariStyle", "hotspotOrder", "doomDelay", "doomLead", "fishingGoal", "puddleWait", "waterForest", "waterCavern", "waterIcy", "waterHaunted", "capsuleNear", "capsuleWidth", "upgradeBudget", "flipBudget", "flipTurn", "flipStars", "favourites")),
        /** O que esconde ou troca o que aparece no chat: pode enganar quem não leu. */
        CHAT(Set.of("chatAlerts", "chatHidden", "chatWords", "critterNames", "safariQuiet")),
        /** O que segura um engano (itens protegidos, espaços trancados e limites de gasto) e o que o mod escreve na party pelo jogador. */
        GUARDS(Set.of("protectedItems", "lockedSlots", "reserve", "croesusCap", "safariTicketText", "safariTicketBest"));

        public final Set<String> fields;

        Part(Set<String> fields) { this.fields = fields; }
    }

    /**
     * Nunca saem nem entram: quem o jogador procurou, os clientes, os recordes, o servidor de perfis (um arquivo de fora mandaria as buscas
     * para outro lugar) e o vídeo, que depende do PC.
     */
    static final Set<String> KEPT = Set.of("profileServer", "recentPlayers", "carries", "signHistory", "bazaarHistory", "zealots", "slayerBests", "dungeonBests", "cakeUntil", "bazaarTax", "videoBackup", "turnedOff", "lightVideo", "minVideo", "safariSince", "rngAsked", "rngNoted", "discordCard", "discordPlace", "discordNoted", "recentOptions", "ai", "update", "lastVersion");

    private static final String MARK = "paivasky";
    private static final String KIND = "config";
    /** Muito acima do que um arquivo de verdade usa. */
    public static final int LIMIT = 2 * 1024 * 1024;
    private static final int MOST = 1000;
    private static final int LONGEST = 512;
    /** Um nome de item leva a cor de cada letra: 60 letras coloridas passam de 1100. */
    private static final int LONGEST_NAME = 2048;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private ConfigFile() { }

    public static String write(Config config, String version) {
        JsonObject tree = GSON.toJsonTree(config).getAsJsonObject();
        KEPT.forEach(tree::remove);
        JsonObject all = new JsonObject();
        all.addProperty(MARK, KIND);
        all.addProperty("version", version);
        all.add("options", tree);
        return GSON.toJson(all);
    }

    /** @return nulo se o texto não é uma configuração do mod */
    public static Read read(String text) {
        Read read = own(text);
        return read == null || !sane(read.from()) ? null : read;
    }

    /** A cópia que o próprio mod gravou para desfazer: os limites contra arquivo malfeito não podem barrar a volta. */
    public static Read own(String text) {
        if (text == null || text.length() > LIMIT) return null;
        try {
            JsonObject all = JsonParser.parseString(text).getAsJsonObject();
            if (!all.has(MARK) || !all.get(MARK).getAsString().equals(KIND)) return null;
            JsonObject options = all.getAsJsonObject("options");
            KEPT.forEach(options::remove);
            Config from = GSON.fromJson(options, Config.class);
            from.fill(); // os limites de cada tamanho
            return new Read(version(all), options.deepCopy(), from);
        } catch (JsonParseException | IllegalStateException | ClassCastException | NullPointerException | UnsupportedOperationException e) {
            return null;
        }
    }

    private static String version(JsonObject all) {
        String v = all.has("version") ? all.get("version").getAsString() : "";
        return v.matches("[\\w.+-]{1,40}") ? v : "";
    }

    /** Um arquivo feito para travar a tela, com textos ou listas que ninguém escreveria à mão. */
    private static boolean sane(Config c) {
        var texts = Stream.of(c.aliases, c.chatAlerts, c.chatHidden, c.chatWords).flatMap(l -> l.stream()).flatMap(a -> Stream.of(a.name, a.command)).toList();
        var commands = Stream.concat(c.shortcuts.stream().flatMap(k -> Stream.of(k.key, k.command)), c.inventory.stream().map(b -> b.command)).toList();
        var names = Stream.of(c.itemNames, c.pageNames).flatMap(m -> m.entrySet().stream()).flatMap(e -> Stream.of(e.getKey(), e.getValue())).toList();
        return texts.size() <= 2 * MOST && commands.size() <= 2 * MOST && names.size() <= 2 * MOST && c.itemLooks.size() <= MOST
                && Stream.of(texts, commands).flatMap(l -> l.stream()).allMatch(x -> x != null && x.length() <= LONGEST)
                && names.stream().allMatch(x -> x != null && x.length() <= LONGEST_NAME);
    }

    /** @param has o que veio escrito; o que falta, como em um arquivo de versão antiga, fica como está */
    public record Read(String version, JsonObject has, Config from) {
        /** Ligada, desligada, ou nulo se o arquivo não fala desta opção. */
        public Boolean on(String option) {
            JsonElement e = has.get(option);
            return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isBoolean() ? e.getAsBoolean() : null;
        }

        /** Quantos campos desta parte são diferentes do que se usa agora. */
        public int changes(Config now, Part part) { return (int) part.fields.stream().filter(f -> has.has(f) && !GSON.toJsonTree(value(from, f)).equals(GSON.toJsonTree(value(now, f)))).count(); }

        /** Passa a parte para as opções em uso, no mesmo objeto: o mod inteiro lê dele. */
        public void take(Config into, Part part) {
            for (String field : part.fields) {
                if (!has.has(field)) continue;
                try {
                    Config.class.getField(field).set(into, value(from, field));
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(field, e);
                }
            }
            into.fill();
        }
    }

    private static Object value(Config of, String field) {
        try {
            return Config.class.getField(field).get(of);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(field, e);
        }
    }
}
