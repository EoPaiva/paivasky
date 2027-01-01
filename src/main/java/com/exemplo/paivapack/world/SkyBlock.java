package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.numbers.BlankFormat;
import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.core.TabInfo;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

/** Lê o tab e o placar uma vez a cada meio segundo, para todas as funções. */
public final class SkyBlock {
    private static final int EVERY = 10;
    /** A ordem em que o jogo mostra a lista. */
    private static final Comparator<PlayerInfo> ORDER = Comparator.<PlayerInfo>comparingInt(i -> -i.getTabListOrder())
            .thenComparingInt(i -> i.getGameMode() == GameType.SPECTATOR ? 1 : 0)
            .thenComparing(i -> i.getTeam() == null ? "" : i.getTeam().getName())
            .thenComparing(i -> i.getProfile().name(), String::compareToIgnoreCase);

    private static final Comparator<PlayerScoreEntry> LINES = Comparator.comparingInt(PlayerScoreEntry::value).reversed().thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER);

    private static final List<Runnable> readers = new ArrayList<>();
    private static final List<Runnable> leavers = new ArrayList<>();
    private static List<String> board = List.of();
    private static List<Component> boardText = List.of();
    private static List<Component> tabText = List.of();
    private static TabInfo tab = TabInfo.EMPTY;
    private static boolean active;
    private static boolean guest;
    private static int soulflowAt = -1;
    private static Level level;
    private static int ticks;

    private SkyBlock() { }

    /** Verdadeiro no SkyBlock do Hypixel. */
    public static boolean active() { return active; }


    public static List<String> board() { return board; }

    /** As mesmas linhas, com as cores. */
    public static List<Component> boardText() { return boardText; }

    /** As linhas que o jogo vai desenhar no placar, com o Soulflow embaixo das moedas. O nome vazio vem antes da linha de mesmo número. */
    public static Collection<PlayerScoreEntry> sidebar(Collection<PlayerScoreEntry> lines) {
        String soulflow = active && soulflowAt >= 0 && PaivaPack.config().boardSoulflow ? Soulflow.now() : null;
        if (soulflow == null) return lines;
        List<PlayerScoreEntry> more = new ArrayList<>(lines);
        more.add(new PlayerScoreEntry("", soulflowAt, Component.literal("Soulflow: ").append(Component.literal(soulflow).withStyle(ChatFormatting.DARK_AQUA)), BlankFormat.INSTANCE));
        return more;
    }

    /** As linhas que o jogo desenharia agora no placar, de cima para baixo, com as cores em códigos e no idioma do jogador. */
    public static List<String> sidebarLines() {
        Minecraft mc = Minecraft.getInstance();
        Scoreboard scores = mc.level == null ? null : mc.level.getScoreboard();
        Objective side = scores == null ? null : scores.getDisplayObjective(DisplaySlot.SIDEBAR);
        if (side == null) return List.of();
        return sidebar(scores.listPlayerScores(side)).stream().filter(l -> !l.isHidden()).sorted(LINES).limit(15).map(l -> {
            PlayerTeam team = scores.getPlayersTeam(l.owner());
            return Texts.coded(Texts.clean(team == null ? l.ownerName() : GameText.board(team.getPlayerPrefix().copy().append(team.getPlayerSuffix()))));
        }).toList();
    }

    /** O título do placar, sem as cores que piscam. */
    public static String sidebarTitle() {
        Minecraft mc = Minecraft.getInstance();
        Objective side = mc.level == null ? null : mc.level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
        return side == null ? "" : Texts.plain(side.getDisplayName()).strip();
    }

    /** Quem o jogo põe na lista do Tab, na ordem dele. */
    public static List<PlayerInfo> tabPlayers() {
        var net = Minecraft.getInstance().getConnection();
        return net == null ? List.of() : net.getListedOnlinePlayers().stream().sorted(ORDER).limit(80).toList();
    }

    public static TabInfo tab() { return tab; }

    /** As linhas do Tab na ordem do jogo, com as cores. */
    public static List<Component> tabText() { return tabText; }

    public static String area() { return tab.area(); }

    /** Na ilha de outra pessoa; o Tab diz "Private Island" do mesmo jeito. */
    public static boolean guest() { return guest; }

    public static boolean inDungeon() { return active && area().equals("Catacombs"); }

    /** Roda depois de cada leitura, só no SkyBlock. */
    public static void onRead(Runnable reader) { readers.add(reader); }

    /** Roda ao trocar de mundo. */
    public static void onLeave(Runnable leaver) { leavers.add(leaver); }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.level != level) {
                level = mc.level;
                active = false;
                board = List.of();
                boardText = List.of();
                tab = TabInfo.EMPTY;
                tabText = List.of();
                leavers.forEach(Runnable::run);
            }
            if (++ticks % EVERY != 0 || mc.level == null || mc.player == null) return;
            active = KeyCommands.onHypixel() && read(mc);
            if (active) readers.forEach(Runnable::run);
        });
    }

    private static boolean read(Minecraft mc) {
        Scoreboard scores = mc.level.getScoreboard();
        Objective side = scores.getDisplayObjective(DisplaySlot.SIDEBAR);
        String title = side == null ? "" : Texts.plain(side.getDisplayName());
        guest = title.contains("GUEST");
        if (!title.contains("SKYBLOCK")) return false;
        List<String> lines = new ArrayList<>();
        List<Component> texts = new ArrayList<>();
        List<PlayerScoreEntry> order = scores.listPlayerScores(side).stream().filter(l -> !l.isHidden())
                .sorted(LINES).limit(15).toList();
        for (PlayerScoreEntry line : order) {
            // O nome da linha é só um identificador invisível; o texto fica antes e depois dele
            PlayerTeam team = scores.getPlayersTeam(line.owner());
            Component text = Texts.clean(team == null ? line.ownerName() : team.getPlayerPrefix().copy().append(team.getPlayerSuffix()));
            texts.add(text);
            lines.add(Texts.plain(text).strip());
        }
        board = lines;
        boardText = texts;
        soulflowAt = -1;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).startsWith("Purse:") || lines.get(i).startsWith("Piggy:")) soulflowAt = i + 1 < order.size() ? order.get(i + 1).value() : order.get(i).value() - 1;
        }
        List<Component> names = new ArrayList<>();
        tabPlayers().forEach(i -> {
            if (i.getTabListDisplayName() != null) names.add(Texts.clean(i.getTabListDisplayName()));
        });
        tabText = names;
        tab = TabInfo.parse(names.stream().map(Texts::plain).toList());
        return true;
    }
}
