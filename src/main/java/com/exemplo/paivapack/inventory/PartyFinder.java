package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Party;
import com.exemplo.paivapack.core.PartyCard;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.mixin.ContainerScreenAccessor;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.player.PlayerSource;
import com.exemplo.paivapack.world.Texts;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * No menu do Party Finder: quem está no grupo embaixo do mouse, com o que importa de cada um. A busca só começa quando o mouse para em
 * um grupo, e o que veio fica guardado uns minutos, só na memória.
 */
final class PartyFinder {
    static final String TITLE = "Party Finder";
    /** De quantos em quantos ticks o painel é refeito: aqui ele segue o mouse. */
    static final int EVERY = 4;
    /** Quantas vezes seguidas o mouse tem de estar no mesmo grupo para a busca começar. */
    private static final int DWELL = 4;
    private static final int KEPT = 60;
    private static final long FRESH = 5 * 60_000;

    private record Fact(PartyCard.Brief brief, long at) { }

    private static final Map<String, Fact> facts = new LinkedHashMap<>();
    /** As buscas em andamento; o perfil inteiro é solto assim que o resumo sai dele. */
    private static final Map<String, PlayerSource.Lookup> loading = new LinkedHashMap<>();

    private PartyFinder() { }

    static Supplier<Board> board(ContainerScreen chest) {
        String[] title = {null};
        List<String> lore = new ArrayList<>();
        int[] still = {0};
        return () -> {
            Slot over = ((ContainerScreenAccessor) chest).paivapack$hovered();
            if (over != null && over.hasItem() && over.getItem().is(Items.PLAYER_HEAD)) {
                List<String> now = SkyBlockItem.lore(over.getItem());
                if (Party.read(now).members() > 0) {
                    still[0] = now.equals(lore) ? still[0] + 1 : 0;
                    if (still[0] == 0) {
                        lore.clear();
                        lore.addAll(now);
                        title[0] = Texts.plain(over.getItem().getHoverName()).strip();
                    }
                }
            }
            if (title[0] == null) return new Board(TITLE, t("Pare o mouse em um grupo", "Hover a party"), null, List.of());
            Party party = Party.read(lore);
            if (still[0] >= DWELL) for (Party.Person p : party.people()) ask(p.name());
            gather();
            String note = (party.floor().isEmpty() ? "" : party.floor() + "  ") + (party.missing().isEmpty() ? t("todas as classes", "all classes") : t("falta ", "missing ") + String.join(", ", party.missing()));
            return new Board(title[0], note, null, party.people().stream().map(p -> line(p, party.floor())).toList());
        };
    }

    private static void ask(String name) {
        Fact known = facts.get(name);
        if (known != null && System.currentTimeMillis() - known.at < FRESH || loading.containsKey(name) || !PlayerSource.linked()) return;
        loading.put(name, PlayerSource.find(name));
    }

    private static void gather() {
        loading.entrySet().removeIf(e -> {
            PlayerSource.State state = e.getValue().state();
            if (state == PlayerSource.State.LOADING) return false;
            facts.remove(e.getKey());
            facts.put(e.getKey(), new Fact(state == PlayerSource.State.READY ? PartyCard.brief(e.getValue().member()) : null, System.currentTimeMillis()));
            if (facts.size() > KEPT) facts.remove(facts.keySet().iterator().next());
            return true;
        });
    }

    private static Board.Line line(Party.Person p, String floor) {
        Fact f = facts.get(p.name());
        String sub = p.role() + " " + p.level();
        String value = "";
        List<Row> more = List.of();
        if (f == null) value = loading.containsKey(p.name()) ? "…" : "";
        else if (f.brief == null) sub += t("  sem resposta", "  no answer");
        else {
            value = "Cata " + f.brief.cata();
            String record = f.brief.records().getOrDefault(floor, "");
            sub += record.isEmpty() ? floor.isEmpty() ? "" : "  " + t("sem ", "no ") + floor : "  " + record;
            if (!f.brief.average().isEmpty()) sub += "  " + f.brief.average() + t(" secrets/run", " secrets/run");
            more = f.brief.rows().stream().map(r -> Row.of(r[0], r[1], r[1].equals(t("sim", "yes")) ? Colors.READY : r[1].equals(t("não", "no")) ? Colors.DIM : Colors.WHITE)).toList();
        }
        return new Board.Line(new ItemStack(icon(p.role())), p.name(), MenuHelp.color(p.role()), sub, value, Colors.WHITE, more, "pv " + p.name());
    }

    private static Item icon(String role) {
        return switch (role) {
            case "Mage" -> Items.BLAZE_ROD;
            case "Archer" -> Items.BOW;
            case "Healer" -> Items.GOLDEN_APPLE;
            case "Tank" -> Items.SHIELD;
            default -> Items.IRON_SWORD;
        };
    }
}
