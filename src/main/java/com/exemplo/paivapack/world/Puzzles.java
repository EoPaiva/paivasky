package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.hud.Countdown;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.PuzzleBook;
import com.exemplo.paivapack.core.Quiz;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Solver;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.DungeonRooms.Room;
import java.util.IdentityHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.phys.Vec3;

/** Mostra a resposta do enigma da sala em que o jogador está. Uma vez resolvido, some. */
public final class Puzzles {
    private static final int EVERY = 4;
    /** Valor nulo: a sala não tem enigma. */
    private static final Map<Room, Puzzle> known = new IdentityHashMap<>();
    /** As perguntas chegam no chat antes de o jogador entrar na sala, ou antes de ela ser reconhecida: escuta na dungeon inteira. */
    static final Quiz quiz = new Quiz();
    /** O que os três dos baús já disseram nesta dungeon. */
    static final java.util.Set<String> weirdos = new java.util.LinkedHashSet<>();
    private static Puzzle here;
    private static Solver solver;
    private static int ticks;

    private Puzzles() { }

    private static boolean on() { return Solver.anyPuzzle(PaivaPack.config()); }

    /** Verdadeiro se há um enigma sendo resolvido nesta sala. */
    public static boolean solving() { return here != null; }

    /** A resposta que o enigma da sala mostra agora, para os testes. */
    public static String answer() { return here == null ? "" : here.answer(); }

    /** O servidor moveu o jogador, que já está no lugar novo. @param from onde ele estava */
    public static void moved(Vec3 from) {
        var player = Minecraft.getInstance().player;
        if (here != null && player != null) Puzzle.moved(here, from, player.position(), player.getYRot());
    }

    public static void register() {
        DungeonRooms.need(Puzzles::on);
        SkyBlock.onLeave(() -> {
            known.clear();
            quiz.clear();
            weirdos.clear();
            here = null;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!Solvers.on(Solver.QUIZ)) quiz.clear();
            if (!Solvers.on(Solver.WEIRDOS)) weirdos.clear();
            Room room = on() ? DungeonRooms.here() : null;
            solver = room == null ? null : Solver.room(room.name());
            if (solver == null || mc.player == null) {
                here = null;
                return;
            }
            if (!Solvers.on(solver)) { // nem calcula, e esquece o que já sabia: religado, começa do zero
                known.remove(room);
                here = null;
                return;
            }
            char state = PuzzleBook.state(room.name(), SkyBlock.tab().lines());
            if (state == '✖') { // se voltar a valer, começa do zero, com o prêmio em outro baú
                known.remove(room);
                weirdos.clear();
            }
            if (state == '✔' || state == '✖') {
                here = null;
                return;
            }
            if (!known.containsKey(room)) known.put(room, Puzzle.of(room));
            here = known.get(room);
            if (here == null) return;
            here.tick();
            if (++ticks % EVERY == 0) here.look(mc);
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (!level.isClientSide() || here == null) return InteractionResult.PASS;
            if (PaivaPack.config().wrongPuzzle && !player.isShiftKeyDown() && here.wrong(hit.getBlockPos())) return Devices.stop();
            here.clicked(here.room.inside(hit.getBlockPos()));
            return InteractionResult.PASS; // só olha; o clique segue igual
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !on()) return;
            if (SkyBlock.inDungeon()) for (String line : Texts.plain(message).split("\n")) ask(line);
            if (here == null) return;
            // "PUZZLE SOLVED!" vale para a sala de qualquer pessoa do grupo: quem diz se é esta é a lista do Tab
            for (String line : Texts.plain(message).split("\n")) here.message(line);
        });
        // Quem erra um blaze perde o enigma do grupo: o tiro que ia no errado não sai
        UseItemCallback.EVENT.register((player, level, hand) ->
                level.isClientSide() && player.getItemInHand(hand).getItem() instanceof BowItem && wrongShot(player) ? Devices.stop() : InteractionResult.PASS);
        ClientPreAttackCallback.EVENT.register((mc, player, clicks) -> {
            if (!wrongShot(player)) return false;
            Devices.stop();
            return true;
        });
        Countdown.source(() -> {
            Countdown.Beat beat = here != null ? here.beat() : null;
            return beat == null ? null : new Countdown.Beat(beat.label(), beat.value(), Solvers.tint(Solvers.look(solver), beat.color()), beat.part());
        });
        WorldDrawing.add(camera -> { if (here != null) Solvers.draw(solver, here::draw); });
    }

    private static boolean wrongShot(Player player) {
        return here != null && PaivaPack.config().wrongPuzzle && !player.isShiftKeyDown() && here.wrongShot(player);
    }

    /** A resposta também fica no chat: vale para quem ainda está no corredor. */
    private static void ask(String line) {
        if (Solvers.on(Solver.WEIRDOS) && (Quiz.rewardOwner(line) != null || Quiz.emptyOwner(line) != null)) weirdos.add(line);
        if (!Solvers.on(Solver.QUIZ)) return;
        boolean before = quiz.complete();
        quiz.message(line, SkyTime.year(System.currentTimeMillis()));
        if (before || !quiz.complete()) return; // no meio das opções ela separaria uma da outra
        if (!Solvers.look(Solver.QUIZ).notices) return;
        if (!quiz.lost()) Offer.say("Quiz: " + letter(quiz.choice()) + ", " + quiz.answer(), Colors.READY);
        else Offer.say(t("Quiz: esta resposta eu não conheço. Confira antes de clicar.", "Quiz: I do not know this one. Check before clicking."), Colors.DANGER);
    }

    /** De 'ⓐ' para "A". */
    static String letter(char choice) { return String.valueOf((char) ('A' + choice - 'ⓐ')); }
}
