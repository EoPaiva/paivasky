package com.exemplo.paivapack;

import com.exemplo.paivapack.core.Commands;
import com.exemplo.paivapack.core.Commands.Command;
import com.exemplo.paivapack.core.Hypixel;
import com.exemplo.paivapack.core.Shortcut;
import com.exemplo.paivapack.core.Shortcuts;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;

/** Manda o comando da tecla: um por aperto, nunca repetindo enquanto ela fica segurada. */
public final class KeyCommands {
    private static final Set<InputConstants.Key> held = new HashSet<>();

    private KeyCommands() { }

    /** Verdadeiro se a tecla é de um atalho e o Minecraft não deve usá-la também. */
    public static boolean press(InputConstants.Key key) {
        Shortcut s = shortcut(key);
        if (s == null) return false;
        // O mouse não repete sozinho. E se o comando abre um menu, o jogo não avisa que o botão foi solto
        if (key.getType() == InputConstants.Type.MOUSE || held.add(key)) send(s.command);
        return true;
    }

    /** A tecla pertence a um atalho agora? O Minecraft também não pode tratá-la como segurada. */
    public static boolean owns(InputConstants.Key key) { return shortcut(key) != null; }

    private static Shortcut shortcut(InputConstants.Key key) {
        Minecraft mc = Minecraft.getInstance();
        if (!PaivaPack.config().keys || mc.player == null || mc.gui.screen() != null || !onHypixel()) return null;
        return Shortcuts.find(PaivaPack.config().shortcuts, key.getName(), mc.hasShiftDown(), mc.hasControlDown(), mc.hasAltDown());
    }

    public static void release(InputConstants.Key key) { held.remove(key); }

    public static void send(String command) {
        Minecraft mc = Minecraft.getInstance();
        String clean = Shortcuts.command(command);
        if (mc.player != null && !clean.isEmpty()) mc.player.connection.sendCommand(clean);
    }

    /** Usa um comando da lista. O que pede um nome, ou uma confirmação, abre o chat já começado. */
    public static void use(Command c) {
        if (c.how() == Commands.How.RUN) send(c.line());
        else Minecraft.getInstance().gui.setScreen(new ChatScreen("/" + c.line(), false));
    }

    /** Um comando do mod cuja função está desligada nas opções: o jogo não o conhece agora. */
    public static boolean off(Command c) {
        var all = ClientCommands.getActiveDispatcher();
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (c.group() != Commands.Group.MOD || all == null || connection == null) return false;
        var node = all.getRoot().getChild(c.line().strip().split(" ")[0]);
        return node == null || !node.canUse((FabricClientCommandSource) connection.getSuggestionsProvider());
    }

    public static boolean onHypixel() {
        Minecraft mc = Minecraft.getInstance();
        ClientPacketListener connection = mc.getConnection();
        if (connection == null) return false;
        if (mc.getCurrentServer() != null && Hypixel.isAddress(mc.getCurrentServer().ip)) return true;
        String brand = connection.serverBrand(); // entra aqui quem usa um endereço alternativo
        return brand != null && brand.toLowerCase(Locale.ROOT).contains("hypixel");
    }
}
