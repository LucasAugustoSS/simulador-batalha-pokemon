package com.github.lucasaugustoss.loader.factories;

import java.util.Map;

import com.github.lucasaugustoss.data.activationConditions.AbilityActivation;
import com.github.lucasaugustoss.data.activationConditions.ItemActivation;
import com.github.lucasaugustoss.data.classes.Move;
import com.github.lucasaugustoss.data.classes.Pokemon;
import com.github.lucasaugustoss.data.classes.effectFunctions.ItemEffectFunction;
import com.github.lucasaugustoss.data.messages.MessageHandler;
import com.github.lucasaugustoss.data.messages.MessageStorage;
import com.github.lucasaugustoss.data.objects.effects.ItemEffect;
import com.github.lucasaugustoss.data.objects.templates.StatusConditionTemplate;
import com.github.lucasaugustoss.data.objects.templates.TypeTemplate;
import com.github.lucasaugustoss.data.properties.items.ItemType;
import com.github.lucasaugustoss.data.properties.moves.Category;
import com.github.lucasaugustoss.data.properties.other.DamageSource;
import com.github.lucasaugustoss.data.properties.stats.StatName;
import com.github.lucasaugustoss.loader.dtos.ItemEffectDTO;
import com.github.lucasaugustoss.loader.factories.otherEffects.OtherItemEffects;
import com.github.lucasaugustoss.loader.factories.tools.FactoryTools;
import com.github.lucasaugustoss.simulator.Battle;
import com.github.lucasaugustoss.simulator.Damage;

public class ItemEffectFactory {
    public static ItemEffect buildEffect(
        ItemEffectDTO dto,
        Map<String, TypeTemplate> typeMap,
        Map<String, StatusConditionTemplate> statusConditionMap
    ) {
        if (dto == null) {
            return null;
        }

        String type = dto.type;
        boolean sheerForceNegated = dto.sheerForceNegated;
        ItemActivation[] activation = FactoryTools.convertEnumArray(dto.activation, ItemActivation.class).toArray(new ItemActivation[0]);
        ItemEffectFunction effect = null;

        switch (type) {
            case "power_boost":
                effect = buildPowerBoost(dto, typeMap);
                break;

            case "eat":
                effect = buildEat(dto);
                break;

            case "heal":
                effect = buildHeal(dto);
                break;
                
            case "chip_damage":
                effect = buildChipDamage(dto);
                break;

            case "stat_change":
                effect = buildStatChange(dto);
                break;

            case "modify_stat":
                effect = buildModifyStat(dto);
                break;

            case "modify_damage":
                effect = buildModifyDamage(dto);
                break;

            case "block_move_selection":
                effect = buildBlockMoveSelection(dto);
                break;

            case "status_condition":
                effect = buildStatusCondition(dto, statusConditionMap);
                break;

            case "other":
                effect = getOther(dto.otherID);
                break;

            default:
                return null;
        }

        return new ItemEffect(type, sheerForceNegated, activation, effect);
    }

    private static ItemEffectFunction buildPowerBoost(
        ItemEffectDTO dto,
        Map<String, TypeTemplate> typeMap
    ) {
        final boolean validUserOnly = dto.validUserOnly;
        final TypeTemplate[] boostedTypes = FactoryTools.convertObjectArray(dto.boostedTypes, typeMap).toArray(new TypeTemplate[0]);
        final double modifier = dto.modifier;

        return (thisItem, holder, user, opponent, move, damage, hit, showMessages, activation) -> {
            if (validUserOnly && !thisItem.heldByValidUser(true)) {
                return 1.0;
            }

            if (boostedTypes.length > 0) {
                for (TypeTemplate type : boostedTypes) {
                    if (move.getType(false, false, hit).compare(type)) {
                        return modifier;
                    }
                }
            } else {
                return modifier;
            }

            return 1.0;
        };
    }

    private static ItemEffectFunction buildEat(ItemEffectDTO dto) {
        final String eatCondition = dto.eatCondition;
        final double pinchHP = dto.pinchHP != null ? FactoryTools.convertFraction(dto.pinchHP) : 0;

        return (thisItem, holder, user, opponent, move, damage, hit, showMessages, activation) -> {
            boolean willEat = activation == ItemActivation.ForceUse;
            if (!willEat) {
                switch (eatCondition) {
                    case "pinch":
                        double pinchHPValue = pinchHP;
                        if (user.getAbility().shouldActivate(AbilityActivation.CallPinchHP)) {
                            pinchHPValue = (double) user.getAbility().activate(user, opponent, null, null, null, 0, null, null, null, 0, true, AbilityActivation.CallPinchHP);
                        }

                        willEat = user.getCurrentHP() <= user.getHP()*pinchHPValue;
                        break;

                    default:
                        break;
                }
            }

            if (willEat) {
                thisItem.activate(holder, user, opponent, move, damage, hit, showMessages, ItemActivation.Eat);
                if (thisItem.getType() == ItemType.Berry &&
                    user.getAbility().shouldActivate(AbilityActivation.EatBerry)) {
                    user.getAbility().activate(user, opponent, null, null, null, 0, null, null, null, 0, true, AbilityActivation.EatBerry);
                }

                thisItem.setConsumed(true);
                thisItem.consume(user == holder, false);
            }
            return null;
        };
    }

    private static ItemEffectFunction buildHeal(ItemEffectDTO dto) {
        final int healSet = dto.healSet;
        final double healFraction = dto.healFraction != null ? FactoryTools.convertFraction(dto.healFraction) : 0;

        return (thisItem, holder, user, opponent, move, damage, hit, showMessages, activation) -> {
            MessageHandler.add("modify_health", "heal item", Map.of(
                "Pokemon", user.getName(true, true),
                "Item", thisItem.getName()
            ));

            int healSetValue = healSet;
            double healFractionValue = healFraction;
            if (thisItem.getType() == ItemType.Berry &&
                user.getAbility().shouldActivate(AbilityActivation.ModifyBerryEffect)) {
                int abilityMultiplier = (int) user.getAbility().activate(user, opponent, null, null, null, 0, null, null, null, 0, true, AbilityActivation.ModifyBerryEffect);

                healSetValue *= abilityMultiplier;
                healFractionValue *= abilityMultiplier;
            }

            int healedDamage = healSetValue > 0 ? healSetValue : (int) Math.floor(user.getHP()*healFractionValue);
            Damage.heal(user, null, healedDamage, true, false);

            return null;
        };
    }

    private static ItemEffectFunction buildChipDamage(ItemEffectDTO dto) {
        final String target = dto.target;
        final double damageValue = dto.damageFraction != null ? FactoryTools.convertFraction(dto.damageFraction) : 0;
        final String specialCondition = dto.specialCondition != null ? dto.specialCondition : "";

        return (thisItem, holder, user, opponent, move, damage, hit, showMessages, activation) -> {
            Pokemon itemTarget = target.equals("user") ? user : opponent;

            boolean rightSpecial = false;
            switch (specialCondition) {
                case "damaging_move":
                    rightSpecial = move.getCategory() != Category.Status;
                    break;

                case "contact":
                    rightSpecial = move.makesContact(false);
                    break;

                default:
                    rightSpecial = true;
                    break;
            }

            if (!rightSpecial) {
                return null;
            }

            int chipDamage = (int) Math.floor(itemTarget.getHP()*damageValue);
            chipDamage = Integer.max(chipDamage, 1);

            MessageStorage message = new MessageStorage(
                thisItem.getMessages().getName(), "chip damage", Map.of(
                    "Pokemon", itemTarget.getName(true, false),
                    "Causer", holder.getName(true, false)
                )
            );

            Damage.indirectDamage(itemTarget, user, chipDamage, 0, DamageSource.StatusCondition, thisItem, message);

            return null;
        };
    }

    private static ItemEffectFunction buildStatChange(ItemEffectDTO dto) {
        final StatName stat = FactoryTools.convertEnum(dto.stat, StatName.class);
        final int stages = dto.stages;

        return (thisItem, holder, user, opponent, move, damage, hit, showMessages, activation) -> {
            int stagesValue = stages;
            if (thisItem.getType() == ItemType.Berry &&
                user.getAbility().shouldActivate(AbilityActivation.ModifyBerryEffect)) {
                stagesValue *= (int) user.getAbility().activate(user, opponent, null, null, null, 0, null, null, null, 0, true, AbilityActivation.ModifyBerryEffect);
            }

            user.getStat(stat).change(stagesValue, thisItem, user, true, false);
            return null;
        };
    }

    public static ItemEffectFunction buildModifyStat(ItemEffectDTO dto) {
        final double modifier = dto.modifier;
        final String specialCondition = dto.specialCondition != null ? dto.specialCondition : "";

        return (thisItem, holder, user, opponent, move, damage, hit, showMessages, activation) -> {
            boolean rightSpecial;
            switch (specialCondition) {
                case "eviolite":
                    rightSpecial = user.getEvolutions().length > 0;
                    break;

                default:
                    rightSpecial = true;
                    break;
            }

            if (!rightSpecial) {
                return 1.0;
            }

            return modifier;
        };
    }

    private static ItemEffectFunction buildModifyDamage(ItemEffectDTO dto) {
        final double modifier = dto.modifier;
        final String specialCondition = dto.specialCondition != null ? dto.specialCondition : "";

        return (thisItem, holder, user, opponent, move, damage, hit, showMessages, activation) -> {
            boolean willModify;
            switch (specialCondition) {
                case "super_effective":
                    double effectivenessMultiplier = 1;
                    effectivenessMultiplier *= Damage.superEffective(move, opponent, hit);
                    effectivenessMultiplier /= Damage.notVeryEffective(move, opponent, hit);

                    willModify = effectivenessMultiplier > 1;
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

    private static ItemEffectFunction buildBlockMoveSelection(ItemEffectDTO dto) {
        final String specialCondition = dto.specialCondition != null ? dto.specialCondition : "";

        return (thisItem, holder, user, opponent, move, damage, hit, showMessages, activation) -> {
            Move printedMove = move;

            boolean willBlock;
            switch (specialCondition) {
                case "assault_vest":
                    willBlock = move.getCategory() == Category.Status;
                    break;

                case "choice":
                    willBlock = thisItem.getAffectedMove() != null && move != thisItem.getAffectedMove();
                    printedMove = thisItem.getAffectedMove();
                    break;

                default:
                    willBlock = true;
                    break;
            }

            if (!willBlock) {
                return true;
            }

            if (showMessages) {
                thisItem.getMessages().print("block move selection", Map.of(
                    "Pokemon", user.getName(false, false),
                    "Move", printedMove.getName()
                ));
            }

            return false;
        };
    }

    private static ItemEffectFunction buildStatusCondition(
        ItemEffectDTO dto,
        Map<String, StatusConditionTemplate> statusConditionMap
    ) {
        final StatusConditionTemplate statusCondition = FactoryTools.convertObject(dto.statusCondition, statusConditionMap);
        final String target = dto.target;

        return (thisItem, holder, user, opponent, move, damage, hit, showMessages, activation) -> {
            Pokemon itemTarget = target.equals("user") ? user : opponent;
            if (!Battle.faintCheck(itemTarget, null, false) &&
                itemTarget.getNonVolatileStatus().compare(statusConditionMap.get("none"))) {
                statusCondition.apply(itemTarget, thisItem, null, true, false);
            }
            return null;
        };
    }

    private static ItemEffectFunction getOther(String otherID) {
        switch (otherID) {
            case "focus_sash":
                return OtherItemEffects.focus_sash;

            case "choice_lock":
                return OtherItemEffects.choice_lock;

            case "force_use":
                return OtherItemEffects.force_use;

            case "primal_reversion":
                return OtherItemEffects.primal_reversion;

            default:
                return null;
        }
    }
}
