package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.AiWire;
import com.exemplo.paivapack.core.AiWire.Site;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.ShardGoals;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Kit;
import com.exemplo.paivapack.paint.Kit.Glyph;
import com.exemplo.paivapack.world.Assistant;
import com.exemplo.paivapack.world.Assistant.Line;
import com.exemplo.paivapack.world.Assistant.Who;
import com.exemplo.paivapack.world.KeyVault;
import com.exemplo.paivapack.world.ShardKeeper;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/** "/ps ia": a conversa com o serviço que o jogador escolheu, separada do chat do jogo. */
public final class AssistantScreen extends KitScreen {
    private enum Page { CHAT, SETUP }

    private record Wrapped(float wide, float size, List<String> lines) { }

    private static final int GOOD = 0xFF000000 | Colors.READY;
    private static final float PAD = 16;
    private static final float RAIL = 168;

    private final Scroller talk = new Scroller();
    private final Scroller side = new Scroller();
    private final Scroller rail = new Scroller();
    private final Map<String, Wrapped> wrapped = new WeakHashMap<>();
    private Page page;
    private String question;
    /** A chave enquanto é digitada: sai daqui assim que é aceita. */
    private String secret = "";
    private String wrongKey = "";
    /** O que vai junto, mostrado antes da primeira pergunta; nulo quando não há nada para confirmar. */
    private String preview;
    private int seen = -1;

    public AssistantScreen(Screen parent, String question) {
        super(t("Assistente", "Assistant"), parent);
        this.question = question;
        page = Assistant.ready() ? Page.CHAT : Page.SETUP;
        focus = page == Page.CHAT ? "question" : "on";
    }

    private static Config config() { return PaivaPack.config(); }

    private static void change(Consumer<Config> job) {
        job.accept(config());
        config().save();
    }

    @Override
    protected boolean secret(String id) { return id.equals("key"); }

    // ---- a janela

    @Override
    protected void paint() {
        k.box(0, 0, w, h, Kit.SCRIM);
        float margin = h < 360 ? 8 : 16;
        float wide = Math.min(w - margin * 2, 640), tall = Math.min(h - margin * 2, 440);
        float x = (float) Math.floor((w - wide) / 2), y = (float) Math.floor((h - tall) / 2) + (1 - ease("open", 1, 0)) * 8;
        k.window(x, y, wide, tall, Kit.GLASS, 1);
        k.text(t("Assistente", "Assistant"), x + PAD, y + 14, Kit.TEXT, 12.5F, true);
        boolean over = hit("close", x + wide - 28, y + 12, 18, 18, Zone.TOP, this::onClose);
        k.glyph(Glyph.CROSS, x + wide - 19, y + 21, over ? Kit.TEXT : Kit.FAINT);
        ring("close", x + wide - 28, y + 12, 18, 18);
        chooser(new String[] {"page:chat", "page:setup"}, new String[] {t("Conversa", "Conversation"), t("Ajustes", "Settings")}, page.ordinal(), -1, x + wide - 36 - 180, y + 12, 180, Zone.TOP, n -> {
            page = Page.values()[n];
            preview = null;
        });
        float top = y + 42, room = tall - 50;
        if (page == Page.SETUP) setup(x + 8, top, wide - 16, room);
        else if (preview != null) confirm(x + 8, top, wide - 16, room);
        else chat(x + 8, top, wide - 16, room);
        toastBar(x, y + tall, wide);
    }

    // ---- a conversa

    private void chat(float x, float y, float w, float room) {
        if (!Assistant.ready()) {
            k.plate(x, y, w, room, Kit.RECESS);
            float at = y + 16 + k.paragraph(missing(), x + 14, y + 16, w - 28, Kit.SOFT, 9.5F, false) + 8;
            button("setup", t("Abrir os ajustes", "Open settings"), x + 14, at, w, Zone.LIST, Tone.PRIMARY, () -> page = Page.SETUP);
            return;
        }
        float foot = 46, body = room - foot;
        k.plate(x, y, w, body, Kit.RECESS);
        List<Line> lines = Assistant.lines();
        String coming = Assistant.coming();
        int now = lines.size() * 1_000_000 + coming.length();
        boolean follow = now != seen && (seen < 0 || talk.low() || lines.size() * 1_000_000 > seen);
        seen = now;
        scrolling("talk", talk, x, y, w, body, Kit.PANE, start -> {
            float at = start + 10;
            if (lines.isEmpty()) at = ideas(x + 14, at, w - 28);
            for (Line l : lines) at = line(l, x + 14, at, w - 30);
            if (!coming.isBlank()) at = words(flow(coming, w - 30, 9), x + 14, at, Kit.TEXT) + 8;
            else if (Assistant.busy()) {
                k.text(t("Pensando", "Thinking") + ".".repeat((int) (System.currentTimeMillis() / 400 % 4)), x + 14, at, Kit.FAINT, 9, false);
                at += 18;
            }
            return at - start + 4;
        });
        if (follow) talk.jump(1e6F);
        float at = y + body + 7;
        float send = buttonWidth(t("Enviar", "Send"), Tone.PRIMARY);
        field("question", question, t("Pergunte sobre o seu plano", "Ask about your plan"), x, at, w - send - 8, Zone.SEARCH, false, Assistant.QUESTION, v -> question = v);
        if (Assistant.busy()) button("stop", t("Parar", "Stop"), x + w - send, at, send, Zone.SEARCH, Tone.QUIET, Assistant::stop);
        else button("send", t("Enviar", "Send"), x + w - send, at, send, Zone.SEARCH, Tone.PRIMARY, this::send);
        at += 21;
        float right = x + w;
        if (!lines.isEmpty()) {
            float wide = buttonWidth(t("Nova conversa", "New conversation"), Tone.LINK);
            button("new", t("Nova conversa", "New conversation"), right -= wide, at, wide, Zone.SEARCH, Tone.LINK, Assistant::clear);
            Line last = null;
            for (Line l : lines) if (l.who() == Who.HELPER) last = l;
            if (last != null) {
                String text = last.text();
                wide = buttonWidth(t("Copiar resposta", "Copy answer"), Tone.LINK);
                button("copy", t("Copiar resposta", "Copy answer"), right -= wide + 12, at, wide, Zone.SEARCH, Tone.LINK, () -> {
                    minecraft.keyboardHandler.setClipboard(text);
                    toast(t("Resposta copiada", "Answer copied"));
                });
            }
        }
        String used = Assistant.site().shown() + ", " + Assistant.model();
        if (Assistant.tokensIn() + Assistant.tokensOut() > 0) used += "   " + t("Enviados ", "Sent ") + Words.whole(Assistant.tokensIn()) + t(", recebidos ", ", received ") + Words.whole(Assistant.tokensOut()) + " tokens";
        k.label(Assistant.full() ? t("A conversa ficou longa demais. Comece uma nova.", "The conversation is too long. Start a new one.") : used, x + 2, at + 3.5F, right - x - 14, Assistant.full() ? Kit.WARN : Kit.FAINT, 8, false);
    }

    private static String missing() {
        if (!config().assistant) return t("O assistente está desligado. Ele é opcional: as contas do mod funcionam sem ele.", "The assistant is off. It is optional: the mod's math works without it.");
        if (!Assistant.trusted()) return t("Falta confirmar o endereço do serviço.", "The service address still needs your confirmation.");
        if (!AiWire.model(Assistant.model())) return t("Falta escolher o modelo.", "A model still has to be chosen.");
        return t("Falta a sua chave deste serviço.", "Your key for this service is missing.");
    }

    private float ideas(float x, float y, float w) {
        y += k.paragraph(t("Pergunte com as suas palavras. O mod faz a conta, e o modelo explica. Ele não clica, não compra e não escreve no chat.",
                "Ask in your own words. The mod does the math and the model explains it. It never clicks, buys or writes in chat."), x, y, w, Kit.SOFT, 9, false) + 10;
        var wish = ShardKeeper.BOOK.get().wish;
        var goal = ShardGoals.named(wish.goal);
        String budget = Words.whole(wish.budget);
        String[] all = {
            t("Explique o plano de " + goal.pt() + " com " + budget + " coins", "Explain the plan for " + goal.en() + " with " + budget + " coins"),
            t("E se eu tiver 15.000.000 coins para " + goal.pt() + "?", "What if I have 15,000,000 coins for " + goal.en() + "?"),
            t("O que falta para maximizar Foraging Fortune?", "What is left to max out Foraging Fortune?"),
            t("Como foi o meu Safari nesta sessão?", "How did my Safari go this session?")};
        for (int i = 0; i < all.length; i++) {
            String text = all[i];
            button("idea:" + i, text, x, y, w, Zone.LIST, Tone.QUIET, () -> {
                question = text;
                edit = null;
                send();
            });
            y += 20;
        }
        return y;
    }

    private float line(Line l, float x, float y, float w) {
        boolean small = l.who() == Who.DATA || l.who() == Who.NOTE;
        float size = small ? 8 : 9, room = l.who() == Who.YOU ? w - 16 : w;
        List<String> now = flow(l.who() == Who.DATA ? t("O modelo consultou: ", "The model looked at: ") + l.text() : l.text(), room, size);
        if (l.who() == Who.YOU) {
            float tall = now.size() * 13 + 9;
            k.plate(x - 4, y, w + 8, tall, Kit.CONTROL);
            words(now, x + 4, y + 5.5F, Kit.TEXT);
            return y + tall + 8;
        }
        if (!small) return words(now, x, y, Kit.TEXT) + 8;
        for (String s : now) {
            k.text(s, x, y, l.who() == Who.NOTE ? Kit.WARN : Kit.FAINT, size, false);
            y += 11.5F;
        }
        return y + 6;
    }

    /** O texto limpo em linhas; só é refeito quando ele ou a largura muda. */
    private List<String> flow(String text, float room, float size) {
        Wrapped now = wrapped.get(text);
        if (now != null && now.wide == room && now.size == size) return now.lines;
        List<String> all = new ArrayList<>();
        for (String part : clean(text).split("\n")) for (String line : k.wrap(part, room, size, false)) {
            while (line.length() > 1 && k.width(line, size, false) > room) { // uma palavra maior que a janela
                int cut = line.length() - 1;
                while (cut > 1 && k.width(line.substring(0, cut), size, false) > room) cut = cut > 80 ? cut * 3 / 4 : cut - 1;
                all.add(line.substring(0, cut));
                line = line.substring(cut);
            }
            all.add(line);
        }
        wrapped.put(text, new Wrapped(room, size, all));
        return all;
    }

    private float words(List<String> lines, float x, float y, int color) {
        for (String s : lines) {
            k.text(s, x, y, color, 9, false);
            y += 13;
        }
        return y;
    }

    /** O texto veio de fora: sem códigos de cor nem marcas de formatação. */
    private static String clean(String text) { return text.replaceAll("§.?|\\*\\*|`|[\\p{Cntrl}&&[^\n]]", "").replaceAll("(?m)^#{1,6} ", "").strip(); }

    private void send() {
        if (question.isBlank() || Assistant.busy() || Assistant.full()) return;
        if (Assistant.fresh() && preview == null) {
            preview = Assistant.preview();
            edit = null;
            side.jump(0);
            return;
        }
        if (!Assistant.ask(question)) return;
        preview = null;
        question = "";
        edit = null;
        focus = "question";
        seen = -1;
    }

    /** Antes da primeira pergunta: para onde vai e o que pode ir. */
    private void confirm(float x, float y, float w, float room) {
        k.plate(x, y, w, room - 24, Kit.RECESS);
        scrolling("preview", side, x, y, w, room - 24, Kit.PANE, start -> {
            float at = start + 12, left = x + 14, wide = w - 30;
            k.text(t("Confira antes de enviar", "Check before sending"), left, at, Kit.TEXT, 11, true);
            at += 20;
            at = pair(t("Vai para", "Goes to"), Assistant.site().shown() + ", " + AiWire.origin(Assistant.address()).replaceFirst(":(443|80)$", ""), left, at, wide);
            at = pair(t("Modelo", "Model"), Assistant.model(), left, at, wide);
            at += 4 + k.paragraph(t("A sua pergunta, as regras de como responder e só o que estiver ligado abaixo, quando o modelo pedir. Nunca vão nomes, chat, inventário, registros ou outras chaves.",
                    "Your question, the rules on how to answer and only what is on below, when the model asks for it. Names, chat, inventory, logs and other keys never go."), left, at + 2, wide, Kit.SOFT, 8.5F, false) + 6;
            at = shares(left, at, wide);
            k.text(t("Os seus dados, como iriam agora", "Your data, as it would go now"), left, at + 4, Kit.TEXT, 9.5F, true);
            at += 20;
            for (String s : flow(preview, wide, 7.5F)) {
                k.text(s, left, at, Kit.FAINT, 7.5F, false);
                at += 10;
            }
            return at - start + 10;
        });
        float at = y + room - 17;
        float used = button("send", t("Enviar a pergunta", "Send the question"), x, at, w, Zone.SEARCH, Tone.PRIMARY, this::send);
        button("back", t("Voltar", "Back"), x + used + 8, at, w, Zone.SEARCH, Tone.QUIET, () -> preview = null);
    }

    // ---- os ajustes

    private void setup(float x, float y, float w, float room) {
        k.plate(x, y, RAIL, room, Kit.RECESS);
        scrolling("rail", rail, x, y, RAIL, room, Kit.PANE, start -> {
            float at = start + 9;
            k.label(t("Ligado", "On"), x + 11, at + 1, RAIL - 50, Kit.TEXT, 9, true);
            toggle("on", x + RAIL - 34, at, config().assistant, Zone.RAIL, () -> change(c -> c.assistant = !c.assistant));
            at += 24;
            for (Site s : Site.values()) {
                String id = "site:" + s.name().toLowerCase(Locale.ROOT);
                boolean now = s == Assistant.site();
                boolean over = hit(id, x + 4, at, RAIL - 10, 30, Zone.RAIL, () -> pick(s));
                k.plate(x + 4, at, RAIL - 10, 30, Kit.faded(Kit.SELECTED, now ? 1 : over ? 0.55F : 0));
                k.label(s.shown(), x + 11, at + 5, RAIL - 26, now ? Kit.ACCENT : Kit.TEXT, 9, now);
                k.label(t(s.pt, s.en), x + 11, at + 18, RAIL - 26, Kit.FAINT, 7.5F, false);
                ring(id, x + 6, at + 2, RAIL - 14, 26);
                at += 32;
            }
            return at - start + 4;
        });
        float left = x + RAIL + 8, wide = w - RAIL - 8;
        k.plate(left, y, wide, room, Kit.RECESS);
        scrolling("detail", side, left, y, wide, room, Kit.PANE, start -> details(left + 13, start + 12, wide - 30) - start + 12);
    }

    private void pick(Site s) {
        if (s == Assistant.site()) return;
        Assistant.stop();
        secret = wrongKey = "";
        edit = null;
        Assistant.forgetCheck();
        side.jump(0);
        change(c -> c.ai.site = s.name().toLowerCase(Locale.ROOT));
    }

    private float details(float x, float y, float w) {
        Site site = Assistant.site();
        Config.Ai ai = config().ai;
        String address = Assistant.address();
        y = head("1. " + t("Endereço", "Address"), x, y);
        if (site == Site.CUSTOM) {
            field("address", ai.address, "http://localhost:11434/v1", x, y, w, Zone.DETAIL, !ai.address.isBlank() && address == null, 200, v -> {
                config().ai.address = v.strip();
                Assistant.forgetCheck();
            });
            y += 20;
            if (address == null) y += k.paragraph(t("Um endereço compatível com a OpenAI. Fora deste computador, só com https.", "An OpenAI-compatible address. Outside this computer, https only."), x, y, w, Kit.FAINT, 8, false) + 6;
            else if (!Assistant.trusted()) {
                y += k.paragraph(t("As suas perguntas e a chave irão para ", "Your questions and key will go to ") + AiWire.origin(address) + t(". Só confirme se você conhece este lugar.", ". Only confirm if you know this place."), x, y, w, Kit.WARN, 8, false) + 5;
                button("trust", t("Confirmar este endereço", "Confirm this address"), x, y, w, Zone.DETAIL, Tone.PRIMARY, () -> change(c -> c.ai.trusted = Assistant.address()));
                y += 22;
            }
        } else {
            k.label(site.base, x, y, w, Kit.SOFT, 8.5F, false);
            y += 15;
        }
        y = head("2. " + t("Chave", "Key"), x, y + 5);
        boolean kept = Assistant.hasKey();
        if (kept) {
            k.text(t("Chave pronta para uso", "Key ready to use"), x, y, GOOD, 8.5F, false);
            y += 15;
        } else if (site == Site.CUSTOM) y += k.paragraph(t("Um modelo local costuma funcionar sem chave.", "A local model usually works without a key."), x, y, w, Kit.FAINT, 8, false) + 4;
        if (Assistant.trusted()) {
            field("key", secret, kept ? t("Colar outra chave no lugar", "Paste another key instead") : t("Cole a chave aqui", "Paste the key here"), x, y, w, Zone.DETAIL, !wrongKey.isEmpty(), 512, v -> {
                secret = v;
                wrongKey = "";
            });
            y += 20;
            float at = x;
            if (!secret.isEmpty()) {
                at += button("key:now", t("Usar até fechar o jogo", "Use until the game closes"), at, y, w, Zone.DETAIL, Tone.PRIMARY, () -> keep(false)) + 6;
                if (KeyVault.exists()) at += button("key:keep", t("Guardar no Windows", "Keep in Windows"), at, y, w, Zone.DETAIL, Tone.QUIET, () -> keep(true)) + 6;
            } else if (kept) {
                button("key:forget", t("Apagar a chave", "Delete the key"), at, y, w, Zone.DETAIL, Tone.QUIET, () -> {
                    Assistant.forgetKey();
                    toast(t("Chave apagada", "Key deleted"));
                });
                at += 1;
            }
            if (at > x) y += 21;
            if (!wrongKey.isEmpty()) y += k.paragraph(wrongKey, x, y, w, Kit.WARN, 8, false) + 4;
            y += k.paragraph(KeyVault.exists()
                    ? t("Ela vai direto ao serviço, sem passar pelo PaivaSky, e nunca entra na configuração. Guardada, fica no Gerenciador de Credenciais do Windows. Outros mods abertos no mesmo jogo podem ler a memória: use uma chave com limite de gasto.",
                        "It goes straight to the service, not through PaivaSky, and never enters the settings file. If kept, it stays in the Windows Credential Manager. Other mods in the same game can read memory: use a key with a spending limit.")
                    : t("Ela vai direto ao serviço, sem passar pelo PaivaSky, e some ao fechar o jogo. Outros mods abertos no mesmo jogo podem ler a memória: use uma chave com limite de gasto.",
                        "It goes straight to the service, not through PaivaSky, and is gone when the game closes. Other mods in the same game can read memory: use a key with a spending limit."), x, y, w, Kit.FAINT, 7.5F, false) + 4;
        }
        y = head("3. " + t("Modelo", "Model"), x, y + 5);
        String model = Assistant.model();
        field("model", model, t("Nome do modelo", "Model name"), x, y, w, Zone.DETAIL, !model.isEmpty() && !AiWire.model(model), 160, v -> config().ai.models.put(config().ai.site, v.strip()));
        y += 20;
        if (Assistant.trusted()) {
            button("test", Assistant.checking() ? t("Testando", "Testing") : t("Testar e ver os modelos", "Test and list models"), x, y, w, Zone.DETAIL, Tone.QUIET, Assistant::test);
            y += 21;
        }
        Assistant.Check c = Assistant.check();
        if (c != null && c.models() == null) y += k.paragraph(t(c.trouble().pt, c.trouble().en), x, y, w, Kit.WARN, 8.5F, false) + 5;
        else if (c != null) {
            k.text(t("Conexão certa. ", "Connected. ") + c.models().size() + t(" modelos", " models"), x, y, GOOD, 8.5F, false);
            y += 15;
            String part = c.models().contains(model) ? "" : model.toLowerCase(Locale.ROOT);
            int shown = 0;
            for (String m : c.models()) {
                if (!m.toLowerCase(Locale.ROOT).contains(part)) continue;
                if (++shown > 40) {
                    k.text(t("Escreva parte do nome para filtrar.", "Type part of the name to filter."), x, y + 2, Kit.FAINT, 8, false);
                    y += 14;
                    break;
                }
                boolean now = m.equals(model);
                boolean over = hit("model:" + m, x - 4, y, w + 8, 14, Zone.DETAIL, () -> {
                    edit = null;
                    change(o -> o.ai.models.put(o.ai.site, m));
                });
                k.label(m, x, y + 3, w, now ? Kit.ACCENT : over ? Kit.TEXT : Kit.SOFT, 8.5F, now);
                ring("model:" + m, x - 3, y + 1, w + 6, 12);
                y += 14;
            }
        }
        y = head("4. " + t("O que ele pode ver", "What it may see"), x, y + 6);
        y = shares(x, y, w);
        y = head(t("Tamanho máximo da resposta", "Longest answer"), x, y + 5);
        y += slider("most", t("Tokens, contando o raciocínio", "Tokens, reasoning included"), 1000, 32000, 1000, ai.most, v -> Words.whole((long) v), x, y, w, v -> change(o -> o.ai.most = (int) v)) + 4;
        return y + k.paragraph(t("O serviço cobra da sua conta pelo que é enviado e recebido.", "The service charges your account for what is sent and received."), x, y, w, Kit.FAINT, 8, false);
    }

    private void keep(boolean remember) {
        edit = null;
        String typed = secret;
        secret = "";
        if (!AiWire.key(typed.strip())) wrongKey = t("Isto não parece uma chave: ela não tem espaços nem acentos.", "This does not look like a key: keys have no spaces or accents.");
        else if (!Assistant.key(typed, remember)) wrongKey = t("O Windows não guardou. A chave vale até fechar o jogo.", "Windows did not keep it. The key works until the game closes.");
        else toast(remember ? t("Chave guardada no Windows", "Key kept in Windows") : t("Chave pronta até fechar o jogo", "Key ready until the game closes"));
    }

    private float shares(float x, float y, float w) {
        Config.Ai ai = config().ai;
        y = share("levels", t("Níveis dos atributos", "Attribute levels"), () -> ai.levels, v -> ai.levels = v, x, y, w);
        y = share("stock", t("Quantos shards você tem", "How many shards you have"), () -> ai.stock, v -> ai.stock = v, x, y, w);
        y = share("prices", t("Preços e custo dos planos", "Prices and plan costs"), () -> ai.prices, v -> ai.prices = v, x, y, w);
        return share("safari", t("Resumo do Safari", "Safari summary"), () -> ai.safari, v -> ai.safari = v, x, y, w) + 4;
    }

    private float share(String id, String name, BooleanSupplier now, Consumer<Boolean> set, float x, float y, float w) {
        k.label(name, x, y + 1, w - 30, Kit.SOFT, 8.5F, false);
        toggle("share:" + id, x + w - 20, y, now.getAsBoolean(), Zone.DETAIL, () -> {
            set.accept(!now.getAsBoolean());
            config().save();
            if (preview != null) preview = Assistant.preview();
        });
        return y + 17;
    }

    // ---- peças

    private float head(String text, float x, float y) {
        k.text(text, x, y, Kit.TEXT, 9.5F, true);
        return y + 16;
    }

    private float pair(String name, String value, float x, float y, float w) {
        k.label(name, x, y, 70, Kit.SOFT, 8.5F, false);
        k.label(value, x + 74, y, w - 74, Kit.TEXT, 8.5F, false);
        return y + 14;
    }

    @Override
    protected Scroller main() { return page == Page.CHAT && preview == null ? talk : side; }

    @Override
    public void onClose() {
        config().save();
        secret = "";
        super.onClose();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        boolean enter = event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER;
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
            if (preview != null) preview = null;
            else onClose();
        } else if (event.key() == GLFW.GLFW_KEY_TAB) {
            edit = null;
            tab();
        } else if (edit != null && enter) {
            String id = edit.id();
            edit = null;
            if (id.equals("question")) send();
            else if (id.equals("key") && !secret.isEmpty()) keep(false);
            else config().save();
        } else if (edit != null) return write(edit.input(), event);
        else return control(event);
        return true;
    }
}
