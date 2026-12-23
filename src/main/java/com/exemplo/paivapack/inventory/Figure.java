package com.exemplo.paivapack.inventory;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Team;

/** Um boneco de jogador para mostrar em uma tela. Nunca entra no mundo e não mostra o nome. */
public final class Figure extends RemotePlayer {
    private static final PlayerTeam NO_NAME = new PlayerTeam(new Scoreboard(), "paivapack");
    /** Nulo: usa a aparência do próprio perfil. */
    public volatile PlayerSkin skin;

    static { NO_NAME.setNameTagVisibility(Team.Visibility.NEVER); }

    /** @param id o jogo só desenha quem tem número; negativo para não bater com ninguém do mundo */
    public Figure(ClientLevel level, GameProfile profile, int id) {
        super(level, profile);
        setId(id);
    }

    @Override
    public PlayerTeam getTeam() { return NO_NAME; }

    @Override
    public PlayerSkin getSkin() { return skin == null ? super.getSkin() : skin; }
}
