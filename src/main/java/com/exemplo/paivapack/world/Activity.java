package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.PartyChat;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.DropNews;
import com.exemplo.paivapack.core.DropText;
import com.exemplo.paivapack.core.PerfectDrop;
import com.exemplo.paivapack.core.RngPost;
import com.exemplo.paivapack.core.DungeonText;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Roman;
import com.exemplo.paivapack.core.SkillLog;
import com.exemplo.paivapack.core.SkillOver;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.SlayerLog;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.core.TabInfo;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.DropShow;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.ItemDrawer;
import com.exemplo.paivapack.inventory.Market;
import com.exemplo.paivapack.inventory.PetPanel;
import com.exemplo.paivapack.inventory.MenuNotes;
import com.exemplo.paivapack.inventory.TableLog;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;

/** Painéis de dungeon, slayer, skill, pet e eventos, e o aviso de drop raro. */
public final class Activity {
    private static final double WORTH_TELLING = 1_000_000;
    private static final double WORTH_SHARING = 5_000_000;
    private static final SkillLog skills = new SkillLog();
    private static final SkillOver over = new SkillOver();
    static final SlayerLog slayer = new SlayerLog();
    private static String roomSecrets = "";

    private Activity() { }

    /** "2/6", ou vazio fora de uma sala com secrets. */
    static String roomSecrets() { return roomSecrets; }

    public static void register() {
        Config c = PaivaPack.config();
        Hud.add(new Panel("dungeon", "Dungeon", "Dungeon", Stack.Side.LEFT, () -> c.dungeonPanel, Activity::dungeonRows, () -> List.of(
                Row.big(t("secrets na sala", "secrets in room"), "1/6", Colors.WHITE), Row.of(t("Sala", "Room"), "Altar-6"),
                Row.of(t("Rota", "Route"), "2/6"), Row.of(t("Você fez", "You did"), t("4 salas, 7 secrets", "4 rooms, 7 secrets")), Row.of(t("Tempo", "Time"), "05m 12s"), Row.of(t("Criptas", "Crypts"), "3"),
                Row.of(t("Mortes", "Deaths"), "0"))));
        Hud.add(new Panel("slayer", "Slayer", "Slayer", Stack.Side.LEFT, () -> c.slayerPanel, Activity::slayerRows, () -> List.of(
                Row.big("bosses", "12", Colors.WHITE), Row.of(t("Por hora", "Per hour"), "34"), Row.of(t("Último", "Last"), "0:21"),
                Row.of(t("Média", "Average"), "0:24"))));
        Hud.add(new PetPanel());
        Hud.add(new Panel("skill", "Skill", "Skill", Stack.Side.CORNER, () -> c.skillPanel, Activity::skillRows, () -> List.of(
                Row.big("Farming 52", "1.2M/h", Colors.WHITE), Row.bar(t("Até o ", "To ") + 53, "62%", Colors.READY, 0.62), Row.of(t("Próximo nível", "Next level"), "1h 12m"))));
        Hud.add(new Panel("eventos", "Eventos", "Events", Stack.Side.RIGHT, () -> c.eventPanel, Activity::eventRows, () -> List.of(
                Row.of("Dark Auction", "12:40"))));

        SkyBlock.onLeave(() -> roomSecrets = "");
        com.exemplo.paivapack.Profile.onChange(p -> {
            over.clear();
            skills.clear();
        });
        SkyBlock.onRead(() -> skills.tab(SkyBlock.tab().section("Skills")));
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!SkyBlock.active()) return;
            String text = Texts.plain(message);
            long now = System.currentTimeMillis();
            if (overlay) {
                if (c.skillOverChat) for (SkillOver.Up up : over.bar(text)) Offer.line(up.skill() + ": " + level(c, up.from()) + " → " + level(c, up.to()) + t(". Nível além do máximo do jogo. ", ". Past the game's top level. "), t("[Ver skills]", "[View skills]"), "skills");
                double gained = skills.bar(text, now);
                if (gained > 0) TableLog.bar(skills.skill(), gained, now);
                String secrets = DungeonText.secrets(text);
                roomSecrets = secrets == null ? "" : secrets;
                return;
            }
            int before = slayer.count();
            slayer.message(text, now);
            if (slayer.count() > before) slain(now);
            if (!c.rngPost && !c.dropAlert && !c.dropReel && !c.dropShow && !c.dropShare && !c.dropLog && !c.luckLog && !c.momentLog || !text.contains("DROP!") && !text.contains("REWARD!") && !text.startsWith("WOW!")) return;
            DropText drop = DropText.read(text, Texts.coded(message), Minecraft.getInstance().getUser().getName());
            if (drop != null) dropped(c, drop, now);
        });
    }

    private static String level(Config c, int n) { return c.skillNumbers ? "" + n : Roman.write(n); }

    private static void slain(long now) {
        String quest = SlayerBoss.lately();
        LuckKeeper.boss(quest, now);
        Highlights.slayer(quest, slayer.last(), PaivaPack.config().slayerBests.getOrDefault(quest, 0L), now);
    }

    /** Os mais raros avisam sempre; os outros, só quando valem a pena. */
    private static void dropped(Config c, DropText loot, long now) {
        LuckKeeper.drop(loot, now);
        // O chat não diz a qualidade, e o preço do nome mistura as perfeitas com as comuns: quem decide é o item, no PerfectWatch
        if (c.perfectDrop && loot.name().equals(PerfectDrop.PIECE)) return;
        double worth = Drops.worth(loot);
        Drops.note(loot, worth, now);
        if (!loot.rarest() && worth < WORTH_TELLING) return;
        tell(loot, worth, now, "", 0, "");
    }

    /**
     * Um ultrarraro da Experimentation Table: o jogo não o anuncia como drop.
     *
     * @param round em qual rodada ele saiu, contando desde o último
     */
    public static void prize(String name, int round, String stake) {
        long now = System.currentTimeMillis();
        DropText loot = new DropText(name, 1, "", true, 0);
        double worth = Drops.worth(loot);
        Drops.keep(loot, worth, now);
        tell(loot, worth, now, RngPost.TABLE + (stake.isEmpty() ? "" : " (" + stake + ")"), round, "");
    }

    /** Um Skeleton Master Chestplate perfeito. Sem valor: o menor preço do leilão é o de uma peça comum. @param quality como "50/50 M7" */
    static void perfect(String quality) {
        long now = System.currentTimeMillis();
        DropText loot = new DropText(PerfectDrop.NAME, 1, "", true, 0);
        Drops.note(loot, 0, now);
        tell(loot, 0, now, "", 0, " " + quality);
    }

    /** @param place onde foi, ou "" para o lugar de agora @param after o que vai depois do nome e do valor, ou "" */
    private static void tell(DropText loot, double worth, long now, String place, int tries, String after) {
        String name = loot.count() > 1 ? loot.count() + "x " + loot.name() : loot.name();
        String value = worth > 0 ? " [+" + Prices.format(worth).toLowerCase(Locale.ROOT) + "]" : "";
        DropShow.tell(new DropNews(loot.name(), loot.tier(), name, worth, after));
        if (!loot.rarest() && worth < WORTH_SHARING) return;
        PartyChat.drop(name + value + after);
        RngFeed.drop(loot, worth, now, place, tries);
    }

    private static List<Row> dungeonRows() {
        if (!SkyBlock.inDungeon()) return List.of();
        List<Row> rows = new ArrayList<>();
        if (!roomSecrets.isEmpty()) rows.add(Row.big(t("secrets na sala", "secrets in room"), roomSecrets,
                full(roomSecrets) ? Colors.READY : Colors.WHITE));
        if (DungeonRoute.room() != null) rows.add(Row.of(t("Sala", "Room"), DungeonRoute.room()));
        if (DungeonMap.nextRoom() != null) rows.add(Row.of(t("Próxima sala", "Next room"), DungeonMap.nextRoom()));
        if (DungeonMap.later() != null) rows.add(Row.of(t("Depois", "Then"), DungeonMap.later()));
        if (RoomGhost.row() != null) rows.add(RoomGhost.row());
        if (RouteRecorder.recorded() >= 0) rows.add(Row.of(t("Gravando rota", "Recording route"), RouteRecorder.recorded() + (RouteRecorder.recorded() == 1 ? " secret" : " secrets"), Colors.MYTHIC));
        else if (DungeonRoute.finished()) rows.add(Row.of(t("Rota", "Route"), t("terminada", "done"), Colors.READY));
        else if (DungeonRoute.progress() != null) rows.add(Row.of(t("Rota", "Route"), DungeonRoute.progress()));
        TabInfo tab = SkyBlock.tab();
        add(rows, t("Tempo", "Time"), tab.value("Time Elapsed") != null ? tab.value("Time Elapsed") : tab.value("Time"));
        add(rows, "Secrets", tab.value("Secrets Found"));
        if (RunTeam.row() != null) rows.add(RunTeam.row());
        if (DungeonMap.pace() != null) rows.add(DungeonMap.pace());
        else add(rows, t("Salas", "Rooms"), tab.value("Completed Rooms"));
        add(rows, t("Criptas", "Crypts"), tab.value("Crypts"));
        add(rows, t("Mortes", "Deaths"), tab.value("Team Deaths"));
        for (String line : SkyBlock.board()) {
            int at = line.indexOf("Cleared: ");
            if (at >= 0) rows.add(Row.of(t("Limpo", "Cleared"), line.substring(at + 9).strip()));
        }
        return rows;
    }

    /** "6/6", mas não "0/0". */
    private static boolean full(String count) {
        int at = count.indexOf('/');
        return at > 0 && !count.startsWith("0") && count.substring(0, at).equals(count.substring(at + 1));
    }

    private static void add(List<Row> rows, String name, String value) { if (value != null) rows.add(Row.of(name, value)); }

    private static List<Row> slayerRows() {
        long now = System.currentTimeMillis();
        List<Row> rows = new ArrayList<>();
        if (slayer.fighting()) rows.add(Row.big(t("boss vivo", "boss alive"), SkyTime.clock(slayer.fightTime(now)), Colors.WHITE));
        if (slayer.count() == 0 || slayer.rate().idle(now)) return rows;
        rows.add(Row.of("Bosses", "" + slayer.count()));
        if (slayer.count() > 1) rows.add(Row.of(t("Por hora", "Per hour"), SkyTime.number(slayer.rate().perHour(now))));
        if (slayer.last() > 0) {
            rows.add(Row.of(t("Último", "Last"), SkyTime.clock(slayer.last())));
            rows.add(Row.of(t("Média", "Average"), SkyTime.clock(slayer.average())));
            rows.add(Row.of(t("Melhor", "Best"), SkyTime.clock(slayer.best()), Colors.READY));
        }
        return rows;
    }

    private static List<Row> skillRows() {
        long now = System.currentTimeMillis();
        if (skills.skill() == null || skills.skill().equals("Fishing") && PaivaPack.config().fishingXp) return List.of(); // a pesca tem o painel dela
        SkillLog.Pace p = skills.pace(skills.skill(), 0, now);
        return p.idle() ? List.of() : rows(p, false);
    }

    /** @param goal o nível que o jogador quer, ou zero. @return nulo se nada se sabe da skill */
    public static SkillLog.Pace pace(String skill, int goal) { return skills.pace(skill, goal, System.currentTimeMillis()); }

    /** Começa a contar o XP de novo. */
    public static void forget() { skills.clear(); }

    /** @param full com a meta, o que falta e em quantas vezes */
    static List<Row> rows(SkillLog.Pace p, boolean full) {
        List<Row> rows = new ArrayList<>();
        rows.add(Row.big(p.level() < 0 ? p.skill() : p.skill() + " " + p.level(), p.gains() == 0 ? "-" : p.idle() ? t("parado", "paused") : SkyTime.number(p.hour()) + "/h", p.idle() ? Colors.DIM : Colors.WHITE));
        if (p.part() >= 0) rows.add(Row.bar(p.level() < 0 ? t("Neste nível", "This level") : t("Até o ", "To ") + (p.level() + 1), String.format(java.util.Locale.ROOT, "%.1f%%", Math.floor(p.part() * 1000) / 10), Colors.READY, p.part()));
        if (p.next() >= 0) rows.add(Row.of(t("Próximo nível", "Next level"), SkyTime.clock(p.next())));
        else if (p.gains() > 0 && p.need() > 0) rows.add(Row.of(t("Próximo nível", "Next level"), t("medindo", "measuring")));
        if (full && p.need() > 0) rows.add(Row.of(t("Faltam", "Left"), SkyTime.number(p.need() - p.now())));
        if (full && p.missing() >= 0 && p.goal() > p.level() + 1) rows.add(Row.of(t("Nível ", "Level ") + p.goal(), p.goalIn() >= 0 ? SkyTime.clock(p.goalIn()) : SkyTime.number(p.missing()) + " XP"));
        if (p.gains() > 0) rows.add(Row.of(t("Ganho", "Gained"), "+" + SkyTime.number(p.gained())));
        if (full && p.gains() > 1 && p.need() > 0) rows.add(Row.of(t("Vezes até o nível", "Times to the level"), SkyTime.number(Math.ceil((p.need() - p.now()) / p.each()))));
        return rows;
    }

    private static List<Row> eventRows() {
        long now = System.currentTimeMillis();
        long cult = SkyTime.cultIn(now);
        List<Row> rows = new ArrayList<>(List.of(Row.of("Dark Auction", SkyTime.clock(SkyTime.darkAuctionIn(now))),
                Row.of(t("Concurso do Jacob", "Jacob's contest"), SkyTime.clock(SkyTime.contestIn(now))),
                cult == 0 ? Row.of(t("Culto da Estrela", "Star Cult"), t("agora", "now"), Colors.READY)
                        : Row.of(t("Culto da Estrela", "Star Cult"), SkyTime.clock(cult))));
        if (PaivaPack.config().winter && Season.bottleLeft() > 0) rows.add(Row.of(t("Garrafa de Jyrre", "Jyrre bottle"), SkyTime.clock(Season.bottleLeft())));
        long egg = PaivaPack.config().eggHunt ? -1 : SkyTime.eggIn(now); // a caça aos ovos tem painel próprio
        if (egg >= 0) rows.add(Row.of(t("Ovo da Hoppity", "Hoppity egg"), SkyTime.clock(egg)));
        return rows;
    }
}
