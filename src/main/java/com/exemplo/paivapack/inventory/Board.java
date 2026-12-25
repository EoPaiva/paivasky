package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.hud.Row;
import java.util.List;
import net.minecraft.world.item.ItemStack;

/**
 * O que o painel ao lado de um menu mostra.
 *
 * @param note uma linha pequena embaixo do título
 * @param flip o que o clique nessa linha faz; nulo se ela é só texto
 */
record Board(String title, String note, Runnable flip, List<Line> lines) {
    /**
     * Uma linha: com desenho, nome e detalhe, ou só um texto e um valor quando não há item.
     *
     * @param item    nulo na linha simples
     * @param more    o que a nota do mouse mostra
     * @param command o que o clique manda; nulo se nada
     * @param other   o que o botão direito manda; nulo se nada
     * @param pick    o que o clique faz aqui mesmo, sem mandar nada; nulo se nada
     */
    record Line(ItemStack item, String name, int tint, String sub, String value, int color, List<Row> more, String command, String other, Runnable pick) {
        Line(ItemStack item, String name, int tint, String sub, String value, int color, List<Row> more, String command, String other) {
            this(item, name, tint, sub, value, color, more, command, other, null);
        }

        Line(ItemStack item, String name, int tint, String sub, String value, int color, List<Row> more, String command) {
            this(item, name, tint, sub, value, color, more, command, null);
        }

        static Line plain(String name, String value, int color) { return new Line(null, name, 0, "", value, color, List.of(), null); }

        /** Um título no meio da lista. */
        static Line head(String name) { return plain(name, "", 0); }

        boolean isHead() { return item == null && value.isEmpty(); }
    }
}
