package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Moments.Moment;
import java.util.ArrayList;
import java.util.List;

/** Um destaque em palavras: na galeria e no cartão saem iguais. */
public final class MomentText {
    /** @param money esconder valores esconde esta linha */
    public record Line(String name, String value, boolean money) { }

    private MomentText() { }

    public static String title(Moment m) {
        if (!m.name.isBlank()) return m.name;
        if (m.kind.equals(Moments.MANUAL)) return t("Momento marcado", "Marked moment");
        int count = (int) m.get("count");
        return (count > 1 ? count + "x " : "") + thing(m);
    }

    private static String thing(Moment m) {
        return switch (m.mode) {
            case "race" -> Races.name(m.what);
            case "kuudra" -> "Kuudra " + m.floor;
            case "master" -> m.seals.contains(Moments.RECORD) ? "Master Mode " + m.floor : m.what;
            case "dungeon" -> m.seals.contains(Moments.RECORD) ? "Catacombs " + m.floor : m.what;
            default -> m.what;
        };
    }

    public static String seal(String seal) {
        return switch (seal) {
            case Moments.DROP -> t("Drop raro", "Rare drop");
            case Moments.CHEST -> t("Baú excepcional", "Exceptional chest");
            case Moments.RECORD -> t("Recorde pessoal", "Personal best");
            case "first" -> t("Primeiro tempo registrado", "First recorded time");
            case Moments.GOAL -> t("Concluído", "Completed");
            case Moments.DRY -> t("Fim de seca", "Drought over");
            case "sure" -> t("Garantido pelo medidor", "Guaranteed by the meter");
            case "favorite" -> t("Item que você acompanha", "Item you follow");
            default -> t("Marcado por você", "Marked by you");
        };
    }

    /** Um selo que outro já conta. */
    private static boolean said(Moment m, String seal) {
        return switch (seal) {
            case Moments.RECORD -> m.seals.contains("first");
            case Moments.DROP -> m.seals.contains(Moments.CHEST);
            case "favorite" -> m.seals.contains(Moments.DRY);
            default -> false;
        };
    }

    public static List<String> seals(Moment m) {
        return m.seals.stream().filter(s -> !said(m, s)).map(MomentText::seal).toList();
    }

    /** Os selos em uma frase só. */
    public static String about(Moment m) {
        StringBuilder all = new StringBuilder();
        for (String s : seals(m)) all.append(all.isEmpty() ? s : ", " + s.substring(0, 1).toLowerCase(java.util.Locale.ROOT) + s.substring(1));
        return all.toString();
    }

    public static String mode(String mode) {
        return switch (mode) {
            case "dungeon" -> "Catacombs";
            case "master" -> "Master Mode";
            case "kuudra" -> "Kuudra";
            case "slayer" -> "Slayer";
            case "race" -> t("Corridas", "Races");
            default -> mode;
        };
    }

    public static String time(Moment m, double millis) {
        return m.mode.equals("race") || millis < 60_000 ? Races.time(Math.round(millis)) : SkyTime.clock(Math.round(millis));
    }

    /** O número que resume o feito: o tempo, o valor ou a seca. */
    public static String big(Moment m, boolean money) {
        if (m.has("time")) return time(m, m.get("time"));
        if (m.has("margin") && money) return (m.get("margin") > 0 ? "+" : "") + Prices.format(m.get("margin"));
        if (m.has("worth") && money) return Prices.format(m.get("worth"));
        if (m.has("price") && money) return Prices.format(m.get("price"));
        if (m.has("misses")) return SkyTime.number(m.get("misses") + 1);
        return "";
    }

    public static String under(Moment m, boolean money) {
        if (m.has("time")) return !m.has("before") ? t("primeiro tempo registrado", "first recorded time") : time(m, m.get("before") - m.get("time")) + t(" mais rápido", " faster");
        if (m.has("margin") && money) return t("de margem no baú", "chest margin");
        if (m.has("worth") && money) return t("no dia em que saiu", "the day it dropped");
        if (m.has("price") && money) return t("o preço no dia", "the price that day");
        if (m.has("misses")) return t("tentativas até sair", "tries until it dropped");
        return "";
    }

    public static List<Line> lines(Moment m) {
        List<Line> all = new ArrayList<>();
        if (!m.name.isBlank() && !m.kind.equals(Moments.MANUAL)) all.add(new Line(t("O que foi", "What it was"), thing(m), false));
        if (m.has("time")) all.add(new Line(t("Tempo", "Time"), time(m, m.get("time")), false));
        if (m.has("before")) {
            all.add(new Line(t("Recorde anterior", "Previous best"), time(m, m.get("before")), false));
            all.add(new Line(t("Diferença", "Difference"), "-" + time(m, m.get("before") - m.get("time")), false));
        }
        if (m.has("score")) all.add(new Line("Score", SkyTime.number(m.get("score")), false));
        if (!m.place.isEmpty()) all.add(new Line(m.seals.contains(Moments.CHEST) ? t("Baú", "Chest") : t("Lugar", "Place"), m.place + (m.floor.isEmpty() || m.has("time") ? "" : ", " + m.floor), false));
        if (m.has("worth")) all.add(new Line(t("Valor no momento", "Value at the time"), Prices.format(m.get("worth")), true));
        if (m.has("cost")) all.add(new Line(t("Custo do baú", "Chest cost"), Prices.format(m.get("cost")), true));
        if (m.has("margin")) all.add(new Line(t("Margem", "Margin"), Prices.format(m.get("margin")), true));
        if (m.has("kismet")) all.add(new Line("Kismet Feather", t("usada", "used"), false));
        if (m.has("price")) all.add(new Line(t("Preço", "Price"), Prices.format(m.get("price")), true));
        if (m.has("find")) all.add(new Line("Magic Find", "+" + SkyTime.number(m.get("find")), false));
        if (m.has("misses")) all.add(new Line(t("Tentativas até sair", "Tries until it dropped"), SkyTime.number(m.get("misses") + 1), false));
        if (m.has("chance") && !m.seals.contains("sure")) all.add(new Line(t("Chance de demorar tanto", "Odds of taking this long"), Odds.percent(m.get("chance")), false));
        if (m.has("days")) all.add(new Line(t("Dias desde que você criou", "Days since you set it"), SkyTime.number(m.get("days")), false));
        if (m.quality.equals("estimado")) all.add(new Line(t("Medição", "Measured"), t("estimada", "estimated"), false));
        if (m.quality.equals("manual")) all.add(new Line(t("Medição", "Measured"), t("marcado à mão", "marked by hand"), false));
        return all;
    }
}
