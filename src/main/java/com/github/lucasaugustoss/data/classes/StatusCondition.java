package com.github.lucasaugustoss.data.classes;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.github.lucasaugustoss.App;
import com.github.lucasaugustoss.data.activationConditions.AbilityActivation;
import com.github.lucasaugustoss.data.activationConditions.FieldActivation;
import com.github.lucasaugustoss.data.activationConditions.StatusActivation;
import com.github.lucasaugustoss.data.messages.Message;
import com.github.lucasaugustoss.data.messages.MessageHandler;
import com.github.lucasaugustoss.data.objects.Data;
import com.github.lucasaugustoss.data.objects.effects.StatusConditionEffect;
import com.github.lucasaugustoss.data.objects.templates.StatusConditionTemplate;
import com.github.lucasaugustoss.simulator.Battle;
import com.github.lucasaugustoss.simulator.Damage;

public class StatusCondition implements MessagedObject {
    private StatusConditionTemplate template;

    private String name;
    private boolean volatileCondition;
    private StatusConditionTemplate[] similarConditions;
    private Move causingMove;
    private int counter;
    private Pokemon causer;
    private Move affectedMove;
    private StatusConditionEffect[] effects;
    private boolean stackable;

    private Message messages;

    private Map<String, Object> defaultParams;

    public StatusCondition ( // create
        StatusConditionTemplate template,
        Move causingMove, int counter, Pokemon causer, Move affectedMove
    ) {
        this.template = template;
        this.name = template.getName();
        this.volatileCondition = template.isVolatileCondition();
        this.similarConditions = template.getSimilarConditions();
        this.causingMove = causingMove;
        this.counter = counter;
        this.causer = causer;
        this.affectedMove = affectedMove;
        this.effects = template.getEffects();
        this.stackable = template.isStackable();
        this.messages = template.getMessages();
        this.defaultParams = template.getDefaultParams();
    }

    public StatusCondition ( // copy
        StatusCondition original,
        Move causingMove, int counter, Pokemon causer, Move affectedMove
    ) {
        this.template = original.template;
        this.name = original.name;
        this.volatileCondition = original.volatileCondition;
        this.similarConditions = original.similarConditions;
        this.causingMove = causingMove;
        this.counter = counter;
        this.causer = causer;
        this.affectedMove = affectedMove;
        this.effects = original.effects;
        this.stackable = original.stackable;
        this.messages = original.messages;
        this.defaultParams = original.defaultParams;
    }



    public StatusConditionTemplate getTemplate() {
        return template;
    }

    public String getName() {
        return name;
    }

    public boolean isVolatileCondition() {
        return volatileCondition;
    }

    public StatusConditionTemplate[] getSimilarConditions() {
        return similarConditions;
    }

    public Move getCausingMove() {
        return causingMove;
    }

    public int getCounter() {
        return counter;
    }

    public void setCounter(int counter) {
        this.counter = counter;
    }

    public Pokemon getCauser() {
        return causer;
    }

    public Move getAffectedMove() {
        return affectedMove;
    }

    public void setAffectedMove(Move affectedMove) {
        this.affectedMove = affectedMove;
    }

    public StatusConditionEffect[] getEffects() {
        return effects;
    }

    public Object activate(Pokemon pokemon, Pokemon opponent, Move move, Damage damage, int hit, boolean showMessages, StatusActivation activation) {
        if (App.battleStarted) {
            for (StatusConditionEffect effect : effects) {
                if (effect.shouldActivate(activation)) {
                    Object result = effect.activate(this, pokemon, opponent, move, damage, hit, showMessages, activation);

                    if (activation == StatusActivation.EndOfTurn) {
                        continue;
                    }

                    return result;
                }
            }
        }
        return null;
    }

    public StatusActivation[] getActivation() {
        if (effects == null) {
            return new StatusActivation[0];
        }

        List<StatusActivation> conditions = new ArrayList<>();

        for (StatusConditionEffect effect : effects) {
            for (StatusActivation condition : effect.getActivation()) {
                if (!conditions.contains(condition)) {
                    conditions.add(condition);
                }
            }
        }

        return conditions.toArray(new StatusActivation[0]);
    }

    public boolean isStackable() {
        return stackable;
    }

    public Message getMessages() {
        return messages;
    }

    public Map<String, Object> getDefaultParams() {
        return defaultParams;
    }



    public boolean compare(StatusCondition other) {
        return this.name.equals(other.name);
    }

    public boolean compare(StatusConditionTemplate template) {
        return this.name.equals(template.getName());
    }

    public boolean similar(StatusCondition other) {
        return Arrays.asList(similarConditions).stream().anyMatch(s -> s.getName().equals(other.name));
    }

    public boolean similar(StatusConditionTemplate template) {
        return Arrays.asList(similarConditions).stream().anyMatch(s -> s.getName().equals(template.getName()));
    }

    public boolean compareOrSimilar(StatusCondition other) {
        return compare(other) || similar(other);
    }

    public boolean compareOrSimilar(StatusConditionTemplate template) {
        return compare(template) || similar(template);
    }

    public Map<String, Object> convertParams(Map<String, Object> params) {
        Map<String, Object> newParams = new HashMap<>();

        for (Map.Entry<String, Object> param : params.entrySet()) {
            if (param.getValue() instanceof String p &&
                p.startsWith("random(")) {
                String[] parts = p.substring(7, p.length()-1).split(",");
                int min = Integer.parseInt(parts[0]);
                int max = Integer.parseInt(parts[1]);

                int result = (int) (Math.random()*(max-min+1) + min);
                newParams.put(param.getKey(), result);
            } else if (param.getValue() instanceof Double p &&
                       param.getKey().equals("Counter")) {
                int result = p.intValue();
                newParams.put(param.getKey(), result);
            } else {
                newParams.put(param.getKey(), param.getValue());
            }
        }

        return newParams;
    }

    public Map<String, Object> joinedParams(Map<String, Object> params) {
        Map<String, Object> newParams = new HashMap<>();

        String[] keys = new String[] {"Counter", "Causer", "Affected Move"};

        for (String key : keys) {
            if (params != null && params.containsKey(key)) {
                newParams.put(key, convertParams(params).get(key));
            } else if (defaultParams.containsKey(key)) {
                newParams.put(key, convertParams(defaultParams).get(key));
            }
        }

        return newParams;
    }



    public boolean immune(Pokemon target) {
        for (Type type : target.getTypes()) {
            if (!type.isSuppressed()) {
                for (Object immunity : type.getAdditionalImmunities()) {
                    if (immunity instanceof StatusConditionTemplate i &&
                        i.compare(this)) {
                        return true;
                    }
                }
            }
        }
        if (target.getAbility().shouldActivate(causingMove, AbilityActivation.TryStatusConditionOnUser) &&
            (boolean) target.getAbility().activate(target, null, causingMove, null, null, 0, this, null, null, 0, true, AbilityActivation.TryStatusConditionOnUser)) {
            return true;
        }

        return false;
    }

    public boolean targetProtected(Pokemon target, Pokemon causer, Move causingMove, boolean showMessages) {
        if (Battle.getWeather(causingMove).shouldActivate(FieldActivation.TryStatus) &&
            (boolean) Battle.getWeather(causingMove).activate(target, null, null, null, 0, this, null, 0, false, showMessages, FieldActivation.TryStatus)) {
            return true;
        }

        if (Battle.getTerrain().shouldActivate(FieldActivation.TryStatus) &&
            (boolean) Battle.getTerrain().activate(target, null, null, null, 0, this, null, 0, false, showMessages, FieldActivation.TryStatus)) {
            return true;
        }

        for (FieldCondition condition : Battle.generalField) {
            if (condition.shouldActivate(FieldActivation.TryStatus) &&
                (boolean) condition.activate(target, null, null, null, 0, this, null, 0, false, showMessages, FieldActivation.TryStatus)) {
                return true;
            }
        }

        for (FieldCondition condition : Battle.teams.get(target.getTeam()).getFieldConditions()) {
            if (target != causer &&
                condition.shouldActivate(FieldActivation.TryStatus) &&
                (boolean) condition.activate(target, null, null, null, 0, this, null, 0, false, showMessages, FieldActivation.TryStatus)) {
                return true;
            }
        }

        return false;
    }



    public StatusCondition cause(Move causingMove, Map<String, Object> params) {
        int counter = 0;
        Pokemon causer = null;
        Move affectedMove = null;


        params = joinedParams(params);

        if (params.containsKey("Counter")) {
            counter = (Integer) params.get("Counter");
        }

        if (params.containsKey("Causer")) {
            causer = (Pokemon) params.get("Causer");
        }

        if (params.containsKey("Affected Move")) {
            affectedMove = (Move) params.get("Affected Move");
        }

        return new StatusCondition(this, causingMove, counter, causer, affectedMove);
    }

    public boolean[] apply( // 0: sucesso, 1: não imune, 2: imprimir mensagem de falha
        Pokemon target, Object cause,
        Map<String, Object> params,
        boolean showMessages, boolean zPowered
    ) {
        if (Battle.faintCheck(target, null, false)) {
            return new boolean[] {false, true, true};
        }

        Move causingMove = null;
        if (cause instanceof Move c) causingMove = c;

        int counter = 0;
        Pokemon causer = null;
        Move affectedMove = null;

        if (cause instanceof Move c) {
            causer = c.getUser();
        } else if (cause instanceof Ability c) {
            causer = c.getPokemon();
        }

        params = joinedParams(params);

        if (params.containsKey("Counter")) {
            counter = (Integer) params.get("Counter");
        }

        if (params.containsKey("Causer")) {
            causer = (Pokemon) params.get("Causer");
        } else {
            params.put("Causer", causer);
        }

        if (params.containsKey("Affected Move")) {
            affectedMove = (Move) params.get("Affected Move");
        }

        if (immune(target)) {
            return new boolean[] {false, false, true};
        } else if (targetProtected(target, causer, causingMove, showMessages)) {
            return new boolean[] {false, true, false};
        } else {
            boolean hasCondition = false;
            StatusCondition copiedCondition = null;

            if (!volatileCondition) {
                if (target.getNonVolatileStatus().compare(Data.get().getStatusCondition("none"))) {
                    copiedCondition = cause(causingMove, params);
                    target.setNonVolatileStatus(copiedCondition);
                } else {
                    hasCondition = true;
                }
            } else {
                if (target.getVolatileStatus(this) == null || stackable) {
                    copiedCondition = cause(causingMove, params);
                    target.addVolatileStatus(copiedCondition);
                } else {
                    hasCondition = true;
                }
            }

            if (!hasCondition) {
                if (!target.isDummy()) {
                    if (showMessages) {
                        Map<String, String> names = new HashMap<>();
                        names.put("Pokemon", target.getName(true, false));
                        names.put("Number", String.valueOf(counter));
                        names.put("Causer", causer != null ? causer.getName(true, false) : "");
                        names.put("Move", affectedMove != null ? affectedMove.getName() : "");

                        if (causingMove != null && causingMove.getMessages() != null &&
                            causingMove.getMessages().hasMessage("start condition")) {
                            MessageHandler.add(causingMove.getMessages().getName(), "start condition", names);
                        } else if (messages != null) {
                            String key = "start";

                            if (cause instanceof Ability c) {
                                names.put("Ability", c.getName());
                                key = "start by ability";
                            } else if (cause instanceof Item c) {
                                names.put("Item", c.getName());
                                key = "start by item";
                            } else if (cause instanceof FieldCondition c) {
                                names.put("Field", c.getName());
                                key = "start by field";
                            } else if (cause instanceof Move && zPowered) {
                                key = "start Z";
                            }

                            MessageHandler.add(messages.getName(), key, names);
                        }
                    }

                    if (Arrays.asList(copiedCondition.getActivation()).contains(StatusActivation.Start)) {
                        copiedCondition.activate(target, causer, causingMove, null, 0, true, StatusActivation.Start);
                    }

                    if (causer != null && causer != target) {
                        if (causer.getAbility().shouldActivate(AbilityActivation.StatusConditionOnTarget)) {
                            causer.getAbility().activate(causer, target, causingMove, null, null, 0, copiedCondition, null, null, 0, true, AbilityActivation.StatusConditionOnTarget);
                        }

                        if (target.getAbility().shouldActivate(causingMove, AbilityActivation.StatusConditionOnUser)) {
                            target.getAbility().activate(target, causer, causingMove, null, null, 0, copiedCondition, null, null, 0, true, AbilityActivation.StatusConditionOnUser);
                        }
                    }
                }
                return new boolean[] {true, true, true};
            } else {
                StatusCondition repeatedCondition = null;
                if (!volatileCondition) {
                    if (target.getNonVolatileStatus().compareOrSimilar(this)) {
                        repeatedCondition = target.getNonVolatileStatus();
                    }
                } else {
                    if (target.hasVolatileOrSimilar(this)) {
                        repeatedCondition = target.getVolatileOrSimilar(this);
                    }
                }

                if (repeatedCondition != null) {
                    if (Arrays.asList(repeatedCondition.getActivation()).contains(StatusActivation.Repeat)) {
                        repeatedCondition.activate(target, null, null, null, 0, true, StatusActivation.Repeat);
                        return new boolean[] {true, true, true};
                    }

                    if (showMessages && messages != null) {
                        MessageHandler.add(messages.getName(), "repeat", Map.of(
                            "Pokemon", target.getName(true, false)
                        ));

                        return new boolean[] {false, true, false};
                    }
                }
                return new boolean[] {false, true, true};
            }
        }
    }

    public void end(Pokemon target, boolean showMessages) {
        if (!volatileCondition) {
            target.setNonVolatileStatus(Data.get().getStatusCondition("none").cause(null, null));
        } else {
            target.removeVolatileStatus(this, causer);
        }

        if (Arrays.asList(getActivation()).contains(StatusActivation.End)) {
            activate(target, causer, causingMove, null, 0, showMessages, StatusActivation.End);
        }

        if (messages != null && showMessages) {
            MessageHandler.add(messages.getName(), "end", Map.of(
                "Pokemon", target.getName(true, false),
                "Move", causingMove != null ? causingMove.getName() : ""
            ));
        }
    }
}