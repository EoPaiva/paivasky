package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** O que o mod guarda do Garden de um perfil. */
public final class GardenBook {
    public List<Visits.Visit> visits = new ArrayList<>();
    /** Como o Composter estava da última vez; nulo até o jogador abrir o menu ou o Tab mostrar. */
    public Compost.Machine machine;
    /** Prontos para pegar, ou -1. */
    public int ready = -1;
    public Map<Compost.Up, Compost.Step> steps = new LinkedHashMap<>();
    /** O que ficou separado para a máquina; os visitantes não contam com isso. */
    public Map<String, Long> kept = new LinkedHashMap<>();
    /** Os níveis só aparecem no menu de melhorias; até lá a conta usa os do começo. */
    public boolean levels;
    /** Quanto ela deve durar, como o jogador escreveu: um tempo ou a hora de voltar. */
    public String away = "8h";
    /** Encher, em vez de cobrir só esse tempo. */
    public boolean fill;
    /** Gastar primeiro o que já é do jogador. */
    public boolean mine = true;
    /** O que os visitantes pedem não vai para a máquina. */
    public boolean visitorsFirst = true;
    public List<Contests.Result> contests = new ArrayList<>();
    /** O melhor ritmo que durou, por cultura. */
    public Map<String, Double> pace = new LinkedHashMap<>();
    /** A faixa que o jogador quer, e uma meta escrita por ele, por cultura. */
    public String goal = "GOLD";
    public Map<String, Long> goals = new LinkedHashMap<>();
}
