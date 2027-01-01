package com.exemplo.paivapack.custom;

import java.util.Optional;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;

// BaseVisitor: do Skyblocker 6.11.0 (LGPL-3.0), com os textos, os ajustes e a lista de itens do PaivaSky.
abstract class BaseVisitor implements FormattedText.StyledContentConsumer<Void> {
    protected int selStart;
    protected int selSize;

    BaseVisitor(int selectionStart, int selectionEnd) {
        this.selStart = Math.min(selectionStart, selectionEnd);
        this.selSize = Math.abs(selectionStart - selectionEnd);
    }

    @Override
    public final Optional<Void> accept(Style style, String asString) {
        visit(style, asString);
        return Optional.empty();
    }

    protected abstract void visit(Style style, String asString);
}
