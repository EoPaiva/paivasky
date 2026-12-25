package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Accessories;
import com.exemplo.paivapack.core.Catalog;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.ItemTag;
import com.exemplo.paivapack.core.Needs;
import com.exemplo.paivapack.core.Notebook;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Tree;
import com.exemplo.paivapack.core.Upgrades;
import com.exemplo.paivapack.core.Upgrades.Goal;
import com.exemplo.paivapack.core.Upgrades.Mode;
import com.exemplo.paivapack.core.Upgrades.Plan;
import com.exemplo.paivapack.core.Upgrades.State;
import com.exemplo.paivapack.core.Upgrades.Upgrade;
import com.exemplo.paivapack.core.WornItem;
import com.exemplo.paivapack.core.WornItem.Stat;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.slf4j.LoggerFactory;

/** Lê o que o jogador usa, dos menus que ele mesmo abre, e calcula o que comprar para ficar mais forte. */
public final class Upgrader {
    /** O que o menu /stats e as peças em uso diziam. @param weapon nulo se não havia arma na mão */
    private record Seen(Map<Stat, Double> stats, WornItem weapon, List<WornItem> worn) { }

    /** @param locked acessórios que pedem um nível que o jogador não tem */
    private record Bag(Set<String> owned, Map<Integer, Integer> plain, Catalog catalog, Tree me) { }

    private record Asked(Seen seen, Goal goal, Mode mode, double money, double power, String maxwell, Prices prices, Bag bag) { }

    /** @param now como o jogador está agora */
    public record Found(State now, List<Upgrade> list, Plan plan, int locked) { }

    public static final String STATS = "stats";
    public static final String BAG = "abag";
    private static final Pattern MENU = Pattern.compile("Stats & Equipment|Your Equipment and Stats");
    private static final Pattern POWER_MENU = Pattern.compile("Your Bags|SkyBlock Menu|Stats & Equipment|Your Equipment and Stats|.*Accessory Bag.*");
    private static final List<String> COUNTS = List.of("hot_potato_count", "upgrade_level", "dungeon_item_level", "rarity_upgrades", "art_of_war_count", "artOfPeaceApplied");
    private static final List<EquipmentSlot> ARMOR = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    private static final List<String> TIERS = List.of("COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC");
    private static final int ENOUGH = 4;
    private static final int PATIENCE = 8000;
    private static final int PAUSE = 400;
    private static final String STAR = "estrela";
    private static final String VALUE = "poder.valor";
    private static final String NAME = "poder.nome";

    private static Seen seen;
    private static Notebook whose;
    /** Até quando o próximo /stats volta sozinho para a tela. */
    private static long returning;
    private static long askedAt;
    private static Runnable screen;
    private static volatile Asked asked;
    private static volatile Asked done;
    private static volatile Found found;
    private static final AtomicBoolean busy = new AtomicBoolean();

    private Upgrader() { }

    public static void register(Runnable open) {
        screen = open;
        Config c = PaivaPack.config();
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (String name : new String[] {"upgrade", "upgrades", "melhorar"}) {
                dispatcher.register(ClientCommands.literal(name).requires(x -> c.upgrades).executes(x -> {
                    open.run();
                    return 1;
                }));
            }
        });
        SlotMarks.add(title -> c.upgrades && MENU.matcher(title).matches() ? slots -> {
            stats(slots);
            return List.of();
        } : null);
        SlotMarks.add(title -> c.upgrades && POWER_MENU.matcher(title).matches() ? slots -> {
            for (Slot s : slots) if (!(s.container instanceof Inventory) && s.hasItem()) learn(SkyBlockItem.lore(s.getItem()));
            return List.of();
        } : null);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay && c.upgrades && SkyBlock.active()) learn(List.of(Texts.plain(message).strip()));
        });
    }

    // ---- a leitura ----

    private static void learn(List<String> lines) {
        int power = Upgrades.readPower(lines);
        String name = Upgrades.readName(lines);
        Notebook book = Notes.book();
        if (power > 0 && book.get(VALUE) != power) book.set(VALUE, power);
        if (name != null && book.get(NAME) != name.hashCode()) book.set(NAME, name.hashCode());
    }

    private static void stats(List<Slot> slots) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || SkyBlock.inDungeon()) return; // lá dentro o jogo mostra os números já aumentados
        List<String> lines = new ArrayList<>();
        List<WornItem> worn = new ArrayList<>();
        ItemStack held = player.getMainHandItem();
        WornItem weapon = item(held);
        if (weapon != null && !weapon.weapon()) weapon = null;
        if (weapon != null) worn.add(weapon);
        for (EquipmentSlot slot : ARMOR) {
            WornItem w = item(player.getItemBySlot(slot));
            if (w != null && w.group().equals("ARMOR")) worn.add(w);
        }
        for (Slot s : slots) { // os itens também falam de "Health": só os botões do menu contam
            if (s.container instanceof Inventory || !s.hasItem()) continue;
            WornItem w = item(s.getItem());
            if (w == null) {
                lines.add(Texts.plain(s.getItem().getHoverName()));
                lines.addAll(SkyBlockItem.lore(s.getItem()));
            } else if (w.group().equals("EQUIPMENT")) worn.add(w);
        }
        Map<Stat, Double> read = WornItem.menu(lines);
        if (read.size() < ENOUGH) return; // o menu ainda está chegando
        Seen now = new Seen(read, weapon, List.copyOf(worn));
        if (!now.equals(seen)) seen = now;
        whose = Notes.book();
        boolean back = System.currentTimeMillis() < returning;
        returning = 0;
        if (!back) return;
        player.closeContainer();
        screen.run();
    }

    /** @return nulo se não é um item do SkyBlock */
    private static WornItem item(ItemStack stack) {
        String id = SkyBlockItem.id(stack);
        if (id.isEmpty()) return null;
        ItemTag.Source from = SkyBlockItem.source(stack);
        Map<String, Integer> counts = new HashMap<>();
        for (String name : COUNTS) if (from.count(name) > 0) counts.put(name, from.count(name));
        List<String> open = SkyBlockItem.tag(stack).getCompoundOrEmpty("gems").getListOrEmpty("unlocked_slots").stream().map(x -> x.asString().orElse("")).toList();
        return WornItem.of(id, ItemDrawer.name(id), SkyBlockItem.lore(stack), from.text("modifier"), counts, from.levels("enchantments"), from.gems(), open);
    }

    // ---- o que a tela pergunta ----

    /** Abre o menu do jogo; quando ele chega, o mod lê e volta para a tela. */
    public static void read() {
        returning = System.currentTimeMillis() + PATIENCE;
        KeyCommands.send(STATS);
    }

    /** Uma escolha mudou: refaz a conta já. */
    public static void changed() { askedAt = 0; }

    private static Seen seen() { return whose == Notes.book() ? seen : null; }

    public static boolean ready() { return seen() != null; }

    /** O nome da arma lida, ou nulo. */
    public static String weapon() { return seen() == null || seen.weapon == null ? null : seen.weapon.name(); }

    /** Vida contando a defesa, ou zero se o /stats ainda não foi aberto. */
    public static double life() {
        Seen now = seen();
        return now == null ? 0 : now.stats.getOrDefault(Stat.HP, 0.0) * (1 + now.stats.getOrDefault(Stat.DEF, 0.0) / 100);
    }

    public static int accessories() { return AccessoryList.owned().size(); }

    /** O que os menus disseram, ou o que diz o perfil do jogador. */
    public static int power() {
        long read = Notes.book().get(VALUE);
        return (int) (read > 0 ? read : AccessoryList.me().number("stats.accessories.highestMagicalPower"));
    }

    /** O poder escolhido no Maxwell, ou vazio se não se sabe. */
    public static String maxwell() {
        long code = Notes.book().get(NAME);
        String profile = AccessoryList.me().text("stats.accessories.selectedPower");
        for (String name : Upgrades.names()) if (code == 0 ? name.equalsIgnoreCase(profile) : name.hashCode() == code) return name;
        return "";
    }

    public static double money() {
        double chosen = PaivaPack.config().upgradeBudget;
        return chosen > 0 ? chosen : Flipper.purse();
    }

    public static Goal goal() { return Goal.values()[Math.clamp(PaivaPack.config().upgradeGoal, 0, 2)]; }

    public static Mode mode() { return Mode.values()[Math.clamp(PaivaPack.config().upgradeMode, 0, 2)]; }

    /** A última conta; roda fora da linha principal do jogo. Nulo se falta ler algo ou se os preços não chegaram. */
    public static Found find() {
        Market.hurry();
        Prices prices = Market.prices();
        Catalog catalog = ItemDrawer.catalog();
        Seen me = seen();
        if (prices == null || catalog == null || me == null) return null;
        Asked last = done;
        boolean same = last != null && last.seen == me && last.goal == goal() && last.mode == mode();
        long time = System.currentTimeMillis();
        if (same && time - askedAt < PAUSE) return found; // a tela pergunta a cada quadro
        askedAt = time;
        Asked now = new Asked(me, goal(), mode(), Math.floor(money()), power(), maxwell(), prices, new Bag(AccessoryList.owned(), AccessoryList.plain(), catalog, AccessoryList.me()));
        asked = now;
        if (!now.equals(last) && busy.compareAndSet(false, true)) Thread.ofVirtual().name("PaivaPack upgrades").start(Upgrader::count);
        return same ? found : null;
    }

    private static void count() {
        Asked now = asked;
        try {
            found = count(now);
        } catch (RuntimeException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui calcular as melhorias", e);
            found = null;
        } finally {
            done = now;
            busy.set(false);
        }
    }

    private static Found count(Asked a) {
        String weapon = a.seen.weapon == null ? "" : a.seen.weapon.name();
        State now = State.of(a.seen.stats, a.seen.weapon, a.seen.worn, a.power, a.maxwell, a.mode, Upgrades.scaling(weapon));
        List<Upgrade> all = new ArrayList<>(Upgrades.all(now, a.seen.worn, a.goal, a.prices::buy));
        double level = a.bag.me.number("stats.skills.levels.combat.level");
        all.addAll(Upgrades.powers(now, a.goal, a.prices::buy, level > 0 ? (int) level : -1));
        int locked = 0;
        if (a.power > 0 && !a.maxwell.isEmpty() && !a.bag.owned.isEmpty()) {
            for (Accessories.Missing m : Accessories.missing(a.bag.owned, a.bag.catalog.entries(), a.prices::buy)) {
                Catalog.Entry e = a.bag.catalog.get(m.id());
                if (!e.needs().isEmpty() && Needs.missing(e.needs(), a.bag.me)) locked++;
                else all.add(Upgrades.accessory(m.id(), m.name(), m.price(), m.power()));
            }
            double cost = a.prices.buy("RECOMBOBULATOR_3000");
            a.bag.plain.forEach((tier, many) -> {
                if (cost > 0 && tier < TIERS.size() - 1) all.add(Upgrades.recombobulate(TIERS.get(tier), many, Accessories.power(TIERS.get(tier + 1)) - Accessories.power(TIERS.get(tier)), cost));
            });
        }
        all.removeIf(u -> !(u.gain(now, a.goal, u.times()) > 0));
        return new Found(now, Upgrades.best(now, all, a.goal), Upgrades.plan(now, all, a.goal, a.money), locked);
    }

    /** O nome de um passo: o que se compra. */
    public static String title(Upgrade u) {
        return switch (u.kind()) {
            case POWER -> t("Poder ", "Power ") + u.place();
            case ACCESSORY -> u.place();
            case STAR -> u.item().endsWith("_MASTER_STAR") ? ItemDrawer.name(u.item()) : t("Estrela ", "Star ") + u.key().substring(u.key().indexOf(STAR) + STAR.length());
            default -> ItemDrawer.name(u.item());
        };
    }

    /** Onde ele vai. */
    public static String where(Upgrade u) {
        return switch (u.kind()) {
            case POWER -> u.cost() == 0 ? t("de graça, no Maxwell", "free, at Maxwell") : t("9 pedras no Maxwell; de graça se você já liberou", "9 stones at Maxwell; free if already unlocked");
            case ACCESSORY -> t("bolsa de acessórios", "accessory bag");
            case RECOMB -> TIERS.contains(u.place()) ? t("acessórios ", "accessories: ") + tier(u.place()) : u.place();
            default -> u.place();
        };
    }

    private static String tier(String tier) {
        return switch (tier) {
            case "COMMON" -> t("comuns", "common");
            case "UNCOMMON" -> t("incomuns", "uncommon");
            case "RARE" -> t("raros", "rare");
            case "EPIC" -> t("épicos", "epic");
            default -> t("lendários", "legendary");
        };
    }

    /** O comando que leva até ele, ou vazio. */
    public static String command(Upgrade u) {
        if (u.kind() == Upgrades.Kind.POWER && u.item().isEmpty()) return "warp hub";
        Prices prices = Market.prices();
        return prices == null ? "" : com.exemplo.paivapack.core.Improve.market(prices, u.item(), ItemDrawer.name(u.item()));
    }
}
