package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Zoom;
import com.exemplo.paivapack.hud.Sheet;
import java.util.List;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.DoubleSupplier;

/** Um número que pertence a uma função, ajustado na própria página dela. */
record Knob(String label, double least, double most, double step, DoubleSupplier get, DoubleConsumer set, DoubleFunction<String> show) {
    /** Os números da função, na ordem em que aparecem. */
    static List<Knob> of(String option, Config c) {
        return switch (option) {
            case "darkMode" -> List.of(new Knob(t("Força do escuro", "Darkness"), 1, 80, 1, () -> c.darkness, v -> c.darkness = (int) v, v -> (int) v + ""));
            case "grindMode" -> List.of(new Knob(t("Distância máxima", "Max distance"), 8, 64, 1, () -> c.grindRange, v -> c.grindRange = (int) v, v -> (int) v + " m"));
            case "saveInBackground" -> List.of(new Knob(t("FPS em outra janela", "FPS in another window"), 4, 60, 1, () -> c.backgroundFps, v -> c.backgroundFps = (int) v, v -> (int) v + ""));
            case "skyClock" -> List.of(new Knob(t("Hora", "Time"), 0, 23, 1, () -> Math.floorMod(c.skyTime / 1000 + 6, 24), v -> c.skyTime = Math.floorMod((int) v - 6, 24) * 1000, v -> (int) v + "h"));
            case "keepCursor" -> List.of(new Knob(t("Quando", "When"), 0, 1, 1, () -> c.cursorMode, v -> c.cursorMode = (int) v,
                    v -> v < 1 ? t("menus em sequência", "chained menus") : t("e ao reabrir o inventário", "and your inventory")));
            case "doomThrow" -> List.of(new Knob(t("Ele sai em", "Comes out in"), 40, 200, 1, () -> c.doomDelay, v -> c.doomDelay = (int) v, v -> Sheet.number(v / 20) + "s"),
                    new Knob(t("Jogar antes", "Throw early"), 0, 40, 1, () -> c.doomLead, v -> c.doomLead = (int) v, v -> Sheet.number(v / 20) + "s"));
            case "fishingXp" -> List.of(new Knob(t("Meta de nível", "Level goal"), 0, 100, 1, () -> c.fishingGoal, v -> c.fishingGoal = (int) v, v -> v < 1 ? t("o último", "the last") : (int) v + ""));
            case "puddleJumper" -> List.of(new Knob(t("Avisar depois de", "Tell after"), 30, 55, 1, () -> c.puddleWait, v -> c.puddleWait = (int) v, v -> (int) v + "s"));
            case "safariWater" -> List.of(water("Forest", () -> c.waterForest, v -> c.waterForest = (int) v), water("Cavern", () -> c.waterCavern, v -> c.waterCavern = (int) v),
                    water("Icy", () -> c.waterIcy, v -> c.waterIcy = (int) v), water("Haunted", () -> c.waterHaunted, v -> c.waterHaunted = (int) v));
            case "capsulePath" -> List.of(new Knob(t("Grossura", "Width"), 1, 5, 0.5, () -> c.capsuleWidth, v -> c.capsuleWidth = v, Sheet::number));
            case "safariFlying" -> List.of(new Knob(t("A menos de", "Closer than"), 0.5, 6, 0.5, () -> c.capsuleNear, v -> c.capsuleNear = v, v -> Sheet.number(v) + t(" blocos", " blocks")));
            case "zoom" -> List.of(new Knob(t("Aproximação", "Zoom"), Zoom.LEAST, Zoom.MOST, 0.5, () -> c.zoomTimes, v -> c.zoomTimes = v, v -> Sheet.number(v) + "x"));
            case "areaMusic" -> List.of(percent(t("Volume", "Volume"), 0, 1, () -> c.musicVolume, v -> c.musicVolume = v));
            case "fireFreeze" -> List.of(new Knob(t("Usar depois da fala", "Use after his line"), 0.5, 8, 0.1, () -> c.fireFreezeWait, v -> c.fireFreezeWait = v, v -> Sheet.number(v) + "s"));
            case "newChat" -> List.of(percent(t("Tamanho das letras", "Text size"), 0.8, 2, () -> c.chatSize, v -> c.chatSize = v),
                    new Knob(t("Largura", "Width"), Config.CHAT_WIDE[0], Config.CHAT_WIDE[1], 10, () -> c.chatWide, v -> c.chatWide = (int) v, Sheet::number),
                    new Knob(t("Altura", "Height"), Config.CHAT_TALL[0], Config.CHAT_TALL[1], 10, () -> c.chatTall, v -> c.chatTall = (int) v, Sheet::number));
            case "cameraLook" -> List.of(new Knob(t("Distância no F5", "F5 distance"), 1, 12, 0.1, () -> c.cameraDistance, v -> c.cameraDistance = v, Sheet::number),
                    new Knob(t("Campo de visão", "Field of view"), 25, 150, 5, () -> c.cameraFov == 0 ? 25 : c.cameraFov, v -> c.cameraFov = v < 30 ? 0 : (int) v, v -> v < 30 ? t("o do jogo", "the game's") : (int) v + "°"));
            default -> List.of();
        };
    }

    private static Knob water(String biome, DoubleSupplier get, DoubleConsumer set) { return new Knob(biome, 0, 100, 5, get, set, v -> (int) v + "%"); }

    private static Knob percent(String label, double least, double most, DoubleSupplier get, DoubleConsumer set) {
        return new Knob(label, least, most, 0.05, get, set, v -> Math.round(v * 100) + "%");
    }
}
