package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.FruitDig;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.SeasonText;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** O carnaval da Foxy: tiro aos zumbis e a escavação de frutas. Só mostra; mirar, atirar e cavar é do jogador. */
final class Carnival {
    private static final int X = -112;
    private static final int Y = 72;
    private static final int Z = 19;

    private enum Game { NONE, ZOMBIES, FRUITS }

    /** @param life quantos segundos ele fica na arena */
    private enum Helmet {
        LEATHER(Items.LEATHER_HELMET, 0xC99A73, 8), IRON(Items.IRON_HELMET, 0xD5DBE2, 7), GOLD(Items.GOLDEN_HELMET, 0xFFD58A, 6), DIAMOND(Items.DIAMOND_HELMET, 0x8FE3FF, 5);

        final Item item;
        final int color;
        final int life;

        Helmet(Item item, int color, int life) {
            this.item = item;
            this.color = color;
            this.life = life;
        }
    }

    private record Seen(Helmet helmet, long since) { }

    private static Game game = Game.NONE;
    private static final Map<Entity, Seen> zombies = new HashMap<>();
    private static BlockPos lamp;
    private static FruitDig field = new FruitDig();
    private static volatile FruitDig.Pick pick;
    private static volatile int asked;

    private Carnival() { }

    static void register(Config c) {
        Hud.add(new Panel("frutas", "Frutas", "Fruit digging", Stack.Side.LEFT, () -> c.carnival, Carnival::fruitRows, () -> List.of(
                Row.of(t("Cave em", "Dig at"), "C4", Colors.READY), Row.of(t("Chance de bomba", "Bomb chance"), "8%"))));
        SkyBlock.onLeave(Carnival::end);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay && c.carnival && SkyBlock.active()) chat(Texts.plain(message)); });
        BlockChanges.listen(() -> c.carnival && game != Game.NONE, Carnival::changed);
        Entities.watch(() -> game == Game.ZOMBIES && c.carnival, () -> zombies.keySet().removeIf(e -> !e.isAlive()), e -> {
            if (!(e instanceof Zombie zombie)) return;
            ItemStack head = zombie.getItemBySlot(EquipmentSlot.HEAD);
            for (Helmet h : Helmet.values()) if (head.is(h.item)) zombies.computeIfAbsent(e, k -> new Seen(h, System.currentTimeMillis()));
        });
        Entities.watch(() -> game == Game.FRUITS && c.carnival, () -> { }, e -> {
            if (!(e instanceof ArmorStand) || !e.hasCustomName()) return;
            int cell = cell(e.blockPosition());
            FruitDig.Thing thing = cell < 0 ? null : SeasonText.shown(Texts.plain(e.getCustomName()));
            if (thing != null && field.found(cell, thing)) think();
        });
        WorldDrawing.add(camera -> {
            if (!c.carnival) return;
            if (game == Game.ZOMBIES) targets();
            FruitDig.Pick now = pick;
            if (game == Game.FRUITS && now != null) Draw.place(Kind.GAMES, new BlockPos(X + now.column(), Y, Z + now.row()), Colors.READY, t("cave aqui", "dig here"));
        });
    }

    private static void end() {
        game = Game.NONE;
        zombies.clear();
        lamp = null;
        pick = null;
        asked++;
    }

    private static void chat(String text) {
        switch (text.strip()) {
            case "[NPC] Carnival Cowboy: Good luck, pal!" -> {
                end();
                game = Game.ZOMBIES;
                BlockChanges.check();
            }
            case "[NPC] Carnival Pirateman: Good luck, matey!" -> {
                end();
                game = Game.FRUITS;
                field = new FruitDig();
                BlockChanges.check();
                think();
            }
            // O placar do fim vem no meio da linha, com muitos espaços na frente
            case "Zombie Shootout", "Fruit Digging" -> { if (text.startsWith("          ")) end(); }
            default -> { if (game == Game.FRUITS && SeasonText.clue(text.strip(), field)) think(); }
        }
    }

    private static int cell(BlockPos pos) { return Math.abs(pos.getY() - Y) > 3 ? -1 : FruitDig.cell(pos.getZ() - Z, pos.getX() - X); }

    private static void changed(BlockPos pos, BlockState now) {
        if (game == Game.ZOMBIES) {
            if (!now.is(Blocks.REDSTONE_LAMP)) return;
            if (now.getValue(RedstoneLampBlock.LIT)) lamp = pos;
            else if (pos.equals(lamp)) lamp = null;
            return;
        }
        int cell = pos.getY() == Y ? cell(pos) : -1;
        if (cell < 0) return;
        if (now.is(Blocks.SANDSTONE)) field.dug(cell);
        else if (now.is(Blocks.SANDSTONE_STAIRS)) field.destroyed(cell);
        else return;
        think();
    }

    /** A conta leva alguns milissegundos: sai do fio do jogo, e só a última vale. */
    private static void think() {
        int turn = ++asked;
        FruitDig now = field.copy();
        Thread.ofVirtual().name("PaivaPack frutas").start(() -> {
            FruitDig.Pick best = now.best(new Random());
            Minecraft.getInstance().execute(() -> { if (turn == asked) pick = best; });
        });
    }

    private static List<Row> fruitRows() {
        FruitDig.Pick now = pick;
        if (game != Game.FRUITS || now == null) return List.of();
        List<Row> rows = new ArrayList<>(List.of(Row.big(t("escavações", "digs left"), "" + (FruitDig.DIGS - field.digs()), Colors.WHITE),
                Row.of(t("Chance de bomba", "Bomb chance"), Math.round(now.bomb() * 100) + "%", now.bomb() > 0.25 ? Colors.DANGER : Colors.READY),
                Row.of(t("Pontos esperados", "Expected points"), "" + Math.round(now.points()))));
        rows.add(Row.of(t("Melhor pá", "Best shovel"), t("tesouro", "treasure")));
        return rows;
    }

    private static void targets() {
        if (lamp != null) Draw.place(Kind.GAMES, lamp, 0xFFC08A, t("alvo", "target"));
        long now = System.currentTimeMillis();
        zombies.forEach((e, seen) -> {
            if (!e.isAlive() || !Entities.visible(e)) return;
            AABB box = Entities.box(e);
            Draw.visible(Kind.GAMES, box.inflate(0.05), seen.helmet.color);
            double left = seen.helmet.life - (now - seen.since) / 1000.0;
            if (left > 0) Labels.add(new Vec3(box.getCenter().x, box.maxY + 0.4, box.getCenter().z), String.format(Locale.ROOT, "%.1f", left), seen.helmet.color, false);
        });
    }

    static String state() { return game + " " + pick; }
}
