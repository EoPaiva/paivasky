package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.KillCredit;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.SmallText;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.level.block.Blocks;

/** Zealots e Protector. */
final class EndIsland {
    private record Head(int x, int z, String pt, String en) { }

    private static final List<Head> HEADS = List.of(new Head(-649, -219, "esquerda", "left"), new Head(-644, -269, "frente", "front"),
            new Head(-689, -273, "centro", "center"), new Head(-727, -284, "fundo", "back"),
            new Head(-639, -328, "direita, na frente", "right front"), new Head(-678, -332, "direita, no fundo", "right back"));
    private static final int EYE = 0xF5B3EC;

    /** A partir daqui, matar mais não aumenta a sua parte no Protector. */
    private static final int SHARE = 100;
    private static final long ARRIVING = 12_000;

    private static final KillCredit credit = new KillCredit();
    /** Os que já se sabe que são zealots, pelo número da entidade. */
    private static final Set<Integer> known = new HashSet<>();
    private static final Set<Integer> dead = new HashSet<>();
    private static final List<Entity> special = new ArrayList<>();
    private static int session;
    private static int dragons;
    /** De 0 a 5, ou -1 enquanto não dá para saber. */
    private static int stage = -1;
    private static int told = -1;
    private static long arrivedAt;
    /** Os zealots para o próximo Protector deste lobby. */
    private static int share;
    private static Head head;
    private static boolean unsaved;

    private EndIsland() { }

    static boolean here() { return SkyBlock.active() && SkyBlock.area().equals("The End"); }

    static int zealots() { return session; }

    static void register() {
        Config c = PaivaPack.config();
        Hud.add(new Panel("end", "The End", "The End", Stack.Side.LEFT, () -> c.endPanel || c.zealotCount, EndIsland::rows, () -> List.of(
                Row.of("Zealots", "312"), Row.of(t("Desde o último olho", "Since last eye"), "148"), Row.of(t("Sua parte no Protector", "Your Protector share"), "42/100"), Row.of("Protector", t("fase 3 de 5", "phase 3 of 5")))));
        EnderNodes.register(c);
        SkyBlock.onLeave(() -> {
            credit.leave();
            known.clear();
            dead.clear();
            share = 0;
            told = -1;
            arrivedAt = 0;
            special.clear();
            stage = -1;
            head = null;
            if (unsaved) c.save();
            unsaved = false;
        });
        AttackEntityCallback.EVENT.register((player, level, hand, target, at) -> {
            if (c.zealotCount && target instanceof EnderMan e && here() && zealot(e)) credit.touched(e.getId(), System.currentTimeMillis());
            return InteractionResult.PASS;
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!here()) return;
            if (!overlay) chat(c, Texts.plain(message).strip());
            else if (c.zealotCount) credit.bar(Texts.plain(message), System.currentTimeMillis());
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (c.zealotCount && mc.gui.screen() == null && (mc.options.keyAttack.isDown() || mc.options.keyUse.isDown()) && here()) credit.used(System.currentTimeMillis());
        });
        SkyBlock.onRead(() -> {
            if (here() && (c.endPanel || c.protectorPhase)) phase(c);
        });
        Entities.watch(() -> (c.endPanel || c.zealotCount) && here(), special::clear, e -> {
            if (!(e instanceof EnderMan m)) return;
            if (c.endPanel && m.getCarriedBlock() != null && m.getCarriedBlock().is(Blocks.END_PORTAL_FRAME) && Entities.visible(m)) special.add(m);
            if (!c.zealotCount || dead.contains(m.getId()) || !zealot(m) || !m.isDeadOrDying()) return;
            dead.add(m.getId());
            credit.died(m.getId(), m.distanceTo(Minecraft.getInstance().player), System.currentTimeMillis());
        }, () -> {
            int kills = c.zealotCount ? credit.take(System.currentTimeMillis()) : 0;
            if (kills == 0) return;
            session += kills;
            share += kills;
            c.zealots[0] += kills;
            c.zealots[1] += kills;
            unsaved = true;
        });
        WorldDrawing.add(camera -> {
            if (!here()) return;
            if (c.endPanel) {
                for (Entity e : special) if (e.isAlive()) Draw.visible(Kind.END, Entities.box(e).inflate(0.05), EYE);
                if (head != null && stage == 5) Draw.place(Kind.END, new BlockPos(head.x, 5, head.z), Colors.DANGER, "Protector");
            }
        });
    }

    /** O nome fica em um suporte em cima dele, que some na morte: por isso quem já foi reconhecido continua sendo. */
    private static boolean zealot(EnderMan e) {
        if (known.contains(e.getId())) return true;
        boolean named = !e.level().getEntitiesOfClass(ArmorStand.class, e.getBoundingBox().inflate(1),
                s -> s.hasCustomName() && Texts.plain(s.getCustomName()).contains("Zealot")).isEmpty();
        if (named) known.add(e.getId());
        return named;
    }

    private static void chat(Config c, String text) {
        if (text.equals("A special Zealot has spawned nearby!")) {
            c.zealots[1] = 0;
            c.zealots[2]++;
            c.save();
            if (c.endPanel) Alerts.show(t("Zealot especial", "Special Zealot"), EYE);
        } else if (text.equals("You feel a tremor from beneath the earth!")) {
            stage = Math.min(5, Math.max(0, stage) + 1);
            heads();
            tell(c);
        } else if (text.equals("The ground begins to shake as an End Stone Protector rises from below!")) {
            heads();
            stage = told = 5;
            if (c.endPanel) Alerts.show(t("Protector nascendo", "Protector rising") + (head == null ? "" : ": " + t(head.pt, head.en)), Colors.DANGER);
        } else if (text.matches("BEWARE - An (?:Endstone|End Stone) Protector has risen!")) {
            stage = told = 0;
            head = null;
            share = 0;
        } else if (c.protectorSummary && SmallText.damage(text) != null) {
            SmallText.Damage damage = SmallText.damage(text);
            Offer.say("Protector: " + SkyTime.number(damage.amount()) + t(" de dano, posição ", " damage, position ") + damage.position(), Colors.MOON);
        } else if (c.protectorSummary && SmallText.zealots(text) >= 0) {
            Offer.say(t("Zealots que você matou: ", "Zealots you killed: ") + SmallText.zealots(text) + "/100", Colors.MOON);
        } else if (text.endsWith("DRAGON DOWN!")) {
            dragons++;
        }
    }

    /** O tab diz a fase no lobby inteiro; a cabeça de pedra, só quando o ninho já carregou. */
    private static void phase(Config c) {
        long now = System.currentTimeMillis();
        if (arrivedAt == 0) arrivedAt = now;
        heads();
        String said = SkyBlock.tab().value("Protector");
        int tab = SmallText.protector(said);
        if (tab >= 0) stage = tab;
        if (stage >= 0) tell(c);
        else if (told < 0 && now - arrivedAt > ARRIVING) {
            told = 0; // só um aviso por lobby
            if (!c.protectorPhase) return;
            if (said != null) Alerts.show("Protector: " + said, Colors.WHITE);
            else Offer.line(t("Para ver a fase do Protector ao entrar, ligue o Protector na lista do Tab. ", "To see the Protector phase when you join, turn on Protector in the Tab list. "),
                    t("[Abrir]", "[Open]"), "widget");
        }
    }

    /** Uma vez ao entrar no lobby e outra a cada mudança. */
    private static void tell(Config c) {
        if (stage == told) return;
        told = stage;
        if (c.protectorPhase) Alerts.show("Protector: " + phase() + (head == null ? "" : ", " + t(head.pt, head.en)), stage >= 4 ? Colors.DANGER : Colors.WHITE);
    }

    private static String phase() { return t("fase ", "phase ") + stage + t(" de 5", " of 5"); }

    /** A cabeça do Protector sobe um bloco por fase. */
    private static void heads() {
        var level = Minecraft.getInstance().level;
        for (Head h : HEADS) {
            if (!level.getChunkSource().hasChunk(h.x >> 4, h.z >> 4)) continue;
            for (int i = 0; i < 5; i++) {
                var block = level.getBlockState(new BlockPos(h.x, 5 + i, h.z));
                if (!block.is(Blocks.PLAYER_HEAD) && !block.is(Blocks.PLAYER_WALL_HEAD)) continue;
                head = h;
                stage = Math.max(stage, i + 1);
                return;
            }
        }
    }

    private static List<Row> rows() {
        Config c = PaivaPack.config();
        if (!here()) return List.of();
        List<Row> rows = new ArrayList<>();
        if (c.zealotCount) {
            rows.add(Row.of("Zealots", "" + session));
            rows.add(Row.of(t("Sua parte no Protector", "Your Protector share"), Math.min(share, SHARE) + "/" + SHARE, share >= SHARE ? Colors.READY : Colors.WHITE));
            if (c.zealots[1] > 0) rows.add(Row.of(t("Desde o último olho", "Since last eye"), "" + c.zealots[1]));
            if (c.zealots[2] > 0) rows.add(Row.of(t("Média por olho", "Average per eye"), "" + (c.zealots[0] - c.zealots[1]) / c.zealots[2]));
        }
        if (!c.endPanel) return rows;
        if (dragons > 0) rows.add(Row.of(t("Dragões", "Dragons"), "" + dragons));
        String soulflow = SkyBlock.tab().value("Soulflow");
        if (soulflow != null) rows.add(Row.of("Soulflow", soulflow));
        if (stage >= 0) rows.add(Row.of("Protector", phase() + (head == null ? "" : ", " + t(head.pt, head.en)), stage >= 4 ? Colors.DANGER : Colors.WHITE));
        return rows;
    }
}
