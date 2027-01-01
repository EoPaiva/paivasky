package com.exemplo.paivapack.core;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O que os textos do jogo dizem sobre a pesca. Parte dos textos veio do Riccio Fishing Utils (GPL-3.0) e do feesh (Apache-2.0). Modificado por uPaiva desde 2026-12-23: reescrito em Java e reduzido. */
public final class FishingText {
    public record Trophy(String name, String tier, int count, boolean frog) { }
    /** Um efeito com hora para acabar. */
    public record Effect(String name, long millis) { }
    public record Drop(String name, List<String> from) { }
    public record Life(String name, double now, double max) { }

    public static final List<String> TIERS = List.of("BRONZE", "SILVER", "GOLD", "DIAMOND");
    public static final int GOLD_PITY = 100;
    public static final int DIAMOND_PITY = 600;
    private static final Pattern TROPHY =
            Pattern.compile("(?:\\W )?TROPHY (FISH|FROG)! You caught (?:an? )?(.+?) (BRONZE|SILVER|GOLD|DIAMOND)(?: x(\\d+))?[!.]");
    private static final Pattern PROGRESS = Pattern.compile("Progress to (GOLD|DIAMOND): ([\\d,]+)/.*");
    private static final Pattern OWNED = Pattern.compile("(Bronze|Silver|Gold|Diamond) ([✔✖])(?: \\(([\\d,]+)\\))?");
    private static final Pattern DUCK = Pattern.compile("You consumed a Moby-Duck(?:: Collector's Edition)? and gained .* for (\\d+)m!");
    private static final Pattern BLESSING = Pattern.compile("WISE! You've been granted (.+) for (\\d+)m while on the Lotus Atoll!");
    private static final Pattern CAKE = Pattern.compile("(?:Big )?Yum! You (?:gain|refresh) .* for 48 hours!");
    private static final Pattern TREASURE = Pattern.compile("\\W? ?((?:GOOD|GREAT|OUTSTANDING) JUNK|GOOD|GREAT|OUTSTANDING|MUSICAL) CATCH! .*");
    private static final Pattern RARE = Pattern.compile("(?:\\w+ )*(?:RARE|INSANE|CRAZY|PRAY|VERY|PET|UNCOMMON|LEGENDARY|RNGESUS)\\b.*DROP! \\(?(.+?)\\)?(?: \\(\\+.*|$)");
    private static final Pattern LIFE = Pattern.compile("([\\d,.]+[kMB]?)/([\\d,.]+[kMB]?)❤");
    private static final Pattern DYE = Pattern.compile("WOW! (?:\\[[^]]+] )?(\\w{1,16}) found an? (.+ Dye)(?: #[\\d,]+)?!");
    private static final Pattern REINDRAKE = Pattern.compile("WOAH! (?:\\[[^]]+] )?(\\w{1,16}) summoned (a|two) Reindrakes? from the depths!");
    /** Chefes que saem da água ou da lava. */
    private static final List<String> BOSSES = List.of("Lord Jawbus", "Thunder", "Ragnarok", "Wiki Tiki", "Titanoboa", "Nessie", "Yeti", "Reindrake",
            "Great White Shark", "Blue Ringed Octopus", "Fiery Scuttler", "Giant Isopod", "Frog Prince", "Plhlegblast", "Silkbreeze", "Torrid");
    private static final List<String> HELPERS = List.of("Follower", "Baby Yeti", "Laser Totem");
    private static final Map<String, Drop> DROPS = Map.ofEntries(drop("Chain of the End Times", "Ragnarok"), drop("Brimstone Handle", "Ragnarok"),
            drop("Burnt Texts", "Ragnarok"), drop("Radioactive Vial", "Lord Jawbus"), drop("Octopus Tendril", "Blue Ringed Octopus"),
            drop("Troubled Bubble", "Wiki Tiki"), drop("Tiki Mask", "Wiki Tiki"), drop("Titanoboa Shed", "Titanoboa"), drop("Snake Eyes", "Titanoboa"),
            drop("Lucky Clover Core", "Carrot King"), drop("Vibrant Coral", "Nessie"), drop("Mound of Seagrass", "Nessie"),
            drop("Flash I", "Thunder"), drop("Deep Sea Orb", "Grim Reaper", "Phantom Fisher", "Werewolf"), drop("True Ice", "Yeti"),
            drop("Baby Yeti", "Yeti"), drop("Megalodon", "Great White Shark"), drop("Prince's Crown Jewel", "Frog Prince"),
            drop("Severed Pincer", "Fiery Scuttler"), drop("Scuttler Shell", "Fiery Scuttler"), drop("Pyroclasm VI", "Magma Pillar"),
            drop("Reinforced Netting", "Giant Isopod"), drop("Isopod Husk", "Giant Isopod"), drop("Distant Echo", "Silkbreeze"),
            drop("Water Hyacinth", "Torrid"), drop("Piscary VI", "Abyssal Miner"), drop("Magma Core", "Lava Pigman"));
    /** Quantos filés cada peixe rende: bronze, prata, ouro e diamante. */
    private static final Map<String, int[]> FILLETS = Map.ofEntries(fillet("Blobfish", 4, 8, 12, 16), fillet("Flyfish", 32, 48, 64, 96),
            fillet("Gusher", 32, 48, 64, 96), fillet("Moldfin", 32, 48, 64, 96), fillet("Skeleton Fish", 32, 48, 64, 96), fillet("Soul Fish", 32, 48, 64, 96),
            fillet("Golden Fish", 400, 700, 1000, 1300), fillet("Obfuscated 3", 400, 700, 1000, 1300), fillet("Karate Fish", 40, 60, 80, 120),
            fillet("Mana Ray", 40, 60, 80, 120), fillet("Slugfish", 40, 60, 80, 120), fillet("Sulphur Skitter", 40, 60, 80, 120),
            fillet("Obfuscated 2", 40, 60, 80, 120), fillet("Lava Horse", 12, 16, 20, 24), fillet("Steaming-Hot Flounder", 20, 28, 40, 60),
            fillet("Volcanic Stonefish", 20, 28, 40, 60), fillet("Vanille", 80, 120, 160, 240), fillet("Obfuscated 1", 16, 24, 32, 48));

    private FishingText() { }

    private static Map.Entry<String, Drop> drop(String name, String... from) { return Map.entry(name, new Drop(name, List.of(from))); }

    private static Map.Entry<String, int[]> fillet(String name, int... values) { return Map.entry(TrophyBook.key(name), values); }

    public static boolean bite(String name) { return name.equals("!!!"); }

    public static boolean countdown(String name) { return name.matches("\\d+(\\.\\d+)?"); }

    /** @return nulo se a mensagem não é de um troféu */
    public static Trophy trophy(String message) {
        Matcher m = TROPHY.matcher(message.strip());
        return m.matches() ? new Trophy(m.group(2), m.group(3), m.group(4) == null ? 1 : Digits.whole(m.group(4)), m.group(1).equals("FROG")) : null;
    }

    /** O contador de cada peixe até o ouro e o diamante garantidos. Um ouro zera o próprio contador e conta para o diamante. */
    public static void pity(Notebook book, Trophy t) {
        String name = TrophyBook.name(t.name);
        String gold = "pity.GOLD." + name;
        String diamond = "pity.DIAMOND." + name;
        if (t.tier.equals("GOLD")) book.set(gold, 0);
        else book.add(gold, t.count);
        if (t.tier.equals("DIAMOND")) book.set(diamond, 0);
        else book.add(diamond, t.count);
        book.add("trophy." + t.tier + "." + name, t.count);
    }

    /** Corrige os contadores com o que o menu do jogo diz do peixe: quantos de cada, no Odger, e o garantido, no /pity. */
    public static void sync(Notebook book, String item, List<String> lore) {
        TrophyBook.Fish fish = TrophyBook.find(item);
        if (fish == null) return;
        for (String line : lore) {
            Matcher m = PROGRESS.matcher(line.strip());
            if (m.matches()) book.set("pity." + m.group(1) + "." + fish.name(), Digits.large(m.group(2)));
            m = OWNED.matcher(line.strip());
            if (m.matches()) book.set("trophy." + m.group(1).toUpperCase(java.util.Locale.ROOT) + "." + fish.name(), m.group(2).equals("✖") ? 0 : m.group(3) == null ? 1 : Digits.large(m.group(3)));
        }
    }

    public static Effect effect(String text) {
        text = text.strip();
        Matcher m = DUCK.matcher(text);
        if (m.matches()) return new Effect("Moby-Duck", Digits.large(m.group(1)) * 60_000);
        m = BLESSING.matcher(text);
        if (m.matches()) return new Effect(m.group(1), Digits.large(m.group(2)) * 60_000);
        return CAKE.matcher(text).matches() ? new Effect("Century Cakes", 48 * 3_600_000L) : null;
    }

    /** O efeito que acabou de vencer, ou nulo. */
    public static String expired(String text) {
        text = text.strip();
        if (text.startsWith("SALT: Your ") && text.endsWith(" has expired!")) return text.substring(11, text.length() - 13);
        return text.equals("Moby-Duck has expired!") ? "Moby-Duck" : null;
    }

    public static String treasure(String text) {
        Matcher m = TREASURE.matcher(text.strip());
        return m.matches() ? m.group(1) : null;
    }

    /** Um drop raro que só vem da pesca. */
    public static Drop rare(String text) {
        Matcher m = RARE.matcher(text.strip());
        if (!m.matches()) return null;
        for (Drop d : DROPS.values()) if (m.group(1).contains(d.name)) return d;
        return null;
    }

    public static java.util.Collection<Drop> drops() { return DROPS.values(); }

    public static Life boss(String sign) {
        for (String helper : HELPERS) if (sign.contains(helper)) return null;
        for (String name : BOSSES) {
            if (!sign.contains(name)) continue;
            Matcher m = LIFE.matcher(sign);
            return m.find() ? new Life(name, number(m.group(1)), number(m.group(2))) : null;
        }
        return null;
    }

    static double number(String text) {
        double unit = switch (text.charAt(text.length() - 1)) {
            case 'k' -> 1e3;
            case 'M' -> 1e6;
            case 'B' -> 1e9;
            default -> 1;
        };
        return Digits.real((unit == 1 ? text : text.substring(0, text.length() - 1)).replace(",", "")) * unit;
    }

    /** Quantos milésimos o Slugfish exige na lava, com o nível do pet Slug (zero sem ele). */
    public static long slugfish(int level) { return Math.round(20_000 * (level <= 0 ? 1 : 1 - (1 + 49.0 / 99 * (level - 1)) / 100)); }

    /** @return os filés que o peixe vale na venda, ou zero */
    public static int fillets(String name) {
        for (int i = 0; i < TIERS.size(); i++) {
            if (!name.toUpperCase(java.util.Locale.ROOT).endsWith(" " + TIERS.get(i))) continue;
            int[] all = FILLETS.get(TrophyBook.key(name.substring(0, name.length() - TIERS.get(i).length() - 1)));
            return all == null ? 0 : all[i];
        }
        return 0;
    }

    public static String dye(String text) {
        Matcher m = DYE.matcher(text.strip());
        return m.matches() ? m.group(1) + ": " + m.group(2) : null;
    }

    public static String reindrake(String text) {
        Matcher m = REINDRAKE.matcher(text.strip());
        return m.matches() ? m.group(1) : null;
    }

    /** O bônus que um hotspot dá, com a cor que o jogo usa para ele. Zero se o texto não é de um hotspot. */
    public static int hotspot(String buff) {
        if (buff.contains("Double Hook")) return 0x8FA8FF;
        if (buff.contains("Sea Creature")) return 0x5FD0D0;
        if (buff.contains("Fishing Speed")) return 0x9BE8F5;
        if (buff.contains("Trophy")) return 0xFFC08A;
        if (buff.contains("Treasure")) return 0xFFE08A;
        if (buff.contains("Shard")) return 0xF5B3EC;
        return 0;
    }
}
