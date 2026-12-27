package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.Profile;
import com.exemplo.paivapack.core.ChestMemory;
import com.exemplo.paivapack.core.ChestMemory.Head;
import com.exemplo.paivapack.core.ChestMemory.Part;
import com.exemplo.paivapack.core.ChestMemory.Run;
import com.exemplo.paivapack.core.ChestMemory.Seen;
import com.exemplo.paivapack.core.ChestMemory.Value;
import com.exemplo.paivapack.core.ChestPlan;
import com.exemplo.paivapack.core.ChestPlan.Offer;
import com.exemplo.paivapack.core.ChestPlan.Pick;
import com.exemplo.paivapack.core.ChestPlan.Plan;
import com.exemplo.paivapack.core.ChestPlan.Step;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.CroesusRun;
import com.exemplo.paivapack.core.DungeonChest;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.RunLog;
import com.exemplo.paivapack.inventory.ChestValue.Line;
import com.exemplo.paivapack.inventory.SlotMarks.Mark;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.Kuudra;
import com.exemplo.paivapack.world.Highlights;
import com.exemplo.paivapack.world.LuckKeeper;
import com.exemplo.paivapack.world.Purse;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.slf4j.LoggerFactory;

/**
 * Quais baús do Croesus abrir com o dinheiro e as chaves de agora, somando todas as corridas que o jogador já olhou.
 * Só lê o que está na tela: nunca clica, compra ou muda de página.
 */
public final class Croesus {
    /** Sem nenhum menu dele por este tempo, a próxima vez é outra visita. */
    private static final long VISIT = 30_000;
    /** Quanto a resposta de uma compra pode demorar. */
    private static final long ANSWER = 20_000;
    private static final long LIMIT = 150;
    /** Preços mais velhos que isto, em minutos, são ditos na tela. */
    private static final long OLD = 15;
    private static final int LISTED = 8;
    private static final int EVERY = 600;
    private static final int GOLD = 0xFFC857;
    private static final Pattern BOUGHT = Pattern.compile("([A-Z]+) CHEST REWARDS");
    private static final List<String> KEYS = List.of("Dungeon Chest Key", "Kuudra Key", "Hot Kuudra Key", "Burning Kuudra Key", "Fiery Kuudra Key", "Infernal Kuudra Key");

    /** Uma linha da lista. @param run nulo quando há outra igual e não dá para saber qual é qual */
    private record Place(int slot, Run run, boolean done) { }

    /** Tudo o que muda a resposta. */
    private record Question(int content, long budget, List<Integer> keys, Prices prices, boolean essence, boolean second) { }

    /** @param values o que cada corrida olhada oferece @param short quanto falta para o primeiro baú que compensa, ou zero */
    private record Answer(Plan plan, long budget, Map<String, Value> values, long missing, boolean positive) { }

    /** O jogador clicou em comprar; só vale depois que o jogo confirmar. */
    private record Intent(Run run, String chest, long coins, boolean kuudra, double purse, long at, RunLog.Loot loot, RunLog.Run mine) { }

    private static final ExecutorService worker = Executors.newSingleThreadExecutor(job -> {
        Thread thread = new Thread(job, "PaivaSky-baus");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY + 1);
        return thread;
    });

    private static Path root;
    private static Path file;
    private static ChestMemory memory = new ChestMemory();

    private static final Map<Integer, List<Place>> pages = new TreeMap<>();
    private static boolean hot;
    private static int page = 1;
    private static int last = 1;
    private static long seen;
    private static Run current;
    private static boolean ending;
    private static Intent intent;
    private static String rolling = "";
    /** O que já foi pago e o placar ainda não mostrou. */
    private static long debt;
    private static double before;
    private static long owed;

    private static long signature;
    private static int still;
    private static boolean loaded;
    /** O jogador já escolheu uma corrida nesta lista. */
    private static boolean left;
    private static int content;
    private static Question asked;
    private static int number;
    private static Answer answer;
    private static boolean fresh;
    private static int ticks;

    private Croesus() { }

    static boolean on() { return PaivaPack.config().dungeonChests && PaivaPack.config().croesusPlan; }

    /** O plano e as chances do /azar leem os mesmos menus. */
    static boolean reads() { return on() || PaivaPack.config().dungeonChests && LuckKeeper.on(); }

    /** Uma dungeon acabou agora: os baús dela já foram sorteados, olhados ou não. */
    public static void ended(String floor) {
        if (!reads() || floor == null || !floor.matches("[FM][1-7]")) return;
        current = memory.finished(floor, System.currentTimeMillis());
        ending = true;
    }

    /** O jogador pediu outro sorteio; só vale quando o baú disser que já foi sorteado de novo. */
    static void rolling(String chest) { rolling = chest; }

    public static void register(Path folder) {
        root = folder;
        Profile.onChange(next -> {
            save();
            file = root.resolve(Minecraft.getInstance().getUser().getProfileId().toString()).resolve(next + ".json");
            memory = new ChestMemory();
            try {
                memory = ChestMemory.load(file, System.currentTimeMillis());
            } catch (IOException e) {
                LoggerFactory.getLogger("PaivaPack").warn("Não consegui ler os baús do Croesus", e);
            }
            forget();
        });
        SkyBlock.onLeave(() -> {
            forget();
            ending = false;
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || intent == null) return;
            Matcher m = BOUGHT.matcher(Texts.plain(message).strip());
            if (m.matches() && intent.chest.toUpperCase(java.util.Locale.ROOT).startsWith(m.group(1) + " ")) confirm();
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (++ticks % EVERY == 0) save();
            List<Run> gone = memory.gone();
            if (!gone.isEmpty()) LuckKeeper.gone(gone);
            if (intent == null) return;
            double purse = Purse.coins();
            // O clique e a saída do valor exato, juntos, só podem ser esta compra
            if (intent.coins >= 1000 && intent.purse > 0 && purse >= 0 && Math.abs(intent.purse - purse - intent.coins) < 1) confirm();
            else if (System.currentTimeMillis() - intent.at > ANSWER) intent = null;
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> save());
        SlotMarks.add(title -> on() && MenuHelp.CROESUS.matcher(title).matches() ? slots -> marks() : null);
    }

    private static void save() {
        if (file == null || !memory.changed()) return;
        try {
            memory.save(file);
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui guardar os baús do Croesus", e);
        }
    }

    private static void forget() {
        pages.clear();
        current = null;
        intent = null;
        rolling = "";
        debt = 0;
        asked = null;
        answer = null;
        number++;
    }

    // ---- o que está na tela

    /** Um menu novo abriu. */
    static void open(String title) {
        long now = System.currentTimeMillis();
        boolean vesuvius = title.endsWith("Vesuvius");
        boolean list = MenuHelp.CROESUS.matcher(title).matches();
        if (now - seen > VISIT || list && hot != vesuvius) {
            pages.clear();
            answer = null;
            asked = null;
            memory.expire(now);
        }
        if (list) {
            hot = vesuvius;
            int[] at = ChestMemory.page(title);
            page = at[0];
            last = Math.max(at[0], at[1]);
        }
        seen = now;
        signature = 0;
        still = 0;
        loaded = false;
        left = false;
    }

    /** Verdadeiro quando os itens mudaram e já pararam de chegar. */
    private static boolean settled(List<Slot> slots) {
        seen = System.currentTimeMillis();
        long sign = 1;
        for (Slot s : slots) if (!(s.container instanceof Inventory)) sign = sign * 31 + (s.hasItem() ? System.identityHashCode(s.getItem()) : 0);
        if (sign != signature) {
            signature = sign;
            still = 0;
            return false;
        }
        return ++still == 2;
    }

    /** A lista de corridas. */
    static void list(List<Slot> slots) {
        // O item clicado sai do lugar até o servidor responder: ler agora perderia a corrida escolhida
        if (left) {
            seen = System.currentTimeMillis();
            return;
        }
        if (settled(slots)) {
            long now = System.currentTimeMillis();
            List<Head> heads = new ArrayList<>();
            List<Integer> at = new ArrayList<>();
            for (Slot s : slots) {
                if (s.container instanceof Inventory || !s.hasItem()) continue;
                Head h = ChestMemory.head(Texts.plain(s.getItem().getHoverName()).strip(), SkyBlockItem.lore(s.getItem()), now);
                if (h == null) continue;
                heads.add(h);
                at.add(s.index);
            }
            List<Run> elsewhere = new ArrayList<>();
            boolean start = true;
            for (int i = 1; i < page; i++) start &= pages.containsKey(i);
            for (var e : pages.entrySet()) if (e.getKey() != page) for (Place p : e.getValue()) if (p.run != null) elsewhere.add(p.run);
            List<Run> runs = memory.meet(heads, elsewhere, start, now);
            List<Place> places = new ArrayList<>();
            for (int i = 0; i < heads.size(); i++) places.add(new Place(at.get(i), runs.get(i), heads.get(i).done()));
            if (!places.isEmpty()) pages.put(page, places);
            if (pages.size() == last) memory.only(here(), hot);
            for (int i = 0; i < heads.size(); i++) if (intent != null && intent.run != null && intent.run == runs.get(i) && !heads.get(i).run().unopened()) confirm();
            loaded = true;
            content++;
        }
        ask(slots);
    }

    /** Os baús de uma corrida, com o que há em cada um. */
    static void detail(String title, List<Slot> slots) {
        Prices prices = Market.prices();
        if (prices == null) return;
        if (settled(slots) && current != null) {
            CroesusRun shown = CroesusRun.read(title, List.of(), 0);
            if (shown != null && !shown.floor().equals(current.floor)) return;
            List<Seen> all = new ArrayList<>();
            for (Slot s : slots) {
                String name = Texts.plain(s.getItem().getHoverName()).strip();
                if (s.container instanceof Inventory || !DungeonChest.is(name)) continue;
                Seen one = ChestMemory.seen(name, SkyBlockItem.lore(s.getItem()), current.floor, l -> SkyBlockItem.tier(s.getItem(), l), prices);
                if (one.opened && intent != null && intent.run == current && intent.chest.equals(name)) confirm();
                all.add(one);
            }
            memory.learn(current, all, true);
            LuckKeeper.chests(current, all);
            loaded = true;
            content++;
        }
        ask(slots);
    }

    /** Um baú aberto para olhar, no Croesus ou no fim da corrida. */
    static void reward(String title, List<Slot> slots) {
        Prices prices = Market.prices();
        if (prices == null || !settled(slots)) return;
        boolean end = SkyBlock.inDungeon() || Kuudra.floor() != null;
        if (end && !ending) {
            String floor = MenuNotes.floor();
            current = floor == null || floor.isEmpty() ? null : memory.finished(floor, System.currentTimeMillis());
            ending = true;
        }
        if (current == null) return;
        Seen one = null;
        for (Slot s : slots) if (!(s.container instanceof Inventory) && Texts.plain(s.getItem().getHoverName()).strip().equals("Open Reward Chest"))
            one = ChestMemory.seen(title, SkyBlockItem.lore(s.getItem()), current.floor, l -> "", prices);
        if (one == null) return;
        one.parts.clear();
        for (Slot s : slots) {
            if (s.container instanceof Inventory || !s.hasItem()) continue;
            String name = Texts.plain(s.getItem().getHoverName()).strip();
            String key = SkyBlockItem.priceKey(s.getItem());
            int count = s.getItem().getCount();
            if (key != null) one.parts.add(new Part(ChestValue.called(s.getItem(), name) + (count > 1 ? " x" + count : ""), key, count));
            else if (name.contains(" Essence")) one.parts.add(DungeonChest.part(name, prices));
        }
        if (rolling.equals(title) && slots.stream().anyMatch(s -> Texts.plain(s.getItem().getHoverName()).strip().equals("Reroll Chest") && SkyBlockItem.lore(s.getItem()).stream().anyMatch(l -> l.contains("already rerolled")))) {
            memory.rolled(current, title);
            rolling = "";
        }
        memory.learn(current, List.of(one), false);
        // Entre o pedido e a confirmação não dá para saber de qual sorteio são os itens
        if (!rolling.equals(title)) LuckKeeper.chests(current, List.of(one));
        content++;
    }

    /** O jogador escolheu uma corrida da lista. */
    static void chosen(int slot) {
        current = null;
        for (Place p : pages.getOrDefault(page, List.of())) if (p.slot == slot) {
            current = p.run;
            left = true;
        }
    }

    // ---- a compra

    /** O jogador clicou em abrir. Falta o jogo dizer que abriu. @param mine a corrida no histórico, ou nulo */
    static void buying(String chest, List<Slot> slots, RunLog.Loot loot, RunLog.Run mine) {
        long coins = 0;
        for (Slot s : slots) if (Texts.plain(s.getItem().getHoverName()).strip().equals("Open Reward Chest")) coins = (long) Math.ceil(DungeonChest.cost(SkyBlockItem.lore(s.getItem())));
        boolean kuudra = loot.floor != null && loot.floor.startsWith("K");
        intent = new Intent(on() ? current : null, chest, coins, kuudra, Purse.coins(), System.currentTimeMillis(), loot, mine);
    }

    private static void confirm() {
        Intent done = intent;
        intent = null;
        if (done.run != null) memory.bought(done.run, done.chest, done.kuudra);
        if (done.coins > 0 && done.purse > 0 && Purse.coins() == done.purse) {
            debt = done.coins;
            before = done.purse;
            owed = System.currentTimeMillis();
        }
        Highlights.chest(done.loot, done.mine == null ? 0 : done.mine.when, done.run != null && done.run.rolled.contains(done.chest));
        content++;
    }

    // ---- a conta

    private static Collection<Run> here() {
        List<Run> all = new ArrayList<>();
        for (List<Place> page : pages.values()) for (Place p : page) if (p.run != null) all.add(p.run);
        return all;
    }

    /** As moedas livres. {bolsa ou -1, livres} */
    private static long[] money() {
        Config c = PaivaPack.config();
        double purse = Purse.coins();
        if (debt > 0 && (purse != before || System.currentTimeMillis() - owed > ANSWER)) debt = 0;
        double free = purse < 0 ? c.croesusCap : Math.max(0, purse - debt - (c.coinReserve ? c.reserve : 0));
        if (c.croesusCap > 0) free = Math.min(free, c.croesusCap);
        return new long[] {(long) purse, (long) Math.floor(free)};
    }

    private static void ask(List<Slot> slots) {
        Prices market = Market.prices();
        Prices prices = ChestValue.kept();
        if (prices == null || pages.isEmpty()) return;
        Config c = PaivaPack.config();
        int[] keys = new int[ChestPlan.KEYS];
        for (Slot s : slots) {
            if (!(s.container instanceof Inventory) || !s.hasItem()) continue;
            int kind = KEYS.indexOf(Texts.plain(s.getItem().getHoverName()).strip());
            if (kind >= 0) keys[kind] += s.getItem().getCount();
        }
        long budget = money()[1];
        Question q = new Question(content, budget, Arrays.stream(keys).boxed().toList(), prices, c.chestEssence, c.secondChest);
        if (q.equals(asked)) return;
        asked = q;
        int mine = ++number;
        Map<String, Value> values = new HashMap<>();
        List<ChestPlan.Run> runs = new ArrayList<>();
        long missing = 0;
        boolean positive = false;
        for (Run r : here()) {
            if (r.done || !r.whole && r.chests.isEmpty()) continue;
            Value v = ChestMemory.value(r, prices, market, c.chestEssence);
            values.put(r.id, v);
            List<Pick> picks = ChestMemory.picks(r, v, market, c.secondChest);
            for (Pick p : picks) if (p.margin() > 0) {
                positive = true;
                long left = p.spend() - budget;
                if (left > 0 && (missing == 0 || left < missing)) missing = left;
            }
            runs.add(new ChestPlan.Run(r.id, r.until(), picks));
        }
        long gap = missing;
        boolean good = positive;
        worker.execute(() -> {
            if (mine != number) return;
            Plan plan = ChestPlan.solve(runs, budget, keys, LIMIT);
            Minecraft.getInstance().execute(() -> {
                if (mine != number) return; // o perfil, a página ou o preço já é outro
                answer = new Answer(plan, budget, values, gap, good);
                fresh = true;
            });
        });
    }

    /** Verdadeiro uma vez depois de cada resposta nova. */
    static boolean fresh() {
        boolean now = fresh;
        fresh = false;
        return now;
    }

    private static Step step(Run r) { return answer == null || r == null ? null : answer.plan.steps().stream().filter(s -> s.run().equals(r.id)).findFirst().orElse(null); }

    private static boolean looked(Run r) { return answer != null && r != null && r.whole && answer.values.containsKey(r.id); }

    // ---- o que aparece

    private static List<Mark> marks() {
        List<Mark> marks = new ArrayList<>();
        List<Step> steps = answer == null ? List.of() : answer.plan.steps();
        for (Place p : pages.getOrDefault(page, List.of())) {
            Step step = step(p.run);
            if (p.done) marks.add(Mark.of(p.slot, Colors.DANGER, 0.7));
            else if (step != null) marks.add(new Mark(p.slot, "" + (steps.indexOf(step) + 1), "+" + Prices.format(step.pick().margin()), Colors.READY, 1, null));
            else if (looked(p.run)) marks.add(Mark.of(p.slot, Colors.DIM, 0.25));
            else marks.add(new Mark(p.slot, "?", "", p.run != null && p.run.opened ? GOLD : Colors.WHITE, 0.6, null));
        }
        return marks;
    }

    private static String chests(Pick p) { return String.join(" + ", p.chests().stream().map(c -> c.replace(" Chest", "")).toList()); }

    /** O texto embaixo do baú. */
    static String text() {
        if (!loaded || answer == null) return pages.isEmpty() && still > 20 ? "" : t("Lendo baús…", "Reading chests…");
        return answer.plan.steps().isEmpty() ? "" : t("Plano ", "Plan ") + "+" + Prices.format(answer.plan.margin());
    }

    /** O plano, ou a corrida que está com o mouse em cima. */
    static List<Line> lines(int hovered) {
        if (answer == null || pages.isEmpty()) return List.of();
        for (Place p : pages.getOrDefault(page, List.of())) if (p.slot == hovered && !p.done) return about(p);
        List<Line> lines = new ArrayList<>();
        Config c = PaivaPack.config();
        List<Step> steps = answer.plan.steps();
        int waiting = 0;
        int looked = 0;
        int twins = 0;
        for (List<Place> list : pages.values()) for (Place p : list) {
            if (p.done) continue;
            if (p.run == null) twins++;
            else if (looked(p.run)) looked++;
            else waiting++;
        }
        if (looked == 0) return List.of();
        long[] money = money();
        if (!steps.isEmpty()) {
            lines.add(Line.big(answer.plan.exact() ? t("Abrindo o que compensa", "Opening what pays") : t("Plano aproximado", "Approximate plan"), "+" + Prices.format(answer.plan.margin()), Colors.READY));
            Map<String, Integer> where = new HashMap<>();
            pages.forEach((n, list) -> list.forEach(p -> { if (p.run != null) where.put(p.run.id, n); }));
            Map<String, Run> runs = new HashMap<>();
            for (Run r : here()) runs.put(r.id, r);
            double most = Math.max(1, steps.getFirst().pick().margin());
            for (int i = 0; i < Math.min(LISTED, steps.size()); i++) {
                Step s = steps.get(i);
                int at = where.getOrDefault(s.run(), page);
                String name = (i + 1) + "  " + runs.get(s.run()).floor + " " + chests(s.pick()) + (at == page ? "" : t(" · pág. ", " · page ") + at);
                lines.add(new Line(ItemStack.EMPTY, name, "+" + Prices.format(s.pick().margin()), Colors.READY, s.pick().margin() / most));
            }
            if (steps.size() > LISTED) lines.add(new Line(t("Mais ", "") + (steps.size() - LISTED) + t("", " more"), "+" + Prices.format(steps.subList(LISTED, steps.size()).stream().mapToLong(s -> s.pick().margin()).sum()), Colors.WHITE));
            lines.add(new Line(t("Custa", "Costs"), Prices.format(answer.plan.spend()), Colors.WHITE, true));
        } else {
            String why = answer.missing > 0 ? t("Falta dinheiro para o que compensa", "Not enough coins for what pays")
                    : answer.positive ? t("Falta a chave para o que compensa", "You lack the key for what pays") : t("Nenhum baú pago compensa", "No paid chest is worth it");
            lines.add(new Line(why, "", Colors.WHITE));
            if (answer.missing > 0) lines.add(new Line(t("Faltam", "Missing"), Prices.format(answer.missing), Colors.DANGER));
        }
        lines.add(new Line(money[0] < 0 && c.croesusCap > 0 ? t("Simulando com", "Simulating with") : t("Livre para gastar", "Free to spend"), money[0] < 0 && c.croesusCap <= 0 ? "?" : Prices.format(money[1]), Colors.WHITE, steps.isEmpty()));
        if (debt > 0) lines.add(new Line(t("Aguardando o saldo mudar", "Waiting for your balance"), "", Colors.DIM));
        else if (money[0] < 0) lines.add(new Line(c.croesusCap > 0 ? t("Sem ler a sua bolsa", "Could not read your purse") : t("Bolsa não lida: só os de graça", "Purse not read: free ones only"), "", Colors.DIM));
        else if (c.coinReserve && c.reserve > 0) lines.add(new Line(t("Reserva", "Reserve"), Prices.format(c.reserve), Colors.DIM));
        lines.add(new Line(t("Corridas na conta", "Runs counted"), looked + t(" de ", " of ") + (looked + waiting + twins), waiting + twins > 0 ? Colors.WHITE : Colors.DIM, true));
        if (last > pages.size()) lines.add(new Line(t("Páginas vistas", "Pages seen"), pages.size() + t(" de ", " of ") + last, Colors.WHITE));
        if (waiting > 0) lines.add(new Line(t("Abra as com ? para incluir", "Open the ones with ? to add them"), "", Colors.DIM));
        if (twins > 0) lines.add(new Line(twins + t(" iguais: veja a página 1 antes", " look the same: see page 1 first"), "", Colors.DIM));
        long gaps = here().stream().map(r -> answer.values.get(r.id)).filter(v -> v != null && !(v.missing().isEmpty() && v.unread().isEmpty())).count();
        if (gaps > 0) lines.add(new Line(t("Com item sem preço", "With an unpriced item"), "" + gaps, Colors.DIM));
        if (Market.minutes() >= OLD) lines.add(new Line(t("Preços de ", "Prices from ") + Market.minutes() + t(" min atrás", " min ago"), "", Colors.DIM));
        return lines;
    }

    private static List<Line> about(Place p) {
        List<Line> lines = new ArrayList<>();
        Run r = p.run;
        if (r == null) {
            lines.add(new Line(t("Há outra corrida igual a esta", "Another run looks just like this"), "", Colors.WHITE));
            lines.add(new Line(t("Fica fora do plano para não errar", "Left out of the plan to stay right"), "", Colors.DIM));
            return lines;
        }
        String head = r.floor + (r.score > 0 ? " · " + r.score : "");
        if (!looked(r)) {
            lines.add(new Line(head, "", Colors.WHITE));
            lines.add(new Line(t("Falta olhar os baús dela", "Its chests were not seen yet"), "", Colors.DIM));
            double usual = com.exemplo.paivapack.core.FloorMoney.each(com.exemplo.paivapack.Notes.book(), r.floor);
            if (usual > 0) lines.add(new Line(t("Sua média no ", "Your average on ") + r.floor, "~" + Prices.format(usual), Colors.WHITE));
            return lines;
        }
        Step step = step(r);
        Value v = answer.values.get(r.id);
        List<Offer> offers = v.offers().stream().sorted(Comparator.comparingLong((Offer o) -> -o.margin())).toList();
        if (step != null) lines.add(Line.big(head + " · " + chests(step.pick()), "+" + Prices.format(step.pick().margin()), Colors.READY));
        else lines.add(new Line(head + t(" · fora do plano", " · not in the plan"), "", Colors.WHITE));
        if (step == null && !offers.isEmpty()) lines.add(new Line(offers.getFirst().margin() <= 0 ? t("Nenhum baú dela compensa", "None of its chests pay") : r.opened ? t("O segundo não paga a chave", "The second does not pay the key") : t("O dinheiro rende mais em outras", "Your coins do better elsewhere"), "", Colors.DIM));
        List<String> show = step != null ? step.pick().chests() : offers.isEmpty() ? List.of() : List.of(offers.getFirst().chest());
        for (String name : show) for (Seen s : r.chests) if (s.chest.equals(name)) {
            lines.add(new Line(name, "", Colors.WHITE, true));
            ChestValue.items(lines, sum(s, r));
        }
        for (Offer o : offers) if (!show.contains(o.chest())) {
            lines.add(new Line(t("Ficou de fora: ", "Left out: ") + o.chest().replace(" Chest", ""), MenuHelp.coins(o.margin()), o.margin() < 0 ? Colors.DANGER : Colors.WHITE, true));
            break;
        }
        for (String name : v.missing()) lines.add(new Line(name.replace(" Chest", "") + t(": item sem preço", ": unpriced item"), "", Colors.DIM));
        for (String name : v.unread()) lines.add(new Line(name.replace(" Chest", "") + t(": custo não lido", ": cost not read"), "", Colors.DIM));
        Config c = PaivaPack.config();
        lines.add(new Line(c.chestOrders ? t("Preço por ordem de venda", "Sell offer prices") : t("Preço de vender na hora", "Instant sell prices"), c.chestFees ? t("sem as taxas", "after fees") : t("taxas não contadas", "fees not counted"), Colors.DIM, true));
        lines.add(new Line(t("Some do Croesus em", "Leaves Croesus in"), "~" + Math.max(0, (r.until() - System.currentTimeMillis()) / 3_600_000) + " h", Colors.DIM));
        return lines;
    }

    private static DungeonChest.Chest sum(Seen s, Run r) {
        Prices kept = ChestValue.kept();
        Prices market = Market.prices();
        List<DungeonChest.Item> items = new ArrayList<>();
        for (Part p : s.parts) if (PaivaPack.config().chestEssence || !p.key().startsWith("ESSENCE_")) items.add(new DungeonChest.Item(p.name(), kept.of(p.key()) * p.count(), p.key()));
        boolean second = r.opened && !r.floor.startsWith("K");
        double key = s.kuudra > 0 ? com.exemplo.paivapack.core.KuudraKey.cost("K" + s.kuudra, market) : second ? Math.max(0, market.buy("DUNGEON_CHEST_KEY")) : 0;
        return new DungeonChest.Chest(s.chest, items, s.coins + key, key > 0);
    }

    /** Dentro de uma corrida: o que o plano de todas diz sobre ela. Nulo se ela não veio da lista. */
    static Line place() {
        if (!looked(current)) return null;
        Step step = step(current);
        if (step != null) return new Line(t("No plano geral: ", "In the full plan: ") + chests(step.pick()), "+" + Prices.format(step.pick().margin()), Colors.MOON);
        return new Line(t("Fora do plano geral", "Not in the full plan"), "", Colors.DIM);
    }

    /** Para as provas: o plano de agora, em palavras. */
    public static String story() {
        if (answer == null) return "";
        Map<String, Run> runs = new HashMap<>();
        for (Run r : here()) runs.put(r.id, r);
        return String.join("|", answer.plan.steps().stream().map(s -> runs.get(s.run()).floor + " " + chests(s.pick()) + " " + s.pick().margin()).toList());
    }
}
