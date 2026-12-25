package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.List;

/**
 * O que se diz embaixo da descrição de um item.
 *
 * @param cells  os números principais, lado a lado
 * @param hint   o que uma tecla ainda mostra; vazio se nada
 * @param fresh  de quando são os preços; vazio sem preços
 */
record ItemSheet(List<Cell> cells, List<Group> groups, String hint, String fresh) {
    static final ItemSheet EMPTY = new ItemSheet(List.of(), List.of(), "", "");

    /** @param note a linha pequena embaixo do número; vazia se não há */
    record Cell(String label, String value, int color, String note, int noteColor) { }

    /** @param title vazio se as linhas falam por si  @param side vai na ponta direita do título  @param columns em quantas colunas as linhas ficam */
    record Group(String title, String side, List<Row> rows, int columns) {
        static Group of(String title, List<Row> rows) { return new Group(title, "", List.copyOf(rows), 1); }

        int lines() { return (rows.size() + columns - 1) / columns; }
    }

    boolean isEmpty() { return cells.isEmpty() && groups.isEmpty(); }

    /** Tudo em uma lista só, para onde não cabe o desenho. */
    List<Row> rows() {
        List<Row> all = new ArrayList<>();
        for (Cell c : cells) {
            all.add(Row.big(c.label, c.value, c.color));
            if (!c.note.isEmpty()) all.add(Row.text(c.note, c.noteColor));
        }
        for (Group g : groups) {
            if (!g.title.isEmpty()) all.add(Row.of(g.title, g.side, Colors.DIM));
            all.addAll(g.rows);
        }
        if (!hint.isEmpty()) all.add(Row.text(hint, Colors.DIM));
        return all;
    }
}
