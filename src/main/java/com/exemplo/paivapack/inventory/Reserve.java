package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Goal;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.PurseFloor;
import com.exemplo.paivapack.core.SmallText;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.inventory.SlotMarks.Mark;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** As moedas que o jogador não quer gastar. Só avisa: quem decide é ele. */
public final class Reserve {
    private static final PurseFloor floor = new PurseFloor();
    private static String warned = "";

    private Reserve() { }

    public static void register() {
        Config c = PaivaPack.config();
        SkyBlock.onRead(() -> {
            double now = SmallText.purse(SkyBlock.board());
            if (now <= 0) return; // ao entrar o placar mostra zero por um instante
            if (floor.purse(now, c.coinReserve ? c.reserve : 0, System.currentTimeMillis())) {
                Alerts.show(t("Passou da sua reserva: ", "Below your reserve: ") + Prices.format(now) + t(" de ", " of ") + Prices.format(c.reserve), Colors.DANGER);
            }
        });
        SkyBlock.onLeave(floor::leave);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay && c.coinReserve && Goal.bank(Texts.plain(message)) >= 0) floor.bank(System.currentTimeMillis());
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (String name : new String[] {"reserva", "reserve"}) {
                dispatcher.register(ClientCommands.literal(name).requires(s -> c.coinReserve).executes(s -> {
                    Offer.say(c.reserve > 0 ? story(c) : t("Sem reserva. Exemplo: /reserva 50m", "No reserve set. Example: /reserve 50m"), Colors.WHITE);
                    return 1;
                }).then(ClientCommands.argument("quanto", StringArgumentType.greedyString()).executes(s -> {
                    String text = StringArgumentType.getString(s, "quanto").strip();
                    boolean chests = text.toLowerCase(java.util.Locale.ROOT).startsWith("croesus ");
                    double coins = Goal.reserve(chests ? text.substring(8) : text);
                    if (coins < 0) {
                        Offer.say(t("Escreva quanto guardar. Exemplo: /reserva 50m. Zero desliga.", "Write how much to keep. Example: /reserve 50m. Zero turns it off."), Colors.DANGER);
                        return 0;
                    }
                    if (chests) {
                        c.croesusCap = coins;
                        c.save();
                        Offer.say(coins > 0 ? t("O plano do Croesus gasta até ", "The Croesus plan spends up to ") + Prices.format(coins) + "." : t("Plano do Croesus sem limite próprio.", "The Croesus plan has no limit of its own."), Colors.READY);
                        return 1;
                    }
                    c.reserve = coins;
                    c.save();
                    Offer.say(coins > 0 ? story(c) : t("Reserva desligada.", "Reserve turned off."), Colors.READY);
                    return 1;
                })));
            }
        });
    }

    private static String story(Config c) {
        double purse = SmallText.purse(SkyBlock.board());
        String kept = t("Reserva: ", "Reserve: ") + Prices.format(c.reserve) + ".";
        return purse <= 0 ? kept : kept + t(" Livre para gastar: ", " Free to spend: ") + Prices.format(Math.max(0, purse - c.reserve)) + ".";
    }

    /** O botão de comprar fica vermelho quando o que sobra é menos do que a reserva. */
    static List<Mark> look(List<Slot> slots) {
        double purse = SmallText.purse(SkyBlock.board());
        double keep = PaivaPack.config().reserve;
        for (Slot s : slots) {
            if (s.container instanceof Inventory || !s.hasItem() || SkyBlockItem.isReal(s.getItem())) continue;
            List<String> text = new ArrayList<>(SkyBlockItem.lore(s.getItem()));
            text.add(Texts.plain(s.getItem().getHoverName()));
            double price = SmallText.price(text);
            if (price <= 0 || !Goal.breaks(purse, price, keep)) continue;
            String told = purse + " " + price;
            if (purse >= price) floor.warned(System.currentTimeMillis());
            if (!told.equals(warned) && purse >= price) {
                Alerts.show(t("Sobram só ", "Leaves only ") + Prices.format(purse - price) + t(", sua reserva é ", ", your reserve is ") + Prices.format(keep), Colors.DANGER);
            }
            warned = told;
            return List.of(Mark.of(s.index, Colors.DANGER, 1));
        }
        return List.of();
    }
}
