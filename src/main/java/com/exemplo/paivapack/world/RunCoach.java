package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.Profile;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Brand;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.CroesusRun;
import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.DungeonChest;
import com.exemplo.paivapack.core.DungeonData;
import com.exemplo.paivapack.core.DungeonRun;
import com.exemplo.paivapack.core.DungeonText;
import com.exemplo.paivapack.core.Menus;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.RoomBook;
import com.exemplo.paivapack.core.RoomClock;
import com.exemplo.paivapack.core.RunFile;
import com.exemplo.paivapack.core.Form;
import com.exemplo.paivapack.core.RunLog;
import com.exemplo.paivapack.core.Session;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.Gear;
import com.exemplo.paivapack.inventory.ItemDrawer;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.hud.ScreenExtras;
import com.exemplo.paivapack.paint.Colors;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.slf4j.LoggerFactory;

/** Aprende com as dungeons do jogador: guarda cada corrida, o tempo em cada sala, o que ele esquece e o que costuma levar. */
public final class RunCoach {
    /** O que o jogo deixa pegar dos sacks com /gfs. */
    private static final Set<String> IN_SACKS = Set.of("ENDER_PEARL", "SPIRIT_LEAP", "SUPERBOOM_TNT", "INFLATABLE_JERRY", "DECOY");
    /** Salas com um prêmio que quase ninguém vê. */
    private static final Set<String> RARE = Set.of("Trinity", "Tomioka", "Duncan");
    /** O inventário chega um pouco depois do mundo. */
    private static final long SETTLED = 2000;

    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final String PET = "PET-";
    private static final String EMPTY = "-";

    /** O XP total das Catacombs, desde a última vez que o perfil foi lido. */
    public static final String XP = "cata.xp";

    private static final RoomClock clock = new RoomClock();
    private static final List<RunLog.Fall> falls = new ArrayList<>();
    private static RunLog log = new RunLog();
    private static Path folder;
    private static String room;
    private static int score;
    private static long entered;
    private static boolean checked;
    private static boolean playing;
    private static String arrivedPet;

    private RunCoach() { }

    public static RunLog log() { return log; }

    /** O tempo na sala de agora, ou zero. */
    static long roomTime() { return PaivaPack.config().roomMemory && room != null ? clock.time() : 0; }

    public static List<RoomBook.Room> rooms() { return book().rooms(); }

    public static RoomBook book() { return new RoomBook(Notes.book()); }

    /** O ritmo desta corrida contra a melhor do andar, ou nulo. */
    static RunLog.Pace pace(long now) {
        DungeonRun run = Dungeon.run;
        return run.running() ? RunLog.pace(log.best(run.floor(), null), run.splits(now, PaivaPack.config().dungeonBests)) : null;
    }

    public static void register(Path saveFolder) {
        folder = saveFolder;
        Config c = PaivaPack.config();
        Profile.onChange(next -> {
            RunLog earlier = Profile.id() == null ? log : new RunLog();
            try {
                log = RunLog.load(file(next));
            } catch (IOException e) {
                LoggerFactory.getLogger("PaivaPack").warn("Não consegui ler as dungeons guardadas", e);
                log = new RunLog();
            }
            log.me(Minecraft.getInstance().getUser().getName()).merge(earlier);
            RunReplays.enter(next, log);
        });
        RunTeam.register();
        Hud.add(new Panel("runs", "Sessão de runs", "Run session", Stack.Side.RIGHT, () -> c.runPanel, RunCoach::today, () -> List.of(
                Row.of("Runs", "8  M7"), Row.of(t("Última M7", "Last M7"), "5:12"), Row.of(t("Média M7", "Average M7"), "5:31"), Row.of(t("Melhor M7", "Best M7"), "4:48", Colors.READY),
                Row.of(t("Lucro", "Profit"), "42M", Colors.READY), Row.of(t("Por hora", "Per hour"), "38M"))));
        DungeonRooms.need(() -> c.roomMemory || c.rareRooms || c.roomNotesOn);
        SkyBlock.onLeave(() -> {
            clock.clear();
            room = null;
            entered = 0;
            score = 0;
            checked = playing = counting = false;
            arrivedPet = null;
        });
        SkyBlock.onRead(() -> {
            if (SkyBlock.inDungeon()) read(c, System.currentTimeMillis());
            else if (c.sessionStory) session(System.currentTimeMillis());
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!SkyBlock.inDungeon()) return;
            String text = Texts.plain(message);
            if (overlay) secrets(text);
            else hear(c, text, System.currentTimeMillis());
        });
    }

    /** Menos atraso do que isto não se percebe. */
    public static final long NOTICED = 3000;
    private static boolean counting;

    private static Path file(String profile) { return folder.resolve(profile + "-dungeon.json"); }

    private static void save() {
        if (Profile.id() == null) return;
        try {
            log.save(file(Profile.id()));
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui guardar a dungeon", e);
        }
    }

    /** Tanto tempo fora da dungeon quer dizer que o jogador parou. */
    private static final long STOPPED = 10 * 60_000;
    /** Alguma dungeon acabou desde o último resumo. */
    private static boolean played;
    private static long tiredTold;

    /** @param now a hora; o teste adianta o relógio */
    public static void session(long now) {
        if (!played || log.runs().isEmpty() || now - log.runs().getLast().when < STOPPED) return;
        played = false;
        List<RunLog.Run> last = Session.last(log.runs()).stream().filter(r -> !r.floor.startsWith("K")).toList();
        if (last.size() < Session.ENOUGH) return;
        String story = Session.story(last);
        Offer.line(t("Sua sessão: ", "Your session: ") + story + " ", t("[Mandar na party]", "[Send to party]"), Brand.party(story));
    }

    /** Uma vez por sessão, se as últimas corridas ficaram bem mais lentas. */
    public static void tired() {
        String said = PaivaPack.config().breakHint ? Form.tired(log.runs()) : null;
        if (said == null || Session.last(log.runs()).getFirst().when <= tiredTold) return;
        tiredTold = log.last().when;
        Offer.say(said, Colors.MOON);
    }

    private static void read(Config c, long now) {
        if (entered == 0) entered = now;
        String at = Dungeon.run.inBoss() || Dungeon.run.ended() || DungeonRooms.here() == null ? null : DungeonRooms.here().name();
        if (at != null && !at.equals(room) && c.rareRooms && RARE.contains(RoomBook.name(at))) {
            Alerts.show(t("Sala rara: ", "Rare room: ") + RoomBook.name(at), Colors.MYTHIC);
        }
        room = at;
        if (Dungeon.run.running()) clock.at(at, now);
        if (Dungeon.run.running() && !counting) ScreenExtras.countLag();
        counting = Dungeon.run.running();
        if (Dungeon.run.started() || checked || now - entered < SETTLED) return;
        checked = true;
        if (c.kitCheck) check();
        if (c.outfitCheck) clothes();
    }

    private static void secrets(String bar) {
        String found = DungeonText.secrets(bar);
        if (found == null || !Dungeon.run.running()) return;
        String[] n = found.split("/");
        clock.secrets(Digits.whole(n[0]), Digits.whole(n[1]));
    }

    /** O que está na mochila agora, pelo id. */
    private static Map<String, Integer> kit() {
        Map<String, Integer> all = new LinkedHashMap<>();
        var inventory = Minecraft.getInstance().player.getInventory();
        for (int i = 0; i < 36; i++) {
            ItemStack item = inventory.getItem(i);
            String id = SkyBlockItem.id(item);
            if (!id.isEmpty() && !id.equals("SKYBLOCK_MENU")) all.merge(id, item.getCount(), Integer::sum);
        }
        return all;
    }

    /** A armadura e o pet de agora; o espaço vazio também conta. */
    private static List<String> outfit() {
        List<String> all = new ArrayList<>();
        for (EquipmentSlot slot : ARMOR) {
            String id = SkyBlockItem.id(Minecraft.getInstance().player.getItemBySlot(slot));
            all.add(id.isEmpty() ? EMPTY + slot.getName() : id);
        }
        String pet = pet();
        if (pet != null) all.add(pet);
        return all;
    }

    /** O pet de agora, ou nulo se o mod não sabe. */
    private static String pet() {
        String name = Gear.pet().isEmpty() ? null : Menus.petName(Texts.plain(Gear.pet().getHoverName()));
        return name == null || name.isEmpty() ? null : PET + name;
    }

    /** O pet da entrada também vale: há quem deixe o jogo trocar sozinho quando a corrida começa. */
    private static void wear() {
        List<String> all = new ArrayList<>(outfit());
        if (arrivedPet != null && !all.contains(arrivedPet)) all.add(arrivedPet);
        log.wore(all);
    }

    private static void clothes() {
        arrivedPet = pet();
        List<String> odd = log.strange(outfit());
        if (odd.isEmpty()) return;
        String names = String.join(", ", odd.stream().map(RunCoach::called).toList());
        Alerts.show(t("Fora do costume: ", "Not your usual: ") + names, Colors.DANGER);
        Offer.say(t("Você não usou isto nas suas últimas dungeons: ", "You did not use this in your last dungeons: ") + names, Colors.DIM);
    }

    private static String called(String piece) {
        if (piece.startsWith(PET)) return piece.substring(PET.length());
        if (!piece.startsWith(EMPTY)) return ItemDrawer.name(piece);
        return switch (piece.substring(EMPTY.length())) {
            case "head" -> t("sem capacete", "no helmet");
            case "chest" -> t("sem peitoral", "no chestplate");
            case "legs" -> t("sem calça", "no leggings");
            default -> t("sem botas", "no boots");
        };
    }

    /** Só avisa: pegar do sack é um botão que o jogador aperta. */
    private static void check() {
        Map<String, Integer> now = kit();
        Map<String, Integer> missing = log.forgotten(now);
        if (missing.isEmpty()) return;
        StringBuilder names = new StringBuilder();
        missing.forEach((id, usual) -> names.append(names.isEmpty() ? "" : ", ").append(ItemDrawer.name(id)));
        Alerts.show(t("Falta no inventário: ", "Not in your inventory: ") + names, Colors.DANGER);
        missing.forEach((id, usual) -> {
            int have = now.getOrDefault(id, 0);
            String line = ItemDrawer.name(id) + (usual > 1 ? t(": tem " + have + ", costuma levar " + usual + ". ", ": you have " + have + ", you usually bring " + usual + ". ")
                    : t(": você sempre leva e não está aqui. ", ": you always bring it and it is not here. "));
            if (IN_SACKS.contains(id)) Offer.line(line, t("[Pegar do sack]", "[Get from sack]"), "gfs " + id + " " + (usual - have));
            else Offer.say(line.strip(), Colors.DIM);
        });
    }

    private static void hear(Config c, String text, long now) {
        DungeonRun run = Dungeon.run;
        if (run.running() && !playing) {
            playing = true;
            score = 0;
            falls.clear();
            clock.clear();
            log.kit(kit());
            wear();
        }
        double xp = DungeonText.xp(text);
        if (xp > 0 && run.ended() && log.last() != null && log.last().xp == 0) {
            log.last().xp = xp;
            if (Notes.book().has(XP)) Notes.book().add(XP, Math.round(xp));
            save();
        }
        int mine = DungeonText.found(text);
        if (mine >= 0 && run.ended() && log.last() != null) {
            RunTeam.mine(log.last(), mine);
            save();
        }
        if (!playing) return;
        RunLog.Fall fall = DungeonText.fall(text, Minecraft.getInstance().getUser().getName(), run.time(now));
        if (fall != null) falls.add(fall);
        score = Math.max(score, DungeonText.score(text));
        if (!run.ended()) return;
        playing = false;
        finish(c, run, now);
    }

    private static void finish(Config c, DungeonRun run, long now) {
        clock.at(null, now);
        RunLog.Run r = new RunLog.Run();
        r.floor = run.floor();
        r.when = now;
        r.time = run.time(now);
        r.lost = !run.won();
        r.score = score > 0 ? score : run.score();
        r.skill = run.points().skill();
        r.explore = run.points().explore();
        r.speed = run.points().speed();
        r.bonus = run.points().bonus();
        r.deaths = run.deaths();
        r.crypts = run.crypts();
        if (c.lagLost) r.lag = ScreenExtras.lag();
        if (c.hitches) r.froze = com.exemplo.paivapack.performance.HitchWatch.lost(now - r.time);
        r.secrets = run.secrets();
        for (DungeonRun.Split s : run.splits(now, c.dungeonBests)) if (s.took() >= 0) r.parts.put(s.key(), s.took());
        r.falls.addAll(falls);
        if (c.roomMemory) {
            r.rooms.addAll(clock.visits());
            remember(r);
        }
        RunLog.Run best = log.best(r.floor, r);
        log.add(r);
        RunReplays.save(r, DungeonMap.take());
        RunTeam.finish(r, RunCoach::save);
        Highlights.run(r, best);
        Teammates.finished(r);
        played = true;
        save();
        tired();
        if (c.runReport) Offer.line(story(r, best) + " ", t("[Raio-X]", "[Report]"), "corrida");
    }

    // ---- Kuudra, baús e o arquivo

    /** Um Kuudra que acabou agora. */
    static void kuudra(RunLog.Run r) {
        RunLog.Run best = log.best(r.floor, r);
        log.add(r);
        Highlights.run(r, best);
        save();
        if (PaivaPack.config().runReport) Offer.line(story(r, best) + " ", t("[Raio-X]", "[Report]"), "corrida");
    }

    /** O jogador abriu um baú. @param chosen a corrida escolhida no Croesus; nulo se ele acabou de sair dela */
    /** @param keep se o histórico das corridas guarda os baús @param then recebe o baú e a corrida dele, ou nulo se o mod não a viu */
    public static void loot(boolean keep, java.util.function.BiConsumer<RunLog.Loot, RunLog.Run> then, CroesusRun chosen, String floor, DungeonChest.Chest chest, double feather) {
        long now = System.currentTimeMillis();
        RunLog.Loot loot = new RunLog.Loot();
        loot.chest = chest.name();
        loot.floor = floor;
        loot.when = now;
        loot.cost = chest.cost() + feather;
        loot.value = chest.value();
        for (DungeonChest.Item i : chest.sorted()) loot.items.add(new RunLog.Thing(i.name(), i.key(), i.worth()));
        RunLog.Run last = log.last();
        RunLog.Run mine = chosen != null ? chosen.find(log.runs()) : last != null && last.floor.equals(floor) && now - last.when < JUST ? last : null;
        then.accept(loot, mine);
        if (!keep) return;
        log.loot(mine, loot);
        save();
    }

    /** Os baús ainda são da última corrida. */
    private static final long JUST = 10 * 60_000;
    /** Onde os runs de hoje interessam: na espera entre uma corrida e outra. */
    private static final Set<String> LOBBIES = Set.of("Dungeon Hub", "Crimson Isle");

    private static List<Row> today() {
        boolean over = SkyBlock.inDungeon() && Dungeon.run.ended();
        if (log.last() == null || !over && !LOBBIES.contains(SkyBlock.area())) return List.of();
        long now = System.currentTimeMillis();
        List<RunLog.Run> session = Session.last(log.runs());
        RunLog.Run last = session.getLast();
        if (now - last.when > Session.PAUSE) return List.of();
        List<RunLog.Run> same = session.stream().filter(r -> r.floor.equals(last.floor)).toList();
        double profit = session.stream().mapToDouble(RunLog.Run::profit).sum();
        long spent = Math.max(last.time, last.when - session.getFirst().when + session.getFirst().time);
        List<Row> rows = new ArrayList<>();
        rows.add(Row.of("Runs", session.size() + "  " + (same.size() == session.size() ? last.floor : "")));
        rows.add(Row.of(t("Última ", "Last ") + last.floor, SkyTime.clock(last.time)));
        rows.add(Row.of(t("Média ", "Average ") + last.floor, SkyTime.clock((long) same.stream().mapToLong(r -> r.time).average().orElse(0))));
        long record = log.record(last.floor);
        if (record > 0) rows.add(Row.of(t("Melhor ", "Best ") + last.floor, SkyTime.clock(record), Colors.READY));
        if (profit != 0) {
            rows.add(Row.of(t("Lucro", "Profit"), Prices.format(profit), profit > 0 ? Colors.READY : Colors.DANGER));
            rows.add(Row.of(t("Por hora", "Per hour"), Prices.format(profit * 3_600_000 / spent)));
        }
        return rows;
    }

    /** O histórico em planilha, na pasta do jogo. @return o arquivo, ou nulo se não deu */
    public static Path export() {
        Path file = Minecraft.getInstance().gameDirectory.toPath().resolve("paivasky").resolve("runs-" + java.time.LocalDate.now() + ".csv");
        try {
            java.nio.file.Files.createDirectories(file.getParent());
            java.nio.file.Files.writeString(file, RunFile.sheet(log.runs(), java.time.ZoneId.systemDefault()));
            return file;
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui escrever a planilha", e);
            return null;
        }
    }

    private static Path tracker() { return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("drt").resolve("drt.json"); }

    /** O Dungeon Run Tracker deixou um histórico neste computador. */
    public static boolean hasTracker() { return java.nio.file.Files.isRegularFile(tracker()); }

    /** @return quantas corridas vieram, ou -1 se o arquivo não pôde ser lido */
    public static int bring() {
        try {
            int came = log.bring(RunFile.tracker(java.nio.file.Files.readString(tracker())));
            save();
            return came;
        } catch (IOException | RuntimeException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui ler o histórico do Dungeon Run Tracker", e);
            return -1;
        }
    }

    private static void remember(RunLog.Run r) {
        RoomBook book = book();
        for (RunLog.Visit v : r.rooms) {
            book.visit(v);
            List<DungeonData.Secret> left = DungeonRoute.left(v.room());
            // Se a conta não fecha, outro jogador pegou algum, e não dá para saber qual ficou para trás
            if (v.total() > v.found() && left.size() == v.total() - v.found()) left.forEach(s -> book.missed(v.room(), place(s)));
        }
    }

    public static String place(DungeonData.Secret s) { return s.x() + "," + s.y() + "," + s.z(); }

    /** Uma frase sobre a corrida: como ela foi perto da melhor, e onde foi embora o tempo. */
    static String story(RunLog.Run r, RunLog.Run best) {
        return time(r, best) + (r.lag < NOTICED ? "" : t(" O servidor atrasou ", " The server lagged for ") + SkyTime.clock(r.lag) + ".")
                + (r.froze < NOTICED ? "" : t(" O seu PC travou por ", " Your PC froze for ") + SkyTime.clock(r.froze) + t(": veja /travadas.", ": see /lagreport."));
    }

    private static String time(RunLog.Run r, RunLog.Run best) {
        String start = r.floor + t(" em ", " in ") + SkyTime.clock(r.time);
        if (best == null) return start + ".";
        long late = r.time - best.time;
        if (late <= 0) return start + t(", seu recorde por ", ", your record by ") + SkyTime.clock(-late) + ".";
        RunLog.Lap worst = RunLog.laps(r, best).stream().max(Comparator.comparingLong(RunLog.Lap::lost)).orElse(null);
        String slow = worst == null || worst.lost() < 1000 ? "" : t(". Onde mais perdeu: ", ". Most time lost: ") + DungeonRun.partName(r.floor, worst.key()) + ", " + SkyTime.clock(worst.lost());
        return start + ", " + SkyTime.clock(late) + t(" acima da melhor", " over your best") + slow + ".";
    }
}
