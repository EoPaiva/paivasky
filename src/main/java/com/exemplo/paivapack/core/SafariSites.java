package com.exemplo.paivapack.core;

/** Lugares fixos do Critter Safari onde algo pode estar. Conferidos no SafariUtils (MIT) e no CritterMod (MIT). */
public final class SafariSites {
    /** Onde um monte pode nascer na Cavern. */
    public static final int[][] MOUNDS = {
            {-84, 40, 30}, {-67, 51, 45}, {-97, 40, 26}, {-61, 45, 57}, {-56, 61, 61}, {-70, 56, 58}, {-108, 41, 23}, {-99, 62, 40},
            {-70, 40, 62}, {-110, 62, 31}, {-80, 57, 61}, {-104, 62, 42}, {-114, 43, 32}, {-82, 60, 64}, {-80, 62, 65}, {-113, 46, 35},
            {-121, 43, 24}, {-88, 39, 65}, {-107, 61, 50}, {-118, 40, 50}, {-127, 62, 41}, {-130, 62, 42}, {-122, 40, 55}, {-129, 60, 47},
            {-99, 39, 79}, {-120, 41, 64}, {-128, 41, 60}, {-135, 40, 53}, {-128, 58, 66}, {-137, 60, 57}, {-119, 39, 78}, {-99, 48, 94}};
    /** Onde pode haver um ninho de abelha na Forest: alguns são colmeias, que não têm Honeybug. */
    public static final int[][] NESTS = {
            {-17, 68, 41}, {-22, 68, 39}, {25, 70, 41}, {23, 70, 46}, {-1, 81, 60}, {-9, 81, 58}, {-13, 103, 21}, {-11, 103, 13}, {-1, 84, 9}, {20, 88, 33}, {15, 88, 31},
            {18, 114, 79}, {16, 114, 87}};
    /** As paredes que escondem os Snoozles. */
    public static final int[][] WALLS = {{-126, 39, 74}, {-114, 39, 87}, {-70, 39, 68}, {-96, 40, 17}, {-95, 40, 42}};

    private SafariSites() { }
}
