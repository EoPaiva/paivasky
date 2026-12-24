package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;

/** Liga as funções de luta, mineração, fazenda e contas. A ordem é a dos painéis na tela. */
public final class Combat {
    private Combat() { }

    public static void register() {
        BlockChanges.register();
        SlayerHelp.register();
        BossHealth.register();
        EndIsland.register();
        Crimson.register();
        Kuudra.register();
        Dojo.register();
        Etherwarp.register();
        Diana.register();
        MiningTools.register();
        Farming.register();
        Deployables.register();
        DwarvenMap.register();
        PetTags.register();
        WandPreview.register();
        Counters.register();
        SmallThings.register();
        FairySouls.register();
        Rift.register();
        Forest.register(PaivaPack.config());
        Season.register(PaivaPack.config());
        Carnival.register(PaivaPack.config());
        Greenhouse.register(PaivaPack.config());
        MiningMore.register(PaivaPack.config());
        MineProfit.register(PaivaPack.config());
        Fights.register(PaivaPack.config());
        DungeonKeys.register();
        BloodCamp.register();
        FireFreeze.register();
        Clutter.register();
        SecondLives.register();
        Gyro.register();
        Terracottas.register();
        DungeonMore.register(PaivaPack.config());
        SeventhHelp.register(PaivaPack.config());
        DungeonSmall.register(PaivaPack.config());
        MageBeam.register();
        CrimsonMore.register(PaivaPack.config());
        SlayerMeter.register(PaivaPack.config());
        WitherShield.register();
    }
}
