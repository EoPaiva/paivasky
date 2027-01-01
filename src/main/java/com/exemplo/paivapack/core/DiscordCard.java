package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Layouts.Activity;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.Set;

/**
 * O que o perfil do jogador no Discord mostra enquanto ele joga com o mod. Só diz a ilha e o que se faz nela:
 * nunca o nick, as coins, o servidor nem quem está junto.
 *
 * @param details a linha de cima: o que ele faz @param state a linha de baixo: o que o mod faz por ele ali @param scene a ilha desenhada
 */
public record DiscordCard(String details, String state, Scene scene, boolean buttons, String version, long since) {
    /** O título do cartão. Nem todo Discord deixa trocar o nome da aplicação. */
    public static final String TITLE = "PaivaSky Hypixel SkyBlock";
    private static final String GAME = "Hypixel SkyBlock";
    /** A nossa aplicação. Um número público, sem segredo. */
    public static final String APP = "1586021852063596587";
    public static final String INVITE = "https://discord.gg/c9J4FYtRwX";
    public static final String SITE = "https://paivasky-mod.vercel.app";
    /** De quanto em quanto tempo a linha de baixo troca. */
    public static final long TURN = 90_000;

    /** As seis ilhas do site. */
    public enum Scene {
        HOME("inicio"), DUNGEON("dungeon"), MINE("mineracao"), FISH("pesca"), FARM("fazenda"), MARKET("mercado");

        final String file;

        Scene(String file) { this.file = file; }
    }

    /** O Tab pode trazer qualquer texto; só estes nomes saem do PC. */
    private static final Set<String> KNOWN = Set.of("Private Island", "Hub", "Dungeon Hub", "Catacombs", "Kuudra", "Critter Safari", "The Rift", "Dwarven Mines", "Crystal Hollows", "Mineshaft", "Gold Mine",
            "Golemforge", "Deep Caverns", "Garden", "The Farming Islands", "The Barn", "Mushroom Desert", "The Park", "Galatea", "Moonglade Marsh", "Torrhus Canyon", "Backwater Bayou", "Lotus Atoll",
            "Crimson Isle", "Spider's Den", "The End", "Jerry's Workshop", "Dark Auction");

    /** @param world se há um mundo aberto @param skyblock se ele está no SkyBlock @param floor F7, M4, T5 ou vazio @param slayer o boss da missão ou vazio */
    public record Now(boolean world, boolean skyblock, String area, String floor, String slayer, List<Activity> doing) {
        public static final Now MENU = new Now(false, false, "", "", "", List.of());
    }

    /** @param place se pode dizer onde ele está */
    public static DiscordCard of(Now now, boolean place, boolean buttons, String version, long since, long time) {
        String area = KNOWN.contains(now.area) ? now.area : "";
        Activity best = now.skyblock && place && !now.doing.isEmpty() ? first(now.doing) : null;
        Scene scene = scene(best, area, place);
        String[] tips = tips(best, place ? area : "");
        return new DiscordCard(details(now, best, area, place), tips[(int) Math.floorMod(time / TURN, (long) tips.length)], scene, buttons, version, since);
    }

    /** O que ele faz com as mãos vence o lugar; dentro de uma dungeon, a dungeon vence tudo. */
    private static Activity first(List<Activity> doing) {
        for (Activity a : new Activity[] {Activity.DUNGEON, Activity.KUUDRA, Activity.SLAYER, Activity.FISHING, Activity.SAFARI, Activity.HUNTING}) if (doing.contains(a)) return a;
        return doing.getFirst();
    }

    private static String details(Now now, Activity best, String area, boolean place) {
        if (!now.world) return t("No menu principal", "On the main menu");
        if (!now.skyblock) return t("Jogando Minecraft", "Playing Minecraft");
        if (!place) return t("Jogando SkyBlock", "Playing SkyBlock");
        String in = area.isEmpty() ? "SkyBlock" : area;
        if (best == null) return switch (in) {
            case "Private Island" -> t("Na ilha particular", "On a private island");
            case "Dungeon Hub" -> t("Montando party no Dungeon Hub", "Getting a party at the Dungeon Hub");
            default -> t("Explorando: ", "Exploring: ") + in;
        };
        return switch (best) {
            case DUNGEON -> t("Na dungeon", "In a dungeon") + floor(now.floor, "[FM][1-7]|E");
            case KUUDRA -> t("Contra o Kuudra", "Fighting Kuudra") + floor(now.floor, "T[1-5]");
            case SLAYER -> Ready.SLAYERS.contains(now.slayer) ? "Slayer: " + now.slayer : t("Fazendo slayer", "Doing slayers");
            case FISHING -> t("Pescando: ", "Fishing: ") + in;
            case SAFARI -> t("Caçando no Critter Safari", "Hunting in the Critter Safari");
            case HUNTING -> t("Caçando shards: ", "Hunting shards: ") + in;
            case RIFT -> t("Explorando o Rift", "Exploring the Rift");
            case MINING -> t("Minerando: ", "Mining: ") + in;
            case FARMING -> t("Na fazenda: ", "Farming: ") + in;
            case FORAGING -> t("Nas florestas: ", "Foraging: ") + in;
            case COMBAT -> t("Em combate: ", "Fighting: ") + in;
        };
    }

    private static String floor(String floor, String known) { return floor != null && floor.matches(known) ? ": " + (floor.equals("E") ? "Entrance" : floor) : ""; }

    private static Scene scene(Activity best, String area, boolean place) {
        if (best == null) return place && area.equals("Dungeon Hub") ? Scene.DUNGEON : place && (area.equals("Hub") || area.equals("Dark Auction")) ? Scene.MARKET : Scene.HOME;
        return switch (best) {
            case DUNGEON, KUUDRA, SLAYER, COMBAT, RIFT -> Scene.DUNGEON;
            case MINING -> Scene.MINE;
            case FISHING -> Scene.FISH;
            case FARMING, FORAGING, SAFARI, HUNTING -> Scene.FARM;
        };
    }

    /** O que o mod faz por quem está ali. Só o que existe nas duas edições. */
    private static String[] tips(Activity best, String area) {
        if (best == null && !area.equals("Dungeon Hub")) return new String[] {t("Tudo do SkyBlock em um mod só", "All of SkyBlock in one mod"), t("Flips, preços e lucro ao vivo", "Live flips, prices and profit"), t("Otimizado até para PC fraco", "Optimized even for weak PCs")};
        if (best == null) return new String[] {t("Mapa, score e solvers na tela", "Map, score and solvers on screen")};
        return switch (best) {
            case DUNGEON -> new String[] {t("Mapa, score e solvers na tela", "Map, score and solvers on screen"), t("Lucro de cada baú na hora", "Every chest's profit on the spot"), t("Resumo da run no final", "A run summary at the end")};
            case KUUDRA, SLAYER, COMBAT -> new String[] {t("Aviso e valor dos drops raros", "Rare drop alerts and value"), t("Lucro e tempos ao vivo", "Live profit and timers"), t("Sorte e azar de cada drop", "Luck and droughts per drop")};
            case FISHING -> new String[] {t("Alarme no cap de sea creatures", "Alarm at the sea creature cap"), t("XP e lucro da pesca ao vivo", "Live fishing XP and profit"), t("Aviso de criatura rara", "Rare creature alerts")};
            case MINING -> new String[] {t("Lucro por hora ao vivo", "Live profit per hour"), t("Mapa do Crystal Hollows", "Crystal Hollows map"), t("Aviso dos eventos das minas", "Mining event alerts")};
            case FARMING -> new String[] {t("O que cada visitante pede", "What each visitor wants"), t("Ritmo no concurso do Jacob", "Your pace at Jacob's contest")};
            case FORAGING, SAFARI, HUNTING -> new String[] {t("Onde vender cada shard", "Where to sell each shard"), t("Fusão de shards mais barata", "The cheapest shard fusion")};
            case RIFT -> new String[] {t("Solvers e avisos do Rift", "Rift solvers and alerts")};
        };
    }

    public String join() { return t("Entrar no Discord", "Join the Discord"); }

    public String download() { return t("Baixar o PaivaSky", "Download PaivaSky"); }

    /** No formato do SET_ACTIVITY. @param titled com o nosso título; sem ele, a linha de cima diz qual é o jogo */
    public JsonObject json(boolean titled) {
        JsonObject all = new JsonObject();
        all.addProperty("type", 0);
        if (titled) all.addProperty("name", TITLE);
        all.addProperty("details", titled ? details : GAME);
        all.addProperty("state", titled ? state : details);
        JsonObject times = new JsonObject();
        times.addProperty("start", since);
        all.add("timestamps", times);
        JsonObject art = new JsonObject();
        art.addProperty("large_image", SITE + "/discord/" + scene.file + ".webp");
        art.addProperty("large_text", TITLE);
        art.addProperty("small_image", SITE + "/icone-512.png");
        art.addProperty("small_text", "PaivaSky " + version);
        if (buttons) {
            art.addProperty("large_url", INVITE);
            art.addProperty("small_url", SITE);
            all.addProperty("state_url", INVITE);
            JsonArray two = new JsonArray();
            two.add(button(join(), INVITE));
            two.add(button(download(), SITE));
            all.add("buttons", two);
        }
        all.add("assets", art);
        all.addProperty("instance", false);
        return all;
    }

    private static JsonObject button(String label, String url) {
        JsonObject b = new JsonObject();
        b.addProperty("label", label);
        b.addProperty("url", url);
        return b;
    }
}
