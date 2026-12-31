package com.exemplo.paivapack.core;

/**
 * Qual navegação vale agora na dungeon. Só uma por vez, e só esta classe decide: cada rota pergunta aqui antes de fazer conta ou desenhar.
 * Marcar um mob nunca cria rota nenhuma.
 */
public enum Guide {
    NONE,
    /** A próxima porta no caminho do sangue, e mais nada. */
    BLOOD,
    /** Os modos de limpar salas, que o jogador liga por conta própria. */
    CLEAR,
    /** Os secrets da sala em que o jogador está. */
    SECRETS,
    /** Com a chave na mão, até a porta que ela abre. */
    KEY;

    /** O que se sabe da sala do jogador. UNKNOWN: ainda não foi reconhecida, então nada nela serve de destino. */
    public enum Room { UNKNOWN, DIRTY, CLEAN }

    /**
     * @param rush    o Blood rusher está ligado
     * @param opened  a sala do sangue já abriu nesta corrida
     * @param clear   um dos modos de limpar ainda tem o que fazer
     * @param secrets o jogador quer ver os secrets
     * @param patient   só depois de a sala ficar limpa
     * @param done    todos os secrets desta sala já foram pegos
     * @param key     há uma chave na mão do time, e o caminho até a porta está ligado
     */
    public record Now(boolean dungeon, boolean boss, boolean rush, boolean opened, boolean clear, boolean secrets, boolean patient, Room room, boolean done, boolean key) { }

    public static Guide of(Now n) {
        if (!n.dungeon || n.boss) return NONE;
        if (n.rush && !n.opened) return BLOOD;
        if (n.clear) return CLEAR;
        if (n.secrets && !n.done && (n.room == Room.CLEAN || n.room == Room.DIRTY && !n.patient)) return SECRETS;
        return n.key ? KEY : NONE;
    }
}
