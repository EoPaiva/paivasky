package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.Places;
import com.exemplo.paivapack.core.Rate;
import com.exemplo.paivapack.core.RiftText;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.SmallText;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;

/** O Rift: tempo, Motes, efígies, Crux, Sun Gecko, a cartela de socos e os avisos de cada lugar. */
public final class Rift {
    private static final int LOW = 60;
    private static final long COMBO = 4_700;
    private static final long MANIA = 500;
    private static final long REPEAT = 4_000;
    private static final double MIRROR = 40;
    private static final Set<String> punched = new HashSet<>();
    private static final Rate rate = new Rate(120_000);
    private static final long[] back = new long[RiftText.EFFIGIES.length];
    private static List<Integer> standing = List.of();
    private static List<RiftText.Crux> cruxes = List.of();
    private static String place = "";
    private static int time = -1;
    private static int full;
    private static long motes = -1;
    private static boolean told;
    private static int[] combo;
    private static long hitAt;
    private static boolean mania;
    private static long warned;

    private Rift() { }

    public static boolean here() { return SkyBlock.active() && SkyBlock.area().equals("The Rift"); }

    static boolean in(String... names) {
        if (here()) for (String n : names) if (place.equals(n)) return true;
        return false;
    }

    static boolean onMountain() {
        return in("Continuum", "The Mountaintop", "Trial Grounds", "Time-Torn Isles", "Wizardman Bureau", "Wizard Brawl", "Walk of Fame", "Time Chamber");
    }

    static String held() { return SkyBlockItem.id(Minecraft.getInstance().player.getMainHandItem()); }

    static void register() {
        Config c = PaivaPack.config();
        Hud.add(new Panel("rift", "Rift", "Rift", Stack.Side.LEFT, () -> c.riftPanel, Rift::rows, () -> List.of(
                Row.bar(t("Tempo", "Time"), "11:20", Colors.WHITE, 0.7), Row.of("Motes", "137k"), Row.of(t("Motes por hora", "Motes per hour"), "+84k"))));
        Hud.add(new Panel("crux", "Crux", "Crux", Stack.Side.RIGHT, () -> c.crux, Rift::cruxRows, () -> List.of(
                Row.bar("Shy", "88/100", Colors.WHITE, 0.88), Row.bar("Volt", "6/10", Colors.WHITE, 0.6))));
        Hud.add(new Panel("gecko", "Sun Gecko", "Sun Gecko", Stack.Side.TOP, () -> c.sunGecko, Rift::geckoRows, () -> List.of(
                Row.big("combo", "x4", Colors.WHITE), Row.bar(t("Tempo do combo", "Combo time"), "2.8s", Colors.WHITE, 0.6))));
        SkyBlock.onLeave(() -> {
            place = "";
            time = -1;
            full = 0;
            motes = -1;
            told = false;
            combo = null;
            standing = List.of();
            cruxes = List.of();
            punched.clear();
            rate.clear();
        });
        SkyBlock.onRead(() -> { if (here()) read(c); });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!here()) return;
            if (overlay) bar(Texts.plain(message));
            else heard(c, Texts.plain(message).strip());
        });
        WorldDrawing.add(camera -> {
            if (!here()) return;
            if (c.effigies && in("Stillgore Château", "Oubliette")) {
                for (int i : standing) Draw.place(Kind.RIFT, new BlockPos(RiftText.EFFIGIES[i][0], RiftText.EFFIGIES[i][1], RiftText.EFFIGIES[i][2]), Colors.DANGER, t("Efígie", "Effigy"));
            }
            if (c.mirrorverse && in("Mirrorverse")) {
                for (Places.Spot s : Places.mirror()) if (s.away(camera.x, camera.y, camera.z) < MIRROR) Draw.place(Kind.RIFT, new BlockPos(s.x(), s.y(), s.z()), Colors.READY, null);
            }
            if (c.kloon && wearsVisor()) {
                for (RiftText.Terminal k : RiftText.TERMINALS) {
                    if (!Notes.book().has("kloon." + k.color())) Draw.place(Kind.RIFT, BlockPos.containing(k.x(), k.y(), k.z()), k.rgb(), "Terminal");
                }
            }
        });
        RiftMarks.register(c);
    }

    private static boolean wearsVisor() {
        return SkyBlockItem.id(Minecraft.getInstance().player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD)).equals("RETRO_ENCABULATING_VISOR");
    }

    private static void read(Config c) {
        place = SmallText.place(SkyBlock.board());
        long now = System.currentTimeMillis();
        long have = RiftText.motes(SkyBlock.board());
        if (have >= 0) {
            if (motes >= 0 && have > motes) rate.add(have - motes, now);
            motes = have;
        }
        for (Component line : SkyBlock.boardText()) if (Texts.plain(line).contains("Effigies")) effigies(line, now);
        var me = Minecraft.getInstance().player;
        if (c.crux || c.sunGecko) {
            cruxes = List.of();
            mania = false;
            for (int i = 0; i < 36; i++) {
                ItemStack item = me.getInventory().getItem(i);
                String id = SkyBlockItem.id(item);
                if (id.equals("COMBO_MANIA_TALISMAN")) mania = true;
                if (id.startsWith("CRUX_TALISMAN")) cruxes = RiftText.cruxes(SkyBlockItem.lore(item));
            }
        }
        if (c.riftWarnings && in("Stillgore Château", "Oubliette") && me.getHealth() <= me.getMaxHealth() * 0.4F && now - warned > REPEAT) {
            warned = now;
            Alerts.show(t("Coma a Healing Melon", "Eat a Healing Melon"), Colors.DANGER);
        }
    }

    /** O placar pinta de vermelho as efígies quebradas. */
    private static void effigies(Component line, long now) {
        List<Boolean> cells = new ArrayList<>();
        line.visit((style, text) -> {
            boolean red = style.getColor() != null && style.getColor().getValue() == 0xFF5555;
            for (int i = 0; i < text.length(); i++) {
                if (text.charAt(i) == '§' && i + 1 < text.length()) red = text.charAt(i + 1) == 'c';
                if (text.charAt(i) == '⧯') cells.add(red);
            }
            return Optional.empty();
        }, Style.EMPTY);
        List<Integer> up = RiftText.standing(cells);
        for (int i : standing) if (!up.contains(i)) back[i] = now + RiftText.EFFIGY_BACK;
        standing = up;
    }

    private static void bar(String text) {
        int left = RiftText.time(text);
        if (left >= 0) {
            time = left;
            full = Math.max(full, left);
            if (left > LOW) told = false;
            else if (!told && left > 0 && full > LOW) {
                told = true;
                if (PaivaPack.config().riftWarnings) Alerts.show(t("Falta um minuto de Rift", "One minute of Rift left"), Colors.DANGER);
            }
        }
        int[] now = RiftText.combo(text);
        if (now == null) return;
        if (combo == null || now[0] != combo[0] || now[1] > combo[1]) hitAt = System.currentTimeMillis();
        combo = now;
    }

    private static void heard(Config c, String text) {
        String name = RiftText.punched(text);
        if (name != null) punched.add(name);
        long die = RiftText.arena(text);
        if (die >= 0 && c.riftWarnings) Alerts.show(t("Volte para a arena  ", "Back to the arena  ") + String.format(Locale.ROOT, "%.1fs", die / 1000.0), Colors.DANGER);
        String grown = RiftText.grows(text);
        if (grown != null && c.riftWarnings) Alerts.show(t("Bacte, fase ", "Bacte, phase ") + grown.length(), Colors.WHITE);
        String color = RiftText.terminal(text);
        if (color != null) Notes.book().set("kloon." + color, 1);
        int stacks = RiftText.stacks(text);
        if (stacks >= 0) Notes.book().set("rift.burgers", stacks);
        long race = RiftText.race(text);
        if (race > 0) {
            long before = Notes.book().get("rift.race");
            if (before == 0 || race < before) Notes.book().set("rift.race", race);
            if (before > 0) Alerts.quiet(t("Corrida ", "Race ") + seconds(race) + (race < before ? t("  novo recorde", "  new record") : t("  recorde ", "  best ") + seconds(before)));
        }
    }

    private static String seconds(long ms) { return String.format(Locale.ROOT, "%.2fs", ms / 1000.0); }

    /** Um Crux tímido está olhando. */
    static void shy() {
        long now = System.currentTimeMillis();
        if (now - warned < REPEAT) return;
        warned = now;
        Alerts.show(t("Olhe para o outro lado", "Look away"), Colors.DANGER);
    }

    static boolean punched(String name) { return punched.contains(name); }

    static int punches() { return punched.size(); }

    private static List<Row> rows() {
        if (!here()) return List.of();
        List<Row> rows = new ArrayList<>();
        if (time >= 0) rows.add(Row.bar(t("Tempo", "Time"), SkyTime.clock(time * 1000L), time <= LOW ? Colors.DANGER : Colors.WHITE, full == 0 ? 0 : (double) time / full));
        if (motes >= 0) rows.add(Row.of("Motes", SkyTime.number(motes)));
        double hour = rate.steady(System.currentTimeMillis());
        if (hour > 0) rows.add(Row.of(t("Motes por hora", "Motes per hour"), "+" + SkyTime.number(hour)));
        if (PaivaPack.config().effigies && in("Stillgore Château", "Oubliette")) {
            rows.add(Row.of(t("Efígies de pé", "Effigies up"), "" + standing.size(), standing.isEmpty() ? Colors.READY : Colors.WHITE));
            long next = Long.MAX_VALUE;
            for (int i = 0; i < back.length; i++) if (!standing.contains(i) && back[i] > System.currentTimeMillis()) next = Math.min(next, back[i]);
            if (next < Long.MAX_VALUE) rows.add(Row.of(t("Próxima volta em", "Next one back in"), SkyTime.clock(next - System.currentTimeMillis())));
        }
        if (!punched.isEmpty()) rows.add(Row.of("Punchcard", punched.size() + "/" + RiftText.PUNCHES, punched.size() >= RiftText.PUNCHES ? Colors.READY : Colors.WHITE));
        return rows;
    }

    private static List<Row> cruxRows() {
        if (!here() || in("Mirrorverse") || cruxes.isEmpty()) return List.of();
        List<Row> rows = new ArrayList<>();
        for (RiftText.Crux x : cruxes) if (!x.full()) rows.add(Row.bar(x.name(), x.done() + "/" + x.goal(), Colors.WHITE, (double) x.done() / x.goal()));
        if (rows.isEmpty()) rows.add(Row.of(t("Todos", "All"), t("completo", "maxed"), Colors.READY));
        return rows;
    }

    private static List<Row> geckoRows() {
        if (combo == null || !in("Time Chamber")) return List.of();
        long life = COMBO + (mania ? MANIA : 0);
        long left = Math.max(0, hitAt + life - System.currentTimeMillis());
        return List.of(Row.big("combo", "x" + combo[1], Colors.WHITE), Row.of(t("Acertos", "Hits"), "" + combo[0]),
                Row.bar(t("Tempo do combo", "Combo time"), String.format(Locale.ROOT, "%.1fs", left / 1000.0), left < 1500 ? Colors.DANGER : Colors.WHITE, (double) left / life));
    }
}
