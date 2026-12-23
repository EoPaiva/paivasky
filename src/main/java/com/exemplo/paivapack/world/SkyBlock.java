package com.exemplo.paivapack.world;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.core.TabInfo;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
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
            .thenComparing(i -> i.getTeam() == null ? "" : i.getTeam().getName())
            .thenComparing(i -> i.getProfile().name(), String::compareToIgnoreCase);

    private static final List<Runnable> readers = new ArrayList<>();
    private static final List<Runnable> leavers = new ArrayList<>();
    private static List<String> board = List.of();
    private static List<Component> boardText = List.of();
    private static List<Component> tabText = List.of();
    private static TabInfo tab = TabInfo.EMPTY;
    private static boolean active;
    private static Level level;
    private static int ticks;

    private SkyBlock() { }

    /** Verdadeiro no SkyBlock do Hypixel. */
    public static boolean active() { return active; }

    public static List<String> board() { return board; }

    /** As mesmas linhas, com as cores. */
    public static List<Component> boardText() { return boardText; }

    public static TabInfo tab() { return tab; }

    /** As linhas do Tab na ordem do jogo, com as cores. */
    public static List<Component> tabText() { return tabText; }

    public static String area() { return tab.area(); }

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
        if (side == null || !side.getDisplayName().getString().contains("SKYBLOCK")) return false;
        List<String> lines = new ArrayList<>();
        List<Component> texts = new ArrayList<>();
        List<PlayerScoreEntry> order = scores.listPlayerScores(side).stream().filter(l -> !l.isHidden())
                .sorted(Comparator.comparingInt(PlayerScoreEntry::value).reversed().thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER)).limit(15).toList();
        for (PlayerScoreEntry line : order) {
            // O nome da linha é só um identificador invisível; o texto fica antes e depois dele
            PlayerTeam team = scores.getPlayersTeam(line.owner());
            Component text = team == null ? line.ownerName() : team.getPlayerPrefix().copy().append(team.getPlayerSuffix());
            texts.add(text);
            lines.add(text.getString().strip());
        }
        board = lines;
        boardText = texts;
        List<Component> names = new ArrayList<>();
        mc.getConnection().getListedOnlinePlayers().stream().sorted(ORDER).limit(80).forEach(i -> {
            if (i.getTabListDisplayName() != null) names.add(i.getTabListDisplayName());
        });
        tabText = names;
        tab = TabInfo.parse(names.stream().map(Component::getString).toList());
        return true;
    }
}
