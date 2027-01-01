package com.exemplo.paivapack.hud;

import com.exemplo.paivapack.chat.ChatView;
import com.exemplo.paivapack.world.GameText;
import com.exemplo.paivapack.world.SkyBlock;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;

/** O que o jogo já desenha nos lados da tela, em pontos reais: os painéis não passam por cima. Cada lugar é {de cima, até embaixo, largura a partir da borda}. */
final class Occupied {
    /** As contas do jogo para o placar e o chat, em medidas da interface. */
    private static final int LINE = 9;
    private static final int LINES = 15;
    private static final int CHAT_BOTTOM = 40;
    /** Um chat muito alto não empurra os painéis para o meio da tela. */
    private static final double CHAT_HIGHEST = 0.45;
    /** A largura do placar muda com os números: ela é arredondada para os painéis não andarem. */
    private static final int STEP = 16;

    private static int[] board;
    private static int[] chat;
    private static int width;
    private static int height;

    private Occupied() { }

    static int[] board() { return board; }

    static int[] chat() { return chat; }

    /** O placar e o chat mudam de lugar junto com a janela: aí não dá para esperar a próxima medida. */
    static void follow(int nowWidth, int nowHeight) {
        if (nowWidth != width || nowHeight != height) update();
    }

    /** @return se algo mudou de lugar */
    static boolean update() {
        width = Minecraft.getInstance().getWindow().getWidth();
        height = Minecraft.getInstance().getWindow().getHeight();
        int[] nowBoard = readBoard();
        int[] nowChat = readChat();
        if (Arrays.equals(nowBoard, board) && Arrays.equals(nowChat, chat)) return false;
        board = nowBoard;
        chat = nowChat;
        return true;
    }

    private static int[] readBoard() {
        if (BoardPanel.replaces()) return null; // o nosso é um painel, e a pilha já o conhece
        Minecraft mc = Minecraft.getInstance();
        var scores = mc.level == null ? null : mc.level.getScoreboard();
        var side = scores == null ? null : scores.getDisplayObjective(DisplaySlot.SIDEBAR);
        if (side == null) return null;
        int lines = 0;
        int wide = mc.font.width(side.getDisplayName());
        var format = side.numberFormatOrDefault(net.minecraft.network.chat.numbers.StyledFormat.SIDEBAR_DEFAULT);
        for (PlayerScoreEntry e : SkyBlock.sidebar(scores.listPlayerScores(side))) {
            if (e.isHidden()) continue;
            lines++;
            Component score = e.formatValue(format);
            int number = mc.font.width(score);
            wide = Math.max(wide, mc.font.width(GameText.line(scores.getPlayersTeam(e.owner()), PlayerTeam.formatNameForTeam(scores.getPlayersTeam(e.owner()), e.ownerName()))) + (number > 0 ? mc.font.width(": ") + number : 0));
        }
        lines = Math.min(LINES, lines);
        int gui = mc.getWindow().getGuiScale();
        int bottom = mc.getWindow().getGuiScaledHeight() / 2 + lines * LINE / 3;
        return new int[] {(bottom - lines * LINE - LINE - 1) * gui, bottom * gui, (wide + 5 + STEP - 1) / STEP * STEP * gui};
    }

    private static int[] readChat() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.chatVisibility().get() == ChatVisiblity.HIDDEN) return null;
        if (ChatView.on()) return ChatView.zone();
        int gui = mc.getWindow().getGuiScale();
        double scale = mc.options.chatScale().get();
        int high = mc.getWindow().getHeight();
        int bottom = high - CHAT_BOTTOM * gui;
        int top = bottom - (int) (ChatComponent.getHeight(mc.options.chatHeightUnfocused().get()) * scale * gui);
        return new int[] {Math.max(top, (int) (high * CHAT_HIGHEST)), bottom, (int) ((ChatComponent.getWidth(mc.options.chatWidth().get()) * scale + 12) * gui)};
    }
}
