package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Menus;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.core.TabInfo;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.SkyBlock;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/** O pet em uso, com o desenho dele antes do nome. O Tab traz só o texto: o desenho é o que já foi visto no menu de pets ou o da lista do mod. */
public final class PetPanel extends Panel {
    private static final float ICON = 38;
    private static final float APART = 10;
    private static final Map<String, String> TEXTURES = new HashMap<>();
    private String shown = "";
    private ItemStack icon = ItemStack.EMPTY;

    static {
        try (var in = new BufferedReader(new InputStreamReader(PetPanel.class.getResourceAsStream("/assets/paivapack/dados/pets.txt"), StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null; ) {
                int cut = line.indexOf('\t');
                if (cut > 0) TEXTURES.put(line.substring(0, cut), line.substring(cut + 1));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public PetPanel() {
        super("pet", "Pet", "Pet", Stack.Side.CORNER, () -> PaivaPack.config().petPanel, () -> rows(SkyBlock.tab()),
                () -> List.of(Row.text("[Lvl 87] Mole"), Row.bar("12,345/100k XP", "12.3%", Colors.WHITE, 0.123)));
    }

    private static List<Row> rows(TabInfo tab) {
        List<Row> rows = new ArrayList<>();
        for (String line : tab.section("Pet").stream().limit(2).toList()) {
            int at = line.lastIndexOf(" (");
            boolean share = line.endsWith("%)") && at > 0;
            if (!share) rows.add(Row.text(line));
            else rows.add(Row.bar(line.substring(0, at), line.substring(at + 2, line.length() - 1), Colors.WHITE, part(line.substring(at + 2, line.length() - 2))));
        }
        return rows;
    }

    private static double part(String percent) {
        try {
            return Double.parseDouble(percent.replace(",", "")) / 100;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Para os testes. */
    public static boolean knows(String pet) { return !find(pet).isEmpty(); }

    public static ItemStack find(String pet) {
        ItemStack seen = Gear.pet(pet);
        if (!seen.isEmpty()) return seen;
        String texture = TEXTURES.get(pet);
        return texture == null ? ItemStack.EMPTY : Icons.head(texture);
    }

    /** O desenho pode chegar depois do nome, quando o menu de pets é aberto. */
    @Override
    protected boolean moved() {
        String pet = rows().isEmpty() ? null : Menus.petName(rows().getFirst().label());
        if (pet == null) pet = "";
        if (pet.equals(shown) && (!icon.isEmpty() || Gear.pet(pet).isEmpty())) return false;
        boolean before = icon.isEmpty();
        shown = pet;
        icon = pet.isEmpty() ? ItemStack.EMPTY : find(pet);
        if (before != icon.isEmpty()) remeasure();
        return true;
    }

    @Override
    protected float indent() { return icon.isEmpty() ? 0 : ICON + APART; }

    @Override
    protected void over(GuiGraphicsExtractor g) {
        if (icon.isEmpty()) return;
        float gui = Minecraft.getInstance().getWindow().getGuiScale();
        float size = ICON * drawnUnit();
        g.pose().pushMatrix();
        g.pose().translate((textLeft() - (ICON + APART) * drawnUnit()) / gui, (middle() - size / 2) / gui);
        g.pose().scale(size / 16 / gui);
        g.item(icon, 0, 0);
        g.pose().popMatrix();
    }
}
