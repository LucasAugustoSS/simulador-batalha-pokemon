package com.github.lucasaugustoss.loader.factories;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.github.lucasaugustoss.data.activationConditions.AbilityActivation;
import com.github.lucasaugustoss.data.activationConditions.StatusActivation;
import com.github.lucasaugustoss.data.classes.Move;
import com.github.lucasaugustoss.data.classes.Pokemon;
import com.github.lucasaugustoss.data.classes.effectFunctions.StatusConditionEffectFunction;
import com.github.lucasaugustoss.data.messages.MessageHandler;
import com.github.lucasaugustoss.data.messages.MessageStorage;
import com.github.lucasaugustoss.data.objects.effects.StatusConditionEffect;
import com.github.lucasaugustoss.data.objects.templates.MoveTemplate;
import com.github.lucasaugustoss.data.objects.templates.StatusConditionTemplate;
import com.github.lucasaugustoss.data.objects.templates.TypeTemplate;
import com.github.lucasaugustoss.data.properties.moves.Category;
import com.github.lucasaugustoss.data.properties.moves.InherentProperty;
import com.github.lucasaugustoss.data.properties.moves.MoveTarget;
import com.github.lucasaugustoss.data.properties.moves.MoveType;
import com.github.lucasaugustoss.data.properties.moves.TemporaryProperty;
import com.github.lucasaugustoss.data.properties.other.DamageSource;
import com.github.lucasaugustoss.data.properties.other.MessageType;
import com.github.lucasaugustoss.data.properties.stats.StatName;
import com.github.lucasaugustoss.loader.dtos.StatusConditionEffectDTO;
import com.github.lucasaugustoss.loader.factories.otherEffects.OtherStatusConditionEffects;
import com.github.lucasaugustoss.loader.factories.tools.FactoryTools;
import com.github.lucasaugustoss.simulator.Battle;
import com.github.lucasaugustoss.simulator.Damage;
import com.github.lucasaugustoss.simulator.actions.Action;
import com.github.lucasaugustoss.simulator.actions.ActionTarget;
import com.github.lucasaugustoss.simulator.actions.ActionTargetList;

public class StatusConditionEffectFactory {
    public static StatusConditionEffect buildEffect(
        StatusConditionEffectDTO dto,
        Map<String, TypeTemplate> typeMap,
        Map<String, MoveTemplate> moveMap,
        Map<String, StatusConditionTemplate> statusConditionMap
    ) {
        if (dto == null) {
            return null;
        }

        String type = dto.type;
        StatusActivation[] activation = FactoryTools.convertEnumArray(dto.activation, StatusActivation.class).toArray(new StatusActivation[0]);
        StatusConditionEffectFunction effect = null;

        switch (type) {
            case "chip_damage":
                effect = buildChipDamage(dto);
                break;

            case "chip_heal":
                effect = buildChipHeal(dto);
                break;

            case "stop_move":
                effect = buildStopMove(dto, typeMap, moveMap, statusConditionMap);
                break;

            case "count_down":
                effect = buildCountDown(dto, statusConditionMap);
                break;

            case "block_move_selection":
                effect = buildBlockMoveSelection(dto, statusConditionMap);
                break;

            case "lock":
                effect = buildLock(dto, statusConditionMap);
                break;

            case "protection":
                effect = buildProtection(dto);
                break;

            case "steal_move":
                effect = buildStealMove(dto, typeMap);
                break;

            case "end_status":
                effect = buildEndStatus(dto, statusConditionMap);
                break;

            case "cause_faint":
                effect = buildCauseFaint(dto);
                break;

            case "stat_change":
                effect = buildStatChange(dto);
                break;

            case "fixed_int":
                effect = buildFixedInt(dto);
                break;

            case "fixed_double":
                effect = buildFixedDouble(dto);
                break;

            case "other":
                effect = getOther(dto.otherID);
                break;

            default:
                return null;
        }

        return new StatusConditionEffect(type, activation, effect);
    }

    private static StatusConditionEffectFunction buildChipDamage(StatusConditionEffectDTO dto) {
        final double damageValue = FactoryTools.convertFraction(dto.damageFraction);
        final boolean damageIncreases = dto.damageIncreases;
        final boolean drain = dto.drain;

        return (thisCondition, pokemon, opponent, move, damage, hit, showMessages, activation) -> {
            double totalDamage = damageValue;
            if (damageIncreases) {
                totalDamage *= thisCondition.getCounter();
            }
            int chipDamage = (int) Math.floor(pokemon.getHP()*totalDamage);
            chipDamage = Integer.max(chipDamage, 1);

            MessageStorage message = new MessageStorage(
                thisCondition.getMessages().getName(), "chip damage", Map.of(
                    "Pokemon", pokemon.getName(true, false),
                    "Move", thisCondition.getCausingMove() != null ? thisCondition.getCausingMove().getName() : ""
                )
            );

            int drainAmount = drain ? 1 : 0;

            Damage.indirectDamage(pokemon, thisCondition.getCauser(), chipDamage, drainAmount, DamageSource.StatusCondition, thisCondition, message);

            if (damageIncreases &&
                !Battle.faintCheck(pokemon, null, false) &&
                thisCondition.getCounter() < 15) {
                thisCondition.setCounter(thisCondition.getCounter() + 1);
            }

            return null;
        };
    }

    private static StatusConditionEffectFunction buildChipHeal(StatusConditionEffectDTO dto) {
        final double healValue = FactoryTools.convertFraction(dto.damageFraction);

        return (thisCondition, pokemon, opponent, move, damage, hit, showMessages, activation) -> {
            if (pokemon.getCurrentHP() < pokemon.getHP()) {
                int healedDamage = Integer.max((int) Math.floor(pokemon.getHP()*healValue), 1);

                MessageHandler.add(thisCondition.getMessages().getName(), "chip heal", Map.of(
                    "Pokemon", pokemon.getName(true, false)
                ));

                Damage.heal(pokemon, null, healedDamage, true, false);
            }

            return null;
        };
    }

    private static StatusConditionEffectFunction buildStopMove(
        StatusConditionEffectDTO dto,
        Map<String, TypeTemplate> typeMap,
        Map<String, MoveTemplate> moveMap,
        Map<String, StatusConditionTemplate> statusConditionMap
    ) {
        final double chance = dto.chance != null ? FactoryTools.convertFraction(dto.chance) : 1;
        final InherentProperty ignoreStopProperty = FactoryTools.convertEnum(dto.ignoreStopProperty, InherentProperty.class);
        final boolean confusionHit = dto.confusionHit;
        final String specialStop = dto.specialStop != null ? dto.specialStop : "";

        return (thisCondition, pokemon, opponent, move, damage, hit, showMessages, activation) -> {
            MessageHandler.add(thisCondition.getMessages().getName(), "try move", Map.of(
                "Pokemon", pokemon.getName(true, false),
                "Causer", thisCondition.getCauser() != null ? thisCondition.getCauser().getName(true, false) : ""
            ));

            if (Math.random() < chance) {
                if (move.hasInherentProperty(ignoreStopProperty)) {
                    return true;
                }

                boolean willStop;
                switch (specialStop) {
                    case "taunt":
                        willStop = !move.isZPowered() && move.getCategory() == Category.Status;
                        break;

                    case "imprison":
                        boolean moveSealed = false;
                        for (Move userMove : pokemon.getTrueMoves()) {
                            if (userMove != null && move.compareTrue(userMove)) {
                                moveSealed = true;
                                break;
                            }
                        }
                        willStop = moveSealed;
                        break;

                    case "focus":
                        willStop = thisCondition.getCounter() == 1;
                        break;

                    case "throat_chop":
                        willStop = !move.isZMove() && !move.isZPowered() &&
                                   move.isMoveType(MoveType.Sound);
                        break;

                    case "move_disabled":
                        willStop = !move.isZPowered() && move == thisCondition.getAffectedMove() &&
                                   !move.getTemporaryProperties().contains(TemporaryProperty.Called);
                        break;

                    default:
                        willStop = true;
                        break;
                }

                if (!willStop) {
                    return true;
                }

                MessageType messageType = MessageHandler.currentType;
                if (activation == StatusActivation.TryAct || activation == StatusActivation.TryMove ||
                    activation == StatusActivation.OpponentTryAct) {
                    messageType = MessageType.M_FAIL;
                }

                MessageHandler.add(messageType, thisCondition.getMessages().getName(), "stop move", Map.of(
                    "Pokemon", move.getUser().getName(true, false),
                    "Move", move.getName()
                ));

                if (confusionHit) {
                    Move confusionMove = new Move(
                        moveMap.get("_confusion_hit_"),
                        pokemon
                    );

                    ActionTarget target = new ActionTarget(pokemon);
                    Damage.directDamage(pokemon, new ArrayList<>(List.of(target)), confusionMove, true);
                }

                if (thisCondition.compare(statusConditionMap.get("flinch")) &&
                    pokemon.getAbility().shouldActivate(AbilityActivation.Flinch)) {
                    pokemon.getAbility().activate(pokemon, null, null, null, null, 0, null, null, null, 0, showMessages, AbilityActivation.Flinch);
                }

                return false;
            }
            return true;
        };
    }

    private static StatusConditionEffectFunction buildCountDown(
        StatusConditionEffectDTO dto,
        Map<String, StatusConditionTemplate> statusConditionMap
    ) {
        final String lastTurnEffect = dto.lastTurnEffect != null ? dto.lastTurnEffect : "";

        return (thisCondition, pokemon, opponent, move, damage, hit, showMessages, activation) -> {
            if (thisCondition.getCounter() <= 0) {
                switch (lastTurnEffect) {
                    case "drowsiness":
                        statusConditionMap.get("sleep").apply(pokemon, thisCondition.getCausingMove(), null, true, false);
                        break;

                    default:
                        break;
                }

                if (!thisCondition.isVolatileCondition()) {
                    pokemon.endNonVolatileStatus(true);
                } else {
                    pokemon.endVolatileStatus(thisCondition, true);
                }
            } else {
                int dec = 1;
                if (pokemon.getAbility().shouldActivate(AbilityActivation.CallStatusTimerDec)) {
                    dec = (int) pokemon.getAbility().activate(pokemon, null, null, null, null, 0, thisCondition, null, null, 0, showMessages, AbilityActivation.CallStatusTimerDec);
                }

                thisCondition.setCounter(thisCondition.getCounter() - dec);

                if (thisCondition.getMessages() != null && thisCondition.getMessages().hasMessage("count down")) {
                    MessageType messageType = MessageHandler.currentType;
                    if (activation == StatusActivation.TryAct || activation == StatusActivation.TryMove ||
                        activation == StatusActivation.OpponentTryAct) {
                        messageType = MessageType.M_FAIL;
                    }

                    MessageHandler.add(messageType, thisCondition.getMessages().getName(), "count down", Map.of(
                        "Pokemon", pokemon.getName(true, false),
                        "Number", String.valueOf(thisCondition.getCounter())
                    ));
                }

                if (Arrays.asList(thisCondition.getActivation()).contains(StatusActivation.AfterCountDown)) {
                    Object result = thisCondition.activate(pokemon, opponent, move, damage, hit, showMessages, StatusActivation.AfterCountDown);
                    if ((activation == StatusActivation.TryAct || activation == StatusActivation.TryMove) &&
                        result instanceof Boolean) {
                        return (boolean) result;
                    }
                }
            }

            return true;
        };
    }

    private static StatusConditionEffectFunction buildBlockMoveSelection(
        StatusConditionEffectDTO dto,
        Map<String, StatusConditionTemplate> statusConditionMap
    ) {
        final String specialStop = dto.specialStop != null ? dto.specialStop : "";

        return (thisCondition, pokemon, opponent, move, damage, hit, showMessages, activation) -> {
            Move printedMove = move;

            boolean willBlock;
            switch (specialStop) {
                case "taunt":
                    willBlock = move.getCategory() == Category.Status;
                    break;

                case "torment":
                    willBlock = pokemon.getLastUsedMove() == move &&
                                !pokemon.hasVolatileStatus(statusConditionMap.get("rampage")) &&
                                !pokemon.hasVolatileStatus(statusConditionMap.get("charging_turn")) &&
                                !pokemon.hasVolatileStatus(statusConditionMap.get("semi_invulnerable_charging_turn")) &&
                                !pokemon.hasVolatileStatus(statusConditionMap.get("recharging_turn"));
                    break;

                case "imprison":
                    boolean moveSealed = false;
                    for (Move userMove : pokemon.getTrueMoves()) {
                        if (userMove != null && move.compareTrue(userMove)) {
                            moveSealed = true;
                            break;
                        }
                    }
                    willBlock = moveSealed;
                    break;

                case "encore":
                    willBlock = pokemon.getLastUsedMove() != null && move != pokemon.getLastUsedMove();
                    printedMove = pokemon.getLastUsedMove();
                    break;

                case "throat_chop":
                    willBlock = move.isMoveType(MoveType.Sound);
                    break;

                case "affected_move":
                    willBlock = move == thisCondition.getAffectedMove();
                    break;

                default:
                    willBlock = true;
                    break;
            }

            if (!willBlock) {
                return true;
            }

            if (showMessages) {
                thisCondition.getMessages().print("block move selection", Map.of(
                    "Pokemon", move.getUser().getTrueName(false, false),
                    "Move", printedMove.getName()
                ));
            }

            return false;
        };
    }

    private static StatusConditionEffectFunction buildLock(
        StatusConditionEffectDTO dto,
        Map<String, StatusConditionTemplate> statusConditionMap
    ) {
        final boolean fatigue = dto.fatigue;

        return (thisCondition, pokemon, opponent, move, damage, hit, showMessages, activation) -> {
            if (move.getTemporaryProperties().contains(TemporaryProperty.Copied)) {
                return null;
            }

            thisCondition.setCounter(thisCondition.getCounter() - 1);
            if (thisCondition.getCounter() <= 0) {
                pokemon.setReadiedMove(null);
                if (fatigue && !pokemon.hasVolatileStatus(statusConditionMap.get("confusion"))) {
                    statusConditionMap.get("confusion").apply(
                        pokemon, move, Map.of(
                            "Causer", pokemon
                        ),
                        false, false
                    );

                    MessageHandler.add(statusConditionMap.get("confusion").getMessages().getName(), "start by fatigue", Map.of(
                        "Pokemon", pokemon.getName(true, false)
                    ));
                }
            }
            return null;
        };
    }

    private static StatusConditionEffectFunction buildProtection(StatusConditionEffectDTO dto) {
        final boolean attacksOnly = dto.attacksOnly;
        final boolean maxGuard = dto.maxGuard;

        return (thisCondition, pokemon, opponent, move, damage, hit, showMessages, activation) -> {
            boolean affected = move != null && move.targetsOpponent(false);

            if (affected && attacksOnly) {
                affected = move.getCategory() != Category.Status;
            }

            if (activation == StatusActivation.OpponentTryUseMoveTargeted) {
                if (!maxGuard &&
                    opponent.getAbility().shouldActivate(AbilityActivation.OpponentTryProtect) &&
                    !((boolean) opponent.getAbility().activate(opponent, pokemon, move, null, null, hit, null, null, null, 0, true, AbilityActivation.OpponentTryProtect))) {
                    return new boolean[] {true, true};
                }

                if (affected &&
                    !move.isZMove() &&
                    (!move.hasInherentProperty(InherentProperty.IgnoresProtection) || maxGuard)) {
                    if (showMessages) {
                        MessageHandler.add(thisCondition.getMessages().getName(), "block move", Map.of(
                            "Pokemon", pokemon.getName(true, false)
                        ));
                    }

                    if (move.makesContact(false) &&
                        Arrays.asList(thisCondition.getActivation()).contains(StatusActivation.ProtectContact)) {
                        thisCondition.activate(opponent, pokemon, move, damage, hit, showMessages, StatusActivation.ProtectContact);
                    }

                    return new boolean[] {false, true};
                }
                if (move.hasInherentProperty(InherentProperty.BreaksProtection) && !maxGuard) {
                    pokemon.endVolatileStatus(thisCondition, true);
                    if (showMessages) {
                        MessageHandler.add(move.getMessages().getName(), "break protect", Map.of(
                            "Target", pokemon.getName(true, false)
                        ));
                    }
                }
                return new boolean[] {true, true};
            }
            if (activation == StatusActivation.OpponentDamageCalc) {
                if (affected && move.isZMove()) {
                    if (showMessages) {
                        MessageHandler.add(thisCondition.getMessages().getName(), "fail part", Map.of(
                            "Pokemon", pokemon.getName(true, false)
                        ));
                    }
                    return 0.25;
                }
                return 1.0;
            }
            return null;
        };
    }

    private static StatusConditionEffectFunction buildStealMove(
        StatusConditionEffectDTO dto,
        Map<String, TypeTemplate> typeMap
    ) {
        final String stealType = dto.stealType != null ? dto.stealType : "";

        return (thisCondition, pokemon, opponent, move, damage, hit, showMessages, activation) -> {
            boolean willSteal = !move.isZPowered() &&
                                !move.hasInherentProperty(InherentProperty.NotSnatchable) &&
                                !move.getTemporaryProperties().contains(TemporaryProperty.Snatched);

            if (willSteal) {
                switch (stealType) {
                    case "hydrokinesis":
                        willSteal = move.getType(false, false, hit).compare(typeMap.get("water")) && !move.isZMove();
                        break;

                    case "snatch":
                        willSteal = move.targetsUser();
                        break;

                    default:
                        break;
                }
            }

            if (willSteal) {
                MessageHandler.add(thisCondition.getMessages().getName(), "steal move", Map.of(
                    "Pokemon", pokemon.getName(true, false),
                    "Target", move.getUser().getName(true, false)
                ));

                Move copiedMove = new Move(move, pokemon);
                copiedMove.addProperty(TemporaryProperty.Snatched);

                ActionTargetList singleTarget = new ActionTargetList();
                if (copiedMove.getMoveTarget(false) == MoveTarget.Normal) {
                    if (move.getUser().getTeam() == pokemon.getTeam()) {
                        singleTarget = move.getTargets();
                    } else {
                        singleTarget = new ActionTargetList(move.getUser());
                    }
                }
                ActionTargetList targets = Battle.targetSelection(copiedMove, pokemon, singleTarget, false, true, false);

                Battle.addAction(new Action(copiedMove, pokemon, targets), move.getUser().getCurrentAction());

                return new boolean[] {false, false};
            }
            return new boolean[] {true, true};
        };
    }

    private static StatusConditionEffectFunction buildEndStatus(
        StatusConditionEffectDTO dto,
        Map<String, StatusConditionTemplate> statusConditionMap
    ) {
        final StatusConditionTemplate status = FactoryTools.convertObject(dto.status, statusConditionMap);

        return (thisCondition, pokemon, opponent, move, damage, hit, showMessages, activation) -> {
            if (pokemon.hasVolatileStatus(status)) {
                pokemon.endVolatileStatus(status, true);
            }
            return null;
        };
    }

    private static StatusConditionEffectFunction buildCauseFaint(StatusConditionEffectDTO dto) {
        final String target = dto.target;
        final String faintCondition = dto.faintCondition;

        return (thisCondition, pokemon, opponent, move, damage, hit, showMessages, activation) -> {
            boolean willFaint;
            switch (faintCondition) {
                case "timer":
                    willFaint = thisCondition.getCounter() == 0;
                    break;

                case "faint":
                    willFaint = move != null && move.getUser() != pokemon;
                    break;

                default:
                    willFaint = true;
                    break;
            }

            if (willFaint) {
                Pokemon faintTarget = target.equals("self") ? pokemon : opponent;

                MessageHandler.add(thisCondition.getMessages().getName(), "cause faint", Map.of(
                    "Pokemon", pokemon.getName(true, false)
                ));

                faintTarget.setCurrentHP(0);
                Battle.faintCheck(faintTarget, null, true);
            }
            return null;
        };
    }

    public static StatusConditionEffectFunction buildStatChange(StatusConditionEffectDTO dto) {
        final StatName[] stats = FactoryTools.convertEnumArray(dto.stats, StatName.class).toArray(new StatName[0]);
        final int[] stages = dto.stages;

        return (thisCondition, pokemon, opponent, move, damage, hit, showMessages, activation) -> {
            for (int i = 0; i < stats.length; i++) {
                StatName changedStat = stats[i];
                int changeStages = stages[i];

                pokemon.getStat(changedStat).change(changeStages, thisCondition, pokemon, true, false);
            }
            return null;
        };
    }

    private static StatusConditionEffectFunction buildFixedInt(StatusConditionEffectDTO dto) {
        final int intValue = dto.intValue;

        return (thisCondition, pokemon, opponent, move, damage, hit, showMessages, activation) -> {
            return intValue;
        };
    }

    private static StatusConditionEffectFunction buildFixedDouble(StatusConditionEffectDTO dto) {
        final double doubleValue = dto.doubleValue;

        return (thisCondition, pokemon, opponent, move, damage, hit, showMessages, activation) -> {
            return doubleValue;
        };
    }

    private static StatusConditionEffectFunction getOther(String otherID) {
        switch (otherID) {
            case "reset_counter":
                return OtherStatusConditionEffects.reset_counter;

            case "freeze":
                return OtherStatusConditionEffects.freeze;

            case "end":
                return OtherStatusConditionEffects.end;

            case "block_switch":
                return OtherStatusConditionEffects.block_switch;

            case "block_forced_switch":
                return OtherStatusConditionEffects.block_forced_switch;

            case "semi_invulnerable_charging_turn":
                return OtherStatusConditionEffects.semi_invulnerable_charging_turn;

            case "end_rampage":
                return OtherStatusConditionEffects.end_rampage;

            case "substitute":
                return OtherStatusConditionEffects.substitute;

            case "countering":
                return OtherStatusConditionEffects.countering;

            case "endure":
                return OtherStatusConditionEffects.endure;

            case "roost":
                return OtherStatusConditionEffects.roost;

            case "encore":
                return OtherStatusConditionEffects.encore;

            case "charge":
                return OtherStatusConditionEffects.charge;

            case "focus_break":
                return OtherStatusConditionEffects.focus_break;

            case "ability_removal":
                return OtherStatusConditionEffects.ability_removal;

            case "taking_aim":
                return OtherStatusConditionEffects.taking_aim;

            case "magic_coat":
                return OtherStatusConditionEffects.magic_coat;

            case "glaive_rush":
                return OtherStatusConditionEffects.glaive_rush;

            case "grudge":
                return OtherStatusConditionEffects.grudge;

            case "power_trick":
                return OtherStatusConditionEffects.power_trick;

            case "center_of_attention":
                return OtherStatusConditionEffects.center_of_attention;

            case "nefarious_web":
                return OtherStatusConditionEffects.nefarious_web;

            default:
                return null;
        }
    }
}
