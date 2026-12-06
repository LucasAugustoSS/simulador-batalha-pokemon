package com.github.lucasaugustoss.simulator.teams;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.github.lucasaugustoss.data.classes.FieldCondition;
import com.github.lucasaugustoss.data.classes.Move;
import com.github.lucasaugustoss.data.classes.Pokemon;
import com.github.lucasaugustoss.data.objects.Data;
import com.github.lucasaugustoss.data.properties.other.BattleFormat;
import com.github.lucasaugustoss.simulator.Battle;

public class Team {
    private int teamNumber;
    private List<Pokemon> team;
    private int remainingPokemon;

    private Pokemon[] activePokemon;
    private Integer[] activeIndexes;
    private List<Integer> queuedIndexes;

    private List<FieldCondition> field;
    private List<Move> delayedMoves;

    private boolean pokemonFaintedThisTurn;
    private boolean pokemonFaintedLastTurn;

    private boolean megaEvolutionUsed;
    private boolean megaEvolutionReadied;
    private boolean zMoveUsed;
    private boolean zMoveReadied;
    private boolean ultraBurstUsed;
    private boolean ultraBurstReadied;
    private boolean terastallizationUsed;
    private boolean terastallizationReadied;

    public Team(int teamNumber, List<Pokemon> team, BattleFormat format) {
        this.teamNumber = teamNumber;
        this.team = team;
        remainingPokemon = team.size();

        int activeSlots = format == BattleFormat.Singles ? 1 : 2;
        activePokemon = new Pokemon[activeSlots];
        activeIndexes = new Integer[activeSlots];

        for (int i = 0; i < activeSlots; i++) {
            if (team.size() > i) {
                activePokemon[i] = team.get(i);
                activeIndexes[i] = i;
            }
        }

        queuedIndexes = new ArrayList<>();

        field = new ArrayList<>();
        delayedMoves = new ArrayList<>();
    }

    public int getTeamNumber() {
        return teamNumber;
    }

    public List<Pokemon> getTeam() {
        return team;
    }

    public void setTeam(List<Pokemon> team) {
        this.team = team;
    }

    public int getRemainingPokemon() {
        return remainingPokemon;
    }

    public void setRemainingPokemon(int remainingPokemon) {
        this.remainingPokemon = remainingPokemon;
    }

    public Pokemon[] getActivePokemon() {
        return activePokemon;
    }

    public Pokemon getActivePokemon(int slot) {
        return activePokemon[slot];
    }

    public void switchActivePokemon(int slot, Pokemon incomingPokemon) {
        activePokemon[slot] = incomingPokemon;
        int incomingIndex = incomingPokemon != null && team.contains(incomingPokemon) ?
            team.indexOf(incomingPokemon) : -1;
        activeIndexes[slot] = incomingIndex;
    }

    public List<Pokemon> getInactivePokemon() {
        List<Pokemon> inactivePokemon = new ArrayList<>(team);
        inactivePokemon.removeIf(p -> Arrays.asList(activePokemon).contains(p));
        return inactivePokemon;
    }

    public Integer[] getActiveIndexes() {
        return activeIndexes;
    }

    public int nextIndex(int slot) {
        int currentIndex = activeIndexes[slot];

        for (int i = 1; i < team.size(); i++) {
            int nextIndex = (currentIndex + i) % team.size();
            Pokemon nextPokemon = team.get(nextIndex);

            if (nextPokemon != null &&
                !Arrays.asList(activePokemon).contains(nextPokemon) &&
                !Battle.faintCheck(nextPokemon, null, false)) {
                return nextIndex;
            }
        }

        return -1;
    }

    public List<Integer> getQueuedIndexes() {
        return queuedIndexes;
    }

    public void queueIndex(Integer index) {
        queuedIndexes.add(index);
    }

    public void dequeueIndex(Integer index) {
        queuedIndexes.remove(index);
    }

    public List<FieldCondition> getFieldConditions() {
        return field;
    }

    public void setFieldConditions(List<FieldCondition> field) {
        this.field = field;
    }

    public void addFieldCondition(FieldCondition condition) {
        field.add(condition);
    }

    public void removeFieldCondition(FieldCondition condition) {
        if (field.contains(condition)) {
            field.set(
                field.indexOf(condition),
                new FieldCondition(Data.get().getFieldCondition("placeholder"), 0, 0, null, null, teamNumber)
            );
        }
    }

    public void cleanFieldConditions() {
        field.removeIf(c -> c.compare(Data.get().getFieldCondition("placeholder")));
    }

    public List<Move> getDelayedMoves() {
        return delayedMoves;
    }

    public void setDelayedMoves(List<Move> delayedMoves) {
        this.delayedMoves = delayedMoves;
    }

    public void addDelayedMove(Move move) {
        delayedMoves.add(move);
    }

    public void removeDelayedMove(Move move) {
        if (delayedMoves.contains(move)) {
            delayedMoves.set(
                delayedMoves.indexOf(move),
                new Move(Data.get().getMove("_placeholder_"), move.getUser())
            );
        }
    }

    public void cleanDelayedMoves() {
        delayedMoves.removeIf(m -> m.compare(Data.get().getMove("_placeholder_")));
    }

    public boolean pokemonFaintedThisTurn() {
        return pokemonFaintedThisTurn;
    }

    public void setPokemonFaintedThisTurn(boolean fainted) {
        pokemonFaintedThisTurn = fainted;
    }

    public boolean pokemonFaintedLastTurn() {
        return pokemonFaintedLastTurn;
    }

    public void setPokemonFaintedLastTurn(boolean fainted) {
        pokemonFaintedLastTurn = fainted;
    }

    public boolean megaEvolutionUsed() {
        return megaEvolutionUsed;
    }

    public void setMegaEvolutionUsed(boolean used) {
        megaEvolutionUsed = used;
    }

    public boolean megaEvolutionReadied() {
        return megaEvolutionReadied;
    }

    public void setMegaEvolutionReadied(boolean readied) {
        megaEvolutionReadied = readied;
    }

    public boolean zMoveUsed() {
        return zMoveUsed;
    }

    public void setZMoveUsed(boolean used) {
        zMoveUsed = used;
    }

    public boolean zMoveReadied() {
        return zMoveReadied;
    }

    public void setZMoveReadied(boolean readied) {
        zMoveReadied = readied;
    }

    public boolean ultraBurstUsed() {
        return ultraBurstUsed;
    }

    public void setUltraBurstUsed(boolean used) {
        ultraBurstUsed = used;
    }

    public boolean ultraBurstReadied() {
        return ultraBurstReadied;
    }

    public void setUltraBurstReadied(boolean readied) {
        ultraBurstReadied = readied;
    }

    public boolean terastallizationUsed() {
        return terastallizationUsed;
    }

    public void setTerastallizationUsed(boolean used) {
        terastallizationUsed = used;
    }

    public boolean terastallizationReadied() {
        return terastallizationReadied;
    }

    public void setTerastallizationReadied(boolean readied) {
        terastallizationReadied = readied;
    }
}
