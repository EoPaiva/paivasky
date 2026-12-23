package com.exemplo.paivapack.core;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** Quem é o jogador procurado e quais perfis ele tem. */
public record PlayerAccount(String id, String name, String rank, int rankColor, String plus, int plusColor, String guild, List<Save> saves) {
    /** Um perfil do SkyBlock. */
    public record Save(String id, String name, String mode, boolean selected, List<String> members) {
        /** Ironman, Stranded ou Bingo; vazio no modo normal. */
        public String kind() {
            return switch (mode.toLowerCase(Locale.ROOT)) {
                case "ironman" -> "Ironman";
                case "island", "stranded" -> "Stranded";
                case "bingo" -> "Bingo";
                default -> "";
            };
        }
    }

    private static final int AQUA = 0x8FE3F2;
    private static final int GREEN = 0x9BE8BF;
    private static final int GOLD = 0xFFD58A;
    private static final int RED = 0xFF8A8A;

    /** @return nulo quando a resposta não tem um jogador */
    public static PlayerAccount parse(Tree t) {
        if (t.text("id").isEmpty()) return null;
        List<Save> saves = t.list("profiles").stream().filter(p -> !p.yes("deleted")).map(p -> new Save(p.text("profileId"), p.text("profileName"),
                p.text("gameMode"), p.yes("selected"), p.list("members").stream().filter(m -> m.yes("active")).map(m -> m.text("username")).toList())).toList();
        return new PlayerAccount(t.text("id"), t.text("name"), "", 0xFFFFFF, "", 0xFFFFFF, "", saves).with(t.at("playerData"));
    }

    /** Nulo quando a resposta não trouxe um código de verdade. */
    public UUID uuid() {
        String plain = id.replace("-", "");
        return plain.matches("[0-9a-fA-F]{32}") ? new UUID(Long.parseUnsignedLong(plain.substring(0, 16), 16), Long.parseUnsignedLong(plain.substring(16), 16)) : null;
    }

    /** O mesmo jogador, agora com o rank e a guilda. */
    public PlayerAccount with(Tree data) {
        String kind = first(data.text("rank").equals("NORMAL") ? "" : data.text("rank"),
                data.text("monthlyPackageRank").equals("NONE") ? "" : data.text("monthlyPackageRank"),
                data.text("newPackageRank").equals("NONE") ? "" : data.text("newPackageRank"), data.text("packageRank"));
        String rank = "";
        String plus = "";
        int color = 0xFFFFFF;
        switch (kind) {
            case "SUPERSTAR" -> { rank = "MVP"; plus = "++"; color = GOLD; }
            case "MVP_PLUS" -> { rank = "MVP"; plus = "+"; color = AQUA; }
            case "MVP" -> { rank = "MVP"; color = AQUA; }
            case "VIP_PLUS" -> { rank = "VIP"; plus = "+"; color = GREEN; }
            case "VIP" -> { rank = "VIP"; color = GREEN; }
            case "YOUTUBER" -> { rank = "YOUTUBE"; color = RED; }
            case "NONE", "" -> { }
            default -> { rank = kind.replace('_', ' '); color = RED; }
        }
        return new PlayerAccount(id, name, rank, color, plus, rank.equals("VIP") ? GOLD : plusColor(data.text("rankPlusColor")),
                data.text("guildMember.guild.name"), saves);
    }

    /** O perfil aberto por último, ou o primeiro. */
    public Save current() { return saves.stream().filter(Save::selected).findFirst().orElse(saves.isEmpty() ? null : saves.getFirst()); }

    private static String first(String... options) {
        for (String s : options) if (!s.isEmpty()) return s;
        return "";
    }

    private static int plusColor(String name) {
        return switch (name) {
            case "BLACK", "DARK_GRAY" -> 0x7C7C7C;
            case "DARK_BLUE", "BLUE" -> 0x8FA8FF;
            case "DARK_GREEN" -> 0x6FBF73;
            case "GREEN" -> GREEN;
            case "DARK_AQUA" -> 0x62B8C4;
            case "AQUA" -> AQUA;
            case "DARK_PURPLE" -> 0xC58BE8;
            case "LIGHT_PURPLE" -> 0xF5B3EC;
            case "GOLD" -> GOLD;
            case "YELLOW" -> 0xFFF0A0;
            case "WHITE" -> 0xFFFFFF;
            case "GRAY" -> 0xBDBDBD;
            default -> RED;
        };
    }
}
