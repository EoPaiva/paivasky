package com.exemplo.paivapack.core;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** Funções nossas que outro mod conhecido também tem. Só diz que existem lá: se estão ligadas lá, só o jogador sabe. */
public final class Doubles {
    /** @param id como o Fabric o conhece; @param options as nossas funções que ele repete */
    public record Other(String id, String name, List<String> options) { }

    public static final List<Other> ALL = List.of(
            new Other("skyhanni", "SkyHanni", List.of("chatFilter", "hideDamage", "diana", "gardenPanel", "visitors", "visitorBook", "contestPanel", "chocolate", "eggHunt",
                    "minibosses", "trophies", "petPanel", "cooldowns", "itemEstimate", "chestValue", "ghosts", "effigies", "crux", "experiments", "harp", "hideArmor", "cleanBoard", "cleanTab")),
            new Other("skyblocker", "Skyblocker", List.of("allSecrets", "dungeonMap", "dungeonScore", 
                    "solveBoulder", "solveBeams", "solveBlaze", "solveIcePath", "solveIceFill", "solveQuiz", "solveMaze", "solveWeirdos", "solveTicTacToe", "solveWater",
                    "solveOrder", "solvePanes", "solveStarts", "solveColors", "solveSame", "starredMobs", "fireFreeze", "dungeonChests",
                    "fairySouls", "itemPrice", "commissions", "powder", "vitalBars", "slotLocks", "protectItems", "renameItems", "customizeButton", "storagePreview", "experiments",
                    "metalDetector", "mineSolvers", "hollows", "visitors", "aliasesOn", "cleanTab", "pestMarks")),
            new Other("odin", "Odin", List.of("dungeonMap", 
                    "solveBoulder", "solveBeams", "solveBlaze", "solveIcePath", "solveIceFill", "solveQuiz", "solveMaze", "solveWeirdos", "solveTicTacToe", "solveWater",
                    "solveOrder", "solvePanes", "solveStarts", "solveColors", "solveSame", "terminalTraining", "leapMenu", "starredMobs", "dungeonKeys", "dragonTimers", "etherwarp",
                    "bloodCamp", "maskTimers", "secretChime", "clickedSecrets", "springBoots", "hidePlayers", "keepCursor", "noFrontCamera")),
            new Other("odin-client", "OdinClient", List.of("freeCamera", "cameraLook", "starredMobs", "dungeonDoors", "solveLivid")),
            new Other("noammaddons", "NoammAddons", List.of("dungeonMap", 
                    "solveBoulder", "solveBeams", "solveBlaze", "solveIcePath", "solveIceFill", "solveQuiz", "solveMaze", "solveWeirdos", "solveTicTacToe", "solveWater",
                    "solveOrder", "solvePanes", "solveStarts", "solveColors", "solveSame", "leapMenu", "starredMobs", "dungeonDoors", "bloodCamp", "maskTimers", "etherwarp",
                    "gyro", "blockOverlay", "darkMode")),
            new Other("scrollabletooltips", "ScrollableTooltips", List.of("tooltipScroll")),
            new Other("mousetweaks", "Mouse Tweaks", List.of("shiftSweep")),
            new Other("itemscroller", "Item Scroller", List.of("shiftSweep")),
            new Other("zoomify", "Zoomify", List.of("zoom")),
            new Other("ok_zoomer", "Ok Zoomer", List.of("zoom")),
            new Other("dynamic_fps", "Dynamic FPS", List.of("saveInBackground")),
            new Other("chat_heads", "Chat Heads", List.of("chatFaces")),
            new Other("gammautils", "Gamma Utils", List.of("fullBright")));

    private Doubles() { }

    /** Os que estão instalados e também têm esta função. */
    public static List<Other> of(String option, Predicate<String> installed) { return ALL.stream().filter(o -> o.options.contains(option) && installed.test(o.id)).toList(); }

    public static List<String> options(String id) { return ALL.stream().filter(o -> o.id.equals(id)).findFirst().map(Other::options).orElse(List.of()); }

    /** @return de cada função repetida, os nomes dos mods instalados que a têm */
    public static Map<String, String> all(Predicate<String> installed) {
        Map<String, String> found = new java.util.LinkedHashMap<>();
        for (Other o : ALL) if (installed.test(o.id)) for (String option : o.options) found.merge(option, o.name, (a, b) -> a + ", " + b);
        return found;
    }
}
