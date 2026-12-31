package com.exemplo.paivapack.core;

import java.util.List;

/** Como a pessoa joga a dungeon. Não é guardado à parte: é lido das opções que cada estilo liga, para os comandos valerem o mesmo que o menu. */
public enum PlayStyle {
    BLOOD("Blood Rusher", "Só a próxima porta até o sangue. Quando ele abre, descansa até a próxima corrida.", "Only the next door to blood. Once it opens, rests until the next run.",
            "doorRoute", "quickRoute", "dungeonDoors", "dungeonKeys", "bloodWay", "doorRooms", "glassDoors", "starredMobs", "mobsThroughWalls", "leapDoor", "clearFirst"),
    CLEAR("Clear", "Leva aos mobs com estrela e à próxima sala por limpar.", "Leads to starred mobs and to the next room to clear.",
            "clearFirst", "clearMode", "quickRoute", "starredMobs", "mobsThroughWalls", "lastSeen", "lastSeenArrow", "nextRoom", "teamPlan", "sameRoom", "roomPace"),
    SECRETS("Secrets", "Leva de um secret ao outro na sala em que você está.", "Leads from one secret to the next in the room you are in.",
            "routeAfterClear", "routeBest", "allSecrets", "clickedSecrets", "closeSecretChest", "secretChime", "secretHunt", "batLines", "roomMemory", "routeRecorder");

    public final String label;
    public final String portuguese;
    public final String english;
    /** As opções que importam para ele, na ordem da página. */
    public final List<String> options;

    PlayStyle(String label, String portuguese, String english, String... options) {
        this.label = label;
        this.portuguese = portuguese;
        this.english = english;
        this.options = List.of(options);
    }

    /** O que vale agora, ou nulo sem rota nenhuma. */
    public static PlayStyle of(Config c) {
        return c.bloodRusher ? BLOOD : c.clearMode || c.clearFirst ? CLEAR : c.secretRoute ? SECRETS : null;
    }

    public void use(Config c) {
        if (this == CLEAR && !c.clearMode) c.clearFirst = true;
        if (this != CLEAR) c.clearMode = c.clearFirst = false;
        c.bloodRusher = this == BLOOD;
        if (this == SECRETS) c.secretRoute = true;
    }

    public void leave(Config c) {
        switch (this) {
            case BLOOD -> c.bloodRusher = false;
            case CLEAR -> c.clearMode = c.clearFirst = false;
            case SECRETS -> c.secretRoute = false;
        }
    }
}
