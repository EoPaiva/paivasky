package com.exemplo.paivapack.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Leva o histórico para uma planilha e traz o que foi guardado pelo Dungeon Run Tracker. */
public final class RunFile {
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final long LONGEST = 3 * 3_600_000L;

    private RunFile() { }

    /** Uma linha por corrida, separada por ponto e vírgula, que é o que o Excel em português abre direto. */
    public static String sheet(List<RunLog.Run> runs, ZoneId zone) {
        StringBuilder out = new StringBuilder("\uFEFFdata;andar;tempo;segundos;pontos;nota;secrets;mortes;xp;baus;custo;lucro;itens\n");
        for (RunLog.Run r : runs) {
            List<String> items = new ArrayList<>();
            r.chests.forEach(c -> c.items.forEach(i -> items.add(i.name())));
            out.append(DAY.format(Instant.ofEpochMilli(r.when).atZone(zone))).append(';').append(r.floor).append(';').append(SkyTime.clock(r.time)).append(';').append(r.time / 1000).append(';')
                    .append(r.score).append(';').append(r.floor.startsWith("K") ? "" : DungeonRun.grade(r.score)).append(';').append(Math.round(r.secrets)).append(';').append(r.deaths).append(';').append(Math.round(r.xp)).append(';')
                    .append(cell(String.join(", ", r.chests.stream().map(c -> c.chest).toList()))).append(';').append(Math.round(r.chests.stream().mapToDouble(c -> c.cost).sum())).append(';')
                    .append(Math.round(r.profit())).append(';').append(cell(String.join(", ", items))).append('\n');
        }
        return out.toString();
    }

    /** Um nome não vira fórmula nem quebra a coluna. */
    private static String cell(String text) {
        String safe = text.replaceAll("[\\p{Cntrl}\\u0085\\u2028\\u2029]", " ").strip();
        return "\"" + (!safe.isEmpty() && "=+-@".indexOf(safe.charAt(0)) >= 0 ? "'" : "") + safe.replace("\"", "\"\"") + "\"";
    }

    /** As corridas do arquivo do Dungeon Run Tracker, com os baús. O que não faz sentido fica de fora. */
    public static List<RunLog.Run> tracker(String json) {
        JsonObject file = JsonParser.parseString(json).getAsJsonObject();
        Map<String, RunLog.Run> known = new HashMap<>();
        List<RunLog.Run> runs = new ArrayList<>();
        for (JsonObject o : list(file, "runCompletions")) {
            RunLog.Run r = new RunLog.Run();
            r.floor = text(o, "floor").toUpperCase(Locale.ROOT);
            r.when = number(o, "completedAtEpochMillis");
            r.time = number(o, "runTimeMs");
            r.score = (int) number(o, "score");
            if (!r.floor.matches("E|[FM][1-7]|K[1-5]") || r.when <= 0 || r.time <= 0 || r.time > LONGEST) continue;
            runs.add(r);
            known.put(text(o, "runSessionId"), r);
        }
        for (JsonObject o : list(file, "runHistory")) {
            RunLog.Run r = known.get(text(o, "runSessionId"));
            if (r == null || text(o, "runSessionId").isEmpty()) continue;
            RunLog.Loot loot = new RunLog.Loot();
            loot.chest = text(o, "chestTitle");
            loot.floor = r.floor;
            loot.when = number(o, "timestampEpochMillis");
            loot.value = number(o, "chestValueCoins");
            loot.cost = loot.value - number(o, "chestProfitCoins");
            for (JsonObject i : list(o, "lootEntries")) {
                long count = Math.max(1, number(i, "quantity"));
                loot.items.add(new RunLog.Thing(text(i, "rawName") + (count > 1 ? " x" + count : ""), text(i, "itemId"), 0));
            }
            r.chests.add(loot);
        }
        return runs;
    }

    private static List<JsonObject> list(JsonObject o, String key) {
        List<JsonObject> all = new ArrayList<>();
        if (o.get(key) instanceof JsonArray array) for (JsonElement e : array) if (e.isJsonObject()) all.add(e.getAsJsonObject());
        return all;
    }

    private static String text(JsonObject o, String key) { return o.get(key) != null && o.get(key).isJsonPrimitive() ? o.get(key).getAsString() : ""; }

    private static long number(JsonObject o, String key) {
        try {
            return o.get(key) != null && o.get(key).isJsonPrimitive() ? Math.round(o.get(key).getAsDouble()) : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
