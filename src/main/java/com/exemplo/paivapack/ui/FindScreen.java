package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Attributes;
import com.exemplo.paivapack.core.Catalog;
import com.exemplo.paivapack.core.Finds;
import com.exemplo.paivapack.core.Finds.Asked;
import com.exemplo.paivapack.core.Finds.Thing;
import com.exemplo.paivapack.core.Input;
import com.exemplo.paivapack.core.ItemNames;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.ItemPage;
import com.exemplo.paivapack.core.Rarity;
import com.exemplo.paivapack.core.ShardEffects;
import com.exemplo.paivapack.core.SignKind;
import com.exemplo.paivapack.hud.SignHelp;
import com.exemplo.paivapack.hud.SignText;
import com.exemplo.paivapack.inventory.FindList;
import com.exemplo.paivapack.inventory.ItemTips;
import com.exemplo.paivapack.paint.Kit;
import com.exemplo.paivapack.paint.Kit.Glyph;
import com.exemplo.paivapack.world.SkyBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector2i;
import org.lwjgl.glfw.GLFW;

/**
 * A busca do Bazar e da AH, no lugar da placa ou pelo "/procurar": os itens aparecem enquanto se digita. Nada é comprado aqui; um clique só pesquisa.
 * A ideia e o jeito de responder à placa são do Skyblocker (LGPL-3.0-or-later).
 */
public final class FindScreen extends KitScreen {
    /** @param text o que vai para a busca  @param one o preço da primeira coluna, e {@code two} o da segunda  @param thing o item, ou nulo se é só um texto */
    private record Row(String text, String name, int level, int stars, String sub, int color, String one, String two, ItemStack icon, Thing thing) {
        boolean narrowed() { return level > 0 || stars > 0; }
    }

    private static final int MOST = 40;
    private static final int KEPT = 10;
    /** Passar o mouse pela lista não abre a descrição de cada um. */
    private static final long WAIT = 180;
    private static final int TIP_EDGE = 6;
    private static final int LONGEST = 60;
    private static final int[] LEVELS = {0, 1, 100, Finds.MOST_LEVEL};
    private static final float ROW = 25;
    private static final float COLUMN = 66;
    private static final int MASTER = 0xFFFF6B6B;
    /** A última escolhida no "/procurar". */
    private static boolean lastAuction;

    /** A placa que o servidor abriu, que nunca chega à tela; nula quando a busca veio de um comando. */
    private final Screen sign;
    private final Input input = new Input("", LONGEST);
    private final Scroller list = new Scroller();
    private boolean auction;
    private int level;
    private int stars;
    private Asked asked = new Asked("", 0, 0);
    private FindList.Ready ready;
    private List<Row> rows = List.of();
    private int picked = -1;
    private boolean follow;
    private boolean answered;
    /** O item embaixo do mouse neste quadro, e desde quando. */
    private Thing aimed;
    private Thing tip;
    private int tipLevel;
    private long tipFrom;
    private int tipDown;
    private int tipMost;
    /** Onde o mouse estava quando se digitou: parado, ele não está apontando nada. */
    private float stillX = -1, stillY = -1;

    /** Pelo comando. */
    public FindScreen(String typed) {
        this(null, lastAuction);
        input.type(typed);
        renew();
    }

    private FindScreen(Screen sign, boolean auction) {
        super(t("Busca", "Search"), null);
        this.sign = sign;
        this.auction = auction;
        ready = FindList.of(auction);
        renew();
    }

    /** A tela no lugar desta placa, ou a própria placa quando ela não é de pesquisa. */
    public static Screen instead(Screen opening) {
        if (!(opening instanceof SignText s) || !SkyBlock.active() || !PaivaPack.config().signFind || SignHelp.auctions() == null) return opening;
        return SignKind.of(s.paivapack$line(2), s.paivapack$line(3)) == SignKind.SEARCH ? new FindScreen(opening, SignHelp.auctions()) : opening;
    }

    // ---- o que aparece

    private int level() { return asked.level() > 0 ? asked.level() : level; }

    private int stars() { return asked.stars() > 0 ? asked.stars() : stars; }

    private List<String> history() { return auction ? PaivaPack.config().signHistory : PaivaPack.config().bazaarHistory; }

    private boolean past() { return asked.words().isEmpty(); }

    /** O texto, o nível ou os preços mudaram. */
    private void renew() {
        asked = auction ? Finds.read(input.text()) : new Asked(input.text().strip(), 0, 0);
        List<Row> all = new ArrayList<>();
        if (past()) {
            for (String old : history()) {
                Asked was = auction ? Finds.read(old) : new Asked(old, 0, 0);
                Thing thing = ready == null ? null : ready.names().get(was.words().toLowerCase(Locale.ROOT));
                boolean loose = thing != null && thing.pet() && was.level() == 0 && !old.startsWith(Finds.ONLY_PETS); // "rock" escrito à mão não é só o pet Rock
                all.add(thing == null || loose ? new Row(old, was.words(), was.level(), was.stars(), "", 0xFFFFFF, "", "", ItemStack.EMPTY, null) : row(thing, old, was.level(), was.stars()));
            }
        } else if (ready != null) {
            for (Thing thing : Finds.search(ready.finder(), asked.words(), level(), stars())) {
                if (all.size() == MOST) break;
                all.add(row(thing, Finds.write(thing, level(), stars()), thing.pet() ? Math.min(level(), thing.level()) : 0, Math.min(stars(), thing.stars())));
            }
        }
        rows = all;
        picked = Math.min(picked, all.size() - 1);
    }

    private Row row(Thing thing, String text, int level, int stars) {
        Prices prices = ready.prices();
        Catalog.Entry known = ready.catalog().get(thing.id());
        Attributes.Shard shard = Attributes.byId().get(thing.id());
        String tier = known != null ? known.tier() : shard != null ? shard.rarity() : thing.pet() ? "LEGENDARY" : "";
        Finds.Cost cost = Finds.cost(prices::buy, auction ? prices::average : prices::of, thing, level);
        return new Row(text, thing.name(), level, stars, sub(thing, level, tier, known), Rarity.soft(tier), (cost.exact() || cost.lowest() <= 0 ? "" : t("de ", "from ")) + coins(cost.lowest()), cost.exact() ? coins(cost.average()) : "", FindList.icon(thing), thing);
    }

    /** O que o item é e faz, como no jogo. Enquanto o texto inteiro não chega, vai o que a lista oficial conta. */
    private List<Component> about(Thing thing, int level) {
        int of = thing.pet() ? level > 0 ? Math.min(level, thing.level()) : thing.level() : 0;
        Catalog.Entry known = ready.catalog().get(thing.id());
        String tier = thing.pet() ? Finds.best(ready.prices()::buy, thing, level) : known != null ? known.tier() : "";
        ItemPage page = ItemTips.of(ItemPage.file(thing.id(), thing.pet(), tier), of);
        if (page == null) {
            Attributes.Shard shard = Attributes.byId().get(thing.id());
            page = shard == null ? ItemPage.plain(thing.name(), Rarity.code(tier), known) : ItemPage.shard(thing.name(), shard, ShardEffects.text(shard.id()));
        }
        return page.lines().stream().<Component>map(Component::literal).toList();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        aimed = null;
        super.extractRenderState(g, mouseX, mouseY, delta);
        if (mx != stillX || my != stillY) stillX = stillY = -1; // mexeu: daqui em diante ele aponta, mesmo se voltar ao mesmo ponto
        if (aimed != tip) {
            tip = aimed;
            tipFrom = System.currentTimeMillis();
            tipDown = tipMost = 0;
        }
        if (tip == null || !PaivaPack.config().findInfo || stillX >= 0 || System.currentTimeMillis() - tipFrom < WAIT) return;
        List<FormattedCharSequence> lines = about(tip, tipLevel).stream().map(Component::getVisualOrderText).toList();
        g.setTooltipForNextFrame(font, lines, (wide, high, x, y, tw, th) -> {
            var at = DefaultTooltipPositioner.INSTANCE.positionTooltip(wide, high, x, y, tw, th);
            tipMost = Math.max(0, th + 2 * TIP_EDGE - high);
            tipDown = Math.clamp(tipDown, 0, tipMost);
            return tipMost == 0 ? at : new Vector2i(at.x(), TIP_EDGE - tipDown);
        }, mouseX, mouseY, true);
    }

    /** Uma descrição mais alta que a tela rola no lugar da lista. */
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double across, double by) {
        if (tip == null || tipMost == 0) return super.mouseScrolled(mouseX, mouseY, across, by);
        tipDown = Math.clamp(tipDown - Math.round(by * 20), 0, tipMost);
        return true;
    }

    /** Para os testes: quanto da descrição não cabe, e quanto já rolou. */
    public int[] tall() { return new int[] {tipMost, tipDown}; }

    /** Para os testes: o que está escrito do item apontado. */
    public List<String> info() { return tip == null || ready == null || stillX >= 0 ? List.of() : about(tip, tipLevel).stream().map(Component::getString).toList(); }

    /** Abaixo de 10 mil vai o número inteiro: no Bazar, a diferença entre comprar e vender está nos centavos. */
    private static String coins(double price) { return price <= 0 ? "-" : price >= 10_000 ? Prices.format(price) : String.format(Locale.ROOT, price == Math.rint(price) ? "%,.0f" : "%,.1f", price); }

    private String sub(Thing thing, int level, String tier, Catalog.Entry known) {
        if (thing.pet()) return Finds.tiers(ready.prices()::buy, thing, level, 3);
        if (thing.id().startsWith("ENCHANTMENT_")) return t("Livro encantado", "Enchanted book");
        if (thing.id().startsWith("PET_SKIN_")) return t("Skin de pet", "Pet skin");
        String kind = ItemNames.of(tier + (known == null || known.category().isEmpty() ? "" : "_" + known.category()));
        return known == null || known.npc() <= 0 || auction ? kind : (kind.isEmpty() ? "" : kind + ", ") + t("NPC paga ", "NPC pays ") + coins(known.npc());
    }

    // ---- o que se escolhe

    /** O que o Enter procura agora: a linha marcada, o item com este nome ou, sem nenhum, o que foi escrito. */
    private String enter() {
        if (picked >= 0 && picked < rows.size()) return rows.get(picked).text;
        if (past()) return "";
        for (Row r : rows) if (r.name.equalsIgnoreCase(asked.words())) return r.narrowed() ? r.text : r.name;
        if (rows.isEmpty()) return Finds.write(new Asked(asked.words(), auction ? level() : 0, auction ? stars() : 0));
        return rows.getFirst().narrowed() ? rows.getFirst().text : asked.words(); // sem nível nem estrelas, o texto livre procura tudo, não só o pet de mesmo nome
    }

    private void choose(String text) {
        if (!text.isBlank()) {
            remember(text.strip());
            String sent = Finds.sent(text);
            if (sign instanceof SignText s) {
                String[] two = Finds.lines(sent);
                s.paivapack$write(0, two[0]);
                if (!two[1].isEmpty() || !s.paivapack$line(1).startsWith("^")) s.paivapack$write(1, two[1]);
            } else KeyCommands.send((auction ? "ahs " : "bz ") + sent);
        }
        onClose();
    }

    private void remember(String text) {
        List<String> all = history();
        all.removeIf(text::equalsIgnoreCase);
        all.addFirst(text);
        while (all.size() > KEPT) all.removeLast();
        PaivaPack.config().save();
    }

    private void forget(int at) {
        if (at < history().size()) history().remove(at);
        PaivaPack.config().save();
        picked = -1;
        renew();
    }

    /** O nível e as estrelas saem do texto e viram escolhas, para os botões valerem. */
    private void pick(int newLevel, int newStars) {
        input.selectAll();
        input.type(asked.words());
        level = newLevel;
        stars = newStars;
        renew();
    }

    /** A placa responde ao servidor do mesmo jeito que responderia se tivesse aberto: uma vez, ao sair. */
    @Override
    public void removed() {
        if (sign != null && !answered) sign.removed();
        answered = true;
    }

    @Override
    public void tick() { if (sign != null) sign.tick(); }

    // ---- o desenho

    @Override
    protected void paint() {
        FindList.Ready now = FindList.of(auction);
        if (now != ready) {
            ready = now;
            renew();
        }
        k.box(0, 0, w, h, Kit.SCRIM);
        float margin = h < 360 ? 8 : 16, wide = Math.min(w - margin * 2, 420), tall = Math.min(h - margin * 2, 350);
        float x = (float) Math.floor((w - wide) / 2), y = (float) Math.floor((h - tall) / 2) + (1 - ease("open", 1, 0)) * 8;
        k.window(x, y, wide, tall, Kit.GLASS, 1);
        k.text(auction ? t("Busca da AH", "AH search") : t("Busca do Bazar", "Bazaar search"), x + 16, y + 13, Kit.TEXT, 12.5F, true);
        boolean over = hit("close", x + wide - 28, y + 11, 18, 18, Zone.TOP, this::onClose);
        k.glyph(Glyph.CROSS, x + wide - 19, y + 20, over ? Kit.TEXT : Kit.FAINT);
        if (sign == null) chooser(new String[] {"in:bazaar", "in:auction"}, new String[] {t("Bazar", "Bazaar"), "AH"}, auction ? 1 : 0, -1, x + wide - 138, y + 11, 100, Zone.TOP, i -> {
            auction = lastAuction = i == 1;
            picked = -1;
            list.jump(0);
            ready = FindList.of(auction);
            renew();
        });
        float in = x + 16, room = wide - 32, at = y + 38;
        boolean typing = edit == null;
        field("search", input, typing, auction ? t("Nome do item. Ex.: hyperion 5* ou tiger lvl 100", "Item name. E.g. hyperion 5* or tiger lvl 100") : t("Nome do item. Ex.: sharpness 7", "Item name. E.g. sharpness 7"),
                in, at, room, 24, 24, input.text().isEmpty() ? 8 : 24, 10, Zone.SEARCH, false, () -> edit = null);
        k.glyph(Glyph.SEARCH, in + 13, at + 12, typing ? Kit.ACCENT : Kit.FAINT);
        if (!input.text().isEmpty()) {
            boolean clear = hit("search:clear", in + room - 20, at + 4, 16, 16, null, () -> {
                input.selectAll();
                input.type("");
                typed();
            });
            k.glyph(Glyph.CROSS, in + room - 12, at + 12, clear ? Kit.TEXT : Kit.FAINT);
        }
        at += 32;
        if (auction) {
            extras(in, at, room);
            at += 38;
        }
        float bottom = y + tall - 24, left = x + 8, span = wide - 16;
        k.plate(left, at, span, bottom - at, Kit.RECESS);
        head(left, at, span);
        scrolling("list", list, left, at + 18, span, bottom - at - 18, Kit.PANE, start -> rows(left, start, span));
        foot(in, bottom + 7, room);
    }

    private void extras(float x, float y, float room) {
        k.text(t("Nível do pet", "Pet level"), x, y, Kit.SOFT, 8, false);
        int now = -1;
        for (int i = 0; i < LEVELS.length; i++) if (LEVELS[i] == level()) now = i;
        chooser(new String[] {"level:0", "level:1", "level:100", "level:200"}, new String[] {t("Qualquer", "Any"), "1", "100", "200"}, now, -1, x, y + 12, 146, Zone.DETAIL, i -> pick(LEVELS[i], stars()));
        field("level:other", now < 0 ? "" + level() : "", t("outro", "other"), x + 151, y + 13.5F, 40, Zone.DETAIL, false, 3, text -> {
            String n = text.replaceAll("\\D", "");
            pick(n.isEmpty() ? 0 : Math.clamp(Integer.parseInt(n), 0, Finds.MOST_LEVEL), stars());
        });
        float step = 13, left = x + room - Finds.MOST_STARS * step;
        int on = stars(), aim = 0;
        for (int i = 1; i <= Finds.MOST_STARS; i++) {
            int n = i;
            if (hit("star:" + n, left + (n - 1) * step, y + 12, step, 18, Zone.DETAIL, () -> pick(level(), stars() == n ? 0 : n))) aim = n;
        }
        k.text(aim > 0 ? count(aim) : on > 0 ? count(on) : t("Estrelas do item", "Item stars"), left + 2, y, on > 0 || aim > 0 ? Kit.TEXT : Kit.SOFT, 8, false);
        for (int i = 1; i <= Finds.MOST_STARS; i++) {
            int color = i > 5 ? MASTER : Kit.GOLD;
            k.glyph(Glyph.STAR, left + (i - 0.5F) * step, y + 21, i <= on ? color : i <= aim ? Kit.faded(color, 0.5F) : Kit.EDGE);
        }
    }

    private static String count(int n) { return n == 1 ? t("1 estrela", "1 star") : n + t(" estrelas", " stars") + (n > 5 ? t(" (mestre)", " (master)") : ""); }

    private void head(float x, float y, float w) {
        boolean bare = auction && stars() > 0 && !past();
        k.text(past() ? t("Últimas pesquisas", "Latest searches") : t("Resultados", "Results"), x + 10, y + 6, Kit.FAINT, 8, false);
        if (rows.isEmpty()) return;
        right(auction ? bare ? t("Sem estrelas", "No stars") : t("Menor preço", "Lowest") : t("Comprar já", "Buy now"), x + w - 26 - COLUMN, y + 6, Kit.FAINT, 8, false);
        right(auction ? t("Média 3 dias", "3-day avg") : t("Vender já", "Sell now"), x + w - 26, y + 6, Kit.FAINT, 8, false);
    }

    private void right(String text, float end, float y, int color, float size, boolean bold) { k.text(text, end - k.width(text, size, bold), y, color, size, bold); }

    private float rows(float x, float top, float w) {
        if (rows.isEmpty()) {
            String say = past() ? t("O que você procurar fica guardado aqui.", "What you search for is kept here.") : ready == null ? t("Buscando a lista de itens. O Enter já funciona.", "Getting the item list. Enter already works.")
                    : t("Nenhum item com esse nome. O Enter procura assim mesmo.", "No item with that name. Enter searches anyway.");
            return 12 + k.paragraph(say, x + 10, top + 8, w - 20, Kit.SOFT, 9, false);
        }
        if (follow && picked >= 0) list.reveal(picked * ROW, (picked + 1) * ROW, 120);
        follow = false;
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            int n = i;
            float y = top + i * ROW;
            boolean over = hit("row:" + i, x + 4, y, w - 8, ROW, Zone.LIST, () -> choose(r.text));
            if (over && r.thing != null) {
                aimed = r.thing;
                tipLevel = r.level;
            }
            if (i == picked || over) k.plate(x + 4, y + 0.5F, w - 8, ROW - 1, i == picked ? Kit.SELECTED : Kit.CONTROL);
            if (!r.icon.isEmpty()) item(r.icon, x + 19, y + ROW / 2, 16);
            float text = x + 33, end = x + w - 26, space = end - 2 * COLUMN - text + (r.one.isEmpty() ? 2 * COLUMN : 6);
            float line = r.sub.isEmpty() ? y + 8 : y + 4.5F;
            String name = (r.level > 0 ? "[Lvl " + r.level + "] " : "") + r.name;
            float star = r.stars > 0 ? 52 : 0;
            float used = k.label(name, text, line, space - star, 0xFF000000 | r.color, 9, true);
            for (int s = 0; s < Math.min(r.stars, 5); s++) k.glyph(Glyph.STAR, text + used + 8 + s * 9.5F, line + 4.5F, s < r.stars - 5 ? MASTER : Kit.GOLD);
            if (!r.sub.isEmpty()) k.label(r.sub, text, y + 15, space, Kit.FAINT, 7.5F, false);
            right(r.one, end - COLUMN, y + 8, Kit.TEXT, 8.5F, false);
            right(r.two, end, y + 8, Kit.SOFT, 8.5F, false);
            if (past()) {
                boolean gone = hit("forget:" + i, x + w - 23, y + 4, 16, 17, null, () -> forget(n));
                k.glyph(Glyph.CROSS, x + w - 15, y + ROW / 2, gone ? Kit.WARN : over ? Kit.SOFT : Kit.EDGE);
            }
        }
        return rows.size() * ROW + 4;
    }

    private void foot(float x, float y, float w) {
        String will = enter(), tab = rows.isEmpty() ? "" : t("Tab: o primeiro", "Tab: the first one");
        float side = k.width(tab, 8, false);
        k.label(will.isEmpty() ? t("Setas escolhem, Enter procura, Esc volta", "Arrows pick, Enter searches, Esc goes back") : t("Enter procura: ", "Enter searches: ") + spoken(will), x, y, w - side - 12, Kit.SOFT, 8, false);
        k.text(tab, x + w - side, y, Kit.FAINT, 8, false);
    }

    /** A fonte do mod não desenha as estrelas do jogo. */
    private static String spoken(String text) {
        Asked a = Finds.read(text);
        if (text.startsWith(Finds.ONLY_PETS)) return a.words() + t(", só o pet", ", pet only");
        return a.stars() == 0 || !text.contains("✪") ? text : a.words() + ", " + count(a.stars());
    }

    // ---- teclado

    @Override
    protected Input typing() { return edit != null ? edit.input() : input; }

    @Override
    protected void typed() {
        if (edit != null) {
            super.typed();
            return;
        }
        picked = -1;
        stillX = mx;
        stillY = my;
        list.jump(0);
        renew();
    }

    private void move(int by) {
        if (rows.isEmpty()) return;
        picked = Math.clamp(picked + by, -1, rows.size() - 1);
        follow = true;
    }

    @Override
    protected Scroller main() { return list; }

    @Override
    public boolean keyPressed(KeyEvent event) {
        boolean done = event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER || event.key() == GLFW.GLFW_KEY_TAB;
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) onClose();
        else if (edit != null && done) edit = null;
        else if (event.key() == GLFW.GLFW_KEY_DOWN) move(1);
        else if (event.key() == GLFW.GLFW_KEY_UP) move(-1);
        else if (event.key() == GLFW.GLFW_KEY_TAB) {
            if (!rows.isEmpty()) choose(rows.get(Math.max(0, picked)).text);
        } else if (done) choose(enter());
        else return write(typing(), event);
        return true;
    }
}
