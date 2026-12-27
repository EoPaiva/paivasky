package com.exemplo.paivapack.chat;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.world.GameText;
import com.exemplo.paivapack.world.SkyBlock;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.network.chat.Component;

/** Junta mensagens repetidas do chat em uma só, com [1x], [2x]... no final. */
public final class CompactChat {

    /** Só junta se a última igual chegou há menos que isso. */
    private static final long WINDOW_MILLIS = 60_000;
    private static final int COUNTER_COLOR = 0xC77DFF;

    /** O chat do jogo guarda 100 mensagens; mais que isso aqui não serviria para nada. */
    private static final int MAX_RECENT = 100;

    private record Key(String text, GuiMessageSource source) { }

    private record Entry(Component shown, int repeats, long time) { }

    /** Da mais antiga para a mais nova: cada mensagem volta para o fim quando se repete. */
    private static final Map<Key, Entry> recent = new LinkedHashMap<>();

    private static final Pattern ADDED = Pattern.compile("^\\d\\d:\\d\\d  | \\[\\d+x]$");

    private CompactChat() { }

    /** O texto como chegou, sem a hora e sem o contador que o mod põe. */
    public static String bare(String shown) { return ADDED.matcher(shown).replaceAll("").strip(); }

    /** @param removeOld tira do chat a mensagem mostrada antes; false se ela não está mais lá */
    public static Component compact(Component content, GuiMessageSource source, Predicate<Component> removeOld) {
        String text = content.getString();
        content = GameText.chat(ChatHelp.swap(content));
        if (PaivaPack.config().slangHints && SkyBlock.active()) content = SlangHint.explain(content);
        if (!PaivaPack.config().compactChat) return ChatHelp.stamp(content);
        // Linhas vazias e separadores ("-----") fazem parte do visual de outras mensagens
        if (text.codePoints().noneMatch(Character::isLetterOrDigit)) return ChatHelp.stamp(content);

        long now = System.currentTimeMillis();
        Iterator<Entry> oldest = recent.values().iterator();
        while (oldest.hasNext()) {
            Entry entry = oldest.next();
            if (recent.size() < MAX_RECENT && now - entry.time <= WINDOW_MILLIS) break;
            oldest.remove();
        }

        Key key = new Key(text, source);
        Entry old = recent.remove(key);
        int repeats = old != null && removeOld.test(old.shown) ? old.repeats + 1 : 0;
        Component shown = content;
        if (repeats > 0) {
            shown = Component.empty().append(content)
                    .append(Component.literal(" [" + repeats + "x]").withColor(COUNTER_COLOR));
        }
        shown = ChatHelp.stamp(shown);
        recent.put(key, new Entry(shown, repeats, now));
        return shown;
    }
}
