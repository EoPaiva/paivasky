package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.EnumSet;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Os tipos de mensagem que o servidor manda no Critter Safari, para esconder só os que o jogador quer. As frases foram conferidas no
 * SafariUtils (MIT) e no Sparkling Mutuals (LGPL-2.1). Só muda o que aparece: tudo continua sendo lido antes.
 */
public enum SafariChat {
    RUN_START(false), ATTEMPTS(true), CATCHES(true), SHARES(true), FLOOR(false), MANAGER(false), NPCS(false), DROPPING(false), GEMZIE(false), CHUCKWALLA(true), ROCKMITE(true), SCRAPPY(true),
    SHYWORM(true), SNOOZLE(true), WUMPA(false), TROODON(true), COLD(false), DOOMSPIRAL(false), BLOODBAT(false), DUPLICO(true), GAZER(false), GIMMIEGOLD(false), HIDEYHO(false), BIRDS(false), EMPTY_NEST(true);

    /** Se some assim que a limpeza é ligada. */
    public final boolean usual;

    SafariChat(boolean usual) { this.usual = usual; }

    public static Set<SafariChat> usual() {
        Set<SafariChat> all = EnumSet.noneOf(SafariChat.class);
        for (SafariChat c : values()) if (c.usual) all.add(c);
        return all;
    }

    public String label() {
        return switch (this) {
            case RUN_START -> t("Começo da partida", "Run start");
            case ATTEMPTS -> t("Cápsula jogada e fugas", "Throws and escapes");
            case CATCHES -> t("Suas capturas", "Your catches");
            case SHARES -> t("Capturas do grupo", "Loot shares");
            case FLOOR -> t("Itens do chão", "Floor drops");
            case MANAGER -> "Safari Manager";
            case NPCS -> "NPCs";
            case DROPPING -> t("Largar itens", "Dropping items");
            case COLD -> t("Frio", "Cold");
            case BIRDS -> t("Aves que chegam", "Birds arriving");
            case EMPTY_NEST -> t("Ninho vazio", "Empty nest");
            default -> name().charAt(0) + name().substring(1).toLowerCase(java.util.Locale.ROOT);
        };
    }

    private static final Set<String> ROCKMITE_LINES = Set.of(
            "Small cracks begin to form in the mound...", "The cracks seem to be getting larger, keep hitting it!", "Chunks of the mound begin falling away...",
            "The mound is about to fall to pieces! Keep going!", "The mound falls apart, but nothing is inside...", "The mound fell apart, revealing a Rockmite hidden inside!");
    private static final Set<String> CHUCKWALLA_LINES = Set.of(
            "The Chuckwalla dodged your critter capsule and started running away!", "The Chuckwalla is cornered! Catch it!");
    private static final Set<String> SCRAPPY_LINES = Set.of(
            "The Scrappy happily eats the Wholesale Wheat.", "The Scrappy happily eats the Flavor-packed Fish.", "The Scrappy happily eats the Lush Lily Pad.",
            "[NPC] Hunter Jasper: Hmm that \"Hunter\" Tobias guy was right... Nice Catch!",
            "[NPC] Hunter Jasper: There might be more Scrappy around - I wonder if my brothers have found them yet.",
            "[NPC] Hunter Luigi: That really worked, you caught the Scrappy! Nice going!", "[NPC] Hunter Luigi: My brothers might be around here, maybe they found more Scrappy...",
            "[NPC] Hunter Reeves: You really managed to catch that Scrappy? Nice going!",
            "[NPC] Hunter Reeves: Keep an eye out for my brothers - they might have found more Scrappy around...",
            "This particular Scrappy doesn't seem to care for this type of food...", "The Scrappy cautiously started eating the Wholesale Wheat.",
            "The Scrappy reaches out its paw for more Wholesale Wheat.", "The Scrappy ate the Wholesale Wheat and came out of its shell!",
            "The Scrappy, shocked at your betrayal, decided to attack!", "The Scrappy cautiously started eating the Flavor-packed Fish.",
            "The Scrappy reaches out its paw for more Flavor-packed Fish.", "The Scrappy ate the Flavor-packed Fish and came out of its shell!",
            "The Scrappy cautiously started eating the Lush Lily Pad.", "The Scrappy reaches out its paw for more Lush Lily Pad.",
            "The Scrappy ate the Lush Lily Pad and came out of its shell!", "Your Critter Capsule can't get through Scrappy's armor!",
            "[NPC] Hunter Jasper: That little ball right here is actually a Scrappy.", "[NPC] Hunter Jasper: Critter Capsules don't seem to do anything to them.",
            "[NPC] Hunter Jasper: \"Hunter\" Tobias had mentioned to me that you can lure them out with Food.",
            "[NPC] Hunter Jasper: He said that they might like either Wholesale Wheat, Flavor-packed Fish, or Lush Lily Pads.",
            "[NPC] Hunter Luigi: See that little creature next to me? That's actually a Scrappy that curled itself into a ball.",
            "[NPC] Hunter Luigi: My Critter Capsules seem to just bounce right off it!", "[NPC] Hunter Luigi: That \"Hunter\" Tobias guy told me that they love Food.",
            "[NPC] Hunter Luigi: He said that they might be motivated to come out if given either Wholesale Wheat, Flavor-packed Fish, or Lush Lily Pads.",
            "[NPC] Hunter Reeves: That little ball nearby is actually a Scrappy all curled up.", "[NPC] Hunter Reeves: My Critter Capsules are useless against it in this state...",
            "[NPC] Hunter Reeves: However, that \"Hunter\" Tobias guy told me that you can sometimes coax them into coming out with Food.",
            "[NPC] Hunter Reeves: He said that each Scrappy is different, and they like either Wholesale Wheat, Flavor-packed Fish, or Lush Lily Pads.");
    private static final Set<String> NPC_LINES = Set.of(
            "[NPC] Hunter Lennard: I saw a really strange  Critter the other day...",
            "[NPC] Hunter Lennard: It looked different from the usual stuff I see around here - it was SPARKLING...",
            "[NPC] Hunter Lennard: I stopped what I was doing and tried my best to catch it...but it got away.",
            "[NPC] Hunter Lennard: Haven't seen one since - they must be pretty rare...", "[NPC] Hunter Lennard: Perhaps \"Hunter\" Tobias knows something about them?",
            "[NPC] Huntress Alissa: There are lots of useful things lying about on the ground in the Critter Safari.",
            "[NPC] Huntress Alissa: Us hunters like to call them Floor Drops.",
            "[NPC] Huntress Alissa: Certain  Critters can only be found with the help of specific floor drops. How exciting!", "That's not a  Critter...",
            "[NPC] Birdwatcher Tim: The Birdfeeder in this here Forest Biome is simply amazing!",
            "[NPC] Birdwatcher Tim: If you place some food in it and wait a while, a Bird will show up!",
            "[NPC] Birdwatcher Tim: Different birds seem to prefer different foods, though.", "[NPC] Birdwatcher Tim: From what I can tell, Bluebirds prefer Yogi Berries...",
            "[NPC] Birdwatcher Tim: Parakeets prefer Wriggleworms...", "[NPC] Birdwatcher Tim: And Macaws, the rarest of the lot, prefer a good ol' Bag of Seeds!",
            "[NPC] Birdwatcher Tim: From what I've seen, you're more likely to attract a certain type of Bird if you use its favorite food...", "[NPC] Hunter Billy: Hey there!",
            "[NPC] Hunter Billy: Do you want it?", "[NPC] Hunter Billy: Alright, alright. Guess it's worthless...", "[NPC] Hunter Billy: Trying to scam me? I'll hunt YOU!",
            "[NPC] Hunter Billy: Nice doing business with ya!", "[NPC] Hunter Dennis: Brr!",
            "[NPC] Hunter Dennis: It's f-f-f-freezing out here - d-d-don't sit around for t-t-too long!", "[NPC] Hunter Dennis: Fair enough.",
            "[NPC] Hunter Dennis: Watch your s-s-step...", "[NPC] Hunter Dennis: Let's g-g-goo! T-t-t-thanks...", "[NPC] Hunter Dennis: Stop trying to s-s-swindle me!",
            "[NPC] Hunter Dennis: Awesome trade! T-t-thanks!", "[NPC] Hunter Harry: Phew!", "[NPC] Hunter Harry: Glad to find someone else out here - this place is scary!",
            "[NPC] Hunter Harry: Erm, okay.", "[NPC] Hunter Harry: Don't go too far, it's scary...", "[NPC] Hunter Harry: Don't mess with me!",
            "[NPC] Hunter Harry: Sweet, 'ppreciate it!", "[NPC] Hunter Harry: Thanks for the trade!", "[NPC] Huntress Melissa: Heyyy!", "[NPC] Huntress Melissa: Hmph, suit yourself.",
            "[NPC] Huntress Melissa: Yippee! Thanks for the trade!", "[NPC] Huntress Melissa: Come back when you find one!",
            "[NPC] Huntress Melissa: I'll let you know if I ever find another Shard to trade!");
    private static final Set<String> SHYWORM_LINES = Set.of(
            "The Shyworm surfaced nearby! Don't let it see you!", "The Shyworm hid back into the ground.", "The Shyworm fled because it was startled!",
            "The Shyworm saw a player and fled!");
    private static final Set<String> SNOOZLE_LINES = Set.of(
            "You ran headfirst into the wall. Some more cracks appeared in it...", "Keep running into the wall! More cracks are forming!",
            "You destroyed the wall! Maybe something was hiding behind it...");
    private static final Set<String> COLD_LINES = Set.of(
            "BRRR! It's getting really cold! But you've got to keep moving...", "BRRR! It's so cold that you can barely feel your fingers. Moving is getting difficult...",
            "BRRR! Your movement slows to a crawl as the cold threatens to take over. Time to get out of here...",
            "BRRR! You're freezing! All you can think about is getting out of here to a warm campfire...");
    private static final Set<String> GAZER_LINES = Set.of(
            "You wake up suddenly...", "You don't feel like sleeping in that bed again...");
    private static final Set<String> DROPPING_LINES = Set.of("You cannot drop items yet!", "You must double tap the drop button to drop this item!", "You can disable this in the Settings in your SkyBlock Menu!");
    private static final Pattern BIRD = Pattern.compile("(?:A|Two) (?:Bluebirds?|Parakeets?|Macaws?) (?:was|were) attracted to the Birdfeeder!");
    private static final Pattern TRADER = Pattern.compile("\\[NPC] (?:Hunter Billy|Hunter Dennis|Hunter Harry|Huntress Melissa): .+");
    private static final Pattern GONE = Pattern.compile("The (.+?) (?:escaped\\b|dodged your critter capsule\\b).*", Pattern.CASE_INSENSITIVE);

    /** @param line uma linha sem cores @return nulo se não é uma mensagem do Safari, ou se foi um jogador que escreveu */
    public static SafariChat of(String line) {
        if (SafariText.player(line)) return null;
        if (line.startsWith("HEAD START!") || line.startsWith("HOTSPOT!")) return RUN_START;
        if (line.startsWith("CAPTURE!")) return CATCHES;
        if (line.startsWith("LOOT SHARE!")) return SafariText.caught(line) == null ? null : SHARES; // o mesmo aviso existe fora do Safari
        if (line.startsWith("FLOOR DROP!")) return FLOOR;
        if (line.startsWith("[NPC] Safari Manager:")) return MANAGER;
        if (ROCKMITE_LINES.contains(line)) return ROCKMITE;
        if (CHUCKWALLA_LINES.contains(line)) return CHUCKWALLA;
        if (SCRAPPY_LINES.contains(line)) return SCRAPPY;
        if (SHYWORM_LINES.contains(line)) return SHYWORM;
        if (SNOOZLE_LINES.contains(line)) return SNOOZLE;
        if (COLD_LINES.contains(line)) return COLD;
        if (GAZER_LINES.contains(line)) return GAZER;
        if (line.startsWith("You placed the ") && line.endsWith(" Gem on its podium!") || line.startsWith("A rumbling sound can be heard")) return GEMZIE;
        if (line.startsWith("You hear the sound of massive footsteps") || line.startsWith("The Wumpa has awoken") || line.equals("The Wumpa is enraged and can't be caught right now!")
                || line.startsWith("The cave is collapsing") || line.startsWith("The cave opens up again") || line.contains("fainted by a Wumpa") && line.endsWith("lost some of your items!")) return WUMPA;
        if (line.equals("You used your Icebreaker to shatter the ice and free the Troodon trapped within!")) return TROODON;
        if (line.equals("This candle is already lit...") || line.startsWith("You used the Soothing Incense to light the candle") || line.startsWith("Your ritual summoned a Doomspiral")
                || line.equals("The Doomspiral is enraged and can't be caught right now!") || line.startsWith("Something stirs in the Haunted Biome")
                || line.startsWith("The darkness in the Haunted Biome fades away") || line.startsWith("The Doomspiral retreats back underground")) return DOOMSPIRAL;
        if (line.equals("You startled the Bloodbat!")) return BLOODBAT;
        if (line.equals("You found a Duplico that was disguised as a block!")) return DUPLICO;
        if (line.equals("A Gimmiegold appeared out of nowhere and gobbled up your Shining Coin!")) return GIMMIEGOLD;
        if (line.startsWith("[MOB] Hideyho:") || line.equals("Your Critter Capsule doesn't seem to work on this creature...")) return HIDEYHO;
        if (BIRD.matcher(line).matches()) return BIRDS;
        if (line.equals("Looks like the hive is empty now...")) return EMPTY_NEST;
        if (DROPPING_LINES.contains(line)) return DROPPING;
        if (NPC_LINES.contains(line) || TRADER.matcher(line).matches()) return NPCS;
        if (line.startsWith("You threw a ")) return ATTEMPTS;
        var gone = GONE.matcher(line);
        return gone.matches() && SafariList.named(gone.group(1)) != null ? ATTEMPTS : null;
    }

    /** Some só quando todas as linhas dela são de tipos escondidos: uma mensagem com algo mais continua no chat. */
    public static boolean hides(String text, Set<SafariChat> quiet) {
        boolean any = false;
        for (String raw : text.split("\\R")) {
            String line = raw.strip();
            if (line.isEmpty()) continue;
            SafariChat c = of(line);
            if (c == null || !quiet.contains(c)) return false;
            any = true;
        }
        return any;
    }
}
