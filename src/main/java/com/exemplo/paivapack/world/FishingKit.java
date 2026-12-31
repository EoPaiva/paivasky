package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.FishingText;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.Notebook;
import com.exemplo.paivapack.core.SeaCreatures;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.DropReel;
import com.exemplo.paivapack.hud.DropShow;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/** O que o pescador veste, usa e espera: iscas, efeitos com hora para acabar, drops raros e os bônus que dependem de onde se está. */
final class FishingKit {
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final String[] USEFUL = {"Fishing Speed", "Trophy", "Treasure Chance", "Double Hook", "Sea Creature Chance"};
    private static final Pattern BAIT = Pattern.compile("Bait Remaining: ([\\d,]+)");
    private static final Pattern CAKES = Pattern.compile("Century Cakes: (.+?)(?: \\((\\d+)/(\\d+)\\))?");
    private static final int LOW = 20;
    private static final int BAIT_SLOT = 8;
    private static final long STILL = 30_000;
    private static final double BOBBIN = 30.4;
    private static final int BOBBIN_MOST = 5;
    private static final int SPONGE = 30;
    private static final long REMIND = 60_000;
    private static final long WARN = 60_000;
    private static final Map<String, Long> told = new java.util.HashMap<>();
    private static int baitLeft = -1;
    private static String baitName = "";
    private static long moved;
    private static double[] stood = {};
    private static int bobbin;
    private static int others;
    private static boolean frozen;
    private static boolean warnedStill;
    private static boolean raining;
    private static final List<BlockPos> sponges = new ArrayList<>();
    private static int reads;

    private FishingKit() { }

    static void register(SeaCreatures creatures) {
        Config c = PaivaPack.config();
        Hud.add(new Panel("tempopesca", "Efeitos da pesca", "Fishing effects", Stack.Side.LEFT, () -> c.fishingEffects, FishingKit::effects, () -> List.of(
                Row.of("Moby-Duck", "42:10"), Row.of("Bobbin' Time", "3/5"), Row.of(t("Iscas", "Bait"), "184"))));
        Hud.add(new Panel("raras", "Sem cair há", "Dry streak", Stack.Side.RIGHT, () -> c.rareLog, FishingKit::streaks, () -> List.of(
                Row.of("Radioactive Vial", "61 Jawbus"), Row.of("Thunder", t("há 212 criaturas", "212 creatures ago")))));
        SkyBlock.onLeave(() -> {
            sponges.clear();
            baitLeft = -1;
        });
        SkyBlock.onRead(FishingKit::look);
        Entities.watch(() -> fishing() && (c.fishingEffects || c.lilypads), () -> others = 0, e -> {
            if (e instanceof FishingHook && e.distanceTo(Minecraft.getInstance().player) < BOBBIN) others++;
        });
        UseItemCallback.EVENT.register((player, level, hand) -> {
            LocalPlayer me = Minecraft.getInstance().player;
            if (player == me && SkyBlock.active() && c.gearAlerts && me.fishing == null && fishing() && me.getItemInHand(hand).is(Items.FISHING_ROD)) gear(me, me.getItemInHand(hand));
            return InteractionResult.PASS;
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay && SkyBlock.active()) heard(Texts.plain(message).strip(), creatures);
        });
        WorldDrawing.add(camera -> {
            if (c.sulphurRange) for (BlockPos p : sponges) Draw.visible(Kind.FISHING, new AABB(p).inflate(4), 0xFFE08A);
            if (c.lilypads && SkyBlock.area().equals("Lotus Atoll")) lilypads();
            FishingHook hook = Minecraft.getInstance().player.fishing;
            if (c.bobberTimer && hook != null) bobber(hook);
        });
    }

    private static boolean fishing() { return System.currentTimeMillis() - Fishing.lastFished() < 180_000; }

    /** O tempo em cima da boia, verde quando o Slugfish já pode vir. */
    private static void bobber(FishingHook hook) {
        long time = System.currentTimeMillis() - Fishing.castAt();
        boolean trophy = SkyBlock.area().equals("Crimson Isle");
        int slug = 0;
        for (String line : SkyBlock.tab().section("Pet")) {
            Matcher m = Pattern.compile("\\[Lvl (\\d+)] Slug\\b.*").matcher(line);
            if (m.matches()) slug = Digits.whole(m.group(1));
        }
        long wait = FishingText.slugfish(slug);
        String text = trophy && time < wait ? String.format(java.util.Locale.ROOT, "%.1fs", (wait - time) / 1000.0) : SkyTime.clock(time);
        Labels.note(hook.getPosition(1).add(0, 0.6, 0), text, trophy && time >= wait ? Colors.READY : Colors.WHITE);
    }

    private static void lilypads() {
        for (Entity e : Minecraft.getInstance().level.entitiesForRendering()) {
            if (!(e instanceof Display.ItemDisplay pad) || !pad.getItemStack().is(Items.LILY_PAD) || pad.renderState() == null) continue;
            float scale = pad.renderState().transformation().get(1).scale().x();
            int part = (int) Math.round(Math.clamp((scale - 0.6) / 7.4, 0, 1) * 100);
            Labels.note(e.position().add(0, 0.5, 0), part + "%", part >= 100 ? Colors.READY : Colors.WHITE);
        }
    }

    private static void heard(String text, SeaCreatures creatures) {
        Config c = PaivaPack.config();
        Notebook book = Notes.book();
        long now = System.currentTimeMillis();
        FishingText.Effect effect = FishingText.effect(text);
        if (effect != null) book.set("effect." + effect.name(), now + effect.millis());
        String over = FishingText.expired(text);
        if (over != null) {
            book.remove("effect." + over);
            if (c.fishingEffects) Alerts.show(over + t(" acabou", " ran out"), Colors.DANGER);
        }
        SeaCreatures.Creature creature = creatures.fromChat(text);
        if (creature != null) {
            book.add("sea.total", 1);
            if (creature.rare()) {
                book.add("sea.count." + creature.name(), 1);
                book.set("sea.last." + creature.name(), book.get("sea.total"));
            }
            for (FishingText.Drop d : FishingText.drops()) if (d.from().contains(creature.name())) book.add("dry." + d.name(), 1);
        }
        FishingText.Drop drop = FishingText.rare(text);
        if (drop != null) {
            long tries = book.get("dry." + drop.name());
            book.set("dry." + drop.name(), 0);
            book.add("got." + drop.name(), 1);
            RngFeed.tries(drop.name(), tries);
            String after = tries == 0 ? "" : t(" depois de ", " after ") + tries;
            String told = c.rareLog ? after : "";
            if (!DropReel.join(drop.name(), told) && !DropShow.join(drop.name(), told) && c.rareLog && !Alerts.join(drop.name(), after)) Alerts.show(drop.name() + after, Colors.MYTHIC);
        }
        if (!c.fishNews) return;
        if (text.startsWith("NEW DISCOVERY: ")) Alerts.show(text.substring(15), Colors.MYTHIC);
        String dye = FishingText.dye(text);
        if (dye != null) Alerts.quiet(dye);
        String reindrake = FishingText.reindrake(text);
        if (reindrake != null) Alerts.show("Reindrake: " + reindrake, Colors.DANGER);
    }

    /** Duas vezes por segundo: iscas, roupa e o que está em volta. */
    private static void look() {
        Config c = PaivaPack.config();
        LocalPlayer me = Minecraft.getInstance().player;
        long now = System.currentTimeMillis();
        double[] here = {me.getX(), me.getY(), me.getZ(), me.getYRot(), me.getXRot()};
        if (!java.util.Arrays.equals(here, stood)) {
            stood = here;
            moved = now;
            warnedStill = false;
        }
        String cakes = SkyBlock.tab().value("Century Cakes");
        if (cakes != null && cakes.startsWith("INACTIVE")) Notes.book().remove("effect.Century Cakes");
        boolean rod = me.getMainHandItem().is(Items.FISHING_ROD);
        if (rod) bait(me.getInventory().getItem(BAIT_SLOT));
        if (!fishing()) return;
        boolean rain = me.level().isRaining();
        if (raining && !rain && c.gearAlerts && SkyBlock.area().equals("The Park")) Alerts.show(t("A chuva parou", "The rain stopped"), Colors.DANGER);
        raining = rain;
        int pieces = 0;
        double share = 0;
        for (EquipmentSlot s : ARMOR) {
            ItemStack piece = me.getItemBySlot(s);
            if (Texts.plain(piece.getHoverName()).contains("Frozen Blaze")) pieces++;
            int level = SkyBlockItem.tag(piece).getCompoundOrEmpty("enchantments").getIntOr("ultimate_bobbin_time", 0);
            if (level > 0) share++;
        }
        frozen = pieces == ARMOR.length;
        bobbin = (int) share;
        if (frozen && c.fishingEffects && now - moved > STILL && !warnedStill) {
            warnedStill = true;
            Alerts.show(t("Mexa-se: a aura do Frozen Blaze parou", "Move: the Frozen Blaze aura stopped"), Colors.DANGER);
        }
        if (c.sulphurRange && ++reads % 10 == 0) sponges(me);
    }

    private static void bait(ItemStack item) {
        String name = Texts.plain(item.getHoverName());
        int left = -1;
        for (String line : SkyBlockItem.lore(item)) {
            Matcher m = BAIT.matcher(line);
            if (m.find()) left = Digits.whole(m.group(1));
        }
        Config c = PaivaPack.config();
        if (c.gearAlerts && fishing() && left >= 0) {
            if (left <= LOW && (baitLeft > LOW || baitLeft < 0)) Alerts.show(t("Restam ", "Only ") + left + t(" iscas", " bait left"), Colors.DANGER);
            else if (!baitName.isEmpty() && !name.equals(baitName) && baitLeft >= 0) Alerts.quiet(t("A isca mudou: ", "Bait changed: ") + name);
        }
        baitLeft = left;
        baitName = left >= 0 ? name : "";
    }

    /** Na hora de arremessar, o que está faltando. Cada aviso aparece no máximo uma vez por minuto. */
    private static void gear(LocalPlayer me, ItemStack rod) {
        if (baitLeft < 0 && me.getInventory().getItem(BAIT_SLOT).is(Items.NETHER_STAR)) once(t("Sem isca", "No bait"));
        List<String> missing = new ArrayList<>();
        for (String line : SkyBlockItem.lore(rod)) for (String part : new String[] {"Hook", "Line", "Sinker"}) if (line.contains(part + " NONE")) missing.add(part);
        if (!missing.isEmpty()) once(t("Falta na vara: ", "Missing on the rod: ") + String.join(", ", missing));
        for (EquipmentSlot s : ARMOR) {
            for (String line : SkyBlockItem.lore(me.getItemBySlot(s))) for (String good : USEFUL) if (line.contains(good)) return;
        }
        once(t("Sem armadura de pesca", "No fishing armor"));
    }

    private static void once(String text) {
        long now = System.currentTimeMillis();
        if (now - told.getOrDefault(text, 0L) < REMIND) return;
        told.put(text, now);
        Alerts.quiet(text);
    }

    /** As esponjas que o Sulphur Skitter procura, só nos pedaços do mapa que têm alguma. */
    private static void sponges(LocalPlayer me) {
        sponges.clear();
        if (!SkyBlock.area().equals("Crimson Isle") || me.fishing == null) return;
        BlockPos center = me.blockPosition();
        for (int cx = center.getX() - SPONGE >> 4; cx <= center.getX() + SPONGE >> 4; cx++) {
            for (int cz = center.getZ() - SPONGE >> 4; cz <= center.getZ() + SPONGE >> 4; cz++) {
                var chunk = me.level().getChunk(cx, cz);
                for (int i = 0; i < chunk.getSectionsCount(); i++) {
                    var section = chunk.getSection(i);
                    int base = chunk.getSectionYFromSectionIndex(i) << 4;
                    if (Math.abs(base + 8 - center.getY()) > SPONGE + 8 || section.hasOnlyAir() || !section.maybeHas(b -> b.is(Blocks.SPONGE))) continue;
                    for (int k = 0; k < 4096; k++) {
                        if (!section.getBlockState(k & 15, k >> 8, k >> 4 & 15).is(Blocks.SPONGE)) continue;
                        BlockPos p = new BlockPos((cx << 4) + (k & 15), base + (k >> 8), (cz << 4) + (k >> 4 & 15));
                        if (p.closerThan(center, SPONGE)) sponges.add(p);
                    }
                }
            }
        }
    }

    private static List<Row> effects() {
        long now = System.currentTimeMillis();
        List<Row> rows = new ArrayList<>();
        Notes.book().under("effect.").forEach((name, end) -> {
            long left = end - now;
            if (left <= 0) {
                Notes.book().remove("effect." + name);
                Alerts.show(name + t(" acabou", " ran out"), Colors.DANGER);
            } else if (!name.equals("Century Cakes") || left < 2 * 3_600_000) {
                rows.add(Row.of(name, SkyTime.clock(left), left < WARN ? Colors.DANGER : Colors.WHITE));
            }
        });
        if (!fishing()) return rows;
        if (bobbin > 0) rows.add(Row.of("Bobbin' Time", Math.min(others, BOBBIN_MOST) + "/" + BOBBIN_MOST, others >= BOBBIN_MOST ? Colors.READY : Colors.WHITE));
        if (frozen) rows.add(Row.of("Frozen Blaze", now - moved > STILL ? t("parado", "stopped") : (STILL - now + moved) / 1000 + "s", now - moved > STILL ? Colors.DANGER : Colors.WHITE));
        if (baitLeft >= 0) rows.add(Row.of(t("Iscas", "Bait"), "" + baitLeft, baitLeft <= LOW ? Colors.DANGER : Colors.WHITE));
        return rows;
    }

    /** As criaturas raras e os drops que mais fazem falta agora. */
    private static List<Row> streaks() {
        if (!fishing()) return List.of();
        Notebook book = Notes.book();
        List<Row> rows = new ArrayList<>();
        book.under("dry.").entrySet().stream().filter(e -> e.getValue() > 0).sorted(Map.Entry.<String, Long>comparingByValue().reversed()).limit(4)
                .forEach(e -> rows.add(Row.of(e.getKey(), "" + e.getValue())));
        long total = book.get("sea.total");
        book.under("sea.last.").entrySet().stream().sorted(Comparator.comparingLong(e -> -e.getValue())).limit(3)
                .forEach(e -> rows.add(Row.of(e.getKey(), total - e.getValue() + t(" criaturas", " creatures"))));
        return rows;
    }
}
