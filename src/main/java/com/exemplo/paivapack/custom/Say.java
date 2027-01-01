package com.exemplo.paivapack.custom;

import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.inventory.Gear;
import com.exemplo.paivapack.inventory.ItemNames;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** O que as telas de personalizar pedem ao resto do mod: textos nos dois idiomas, imagens e o que a pessoa está usando. */
final class Say {
    private static final String[] COLORS = {"Preto", "Azul escuro", "Verde escuro", "Ciano escuro", "Vermelho escuro", "Roxo", "Dourado", "Cinza", "Cinza escuro", "Azul", "Verde", "Ciano",
            "Vermelho", "Rosa", "Amarelo", "Branco"};
    /** Como o pacote do Hypixel pinta as cores do jogo. */
    private static final int[][] SKYBLOCK = {{0xAA0000, 0xD13228}, {0xFFAA00, 0xFF9000}, {0x0000AA, 0x353FCE}, {0x5555FF, 0x459BFF}, {0xAA00AA, 0xA335EE}, {0xAAAAAA, 0xA8BFD2},
            {0x555555, 0x707592}, {0xFFFF55, 0xFFDE2F}};

    private Say() { }

    static MutableComponent t(String pt, String en, Object... args) {
        MutableComponent out = Component.empty();
        String[] parts = Words.t(pt, en).split("%s", -1);
        if (args.length == 0 || parts.length == 1) return Component.literal(Words.t(pt, en));
        for (int i = 0; i < parts.length; i++) {
            out.append(parts[i]);
            if (i < parts.length - 1) out.append(args[i] instanceof Component c ? c : Component.literal(String.valueOf(args[i])));
        }
        return out;
    }

    static Identifier id(String path) { return Identifier.fromNamespaceAndPath("paivapack", path); }

    static String number(double value) {
        NumberFormat two = NumberFormat.getInstance(Words.t("pt", "en").equals("pt") ? Locale.of("pt", "BR") : Locale.US);
        two.setMaximumFractionDigits(2);
        return two.format(value);
    }

    static Component format(ChatFormatting f) {
        String en = f.name().toLowerCase(Locale.ROOT).replace('_', ' ');
        en = Character.toUpperCase(en.charAt(0)) + en.substring(1);
        return t(switch (f) {
            case BOLD -> "Negrito";
            case ITALIC -> "Itálico";
            case UNDERLINE -> "Sublinhado";
            case STRIKETHROUGH -> "Riscado";
            case OBFUSCATED -> "Embaralhado";
            default -> f.ordinal() < COLORS.length ? COLORS[f.ordinal()] : en;
        }, en);
    }

    static int skyblock(int color) {
        for (int[] pair : SKYBLOCK) if (pair[0] == color) return pair[1];
        return color;
    }

    static HolderLookup.Provider registries() { return Minecraft.getInstance().getConnection().registryAccess(); }

    /** Colar, capa, cinto e luva, como vistos no menu de equipamento. */
    static List<ItemStack> equipment() {
        List<ItemStack> all = new ArrayList<>();
        for (int i = 0; i < 4; i++) all.add(Gear.equipment(i));
        return all;
    }

    /** O nome que aparece: o dado pela pessoa ou o do jogo. */
    static Component name(ItemStack item) {
        Component mine = ItemNames.of(item);
        return mine == null ? item.getHoverName() : mine;
    }
}
