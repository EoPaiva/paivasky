package com.exemplo.paivapack.core;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/** Quanto custa cada estrela de um item, pela lista oficial. Guardado em texto: "ESSENCE_WITHER:150;ESSENCE_WITHER:300,HEAVY_PEARL:2". */
public final class Stars {
    private Stars() { }

    /** Lê o "upgrade_costs" da lista do Hypixel: um grupo de custos por estrela. */
    static String read(JsonReader in) throws IOException {
        if (in.peek() != JsonToken.BEGIN_ARRAY) {
            in.skipValue();
            return "";
        }
        StringBuilder all = new StringBuilder();
        in.beginArray();
        while (in.hasNext()) {
            if (in.peek() != JsonToken.BEGIN_ARRAY) {
                in.skipValue();
                continue;
            }
            StringBuilder star = new StringBuilder();
            in.beginArray();
            while (in.hasNext()) {
                String cost = cost(in);
                if (!cost.isEmpty()) star.append(star.isEmpty() ? "" : ",").append(cost);
            }
            in.endArray();
            if (!star.isEmpty()) all.append(all.isEmpty() ? "" : ";").append(star);
        }
        in.endArray();
        return all.toString();
    }

    private static String cost(JsonReader in) throws IOException {
        String essence = "";
        String item = "";
        int amount = 0;
        in.beginObject();
        while (in.hasNext()) {
            switch (in.nextName()) {
                case "essence_type" -> essence = in.nextString();
                case "item_id" -> item = in.nextString();
                case "amount" -> amount = in.nextInt();
                default -> in.skipValue();
            }
        }
        in.endObject();
        String id = essence.isEmpty() ? item : "ESSENCE_" + essence;
        return id.isEmpty() || amount <= 0 ? "" : id + ":" + amount;
    }

    /** Quantas estrelas dá para pôr. */
    public static int most(String costs) { return costs.isEmpty() ? 0 : costs.split(";").length; }

    /** O que falta juntar para ir de uma quantidade de estrelas a outra. */
    public static Map<String, Integer> between(String costs, int from, int to) {
        Map<String, Integer> need = new LinkedHashMap<>();
        if (costs.isEmpty()) return need;
        String[] stars = costs.split(";");
        for (int i = Math.max(0, from); i < Math.min(to, stars.length); i++) {
            for (String cost : stars[i].split(",")) {
                int at = cost.lastIndexOf(':');
                if (at > 0) need.merge(cost.substring(0, at), Digits.whole(cost.substring(at + 1)), Integer::sum);
            }
        }
        return need;
    }

    /** O total em moedas, ou zero se falta o preço de alguma parte. */
    public static double coins(Map<String, Integer> need, Prices prices) {
        double sum = 0;
        for (var e : need.entrySet()) {
            double each = prices.buy(e.getKey());
            if (each <= 0) return 0;
            sum += each * e.getValue();
        }
        return sum;
    }
}
