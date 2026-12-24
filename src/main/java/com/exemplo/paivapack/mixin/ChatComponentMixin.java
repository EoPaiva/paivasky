package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.world.Texts;
import com.exemplo.paivapack.chat.ChatLines;
import com.exemplo.paivapack.chat.CompactChat;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ChatComponent.class)
abstract class ChatComponentMixin implements ChatLines {

    @Shadow @Final private List<GuiMessage> allMessages;
    @Shadow @Final private List<GuiMessage.Line> trimmedMessages;
    @Shadow private int chatScrollbarPos;

    @Shadow private double getScale() { throw new AssertionError(); }

    @Shadow private int getLineHeight() { throw new AssertionError(); }

    @Shadow private int getWidth() { throw new AssertionError(); }

    @Shadow public abstract int getLinesPerPage();

    @ModifyVariable(method = "addMessage", at = @At("HEAD"), argsOnly = true)
    private Component paivapack$compact(Component content, Component unused, MessageSignature signature,
            GuiMessageSource source, GuiMessageTag tag) {
        return CompactChat.compact(content, source, this::paivapack$remove);
    }

    @Override
    public String paivapack$at(double x, double y) {
        double bottom = Minecraft.getInstance().getWindow().getGuiScaledHeight() - 40; // a mesma margem que o jogo deixa embaixo
        int line = (int) Math.floor((bottom - y) / getScale() / getLineHeight());
        int index = line + chatScrollbarPos;
        if (line < 0 || line >= getLinesPerPage() || index >= trimmedMessages.size() || x / getScale() > getWidth() + 8) return null;
        return Texts.plain(trimmedMessages.get(index).parent().content());
    }

    /** Tira a mensagem antiga do chat. Retorna false se ela já não estava lá. */
    private boolean paivapack$remove(Component shown) {
        if (!allMessages.removeIf(message -> message.content() == shown)) return false;
        for (int i = trimmedMessages.size() - 1; i >= 0; i--) {
            if (trimmedMessages.get(i).parent().content() != shown) continue;
            trimmedMessages.remove(i);
            // Quem está lendo mensagens antigas não deve ver o chat pular
            if (i < chatScrollbarPos) chatScrollbarPos--;
        }
        return true;
    }
}
