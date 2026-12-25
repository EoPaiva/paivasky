package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.chat.ChatTyping;
import com.exemplo.paivapack.chat.ChatView;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** O chat aberto. Digitar, histórico e sugestões continuam sendo os do jogo: só o desenho muda. */
@Mixin(ChatScreen.class)
abstract class ChatScreenMixin implements ChatTyping {
    @Shadow protected EditBox input;
    @Shadow protected String initial;
    @Shadow private CommandSuggestions commandSuggestions;

    @Shadow private boolean handleComponentClicked(Style style, boolean insert) { throw new AssertionError(); }

    @Override
    public EditBox paivapack$input() { return input; }

    @Override
    public CommandSuggestions paivapack$suggestions() { return commandSuggestions; }

    @Override
    public boolean paivapack$use(Style style, boolean insert) {
        if (!handleComponentClicked(style, insert)) return false;
        initial = input.getValue(); // se a ação abrir outra tela, o que foi digitado volta com o chat
        return true;
    }

    /** Só o que você digitou aqui segue a aba escolhida; mensagem mandada por outro mod vai para onde ele quis. */
    @Inject(method = "handleChatInput", at = @At("HEAD"))
    private void paivapack$typed(String text, boolean remember, CallbackInfo info) { ChatView.typed(true); }

    @Inject(method = "handleChatInput", at = @At("RETURN"))
    private void paivapack$sent(String text, boolean remember, CallbackInfo info) { ChatView.typed(false); }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void paivapack$draw(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta, CallbackInfo info) {
        if (!ChatView.on()) return;
        info.cancel();
        ChatView.open(g, (ChatScreen) (Object) this, mouseX, mouseY, delta);
    }
}
