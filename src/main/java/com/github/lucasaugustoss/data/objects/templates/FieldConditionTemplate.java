package com.github.lucasaugustoss.data.objects.templates;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.github.lucasaugustoss.data.activationConditions.AbilityActivation;
import com.github.lucasaugustoss.data.activationConditions.FieldActivation;
import com.github.lucasaugustoss.data.classes.Ability;
import com.github.lucasaugustoss.data.classes.FieldCondition;
import com.github.lucasaugustoss.data.classes.Move;
import com.github.lucasaugustoss.data.classes.Pokemon;
import com.github.lucasaugustoss.data.messages.Message;
import com.github.lucasaugustoss.data.messages.MessageHandler;
import com.github.lucasaugustoss.data.objects.Data;
import com.github.lucasaugustoss.data.objects.effects.FieldConditionEffect;
import com.github.lucasaugustoss.data.properties.fieldConditions.FieldConditionType;
import com.github.lucasaugustoss.loader.dtos.FieldConditionEffectDTO;
import com.github.lucasaugustoss.simulator.Battle;

public class FieldConditionTemplate extends Template {
    private String name;
    private FieldConditionType type;
    private FieldConditionEffectDTO[] effectDTOs;
    private FieldConditionEffect[] effects;
    private String messagesID;
    private Message messages;
    private Map<String, Integer> defaultParams;

    public FieldConditionTemplate(
        int index, String id,
        String name, FieldConditionType type,
        FieldConditionEffectDTO[] effectDTOs,
        String messagesID,
        Map<String, Integer> defaultParams
    ) {
        super(index, id);
        this.name = name;
        this.type = type;
        this.effectDTOs = effectDTOs;
        this.messagesID = messagesID;
        this.defaultParams = defaultParams;
    }

    public String getName() {
        return name;
    }

    public FieldConditionType getType() {
        return type;
    }

    public FieldConditionEffectDTO[] getEffectDTOs() {
        return effectDTOs;
    }

    public FieldConditionEffect[] getEffects() {
        return effects;
    }

    public String getMessagesID() {
        return messagesID;
    }

    public Message getMessages() {
        return messages;
    }

    public Map<String, Integer> getDefaultParams() {
        return defaultParams;
    }



    public void setEffects(FieldConditionEffect[] effects) {
        this.effects = effects;
    }

    public void setMessages(Message messages) {
        this.messages = messages;
    }

    public boolean compare(FieldConditionTemplate other) {
        return this.name.equals(other.name);
    }

    public boolean compare(FieldCondition condition) {
        return this.name.equals(condition.getName());
    }

    public Map<String, Integer> joinedParams(Map<String, Integer> params) {
        Map<String, Integer> newParams = new HashMap<>();

        String[] keys = new String[] {"Timer", "Counter"};

        for (String key : keys) {
            if (params != null && params.containsKey(key)) {
                newParams.put(key, params.get(key));
            } else if (defaultParams.containsKey(key)) {
                newParams.put(key, defaultParams.get(key));
            }
        }

        return newParams;
    }



    public FieldCondition cause(
        Object cause, Pokemon causer,
        Map<String, Integer> params
    ) {
        return cause(cause, causer, -1, params);
    }
    
    public FieldCondition cause(
        Object cause, Pokemon causer, int field,
        Map<String, Integer> params
    ) {
        int timer = -1;
        int counter = 0;

        params = joinedParams(params);

        if (params.containsKey("Timer")) {
            timer = params.get("Timer");
        }

        if (params.containsKey("Counter")) {
            counter = params.get("Counter");
        }

        return new FieldCondition(this, timer, counter, cause, causer, field);
    }



    public boolean[] apply(
        Object cause, boolean test,
        Map<String, Integer> params,
        boolean showMessages
    ) {
        return apply(cause, test, -1, params, showMessages);
    }

    public boolean[] apply( // 0: sucesso; 1: imprimir mensagem de falha
        Object cause, boolean test,
        int team,
        Map<String, Integer> params,
        boolean showMessages
    ) {
        Pokemon causer = null;
        if (cause instanceof Ability c) {
            causer = c.getPokemon();
        } else if (cause instanceof Move c) {
            causer = c.getUser();
        }

        boolean alreadyActive = false;
        boolean cantOverride = false;

        if (type == FieldConditionType.Weather && Battle.getTrueWeather().compare(this) ||
            type == FieldConditionType.Terrain && Battle.getTerrain().compare(this)) {
            alreadyActive = true;
        } else if (type != FieldConditionType.Weather && type != FieldConditionType.Terrain) {
            for (FieldCondition condition : Battle.generalField) {
                if (condition.compare(this)) {
                    alreadyActive = true;

                    if (condition.shouldActivate(FieldActivation.Repeat)) {
                        boolean success;
                        if (test) {
                            success = condition.shouldActivate(FieldActivation.TryRepeat) ?
                                (boolean) condition.activate(causer, null, null, null, 0, null, null, 0, false, true, FieldActivation.TryRepeat) : true;
                        } else {
                            success = (boolean) condition.activate(causer, null, null, null, 0, null, null, 0, false, true, FieldActivation.Repeat);
                        }

                        return new boolean[] {success, true};
                    }
                }
            }
            if (team != -1) {
                for (FieldCondition condition : Battle.teams.get(team).getFieldConditions()) {
                    if (condition.compare(this)) {
                        alreadyActive = true;

                        if (condition.shouldActivate(FieldActivation.Repeat)) {
                            boolean success;
                            if (test) {
                                success = condition.shouldActivate(FieldActivation.TryRepeat) ?
                                    (boolean) condition.activate(causer, null, null, null, 0, null, null, 0, false, true, FieldActivation.TryRepeat) : true;
                            } else {
                                success = (boolean) condition.activate(causer, null, null, null, 0, null, null, 0, false, true, FieldActivation.Repeat);
                            }

                            return new boolean[] {success, true};
                        }
                    }
                }
            }
        }

        boolean isPrimalWeather = compare(Data.get().getFieldCondition("desolate_land")) || compare(Data.get().getFieldCondition("primordial_sea")) || compare(Data.get().getFieldCondition("delta_stream"));
        boolean primalWeatherActive = Battle.getTrueWeather().compare(Data.get().getFieldCondition("desolate_land")) || Battle.getTrueWeather().compare(Data.get().getFieldCondition("primordial_sea")) || Battle.getTrueWeather().compare(Data.get().getFieldCondition("delta_stream"));

        if (!isPrimalWeather && primalWeatherActive) {
            if (showMessages) {
                MessageHandler.add(Battle.getTrueWeather().getMessages().getName(), "fail replace", null);
            }
            cantOverride = true;
        }

        if (!alreadyActive && !cantOverride) {
            if (!test) {
                if (showMessages && messages != null) {
                    Map<String, String> names = new HashMap<>();
                    names.put("Pokemon", causer.getName(true, false));
                    names.put("Team", String.valueOf(team));

                    String key = "start";

                    if (cause instanceof Ability c) {
                        names.put("Ability", c.getName());
                        key = "start by ability";
                    }

                    MessageHandler.add(messages.getName(), key, names);
                }

                FieldCondition newCondition = cause(cause, causer, team, params);
                if (newCondition != null) {
                    if (type == FieldConditionType.Weather) {
                        Battle.setWeather(newCondition);
                    } else if (type == FieldConditionType.Terrain) {
                        Battle.setTerrain(newCondition);
                    } else if (team == -1) {
                        Battle.generalField.add(newCondition);
                    } else {
                        Battle.teams.get(team).addFieldCondition(newCondition);
                    }

                    for (FieldConditionEffect effect : newCondition.getEffects()) {
                        if (effect.shouldActivate(FieldActivation.Start)) {
                            newCondition.activate(null, null, null, null, 0, null, null, 0, false, true, FieldActivation.Start);
                        }
                    }

                    List<Pokemon> activationList;
                    if (team == -1) {
                        activationList = Battle.orderActivePokemonList();
                    } else {
                        activationList = Battle.getActivePokemon(team);
                    }

                    for (Pokemon pokemon : activationList) {
                        if (pokemon.getAbility().shouldActivate(AbilityActivation.FieldConditionStart)) {
                            pokemon.getAbility().activate(pokemon, causer, null, null, null, 0, null, new FieldCondition(this, 0, 0, null, null, team), null, 0, true, AbilityActivation.FieldConditionStart);
                        }
                    }
                }
            }

            return new boolean[] {true, true};
        }

        return new boolean[] {false, !cantOverride};
    }
}
