package com.github.lucasaugustoss.loader.factories;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.github.lucasaugustoss.data.activationConditions.AbilityActivation;
import com.github.lucasaugustoss.data.classes.Ability;
import com.github.lucasaugustoss.data.classes.FieldCondition;
import com.github.lucasaugustoss.data.classes.MessagedObject;
import com.github.lucasaugustoss.data.classes.Pokemon;
import com.github.lucasaugustoss.data.classes.StatusCondition;
import com.github.lucasaugustoss.data.classes.Type;
import com.github.lucasaugustoss.data.classes.effectFunctions.AbilityEffectFunction;
import com.github.lucasaugustoss.data.messages.Message;
import com.github.lucasaugustoss.data.messages.MessageHandler;
import com.github.lucasaugustoss.data.messages.MessageStorage;
import com.github.lucasaugustoss.data.objects.effects.AbilityEffect;
import com.github.lucasaugustoss.data.objects.templates.AbilityTemplate;
import com.github.lucasaugustoss.data.objects.templates.FieldConditionTemplate;
import com.github.lucasaugustoss.data.objects.templates.ItemTemplate;
import com.github.lucasaugustoss.data.objects.templates.MoveTemplate;
import com.github.lucasaugustoss.data.objects.templates.PokemonTemplate;
import com.github.lucasaugustoss.data.objects.templates.StatTemplate;
import com.github.lucasaugustoss.data.objects.templates.StatusConditionTemplate;
import com.github.lucasaugustoss.data.objects.templates.TypeTemplate;
import com.github.lucasaugustoss.data.properties.moves.Category;
import com.github.lucasaugustoss.data.properties.moves.InherentProperty;
import com.github.lucasaugustoss.data.properties.moves.MoveType;
import com.github.lucasaugustoss.data.properties.moves.TemporaryProperty;
import com.github.lucasaugustoss.data.properties.other.DamageSource;
import com.github.lucasaugustoss.data.properties.stats.StatName;
import com.github.lucasaugustoss.loader.dtos.AbilityEffectDTO;
import com.github.lucasaugustoss.loader.factories.otherEffects.OtherAbilityEffects;
import com.github.lucasaugustoss.loader.factories.tools.FactoryTools;
import com.github.lucasaugustoss.simulator.Battle;
import com.github.lucasaugustoss.simulator.Damage;
import com.github.lucasaugustoss.simulator.teams.Team;

public class AbilityEffectFactory {
    public static AbilityEffect buildEffect(
        AbilityEffectDTO dto,
        Map<String, PokemonTemplate> pokemonMap,
        Map<String, TypeTemplate> typeMap,
        Map<String, MoveTemplate> moveMap,
        Map<String, StatTemplate> statMap,
        Map<String, ItemTemplate> itemMap,
        Map<String, StatusConditionTemplate> statusConditionMap,
        Map<String, FieldConditionTemplate> fieldConditionMap,
        Map<String, AbilityTemplate> abilityMap
    ) {
        if (dto == null) {
            return null;
        }

        String type = dto.type;
        boolean sheerForceNegated = dto.sheerForceNegated;
        AbilityActivation[] activation = FactoryTools.convertEnumArray(dto.activation, AbilityActivation.class).toArray(new AbilityActivation[0]);
        AbilityEffectFunction effect = null;

        switch (type) {
            case "print_message":
                effect = buildPrintMessage(dto, abilityMap);
                break;

            case "modify_stat":
                effect = buildModifyStat(dto, typeMap, statusConditionMap, fieldConditionMap);
                break;

            case "modify_stat_any":
                effect = buildModifyStatAny(dto, statMap, fieldConditionMap);
                break;

            case "modify_stat_stages":
                effect = buildModifyStatStages(dto);
                break;

            case "modify_power":
                effect = buildModifyPower(dto, typeMap, fieldConditionMap, abilityMap);
                break;

            case "modify_damage":
                effect = buildModifyDamage(dto);
                break;

            case "modify_indirect_damage":
                effect = buildModifyIndirectDamage(dto, statusConditionMap);
                break;

            case "block_move":
                effect = buildBlockMove(dto, typeMap, moveMap);
                break;

            case "block_move_all":
                effect = buildBlockMoveAll(dto, moveMap);
                break;

            case "stat_change":
                effect = buildStatChange(dto, abilityMap, typeMap, fieldConditionMap);
                break;

            case "block_stat_drops":
                effect = buildBlockStatDrops(dto, statMap);
                break;

            case "ignore_stats":
                effect = buildIgnoreStats(dto, statMap);
                break;

            case "status_condition":
                effect = buildStatusCondition(dto, statusConditionMap);
                break;

            case "cure_status":
                effect = buildCureStatus(dto, statusConditionMap, fieldConditionMap);
                break;

            case "status_immunity":
                effect = buildStatusImmunity(dto, statusConditionMap);
                break;

            case "set_weather":
                effect = buildSetWeather(dto, pokemonMap, itemMap, fieldConditionMap);
                break;

            case "set_primal_weather":
                effect = buildSetPrimalWeather(dto, fieldConditionMap);
                break;

            case "set_terrain":
                effect = buildSetTerrain(dto, fieldConditionMap);
                break;

            case "paradox_field_and_boost":
                effect = buildParadoxFieldAndBoost(dto, fieldConditionMap);
                break;

            case "clear_field":
                effect = buildClearField(dto, fieldConditionMap);
                break;

            case "chip_damage":
                effect = buildChipDamage(dto, statusConditionMap, fieldConditionMap);
                break;

            case "stop_damage":
                effect = buildStopDamage(dto, fieldConditionMap);
                break;

            case "heal":
                effect = buildHeal(dto, fieldConditionMap);
                break;

            case "trap":
                effect = buildTrap(dto, typeMap);
                break;

            case "change_type":
                effect = buildChangeType(dto, typeMap);
                break;

            case "remove_immunities":
                effect = buildRemoveImmunities(dto, typeMap);
                break;

            case "fixed_int":
                effect = buildFixedInt(dto);
                break;

            case "fixed_double":
                effect = buildFixedDouble(dto);
                break;

            case "fixed_boolean":
                effect = buildFixedBoolean(dto);
                break;

            // temporário
            case "doubles_placeholder":
                effect = buildDoublesPlaceholder();
                break;

            case "other":
                effect = getOther(dto.otherID);
                break;

            default:
                return null;
        }

        return new AbilityEffect(type, sheerForceNegated, activation, effect);
    }

    public static AbilityEffectFunction buildPrintMessage(
        AbilityEffectDTO dto,
        Map<String, AbilityTemplate> abilityMap
    ) {
        final String messageType = dto.messageType;
        final AbilityTemplate otherAbility = FactoryTools.convertObject(dto.otherAbility, abilityMap);

        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            String key = messageType;

            MessageHandler.add(thisAbility.getMessages().getName(), key, Map.of(
                "Pokemon", self.getName(true, false),
                "Team", opponent != null ? String.valueOf(opponent.getTeam()) : ""
            ));

            if (otherAbility != null) {
                MessageHandler.add(otherAbility.getMessages().getName(), key, Map.of(
                    "Pokemon", self.getName(true, false),
                    "Team", opponent != null ? String.valueOf(opponent.getTeam()) : ""
                ));
            }

            return null;
        };
    }

    public static AbilityEffectFunction buildModifyStat(
        AbilityEffectDTO dto,
        Map<String, TypeTemplate> typeMap,
        Map<String, StatusConditionTemplate> statusConditionMap,
        Map<String, FieldConditionTemplate> fieldConditionMap
    ) {
        final double modifier = FactoryTools.convertFraction(dto.modifier);
        final double pinchHP = dto.pinchHP != null ? FactoryTools.convertFraction(dto.pinchHP) : 0;
        final TypeTemplate[] types = FactoryTools.convertObjectArray(dto.types, typeMap).toArray(new TypeTemplate[0]);
        final StatusConditionTemplate[] statusConditions = FactoryTools.convertObjectArray(dto.statusConditions, statusConditionMap).toArray(new StatusConditionTemplate[0]);
        final FieldConditionTemplate[] fieldConditions = FactoryTools.convertObjectArray(dto.fieldConditions, fieldConditionMap).toArray(new FieldConditionTemplate[0]);
        final List<Category> categories = FactoryTools.convertEnumArray(dto.categories, Category.class);

        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            boolean rightHP = pinchHP != 0 ? self.getCurrentHP() <= self.getHP()*pinchHP : true;

            boolean rightType = false;
            if (types.length > 0) {
                for (TypeTemplate affectedType : types) {
                    if (move != null &&
                        move.getType(false, false, hit).compare(affectedType)) {
                        rightType = true;
                        break;
                    }
                }
            } else {
                rightType = true;
            }

            boolean rightStatus = false;
            if (statusConditions.length > 0) {
                for (StatusConditionTemplate affectedStatus : statusConditions) {
                    if (self.getNonVolatileStatus().compare(affectedStatus)) {
                        rightStatus = true;
                        break;
                    }

                    for (StatusCondition volatileCondition : self.getVolatileStatusList()) {
                        if (volatileCondition.compare(affectedStatus)) {
                            rightStatus = true;
                            break;
                        }
                    }
                }
            } else {
                rightStatus = true;
            }

            boolean rightField = false;
            if (fieldConditions.length > 0) {
                for (FieldConditionTemplate affectedField : fieldConditions) {
                    if (Battle.getWeather(move).compare(affectedField)) {
                        rightField = true;
                        break;
                    }

                    if (Battle.getTerrain().compare(affectedField)) {
                        rightField = true;
                        break;
                    }

                    for (FieldCondition field : Battle.generalField) {
                        if (field.compare(affectedField)) {
                            rightField = true;
                            break;
                        }
                    }

                    for (FieldCondition field : Battle.teams.get(self.getTeam()).getFieldConditions()) {
                        if (field.compare(affectedField)) {
                            rightField = true;
                            break;
                        }
                    }
                }
            } else {
                rightField = true;
            }

            boolean rightCategory = false;
            if (categories.size() > 0) {
                for (Category modifiedCategory : categories) {
                    if (move != null &&
                        move.getCategory() == (modifiedCategory)) {
                        rightCategory = true;
                        break;
                    }
                }
            } else {
                rightCategory = true;
            }

            if (!rightHP || !rightType || !rightStatus || !rightField || !rightCategory) {
                return 1.0;
            }

            return modifier;
        };
    }

    public static AbilityEffectFunction buildModifyStatAny(
        AbilityEffectDTO dto,
        Map<String, StatTemplate> statMap,
        Map<String, FieldConditionTemplate> fieldConditionMap
    ) {
        final StatTemplate[] stats = FactoryTools.convertObjectArray(dto.stats, statMap).toArray(new StatTemplate[0]);
        final double modifier = FactoryTools.convertFraction(dto.modifier);

        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (stat.getPokemon().getAbility().compare(thisAbility)) {
                return 1.0;
            }

            boolean wonderRoom = false;
            for (FieldCondition field : Battle.generalField) {
                if (field.compare(fieldConditionMap.get("wonder_room"))) {
                    wonderRoom = true;
                    break;
                }
            }

            for (StatTemplate modifiedStat : stats) {
                if (wonderRoom) {
                    if (modifiedStat.getNameShort() == StatName.Def) {
                        modifiedStat = statMap.get("SpD");
                    } else if (modifiedStat.getNameShort() == StatName.SpD) {
                        modifiedStat = statMap.get("Def");
                    }
                }

                if (stat.compare(modifiedStat)) {
                    return modifier;
                }
            }

            return 1.0;
        };
    }

    public static AbilityEffectFunction buildModifyStatStages(AbilityEffectDTO dto) {
        final double modifier = FactoryTools.convertFraction(dto.modifier);

        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            return (int) (statChangeStages * modifier);
        };
    }

    public static AbilityEffectFunction buildModifyPower(
        AbilityEffectDTO dto,
        Map<String, TypeTemplate> typeMap,
        Map<String, FieldConditionTemplate> fieldConditionMap,
        Map<String, AbilityTemplate> abilityMap
    ) {
        final double modifier = FactoryTools.convertFraction(dto.modifier);
        final TypeTemplate[] types = FactoryTools.convertObjectArray(dto.types, typeMap).toArray(new TypeTemplate[0]);
        final boolean trueTypes = dto.trueTypes;
        final MoveType moveType = FactoryTools.convertEnum(dto.moveType, MoveType.class);
        final InherentProperty[] moveProperties = FactoryTools.convertEnumArray(dto.moveProperties, InherentProperty.class).toArray(new InherentProperty[0]);
        final FieldConditionTemplate[] fieldConditions = FactoryTools.convertObjectArray(dto.fieldConditions, fieldConditionMap).toArray(new FieldConditionTemplate[0]);
        final String specialCondition = dto.specialCondition != null ? dto.specialCondition : "";
        final boolean aura = dto.aura;

        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            boolean rightType = false;
            if (types.length > 0) {
                for (TypeTemplate affectedType : types) {
                    if (move.getType(false, trueTypes, hit).compare(affectedType)) {
                        rightType = true;
                        break;
                    }
                }
            } else {
                rightType = true;
            }

            boolean rightMoveType = moveType == null || move.isMoveType(moveType);

            boolean rightProperties = false;
            if (moveProperties.length > 0) {
                for (InherentProperty property : moveProperties) {
                    if (move.hasInherentProperty(property)) {
                        rightProperties = true;
                        break;
                    }
                }
            } else {
                rightProperties = true;
            }

            boolean rightField = false;
            if (fieldConditions.length > 0) {
                for (FieldConditionTemplate affectedField : fieldConditions) {
                    if (Battle.getWeather(move).compare(affectedField)) {
                        rightField = true;
                        break;
                    }

                    if (Battle.getTerrain().compare(affectedField)) {
                        rightField = true;
                        break;
                    }

                    for (FieldCondition field : Battle.generalField) {
                        if (field.compare(affectedField)) {
                            rightField = true;
                            break;
                        }
                    }

                    for (FieldCondition field : Battle.teams.get(self.getTeam()).getFieldConditions()) {
                        if (field.compare(affectedField)) {
                            rightField = true;
                            break;
                        }
                    }
                }
            } else {
                rightField = true;
            }

            boolean rightSpecial;
            switch (specialCondition) {
                case "sheer force":
                    rightSpecial = move.getSecondaryEffect().length > 0;
                    if (rightSpecial) move.addProperty(TemporaryProperty.SheerForceBoosted);
                    break;

                case "technician":
                    rightSpecial = move.getPower(false, true, opponent, 0) <= 60;
                    break;

                case "contact":
                    rightSpecial = move.makesContact(false);
                    break;

                default:
                    rightSpecial = true;
                    break;
            }

            if (!rightType || !rightMoveType || !rightProperties || !rightField || !rightSpecial) {
                return 1.0;
            }

            if (aura) {
                boolean auraBreak = false;
                for (Pokemon pokemon : Battle.getAllActivePokemon(self)) {
                    if (pokemon.getAbility().compare(abilityMap.get("aura_break")) &&
                        pokemon.getAbility().shouldActivate(null)) {
                        auraBreak = true;
                        break;
                    }
                }

                if (auraBreak) {
                    return 1/modifier;
                }
            }

            return modifier;
        };
    }

    public static AbilityEffectFunction buildModifyDamage(AbilityEffectDTO dto) {
        final double modifier = FactoryTools.convertFraction(dto.modifier);
        final String target = dto.target;
        final String modifyDamageType = dto.modifyDamageType != null ? dto.modifyDamageType : "";

        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            Pokemon opposingPokemon = target.equals("self") ? opponent : self;

            double effectivenessMultiplier = 1;

            effectivenessMultiplier *= Damage.superEffective(move, opposingPokemon, hit);
            effectivenessMultiplier /= Damage.notVeryEffective(move, opposingPokemon, hit);

            boolean willModify;
            switch (modifyDamageType) {
                case "contact":
                    willModify = move.makesContact(false);
                    break;

                case "full hp":
                    willModify = self.getCurrentHP() == self.getHP();
                    break;

                case "super effective":
                    willModify = effectivenessMultiplier > 1;
                    break;

                case "not very effective":
                    willModify = effectivenessMultiplier < 1;
                    break;

                default:
                    willModify = true;
                    break;
            }

            if (!willModify) {
                return 1.0;
            }

            return modifier;
        };
    }

    public static AbilityEffectFunction buildModifyIndirectDamage(
        AbilityEffectDTO dto,
        Map<String, StatusConditionTemplate> statusConditionMap
    ) {
        final StatusConditionTemplate[] statusConditions = FactoryTools.convertObjectArray(dto.statusConditions, statusConditionMap).toArray(new StatusConditionTemplate[0]);
        final double modifier = FactoryTools.convertFraction(dto.modifier);

        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            boolean rightStatus = false;
            if (statusConditions.length > 0) {
                for (StatusConditionTemplate affectedStatus : statusConditions) {
                    if (damage.source instanceof StatusCondition s &&
                        s.compare(affectedStatus)) {
                        rightStatus = true;
                        break;
                    }
                }
            } else {
                rightStatus = true;
            }

            if (!rightStatus) {
                return 1.0;
            }

            return modifier;
        };
    }

    public static AbilityEffectFunction buildBlockMove(
        AbilityEffectDTO dto,
        Map<String, TypeTemplate> typeMap,
        Map<String, MoveTemplate> moveMap
    ) {
        final TypeTemplate[] types = FactoryTools.convertObjectArray(dto.types, typeMap).toArray(new TypeTemplate[0]);
        final MoveType moveType = FactoryTools.convertEnum(dto.moveType, MoveType.class);
        final InherentProperty[] moveProperties = FactoryTools.convertEnumArray(dto.moveProperties, InherentProperty.class).toArray(new InherentProperty[0]);
        final String specialCondition = dto.specialCondition != null ? dto.specialCondition : "";

        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            boolean rightType = false;
            if (types.length > 0) {
                for (TypeTemplate affectedType : types) {
                    if (move.getType(false, false, hit).compare(affectedType)) {
                        rightType = true;
                        break;
                    }
                }
            } else {
                rightType = true;
            }

            boolean rightMoveType = moveType == null || move.isMoveType(moveType);

            boolean rightProperties = false;
            if (moveProperties.length > 0) {
                for (InherentProperty property : moveProperties) {
                    if (move.hasInherentProperty(property)) {
                        rightProperties = true;
                        break;
                    }
                }
            } else {
                rightProperties = true;
            }

            boolean rightSpecial = false;
            switch (specialCondition) {
                case "wonder guard":
                    if (move.getCategory() == Category.Status ||
                        move.compare(moveMap.get("struggle"))) {
                        rightSpecial = false;
                        break;
                    }

                    double effectivenessMultiplier = 1;

                    effectivenessMultiplier *= Damage.superEffective(move, self, hit);
                    effectivenessMultiplier /= Damage.notVeryEffective(move, self, hit);

                    rightSpecial = effectivenessMultiplier <= 1;
                    break;

                default:
                    rightSpecial = true;
                    break;
            }

            boolean rightTarget = move.targetsOpponent(false);

            if (!rightType || !rightMoveType || !rightProperties || !rightSpecial || !rightTarget) {
                return new boolean[] {true, true};
            }

            if (showMessages) {
                MessageHandler.add(thisAbility.getMessages().getName(), "block move", Map.of(
                    "Pokemon", self.getName(true, false)
                ));
            }

            if (condition != AbilityActivation.TryHitUserTest) {
                if (thisAbility.shouldActivate(AbilityActivation.AfterBlockMove)) {
                    thisAbility.activate(self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, AbilityActivation.AfterBlockMove);
                }
            }

            return new boolean[] {false, true};
        };
    }

    public static AbilityEffectFunction buildBlockMoveAll(
        AbilityEffectDTO dto,
        Map<String, MoveTemplate> moveMap
    ) {
        final MoveTemplate[] moves = FactoryTools.convertObjectArray(dto.moves, moveMap).toArray(new MoveTemplate[0]);

        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            boolean rightMove = false;
            if (moves.length > 0) {
                for (MoveTemplate blockedMove : moves) {
                    if (move.compare(blockedMove)) {
                        rightMove = true;
                        break;
                    }
                }
            } else {
                rightMove = true;
            }

            if (!rightMove) {
                return new boolean[] {true, true};
            }

            String key = move.getUser() == self ? "block move self" : "block move";

            MessageHandler.add(thisAbility.getMessages().getName(), key, Map.of(
                "Pokemon", move.getUser().getName(true, false),
                "Move", move.getName(),
                "Causer", self.getName(true, false)
            ));

            return new boolean[] {false, false};
        };
    }

    public static AbilityEffectFunction buildStatChange(
        AbilityEffectDTO dto,
        Map<String, AbilityTemplate> abilityMap,
        Map<String, TypeTemplate> typeMap,
        Map<String, FieldConditionTemplate> fieldConditionMap
    ) {
        final StatName[] stats = FactoryTools.convertEnumArray(dto.stats, StatName.class).toArray(new StatName[0]);
        final int[] stages = dto.stages;
        final String target = dto.target;
        final AbilityTemplate otherAbility = FactoryTools.convertObject(dto.otherAbility, abilityMap);
        final String statChangeCondition = dto.statChangeCondition != null ? dto.statChangeCondition : "";
        final TypeTemplate[] types = FactoryTools.convertObjectArray(dto.types, typeMap).toArray(new TypeTemplate[0]);
        final boolean intimidate = dto.intimidate;
        final FieldConditionTemplate[] fieldConditions = FactoryTools.convertObjectArray(dto.fieldConditions, fieldConditionMap).toArray(new FieldConditionTemplate[0]);

        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (condition == AbilityActivation.TurnEnd && self.justSwitchedIn()) {
                return null;
            }

            List<Pokemon> affectedPokemon = new ArrayList<>();
            if (target.equals("self")) {
                affectedPokemon.add(self);
            } else {
                affectedPokemon.addAll(Battle.getOpposingPokemon(self.getTeam()));
            }

            for (Pokemon targetPokemon : Battle.orderPokemon(affectedPokemon)) {
                boolean rightField = false;
                if (fieldConditions.length > 0) {
                    for (FieldConditionTemplate affectedField : fieldConditions) {
                        if (Battle.getWeather(move).compare(affectedField)) {
                            rightField = true;
                            break;
                        }

                        if (Battle.getTerrain().compare(affectedField)) {
                            rightField = true;
                            break;
                        }

                        for (FieldCondition field : Battle.generalField) {
                            if (field.compare(affectedField)) {
                                rightField = true;
                                break;
                            }
                        }

                        for (FieldCondition field : Battle.teams.get(self.getTeam()).getFieldConditions()) {
                            if (field.compare(affectedField)) {
                                rightField = true;
                                break;
                            }
                        }
                    }
                } else {
                    rightField = true;
                }

                boolean rightSpecial = false;
                switch (statChangeCondition) {
                    case "pinch":
                        rightSpecial = targetPokemon.getCurrentHP() <= targetPokemon.getHP()/2.0 &&
                                    targetPokemon.getCurrentHP() + damage.amount >= targetPokemon.getHP()/2.0;
                        break;

                    case "stat drop":
                        rightSpecial = statChangeStages < 0;
                        break;

                    case "contact":
                        rightSpecial = move.makesContact(false);
                        break;

                    case "hit user":
                        for (TypeTemplate affectedType : types) {
                            if (move.getType(false, false, hit).compare(affectedType)) {
                                rightSpecial = true;
                                break;
                            }
                        }
                        break;

                    case "field start":
                        for (FieldConditionTemplate affectedField : fieldConditions) {
                            if (fieldCondition.compare(affectedField)) {
                                rightSpecial = true;
                                break;
                            }
                        }
                        break;

                    default:
                        rightSpecial = true;
                        break;
                }

                boolean intimidateNotBlocked = false;
                if (intimidate) {
                    if (targetPokemon.getAbility().shouldActivate(AbilityActivation.TryIntimidate) &&
                        !(boolean) targetPokemon.getAbility().activate(targetPokemon, self, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, AbilityActivation.TryIntimidate)) {
                        MessageHandler.add(thisAbility.getMessages().getName(), "fail ability", Map.of(
                            "Pokemon", targetPokemon.getName(true, false),
                            "Ability", targetPokemon.getAbility().getName()
                        ));
                    } else {
                        intimidateNotBlocked = true;
                    }
                } else {
                    intimidateNotBlocked = true;
                }

                if (rightField && rightSpecial && intimidateNotBlocked) {
                    boolean changed = false;
                    Object blockCause = null;
                    for (int i = 0; i < stats.length; i++) {
                        StatName changedStat = stats[i];
                        int changeStages = stages[i];

                        Ability printedAbility = otherAbility != null ?
                            new Ability(otherAbility, true, thisAbility.getPokemon()) : thisAbility;


                        Object[] result = targetPokemon.getStat(changedStat).change(changeStages, printedAbility, self, true, false);

                        if (result[0] instanceof Boolean r && r) {
                            changed = true;
                        } else {
                            blockCause = result[1];
                        }

                        if (!changed && showMessages) {
                            Message messages = null;
                            if (blockCause instanceof MessagedObject c) {
                                messages = c.getMessages();
                            }

                            if (messages != null && messages.hasMessage("block stat drop all")) {
                                MessageHandler.add(messages.getName(), "block stat drop all", Map.of(
                                    "Pokemon", targetPokemon.getName(true, false)
                                ));
                            }
                        }
                    }
                }

                if (intimidate) {
                    if (targetPokemon.getAbility().shouldActivate(AbilityActivation.Intimidated)) {
                        targetPokemon.getAbility().activate(targetPokemon, self, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, AbilityActivation.Intimidated);
                    }
                }
            }

            return null;
        };
    }

    public static AbilityEffectFunction buildBlockStatDrops(
        AbilityEffectDTO dto,
        Map<String, StatTemplate> statMap
    ) {
        final StatTemplate[] stats = FactoryTools.convertObjectArray(dto.stats, statMap).toArray(new StatTemplate[0]);

        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (statChangeStages >= 0) {
                return false;
            }

            boolean rightStat = false;
            if (stats.length > 0) {
                for (StatTemplate protectedStat : stats) {
                    if (protectedStat.compare(stat)) {
                        rightStat = true;
                        break;
                    }
                }
            } else {
                rightStat = true;
            }

            if (!rightStat) {
                return false;
            }

            return true;
        };
    }

    public static AbilityEffectFunction buildIgnoreStats(
        AbilityEffectDTO dto,
        Map<String, StatTemplate> statMap
    ) {
        final StatTemplate[] stats = FactoryTools.convertObjectArray(dto.stats, statMap).toArray(new StatTemplate[0]);

        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            boolean rightStat = false;
            if (stats.length > 0) {
                for (StatTemplate ignoredStat : stats) {
                    if (ignoredStat.compare(stat)) {
                        rightStat = true;
                        break;
                    }
                }
            } else {
                rightStat = true;
            }

            if (!rightStat) {
                return stat.getTrueStages();
            }

            return 0;
        };
    }

    public static AbilityEffectFunction buildStatusCondition(
        AbilityEffectDTO dto,
        Map<String, StatusConditionTemplate> statusConditionMap
    ) {
        final StatusConditionTemplate inflictedStatus = FactoryTools.convertObject(dto.statusCondition, statusConditionMap);
        final double chance = dto.chance != null ? FactoryTools.convertFraction(dto.chance) : 1;
        final String target = dto.target;
        final String specialCondition = dto.specialCondition != null ? dto.specialCondition : "";

        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (Math.random() < chance) {
                Pokemon targetPokemon = target.equals("self") ? self : opponent;

                boolean willInflict;
                switch (specialCondition) {
                    case "contact":
                        willInflict = move.makesContact(false);
                        break;

                    case "poisoned":
                        willInflict = statusCondition.compare(statusConditionMap.get("poison")) ||
                                      statusCondition.compare(statusConditionMap.get("bad_poison"));
                        break;

                    default:
                        willInflict = true;
                        break;
                }

                boolean canInflict = !inflictedStatus.isVolatileCondition() && targetPokemon.getNonVolatileStatus().compare(statusConditionMap.get("none")) ||
                                     inflictedStatus.isVolatileCondition() && (
                                        !targetPokemon.hasVolatileStatus(inflictedStatus) ||
                                        inflictedStatus.isStackable()
                                     );

                boolean infatuationCheck = !inflictedStatus.compare(statusConditionMap.get("infatuation")) ||
                                           !self.getGender().equals("Unknown") &&
                                           !targetPokemon.getGender().equals("Unknown") &&
                                           !targetPokemon.getGender().equals(self.getGender());

                if (!willInflict || !canInflict || !infatuationCheck) {
                    return null;
                }

                inflictedStatus.apply(targetPokemon, thisAbility, null, true, false);
            }

            return null;
        };
    }

    public static AbilityEffectFunction buildCureStatus(
        AbilityEffectDTO dto,
        Map<String, StatusConditionTemplate> statusConditionMap,
        Map<String, FieldConditionTemplate> fieldConditionMap
    ) {
        final StatusConditionTemplate[] statusConditions = FactoryTools.convertObjectArray(dto.statusConditions, statusConditionMap).toArray(new StatusConditionTemplate[0]);
        final FieldConditionTemplate[] fieldConditions = FactoryTools.convertObjectArray(dto.fieldConditions, fieldConditionMap).toArray(new FieldConditionTemplate[0]);
        final double chance = dto.chance != null ? FactoryTools.convertFraction(dto.chance) : 1;

        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (Math.random() < chance) {
                boolean rightField = false;
                if (fieldConditions.length > 0) {
                    for (FieldConditionTemplate affectedField : fieldConditions) {
                        if (Battle.getWeather(null).compare(affectedField)) {
                            rightField = true;
                            break;
                        }

                        if (Battle.getTerrain().compare(affectedField)) {
                            rightField = true;
                            break;
                        }

                        for (FieldCondition field : Battle.generalField) {
                            if (field.compare(affectedField)) {
                                rightField = true;
                                break;
                            }
                        }

                        for (FieldCondition field : Battle.teams.get(self.getTeam()).getFieldConditions()) {
                            if (field.compare(affectedField)) {
                                rightField = true;
                                break;
                            }
                        }
                    }
                } else {
                    rightField = true;
                }

                if (!rightField) {
                    return null;
                }

                for (StatusConditionTemplate curedStatus : statusConditions) {
                    boolean rightCondition;
                    if (condition == AbilityActivation.StatusConditionOnUser) {
                        rightCondition = statusCondition.compare(curedStatus);
                    } else {
                        if (!curedStatus.isVolatileCondition()) {
                            rightCondition = self.getNonVolatileStatus().compare(curedStatus);
                        } else {
                            rightCondition = self.hasVolatileStatus(curedStatus);
                        }
                    }

                    if (rightCondition) {
                        if (thisAbility.getMessages() != null) {
                            MessageHandler.add(thisAbility.getMessages().getName(), "cure status", Map.of(
                                "Pokemon", self.getName(true, false),
                                "Status", curedStatus.getName()
                            ));
                        }

                        if (!curedStatus.isVolatileCondition()) {
                            self.endNonVolatileStatus(false);
                        } else {
                            self.endVolatileStatus(curedStatus, false);
                        }
                    }
                }
            }

            return null;
        };
    }

    public static AbilityEffectFunction buildStatusImmunity(
        AbilityEffectDTO dto,
        Map<String, StatusConditionTemplate> statusConditionMap
    ) {
        final StatusConditionTemplate[] statusConditions = FactoryTools.convertObjectArray(dto.statusConditions, statusConditionMap).toArray(new StatusConditionTemplate[0]);

        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            for (StatusConditionTemplate immuneStatus : statusConditions) {
                if (statusCondition.compare(immuneStatus)) {
                    return true;
                }
            }

            return false;
        };
    }

    public static AbilityEffectFunction buildSetWeather(
        AbilityEffectDTO dto,
        Map<String, PokemonTemplate> pokemonMap,
        Map<String, ItemTemplate> itemMap,
        Map<String, FieldConditionTemplate> fieldConditionMap
    ) {
        final FieldConditionTemplate weather = FactoryTools.convertObject(dto.fieldCondition, fieldConditionMap);

        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            boolean primal = weather.compare(fieldConditionMap.get("sun")) && self.compare(pokemonMap.get("groudon"), true) && self.getItem().compare(itemMap.get("red_orb")) ||
                             weather.compare(fieldConditionMap.get("rain")) && self.compare(pokemonMap.get("kyogre"), true) && self.getItem().compare(itemMap.get("blue_orb"));

            if (primal) {
                return null;
            }

            boolean canActivate = weather.apply(thisAbility, true, null, false)[0];

            if (canActivate) {
                weather.apply(thisAbility, false, null, true);
            }
            return null;
        };
    }

    public static AbilityEffectFunction buildSetPrimalWeather(
        AbilityEffectDTO dto,
        Map<String, FieldConditionTemplate> fieldConditionMap
    ) {
        final FieldConditionTemplate weather = FactoryTools.convertObject(dto.fieldCondition, fieldConditionMap);

        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (condition == AbilityActivation.Entry || condition == AbilityActivation.AbilityUpdate) {
                boolean canActivate = weather.apply(thisAbility, true, null, false)[0];

                if (canActivate) {
                    weather.apply(thisAbility, false, null, true);
                }
            }

            if (condition == AbilityActivation.SwitchOut || condition == AbilityActivation.Removed || condition == AbilityActivation.FaintUser) {
                boolean otherHasAbility = false;
                for (Pokemon other : Battle.getAllActivePokemon(self)) {
                    if (other.getAbility().compare(thisAbility) &&
                        other.getAbility().shouldActivate(null)) {
                        otherHasAbility = true;
                        break;
                    }
                }

                if (Battle.getTrueWeather().compare(weather) && !otherHasAbility) {
                    Battle.getTrueWeather().end();
                }
            }

            return null;
        };
    }

    public static AbilityEffectFunction buildSetTerrain(
        AbilityEffectDTO dto,
        Map<String, FieldConditionTemplate> fieldConditionMap
    ) {
        final FieldConditionTemplate terrain = FactoryTools.convertObject(dto.fieldCondition, fieldConditionMap);

        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            boolean canActivate = terrain.apply(thisAbility, true, null, false)[0];

            if (canActivate) {
                terrain.apply(thisAbility, false, null, true);
            }
            return null;
        };
    }

    public static AbilityEffectFunction buildParadoxFieldAndBoost(
        AbilityEffectDTO dto,
        Map<String, FieldConditionTemplate> fieldConditionMap
    ) {
        final String paradoxType = dto.paradoxType;

        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            FieldConditionTemplate field = paradoxType.equals("past") ? fieldConditionMap.get("sun") : fieldConditionMap.get("electric_terrain");
            FieldCondition activeField = paradoxType.equals("past") ? Battle.getWeather(null) : Battle.getTerrain();
            AbilityActivation fieldChangeActivation = paradoxType.equals("past") ? AbilityActivation.WeatherChange : AbilityActivation.TerrainChange;
            AbilityActivation boostActivation = paradoxType.equals("past") ? AbilityActivation.AttackCalc : AbilityActivation.SpecialAttackCalc;

            boolean fieldActive = paradoxType.equals("past") ? Battle.getWeather(null).compare(field) : Battle.getTerrain().compare(field);

            if ((condition == AbilityActivation.Entry || condition == AbilityActivation.AbilityUpdate) &&
                !fieldActive) {
                boolean canActivate = field.apply(thisAbility, true, null, false)[0];

                if (canActivate) {
                    MessageHandler.add(thisAbility.getMessages().getName(), "start", Map.of(
                        "Pokemon", self.getName(true, false)
                    ));
                    field.apply(thisAbility, false, null, false);
                }
            } else if ((condition == AbilityActivation.Entry || condition == AbilityActivation.AbilityUpdate ||
                        condition == fieldChangeActivation && activeField.getCause() != thisAbility) &&
                       fieldActive) {
                MessageHandler.add(thisAbility.getMessages().getName(), "activate", Map.of(
                    "Pokemon", self.getName(true, false)
                ));
            }

            if (condition == boostActivation) {
                if (fieldActive) {
                    return 5461.0/4096.0;
                }
                return 1.0;
            }

            return null;
        };
    }

    public static AbilityEffectFunction buildClearField(
        AbilityEffectDTO dto,
        Map<String, FieldConditionTemplate> fieldConditionMap
    ) {
        final String[] fieldTypes = dto.fieldTypes;

        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            MessageHandler.add(thisAbility.getMessages().getName(), "start", Map.of(
                "Pokemon", self.getName(true, false)
            ));

            if (Arrays.asList(fieldTypes).contains("weather")) {
                Battle.getTrueWeather().end();
            }

            if (Arrays.asList(fieldTypes).contains("terrain")) {
                Battle.getTerrain().end();
            }

            if (Arrays.asList(fieldTypes).contains("general_field")) {
                for (FieldCondition field : Battle.generalField) {
                    if (!field.compare(fieldConditionMap.get("uproar"))) {
                        field.end();
                    }
                }
            }

            if (Arrays.asList(fieldTypes).contains("team_fields")) {
                for (Team team : Battle.teams) {
                    for (FieldCondition activeCondition : team.getFieldConditions()) {
                        activeCondition.end();
                    }
                }
            }

            return null;
        };
    }

    public static AbilityEffectFunction buildChipDamage(
        AbilityEffectDTO dto,
        Map<String, StatusConditionTemplate> statusConditionMap,
        Map<String, FieldConditionTemplate> fieldConditionMap
    ) {
        final String target = dto.target;
        final double damageValue = FactoryTools.convertFraction(dto.damageFraction);
        final StatusConditionTemplate[] statusConditions = FactoryTools.convertObjectArray(dto.statusConditions, statusConditionMap).toArray(new StatusConditionTemplate[0]);
        final FieldConditionTemplate[] fieldConditions = FactoryTools.convertObjectArray(dto.fieldConditions, fieldConditionMap).toArray(new FieldConditionTemplate[0]);
        final String specialCondition = dto.specialCondition != null ? dto.specialCondition : "";

        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            List<Pokemon> targets = new ArrayList<>();
            if (target.equals("self")) {
                targets.add(self);
            } else {
                if (opponent != null) {
                    targets.add(opponent);
                } else {
                    targets.addAll(Battle.getOpposingPokemon(self.getTeam()));
                }
            }

            for (Pokemon targetPokemon : targets) {
                boolean rightStatus = false;
                if (statusConditions.length > 0) {
                    for (StatusConditionTemplate affectedStatus : statusConditions) {
                        if (targetPokemon.getNonVolatileStatus().compare(affectedStatus)) {
                            rightStatus = true;
                            break;
                        }

                        for (StatusCondition volatileCondition : targetPokemon.getVolatileStatusList()) {
                            if (volatileCondition.compare(affectedStatus)) {
                                rightStatus = true;
                                break;
                            }
                        }
                    }
                } else {
                    rightStatus = true;
                }

                boolean rightField = false;
                if (fieldConditions.length > 0) {
                    for (FieldConditionTemplate affectedField : fieldConditions) {
                        if (Battle.getWeather(null).compare(affectedField)) {
                            rightField = true;
                            break;
                        }

                        if (Battle.getTerrain().compare(affectedField)) {
                            rightField = true;
                            break;
                        }

                        for (FieldCondition field : Battle.generalField) {
                            if (field.compare(affectedField)) {
                                rightField = true;
                                break;
                            }
                        }

                        for (FieldCondition field : Battle.teams.get(targetPokemon.getTeam()).getFieldConditions()) {
                            if (field.compare(affectedField)) {
                                rightField = true;
                                break;
                            }
                        }
                    }
                } else {
                    rightField = true;
                }

                boolean rightSpecial = false;
                switch (specialCondition) {
                    case "contact":
                        rightSpecial = move.makesContact(false);
                        break;

                    default:
                        rightSpecial = true;
                        break;
                }

                if (!rightStatus || !rightField || !rightSpecial) {
                    return null;
                }

                int chipDamage = (int) Math.floor(targetPokemon.getHP()*damageValue);
                chipDamage = Integer.max(chipDamage, 1);

                MessageStorage message = new MessageStorage(
                    thisAbility.getMessages().getName(), "chip damage", Map.of(
                        "Pokemon", targetPokemon.getName(true, false),
                        "Causer", self.getName(true, false)
                    )
                );

                Damage.indirectDamage(targetPokemon, self, chipDamage, 0, DamageSource.StatusCondition, thisAbility, message);
            }

            return null;
        };
    }

    public static AbilityEffectFunction buildStopDamage(
        AbilityEffectDTO dto,
        Map<String, FieldConditionTemplate> fieldConditionMap
    ) {
        final DamageSource sourceNotBlocked = FactoryTools.convertEnum(dto.sourceNotBlocked, DamageSource.class);
        final DamageSource sourceBlocked = FactoryTools.convertEnum(dto.sourceBlocked, DamageSource.class);
        final FieldConditionTemplate[] fieldConditions = FactoryTools.convertObjectArray(dto.fieldConditions, fieldConditionMap).toArray(new FieldConditionTemplate[0]);

        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            boolean rightField = false;
            if (fieldConditions.length > 0) {
                for (FieldConditionTemplate affectedField : fieldConditions) {
                    if (Battle.getWeather(null).compare(affectedField)) {
                        rightField = true;
                        break;
                    }

                    if (Battle.getTerrain().compare(affectedField)) {
                        rightField = true;
                        break;
                    }

                    for (FieldCondition field : Battle.generalField) {
                        if (field.compare(affectedField)) {
                            rightField = true;
                            break;
                        }
                    }

                    for (FieldCondition field : Battle.teams.get(self.getTeam()).getFieldConditions()) {
                        if (field.compare(affectedField)) {
                            rightField = true;
                            break;
                        }
                    }
                }
            } else {
                rightField = true;
            }

            boolean rightSource;
            if (sourceBlocked != null) {
                rightSource = damage.sourceType == sourceBlocked;
            } else if (sourceNotBlocked != null) {
                rightSource = damage.sourceType != sourceNotBlocked;
            } else {
                rightSource = true;
            }

            if (!rightField || !rightSource) {
                return true;
            }

            return false;
        };
    }

    public static AbilityEffectFunction buildHeal(
        AbilityEffectDTO dto,
        Map<String, FieldConditionTemplate> fieldConditionMap
    ) {
        final double healValue = FactoryTools.convertFraction(dto.healFraction);
        final FieldConditionTemplate[] fieldConditions = FactoryTools.convertObjectArray(dto.fieldConditions, fieldConditionMap).toArray(new FieldConditionTemplate[0]);

        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            boolean rightField = false;
            if (fieldConditions.length > 0) {
                for (FieldConditionTemplate affectedField : fieldConditions) {
                    if (Battle.getWeather(null).compare(affectedField)) {
                        rightField = true;
                        break;
                    }

                    if (Battle.getTerrain().compare(affectedField)) {
                        rightField = true;
                        break;
                    }

                    for (FieldCondition field : Battle.generalField) {
                        if (field.compare(affectedField)) {
                            rightField = true;
                            break;
                        }
                    }

                    for (FieldCondition field : Battle.teams.get(self.getTeam()).getFieldConditions()) {
                        if (field.compare(affectedField)) {
                            rightField = true;
                            break;
                        }
                    }
                }
            } else {
                rightField = true;
            }

            if (!rightField) {
                return null;
            }

            int healedDamage = (int) Math.floor(self.getHP()*healValue);
            healedDamage = Integer.max(healedDamage, 1);

            if (thisAbility.getMessages() != null) {
                MessageHandler.add(thisAbility.getMessages().getName(), "heal", Map.of(
                    "Pokemon", self.getName(true, false)
                ));
            }

            Damage.heal(self, null, healedDamage, true, false);

            return null;
        };
    }

    public static AbilityEffectFunction buildTrap(
        AbilityEffectDTO dto,
        Map<String, TypeTemplate> typeMap
    ) {
        final String trapType = dto.trapType != null ? dto.trapType : "";

        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            boolean willTrap;
            switch (trapType) {
                case "magnet pull":
                    willTrap = opponent.hasType(typeMap.get("steel"));
                    break;

                default:
                    willTrap = true;
                    break;
            }

            if (!willTrap) {
                return false;
            }

            MessageHandler.add(thisAbility.getMessages().getName(), "block switch", Map.of(
                "Pokemon", self.getName(true, false)
            ));

            return true;
        };
    }

    public static AbilityEffectFunction buildChangeType(
        AbilityEffectDTO dto,
        Map<String, TypeTemplate> typeMap
    ) {
        final TypeTemplate oldType = FactoryTools.convertObject(dto.oldType, typeMap);
        final TypeTemplate newType = FactoryTools.convertObject(dto.newType, typeMap);
        final MoveType moveType = FactoryTools.convertEnum(dto.moveType, MoveType.class);

        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            boolean rightType = oldType == null || move.getType(false, true, hit).compare(oldType);
            boolean rightMoveType = moveType == null || move.isMoveType(moveType);

            if (!rightType || !rightMoveType) {
                return type;
            }

            return new Type(newType, move);
        };
    }

    public static AbilityEffectFunction buildRemoveImmunities(
        AbilityEffectDTO dto,
        Map<String, TypeTemplate> typeMap
    ) {
        final TypeTemplate[] types = FactoryTools.convertObjectArray(dto.types, typeMap).toArray(new TypeTemplate[0]);

        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            boolean rightType = false;
            if (types.length > 0) {
                for (TypeTemplate affectedType : types) {
                    if (type.compare(affectedType)) {
                        rightType = true;
                        break;
                    }
                }
            } else {
                rightType = true;
            }

            if (!rightType) {
                return type.getIneffective(null, true);
            }

            return new TypeTemplate[0];
        };
    }

    public static AbilityEffectFunction buildFixedInt(AbilityEffectDTO dto) {
        final int intValue = dto.intValue;

        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            return intValue;
        };
    }

    public static AbilityEffectFunction buildFixedDouble(AbilityEffectDTO dto) {
        final double doubleValue = dto.doubleValue;

        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            return doubleValue;
        };
    }

    public static AbilityEffectFunction buildFixedBoolean(AbilityEffectDTO dto) {
        final boolean booleanValue = dto.booleanValue;

        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            return booleanValue;
        };
    }

    public static AbilityEffectFunction buildDoublesPlaceholder() {
        return (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            return null;
        };
    }

    private static AbilityEffectFunction getOther(String otherID) {
        switch (otherID) {
            case "air_lock":
                return OtherAbilityEffects.air_lock;

            case "anticipation":
                return OtherAbilityEffects.anticipation;

            case "antithesis":
                return OtherAbilityEffects.antithesis;

            case "cursed_body":
                return OtherAbilityEffects.cursed_body;

            case "dancer":
                return OtherAbilityEffects.dancer;

            case "darkest_day":
                return OtherAbilityEffects.darkest_day;

            case "disable_permanent":
                return OtherAbilityEffects.disable_permanent;

            case "download":
                return OtherAbilityEffects.download;

            case "early_bird":
                return OtherAbilityEffects.early_bird;

            case "effect_spore":
                return OtherAbilityEffects.effect_spore;

            case "flash_fire":
                return OtherAbilityEffects.flash_fire;

            case "forecast":
                return OtherAbilityEffects.forecast;

            case "frisk":
                return OtherAbilityEffects.frisk;

            case "gorilla_tactics":
                return OtherAbilityEffects.gorilla_tactics;

            case "block_forced_switch":
                return OtherAbilityEffects.block_forced_switch;

            case "hunger_switch":
                return OtherAbilityEffects.hunger_switch;

            case "illusion":
                return OtherAbilityEffects.illusion;

            case "protean":
                return OtherAbilityEffects.protean;

            case "long_reach":
                return OtherAbilityEffects.long_reach;

            case "magic_bounce":
                return OtherAbilityEffects.magic_bounce;

            case "magician":
                return OtherAbilityEffects.magician;

            case "mega_sol":
                return OtherAbilityEffects.mega_sol;

            case "merciless":
                return OtherAbilityEffects.merciless;

            case "no_guard":
                return OtherAbilityEffects.no_guard;

            case "parental_bond":
                return OtherAbilityEffects.parental_bond;

            case "perish_body":
                return OtherAbilityEffects.perish_body;

            case "pickup":
                return OtherAbilityEffects.pickup;

            case "power_construct":
                return OtherAbilityEffects.power_construct;

            case "prankster":
                return OtherAbilityEffects.prankster;

            case "block_secondary_effects":
                return OtherAbilityEffects.block_secondary_effects;

            case "slow_start":
                return OtherAbilityEffects.slow_start;

            case "stance_change":
                return OtherAbilityEffects.stance_change;

            case "sturdy":
                return OtherAbilityEffects.sturdy;

            case "synchronize":
                return OtherAbilityEffects.synchronize;

            case "tera_shell":
                return OtherAbilityEffects.tera_shell;

            case "tera_shift":
                return OtherAbilityEffects.tera_shift;

            case "ultimate_weapon":
                return OtherAbilityEffects.ultimate_weapon;

            case "unburden":
                return OtherAbilityEffects.unburden;

            case "unseen_fist":
                return OtherAbilityEffects.unseen_fist;

            case "zen_mode":
                return OtherAbilityEffects.zen_mode;

            case "zero_to_hero":
                return OtherAbilityEffects.zero_to_hero;

            default:
                return null;
        }
    }
}
