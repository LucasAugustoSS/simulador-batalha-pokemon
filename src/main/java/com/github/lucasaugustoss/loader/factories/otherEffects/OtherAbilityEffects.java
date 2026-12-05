package com.github.lucasaugustoss.loader.factories.otherEffects;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.github.lucasaugustoss.data.activationConditions.AbilityActivation;
import com.github.lucasaugustoss.data.classes.FieldCondition;
import com.github.lucasaugustoss.data.classes.Item;
import com.github.lucasaugustoss.data.classes.Move;
import com.github.lucasaugustoss.data.classes.Pokemon;
import com.github.lucasaugustoss.data.classes.StatusCondition;
import com.github.lucasaugustoss.data.classes.Type;
import com.github.lucasaugustoss.data.classes.effectFunctions.AbilityEffectFunction;
import com.github.lucasaugustoss.data.messages.MessageHandler;
import com.github.lucasaugustoss.data.objects.Data;
import com.github.lucasaugustoss.data.objects.effects.MoveEffect;
import com.github.lucasaugustoss.data.objects.templates.StatusConditionTemplate;
import com.github.lucasaugustoss.data.objects.templates.TypeTemplate;
import com.github.lucasaugustoss.data.properties.items.ItemType;
import com.github.lucasaugustoss.data.properties.moves.Category;
import com.github.lucasaugustoss.data.properties.moves.EffectTarget;
import com.github.lucasaugustoss.data.properties.moves.InherentProperty;
import com.github.lucasaugustoss.data.properties.moves.MoveTarget;
import com.github.lucasaugustoss.data.properties.moves.MoveType;
import com.github.lucasaugustoss.data.properties.moves.TemporaryProperty;
import com.github.lucasaugustoss.data.properties.stats.StatName;
import com.github.lucasaugustoss.simulator.Battle;
import com.github.lucasaugustoss.simulator.Damage;
import com.github.lucasaugustoss.simulator.actions.Action;
import com.github.lucasaugustoss.simulator.actions.ActionTarget;
import com.github.lucasaugustoss.simulator.actions.ActionTargetList;

public class OtherAbilityEffects {
    public static final AbilityEffectFunction air_lock =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (condition == AbilityActivation.Entry || condition == AbilityActivation.AbilityUpdate) {
                MessageHandler.add(thisAbility.getMessages().getName(), "start", Map.of(
                    "Pokemon", self.getName(true, false)
                ));

                for (Pokemon activePokemon : Battle.orderActivePokemonList()) {
                    if (activePokemon.getAbility().shouldActivate(AbilityActivation.WeatherChange)) {
                        activePokemon.getAbility().activate(activePokemon, null, null, null, null, 0, null, null, null, 0, true, AbilityActivation.WeatherChange);
                    }
                }
            }

            if (condition == AbilityActivation.CallWeather) {
                if (!Battle.faintCheck(self, null, false) &&
                    Arrays.asList(Battle.teams.get(self.getTeam()).getActivePokemon()).contains(self)) { // garante que não vai afetar as abilities em SwitchOut
                    return Data.get().getFieldCondition("clear").cause(null, null, -1, null);
                }
                return Battle.getTrueWeather();
            }

            boolean otherHasAbility = false;
            for (Pokemon other : Battle.getAllActivePokemon(self)) {
                if (other.getAbility().compare(Data.get().getAbility("air_lock")) &&
                    other.getAbility().shouldActivate(null)) {
                    otherHasAbility = true;
                    break;
                }
            }

            if ((condition == AbilityActivation.SwitchOut || condition == AbilityActivation.Removed || condition == AbilityActivation.FaintUser) &&
                !otherHasAbility) {

                if (!self.getAbility().compare(Data.get().getAbility("delta_stream"))) { // garante que não vai aparecer quando o Rayquaza Mega Evoluir
                    MessageHandler.add(thisAbility.getMessages().getName(), "end", Map.of(
                        "Pokemon", self.getName(true, false)
                    ));
                }

                for (Pokemon activePokemon : Battle.orderActivePokemonList()) {
                    if (activePokemon.getAbility().shouldActivate(AbilityActivation.WeatherChange)) {
                        activePokemon.getAbility().activate(activePokemon, null, null, null, null, 0, null, null, null, 0, true, AbilityActivation.WeatherChange);
                    }
                }
            }

            return null;
        };

    public static final AbilityEffectFunction anticipation =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            boolean triggered = false;
            for (Pokemon opponentPokemon : Battle.getOpposingPokemon(self.getTeam())) {
                for (Move opponentMove : opponentPokemon.getMoves()) {
                    if (opponentMove == null) {
                        continue;
                    }

                    if (opponentMove.hasInherentProperty(InherentProperty.OneHitKO)) {
                        triggered = true;
                        break;
                    }

                    double effectivenessMultiplier = 1;

                    effectivenessMultiplier *= Damage.superEffective(opponentMove, self, hit);
                    effectivenessMultiplier /= Damage.notVeryEffective(opponentMove, self, hit);

                    if (effectivenessMultiplier > 1) {
                        triggered = true;
                        break;
                    }
                }

                if (triggered) break;
            }

            if (triggered) {
                MessageHandler.add(thisAbility.getMessages().getName(), "activate", Map.of(
                    "Pokemon", self.getName(true, false)
                ));
            }

            return null;
        };

    public static final AbilityEffectFunction antithesis =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (condition == AbilityActivation.CallUserSuperEffective || condition == AbilityActivation.CallOpponentSuperEffective) {
                List<TypeTemplate> newWeaknesses = new ArrayList<>();

                for (TypeTemplate type2 : Data.get().getTypeList().values()) {
                    for (TypeTemplate type2Weakness : type2.getSuperEffective()) {
                        if (type2Weakness.compare(type)) {
                            newWeaknesses.add(type2);
                            break;
                        }
                    }
                }

                return newWeaknesses.toArray(new TypeTemplate[0]);
            }

            if (condition == AbilityActivation.CallUserNotVeryEffective || condition == AbilityActivation.CallOpponentNotVeryEffective) {
                List<TypeTemplate> newResistances = new ArrayList<>();

                for (TypeTemplate type2 : Data.get().getTypeList().values()) {
                    for (TypeTemplate type2Resistance : type2.getNotVeryEffective()) {
                        if (type2Resistance.compare(type)) {
                            newResistances.add(type2);
                            break;
                        }
                    }
                }

                return newResistances.toArray(new TypeTemplate[0]);
            }

            if (condition == AbilityActivation.CallUserIneffective || condition == AbilityActivation.CallOpponentIneffective) {
                List<TypeTemplate> newImmunities = new ArrayList<>();

                for (TypeTemplate type2 : Data.get().getTypeList().values()) {
                    for (TypeTemplate type2Immunity : type2.getIneffective()) {
                        if (type2Immunity.compare(type)) {
                            newImmunities.add(type2);
                            break;
                        }
                    }
                }

                return newImmunities.toArray(new TypeTemplate[0]);
            }

            return null;
        };

    public static final AbilityEffectFunction block_stat_drops =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (statChangeStages < 0) {
                MessageHandler.add(thisAbility.getMessages().getName(), "block stat drop", Map.of(
                    "Pokemon", self.getName(true, false)
                ));
                return true;
            }
            return false;
        };

    public static final AbilityEffectFunction cursed_body =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (Math.random() < 3.0/10.0) {
                if (!move.compare(Data.get().getMove("struggle"))) {
                    Move disabledMove = move.getMoveOrigin() == null ? move : move.getMoveOrigin();
                    Data.get().getStatusCondition("move_disabled").apply(
                        opponent, thisAbility, Map.of(
                            "Affected Move", disabledMove
                        ),
                        true, false
                    );
                }
            }
            return null;
        };

    public static final AbilityEffectFunction dancer =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (condition == AbilityActivation.AnyMoveSuccess) {
                if (move.isMoveType(MoveType.Dance) &&
                    !move.getTemporaryProperties().contains(TemporaryProperty.Copied) &&
                    !move.getTemporaryProperties().contains(TemporaryProperty.Snatched) &&
                    self.getVolatileStatus(Data.get().getStatusCondition("semi_invulnerable_charging_turn")) == null) {
                    Move copiedMove = new Move(move, self);
                    copiedMove.addProperty(TemporaryProperty.Copied);

                    ActionTargetList singleTarget = new ActionTargetList();
                    if (copiedMove.getMoveTarget(false) == MoveTarget.Normal) {
                        if (move.getUser().getTeam() == self.getTeam()) {
                            singleTarget = move.getTargets();
                        } else {
                            singleTarget = new ActionTargetList(move.getUser());
                        }
                    }
                    ActionTargetList targets = Battle.targetSelection(copiedMove, self, singleTarget, false, true, false);

                    Battle.addAction(new Action(copiedMove, self, targets), move.getUser().getCurrentAction());

                    thisAbility.setPersistentActive(true);
                }
            }

            if (condition == AbilityActivation.StartMessage) {
                if (thisAbility.persistentIsActive()) {
                    MessageHandler.add(thisAbility.getMessages().getName(), "copy move", Map.of(
                        "Pokemon", self.getName(true, false)
                    ));
                    thisAbility.setPersistentActive(false);
                }
            }

            return null;
        };

    public static final AbilityEffectFunction darkest_day =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (condition == AbilityActivation.UserPowerCalc) {
                if (!move.compare(Data.get().getMove("dynamax_cannon")) && !move.compare(Data.get().getMove("eternabeam"))) {
                    if (move.getPower(false, true, opponent, 0) >= 150) {
                        return 1.0;
                    }

                    if (move.getPower(false, true, opponent, 0)*1.1 > 150) {
                        return 150.0/move.getPower(false, true, opponent, 0);
                    }

                    return 1.1;
                }
                return 1.0;
            }

            // mudanças de Dynamax Cannon e Eternabeam são feitas nos respectivos movimentos

            if (condition == AbilityActivation.OpponentDamageCalc) {
                if (move.compare(Data.get().getMove("behemoth_blade")) || move.compare(Data.get().getMove("behemoth_bash")) || move.compare(Data.get().getMove("dynamax_cannon"))) {
                    return 1.5;
                }
                return 1.0;
            }

            if (condition == AbilityActivation.CallMove) {
                if (move != null &&
                    move.getCategory() == Category.Status) {
                    Move maxGuard = new Move(Data.get().getMove("max_guard"), move, self);

                    return maxGuard;
                }
                return move;
            }

            if (condition == AbilityActivation.TurnEnd) {
                thisAbility.setCounter(thisAbility.getCounter() + 1);

                if (thisAbility.getCounter() > 3) {
                    MessageHandler.add(self.getMessages().getName(), "form base", Map.of(
                        "Pokemon", self.getName(true, false)
                    ));
                    self.changeForm("");
                }
            }

            // ativa ao trocar de forma
            if (condition == AbilityActivation.Removed) {
                MessageHandler.add(thisAbility.getMessages().getName(), "end", null);
            }

            return null;
        };

    public static final AbilityEffectFunction disable_permanent =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            thisAbility.setActive(false);
            return null;
        };

    public static final AbilityEffectFunction download =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            int opponentDef = 0;
            int opponentSpD = 0;

            for (Pokemon opponentPokemon : Battle.getOpposingPokemon(self.getTeam())) {
                int Def = opponentPokemon.getStat(StatName.Def).getValue();
                int DefStages = opponentPokemon.getStat(StatName.Def).getStages(null, null);
                double valDef = 1 + Math.abs(DefStages)*0.5;
                opponentDef += (int) (DefStages >= 0 ? Def*valDef : Def/valDef);

                int SpD = opponentPokemon.getStat(StatName.SpD).getValue();
                int SpDStages = opponentPokemon.getStat(StatName.SpD).getStages(null, null);
                double valSpD = 1 + Math.abs(SpDStages)*0.5;
                opponentSpD += (int) (SpDStages >= 0 ? SpD*valSpD : SpD/valSpD);
            }

            if (opponentDef < opponentSpD) {
                self.getStat(StatName.Atk).change(1, thisAbility, self, true, false);
            } else {
                self.getStat(StatName.SpA).change(1, thisAbility, self, true, false);
            }

            return null;
        };

    public static final AbilityEffectFunction early_bird =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (statusCondition.compare(Data.get().getStatusCondition("sleep"))) {
                return 2;
            }
            return 1;
        };

    public static final AbilityEffectFunction effect_spore =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (!move.makesContact(false)) {
                return null;
            }

            if (opponent.hasType(Data.get().getType("grass")) || opponent.getAbility().compare(Data.get().getAbility("overcoat"))) {
                return null;
            }

            if (Math.random() < 0.3) {
                StatusConditionTemplate[] statusConditions = new StatusConditionTemplate[] {
                    Data.get().getStatusCondition("poison"),
                    Data.get().getStatusCondition("paralysis"),
                    Data.get().getStatusCondition("sleep")
                };

                int statusConditionIndex = (int) (Math.random()*statusConditions.length);
                StatusConditionTemplate inflictedStatus = statusConditions[statusConditionIndex];

                if (!opponent.getNonVolatileStatus().compare(Data.get().getStatusCondition("none"))) {
                    return null;
                }

                inflictedStatus.apply(opponent, thisAbility, null, true, false);
            }

            return null;
        };

    public static final AbilityEffectFunction flash_fire =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (condition == AbilityActivation.TryHitUser) {
                if (move.getType(false, false, hit).compare(Data.get().getType("fire")) && move.targetsOpponent()) {
                    if (!thisAbility.persistentIsActive()) {
                        MessageHandler.add(thisAbility.getMessages().getName(), "activate", Map.of(
                            "Pokemon", self.getName(true, false)
                        ));
                        thisAbility.setPersistentActive(true);
                    } else {
                        MessageHandler.add(thisAbility.getMessages().getName(), "block move", Map.of(
                            "Pokemon", self.getName(true, false)
                        ));
                    }
                    return new boolean[] {false, true};
                }
                return new boolean[] {true, true};
            }

            if (condition == AbilityActivation.TryHitUserTest) {
                if (move.getType(false, false, hit).compare(Data.get().getType("fire")) && move.targetsOpponent()) {
                    return false;
                }
                return true;
            }

            if (condition == AbilityActivation.AttackCalc || condition == AbilityActivation.SpecialAttackCalc) {
                if (thisAbility.persistentIsActive() &&
                    move.getType(false, false, hit).compare(Data.get().getType("fire"))) {
                    return 1.5;
                }
                return 1.0;
            }

            return null;
        };

    public static final AbilityEffectFunction forecast =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            String form = "Normal";

            if (Battle.getWeather(null).compare(Data.get().getFieldCondition("sun")) || Battle.getWeather(null).compare(Data.get().getFieldCondition("desolate_land"))) {
                form = "Sunny";
            } else if (Battle.getWeather(null).compare(Data.get().getFieldCondition("rain")) || Battle.getWeather(null).compare(Data.get().getFieldCondition("primordial_sea"))) {
                form = "Rainy";
            } else if (Battle.getWeather(null).compare(Data.get().getFieldCondition("snow"))) {
                form = "Snowy";
            }

            if (!self.getForm().equals(form)) {
                MessageHandler.add("pokemon", "change form", Map.of(
                    "Pokemon", self.getName(true, false),
                    "Form", form
                ));
                self.changeForm(form);
            }

            return null;
        };

    public static final AbilityEffectFunction frisk =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            for (Pokemon opponentPokemon : Battle.getOpposingPokemon(self.getTeam())) {
                if (!opponentPokemon.getItem().compare(Data.get().getItem("none"))) {
                    MessageHandler.add(thisAbility.getMessages().getName(), "activate", Map.of(
                        "Pokemon", self.getName(true, false),
                        "Target", opponentPokemon.getName(true, false),
                        "Item", opponentPokemon.getItem().getName()
                    ));
                }
            }
            return null;
        };

    public static final AbilityEffectFunction gorilla_tactics =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (condition == AbilityActivation.UseMove) {
                thisAbility.setAffectedMove(move);
            }

            if (condition == AbilityActivation.TrySelectMove) {
                if (thisAbility.getAffectedMove() != null && move != thisAbility.getAffectedMove()) {
                    if (showMessages) {
                        thisAbility.getMessages().print("block move selection", Map.of(
                            "Pokemon", self.getName(true, false),
                            "Move", thisAbility.getAffectedMove().getName()
                        ));
                    }
                    return false;
                }
                return true;
            }

            return null;
        };

    public static final AbilityEffectFunction block_forced_switch =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            MessageHandler.add(thisAbility.getMessages().getName(), "block forced switch", Map.of(
                "Pokemon", self.getName(true, false)
            ));
            return false;
        };

    public static final AbilityEffectFunction hunger_switch =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (self.justSwitchedIn()) {
                return null;
            }

            String form = self.getForm().equals("Full Belly") ? "Hangry" : "Full Belly";

            MessageHandler.add("pokemon", "change form", Map.of(
                "Pokemon", self.getName(true, false),
                "Form", form
            ));
            self.changeForm(form);

            return null;
        };

    public static final AbilityEffectFunction illusion =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            Pokemon disguise = null;
            for (int i = Battle.teams.get(self.getTeam()).getTeam().size() - 1; i >= 0; i--) {
                Pokemon teamMember = Battle.teams.get(self.getTeam()).getTeam().get(i);
                if (teamMember != null && !Battle.faintCheck(teamMember, null, false)) {
                    disguise = teamMember;
                    break;
                }
            }
            if (disguise == self) {
                disguise = null;
            }

            if (condition == AbilityActivation.CallUserData) {
                if (disguise != null) {
                    return disguise;
                } else {
                    return self;
                }
            }

            if (condition == AbilityActivation.HitUser || condition == AbilityActivation.Removed) {
                if (disguise != null) {
                    thisAbility.setActive(false);

                    MessageHandler.add(thisAbility.getMessages().getName(), "end", Map.of(
                        "Pokemon", self.getName(true, false)
                    ));
                }
            }

            return null;
        };

    public static final AbilityEffectFunction protean =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (!thisAbility.persistentIsActive()) {
                Type newType = move.getType(false, false, hit);
                self.setTypes(new Type[] {newType});

                MessageHandler.add(thisAbility.getMessages().getName(), "change type", Map.of(
                    "Pokemon", self.getName(true, false),
                    "Type", newType.getName()
                ));

                thisAbility.setPersistentActive(true);
            }
            return null;
        };

    public static final AbilityEffectFunction long_reach =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (move != null && move.makesContact(true)) {
                Action action = Battle.findAction(self, true);
                action.lockAtStart();
            }
            return null;
        };

    public static final AbilityEffectFunction magic_bounce =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (move.getCategory() == Category.Status && move.targetsOpponent() &&
                !move.hasInherentProperty(InherentProperty.NotReflectable) &&
                !move.getTemporaryProperties().contains(TemporaryProperty.Reflected)) {
                MessageHandler.add(thisAbility.getMessages().getName(), "block move", Map.of(
                    "Pokemon", self.getName(true, false),
                    "Move", move.getName()
                ));

                Move copiedMove = new Move(move, self);
                for (TemporaryProperty property : move.getTemporaryProperties()) {
                    copiedMove.addProperty(property);
                }
                copiedMove.addProperty(TemporaryProperty.Reflected);

                ActionTarget target = new ActionTarget(opponent);
                Battle.addAction(new Action(copiedMove, self, new ActionTargetList(target)), opponent.getCurrentAction());

                return new boolean[] {false, false};
            }
            return new boolean[] {true, true};
        };

    public static final AbilityEffectFunction magician =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (!self.getItem().compare(Data.get().getItem("none")) ||
                opponent.getItem().compare(Data.get().getItem("none"))) {
                return null;
            }

            if (opponent.getAbility().shouldActivate(move, AbilityActivation.TryRemoveItem) &&
                !((boolean) opponent.getAbility().activate(opponent, self, move, null, null, 0, null, null, null, 0, true, AbilityActivation.TryRemoveItem))) {
                return null;
            }

            boolean opponentRemovable = (!opponent.getItem().heldByValidUser(true) || !opponent.getItem().isTetheredToValidUser()) && opponent.getItem().getType() != ItemType.ZCrystal;
            boolean selfGivable = !opponent.getItem().isValidUser(self) || !opponent.getItem().isTetheredToValidUser();

            if (!opponentRemovable || !selfGivable) {
                return null;
            }

            if (!move.targetsOpponent() ||
                // Fling, Natural Gift, Future Sight e Doom Desire não ativam
                move.compare(Data.get().getMove("fling")) ||
                move.compare(Data.get().getMove("future_sight")) ||
                move.compare(Data.get().getMove("doom_desire"))) {
                return null;
            }

            MessageHandler.add("item", "steal ability", Map.of(
                "Pokemon", self.getName(true, false),
                "Ability", thisAbility.getName(),
                "Target", opponent.getName(true, false),
                "Item", opponent.getItem().getName()
            ));
            self.giveItem(opponent.takeItem());

            return null;
        };

    public static final AbilityEffectFunction mega_sol =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            return Data.get().getFieldCondition("sun").cause(null, null, -1, null);
        };

    public static final AbilityEffectFunction no_guard =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            move.addProperty(TemporaryProperty.CantMiss);
            return null;
        };

    public static final AbilityEffectFunction parental_bond =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (condition == AbilityActivation.CallHits) {
                if (move.getCategory() == Category.Status ||
                    move.isZMove() ||
                    move.getHits().length > 1 ||
                    move.getHits()[0] > 1 ||
                    move.isMoveType(MoveType.Delayed) ||
                    move.hasInherentProperty(InherentProperty.OneHitKO) ||
                    move.hasInherentProperty(InherentProperty.Charges) ||
                    move.hasInherentProperty(InherentProperty.ParentalBondUnaffected)) {
                    return 1;
                }
                move.addProperty(TemporaryProperty.ParentalBondNerfed);
                return 2;
            }

            if (condition == AbilityActivation.UserDamageCalc) {
                if (hit > 0 && move.getTemporaryProperties().contains(TemporaryProperty.ParentalBondNerfed)) {
                    return 0.25;
                }
                return 1.0;
            }

            return null;
        };

    public static final AbilityEffectFunction perish_body =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (!move.makesContact(false)) {
                return null;
            }

            boolean opponentPerish = Data.get().getStatusCondition("perish_song").apply(opponent, thisAbility, null, true, false)[0];
            boolean userPerish = Data.get().getStatusCondition("perish_song").apply(self, thisAbility, null, true, false)[0];

            if (opponentPerish || userPerish) {
                MessageHandler.add(thisAbility.getMessages().getName(), "activate", Map.of(
                    "Pokemon", self.getName(true, false)
                ));
            }

            return null;
        };

    public static final AbilityEffectFunction pickup =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (condition == AbilityActivation.TurnEnd) {
                if (!thisAbility.persistentIsActive() &&
                    self.getItem().compare(Data.get().getItem("none"))) {
                    for (Pokemon pokemon : Battle.orderPokemon(Battle.getAllActivePokemon(self))) {
                        if (pokemon.consumedItemThisTurn() &&
                            !pokemon.getConsumedItem().compare(Data.get().getItem("none")) &&
                            pokemon.getConsumedItem().getOriginalHolder() != self) {
                            MessageHandler.add(thisAbility.getMessages().getName(), "activate", Map.of(
                                "Pokemon", self.getName(true, false),
                                "Item", pokemon.getConsumedItem().getName()
                            ));

                            self.giveItem(pokemon.getConsumedItem());
                            pokemon.setConsumedItem(new Item(Data.get().getItem("none"), pokemon));

                            thisAbility.setPersistentActive(true);
                            break;
                        }
                    }
                }
            }
            if (condition == AbilityActivation.AfterTurnEnd) {
                thisAbility.setPersistentActive(false);
            }
            return null;
        };

    public static final AbilityEffectFunction power_construct =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (self.getCurrentHP() < self.getHP()/2.0) {
                MessageHandler.add(thisAbility.getMessages().getName(), "activate", null);

                MessageHandler.add("pokemon", "change form", Map.of(
                    "Pokemon", self.getName(true, false),
                    "Form", "Complete"
                ));

                self.changeForm("Complete");

                thisAbility.setActive(false);
            }
            return null;
        };

    public static final AbilityEffectFunction prankster =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (move.getCategory() == Category.Status) {
                move.addProperty(TemporaryProperty.PranksterBoosted);
                return 1;
            }
            return 0;
        };

    public static final AbilityEffectFunction block_secondary_effects =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            List<MoveEffect> blockedEffects = new ArrayList<>();
            for (MoveEffect effect : move.getSecondaryEffect()) {
                if (effect.getTarget() == EffectTarget.Target) {
                    blockedEffects.add(effect);
                }
            }
            return blockedEffects.toArray(new MoveEffect[0]);
        };

    public static final AbilityEffectFunction slow_start =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (condition == AbilityActivation.Entry || condition == AbilityActivation.AbilityUpdate) {
                MessageHandler.add(thisAbility.getMessages().getName(), "start", Map.of(
                    "Pokemon", self.getName(true, false)
                ));

                // cause é null para não aparecer Slow Start na mensagem
                self.getStat(StatName.Atk).change(-2, null, self, true, false);
                self.getStat(StatName.Spe).change(-2, null, self, true, false);
            }

            if (condition == AbilityActivation.TurnEnd) {
                if (self.justSwitchedIn()) {
                    return null;
                }

                thisAbility.setCounter(thisAbility.getCounter() + 1);

                if (thisAbility.getCounter() >= 5) {
                    MessageHandler.add(thisAbility.getMessages().getName(), "end", Map.of(
                        "Pokemon", self.getName(true, false)
                    ));

                    // cause é null para não aparecer Slow Start na mensagem
                    self.getStat(StatName.Atk).change(2, null, self, true, false);
                    self.getStat(StatName.Spe).change(2, null, self, true, false);

                    thisAbility.setActive(false);
                }
            }

            if (condition == AbilityActivation.Removed) {
                MessageHandler.add(thisAbility.getMessages().getName(), "remove", Map.of(
                    "Pokemon", self.getName(true, false)
                ));

                // cause é null para não aparecer Slow Start na mensagem
                self.getStat(StatName.Atk).change(2, null, self, true, false);
                self.getStat(StatName.Spe).change(2, null, self, true, false);
            }

            return null;
        };

    public static final AbilityEffectFunction stance_change =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            String form = null;
            if (move.compare(Data.get().getMove("kings_shield"))) {
                form = "Shield";
            } else if (move.getCategory() != Category.Status) {
                form = "Blade";
            }

            if (form != null && !self.getForm().equals(form)) {
                MessageHandler.add(thisAbility.getMessages().getName(), "change form", Map.of(
                    "Pokemon", self.getName(true, false),
                    "Form", form
                ));
                self.changeForm(form);
            }

            return null;
        };

    public static final AbilityEffectFunction sturdy =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (condition == AbilityActivation.DeductHP) {
                if (damage.amount >= self.getHP() &&
                    self.getCurrentHP() == self.getHP()) {
                    thisAbility.setPersistentActive(true);
                    return true;
                }
                return false;
            }

            if (condition == AbilityActivation.PostHitMessage) {
                if (thisAbility.persistentIsActive() &&
                    !Battle.faintCheck(self, null, false)) {
                    MessageHandler.add(thisAbility.getMessages().getName(), "activate", Map.of(
                        "Pokemon", self.getName(true, false)
                    ));
                    thisAbility.setPersistentActive(false);
                }
            }

            return null;
        };

    public static final AbilityEffectFunction synchronize =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (opponent.getNonVolatileStatus().compare(Data.get().getStatusCondition("none")) && (
                    statusCondition.compare(Data.get().getStatusCondition("burn")) ||
                    statusCondition.compare(Data.get().getStatusCondition("paralysis")) ||
                    statusCondition.compare(Data.get().getStatusCondition("poison")) ||
                    statusCondition.compare(Data.get().getStatusCondition("bad_poison")) ||
                    statusCondition.compare(Data.get().getStatusCondition("frostbite"))
                )) {
                StatusCondition synchronizeStatus = new StatusCondition(
                    statusCondition, null, statusCondition.getCounter(), self, null
                );

                synchronizeStatus.apply(opponent, thisAbility, null, true, false);
            }
            return null;
        };

    public static final AbilityEffectFunction tera_shell =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (condition == AbilityActivation.CallUserSuperEffective) {
                if (self.getCurrentHP() == self.getHP()) {
                    return new TypeTemplate[0];
                }
                return type.getSuperEffective(null, true);
            }

            if (condition == AbilityActivation.CallUserNotVeryEffective) {
                if (self.getCurrentHP() == self.getHP()) {
                    List<TypeTemplate> newResistances = new ArrayList<>();

                    for (TypeTemplate type2 : Data.get().getTypeList().values()) {
                        if (!type2.compare(Data.get().getType("typeless"))) {
                            newResistances.add(type2);
                        }
                    }
                    return newResistances.toArray(new TypeTemplate[0]);
                }
                return type.getNotVeryEffective(null, true);
            }

            if (condition == AbilityActivation.BeforeHit) {
                if (move.getCategory() != Category.Status &&
                    self.getCurrentHP() == self.getHP()) {
                    MessageHandler.add(thisAbility.getMessages().getName(), "activate", Map.of(
                        "Pokemon", self.getName(true, false)
                    ));
                }
            }

            return null;
        };

    public static final AbilityEffectFunction tera_shift =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            MessageHandler.add("pokemon", "change form", Map.of(
                "Pokemon", self.getName(true, false),
                "Form", "Terastal"
            ));

            self.changeForm("Terastal");

            return null;
        };

    // inutilizado
    public static final AbilityEffectFunction ultimate_weapon =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            boolean sameTypeAsUser = false;
            Type ultimateType = null;
            for (Type userType : self.getTypes()) {
                if (move.getType(false, false, hit).compare(userType)) {
                    sameTypeAsUser = true;
                    ultimateType = move.getType(false, false, hit);
                    break;
                }
            }

            if (condition == AbilityActivation.ChangeOpponentNotVeryEffective) {
                if (sameTypeAsUser) {
                    for (TypeTemplate resistance : type.getNotVeryEffective(null, true)) {
                        if (ultimateType.compare(resistance)) {
                            List<TypeTemplate> newResistances = new ArrayList<>(Arrays.asList(type.getNotVeryEffective(null, true)));
                            newResistances.remove(resistance);
                            return newResistances.toArray(new TypeTemplate[0]);
                        }
                    }
                }

                return type.getNotVeryEffective(null, true);
            }

            if (condition == AbilityActivation.ChangeOpponentIneffective) {
                if (sameTypeAsUser) {
                    for (TypeTemplate immunity : type.getIneffective(null, true)) {
                        if (ultimateType.compare(immunity)) {
                            List<TypeTemplate> newImmunities = new ArrayList<>(Arrays.asList(type.getIneffective(null, true)));
                            newImmunities.remove(immunity);
                            return newImmunities.toArray(new TypeTemplate[0]);
                        }
                    }
                }

                return type.getIneffective(null, true);
            }

            return null;
        };

    public static final AbilityEffectFunction unburden =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (!thisAbility.persistentIsActive()) {
                if (condition == AbilityActivation.ItemConsumed) {
                    thisAbility.setPersistentActive(true);
                }
                if (condition == AbilityActivation.SpeedCalc) {
                    return 1.0;
                }
            } else {
                if (condition == AbilityActivation.ItemGained) {
                    thisAbility.setPersistentActive(false);
                }
                if (condition == AbilityActivation.SpeedCalc) {
                    return 2.0;
                }
            }
            return null;
        };

    public static final AbilityEffectFunction unseen_fist =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (condition == AbilityActivation.OpponentTryProtect) {
                if (move.makesContact(false)) {
                    return false;
                }
                return true;
            }

            if (condition == AbilityActivation.UserDamageCalc) {
                boolean opponentProtected = false;
                boolean affected = false;

                if (opponent.getVolatileStatus(Data.get().getStatusCondition("protection")) != null) {
                    opponentProtected = true;
                    affected = move.targetsOpponent();
                }

                if (!opponentProtected || !affected) {
                    for (FieldCondition field : Battle.teams.get(opponent.getTeam()).getFieldConditions()) {
                        if (field.compare(Data.get().getFieldCondition("quick_guard"))) {
                            opponentProtected = true;
                            affected = move.targetsOpponent() && move.getPriority() > 0;
                        } else if (field.compare(Data.get().getFieldCondition("wide_guard"))) {
                            opponentProtected = true;
                            affected = move.getCurrentMoveTarget() == MoveTarget.AllOpponents || move.getCurrentMoveTarget() == MoveTarget.AllAdjacent;
                        }

                        if (opponentProtected && affected) {
                            break;
                        }
                    }
                }

                if (opponentProtected && affected) {
                    return 0.5;
                }
                return 1.0;
            }

            return null;
        };

    public static final AbilityEffectFunction zen_mode =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            String[] form = self.getForm().split(" ");

            if (form[1].equals("Standard") &&
                self.getCurrentHP() <= self.getHP()/2.0) {
                MessageHandler.add(thisAbility.getMessages().getName(), "activate", Map.of(
                    "Pokemon", self.getName(true, false)
                ));
                self.changeForm(form[0] + " Zen");
            } else if (form[1].equals("Zen") &&
                       self.getCurrentHP() > self.getHP()/2.0) {
                MessageHandler.add(thisAbility.getMessages().getName(), "end", Map.of(
                    "Pokemon", self.getName(true, false)
                ));
                self.changeForm(form[0] + " Standard");
            }

            return null;
        };

    public static final AbilityEffectFunction zero_to_hero =
        (thisAbility, self, opponent, move, type, damage, hit, statusCondition, fieldCondition, stat, statChangeStages, showMessages, condition) -> {
            if (condition == AbilityActivation.SwitchOut &&
                self.compareWithForm(Data.get().getPokemon("palafin"))) {
                self.changeForm("Hero");
            }

            if (condition == AbilityActivation.Entry &&
                self.compareWithForm(Data.get().getPokemon("palafin_hero"))) {
                MessageHandler.add(thisAbility.getMessages().getName(), "activate", Map.of(
                    "Pokemon", self.getName(true, false)
                ));
                thisAbility.setActive(false);
            }

            return null;
        };
}
