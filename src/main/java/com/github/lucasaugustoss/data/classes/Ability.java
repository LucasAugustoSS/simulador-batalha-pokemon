package com.github.lucasaugustoss.data.classes;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.github.lucasaugustoss.App;
import com.github.lucasaugustoss.data.activationConditions.AbilityActivation;
import com.github.lucasaugustoss.data.messages.Message;
import com.github.lucasaugustoss.data.objects.Data;
import com.github.lucasaugustoss.data.objects.effects.AbilityEffect;
import com.github.lucasaugustoss.data.objects.templates.AbilityTemplate;
import com.github.lucasaugustoss.data.objects.templates.PokemonTemplate;
import com.github.lucasaugustoss.data.properties.moves.InherentProperty;
import com.github.lucasaugustoss.simulator.Damage;

public class Ability implements MessagedObject {
    private AbilityTemplate template;

    private String name;
    private AbilityEffect[] effects;
    private boolean notTransferable;
    private boolean notReplaceable;
    private boolean notSuppressable;
    private boolean ignorable;
    private PokemonTemplate exclusiveUser;
    private Message messages;

    private boolean active;
    private boolean persistentEffectActive;
    private Move affectedMove;
    private int counter;

    private Pokemon pokemon;

    public Ability( // create
        AbilityTemplate template, boolean active, Pokemon pokemon
    ) {
        this.template = template;
        this.name = template.getName();
        this.effects = template.getEffects();
        this.notTransferable = template.isNotTransferable();
        this.notReplaceable = template.isNotReplaceable();
        this.notSuppressable = template.isNotSuppressable();
        this.ignorable = template.isIgnorable();
        this.exclusiveUser = template.getExclusiveUser();
        this.messages = template.getMessages();
        this.active = active;
        this.pokemon = pokemon;
    }

    public Ability( // copy
        Ability original, boolean active, Pokemon pokemon
    ) {
        this.template = original.template;
        this.name = original.name;
        this.effects = original.effects;
        this.notTransferable = original.notTransferable;
        this.notReplaceable = original.notReplaceable;
        this.notSuppressable = original.notSuppressable;
        this.ignorable = original.ignorable;
        this.exclusiveUser = original.exclusiveUser;
        this.messages = original.messages;
        this.active = active;
        this.pokemon = pokemon;
    }



    public AbilityTemplate getTemplate() {
        return template;
    }

    public String getName() {
        return name;
    }

    public AbilityEffect[] getEffects() {
        return effects;
    }

    public AbilityActivation[] getConditions() {
        List<AbilityActivation> conditions = new ArrayList<>();

        for (AbilityEffect effect : effects) {
            for (AbilityActivation condition : effect.getActivation()) {
                if (!conditions.contains(condition)) {
                    conditions.add(condition);
                }
            }
        }

        return conditions.toArray(new AbilityActivation[0]);
    }

    public Object activate(Pokemon self, Pokemon opponent, Move move, Type type, Damage damage, int hit, StatusCondition statusCondition, FieldCondition fieldCondition, Stat stat, int statChangeStages, boolean showMessages, AbilityActivation condition) {
        if (App.battleStarted && (
            exclusiveUser == null || pokemon.compare(exclusiveUser, true)
        )) {
            for (AbilityEffect effect : effects) {
                if (effect.shouldActivate(move, condition)) {
                    Object result = effect.activate(this, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition);

                    if (condition != AbilityActivation.AfterActivation &&
                        shouldActivate(AbilityActivation.AfterActivation)) {
                        activate(self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, AbilityActivation.AfterActivation);
                    }

                    return result;
                }
            }
        }
        return null;
    };

    public boolean isNotTransferable() {
        return notTransferable;
    }

    public boolean isNotReplaceable() {
        return notReplaceable;
    }

    public boolean isNotSuppressable() {
        return notSuppressable;
    }

    public boolean isIgnorable() {
        return ignorable;
    }

    public PokemonTemplate getExclusiveUser() {
        return exclusiveUser;
    }

    public Message getMessages() {
        return messages;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean persistentIsActive() {
        return persistentEffectActive;
    }

    public void setPersistentActive(boolean persistentEffectActive) {
        this.persistentEffectActive = persistentEffectActive;
    }

    public Move getAffectedMove() {
        return affectedMove;
    }

    public void setAffectedMove(Move affectedMove) {
        this.affectedMove = affectedMove;
    }

    public int getCounter() {
        return counter;
    }

    public void setCounter(int counter) {
        this.counter = counter;
    }

    public boolean shouldActivate(AbilityActivation condition) {
        if (!active) {
            return false;
        }

        if (exclusiveUser != null && !pokemon.compare(exclusiveUser, true)) {
            return false;
        }

        if (condition != null &&
            !Arrays.asList(getConditions()).contains(condition)) {
            return false;
        }

        if (pokemon.getVolatileStatus(Data.get().getStatusCondition("suppressed_ability")) != null &&
            condition != AbilityActivation.Removed) {
            return false;
        }

        return true;
    }

    public boolean shouldActivate(Move move, AbilityActivation condition) {
        if (move == null) {
            return shouldActivate(condition);
        }

        if (!active) {
            return false;
        }

        if (exclusiveUser != null && !pokemon.compare(exclusiveUser, true)) {
            return false;
        }

        if (condition != null &&
            !Arrays.asList(getConditions()).contains(condition)) {
            return false;
        }

        if (move.targetsOpponent(true) && move.getUser() != pokemon && ignorable) {
            if (move.hasInherentProperty(InherentProperty.IgnoresAbility)) {
                return false;
            }
            if (move.getUser().getAbility().shouldActivate(AbilityActivation.IgnoreAbility) &&
                (boolean) move.getUser().getAbility().activate(move.getUser(), pokemon, move, null, null, 0, null, null, null, 0, true, AbilityActivation.IgnoreAbility)) {
                return false;
            }
        }

        if (pokemon.getVolatileStatus(Data.get().getStatusCondition("suppressed_ability")) != null &&
            condition != AbilityActivation.Removed) {
            return false;
        }

        return true;
    }

    public Pokemon getPokemon() {
        return pokemon;
    }

    public boolean compare(Ability other) {
        return this.name.equals(other.name);
    }

    public boolean compare(AbilityTemplate template) {
        return this.name.equals(template.getName());
    }
}