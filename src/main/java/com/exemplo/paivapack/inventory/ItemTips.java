package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.core.ItemPage;
import com.exemplo.paivapack.core.Web;
import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.LoggerFactory;

/** O texto inteiro de um item, buscado uma vez quando alguém o aponta. Sai daqui só o nome do arquivo do item. */
public final class ItemTips {
    public interface Source { String get(String url) throws IOException, InterruptedException; }

    private static final String ADDRESS = "https://raw.githubusercontent.com/NotEnoughUpdates/NotEnoughUpdates-REPO/master/";
    private static final String NUMBERS = "constants/petnums.json";
    private static final int KEPT = 300;
    private static final long RETRY = 120_000;
    private static volatile Source source = url -> Web.text(url, "PaivaPack");
    /** Vazio é o arquivo que não existe lá. */
    private static final Map<String, String> texts = new LinkedHashMap<>();
    /** Já lidos: a tela pergunta de novo a cada quadro. */
    private static final Map<String, ItemPage> pages = new HashMap<>();
    private static boolean busy;
    private static long next;

    private ItemTips() { }

    /** Para os testes: outra fonte, e nada do que já foi lido. @return a que valia */
    public static Source use(Source other) {
        Source was = source;
        source = other;
        synchronized (texts) {
            texts.clear();
            next = 0;
        }
        pages.clear();
        return was;
    }

    /** @param level zero se não é um pet @return nulo enquanto não chega, ou se não há */
    public static ItemPage of(String file, int level) {
        if (file.isEmpty()) return null;
        ItemPage known = pages.get(file + "@" + level);
        if (known != null) return known;
        String text, numbers = null;
        synchronized (texts) {
            text = texts.get(file);
            if (text == null) fetch(file, "items/" + file.replace(";", "%3B") + ".json");
            else if (level > 0 && !text.isEmpty() && (numbers = texts.get(NUMBERS)) == null) fetch(NUMBERS, NUMBERS);
        }
        if (text == null || text.isEmpty() || level > 0 && numbers == null) return null;
        try {
            ItemPage page = ItemPage.read(text, file, level > 0 ? numbers : null, level);
            if (pages.size() > KEPT) pages.clear();
            pages.put(file + "@" + level, page);
            return page;
        } catch (RuntimeException e) { // veio outra coisa no lugar do item
            LoggerFactory.getLogger("PaivaPack").warn("Não entendi o texto de {}", file, e);
            synchronized (texts) { texts.put(file, ""); }
            return null;
        }
    }

    private static void fetch(String key, String path) {
        if (busy || System.currentTimeMillis() < next) return;
        busy = true;
        Source from = source;
        Thread.ofVirtual().name("PaivaPack item").start(() -> {
            String got = null;
            try {
                got = from.get(ADDRESS + path);
            } catch (Web.Refused e) {
                if (e.status == 404) got = "";
            } catch (IOException e) {
                LoggerFactory.getLogger("PaivaPack").debug("Sem o texto do item", e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                synchronized (texts) {
                    busy = false;
                    if (got == null) next = System.currentTimeMillis() + RETRY;
                    else texts.put(key, got);
                    if (texts.size() > KEPT) texts.remove(texts.keySet().stream().filter(k -> !k.equals(NUMBERS)).findFirst().orElseThrow());
                }
            }
        });
    }
}
