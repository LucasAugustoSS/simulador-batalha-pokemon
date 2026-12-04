package com.github.lucasaugustoss.simulator.actions;

import com.github.lucasaugustoss.data.classes.Pokemon;
import com.github.lucasaugustoss.simulator.Battle;

public class ActionTarget {
    public int team;
    public int slot;

    public ActionTarget(int team, int slot) {
        this.team = team;
        this.slot = slot;
    }

    public ActionTarget(Integer[] position) {
        this.team = position[0];
        this.slot = position[1];
    }

    public ActionTarget(Pokemon pokemon) {
        team = pokemon.getTeam();
        slot = Battle.getSlot(pokemon);
    }

    public Pokemon convertTarget() {
        if (team < 0 || slot < 0) {
            return null;
        }

        if (slot < 0 || slot >= Battle.teams.get(team).getActivePokemon().length) {
            return null;
        }
        return Battle.teams.get(team).getActivePokemon()[slot];
    }
}
