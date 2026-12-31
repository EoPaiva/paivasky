package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.core.Releases;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Kit;
import com.exemplo.paivapack.paint.Kit.Glyph;
import com.exemplo.paivapack.world.Updater;
import com.exemplo.paivapack.world.Updates;
import java.net.URI;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/** "/atualizar": a versão instalada, a que saiu e o que o mod faz com ela. */
public final class UpdateScreen extends KitScreen {
    private static final int GOOD = 0xFF000000 | Colors.READY;
    private final Scroller list = new Scroller();

    public UpdateScreen(Screen parent) { super(t("Atualizações", "Updates"), parent); }

    @Override
    protected void paint() {
        k.box(0, 0, w, h, Kit.SCRIM);
        float margin = h < 360 ? 8 : 16, wide = Math.min(w - margin * 2, 460), tall = Math.min(h - margin * 2, 330);
        float x = (float) Math.floor((w - wide) / 2), y = (float) Math.floor((h - tall) / 2) + (1 - ease("open", 1, 0)) * 8;
        k.window(x, y, wide, tall, Kit.GLASS, 1);
        k.text(t("Atualizações", "Updates"), x + 16, y + 14, Kit.TEXT, 12.5F, true);
        boolean over = hit("close", x + wide - 28, y + 12, 18, 18, Zone.TOP, this::onClose);
        k.glyph(Glyph.CROSS, x + wide - 19, y + 21, over ? Kit.TEXT : Kit.FAINT);
        ring("close", x + wide - 28, y + 12, 18, 18);
        float left = x + 8, room = tall - 50;
        k.plate(left, y + 42, wide - 16, room, Kit.RECESS);
        scrolling("list", list, left, y + 42, wide - 16, room, Kit.PANE, start -> body(left + 14, start + 12, wide - 46) - start + 10);
        toastBar(x, y + tall, wide);
    }

    private float body(float x, float y, float w) {
        String mine = Updates.mine();
        Releases.News n = Updates.news();
        y = pair(t("Instalada", "Installed"), mine + (Edition.FULL ? ", Completa" : ", Básica"), x, y, w);
        y = pair("Minecraft", FabricLoader.getInstance().getModContainer("minecraft").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse(""), x, y, w);
        y = pair(t("Canal", "Channel"), mine.contains("-") ? t("testes, com as versões alpha", "testing, with alpha versions") : t("final", "final"), x, y, w);
        long ago = Updates.checked() == 0 ? -1 : (System.currentTimeMillis() - Updates.checked()) / 60_000;
        y = pair(t("Última busca", "Last check"), Updates.asking() ? t("procurando", "looking") : ago < 0 ? t("ainda não", "not yet") : ago == 0 ? t("agora", "now") : ago < 60 ? t("há " + ago + " min", ago + " min ago")
                : t("há " + ago / 60 + " h", ago / 60 + " h ago"), x, y, w) + 6;
        Config c = PaivaPack.config();
        String ready = Updater.waiting(), previous = Updater.previous();
        if (!ready.isEmpty()) y = ready(ready, x, y, w);
        else if (n != null) y = found(n, x, y, w);
        else {
            k.text(!c.updateNotice ? t("O aviso está desligado", "The notice is off") : Updates.checked() == 0 ? t("Ainda não procurei", "Not checked yet") : t("Você está na versão mais nova", "You are on the latest version"), x, y,
                    c.updateNotice && Updates.checked() > 0 ? GOOD : Kit.SOFT, 10, true);
            y += 18;
            if (c.updateNotice) {
                button("check", t("Procurar agora", "Check now"), x, y, w, Zone.LIST, Tone.QUIET, Updates::look);
                y += 24;
            }
        }
        if (!Updater.trouble().isEmpty()) y += k.paragraph(Updater.trouble(), x, y, w, Kit.WARN, 8.5F, false) + 6;
        k.text(t("Quando sair uma versão nova", "When a new version is out"), x, y + 4, Kit.TEXT, 9.5F, true);
        y += 21;
        boolean can = Updater.cannot() == null;
        String[] names = can ? new String[] {t("Nada", "Nothing"), t("Avisar", "Tell me"), t("Baixar e perguntar", "Download and ask"), t("Instalar ao fechar", "Install on close")} : new String[] {t("Nada", "Nothing"), t("Avisar", "Tell me")};
        String[] ids = {"mode:0", "mode:1", "mode:2", "mode:3"};
        int now = !c.updateNotice ? 0 : can ? c.update.mode : 1;
        chooser(can ? ids : new String[] {ids[0], ids[1]}, names, now, -1, x, y, can ? w : w / 2, Zone.LIST, i -> {
            c.updateNotice = i > 0;
            if (i > 0) c.update.mode = i;
            c.save();
        });
        y += 24;
        y += k.paragraph(can ? t("O mod procura a cada 6 horas. O que ele baixa é conferido pela assinatura do PaivaSky e só entra com o jogo fechado. A versão anterior fica guardada.",
                "The mod checks every 6 hours. What it downloads is checked against PaivaSky's signature and only goes in with the game closed. The previous version is kept.") : t(Updater.cannot().pt, Updater.cannot().en), x, y, w, Kit.FAINT, 8, false) + 8;
        if (!previous.isEmpty()) {
            button("back", t("Voltar para a ", "Go back to ") + previous, x, y, w, Zone.LIST, Tone.QUIET, () -> {
                Updater.back();
                if (Updater.trouble().isEmpty()) toast(t("A volta é feita quando o jogo fechar", "It happens when the game closes"));
            });
            y += 22;
        }
        return y;
    }

    private float ready(String version, float x, float y, float w) {
        boolean yes = Updater.approved();
        k.text("PaivaSky " + version, x, y, Kit.TEXT, 11, true);
        y += 17;
        y += k.paragraph(yes ? t("Pronto. Entra quando você fechar o jogo.", "Ready. It goes in when you close the game.") : t("Baixado e conferido. Falta o seu sim.", "Downloaded and checked. It needs your yes."), x, y, w, yes ? GOOD : Kit.SOFT, 9, false) + 6;
        float at = x;
        if (!yes) at += button("approve", t("Instalar ao fechar", "Install on close"), at, y, w, Zone.LIST, Tone.PRIMARY, () -> Updater.approve(true)) + 6;
        button("cancel", t("Cancelar", "Cancel"), at, y, w, Zone.LIST, Tone.QUIET, Updater::cancel);
        return y + 25;
    }

    private float found(Releases.News n, float x, float y, float w) {
        k.text(t("Saiu o PaivaSky ", "PaivaSky ") + n.version() + t("", " is out"), x, y, Kit.TEXT, 11, true);
        y += 18;
        for (String note : n.notes()) {
            k.box(x + 1, y + 3.5F, 3, 3, Kit.ACCENT);
            k.label(note, x + 10, y, w - 10, Kit.SOFT, 8.5F, false);
            y += 13;
        }
        y += 5;
        if (Updater.step() == Updater.Step.LOADING) {
            k.box(x, y + 4, w, 3, Kit.CONTROL);
            k.box(x, y + 4, w * (float) Math.clamp(Updater.progress(), 0, 1), 3, Kit.ACCENT);
            k.text(t("Baixando e conferindo", "Downloading and checking"), x, y + 12, Kit.FAINT, 8, false);
            return y + 28;
        }
        float at = x;
        if (Updater.cannot() == null) at += button("load", t("Baixar", "Download"), at, y, w, Zone.LIST, Tone.PRIMARY, () -> Updater.load(n)) + 6;
        button("page", t("Abrir a página", "Open the page"), at, y, w, Zone.LIST, Updater.cannot() == null ? Tone.QUIET : Tone.PRIMARY, () -> ConfirmLinkScreen.confirmLinkNow(this, URI.create(n.page())));
        return y + 25;
    }

    private float pair(String name, String value, float x, float y, float w) {
        k.label(name, x, y, 90, Kit.SOFT, 8.5F, false);
        k.label(value, x + 94, y, w - 94, Kit.TEXT, 8.5F, false);
        return y + 14;
    }

    @Override
    protected Scroller main() { return list; }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) onClose();
        else if (event.key() == GLFW.GLFW_KEY_TAB) tab();
        else return control(event);
        return true;
    }
}
