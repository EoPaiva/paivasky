package com.exemplo.paivapack.hud;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.BoardView;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.world.SkyBlock;
import java.util.List;

/** O placar do SkyBlock no visual do mod: as linhas, a ordem, as cores e o lugar são os do jogo. */
final class BoardPanel extends Panel {
    static final String ID = "placar";
    private static BoardPanel only;

    private BoardPanel(Config c) {
        super(ID, "Scoreboard", "Scoreboard", Stack.Side.RIGHT, () -> c.cleanBoard, BoardPanel::lines,
                () -> rows(List.of("§712/23/26 §8m12AB", "", "§fLate Winter 4th", "§710:30pm", "§7⏣ §bVillage", "", "§fPurse: §61,234,567", "§fBits: §b3,200")));
    }

    static void register(Config c) { Hud.add(only = new BoardPanel(c)); }

    /** O do jogo sai de cena. Sem linhas nossas, por qualquer motivo, ele continua; no editor o lugar é do exemplo. */
    static boolean replaces() {
        return PaivaPack.config().cleanBoard && SkyBlock.active() && (only.live() || net.minecraft.client.Minecraft.getInstance().gui.screen() instanceof HudEditor);
    }

    private static List<Row> lines() {
        Config c = PaivaPack.config();
        return SkyBlock.active() ? rows(BoardView.of(SkyBlock.sidebarLines(), c.boardServer, c.boardAddress)) : List.of();
    }

    private static List<Row> rows(List<String> lines) { return lines.stream().map(Row::text).toList(); }

    @Override
    protected String heading() {
        String title = SkyBlock.sidebarTitle();
        return title.isEmpty() ? "SKYBLOCK" : title;
    }

    /** As linhas mudam o tempo todo: não há um nome para esconder. */
    @Override
    protected boolean named() { return false; }

    @Override
    protected boolean pictured() { return false; }

    @Override
    protected boolean crowned() { return true; }

    /** No meio da direita, na altura em que o jogo põe o dele. */
    @Override
    protected boolean rests() { return true; }
}
