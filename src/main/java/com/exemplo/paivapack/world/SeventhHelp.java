package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.FightText;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.Party;
import com.exemplo.paivapack.core.SeventhFloor;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.core.Terminal;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** O andar 7: tempos do boss, cristais, placar dos terminais, quem já pulou e as relíquias. Posições do NoammAddons (GPL-3.0). */
final class SeventhHelp {
    /** @param cauldron onde a relíquia vai */
    private enum Relic {
        RED(51, 7, 42, 0xFF8A8A), ORANGE(57, 7, 42, 0xFFC08A), GREEN(49, 7, 44, 0x9BE8BF), BLUE(59, 7, 44, 0x9CD4FF), PURPLE(54, 7, 41, 0xD0A6FF);

        private final BlockPos cauldron;
        private final int color;

        Relic(int x, int y, int z, int color) {
            cauldron = new BlockPos(x, y, z);
            this.color = color;
        }

        private String key() { return "M7:relic:" + name(); }
    }

    /** Um lugar em que se espera o grupo. @param at onde o jogador está @param there se este ponto já é perto dele */
    private record Spot(AABB at, int all, Predicate<Vec3> there) { }

    private static final AABB[] SECTIONS = {box(90, 158, 123, 111, 105, 32), box(16, 158, 122, 111, 105, 143), box(19, 158, 48, -3, 106, 142), box(91, 158, 50, -3, 106, 30)};
    private static final AABB CORE = box(42, 106, 54, 68, 155, 119);
    private static final List<Spot> SPOTS = List.of(
            new Spot(box(106, 119, 92, 109, 121, 96), 3, SECTIONS[0]::contains),
            new Spot(box(57, 108, 130, 59, 110, 132), 4, SECTIONS[1]::contains),
            new Spot(box(57, 132, 138, 62, 133, 140), 4, SECTIONS[1]::contains),
            new Spot(box(1, 108, 101, 3, 110, 107), 3, SECTIONS[2]::contains),
            new Spot(box(51, 114, 49, 58, 117, 54), 4, SECTIONS[3]::contains),
            new Spot(box(51, 114, 55, 58, 117, 60), 4, CORE::contains),
            new Spot(box(16.5, 3, 38.5, 102.5, 10, 134.5), 4, p -> p.y < 45));
    /** Um bloco que só existe com o portão de pé, e o portão inteiro. */
    private static final BlockPos[] GATE_BLOCKS = {new BlockPos(103, 134, 123), new BlockPos(17, 134, 135), new BlockPos(5, 134, 49)};
    private static final AABB[] GATES = {box(95, 114, 122, 106, 134, 124), box(18, 114, 127, 19, 134, 138), box(14, 114, 51, 1, 134, 49)};
    private static final int HAND = 8;
    private static final String CRYSTAL = "Energy Crystal";
    private static final long REOPEN = 600;

    private static final SeventhFloor floor = new SeventhFloor();
    private static final Set<Spot> done = new HashSet<>();
    private static final Set<String> leaped = new HashSet<>();
    private static Spot spot;
    private static int wanted;
    private static long crystalSince;
    private static Relic relic;
    private static long relicSince;
    private static String terminal = "";
    private static long terminalAt;
    private static long terminalLeft;

    private SeventhHelp() { }

    private static AABB box(double x1, double y1, double z1, double x2, double y2, double z2) {
        return new AABB(Math.min(x1, x2), Math.min(y1, y2), Math.min(z1, z2), Math.max(x1, x2), Math.max(y1, y2), Math.max(z1, z2));
    }

    static void register(Config c) {
        ServerClock.register();
        MelodyHelp.register(c);
        Hud.add(new Panel("setimo", "Tempos do andar 7", "Floor 7 timers", Stack.Side.TOP, () -> c.bossTimers || c.bossTitles || c.leapCounter, SeventhHelp::timerRows,
                () -> List.of(Row.big("Pad", "0.65", Colors.READY))));
        Hud.add(new Panel("terminais", "Terminais", "Terminals", Stack.Side.LEFT, () -> c.terminalPanel, SeventhHelp::sectionRows, () -> List.of(
                Row.of(t("Terminais", "Terminals"), "3/4"), Row.of(t("Alavancas", "Levers"), "2/2", Colors.READY), Row.of(t("Aparelho", "Device"), t("falta", "missing")))));
        SkyBlock.onLeave(() -> {
            floor.leave();
            done.clear();
            leaped.clear();
            spot = null;
            crystalSince = 0;
            relic = null;
            terminal = "";
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay && SkyBlock.inDungeon() && Dungeon.run.floor().endsWith("7")) hear(c, Texts.plain(message)); });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null || !Dungeon.boss('7')) return;
            hand(c, mc);
            if (c.leapCounter) leaps(mc);
        });
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (!c.terminalPanel || !(screen instanceof ContainerScreen chest) || !Dungeon.boss('7')) return;
            String title = Texts.plain(chest.getTitle()).strip();
            if (Terminal.of(title) == null && !title.equals("Click the button on time!")) return;
            long now = System.currentTimeMillis();
            // A cada clique o servidor abre o mesmo menu outra vez
            if (!title.equals(terminal) || now - terminalLeft > REOPEN) terminalAt = now;
            terminal = title;
            terminalLeft = Long.MAX_VALUE;
            ScreenEvents.remove(screen).register(s -> terminalLeft = System.currentTimeMillis());
        });
        WorldDrawing.add(camera -> {
            if (c.gateMark) gate();
            if (c.relics && relic != null && Dungeon.boss('7')) Draw.place(Kind.DUNGEON_PLACE, relic.cauldron, relic.color, t("Coloque aqui", "Place it here"));
        });
    }

    /** O portão da seção, enquanto ele está de pé e à vista. */
    private static void gate() {
        int section = Dungeon.boss('7') ? floor.section() : 0;
        if (section < 1 || section > GATES.length) return;
        var state = Minecraft.getInstance().level.getBlockState(GATE_BLOCKS[section - 1]);
        if (state.is(Blocks.CRACKED_STONE_BRICKS) || state.is(Blocks.INFESTED_STONE_BRICKS)) Draw.visible(Kind.GATE, GATES[section - 1], 0xFFD58A);
    }

    private static boolean me(String name) { return name.equals(Minecraft.getInstance().getUser().getName()); }

    // ---- chat

    private static void hear(Config c, String text) {
        SeventhFloor.News news = floor.hear(text, ServerClock.now(), Dungeon.run.master());
        FightText.Step step = FightText.step(text);
        if (step != null && step.what().equals("terminal") && me(step.name()) && c.terminalPanel && !terminal.isEmpty()) solved(c);
        if (news == null) return;
        if (news == SeventhFloor.News.CORE && c.terminalPanel) score();
        if (!c.bossTitles) return;
        switch (news) {
            case STUNNED -> Alerts.show(t("Maxor parou", "Maxor stunned"), 0xD0A6FF);
            case CRUSHED -> Alerts.show(t("Storm esmagado", "Storm crushed"), 0x9CD4FF);
            case STORM_DOWN -> Alerts.show(t("Storm caiu", "Storm down"), 0x9CD4FF);
            case SECTION -> Alerts.show(t("Seção pronta", "Section done"), Colors.READY);
            case GATE -> Alerts.show(t("Portão aberto", "Gate destroyed"), Colors.READY);
            case CORE -> Alerts.show(t("O núcleo abriu", "The core is open"), Colors.READY);
            case NECRON_DOWN -> Alerts.show(t("Necron caiu", "Necron down"), Colors.DANGER);
        }
    }

    /** Guarda o tempo se foi o melhor, e conta no chat. */
    private static void best(Config c, String key, String what, long ms) {
        Long before = c.dungeonBests.get(key);
        boolean record = before == null || ms < before;
        if (record) {
            c.dungeonBests.put(key, ms);
            c.save();
        }
        String text = what + " " + seconds(ms);
        if (record) Offer.say(text + t("  recorde", "  best"), Colors.READY);
        else Offer.say(text + t("  recorde ", "  best ") + seconds(before), Colors.DIM);
    }

    private static String seconds(long ms) { return SeventhFloor.seconds(Math.round(ms / 50.0)) + "s"; }

    private static void solved(Config c) {
        best(c, "F7:" + kind(terminal), "Terminal", System.currentTimeMillis() - terminalAt);
        terminal = "";
    }

    /** O nome do que se pede muda a cada vez; o tipo do terminal não. */
    private static String kind(String title) {
        return title.startsWith("What starts") ? "starts" : title.startsWith("Select all") ? "color" : title.startsWith("Click in") ? "order"
                : title.startsWith("Change all") ? "same" : title.startsWith("Correct") ? "panes" : "melody";
    }

    private static void score() {
        List<String> times = floor.took().stream().map(l -> SeventhFloor.seconds(l) + "s").toList();
        if (!times.isEmpty()) Offer.say(t("Seções: ", "Sections: ") + String.join("  ", times), Colors.WHITE);
        for (Map.Entry<String, SeventhFloor.Work> e : floor.work()) {
            SeventhFloor.Work w = e.getValue();
            Offer.say("  " + e.getKey() + "  " + w.terminals() + t(" terminais  ", " terminals  ") + w.levers() + t(" alavancas  ", " levers  ") + w.devices()
                    + t(" aparelhos", " devices"), Colors.DIM);
        }
    }

    // ---- o que está no último espaço da barra: um cristal ou uma relíquia

    private static void hand(Config c, Minecraft mc) {
        String name = Texts.plain(mc.player.getInventory().getItem(HAND).getHoverName()).strip();
        long now = ServerClock.now();
        boolean crystal = name.equals(CRYSTAL);
        if (crystal && crystalSince == 0) crystalSince = now;
        else if (!crystal && crystalSince > 0) {
            if (c.bossTitles && !mc.player.isDeadOrDying()) best(c, "F7:crystal", t("Cristal colocado em", "Crystal placed in"), (now - crystalSince) * 50);
            crystalSince = 0;
        }
        Relic held = null;
        if (name.startsWith("Corrupted ") && name.endsWith(" Relic")) {
            for (Relic r : Relic.values()) if (name.equalsIgnoreCase("Corrupted " + r.name() + " Relic")) held = r;
        }
        if (held != null && relic == null) relicSince = now;
        else if (held == null && relic != null && c.relics && !mc.player.isDeadOrDying()) best(c, relic.key(), t("Relíquia colocada em", "Relic placed in"), (now - relicSince) * 50);
        relic = held;
    }

    // ---- quem já pulou para perto do jogador

    private static void leaps(Minecraft mc) {
        Vec3 at = mc.player.position();
        Spot now = null;
        for (Spot s : SPOTS) if (now == null && s.at.contains(at) && !done.contains(s)) now = s;
        if (now != spot) leaped.clear();
        spot = now;
        if (spot == null) return;
        Set<String> team = Party.classes(SkyBlock.tab().lines()).keySet();
        String me = mc.getUser().getName();
        wanted = Math.min(spot.all, (int) team.stream().filter(n -> !n.equals(me)).count());
        for (Player p : mc.level.players()) {
            String name = p.getGameProfile().name();
            if (p != mc.player && team.contains(name) && spot.there.test(p.position())) leaped.add(name);
        }
        if (wanted == 0 || leaped.size() < wanted) return;
        done.add(spot);
        spot = null;
        Alerts.show(t("Todos pularam", "Everyone leaped"), Colors.READY);
    }

    // ---- painéis

    private static List<Row> timerRows() {
        if (!Dungeon.boss('7')) return List.of();
        Config c = PaivaPack.config();
        List<Row> rows = new ArrayList<>();
        if (c.bossTitles && crystalSince > 0) rows.add(Row.big(t("Cristal", "Crystal"), t("coloque", "place it"), 0xFFD58A));
        if (c.leapCounter && spot != null && wanted > 0) rows.add(Row.big(t("Pularam", "Leaped"), leaped.size() + "/" + wanted, leaped.size() + 1 >= wanted ? Colors.READY : Colors.WHITE));
        if (!c.bossTimers) return rows;
        for (SeventhFloor.Timer one : floor.timers(ServerClock.now())) {
            int color = one.left() <= 5 ? Colors.DANGER : one.left() <= 20 ? 0xFFD58A : Colors.READY;
            rows.add(Row.big(name(one.what()), SeventhFloor.seconds(one.left()), color));
        }
        return rows;
    }

    private static String name(SeventhFloor.What what) {
        return switch (what) {
            case START -> t("Começa", "Starts");
            case CRYSTALS -> t("Cristais", "Crystals");
            case PILLAR -> t("Pilar", "Pillar");
            case PAD -> "Pad";
            case LIGHTNING -> t("Raio", "Lightning");
            case TERMINALS -> t("Terminais", "Terminals");
            case GOLDOR -> "Goldor";
            case RELICS -> t("Relíquias", "Relics");
        };
    }

    private static List<Row> sectionRows() {
        if (floor.section() == 0 || !Dungeon.boss('7')) return List.of();
        List<Row> rows = new ArrayList<>();
        rows.add(Row.of(t("Seção ", "Section ") + floor.section(), SeventhFloor.seconds(floor.sectionTime(ServerClock.now())) + "s"));
        rows.add(count(t("Terminais", "Terminals"), floor.terminals(), floor.terminalsAll()));
        rows.add(count(t("Alavancas", "Levers"), floor.levers(), SeventhFloor.LEVERS));
        rows.add(ready(t("Aparelho", "Device"), floor.device()));
        if (floor.section() < 4) rows.add(ready(t("Portão", "Gate"), floor.gate()));
        return rows;
    }

    private static Row count(String name, int now, int all) { return Row.of(name, now + "/" + all, now >= all ? Colors.READY : Colors.WHITE); }

    private static Row ready(String name, boolean yes) { return Row.of(name, yes ? t("pronto", "done") : t("falta", "missing"), yes ? Colors.READY : Colors.WHITE); }
}
