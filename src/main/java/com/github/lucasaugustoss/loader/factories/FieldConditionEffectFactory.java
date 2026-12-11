package com.github.lucasaugustoss.loader.factories;

import java.util.List;
import java.util.Map;

import com.github.lucasaugustoss.data.activationConditions.AbilityActivation;
import com.github.lucasaugustoss.data.activationConditions.FieldActivation;
import com.github.lucasaugustoss.data.classes.FieldCondition;
import com.github.lucasaugustoss.data.classes.Type;
import com.github.lucasaugustoss.data.classes.effectFunctions.FieldConditionEffectFunction;
import com.github.lucasaugustoss.data.messages.MessageHandler;
import com.github.lucasaugustoss.data.messages.MessageStorage;
import com.github.lucasaugustoss.data.objects.effects.FieldConditionEffect;
import com.github.lucasaugustoss.data.objects.templates.AbilityTemplate;
import com.github.lucasaugustoss.data.objects.templates.FieldConditionTemplate;
import com.github.lucasaugustoss.data.objects.templates.MoveTemplate;
import com.github.lucasaugustoss.data.objects.templates.StatusConditionTemplate;
import com.github.lucasaugustoss.data.objects.templates.TypeTemplate;
import com.github.lucasaugustoss.data.properties.moves.Category;
import com.github.lucasaugustoss.data.properties.moves.InherentProperty;
import com.github.lucasaugustoss.data.properties.moves.MoveTarget;
import com.github.lucasaugustoss.data.properties.other.BattleFormat;
import com.github.lucasaugustoss.data.properties.other.DamageSource;
import com.github.lucasaugustoss.loader.dtos.FieldConditionEffectDTO;
import com.github.lucasaugustoss.loader.factories.otherEffects.OtherFieldConditionEffects;
import com.github.lucasaugustoss.loader.factories.tools.FactoryTools;
import com.github.lucasaugustoss.simulator.Battle;
import com.github.lucasaugustoss.simulator.Damage;
import com.github.lucasaugustoss.simulator.teams.Team;

public class FieldConditionEffectFactory {
    public static FieldConditionEffect buildEffect(
        FieldConditionEffectDTO dto,
        Map<String, TypeTemplate> typeMap,
        Map<String, MoveTemplate> moveMap,
        Map<String, AbilityTemplate> abilityMap,
        Map<String, StatusConditionTemplate> statusConditionMap,
        Map<String, FieldConditionTemplate> fieldConditionMap
    ) {
        if (dto == null) {
            return null;
        }

        String type = dto.type;
        FieldActivation[] activation = FactoryTools.convertEnumArray(dto.activation, FieldActivation.class).toArray(new FieldActivation[0]);
        FieldConditionEffectFunction effect = null;

        switch (type) {
            case "modify_damage":
                effect = buildModifyDamage(dto, typeMap, moveMap, abilityMap, fieldConditionMap);
                break;

            case "modify_stat":
                effect = buildModifyStat(dto, typeMap);
                break;

            case "block_status_condition":
                effect = buildBlockStatusCondition(dto, abilityMap, statusConditionMap);
                break;

            case "block_move":
                effect = buildBlockMove(dto, typeMap);
                break;

            case "block_move_selection":
                effect = buildBlockMoveSelection(dto);
                break;

            case "chip_damage":
                effect = buildChipDamage(dto, typeMap);
                break;

            case "protection":
                effect = buildProtection(dto);
                break;

            case "other":
                effect = getOther(dto.otherID);
                break;

            default:
                return null;
        }

        return new FieldConditionEffect(type, activation, effect);
    }

    private static FieldConditionEffectFunction buildModifyDamage(
        FieldConditionEffectDTO dto,
        Map<String, TypeTemplate> typeMap,
        Map<String, MoveTemplate> moveMap,
        Map<String, AbilityTemplate> abilityMap,
        Map<String, FieldConditionTemplate> fieldConditionMap
    ) {
        final TypeTemplate[] types = FactoryTools.convertObjectArray(dto.types, typeMap).toArray(new TypeTemplate[0]);
        final MoveTemplate[] moves = FactoryTools.convertObjectArray(dto.moves, moveMap).toArray(new MoveTemplate[0]);
        final List<Category> categories = FactoryTools.convertEnumArray(dto.categories, Category.class);
        final double[] modifiers = FactoryTools.convertFractionArray(dto.modifiers);
        final double[] doublesModifiers = dto.doublesModifiers != null ? FactoryTools.convertFractionArray(dto.doublesModifiers) : new double[0];
        final boolean critBypasses = dto.critBypasses;
        final boolean infiltratable = dto.infiltratable;
        final boolean screensSuppress = dto.screensSuppress;

        return (thisCondition, pokemon, opponent, move, type, hit, statusCondition, stat, statChangeStages, criticalHit, showMessages, activation) -> {
            if (critBypasses && criticalHit ||
                infiltratable && move.getUser().getAbility().compare(abilityMap.get("infiltrator"))) {
                return 1.0;
            }

            boolean hasReflect = false;
            boolean hasLightScreen = false;
            for (FieldCondition fieldCondition : Battle.teams.get(opponent.getTeam()).getFieldConditions()) {
                if (fieldCondition.compare(fieldConditionMap.get("reflect"))) {
                    hasReflect = true;
                }
                if (fieldCondition.compare(fieldConditionMap.get("light_screen"))) {
                    hasLightScreen = true;
                }
            }

            if (screensSuppress && (
                hasReflect && move.getCategory() == Category.Physical ||
                hasLightScreen && move.getCategory() == Category.Special
            )) {
                return 1.0;
            }

            boolean rightType = false;
            int modifierIndex = 0;
            if (types.length > 0) {
                for (int i = 0; i < types.length; i++) {
                    TypeTemplate modifiedType = types[i];
                    if (move.getType(false, false, hit).compare(modifiedType)) {
                        rightType = true;
                        modifierIndex = i;
                        break;
                    }
                }
            } else {
                rightType = true;
            }

            boolean rightMove = false;
            if (moves.length > 0) {
                for (MoveTemplate modifiedMove : moves) {
                    if (move.compare(modifiedMove)) {
                        rightMove = true;
                        break;
                    }
                }
            } else {
                rightMove = true;
            }

            boolean rightCategory = false;
            if (categories.size() > 0) {
                for (Category modifiedCategory : categories) {
                    if (move.getCategory() == (modifiedCategory)) {
                        rightCategory = true;
                        break;
                    }
                }
            } else {
                rightCategory = true;
            }

            if (!rightType || !rightMove || !rightCategory) {
                return 1.0;
            }

            if (doublesModifiers.length > 0 && Battle.format != BattleFormat.Singles) {
                return doublesModifiers[modifierIndex];
            }

            return modifiers[modifierIndex];
        };
    }

    private static FieldConditionEffectFunction buildModifyStat(
        FieldConditionEffectDTO dto,
        Map<String, TypeTemplate> typeMap
    ) {
        final double modifier = FactoryTools.convertFraction(dto.modifier);
        final TypeTemplate[] types = FactoryTools.convertObjectArray(dto.types, typeMap).toArray(new TypeTemplate[0]);

        return (thisCondition, pokemon, opponent, move, type, hit, statusCondition, stat, statChangeStages, criticalHit, showMessages, activation) -> {
            boolean rightType = false;
            if (types.length > 0) {
                for (TypeTemplate modifiedType : types) {
                    if (pokemon.hasType(modifiedType)) {
                        rightType = true;
                        break;
                    }
                }
            } else {
                rightType = true;
            }

            if (!rightType) {
                return 1.0;
            }

            return modifier;
        };
    }

    private static FieldConditionEffectFunction buildBlockStatusCondition(
        FieldConditionEffectDTO dto,
        Map<String, AbilityTemplate> abilityMap,
        Map<String, StatusConditionTemplate> statusConditionMap
    ) {
        final StatusConditionTemplate[] statusConditions = FactoryTools.convertObjectArray(dto.statusConditions, statusConditionMap).toArray(new StatusConditionTemplate[0]);
        final boolean infiltratable = dto.infiltratable;

        return (thisCondition, pokemon, opponent, move, type, hit, statusCondition, stat, statChangeStages, criticalHit, showMessages, activation) -> {
            if (infiltratable && move.getUser().getAbility().compare(abilityMap.get("infiltrator"))) {
                return false;
            }

            for (StatusConditionTemplate blockedCondition : statusConditions) {
                if (statusCondition.compare(blockedCondition)) {
                    if (showMessages &&
                        thisCondition.getMessages() != null &&
                        thisCondition.getMessages().hasMessage("block status")) {
                        MessageHandler.add(thisCondition.getMessages().getName(), "block status", Map.of(
                            "Pokemon", pokemon.getName(true, false)
                        ));
                    }
                    return true;
                }
            }
            return false;
        };
    }

    private static FieldConditionEffectFunction buildBlockMove(
        FieldConditionEffectDTO dto,
        Map<String, TypeTemplate> typeMap
    ) {
        final TypeTemplate[] types = FactoryTools.convertObjectArray(dto.types, typeMap).toArray(new TypeTemplate[0]);
        final List<Category> categories = FactoryTools.convertEnumArray(dto.categories, Category.class);
        final boolean blockPriority = dto.blockPriority;

        return (thisCondition, pokemon, opponent, move, type, hit, statusCondition, stat, statChangeStages, criticalHit, showMessages, activation) -> {
            boolean rightType = false;
            if (types.length > 0) {
                for (TypeTemplate modifiedType : types) {
                    if (move.getType(false, false, hit).compare(modifiedType)) {
                        rightType = true;
                        break;
                    }
                }
            } else {
                rightType = true;
            }

            boolean rightCategory = false;
            if (categories.size() > 0) {
                for (Category modifiedCategory : categories) {
                    if (move.getCategory() == (modifiedCategory)) {
                        rightCategory = true;
                        break;
                    }
                }
            } else {
                rightCategory = true;
            }

            boolean rightPriority = false;
            if (blockPriority) {
                if (move.getUser() != pokemon &&
                    move.targetsOpponent(false) &&
                    opponent.getTeam() != pokemon.getTeam() &&
                    move.getPriority() > 0) {
                    rightPriority = true;
                }
            } else {
                rightPriority = true;
            }

            if (rightType && rightCategory && rightPriority) {
                if (showMessages &&
                    thisCondition.getMessages() != null &&
                    thisCondition.getMessages().hasMessage("block move")) {
                    MessageHandler.add(thisCondition.getMessages().getName(), "block move", Map.of(
                        "Pokemon", pokemon != null ? pokemon.getName(true, false) : ""
                    ));
                }
                return new boolean[] {false, false};
            }

            return new boolean[] {true, true};
        };
    }

    private static FieldConditionEffectFunction buildBlockMoveSelection(FieldConditionEffectDTO dto) {
        final List<InherentProperty> blockedProperties = FactoryTools.convertEnumArray(dto.moveProperties, InherentProperty.class);

        return (thisCondition, pokemon, opponent, move, type, hit, statusCondition, stat, statChangeStages, criticalHit, showMessages, activation) -> {
            for (InherentProperty property : blockedProperties) {
                if (move.hasInherentProperty(property)) {
                    if (showMessages &&
                        thisCondition.getMessages() != null &&
                        thisCondition.getMessages().hasMessage("block move selection")) {
                        MessageHandler.add(thisCondition.getMessages().getName(), "block move selection", Map.of(
                            "Pokemon", move.getUser().getName(true, false),
                            "Move", move.getName()
                        ));
                    }
                    return false;
                }
            }
            return true;
        };
    }

    private static FieldConditionEffectFunction buildChipDamage(
        FieldConditionEffectDTO dto,
        Map<String, TypeTemplate> typeMap
    ) {
        final double damage = FactoryTools.convertFraction(dto.damageFraction);
        final TypeTemplate[] immuneTypes = FactoryTools.convertObjectArray(dto.immuneTypes, typeMap).toArray(new TypeTemplate[0]);

        return (thisCondition, pokemon, opponent, move, type, hit, statusCondition, stat, statChangeStages, criticalHit, showMessages, activation) -> {
            for (TypeTemplate immuneType : immuneTypes) {
                for (Type pokemonType : pokemon.getTypes()) {
                    if (!pokemonType.isSuppressed() &&
                        pokemonType.compare(immuneType)) {
                        return null;
                    }
                }
            }

            int chipDamage = Integer.max((int) Math.floor(pokemon.getHP()*damage), 1);

            MessageStorage message = null;
            if (showMessages &&
                thisCondition.getMessages() != null &&
                thisCondition.getMessages().hasMessage("chip damage")) {
                message = new MessageStorage(
                    thisCondition.getMessages().getName(), "chip damage", Map.of(
                        "Pokemon", pokemon.getName(true, false)
                    )
                );
            }

            Damage.indirectDamage(pokemon, null, chipDamage, 0, DamageSource.FieldCondition, thisCondition, message);
            return null;
        };
    }

    private static FieldConditionEffectFunction buildProtection(FieldConditionEffectDTO dto) {
        final String protectionType = dto.protectionType;

        return (thisCondition, pokemon, opponent, move, type, hit, statusCondition, stat, statChangeStages, criticalHit, showMessages, activation) -> {
            boolean affected = move != null;

            if (affected) {
                switch (protectionType) {
                    case "quick_guard":
                        affected = move.targetsOpponent(false) && move.getPriority() > 0;
                        break;

                    case "wide_guard":
                        affected = (move.getCurrentMoveTarget() == MoveTarget.AllOpponents || move.getCurrentMoveTarget() == MoveTarget.AllAdjacent);
                        break;

                    default:
                        break;
                }
            }

            if (activation == FieldActivation.OpponentTryUseMove) {
                if (opponent.getAbility().shouldActivate(AbilityActivation.OpponentTryProtect) &&
                    !((boolean) opponent.getAbility().activate(opponent, pokemon, move, null, null, hit, null, thisCondition, null, 0, showMessages, AbilityActivation.OpponentTryProtect))) {
                    return new boolean[] {true, true};
                }

                if (affected &&
                    !move.isZMove() &&
                    !move.hasInherentProperty(InherentProperty.IgnoresProtection)) {
                    MessageHandler.add(thisCondition.getMessages().getName(), "activate", Map.of(
                        "Pokemon", pokemon.getName(true, false)
                    ));
                    return new boolean[] {false, true};
                }

                if (move.hasInherentProperty(InherentProperty.BreaksProtection)) {
                    Team team = Battle.teams.get(pokemon.getTeam());
                    for (FieldCondition fieldCondition : team.getFieldConditions()) {
                        if (fieldCondition == thisCondition) {
                            fieldCondition.end();
                            break;
                        }
                    }

                    String target = (pokemon.getTeam() == 0 ? "your" : "the opposing") + " team";
                    MessageHandler.add(move.getMessages().getName(), "break protect", Map.of(
                        "Target", target
                    ));
                }
                return new boolean[] {true, true};
            }
            if (activation == FieldActivation.DamageCalcDef) {
                if (move.isZMove() && affected) {
                    MessageHandler.add(thisCondition.getMessages().getName(), "fail part", Map.of(
                        "Pokemon", opponent.getName(true, false)
                    ));
                    return 0.25;
                }
                return 1.0;
            }
            return null;
        };
    }

    private static FieldConditionEffectFunction getOther(String otherID) {
        switch (otherID) {
            case "delta_stream":
                return OtherFieldConditionEffects.delta_stream;

            case "chip_heal":
                return OtherFieldConditionEffects.chip_heal;

            case "spikes":
                return OtherFieldConditionEffects.spikes;

            case "toxic_spikes":
                return OtherFieldConditionEffects.toxic_spikes;

            case "stealth_rock":
                return OtherFieldConditionEffects.stealth_rock;

            case "sticky_web":
                return OtherFieldConditionEffects.sticky_web;

            case "block_stat_drops":
                return OtherFieldConditionEffects.block_stat_drops;

            case "cancel":
                return OtherFieldConditionEffects.cancel;

            case "magic_room":
                return OtherFieldConditionEffects.magic_room;

            case "wonder_room":
                return OtherFieldConditionEffects.wonder_room;

            case "uproar_countdown":
                return OtherFieldConditionEffects.uproar_countdown;

            case "gravity":
                return OtherFieldConditionEffects.gravity;

            case "echoed_voice":
                return OtherFieldConditionEffects.echoed_voice;

            case "ion_deluge":
                return OtherFieldConditionEffects.ion_deluge;

            default:
                return null;
        }
    }
}
