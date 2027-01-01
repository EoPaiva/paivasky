package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.CritterMarks;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.core.MarkStyle;
import com.exemplo.paivapack.core.Rarity;
import com.exemplo.paivapack.core.SafariList.Biome;
import com.exemplo.paivapack.core.SafariList.Critter;
import com.exemplo.paivapack.core.SafariRun.Mode;
import com.exemplo.paivapack.core.SafariStyle;
import com.exemplo.paivapack.core.SafariStyle.Best;
import com.exemplo.paivapack.core.SafariStyle.Goal;
import com.exemplo.paivapack.core.SafariStyle.Notice;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.HudEditor;
import com.exemplo.paivapack.hud.Sheet;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Kit;
import com.exemplo.paivapack.ui.KitScreen.Tone;
import com.exemplo.paivapack.ui.KitScreen.Zone;
import com.exemplo.paivapack.ui.SafariScreen.Page;
import com.exemplo.paivapack.world.SafariKeeper;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;

/** Os ajustes do Safari nas categorias, na ordem e com os nomes do Sparkling Mutuals 6.1.0 (LGPL-2.1-only). */
final class SafariOptions {
    /** A coluna da esquerda. */
    static final List<Page> RAIL = List.of(Page.GENERAL, Page.MODES, Page.PARTY, Page.MIRIA, Page.HISTORY, Page.HELPERS, Page.HUDS, Page.MARKS, Page.NAMES, Page.LOOKS, Page.SKYBLOCK, Page.NOTICES, Page.CHAT, Page.FEAST, Page.CRITTERS, Page.PAID,
            Page.ALWAYS, Page.DROPS, Page.RESET);
    /** Os painéis do Safari, com a opção que liga cada um. */
    private static final List<String> PANELS = List.of("safari", "safaritempos", "safarifalta", "safariscrappy", "safaripaga", "safariobj", "safaricapturas", "miria", "safarihotspot", "safaribrilho", "safariespera", "doom");

    private final SafariScreen s;
    private float x;
    private float y;
    private float w;
    private boolean first;
    /** O botão de restaurar espera um segundo clique. */
    private long sure;

    SafariOptions(SafariScreen screen) { s = screen; }

    private static Config c() { return PaivaPack.config(); }

    private static SafariStyle style() { return c().safariStyle; }

    private static void save(Runnable change) {
        change.run();
        c().save();
    }

    private static <T> void flip(Set<T> all, T one) { save(() -> { if (!all.remove(one)) all.add(one); }); }

    private static String id(Object o) { return o.toString().toLowerCase(Locale.ROOT).replace(' ', '_'); }

    static String name(Page page) {
        return switch (page) {
            case GENERAL -> t("Geral", "General");
            case MODES -> t("Modos", "Modes");
            case PARTY -> t("Interações do grupo", "Party Interactions");
            case MIRIA -> t("Concurso da Miria", "Miria contest");
            case HISTORY -> t("Histórico", "History");
            case HELPERS -> t("Ajudas do Safari", "Safari helpers");
            case HUDS -> t("Painéis", "HUDs");
            case MARKS -> t("Marcas (ESP)", "ESP");
            case NAMES -> t("Nomes", "Names");
            case LOOKS -> t("Personalização", "Customization");
            case SKYBLOCK -> "SkyBlock";
            case NOTICES -> t("Avisos", "Banner");
            case CHAT -> t("Chat limpo", "Hide chat");
            case FEAST -> t("Comemoração", "Celebration");
            case CRITTERS -> t("Criaturas marcadas", "Mode-wide Critters");
            case PAID -> t("As que rendem", "Profitable Critters");
            case ALWAYS -> t("Sempre marcadas", "Always On");
            case DROPS -> t("Chão sempre marcado", "Floor Drop Always On");
            case RESET -> t("Restaurar", "Reset");
            default -> "";
        };
    }

    void paint(Page page, float left, float top, float wide, float room) {
        s.scrolling("list", s.list, left + 8, top, wide - 16, room, Kit.GLASS, start -> {
            x = left + 18;
            w = wide - 38;
            y = start + 8;
            first = true;
            switch (page) {
                case GENERAL -> general();
                case MODES -> modes();
                case PARTY -> party();
                case MIRIA -> miria();
                case HISTORY -> history();
                case HELPERS -> helpers();
                case HUDS -> huds();
                case LOOKS -> looks();
                case SKYBLOCK -> skyblock();
                case CRITTERS -> critters(t("O que o filtro das marcas alcança. Apagada, a criatura nunca ganha marca.", "What the mark filter reaches. Unlit, the critter never gets a mark."), "mode", n -> shown(n) != CritterMarks.NEVER,
                        n -> show(n, shown(n) == CritterMarks.NEVER ? CritterMarks.FILTER : CritterMarks.NEVER));
                case PAID -> critters(t("Quais contam entre as dez que mais rendem, nas marcas e no painel.", "Which ones count among the ten most profitable, in marks and in the HUD."), "paid", n -> !style().notPaid.contains(n), n -> flip(style().notPaid, n));
                case ALWAYS -> critters(t("Estas ficam marcadas mesmo sem faltar nenhuma.", "These stay marked even when none is needed."), "always", n -> shown(n) == CritterMarks.ALWAYS,
                        n -> show(n, shown(n) == CritterMarks.ALWAYS ? CritterMarks.FILTER : CritterMarks.ALWAYS));
                case DROPS -> drops();
                case RESET -> reset();
                default -> { }
            }
            return y - start + 8;
        });
    }

    // ---- as linhas

    private void group(String name) {
        if (!first) y += 8;
        first = false;
        s.k.text(name, x, y, Kit.TEXT, 9.5F, true);
        y += 17;
    }

    private void about(String text) { if (!text.isEmpty()) y += s.k.paragraph(text, x, y, w - 34, Kit.FAINT, 8, false) + 2; }

    private void on(String id, String name, String detail, boolean on, Runnable act) {
        first = false;
        s.k.label(name, x, y, w - 28, on ? Kit.TEXT : Kit.SOFT, 8.5F, false);
        s.toggle(id, x + w - 20, y - 1, on, Zone.LIST, () -> save(act));
        y += 12;
        about(detail);
        y += 5;
    }

    private void pick(String id, String name, String detail, String[] names, int now, IntConsumer act) {
        first = false;
        s.k.label(name, x, y, w, Kit.TEXT, 8.5F, false);
        y += 12;
        about(detail);
        String[] ids = new String[names.length];
        for (int i = 0; i < ids.length; i++) ids[i] = id + ":" + i;
        s.chooser(ids, names, now, -1, x, y, w, Zone.LIST, n -> save(() -> act.accept(n)));
        y += 25;
    }

    private void slide(String id, String name, double least, double most, double step, double now, DoubleFunction<String> show, DoubleConsumer set) {
        first = false;
        y += s.slider(id, name, least, most, step, now, show, x, y, w, v -> save(() -> set.accept(v))) + 5;
    }

    private void write(String id, String name, String detail, String value, String empty, Consumer<String> set) {
        first = false;
        s.k.label(name, x, y, w, Kit.TEXT, 8.5F, false);
        y += 12;
        about(detail);
        s.field(id, value, empty, x, y, w, Zone.LIST, false, 80, v -> save(() -> set.accept(v)));
        y += 24;
    }

    private void press(String id, String name, String detail, String button, Tone tone, Runnable act) {
        first = false;
        float wide = s.buttonWidth(button, tone);
        s.k.label(name, x, y + 2, w - wide - 10, Kit.TEXT, 8.5F, false);
        s.button(id, button, x + w - wide, y - 2, w, Zone.LIST, tone, act);
        y += 16;
        about(detail);
        y += 5;
    }

    private void warn(String id, String pt, String en, boolean on, Runnable act) {
        on(id, t(pt, en), t("Contra as regras do Hypixel: pode dar ban. Você assume o risco.", "Against Hypixel rules: it can get you banned. At your own risk."), on, act);
    }

    private void adjust(String panel) { press("adjust:" + panel, t("Aparência, lugar e tamanho", "Appearance, position and size"), "", t("Ajustar", "Edit"), Tone.QUIET, () -> Minecraft.getInstance().gui.setScreen(new HudEditor(s, panel))); }

    private static String percent(double v) { return Math.round(v) + "%"; }

    private static String ticks(double v) { return Math.round(v) + ""; }

    // ---- as categorias

    private void general() {
        Config c = c();
        group(t("Modo", "Mode"));
        pick("mode", t("O que conta como completo", "What counts as complete"), t("Unique: uma de cada. Full Clear: todas. Sparkling: as que o grupo ainda não tem brilhantes.", "Unique: one of each. Full Clear: all of them. Sparkling: the ones your party has no sparkling of."),
                new String[] {"Unique", "Full Clear", "Sparkling"}, c.safariMode, n -> c.safariMode = n);
        group(t("Comandos", "Command help"));
        about(t("/safari unique, full ou sparkling troca o modo, e /safari sozinho passa para o próximo. ajustes abre esta tela; historico, marcas, avisos, festa, importar e grupo vão direto à parte.",
                "/safari unique, full or sparkling changes the mode, and /safari alone goes to the next one. settings opens this screen; history, marks, alerts, celebration, import and party go straight there."));
        y += 5;
        press("hud:move", t("Mover e redimensionar painéis", "Move and resize HUDs"), t("Arraste para mover; role para mudar o tamanho.", "Drag HUDs to move them; scroll to resize them."), t("Abrir", "Open"), Tone.QUIET,
                () -> Minecraft.getInstance().gui.setScreen(new HudEditor(s)));
    }

    private void modes() {
        SafariStyle st = style();
        String paid = t("Marca também as dez que mais rendem, com as paredes e os montes delas.", "Also highlight the ten most profitable critters, including their walls and mounds.");
        for (Mode m : Mode.values()) {
            group(m == Mode.UNIQUE ? t("Modo Unique", "Unique mode") : m == Mode.FULL ? t("Modo Full Clear", "Full clear mode") : t("Modo Sparkling", "Sparkling mode"));
            String id = "modes:" + id(m);
            if (m == Mode.SPARKLING) on(id + ":scan", t("Conferir todas as fáceis", "Check all scannable critters"), t("Mostra nas marcas e no painel as fáceis de conferir, mesmo que o grupo já tenha a sparkling delas.",
                    "Show easy-to-scan critters in ESP and the missing panel, even if the party already has their sparkling variant."), st.scanAll, () -> st.scanAll = !st.scanAll);
            on(id + ":critters", t("Esconder marcas de criaturas", "Hide critter ESP"), "", st.noCritters.contains(m), () -> { if (!st.noCritters.remove(m)) st.noCritters.add(m); });
            on(id + ":drops", t("Esconder marcas do chão", "Hide floor-drop ESP"), "", st.noDrops.contains(m), () -> { if (!st.noDrops.remove(m)) st.noDrops.add(m); });
            if (m != Mode.FULL) on(id + ":paid", t("Marcar as que rendem", "Profitable critter ESP"), paid, !st.noPaid.contains(m), () -> { if (!st.noPaid.remove(m)) st.noPaid.add(m); });
        }
        group(t("Conferências de sparkling", "Sparkling Checks Options"));
        about(t("No Unique, escolha quais continuam pedindo uma olhada depois da primeira captura. Para partidas mais rápidas, deixe as outras desligadas. O fd, hd e cd automático segue a sua escolha.",
                "In Unique mode, enable checks for critters your party asks you to check for sparkling. For faster runs, leave the other checks off and catch one of each critter. Automatic biome reports (fd, hd, cd) follow your selected checks."));
        y += 4;
        for (String one : SafariStyle.open()) on("check:" + id(one), one, "", st.checks.contains(one), () -> { if (!st.checks.remove(one)) st.checks.add(one); });
        on("extra", t("Mostrar o que falta conferir com o bioma completo", "Show remaining Sparkling checks after biome completion"), "", c().safariExtra, () -> c().safariExtra = !c().safariExtra);
    }

    private void party() {
        Config c = c();
        SafariStyle st = style();
        on("party:join", t("Botão de quem entra no grupo", "Show party join lookup buttons"), t("Ao entrar alguém, um botão no chat mostra os tickets e as sparklings da pessoa. Só você vê.", "Show a clickable button when a player joins your party. Results appear in your chat."), c.safariJoin,
                () -> c.safariJoin = !c.safariJoin);
        press("party:order", t("Ordem dos biomas", "Biome Hotspot Preferences"), t("Desempata quando duas pessoas têm o mesmo hotspot e o mesmo número de vitórias.", "Rank the biomes to break ties between players with the same hotspot and win count."), t("Abrir", "Open"), Tone.QUIET,
                () -> s.go(Page.GROUP));
        on("party:hotspot", t("Escrever o meu hotspot na party", "Announce my hotspot in party chat"), t("Com ele, o PaivaSky dos outros faz a mesma divisão.", "With it, everyone's PaivaSky makes the same split."), c.safariHotspotTell, () -> c.safariHotspotTell = !c.safariHotspotTell);
        on("tell:hotspots", t("Escrever a divisão inteira na party", "Announce all Hotspot assignments in party chat"), t("Como líder, manda o bioma de cada um no chat da party.", "As party leader, send each finalized assignment in party chat, including your own."), c.safariHotspotAll,
                () -> c.safariHotspotAll = !c.safariHotspotAll);
        on("tell:done", t("Avisar bioma completo", "Announce biome completion"), t("Manda fd, cd, id ou hd na party quando um bioma fica completo.", "Send fd, cd, id or hd in party chat when a biome is complete."), c.safariDoneTell, () -> c.safariDoneTell = !c.safariDoneTell);
        on("tell:start", t("Avisar os itens do começo", "Announce starting quest items"), t("Conta ao grupo o que você trouxe e ainda precisa usar.", "Tell the party which quest items you started with and remind you to use them."), c.safariStartTell, () -> c.safariStartTell = !c.safariStartTell);
        on("party:ask", t("Responder aos comandos do grupo", "Respond to party commands"), t("Responde a !since, !profit, !pb e aos outros.", "Answer party commands such as !since and !profit."), c.safariAsk, () -> c.safariAsk = !c.safariAsk);
        on("party:pause", t("Respeitar o !dt", "Respect !dt requests"), t("Segura a entrada no Safari quando alguém pede uma pausa. Segure Shift para passar.", "Pause Safari entry when a party member requests downtime. Hold Shift to bypass."), c.safariPause, () -> c.safariPause = !c.safariPause);
        group(t("Recordes no seu chat", "Local PB messages"));
        on("best:on", t("Mostrar tempos e recordes", "Show personal best messages"), t("Escolha quais aparecem no seu chat.", "Choose which personal best messages appear in your chat."), c.safariBests, () -> c.safariBests = !c.safariBests);
        for (Best b : Best.values()) on("best:" + id(b.name()), b.label(), "", !st.noBests.contains(b), () -> { if (!st.noBests.remove(b)) st.noBests.add(b); });
    }

    private void miria() {
        Config c = c();
        SafariStyle st = style();
        pick("miria:target", t("Ticket que eu quero", "Ticket target"), t("O Basic pede Uncommon; o First-Class pede Legendary.", "Basic requires Uncommon; First-Class requires Legendary."), new String[] {"Basic", "First-Class"}, c.miriaBest ? 1 : 0, n -> c.miriaBest = n == 1);
        on("tell:ticket", t("Avisar que o ticket está garantido", "Announce ticket earned"), t("Manda a sua mensagem na party quando você chega à faixa.", "Send your ticket message in party chat when you reach the target bracket."), c.safariTicketTell, () -> c.safariTicketTell = !c.safariTicketTell);
        write("tell:ticket:text", t("Mensagem do ticket", "Ticket earned message"), t("Cada ticket guarda a própria mensagem.", "Each ticket target keeps its own message."), c.miriaBest ? c.safariTicketBest : c.safariTicketText, c.miriaBest ? "First-Class Ticket earned!" : "Ticket earned!",
                v -> { if (c.miriaBest) c.safariTicketBest = v; else c.safariTicketText = v; });
        on("miria:track", t("Acompanhar o concurso", "Track Miria's contest"), t("Os seus pontos, a faixa e o ticket.", "Track your score, bracket and ticket progress."), c.miria, () -> c.miria = !c.miria);
        on("miria:hold", t("Esperar o ticket de todos", "Party contest entry guard"), t("Como líder, avisa o grupo no começo e espera cada um dizer que tem o ticket antes de você entrar. Shift passa por cima neste concurso.",
                "As party leader, wait for everyone to confirm their ticket in chat before entering Safari. Hold Shift to bypass for this contest."), c.safariContestHold, () -> c.safariContestHold = !c.safariContestHold);
        on("miria:hives", t("Feixes nas colmeias", "Honeyhive beacons"), t("Marca as colmeias prontas até você garantir o ticket.", "Mark ready hives until you reach your ticket target."), c.hives, () -> c.hives = !c.hives);
        group(t("Avisos do concurso", "Contest warnings"));
        on("miria:alerts", t("Avisos ligados", "Enable warnings"), "", c.miriaAlerts, () -> c.miriaAlerts = !c.miriaAlerts);
        for (Notice n : List.of(Notice.FIVE, Notice.THREE, Notice.ONE)) on("warn:" + id(n.name()), n.label(), "", !st.look(n).off, () -> st.change(n, l -> l.off = !l.off));
        press("miria:look", t("Texto, som e volume de cada um", "Text, sound and volume of each"), "", t("Abrir", "Open"), Tone.QUIET, () -> s.notice(Notice.THREE));
    }

    private void history() {
        Config c = c();
        press("history:open", t("Abrir o histórico", "Open history"), "", t("Abrir", "Open"), Tone.PRIMARY, () -> s.go(Page.RUNS));
        press("history:import", t("Importar dos logs", "Import history from logs"), t("Lê os logs desta instância e recupera partidas e sparklings que faltam na sua conta. Nada sai do PC.", "Reads this instance's logs and recovers missing runs and sparkling catches for your account. Nothing leaves your PC."),
                t("Importar", "Import"), Tone.QUIET, () -> {
                    s.go(Page.RUNS);
                    SafariKeeper.read(List.of());
                });
        on("history:keep", t("Guardar o histórico", "Keep history"), t("Partidas, lucro e recordes da conta que você está usando.", "Runs, profit and records of the account you are using."), c.safariBook, () -> c.safariBook = !c.safariBook);
        on("history:instant", t("Usar o preço de venda na hora", "Use instant-sell prices"), t("Calcula o lucro pela venda na hora, e não pelo anúncio.", "Value run profits at instant-sell prices instead of sell-offer prices."), c.safariInstant, () -> c.safariInstant = !c.safariInstant);
        on("history:awards", t("Conquistas", "Achievements"), t("Acompanha e abre as conquistas do Safari.", "Track and unlock Safari achievements."), c.safariAwards, () -> c.safariAwards = !c.safariAwards);
        on("history:sound", t("Som das conquistas", "Achievement sounds"), "", style().awardSound, () -> style().awardSound = !style().awardSound);
        on("tell:award", t("Contar as conquistas à party", "Announce achievements to party"), t("Escreve no chat da party a conquista que você abriu.", "Share unlocked achievements in party chat."), c.safariAwardTell, () -> c.safariAwardTell = !c.safariAwardTell);
    }

    private void helpers() {
        Config c = c();
        group(t("Espera para entrar de novo", "Safari re-entry cooldown"));
        on("help:wait", t("Ligado", "Enabled"), t("Mostra os 30 segundos depois de uma entrada negada.", "Show the 30-second wait after a failed attempt to rejoin the instance."), c.safariWait, () -> c.safariWait = !c.safariWait);
        adjust("safariespera");
        group(t("Entrada no Safari", "Safari entry"));
        on("help:guard", t("Esperar o grupo antes de entrar", "Wait for party before entry"), t("Segura o seu clique enquanto falta alguém do grupo. Shift passa por cima.", "Block entry while party members are missing. Hold Shift to bypass."), c.safariGuard, () -> c.safariGuard = !c.safariGuard);
        group(t("Sparklings", "Sparkling detection and alerts"));
        on("spark:count", t("Contar quantas já vieram", "Include sparkling catch count"), t("Escreve na party o total de capturas daquela sparkling.", "Show the total recorded catches of that sparkling critter in party chat."), c.safariCountTell, () -> c.safariCountTell = !c.safariCountTell);
        on("spark:feast", t("Comemorar uma sparkling nova", "Unique sparkling catch alert"), t("Quando você pega uma que ainda não tinha.", "Celebrate when you catch a sparkling type you did not already have."), c.safariFeast, () -> c.safariFeast = !c.safariFeast);
        on("spark:again", t("Comemorar também as repetidas", "Celebrate duplicate sparklings"), t("Toca a festa mesmo nas que você já tem.", "Also play the catch celebration for sparkling types you already have."), style().feastAlways, () -> style().feastAlways = !style().feastAlways);
        press("spark:style", t("Estilo da comemoração", "Celebration style"), t("Escolha um dos 41 estilos ou monte o seu, com efeitos, texto e música.", "Pick one of the 41 styles, or mix effects, text, and music, then preview or save your design."), t("Abrir", "Open"), Tone.QUIET, () -> s.go(Page.FEAST));
        on("spark:near", t("Painel de sparklings por perto", "Detect nearby sparklings"), t("Procura as sparklings à vista no seu bioma.", "Look for sparkling critters in sight in your biome."), c.safariSparkPanel, () -> c.safariSparkPanel = !c.safariSparkPanel);
        adjust("safaribrilho");
        on("spark:alert", t("Aviso quando aparecer uma", "Show sparkling detection alert"), "", c.safariSpark, () -> c.safariSpark = !c.safariSpark);
        press("spark:look", t("Texto, cor, som e volume do aviso", "Detection alert appearance and sound"), "", t("Abrir", "Open"), Tone.QUIET, () -> s.notice(Notice.SPARKLING));
        on("spark:tell", t("Contar à party", "Announce sparklings to party"), t("Manda o lugar no chat da party.", "Share detected sparklings in party chat."), c.safariSparkTell, () -> c.safariSparkTell = !c.safariSparkTell);
        group(t("Captura", "Capture tools"));
        on("cap:back", t("Marcar onde ela volta", "Recatch waypoint"), t("O lugar da captura, para achar a criatura se ela escapar.", "Mark where your capsule caught a critter so you can find it again if it escapes."), c.safariRecatch, () -> c.safariRecatch = !c.safariRecatch);
        on("cap:bed", t("Clique esquerdo sai da cama do Gazer", "Left-click to leave Gazer beds"), t("Na tela de dormir do Haunted.", "Left-click the sleep screen in Haunted to get out of bed."), c.gazerBed, () -> c.gazerBed = !c.gazerBed);
        on("cap:doom", t("Hora de jogar a cápsula no Doomspiral", "Doomspiral throw timer"), t("Mostra quando jogar, com ele a até 10 blocos.", "Show when to throw a capsule while within 10 blocks of Doomspiral."), c.doomThrow, () -> c.doomThrow = !c.doomThrow);
        slide("cap:delay", t("Quanto ele demora a sair (ticks)", "Doomspiral emergence delay (ticks)"), 1, 600, 1, c.doomDelay, SafariOptions::ticks, v -> c.doomDelay = (int) v);
        slide("cap:lead", t("Jogar antes (ticks)", "Throw early by (ticks)"), 0, 40, 1, c.doomLead, SafariOptions::ticks, v -> c.doomLead = (int) v);
        adjust("doom");
        on("cap:path", t("Caminho da cápsula", "Capsule trajectory guide"), t("Mostra por onde ela vai. Funciona melhor sem o balanço da câmera.", "Preview your capsule's flight path. Works best with view bobbing off."), c.capsulePath, () -> c.capsulePath = !c.capsulePath);
        slide("cap:width", t("Grossura da linha", "Guide line width"), 1, 5, 1, c.capsuleWidth, Sheet::number, v -> c.capsuleWidth = v);
        boolean through = c.mark(MarkStyle.Kind.CAPSULE).behind > 0;
        on("cap:through", t("Ver a linha através dos blocos", "Show guide through blocks"), "", through, () -> c.markToChange(MarkStyle.Kind.CAPSULE).behind = through ? 0 : 0.6);
        if (Edition.FULL) {
            group(t("Companheiros", "Party visibility"));
            warn("mates:on", "Ver os companheiros através das paredes", "Highlight teammates", c.safariMates, () -> c.safariMates = !c.safariMates);
            MarkStyle mate = c.mark(MarkStyle.Kind.MATE);
            on("mates:names", t("Nome em cima de cada um", "Show teammate names"), "", mate.name, () -> c.markToChange(MarkStyle.Kind.MATE).name = !mate.name);
            colors("mates:color", t("Cor", "Highlight color"), mate.color, Colors.MOON, rgb -> c.markToChange(MarkStyle.Kind.MATE).color = rgb);
            slide("mates:size", t("Tamanho do nome", "Name text scale"), 0.5, 4, 0.25, mate.letters, v -> Sheet.number(v) + "x", v -> c.markToChange(MarkStyle.Kind.MATE).letters = v);
        }
        group(t("Tela limpa", "Visual cleanup"));
        if (Edition.FULL) {
            on("clean:water", t("Água clara", "Clear water"), t("Usa as opacidades abaixo no Safari: 0% some, 100% é a água normal.", "Apply the water opacity settings below in Safari. 0% is invisible; 100% is solid."), c.safariWater, () -> c.safariWater = !c.safariWater);
            slide("water:forest", "Forest", 0, 100, 1, c.waterForest, SafariOptions::percent, v -> c.waterForest = (int) v);
            slide("water:cavern", "Cavern", 0, 100, 1, c.waterCavern, SafariOptions::percent, v -> c.waterCavern = (int) v);
            slide("water:icy", "Icy", 0, 100, 1, c.waterIcy, SafariOptions::percent, v -> c.waterIcy = (int) v);
            slide("water:haunted", "Haunted", 0, 100, 1, c.waterHaunted, SafariOptions::percent, v -> c.waterHaunted = (int) v);
        }
        on("clean:chat", t("Esconder o chat do Safari", "Hide Safari chat"), "", c.safariChat, () -> c.safariChat = !c.safariChat);
        press("clean:kinds", t("Quais mensagens somem", "Hide chat toggles"), t("Escolha o que o servidor escreve e você não quer ver.", "Choose which server messages to hide when Hide Safari chat is on."), t("Abrir", "Open"), Tone.QUIET, () -> s.go(Page.CHAT));
        on("clean:ground", t("Esconder cápsulas no chão", "Hide grounded capsules"), "", c.safariGround, () -> c.safariGround = !c.safariGround);
        on("clean:flying", t("Esconder cápsulas perto da câmera", "Hide nearby flying capsules"), t("As que estão a menos da distância abaixo.", "Hide capsules within the camera distance below."), c.safariFlying, () -> c.safariFlying = !c.safariFlying);
        slide("clean:near", t("Distância (blocos)", "Capsule hiding distance (blocks)"), 0.5, 6, 0.5, c.capsuleNear, Sheet::number, v -> c.capsuleNear = v);
        on("clean:paintings", t("Esconder os quadros do Haunted", "Hide Haunted paintings"), "", c.safariPaintings, () -> c.safariPaintings = !c.safariPaintings);
        on("clean:frost", t("Tirar o gelo da tela", "Hide Icy frost overlay"), t("A borda congelada do bioma Icy.", "Hide the freezing vignette in the Icy Biome."), c.safariFrost, () -> c.safariFrost = !c.safariFrost);
        on("clean:dark", t("Tirar a escuridão do Safari", "Remove Safari darkness"), t("A que alguns encontros do Haunted dão.", "Remove darkness from Haunted encounters."), c.safariDark, () -> c.safariDark = !c.safariDark);
        group(t("Sorteio", "Gambling"));
        on("doom:reel", "Doomspiral Gambling", t("O sorteio do Doomspiral quando o ritual começa a até 15 blocos.", "Play the Doomspiral lottery when the ritual starts within 15 blocks."), c.doomReel, () -> c.doomReel = !c.doomReel);
        group(t("Só do PaivaSky", "Only in PaivaSky"));
        on("ours:tries", t("Cápsulas por captura", "Capsules per catch"), t("Diz quantas a captura levou, quando foi mais de uma.", "Tells how many the catch took, when more than one."), c.safariTries, () -> c.safariTries = !c.safariTries);
        on("ours:candle", t("Destacar a vela certa", "Highlight the right candle"), t("Com o Soothing Incense na mão.", "While you hold Soothing Incense."), c.safariCandle, () -> c.safariCandle = !c.safariCandle);
        on("ours:invite", t("Quem convidar", "Who to invite"), t("Um botão por amigo que ainda quer a sparkling à vista.", "One button per friend who still wants the sparkling in sight."), c.safariInvite, () -> c.safariInvite = !c.safariInvite);
        if (Edition.FULL) warn("ours:hideyho", "Mostrar onde o Hideyho está", "Show where the Hideyho is", c.hideyhoSpot, () -> c.hideyhoSpot = !c.hideyhoSpot);
    }

    private void huds() {
        Config c = c();
        SafariStyle st = style();
        pick("where", t("Onde os painéis aparecem", "Show Safari HUDs"), t("Vale para todos os painéis do Safari.", "Choose where to display the Safari tracking panels."), new String[] {t("Só no Safari", "Only in Safari"), t("Safari e entrada", "Safari and entrance"), t("Sempre", "Everywhere")}, st.where,
                n -> st.where = n);
        panel("safarihotspot", t("Hotspots do grupo", "Hotspot assignments"), t("O hotspot, o bioma de cada um e as vitórias.", "Show party hotspots and assigned biomes."), c.safariHotspot, () -> c.safariHotspot = !c.safariHotspot);
        on("hud:all", t("Mostrar o grupo todo", "Show all party members"), t("Desligado, mostra só o seu.", "Turn off to show only your own assignment."), st.allHotspots, () -> st.allHotspots = !st.allHotspots);
        panel("safari", t("Progresso da partida", "Run progress"), t("O total, cada bioma, o tempo e o lucro.", "Track overall and per-biome completion, time and profit."), c.safari, () -> c.safari = !c.safari);
        on("hud:tracks", t("Barras de progresso", "Show progress bars"), t("A barra ao lado de cada número.", "Show the graphical bars beside the progress counts."), st.tracks, () -> st.tracks = !st.tracks);
        String[] ways = {t("Barra e número", "Bar and count"), t("Só o número", "Count only"), t("Escondida", "Hidden")};
        pick("row:all", t("Progresso total", "Overall progress"), "", ways, st.progress.getOrDefault("ALL", 0), n -> row("ALL", n));
        for (Biome b : Biome.values()) pick("row:" + id(b.name()), b.label, "", ways, st.progress.getOrDefault(b.name(), 0), n -> row(b.name(), n));
        on("hud:profit", t("Mostrar o lucro", "Show profit"), t("A conta dos shards, das penas e da essence.", "Show estimated profit from shards, feathers and essence."), st.showProfit, () -> st.showProfit = !st.showProfit);
        on("hud:hotspot", t("Mostrar o hotspot", "Show hotspot"), t("O que o Hypixel deu a você nesta partida.", "Show the hotspot Hypixel gave you for this run."), st.showHotspot, () -> st.showHotspot = !st.showHotspot);
        panel("safaritempos", t("Tempos dos biomas", "Safari splits"), t("Quando cada bioma ficou completo, no Unique e no Full Clear.", "Show when each biome was completed in Unique and Full Clear runs."), c.safariSplits, () -> c.safariSplits = !c.safariSplits);
        pick("clock", t("Formato do tempo", "Time format"), "", new String[] {"1:48.150", "1:48.15", "1:48.1", "1:48"}, 3 - st.decimals, n -> st.decimals = 3 - n);
        on("clock:session", t("Números da sessão", "Show session stats"), t("Tempo médio, partidas e sparklings de agora.", "Show average run time, run count and credited sparklings for the current session."), st.session, () -> st.session = !st.session);
        panel("safarifalta", t("Criaturas que faltam", "Missing critters"), t("As que o modo de agora ainda pede.", "Show critters still needed for the current mode."), c.safariMissing, () -> c.safariMissing = !c.safariMissing);
        panel("safariscrappy", t("Lugares dos armadillos", "Armadillo Locator"), t("Onde cada armadillo foi visto na Cavern, no Full Clear.", "Show detected Armadillo spots in the Cavern."), c.safariScrappy, () -> c.safariScrappy = !c.safariScrappy);
        on("hud:armadillo", t("Mostrar também no Unique", "Show in Unique"), t("Os lugares na Cavern também nas partidas Unique.", "Show the locator in the Cavern during Unique runs."), st.armadilloUnique, () -> st.armadilloUnique = !st.armadilloUnique);
        panel("safaripaga", t("Criaturas que rendem", "Profitable critters"), t("Das dez que mais rendem, as do seu bioma e quantas ainda dá para pegar. Só no Unique e no Sparkling.", "Show the current biome's ten most profitable critters and captures remaining. Unique and Sparkling modes only."), c.safariPaid,
                () -> c.safariPaid = !c.safariPaid);
        group(t("Recursos completos", "Lake cleared alert"));
        on("hud:lake", t("Avisar lago, gemas, comida, moedas e incenso", "Alert for the lake, gems, food, coins and incense"), t("No lago: um Tepid, um Nozzlenose e um Mantis Shrimp; no Full Clear, todos.", "Catch one Tepid, Nozzlenose and Mantis Shrimp in Unique or Sparkling mode. In Full Clear, catch them all."), c.safariReady,
                () -> c.safariReady = !c.safariReady);
        panel("safariobj", t("Objetivos do bioma", "Biome objectives"), t("Comida, ninhos, montes e o resto do que falta fazer.", "Track food, nests, mounds and other remaining biome tasks."), c.safariGoals, () -> c.safariGoals = !c.safariGoals);
        on("goal:catch", t("Lembrete de captura", "Show capture reminder"), t("A linha Capturar todas enquanto falta alguma.", "Show the Capture all uniques or Capture all critters line while captures are missing."), st.remindCatch, () -> st.remindCatch = !st.remindCatch);
        on("goal:sparkling", t("Lembrete de sparkling", "Show sparkling-check reminder"), t("Enquanto ainda há o que conferir.", "Show a reminder while sparkling checks are still needed."), st.remindSparkling, () -> st.remindSparkling = !st.remindSparkling);
        for (Goal g : Goal.values()) on("goal:" + id(g.name()), goal(g), "", !st.noGoals.contains(g), () -> { if (!st.noGoals.remove(g)) st.noGoals.add(g); });
        panel("safaricapturas", t("Capturas do bioma", "Biome captures"), t("Quantas de cada criatura e as já conferidas.", "Show capture counts and completion checks for each critter."), c.safariCaptures, () -> c.safariCaptures = !c.safariCaptures);
        on("hud:mounds", t("Números dos montes", "Show mound stats"), "", st.moundStats, () -> st.moundStats = !st.moundStats);
        panel("miria", t("Concurso da Miria", "Miria's contest"), t("O tempo, o ticket e, se quiser, a faixa e os pontos.", "Show contest time, ticket progress and optional bracket and score rows."), c.miria, () -> c.miria = !c.miria);
        on("hud:bracket", t("Mostrar a faixa", "Show bracket"), "", st.bracket, () -> st.bracket = !st.bracket);
        on("hud:score", t("Mostrar os pontos", "Show score"), "", st.score, () -> st.score = !st.score);
    }

    private void panel(String panel, String name, String detail, boolean on, Runnable act) {
        group(name);
        on("panel:" + panel, t("Mostrar o painel", "Enable HUD"), detail, on, act);
        adjust(panel);
    }

    private static void row(String key, int way) {
        if (way == 0) style().progress.remove(key);
        else style().progress.put(key, way);
    }

    private static String goal(Goal g) {
        return switch (g) {
            case STARTING -> t("Itens do começo", "Starting items");
            case WUMPA -> "Wumpa";
            case NESTS -> t("Ninhos de abelha", "Bee nests");
            case FOOD -> t("Comida de ave que falta", "Bird food left");
            case FOODS -> t("Cada comida de ave", "Each bird food");
            case FEEDER -> t("O que está no comedouro", "Food in the birdfeeder");
            case BIRDS -> t("Aves à espera", "Birds waiting");
            case PODIUMS -> t("Gemas no pódio", "Podium gems");
            case WALLS -> t("Paredes do Snoozle", "Snoozle walls");
            case MOUNDS -> t("Montes", "Mounds");
            case COINS -> t("Moedas do Gimmiegold", "Gimmiegold coins");
            case GAZERS -> t("Gazers que faltam", "Gazers left");
            case CONFIRM -> t("O que falta confirmar", "What is left to confirm");
            case COMPLETE -> t("Bioma completo", "Biome complete");
        };
    }

    private void looks() {
        on("looks:rims", t("Borda na cor do bioma", "Match HUD borders to biome"), t("A borda dos painéis do Safari segue o bioma em que você está.", "The border of the Safari HUDs follows the biome you are in."), style().biomeRims, () -> style().biomeRims = !style().biomeRims);
        on("looks:bar", t("Barra de tempo nos avisos", "Countdown bar in banners"), "", style().bars, () -> style().bars = !style().bars);
        group(t("Aparência de cada painel", "Appearance of each HUD"));
        about(t("Cor, fundo, borda, opacidade, letras, tamanho e lugar.", "Color, background, border, opacity, text, size and position."));
        y += 4;
        for (String id : PANELS) {
            String name = Hud.named(id);
            if (!name.isEmpty()) press("looks:" + id, name, "", t("Ajustar", "Edit"), Tone.QUIET, () -> Minecraft.getInstance().gui.setScreen(new HudEditor(s, id)));
        }
    }

    private void skyblock() {
        Config c = c();
        on("sky:sale", t("Como vender os shards do Safari", "Shard sale guidance"), t("Compara anúncio, venda na hora e reciclagem.", "Compare sell offers, instant sales and salvaging for Safari shards."), c.shardSale, () -> c.shardSale = !c.shardSale);
        on("sky:over", t("Níveis além do máximo", "Skill overflow levels"), t("No menu de skills, mostra o nível que passou do limite.", "Show levels beyond the normal skill cap in Skills menu tooltips."), c.skillOver, () -> c.skillOver = !c.skillOver);
        on("sky:overchat", t("Aviso de nível além do máximo", "Overflow level-up messages"), t("Uma linha no chat quando você sobe um deles.", "Show a chat message when you gain an overflow skill level."), c.skillOverChat, () -> c.skillOverChat = !c.skillOverChat);
        on("sky:numbers", t("Níveis em números", "Use numbers for skill levels"), t("Mostra 61 em vez de LXI.", "Show 61 instead of LXI."), c.skillNumbers, () -> c.skillNumbers = !c.skillNumbers);
        on("sky:box", t("Valor da Hunting Box", "Hunting Box value"), t("Soma o valor dos shards nas páginas que você abriu.", "Estimate the total value of shards on the pages you have opened."), c.boxValue, () -> c.boxValue = !c.boxValue);
        on("sky:cube", t("Espera do Ubik's Cube", "Ubik's Cube Cooldown"), t("Quando dá para jogar Split or Steal de novo no Rift.", "Show when you can play Split or Steal again in the Rift."), c.smallTimers, () -> c.smallTimers = !c.smallTimers);
        on("sky:leaf", t("Ajuda do Phantomleaf", "Phantomleaf solver"), t("Fique parado até ouvir duas notas. Ande quando ficar amarelo.", "Stand still to hear two notes. Move when the indicator turns yellow."), c.phantomleaf, () -> c.phantomleaf = !c.phantomleaf);
    }

    // ---- as listas

    private static int shown(String name) { return CritterMarks.pick(c(), name); }

    private static void show(String name, int way) {
        save(() -> CritterMarks.choose(c(), name, way));
    }

    private void critters(String text, String key, java.util.function.Predicate<String> lit, Consumer<String> act) {
        about(text);
        y += 4;
        for (Biome b : Biome.values()) {
            group(b.label);
            chips(b.critters().stream().map(Critter::name).toList(), key, lit, act);
        }
    }

    private void drops() {
        about(t("Estes itens do chão ficam marcados mesmo sem precisar deles.", "These floor drops stay marked even when they are not needed."));
        y += 4;
        List<String> all = new java.util.ArrayList<>(CritterMarks.DROPS.keySet());
        all.add(CritterMarks.REWARD);
        chips(all, "always", n -> shown(n) == CritterMarks.ALWAYS, n -> show(n, shown(n) == CritterMarks.ALWAYS ? CritterMarks.FILTER : CritterMarks.ALWAYS));
    }

    private void chips(List<String> names, String key, java.util.function.Predicate<String> lit, Consumer<String> act) {
        int per = w > 380 ? 4 : 3, i = 0;
        float each = (w - (per - 1) * 4) / per;
        for (String name : names) {
            String shown = name.equals(CritterMarks.REWARD) ? "XP / Essence / Shard" : name;
            s.settings.chip(key + ":" + id(name), shown, lit.test(name), x + i % per * (each + 4), y + i / per * 18, each, Zone.LIST, () -> act.accept(name));
            i++;
        }
        y += (i + per - 1) / per * 18 + 2;
        first = false;
    }

    private void colors(String id, String name, int now, int usual, IntConsumer act) {
        s.k.text(name, x, y, Kit.TEXT, 8.5F, false);
        float at = x + w - (CritterMarks.COLORS.size() + 1) * 16 + 4;
        for (int i = -1; i < CritterMarks.COLORS.size(); i++) {
            int rgb = i < 0 ? -1 : CritterMarks.COLORS.get(i);
            String one = id + ":" + (i + 1);
            boolean over = s.hit(one, at - 1, y - 3, 15, 15, Zone.LIST, () -> save(() -> act.accept(rgb)));
            s.k.plate(at, y - 2, 12, 12, now == rgb ? Kit.TEXT : over ? Kit.SOFT : Kit.EDGE);
            s.k.plate(at + 1.5F, y - 0.5F, 9, 9, 0xFF000000 | (rgb < 0 ? usual : rgb));
            s.ring(one, at, y - 2, 12, 12);
            at += 16;
        }
        y += 19;
    }

    // ---- restaurar

    private void reset() {
        boolean asked = System.currentTimeMillis() - sure < 5000;
        press("reset:all", t("Voltar tudo do Safari ao de fábrica", "Restore default settings"), t("As opções do Safari voltam ao começo. O histórico, os recordes e o lugar dos painéis ficam.", "Restore fresh-install Safari settings. This does not reset saved Safari records or HUD positions."),
                asked ? t("Clique de novo para confirmar", "Click again to confirm") : t("Restaurar", "Restore"), asked ? Tone.PRIMARY : Tone.QUIET, () -> {
                    if (!asked) {
                        sure = System.currentTimeMillis();
                        return;
                    }
                    sure = 0;
                    c().restoreSafari();
                    c().save();
                    s.toast(t("Safari de volta ao de fábrica", "Safari is back to default"));
                });
        press("reset:off", t("Desligar tudo do Safari", "Turn off features"), t("Desliga cada função, painel e aviso. Você pode ligar uma por uma depois.", "Turn off all feature switches, including HUDs. You can turn them back on individually."), t("Desligar", "Turn off"), Tone.QUIET, () -> {
            c().quietSafari();
            c().save();
            s.toast(t("Tudo do Safari desligado", "Every Safari feature is off"));
        });
    }
}
