package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.ChatHelp;
import com.exemplo.paivapack.chat.ChatLines;
import com.exemplo.paivapack.chat.ChatView;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import com.exemplo.paivapack.chat.CompactChat;
import com.exemplo.paivapack.world.Texts;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
abstract class ChatComponentMixin implements ChatLines {

    @Shadow @Final private List<GuiMessage> allMessages;
    @Shadow @Final private List<GuiMessage.Line> trimmedMessages;
    @Shadow private int chatScrollbarPos;
    @Shadow private Predicate<GuiMessage> visibleMessageFilter;

    @Shadow private double getScale() { throw new AssertionError(); }

    @Shadow private int getLineHeight() { throw new AssertionError(); }

    @Shadow private int getWidth() { throw new AssertionError(); }

    @Shadow public abstract int getLinesPerPage();

    @Shadow public abstract void resetChatScroll();

    @Shadow public abstract void scrollChat(int lines);

    @Shadow private void refreshTrimmedMessages() { throw new AssertionError(); }

    /** A mensagem de agora, quando ela não vai para a tela. */
    @Unique private Component paivapack$quiet;

    @ModifyVariable(method = "addMessage", at = @At("HEAD"), argsOnly = true)
    private Component paivapack$compact(Component content, Component unused, MessageSignature signature,
            GuiMessageSource source, GuiMessageTag tag) {
        // Decidido uma vez, pelo que o servidor escreveu: depois daqui o texto já pode estar traduzido ou com outro nome
        paivapack$quiet = source != GuiMessageSource.PLAYER && ChatHelp.quiet(content) ? content : null;
        return paivapack$quiet != null ? content : CompactChat.compact(content, source, this::paivapack$remove);
    }

    @Override
    public String paivapack$at(double x, double y) {
        double bottom = Minecraft.getInstance().getWindow().getGuiScaledHeight() - 40; // a mesma margem que o jogo deixa embaixo
        int line = (int) Math.floor((bottom - y) / getScale() / getLineHeight());
        int index = line + chatScrollbarPos;
        if (line < 0 || line >= getLinesPerPage() || index >= trimmedMessages.size() || x / getScale() > getWidth() + 8) return null;
        return Texts.plain(trimmedMessages.get(index).parent().content());
    }

    @Override
    public List<GuiMessage> paivapack$all() { return allMessages; }

    @Override
    public void paivapack$drop(String text) {
        for (GuiMessage m : allMessages) {
            if (!CompactChat.bare(Texts.plain(m.content())).equals(text)) continue; // quem repete a frase no chat fica
            paivapack$remove(m.content());
            return;
        }
    }

    @Override
    public boolean paivapack$allowed(GuiMessage message) { return visibleMessageFilter.test(message); }

    @Override
    public List<GuiMessage.Line> paivapack$lines() { return trimmedMessages; }

    @Override
    public int paivapack$scroll() { return chatScrollbarPos; }

    @Override
    public void paivapack$scroll(int line) {
        resetChatScroll();
        scrollChat(line);
    }

    @Override
    public int paivapack$page() { return getLinesPerPage(); }

    @Override
    public double paivapack$scale() { return getScale(); }

    @Override
    public int paivapack$lineHeight() { return getLineHeight(); }

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V", at = @At("HEAD"), cancellable = true)
    private void paivapack$draw(GuiGraphicsExtractor g, Font font, int ticks, int x, int y, ChatComponent.DisplayMode mode, boolean insert, CallbackInfo info) {
        if (!ChatView.on()) return;
        info.cancel();
        ChatView.closed(g);
    }

    /** O chat do jogo não aparece, então também não pode receber clique: um botão invisível rodaria um comando. */
    @Inject(method = "captureClickableText", at = @At("HEAD"), cancellable = true)
    private void paivapack$hidden(CallbackInfo info) {
        if (ChatView.on()) info.cancel();
    }

    /** O que o jogador escondeu do Safari não vira linha no chat, mas segue no registro do jogo e para todo o resto do mod. */
    @WrapWithCondition(method = "addMessage", require = 2, at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent;addMessageToDisplayQueue(Lnet/minecraft/client/multiplayer/chat/GuiMessage;)V"),
            @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent;addMessageToQueue(Lnet/minecraft/client/multiplayer/chat/GuiMessage;)V")})
    private boolean paivapack$shown(ChatComponent chat, GuiMessage message) { return message.content() != paivapack$quiet; }

    /** Uma conversa cabe em muito mais que as 100 mensagens do jogo, e só é desenhado o que está à vista. */
    @ModifyExpressionValue(method = "addMessageToQueue", at = @At(value = "CONSTANT", args = "intValue=100"))
    private int paivapack$keep(int most) { return PaivaPack.config().chatHistory ? Math.max(most, ChatView.LONG) : ChatView.on() ? Math.max(most, ChatView.KEPT) : most; }

    /** Com o chat novo ligado, as linhas quebradas do chat do jogo não aparecem: guardar todas seria peso à toa. */
    @ModifyExpressionValue(method = "addMessageToDisplayQueue", at = @At(value = "CONSTANT", args = "intValue=100"))
    private int paivapack$keepLines(int most) { return PaivaPack.config().chatHistory && !ChatView.on() ? Math.max(most, ChatView.LONG) : most; }

    /** Ao mudar o tamanho da janela o jogo quebra de novo as linhas de todas as mensagens. Com o chat novo, só as mais novas interessam. */
    @ModifyArg(method = "refreshTrimmedMessages", at = @At(value = "INVOKE", target = "Lcom/google/common/collect/Lists;reverse(Ljava/util/List;)Ljava/util/List;"))
    private List<GuiMessage> paivapack$newest(List<GuiMessage> all) { return ChatView.on() && all.size() > 100 ? all.subList(0, 100) : all; }

    /** Ao trocar de servidor o jogo apaga tudo. O F3+D, que é o jogador pedindo para limpar, continua limpando. */
    @WrapWithCondition(method = "clearMessages", at = @At(value = "INVOKE", target = "Ljava/util/List;clear()V"), slice = @Slice(from = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/components/ChatComponent;trimmedMessages:Ljava/util/List;")))
    private boolean paivapack$leaving(List<?> messages, @Local(argsOnly = true) boolean leaving) { return !leaving || !PaivaPack.config().chatHistory; }

    /** O que fica guardado é só texto: um botão de outro servidor mandaria o comando dele no próximo em que você entrar. */
    @Inject(method = "clearMessages", at = @At("TAIL"))
    private void paivapack$calm(boolean leaving, CallbackInfo info) {
        if (!leaving || allMessages.isEmpty()) return;
        allMessages.replaceAll(m -> {
            Component text = Texts.inert(m.content());
            return text == m.content() ? m : new GuiMessage(m.addedTime(), text, m.signature(), m.source(), m.tag());
        });
        refreshTrimmedMessages();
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
