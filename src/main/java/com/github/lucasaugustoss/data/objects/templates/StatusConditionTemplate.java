package com.github.lucasaugustoss.data.objects.templates;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import com.github.lucasaugustoss.data.activationConditions.AbilityActivation;
import com.github.lucasaugustoss.data.activationConditions.FieldActivation;
import com.github.lucasaugustoss.data.activationConditions.StatusActivation;
import com.github.lucasaugustoss.data.classes.Ability;
import com.github.lucasaugustoss.data.classes.FieldCondition;
import com.github.lucasaugustoss.data.classes.Item;
import com.github.lucasaugustoss.data.classes.Move;
import com.github.lucasaugustoss.data.classes.Pokemon;
import com.github.lucasaugustoss.data.classes.StatusCondition;
import com.github.lucasaugustoss.data.classes.Type;
import com.github.lucasaugustoss.data.messages.Message;
import com.github.lucasaugustoss.data.messages.MessageHandler;
import com.github.lucasaugustoss.data.objects.Data;
import com.github.lucasaugustoss.data.objects.effects.StatusConditionEffect;
import com.github.lucasaugustoss.loader.dtos.StatusConditionEffectDTO;
import com.github.lucasaugustoss.simulator.Battle;

public class StatusConditionTemplate extends Template {
    private String name;
    private boolean volatileCondition;
    private String[] similarConditionIDs;
    private StatusConditionTemplate[] similarConditions;
    private StatusConditionEffectDTO[] effectDTOs;
    private StatusConditionEffect[] effects;
    private boolean stackable;
    private String messagesID;
    private Message messages;
    private Map<String, Object> defaultParams;

    public StatusConditionTemplate(
        int index, String id,
        String name, boolean volatileCondition, String[] similarConditionIDs,
        StatusConditionEffectDTO[] effectDTOs,
        boolean stackable,
        String messagesID,
        Map<String, Object> defaultParams
    ) {
        super(index, id);
        this.name = name;
        this.volatileCondition = volatileCondition;
        this.similarConditionIDs = similarConditionIDs;
        this.effectDTOs = effectDTOs;
        this.stackable = stackable;
        this.messagesID = messagesID;
        this.defaultParams = defaultParams;
    }

    public String getName() {
        return name;
    }

    public boolean isVolatileCondition() {
        return volatileCondition;
    }

    public String[] getSimilarConditionIDs() {
        return similarConditionIDs;
    }

    public StatusConditionTemplate[] getSimilarConditions() {
        return similarConditions;
    }

    public StatusConditionEffectDTO[] getEffectDTOs() {
        return effectDTOs;
    }

    public StatusConditionEffect[] getEffects() {
        return effects;
    }

    public boolean isStackable() {
        return stackable;
    }

    public String getMessagesID() {
        return messagesID;
    }

    public Message getMessages() {
        return messages;
    }

    public Map<String, Object> getDefaultParams() {
        return defaultParams;
    }



    public void setSimilarConditions(StatusConditionTemplate[] similarConditions) {
        this.similarConditions = similarConditions;
    }

    public void setEffects(StatusConditionEffect[] effects) {
        this.effects = effects;
    }

    public void setMessages(Message messages) {
        this.messages = messages;
    }

    public boolean compare(StatusConditionTemplate other) {
        return this.name.equals(other.name);
    }

    public boolean compare(StatusCondition condition) {
        return this.name.equals(condition.getName());
    }

    public boolean similar(StatusConditionTemplate other) {
        return Arrays.asList(similarConditions).stream().anyMatch(s -> s.name.equals(other.name));
    }

    public boolean similar(StatusCondition condition) {
        return Arrays.asList(similarConditions).stream().anyMatch(s -> s.name.equals(condition.getName()));
    }

    public boolean compareOrSimilar(StatusConditionTemplate other) {
        return compare(other) || similar(other);
    }

    public boolean compareOrSimilar(StatusCondition condition) {
        return compare(condition) || similar(condition);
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
        if (target.getAbility().shouldActivate(AbilityActivation.TryStatusConditionOnUser) &&
            (boolean) target.getAbility().activate(target, null, null, null, null, 0, new StatusCondition(this, null, 0, null, null), null, null, 0, true, AbilityActivation.TryStatusConditionOnUser)) {
            return true;
        }

        return false;
    }

    public boolean targetProtected(Pokemon target, Pokemon causer, Move causingMove, boolean showMessages) {
        if (Battle.getWeather(causingMove).shouldActivate(FieldActivation.TryStatus) &&
            (boolean) Battle.getWeather(causingMove).activate(target, null, null, null, 0, new StatusCondition(this, null, 0, null, null), null, 0, false, showMessages, FieldActivation.TryStatus)) {
            return true;
        }

        if (Battle.getTerrain().shouldActivate(FieldActivation.TryStatus) &&
            (boolean) Battle.getTerrain().activate(target, null, null, null, 0, new StatusCondition(this, null, 0, null, null), null, 0, false, showMessages, FieldActivation.TryStatus)) {
            return true;
        }

        for (FieldCondition condition : Battle.generalField) {
            if (condition.shouldActivate(FieldActivation.TryStatus) &&
                (boolean) condition.activate(target, null, null, null, 0, new StatusCondition(this, null, 0, null, null), null, 0, false, showMessages, FieldActivation.TryStatus)) {
                return true;
            }
        }

        for (FieldCondition condition : Battle.teams.get(target.getTeam()).getFieldConditions()) {
            if (target != causer &&
                condition.shouldActivate(FieldActivation.TryStatus) &&
                (boolean) condition.activate(target, null, null, null, 0, new StatusCondition(this, null, 0, null, null), null, 0, false, showMessages, FieldActivation.TryStatus)) {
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
            return new boolean[] {false, false, false};
        } else if (targetProtected(target, causer, causingMove, showMessages)) {
            return new boolean[] {false, true, false};
        } else {
            boolean hasCondition = false;
            StatusCondition createdCondition = null;

            if (!volatileCondition) {
                if (target.getNonVolatileStatus().compare(Data.get().getStatusCondition("none"))) {
                    createdCondition = cause(causingMove, params);
                    target.setNonVolatileStatus(createdCondition);
                } else {
                    hasCondition = true;
                }
            } else {
                if (target.getVolatileStatus(this) == null || stackable) {
                    createdCondition = cause(causingMove, params);
                    target.addVolatileStatus(createdCondition);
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

                    if (Arrays.asList(createdCondition.getActivation()).contains(StatusActivation.Start)) {
                        createdCondition.activate(target, causer, causingMove, null, 0, true, StatusActivation.Start);
                    }

                    if (causer != null && causer != target) {
                        if (causer.getAbility().shouldActivate(AbilityActivation.StatusConditionOnTarget)) {
                            causer.getAbility().activate(causer, target, causingMove, null, null, 0, createdCondition, null, null, 0, true, AbilityActivation.StatusConditionOnTarget);
                        }

                        if (target.getAbility().shouldActivate(causingMove, AbilityActivation.StatusConditionOnUser)) {
                            target.getAbility().activate(target, causer, causingMove, null, null, 0, createdCondition, null, null, 0, true, AbilityActivation.StatusConditionOnUser);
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

                    if (showMessages && messages != null &&
                        messages.hasMessage("repeat")) {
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
}
