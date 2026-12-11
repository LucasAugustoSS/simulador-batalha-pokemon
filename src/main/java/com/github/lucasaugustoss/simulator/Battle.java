package com.github.lucasaugustoss.simulator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.github.lucasaugustoss.App;
import com.github.lucasaugustoss.data.activationConditions.*;
import com.github.lucasaugustoss.data.classes.FieldCondition;
import com.github.lucasaugustoss.data.classes.Move;
import com.github.lucasaugustoss.data.classes.Pokemon;
import com.github.lucasaugustoss.data.classes.StatusCondition;
import com.github.lucasaugustoss.data.messages.Message;
import com.github.lucasaugustoss.data.messages.MessageHandler;
import com.github.lucasaugustoss.data.objects.Data;
import com.github.lucasaugustoss.data.objects.effects.MoveEffect;
import com.github.lucasaugustoss.data.objects.templates.MoveTemplate;
import com.github.lucasaugustoss.data.objects.templates.PokemonTemplate;
import com.github.lucasaugustoss.data.properties.items.ItemType;
import com.github.lucasaugustoss.data.properties.moves.Category;
import com.github.lucasaugustoss.data.properties.moves.InherentProperty;
import com.github.lucasaugustoss.data.properties.moves.MoveTarget;
import com.github.lucasaugustoss.data.properties.moves.MoveType;
import com.github.lucasaugustoss.data.properties.moves.TemporaryProperty;
import com.github.lucasaugustoss.data.properties.other.BattleFormat;
import com.github.lucasaugustoss.data.properties.other.MessageType;
import com.github.lucasaugustoss.data.properties.stats.StatName;
import com.github.lucasaugustoss.simulator.actions.Action;
import com.github.lucasaugustoss.simulator.actions.ActionTarget;
import com.github.lucasaugustoss.simulator.actions.ActionTargetList;
import com.github.lucasaugustoss.simulator.actions.PriorityBracket;
import com.github.lucasaugustoss.simulator.teams.Team;

public class Battle {
    public static boolean battleStartedTrue = false;
    private static boolean battleOver = false;
    public static int losingTeam = -1;

    public static BattleFormat format;

    public static List<Team> teams;

    public static List<FieldCondition> generalField;

    public static List<PriorityBracket> actionOrder;
    public static PriorityBracket currentPriorityBracket;
    public static Action currentAction;
    public static Move lastUsedMove;
    public static List<Pokemon> faintedThisTurn;

    private static FieldCondition weather = Data.get().getFieldCondition("clear").cause(null, null, -1, null);
    private static FieldCondition terrain = Data.get().getFieldCondition("no_terrain").cause(null, null, -1, null);

    public static List<Pokemon> getActivePokemon(int team) {
        List<Pokemon> active = new ArrayList<>(Arrays.asList(teams.get(team).getActivePokemon()));
        active.removeIf(p -> p == null || faintCheck(p, null, false));
        return active;
    }

    public static List<Pokemon> getOpposingPokemon(int team) {
        List<Pokemon> active = new ArrayList<>(Arrays.asList(teams.get(1 - team).getActivePokemon()));
        active.removeIf(p -> p == null || faintCheck(p, null, false));
        return active;
    }

    public static List<Pokemon> getAllActivePokemon(Pokemon excluded) {
        List<Pokemon> active = new ArrayList<>();
        active.addAll(Arrays.asList(teams.get(0).getActivePokemon()));
        active.addAll(Arrays.asList(teams.get(1).getActivePokemon()));
        active.remove(excluded);
        active.removeIf(p -> p == null || faintCheck(p, null, false));
        return active;
    }

    public static List<Pokemon> orderActivePokemonList() {
        return orderPokemon(getAllActivePokemon(null));
    }

    public static int getSlot(Pokemon pokemon) {
        return Arrays.asList(teams.get(pokemon.getTeam()).getActivePokemon()).indexOf(pokemon);
    }

    public static int getAllySlot(Pokemon pokemon) {
        return 1 - Arrays.asList(teams.get(pokemon.getTeam()).getActivePokemon()).indexOf(pokemon);
    }

    public static Integer[] getPosition(Pokemon pokemon) {
        return new Integer[] {pokemon.getTeam(), getSlot(pokemon)};
    }

    public static FieldCondition getWeather(Move move) {
        if (move != null &&
            move.getUser().getAbility().shouldActivate(AbilityActivation.CallWeatherSelf)) {
            return (FieldCondition) move.getUser().getAbility().activate(move.getUser(), null, null, null, null, 0, null, null, null, 0, true, AbilityActivation.CallWeatherSelf);
        }

        for (Pokemon pokemon : getAllActivePokemon(null)) {
            if (pokemon.getAbility().shouldActivate(AbilityActivation.CallWeather)) {
                return (FieldCondition) pokemon.getAbility().activate(pokemon, null, null, null, null, 0, null, null, null, 0, true, AbilityActivation.CallWeather);
            }
        }

        return weather;
    }

    public static FieldCondition getTrueWeather() {
        return weather;
    }

    public static FieldCondition getTerrain() {
        return terrain;
    }

    public static void setWeather(FieldCondition newWeather) {
        weather = newWeather;

        if (battleStartedTrue) {
            for (Pokemon activePokemon : orderActivePokemonList()) {
                if (activePokemon.getAbility().shouldActivate(AbilityActivation.WeatherChange)) {
                    activePokemon.getAbility().activate(activePokemon, null, null, null, null, 0, null, null, null, 0, true, AbilityActivation.WeatherChange);
                }
            }
        }
    }

    public static void setTerrain(FieldCondition newTerrain) {
        terrain = newTerrain;

        if (battleStartedTrue) {
            for (Pokemon activePokemon : orderActivePokemonList()) {
                if (activePokemon.getAbility().shouldActivate(AbilityActivation.TerrainChange)) {
                    activePokemon.getAbility().activate(activePokemon, null, null, null, null, 0, null, null, null, 0, true, AbilityActivation.TerrainChange);
                }
            }
        }
    }

    public static void removeGeneralFieldCondition(FieldCondition fieldCondition) {
        if (generalField.contains(fieldCondition)) {
            generalField.set(
                generalField.indexOf(fieldCondition),
                new FieldCondition(Data.get().getFieldCondition("placeholder"), 0, 0, null, null, -1)
            );
        }
    }

    public static void cleanGeneralFieldConditions() {
        generalField.removeIf(c -> c.compare(Data.get().getFieldCondition("placeholder")));
    }

    public static void start(List<Pokemon> team0, List<Pokemon> team1, BattleFormat chosenFormat) {
        format = chosenFormat;

        teams = new ArrayList<>();
        teams.add(new Team(0, team0, format));
        teams.add(new Team(1, team1, format));

        generalField = new ArrayList<>();
        faintedThisTurn = new ArrayList<>();

        for (Team team : teams) {
            for (Pokemon pokemon : team.getTeam()) {
                if (pokemon != null) {
                    pokemon.getAbility().setActive(true);
                }
            }
        }

        makeCoolPokeball();

        System.out.println("\n\nYou are challenged by Pokémon Trainer Player 2!");

        for (Team team : teams) {
            for (Pokemon pokemon : team.getActivePokemon()) {
                if (pokemon != null) pokemon.addTurnOnField();
            }
        }

        for (Pokemon pokemon : orderActivePokemonList()) {
            MessageHandler.newGroup();
            entryEffects(pokemon, getOpposingPokemon(pokemon.getTeam()));
            MessageHandler.endGroup();
            MessageHandler.printStack();
        }

        weather.setActivatedThisTurn(false);
        terrain.setActivatedThisTurn(false);
        for (FieldCondition condition : generalField) {
            condition.setActivatedThisTurn(false);
        }
        for (Team team : teams) {
            for (FieldCondition condition : team.getFieldConditions()) {
                condition.setActivatedThisTurn(false);
            }
        }

        battleStartedTrue = true;

        do {
            List<Action> moves = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                System.out.println("\n---------------- Player " + (i + 1) + " ----------------");
                for (Pokemon pokemon : getActivePokemon(i)) {
                    moves.add(turn(pokemon, getOpposingPokemon(i)));
                    if (pokemon.getBattleAction() == 3) {
                        battleOver = true;
                        losingTeam = i;
                        break;
                    }
                }
                if (battleOver) break;
            }
            if (battleOver) break;

            orderActions(moves);

            for (int i = 0; i < actionOrder.size(); i++) {
                PriorityBracket priorityBracket = actionOrder.get(i);
                currentPriorityBracket = priorityBracket;
                for (int j = 0; j < priorityBracket.actions.size(); j++) {
                    Action action = priorityBracket.actions.get(j);
                    currentAction = action;
                    action.user.setCurrentAction(action);

                    // teste de ordem
                    if (App.debug) {
                        System.out.println();
                        for (PriorityBracket priorityBracket2 : actionOrder) {
                            for (Action action2 : priorityBracket2.actions) {
                                if (action2 == action) {
                                    System.out.print("-> ");
                                }
                                System.out.print(action2.move.getTrueName());
                                System.out.print(" | " + action2.user.getTrueNameAndForm(false, false) + " " + action2.user.getTeam() + " " + getSlot(action2.user));
                                if (action2.targets != null) {
                                    for (ActionTarget actionTarget : action2.targets.getTargets()) {
                                        if (actionTarget.convertTarget() != null)
                                            System.out.print(" | " + actionTarget.convertTarget().getTrueNameAndForm(false, false) + " " + actionTarget.convertTarget().getTeam() + " " + getSlot(actionTarget.convertTarget()));
                                    }
                                }
                                System.out.println(" | Priority " + action2.priorityBracket + ", Speed " + action2.actionSpeed);
                            }
                        }
                    }

                    if (!faintCheck(action.user, null, false) || (
                            action.move.compare(Data.get().getMove("_switch_")) &&
                            action.user.hasVolatileStatus(Data.get().getStatusCondition("readying_switch"))
                        )) {
                        MessageHandler.newGroup();
                        MessageHandler.currentType = MessageType.M_START;
                        if (action.user.getBattleAction() == 1 ||
                            action.user.getBattleAction() == 4 ||
                            action.user.getBattleAction() == 5 ||
                            action.user.getBattleAction() == 6) {
                            useMove(
                                action.move, action.user, action.targets,
                                action.move.getTemporaryProperties().contains(TemporaryProperty.Readying),
                                action.move.getTemporaryProperties().contains(TemporaryProperty.Called)
                            );
                        } else {
                            switchOut(action.user, action.switchIndex, action.move);
                        }
                        MessageHandler.endGroup();
                    }
                    action.executed = true;
                    action.user.setCurrentAction(null);
                    reorderActions();

                    if (battleOver) break;
                }
                if (battleOver) break;
            }

            if (!battleOver) {
                MessageHandler.newGroup();
                MessageHandler.currentType = MessageType.EOT_EFFECT;
                endOfTurnEffects(orderActivePokemonList());
                MessageHandler.endGroup();
            }

            MessageHandler.printStack();

            if (!battleOver) {
                faintReplacement();
            }

            for (Pokemon pokemon : getAllActivePokemon(null)) {
                if (!faintCheck(pokemon, null, false)) {
                    pokemon.addTurnOnField();
                }
                pokemon.setDamagedThisTurn(false, null);
                pokemon.setItemConsumedThisTurn(false);
                pokemon.setCurrentMoveFailed(false);
                pokemon.setJustSwitchedIn(false);
                if (pokemon.getItem().getHolder() != pokemon.getItem().getOriginalHolder()) {
                    pokemon.getItem().setOriginalHolder(pokemon.getItem().getHolder());
                }
            }

            for (Team team : teams) {
                if (team.pokemonFaintedLastTurn()) {
                    team.setPokemonFaintedLastTurn(false);
                }

                if (team.pokemonFaintedThisTurn()) {
                    team.setPokemonFaintedLastTurn(true);
                    team.setPokemonFaintedThisTurn(false);
                }
            }

            weather.setActivatedThisTurn(false);
            terrain.setActivatedThisTurn(false);
            for (FieldCondition condition : generalField) {
                condition.setActivatedThisTurn(false);
            }
            for (Team team : teams) {
                for (FieldCondition condition : team.getFieldConditions()) {
                    condition.setActivatedThisTurn(false);
                }
            }

            faintedThisTurn.clear();
        } while (!battleOver);

        if (losingTeam == 1) {
            System.out.println("\n- You won -");
        } else {
            System.out.println("\n- You lost -");
        }
    }

    private static void makeCoolPokeball() {
        String[] coolPokeball = {
            "            ░░░░░░░░░░░░░░░░░░░░░            ",
            "      ░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░      ",
            "   ░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░   ",
            "   ░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░   ",
            "░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░",
            "░░░░░░░░░░░░░░░░░░         ░░░░░░░░░░░░░░░░░░",
            "░░░░░░░░░░░░░░░   █████████   ░░░░░░░░░░░░░░░",
            "                  █████████                  ",
            "▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓   █████████   ▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓",
            "▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓         ▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓",
            "▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓",
            "   ▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓   ",
            "   ▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓   ",
            "      ▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓      ",
            "            ▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓            ",
        };

        for (String line : coolPokeball) {
            System.out.println(line);
            try {
                Thread.sleep(200);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }

    private static Action turn(Pokemon userPokemon, List<Pokemon> opposingTeam) {
        if (userPokemon.getReadiedMove() == null) {
            System.out.println("\n------------------------------------------");
            for (Pokemon opposingPokemon : opposingTeam.reversed()) {
                if (opposingPokemon == null) {
                    continue;
                }

                System.out.println(opposingPokemon.getNameAndForm(false, false) + "\tLv " + opposingPokemon.getLevel());
                System.out.println(healthBar(opposingPokemon) + " " + opposingPokemon.getCurrentHP() + "/" + opposingPokemon.getHP());
                System.out.println("Status: " + opposingPokemon.getNonVolatileStatus().getName());
                System.out.println();
            }
            System.out.println("Weather: " + weather.getName());
            System.out.println("Terrain: " + terrain.getName());
            for (Pokemon pokemon : getActivePokemon(userPokemon.getTeam())) {
                System.out.println();
                System.out.println("Status: " + pokemon.getNonVolatileStatus().getName());
                System.out.println(healthBar(pokemon) + " " + pokemon.getCurrentHP() + "/" + pokemon.getHP());
                System.out.println(pokemon.getNameAndForm(false, false) + "\tLv " + pokemon.getLevel());
            }
            System.out.println("------------------------------------------");

            String extraOption = "";
            if (userPokemon.getItem().getType() == ItemType.MegaStone && userPokemon.getItem().heldByValidForm(true) ||
                userPokemon.compare(Data.get().getPokemon("rayquaza"), true) && userPokemon.getMove(Data.get().getMove("dragon_ascent")) != null && userPokemon.getItem().getType() != ItemType.ZCrystal) {
                extraOption = "Mega Evolve";
            }
            if (userPokemon.getItem().getType() == ItemType.ZCrystal && userPokemon.getItem().heldByValidForm(false)) {
                if (userPokemon.getItem().compare(Data.get().getItem("ultranecrozium_z")) &&
                    (userPokemon.compareWithForm(Data.get().getPokemon("necrozma_dusk_mane")) || userPokemon.compareWithForm(Data.get().getPokemon("necrozma_dawn_wings")))) {
                    if (userPokemon.getItem().heldByValidForm(true)) {
                        extraOption = "Ultra Burst";
                    }
                } else {
                    extraOption = "Z-Move";
                }
            }
            if (userPokemon.getItem().compare(Data.get().getItem("stellar_orb")) && userPokemon.getItem().heldByValidUser(true)) {
                extraOption = "Terastallize";
            }

            int option;

            do {
                System.out.println("\nWhat will " + userPokemon.getTrueName(false, false) + " do?");
                System.out.println("1. Fight");
                System.out.println("2. Pokémon");
                System.out.println("3. Run");

                option = App.readOption("\n> ");

                switch (option) {
                    case 1:
                        boolean movesUnusable = true;

                        boolean usableMoves[] = {true, true, true, true};

                        for (int i = 0; i < 4; i++) {
                            Move move = userPokemon.getMoves()[i];
                            if (move != null) {
                                boolean noPP = false;
                                boolean abilityBlocked = false;
                                boolean itemBlocked = false;
                                boolean fieldBlocked = false;
                                boolean statusBlocked = false;

                                // sem PP
                                if (move.getCurrentPP() <= 0) {
                                    noPP = true;
                                }

                                // bloqueado por habilidade
                                if (userPokemon.getAbility().shouldActivate(AbilityActivation.TrySelectMove)) {
                                    abilityBlocked = !((boolean) userPokemon.getAbility().activate(userPokemon, null, move, null, null, 0, null, null, null, 0, false, AbilityActivation.TrySelectMove));
                                }

                                // bloqueado por item
                                if (userPokemon.getItem().shouldActivate(ItemActivation.TrySelectMove)) {
                                    itemBlocked = !((boolean) userPokemon.getItem().activate(userPokemon, userPokemon, null, move, null, 0, false, ItemActivation.TrySelectMove));
                                }

                                // bloqueado por efeito de campo
                                for (FieldCondition condition : generalField) {
                                    if (condition.shouldActivate(FieldActivation.TrySelectMove)) {
                                        fieldBlocked = !((boolean) condition.activate(userPokemon, null, move, null, 0, null, null, 0, false, false, FieldActivation.TrySelectMove));
                                        if (fieldBlocked) break;
                                    }
                                }

                                // bloqueado por condição de status
                                for (StatusCondition condition : userPokemon.getVolatileStatusList()) {
                                    if (Arrays.asList(condition.getActivation()).contains(StatusActivation.TrySelectMove)) {
                                        statusBlocked = !((boolean) condition.activate(userPokemon, null, move, null, 0, false, StatusActivation.TrySelectMove));
                                        if (statusBlocked) break;
                                    }
                                }
                                if (!statusBlocked) {
                                    for (Pokemon opposingPokemon : opposingTeam) {
                                        for (StatusCondition condition : opposingPokemon.getVolatileStatusList()) {
                                            if (Arrays.asList(condition.getActivation()).contains(StatusActivation.OpponentTrySelectMove)) {
                                                statusBlocked = !((boolean) condition.activate(opposingPokemon, userPokemon, move, null, 0, false, StatusActivation.OpponentTrySelectMove));
                                                if (statusBlocked) break;
                                            }
                                        }
                                    }
                                }


                                if (noPP || abilityBlocked || itemBlocked || fieldBlocked || statusBlocked) {
                                    usableMoves[i] = false;
                                }
                            } else {
                                usableMoves[i] = false;
                            }
                        }

                        for (boolean moveIsUsable : usableMoves) {
                            if (moveIsUsable) {
                                movesUnusable = false;
                                break;
                            }
                        }



                        if (!movesUnusable) {
                            boolean willMegaEvolve = false;
                            boolean willUseZMove = false;
                            boolean willUltraBurst = false;
                            boolean willTerastallize = false;

                            System.out.println("\n");
                            int count = 0;

                            for (Move move : userPokemon.getMoves()) {
                                if (move != null) {
                                    Move trueMove = move.getMoveOrigin() == null ? move : move.getMoveOrigin();

                                    count++;
                                    System.out.println(count + ". " + move.getTrueName());
                                    System.out.println("Type: " + move.getTrueType().getName() + "\t" +
                                                       "PP: " + trueMove.getCurrentPP() + "/" + trueMove.getPP());
                                }
                            }

                            Team userTeam = teams.get(userPokemon.getTeam());

                            boolean canMegaEvolve = extraOption.equals("Mega Evolve") &&
                                                    !userTeam.megaEvolutionUsed() &&
                                                    !userTeam.megaEvolutionReadied();
                            boolean canUseZMove = extraOption.equals("Z-Move") &&
                                                  !userTeam.zMoveUsed() &&
                                                  !userTeam.zMoveReadied();
                            boolean canUltraBurst = extraOption.equals("Ultra Burst") &&
                                                    !userTeam.ultraBurstUsed() &&
                                                    !userTeam.ultraBurstReadied();
                            boolean canTerastallize = extraOption.equals("Terastallize") &&
                                                      !userTeam.terastallizationUsed() &&
                                                      !userTeam.terastallizationReadied();

                            if (canMegaEvolve || canUseZMove || canUltraBurst || canTerastallize) {
                                count++;
                                System.out.println("\n" + count + ". " + extraOption);
                            }

                            do {
                                System.out.println("\n(0 to cancel)");
                                option = App.readOption("> ");

                                if (option < 0 || option > count) {
                                    System.out.println("\n!- There is no move with this index -!\n");
                                } else if (option != 0 &&
                                            (option < count ||
                                                (!canMegaEvolve || willMegaEvolve) &&
                                                (!canUseZMove || willUseZMove) &&
                                                (!canUltraBurst || willUltraBurst) &&
                                                (!canTerastallize || willTerastallize)
                                            )) {
                                    if (userPokemon.getMoves()[option-1].getCurrentPP() == 0) {
                                        System.out.println("\n!- There is no PP left for this move -!\n");
                                    } else {
                                        boolean canUse = true;

                                        if (!willUseZMove) {
                                            if (userPokemon.getAbility().shouldActivate(AbilityActivation.TrySelectMove)) {
                                                canUse = (boolean) userPokemon.getAbility().activate(userPokemon, null, userPokemon.getMoves()[option-1], null, null, 0, null, null, null, 0, true, AbilityActivation.TrySelectMove);
                                            }

                                            if (canUse) {
                                                if (userPokemon.getItem().shouldActivate(ItemActivation.TrySelectMove)) {
                                                    canUse = (boolean) userPokemon.getItem().activate(userPokemon, userPokemon, null, userPokemon.getMoves()[option-1], null, 0, true, ItemActivation.TrySelectMove);
                                                }
                                            }

                                            if (canUse) {
                                                for (FieldCondition condition : generalField) {
                                                    if (condition.shouldActivate(FieldActivation.TrySelectMove)) {
                                                        canUse = (boolean) condition.activate(userPokemon, null, userPokemon.getMoves()[option-1], null, 0, null, null, 0, false, true, FieldActivation.TrySelectMove);
                                                        if (!canUse) break;
                                                    }
                                                }
                                            }

                                            if (canUse) {
                                                for (StatusCondition condition : userPokemon.getVolatileStatusList()) {
                                                    if (Arrays.asList(condition.getActivation()).contains(StatusActivation.TrySelectMove)) {
                                                        canUse = (boolean) condition.activate(userPokemon, null, userPokemon.getMoves()[option-1], null, 0, true, StatusActivation.TrySelectMove);
                                                        if (!canUse) break;
                                                    }
                                                }
                                            }

                                            if (canUse) {
                                                for (Pokemon opposingPokemon : opposingTeam) {
                                                    for (StatusCondition condition : opposingPokemon.getVolatileStatusList()) {
                                                        if (Arrays.asList(condition.getActivation()).contains(StatusActivation.OpponentTrySelectMove)) {
                                                            canUse = (boolean) condition.activate(opposingPokemon, userPokemon, userPokemon.getMoves()[option-1], null, 0, true, StatusActivation.OpponentTrySelectMove);
                                                            if (!canUse) break;
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        if (canUse) {
                                            Move moveToUse = userPokemon.getMoves()[option-1];
                                            if (willUseZMove) {
                                                MoveTemplate zMove = userPokemon.getItem().getZMove();
                                                MoveTemplate zMoveOrigin = userPokemon.getItem().getZMoveOrigin();

                                                if (zMoveOrigin == null && moveToUse.getTrueType().compare(zMove.getType())) {
                                                    if (moveToUse.getCategory() != Category.Status) {
                                                        moveToUse = new Move(zMove, moveToUse, userPokemon);
                                                    } else {
                                                        moveToUse.setZPowered(true);
                                                    }
                                                } else if (zMoveOrigin != null && moveToUse.compare(zMoveOrigin)) {
                                                    moveToUse = new Move(zMove, moveToUse, userPokemon);
                                                } else {
                                                    System.out.println("!- " + moveToUse.getTrueName() + " can't be turned into a Z-Move with this Z-Crystal -!");
                                                    continue;
                                                }
                                            }

                                            moveToUse.setCurrentMoveTarget(moveToUse.getMoveTarget(true));
                                            ActionTargetList targets = targetSelection(moveToUse, userPokemon, true, true, false);

                                            if (targets != null && !targets.getTargets().isEmpty()) {
                                                if (willMegaEvolve) {
                                                    userPokemon.setBattleAction(4);
                                                } else if (willUltraBurst) {
                                                    userPokemon.setBattleAction(5);
                                                } else if (willTerastallize) {
                                                    userPokemon.setBattleAction(6);
                                                } else {
                                                    userPokemon.setBattleAction(1);
                                                }
                                                System.out.println("\n------------------------------------------");
                                                return new Action(moveToUse, userPokemon, targets);
                                            } else {
                                                option = 0;
                                            }
                                        }
                                    }
                                } else if (option != 0) {
                                    if (extraOption.equals("Mega Evolve")) {
                                        willMegaEvolve = true;
                                        userTeam.setMegaEvolutionReadied(true);
                                        System.out.println("\n- " + userPokemon.getName(false, false) + " will Mega Evolve this turn -");
                                    } else if (extraOption.equals("Z-Move")) {
                                        willUseZMove = true;
                                        userTeam.setZMoveReadied(true);
                                        count = 0;

                                        System.out.println();
                                        for (Move move : userPokemon.getMoves()) {
                                            MoveTemplate zMove = userPokemon.getItem().getZMove();
                                            MoveTemplate zMoveOrigin = userPokemon.getItem().getZMoveOrigin();

                                            if (move != null) {
                                                boolean isTurned = false;
                                                count++;

                                                System.out.print(count + ". ");
                                                if (zMoveOrigin == null) {
                                                    if (move.getTrueType().compare(zMove.getType())) {
                                                        if (move.getCategory() != Category.Status) {
                                                            System.out.println(zMove.getName());
                                                        } else {
                                                            System.out.println("Z-" + move.getTrueName());
                                                        }
                                                        isTurned = true;
                                                    } else {
                                                        System.out.println("-");
                                                    }
                                                } else {
                                                    if (move.compare(zMoveOrigin)) {
                                                        System.out.println(zMove.getName());
                                                        isTurned = true;
                                                    } else {
                                                        System.out.println("-");
                                                    }
                                                }
                                                if (isTurned) {
                                                    System.out.println("Type: " + zMove.getType().getName() + "\t" +
                                                                       "PP: " + move.getCurrentPP() + "/" + move.getPP());
                                                } else {
                                                    System.out.println("Type: -\tPP: -");
                                                }
                                            }
                                        }
                                    } else if (extraOption.equals("Ultra Burst")) {
                                        willUltraBurst = true;
                                        userTeam.setUltraBurstReadied(true);
                                        System.out.println("\n- " + userPokemon.getName(false, false) + " will undergo Ultra Burst this turn -");
                                    } else if (extraOption.equals("Terastallize")) {
                                        willTerastallize = true;
                                        userTeam.setTerastallizationReadied(true);
                                        System.out.println("\n- " + userPokemon.getName(false, false) + " will Terastallize this turn -");
                                    }
                                }

                                if (option == 0) {
                                    willMegaEvolve = false;
                                    willUseZMove = false;
                                    willUltraBurst = false;
                                    willTerastallize = false;

                                    userTeam.setMegaEvolutionReadied(false);
                                    userTeam.setZMoveReadied(false);
                                    userTeam.setUltraBurstReadied(false);
                                    userTeam.setTerastallizationReadied(false);
                                }
                            } while (option != 0);
                        } else {
                            Move struggle = new Move(Data.get().getMove("struggle"), userPokemon);
                            struggle.setCurrentMoveTarget(struggle.getMoveTarget(true));
                            ActionTargetList targets = targetSelection(struggle, userPokemon, true, false, true);
                            userPokemon.setBattleAction(1);
                            System.out.println("\n------------------------------------------");
                            return new Action(struggle, userPokemon, targets);
                        }

                        break;

                    case 2:
                        boolean trapped = false;
                        boolean cantTrap = userPokemon.hasType(Data.get().getType("ghost"));
                        if (!cantTrap &&
                            userPokemon.getAbility().shouldActivate(AbilityActivation.BlockSwitch) &&
                            !((boolean) userPokemon.getAbility().activate(userPokemon, null, null, null, null, 0, null, null, null, 0, true, AbilityActivation.BlockSwitch))) {
                            cantTrap = true;
                        }

                        if (!cantTrap) {
                            for (Pokemon opposingPokemon : opposingTeam) {
                                if (opposingPokemon.getAbility().shouldActivate(AbilityActivation.OpponentTrySwitch) &&
                                    (boolean) opposingPokemon.getAbility().activate(opposingPokemon, userPokemon, null, null, null, 0, null, null, null, 0, true, AbilityActivation.OpponentTrySwitch)) {
                                    trapped = true;
                                    break;
                                }
                            }

                            for (StatusCondition condition : userPokemon.getVolatileStatusList()) {
                                if (Arrays.asList(condition.getActivation()).contains(StatusActivation.TrySwitch) &&
                                    (boolean) condition.activate(userPokemon, null, condition.getCausingMove(), null, 0, true, StatusActivation.TrySwitch)) {
                                    trapped = true;
                                    break;
                                }
                            }
                        }

                        if (trapped) {
                            break;
                        } else {
                            System.out.println("\n");
                            int index = pokemonToSwitchIn(teams.get(userPokemon.getTeam()), false);
                            if (index == -1) break;

                            Move switchMove = new Move(Data.get().getMove("_switch_"), userPokemon);
                            userPokemon.setBattleAction(2);
                            System.out.println("\n------------------------------------------");
                            return new Action(switchMove, userPokemon, index);
                        }

                    case 3:
                        userPokemon.setBattleAction(3);
                        System.out.println("\n------------------------------------------");
                        return null;

                    default:
                        System.out.println("\n!- Invalid option -!\n");
                        break;
                }
            } while (true);
        } else {
            System.out.println("\n------------------------------------------\n");
            System.out.println(userPokemon.getTrueName(false, false) + " already has a move readied");
            System.out.println("\n------------------------------------------");
            userPokemon.setBattleAction(1);
            return new Action(userPokemon.getReadiedMove(), userPokemon, userPokemon.getReadiedMoveTarget());
        }
    }

    private static String healthBar(Pokemon pokemon) {
        String healthBar = "[";

        double hpPercentage = (double) pokemon.getCurrentHP()/pokemon.getHP();

        int slices = (int) Math.ceil(hpPercentage*20);
        int emptySlices = 20-slices;

        for (int i = 0; i < slices; i++) {
            healthBar += "#";
        }

        for (int i = 0; i < emptySlices; i++) {
            healthBar += " ";
        }

        healthBar += "]";

        return healthBar;
    }

    public static ActionTargetList targetSelection(
        Move move, Pokemon user,
        boolean trueTarget, boolean storeSelection, boolean random
    ) {
        ActionTargetList singleTargetList = null;
        return targetSelection(move, user, singleTargetList, trueTarget, storeSelection, random);
    }

    public static ActionTargetList targetSelection(
        Move move, Pokemon user, ActionTarget singleTarget,
        boolean trueTarget, boolean storeSelection, boolean random
    ) {
        ActionTargetList singleTargetList = singleTarget != null && singleTarget.convertTarget() != user ?
            new ActionTargetList(singleTarget) : null;
        return targetSelection(move, user, singleTargetList, trueTarget, storeSelection, random);
    }

    public static ActionTargetList targetSelection(
        Move move, Pokemon user, ActionTargetList singleTarget,
        boolean trueTarget, boolean storeSelection, boolean random
    ) {
        ActionTargetList targets = new ActionTargetList();
        switch (move.getMoveTarget(trueTarget)) {
            case Normal:
                if (format == BattleFormat.Singles) {
                    targets.addTarget(new ActionTarget(1 - user.getTeam(), 0));
                } else if (singleTarget != null && !singleTarget.getTargets().isEmpty()) {
                    targets = singleTarget;
                } else if (random) {
                    targets.addTarget(new ActionTarget(
                        1 - user.getTeam(),
                        (int) (Math.random() * getActivePokemon(1 - user.getTeam()).size())
                    ));
                } else {
                    List<Pokemon> possibleTargets = new ArrayList<>();
                    possibleTargets.addAll(getOpposingPokemon(user.getTeam()));
                    if (getActivePokemon(user.getTeam()).size() > 1)
                        possibleTargets.add(getActivePokemon(user.getTeam()).get(getAllySlot(user)));

                    int count = 0;

                    System.out.println("\nTarget:\n");
                    for (Pokemon target : possibleTargets) {
                        count++;
                        System.out.println(
                            count + ". " + target.getNameAndForm(false, false) +
                            (target.getTeam() == user.getTeam() ? " (Ally)" : "")
                        );
                    }

                    int slot;
                    do {
                        System.out.println("\n(0 to cancel)");
                        slot = App.readOption("> ");

                        if (slot > 0 && slot <= possibleTargets.size()) {
                            ActionTarget newTarget = new ActionTarget(possibleTargets.get(slot-1));
                            targets.addTarget(newTarget);
                        } else if (slot != 0) {
                            System.out.println("\n!- There is no target with this index -!");
                        }
                    } while (slot < 0 && slot > possibleTargets.size());
                }
                break;

            case AllOpponents:
                for (Pokemon pokemon : orderPokemon(getOpposingPokemon(user.getTeam()))) {
                    targets.addTarget(new ActionTarget(pokemon));
                }
                break;

            case AllAdjacent:
                for (Pokemon pokemon : orderPokemon(getAllActivePokemon(user))) {
                    targets.addTarget(new ActionTarget(pokemon));
                }
                break;

            case User:
                targets.addTarget(new ActionTarget(user));
                break;

            case Ally:
                targets.addTarget(new ActionTarget(user.getTeam(), getAllySlot(user)));
                break;

            case UserAndAlly:
                for (Pokemon pokemon : orderPokemon(getActivePokemon(user.getTeam()))) {
                    targets.addTarget(new ActionTarget(pokemon));
                }
                break;

            case All:
                for (Pokemon pokemon : orderActivePokemonList()) {
                    targets.addTarget(new ActionTarget(pokemon));
                }
                break;

            case RandomOpponent:
                targets.addTarget(new ActionTarget(
                    1 - user.getTeam(),
                    (int) (Math.random() * getActivePokemon(1 - user.getTeam()).size())
                ));
                break;

            case UserField:
                targets.addTarget(new ActionTarget(user.getTeam(), -1));
                break;

            case OpponentField:
                targets.addTarget(new ActionTarget(1 - user.getTeam(), -1));
                break;

            case AllFields:
                targets.addTarget(new ActionTarget(-1, -1));
                break;

            default:
                break;
        }

        if (storeSelection) move.setSelectedTargets(targets);
        return targets;
    }

    public static void useMove(Move move, Pokemon user, ActionTargetList targets, boolean readyingAtStart, boolean called) {
        if (move == null) return;

        move.setTargets(targets);

        if (move.compare(Data.get().getMove("_switch_"))) {
            if (!user.hasVolatileStatus(Data.get().getStatusCondition("readying_switch"))) {
                switchOut(user, -1, move);
            } else {
                int index;
                if (move.getTemporaryProperties().contains(TemporaryProperty._Forced_)) {
                    index = teams.get(user.getTeam()).nextIndex(getSlot(user));
                } else {
                    MessageHandler.endGroup();
                    MessageHandler.printStack();
                    System.out.println("\n------------------------------------------\n");
                    index = pokemonToSwitchIn(teams.get(user.getTeam()), true);
                    System.out.println("\n------------------------------------------\n");
                    MessageHandler.newGroup();
                    MessageHandler.currentType = MessageType.M_SUCCESS;
                }
                switchOut(user, index, move);
            }
        } else if (move.compare(Data.get().getMove("_mega_evolve_"))) {
            for (PokemonTemplate form : user.getForms()) {
                if (!user.compare(Data.get().getPokemon("rayquaza"), true) && form.compareWithForm(user.getItem().getTransformsInto()) ||
                    user.compare(Data.get().getPokemon("rayquaza"), true) && form.compareWithForm(Data.get().getPokemon("rayquaza_mega"))) {
                    String key = "mega" + (
                        user.compare(Data.get().getPokemon("rayquaza"), true) ?
                            " rayquaza" : ""
                    );
                    MessageHandler.add("gimmick", key, Map.of(
                        "Pokemon", user.getName(true, false),
                        "Item", user.getItem().getName(),
                        "Player", "Player " + (user.getTeam() + 1)
                    ));

                    MessageHandler.currentType = MessageType.M_SUCCESS;
                    MessageHandler.add("gimmick", "mega success", Map.of(
                        "Pokemon", user.getName(true, false),
                        "Mega Form", user.getSpecies() + form.getForm().replace("Mega", "")
                    ));

                    user.changeForm(form.getForm());
                    teams.get(user.getTeam()).setMegaEvolutionUsed(true);
                    break;
                }
            }
        } else if (move.compare(Data.get().getMove("_ultra_burst_"))) {
            for (PokemonTemplate form : user.getForms()) {
                if (form.compareWithForm(Data.get().getPokemon("necrozma_ultra"))) {
                    MessageHandler.add("gimmick", "ultra burst", Map.of(
                        "Pokemon", user.getName(true, false)
                    ));

                    MessageHandler.currentType = MessageType.M_SUCCESS;
                    MessageHandler.add("gimmick", "ultra burst success", Map.of(
                        "Pokemon", user.getName(true, false)
                    ));

                    user.changeForm(form.getForm());
                    teams.get(user.getTeam()).setUltraBurstUsed(true);
                    break;
                }
            }
        } else if (move.compare(Data.get().getMove("_terastallize_"))) {
            for (PokemonTemplate form : user.getForms()) {
                if (form.compareWithForm(Data.get().getPokemon("terapagos_stellar"))) {
                    MessageHandler.add("gimmick", "tera", Map.of(
                        "Pokemon", user.getName(true, false),
                        "Item", user.getItem().getName()
                    ));

                    MessageHandler.currentType = MessageType.M_SUCCESS;
                    MessageHandler.add("gimmick", "tera success", Map.of(
                        "Pokemon", user.getName(true, false),
                        "Type", "Stellar"
                    ));

                    user.changeForm(form.getForm());
                    teams.get(user.getTeam()).setTerastallizationUsed(true);
                    break;
                }
            }
        } else if (readyingAtStart) {
            MessageHandler.currentType = MessageType.M_SUCCESS;
            if (move.primaryShouldActivate(MoveEffectActivation.TurnStart)) {
                move.activatePrimary(user, null, null, null, 0, null, true, MoveEffectActivation.TurnStart);
            }
        } else {
            if (!move.getTemporaryProperties().contains(TemporaryProperty.FutureHit)) {
                for (StatusCondition condition : user.getVolatileStatusList()) {
                    if (Arrays.asList(condition.getActivation()).contains(StatusActivation.ChangeMove)) {
                        Move newMove = (Move) condition.activate(user, null, move, null, 0, true, StatusActivation.ChangeMove);
                        targets = targetSelection(newMove, user, move.getSelectedTargets(), false, false, true);
                        newMove.setTargets(targets);
                        move = newMove;
                    }
                }
            }

            // mudança de alvo
            if (move.getCurrentMoveTarget() != move.getMoveTarget(false)) {
                move.setCurrentMoveTarget(move.getMoveTarget(false));
                targets = targetSelection(move, user, move.getSelectedTargets(), false, false, false);
            }

            if ((move.getMoveTarget(false) == MoveTarget.Normal || move.getMoveTarget(false) == MoveTarget.RandomOpponent)) {
                ActionTarget targetAction = targets.getTargets().get(0);

                if (!move.hasInherentProperty(InherentProperty.NotRedirectable)) {
                    // redireção por habilidade
                    for (Pokemon opponent : orderPokemon(getAllActivePokemon(user))) {
                        if (opponent.getAbility().shouldActivate(AbilityActivation.RedirectMove)) {
                            Pokemon newTarget = (Pokemon) opponent.getAbility().activate(opponent, user, move, null, null, 0, null, null, null, 0, true, AbilityActivation.RedirectMove);
                            if (targetAction.convertTarget() != newTarget) {
                                ActionTarget newActionTarget = new ActionTarget(newTarget);
                                targets.getTargets().set(0, newActionTarget);
                                targetAction = newActionTarget;
                                break;
                            }
                        }
                    }

                    // redireção por status
                    for (Pokemon opponent : orderPokemon(getOpposingPokemon(user.getTeam()))) {
                        boolean changed = false;
                        for (StatusCondition condition : opponent.getVolatileStatusList()) {
                            if (Arrays.asList(condition.getActivation()).contains(StatusActivation.RedirectMove)) {
                                Pokemon newTarget = (Pokemon) condition.activate(opponent, user, move, null, 0, true, StatusActivation.RedirectMove);
                                if (targetAction.convertTarget() != newTarget) {
                                    ActionTarget newActionTarget = new ActionTarget(newTarget);
                                    targets.getTargets().set(0, newActionTarget);
                                    targetAction = newActionTarget;
                                    changed = true;
                                    break;
                                }
                            }
                        }
                        if (changed) break;
                    }
                }

                // redireção se o alvo não existir mais no campo
                if (targetAction.team != user.getTeam()) {
                    if (targetAction.convertTarget() == null || faintCheck(targetAction.convertTarget(), null, false)) {
                        int targetTeam = targetAction.team;
                        int newTargetSlot = 1 - targetAction.slot;
                        if (newTargetSlot >= 0 && newTargetSlot < getActivePokemon(targetTeam).size() &&
                            getActivePokemon(targetTeam).get(newTargetSlot) != null &&
                            faintCheck(getActivePokemon(targetTeam).get(newTargetSlot), move, called)) {
                            targets.getTargets().get(0).slot = newTargetSlot;
                        }
                    }
                }
            }

            targets.getTargets().removeIf(t ->
                t.team != -1 && t.slot != -1 && (
                    t.convertTarget() == null ||
                    faintCheck(t.convertTarget(), null, false)
                )
            );

            if (move.primaryShouldActivate(MoveEffectActivation.CallTypeStart)) {
                move.activatePrimary(user, null, move.getTrueType(), null, 0, null, false, MoveEffectActivation.CallTypeStart);
            }

            if (user.getAbility().shouldActivate(move, AbilityActivation.StartMessage)) {
                user.getAbility().activate(user, null, move, null, null, 0, null, null, null, 0, true, AbilityActivation.StartMessage);
            }

            boolean canMove = true;

            MessageHandler.currentType = MessageType.M_START;
            if (!called &&
                !move.getTemporaryProperties().contains(TemporaryProperty.FutureHit)) {
                // condições de status não-voláteis
                if (Arrays.asList(user.getNonVolatileStatus().getActivation()).contains(StatusActivation.TryAct)) {
                    canMove = (boolean) user.getNonVolatileStatus().activate(user, null, move, null, 0, true, StatusActivation.TryAct);
                }

                // condições de status voláteis
                if (canMove) {
                    for (Pokemon opponent : getOpposingPokemon(user.getTeam())) {
                        for (StatusCondition condition : opponent.getVolatileStatusList()) {
                            if (Arrays.asList(condition.getActivation()).contains(StatusActivation.OpponentTryAct)) {
                                canMove = (boolean) condition.activate(opponent, user, move, null, 0, true, StatusActivation.OpponentTryAct);
                            }
                        }
                    }
                }

                if (canMove) {
                    for (StatusCondition condition : user.getVolatileStatusList()) {
                        if (Arrays.asList(condition.getActivation()).contains(StatusActivation.TryAct)) {
                            canMove = (boolean) condition.activate(user, null, move, null, 0, true, StatusActivation.TryAct);
                        }

                        if (battleOver) return;
                    }
                }

                // condições de campo (geral)
                if (canMove) {
                    for (FieldCondition condition : generalField) {
                        if (condition.shouldActivate(FieldActivation.TryAct)) {
                            canMove = (boolean) condition.activate(user, null, move, null, 0, null, null, 0, false, true, FieldActivation.TryAct);
                        }
                    }
                }
            }

            if (canMove) {
                boolean canMove2 = true;

                if (!called &&
                    !move.getTemporaryProperties().contains(TemporaryProperty.FutureHit)) {
                    // condições de status voláteis
                    for (StatusCondition condition : user.getVolatileStatusList()) {
                        if (Arrays.asList(condition.getActivation()).contains(StatusActivation.TryMove)) {
                            canMove2 = (boolean) condition.activate(user, null, move, null, 0, true, StatusActivation.TryMove);
                        }

                        if (battleOver) return;
                    }

                    // condições de status não-voláteis
                    if (canMove2) {
                        if (Arrays.asList(user.getNonVolatileStatus().getActivation()).contains(StatusActivation.TryMove)) {
                            canMove2 = (boolean) user.getNonVolatileStatus().activate(user, null, move, null, 0, true, StatusActivation.TryMove);
                        }
                    }
                }

                if (canMove2) {
                    if (move.isZMove() || move.isZPowered()) {
                        if (!called) {
                            boolean zEffectActivated = false;
                            if (move.isZPowered() &&
                                move.getZEffect() != null &&
                                move.zShouldActivate(MoveEffectActivation.ZNormal)) {
                                zEffectActivated = (boolean) move.activateZ(user, null, null, null, 0, null, true, MoveEffectActivation.ZNormal);
                            }

                            if (move.isZMove() || !zEffectActivated) {
                                MessageHandler.add("gimmick", "z-move", Map.of(
                                    "Pokemon", user.getName(true, false)
                                ));
                            }

                            MessageHandler.add("gimmick", "z-move success", Map.of(
                                "Pokemon", user.getName(true, false)
                            ));
                        }

                        if (move.isZMove() && !move.isSignatureZMove() && !move.compare(move.getMoveOrigin().turnZMove())) {
                            move = new Move(move.getMoveOrigin().turnZMove(), move.getMoveOrigin(), move.getUser());

                            if (move.getMoveOrigin().getMessages() != null) {
                                MessageHandler.add(move.getMessages().getName(), "z transform", Map.of(
                                    "Move", move.getName()
                                ));
                            }
                        }
                    }

                    if (move.compare(Data.get().getMove("struggle"))) {
                        Message struggleMessage = null;
                        for (StatusCondition condition : user.getVolatileStatusList()) {
                            if (condition.getMessages().hasMessage("struggle")) {
                                struggleMessage = condition.getMessages();
                            }
                        }

                        if (struggleMessage == null) {
                            MessageHandler.add("struggle", "use", Map.of(
                                "Pokemon", user.getName(true, false)
                            ));
                        } else {
                            MessageHandler.add(struggleMessage.getName(), "struggle", Map.of(
                                "Pokemon", user.getName(true, false)
                            ));
                        }
                    }

                    if (!user.hasVolatileStatus(Data.get().getStatusCondition("recharging_turn")) &&
                        !move.getTemporaryProperties().contains(TemporaryProperty.FutureHit)) {
                        MessageHandler.add("move", "use", Map.of(
                            "Pokemon", user.getName(true, false),
                            "Move", (move.isZPowered() ? "Z-" : "") + move.getName()
                        ));
                    }

                    if (!move.getTemporaryProperties().contains(TemporaryProperty.FutureHit)) {
                        if (user.getAbility().shouldActivate(move, AbilityActivation.UseMove)) {
                            user.getAbility().activate(user, null, move, null, null, 0, null, null, null, 0, true, AbilityActivation.UseMove);
                        }

                        if (user.getItem().shouldActivate(ItemActivation.UseMove)) {
                            user.getItem().activate(user, user, null, move, null, 0, true, ItemActivation.UseMove);
                        }
                    }

                    MessageHandler.currentType = MessageType.M_FAIL;

                    if (targets.getTargets().isEmpty()) {
                        MessageHandler.add("move", "fail no target", null);

                        user.setReadiedMove(null);
                        move.setConsecutiveUses(-1);
                        user.setCurrentMoveFailed(true);

                        for (StatusCondition condition : user.getVolatileStatusList()) {
                            if (Arrays.asList(condition.getActivation()).contains(StatusActivation.FailMove)) {
                                condition.activate(user, user, move, null, 0, true, StatusActivation.FailMove);
                            }
                        }
                    } else {
                        List<ActionTarget> hitTargets = new ArrayList<>();

                        boolean[] moveSuccessfulUser = new boolean[2];
                        boolean[] finalSuccess = new boolean[2];

                        int checks = 1;
                        if (move.primaryShouldActivate(MoveEffectActivation.ImmunityChecks)) {
                            checks = (int) move.activatePrimary(user, null, null, null, 0, null, true, MoveEffectActivation.ImmunityChecks);
                        }

                        for (int i = 0; i < checks; i++) {
                            boolean[] success = successCheckUser(move, user, i, true);
                            if (!success[1]) finalSuccess[1] = success[1];
                            if (success[0]) {
                                finalSuccess[0] = success[0];
                                break;
                            };
                        }
                        moveSuccessfulUser = finalSuccess;

                        for (ActionTarget actionTarget : targets.getTargets()) {
                            boolean redirect = false;
                            if (move.primaryShouldActivate(MoveEffectActivation.RedirectTarget)) {
                                redirect = (boolean) move.activatePrimary(user, actionTarget.convertTarget(), null, null, 0, null, true, MoveEffectActivation.RedirectTarget);
                            }

                            // TODO armazenamento de mensagens
                            // TODO mensagem de falha depois de tudo
                            ActionTarget target = successfulTarget(move, user, actionTarget, moveSuccessfulUser, true);
                            if (target == null && redirect) {
                                target = successfulTarget(move, user, new ActionTarget(actionTarget.team, 1-actionTarget.slot), moveSuccessfulUser, false);
                            }
                            if (target != null) hitTargets.add(target);
                        }

                        for (ActionTarget target : hitTargets) {
                            if (!targets.getTargets().contains(target)) targets.addTarget(target);
                        }

                        if (!hitTargets.isEmpty()) {
                            MessageHandler.currentType = MessageType.M_SUCCESS;

                            Damage.directDamage(user, hitTargets, move, false);

                            for (ActionTarget target : move.getTargets().getTargets()) {
                                if (!targets.getTargets().contains(target)) targets.addTarget(target);
                            }

                            for (Pokemon pokemon : orderActivePokemonList()) {
                                if (pokemon != user) {
                                    if (pokemon.getAbility().shouldActivate(move, AbilityActivation.AnyMoveSuccess)) {
                                        pokemon.getAbility().activate(pokemon, null, move, null, null, 0, null, null, null, 0, true, AbilityActivation.AnyMoveSuccess);
                                    }
                                }
                            }
                        } else {
                            if (move.primaryShouldActivate(MoveEffectActivation.Fail)) {
                                move.activatePrimary(user, null, null, null, 0, null, true, MoveEffectActivation.Fail);
                            }

                            user.setReadiedMove(null);
                            move.setConsecutiveUses(-1);
                            user.setCurrentMoveFailed(true);

                            for (StatusCondition condition : user.getVolatileStatusList()) {
                                if (Arrays.asList(condition.getActivation()).contains(StatusActivation.FailMove)) {
                                    condition.activate(user, user, move, null, 0, true, StatusActivation.FailMove);
                                }
                            }
                        }
                    }

                    Move affectedMove = move.getMoveOrigin() == null ? move : move.getMoveOrigin();
                    if (!user.hasVolatileStatus(Data.get().getStatusCondition("charging_turn")) &&
                        !user.hasVolatileStatus(Data.get().getStatusCondition("semi_invulnerable_charging_turn")) &&
                        !user.hasVolatileStatus(Data.get().getStatusCondition("recharging_turn")) &&
                        !user.hasVolatileStatus(Data.get().getStatusCondition("rampage")) &&
                        !user.hasVolatileStatus(Data.get().getStatusCondition("locked")) &&
                        !called &&
                        !move.getTemporaryProperties().contains(TemporaryProperty.FutureHit)) {
                        if (!affectedMove.compare(Data.get().getMove("struggle"))) {
                            int ppConsumption = 1;

                            for (ActionTarget actionTarget : move.getTargets().getTargets()) {
                                Pokemon target = actionTarget.convertTarget();
                                if (target != null &&
                                    target.getTeam() != user.getTeam() &&
                                    target.getAbility().shouldActivate(AbilityActivation.PPConsumption)) {
                                    ppConsumption += (int) target.getAbility().activate(target, user, affectedMove, null, null, 0, null, null, null, 0, true, AbilityActivation.PPConsumption);
                                }
                            }

                            if (affectedMove.getCurrentPP()-ppConsumption < 0) {
                                affectedMove.setCurrentPP(0);
                            } else {
                                affectedMove.setCurrentPP(affectedMove.getCurrentPP()-ppConsumption);
                            }
                        }

                        if (affectedMove != user.getLastUsedMove()) {
                            if (user.getLastUsedMove() != null) {
                                affectedMove.setConsecutiveUses(0);
                                user.getLastUsedMove().setConsecutiveUses(0);
                            }
                            user.setLastUsedMove(!affectedMove.compare(Data.get().getMove("struggle")) ? affectedMove : null);
                        }
                        affectedMove.addUse();
                    }

                    lastUsedMove = affectedMove;
                    if (move.isZMove() || move.isZPowered()) {
                        teams.get(user.getTeam()).setZMoveUsed(true);
                    }
                } else {
                    user.setReadiedMove(null);
                    move.setConsecutiveUses(0);
                    user.setCurrentMoveFailed(true);

                    for (StatusCondition condition : user.getVolatileStatusList()) {
                        if (Arrays.asList(condition.getActivation()).contains(StatusActivation.FailMove)) {
                            condition.activate(user, user, move, null, 0, true, StatusActivation.FailMove);
                        }
                    }
                }
            } else {
                user.setReadiedMove(null);
                move.setConsecutiveUses(0);
                user.setCurrentMoveFailed(true);

                for (StatusCondition condition : user.getVolatileStatusList()) {
                    if (Arrays.asList(condition.getActivation()).contains(StatusActivation.FailMove)) {
                        condition.activate(user, user, move, null, 0, true, StatusActivation.FailMove);
                    }
                }
            }

            user.setLastMoveFailed(user.currentMoveFailed());

            if (move.getTemporaryProperties().contains(TemporaryProperty.PranksterBoosted)) {
                move.removeProperty(TemporaryProperty.PranksterBoosted);
            }
            if (move.getTemporaryProperties().contains(TemporaryProperty.ParentalBondNerfed)) {
                move.removeProperty(TemporaryProperty.ParentalBondNerfed);
            }
            if (move.getTemporaryProperties().contains(TemporaryProperty.SheerForceBoosted)) {
                move.removeProperty(TemporaryProperty.SheerForceBoosted);
            }
            if (called) {
                move.removeProperty(TemporaryProperty.Called);
            }
            if (move.getTemporaryProperties().contains(TemporaryProperty.CantMiss)) {
                move.removeProperty(TemporaryProperty.CantMiss);
            }
            if (move.getTemporaryProperties().contains(TemporaryProperty.FutureHit)) {
                move.removeProperty(TemporaryProperty.FutureHit);
            }
            move.setZPowered(false);
        }

        if (move.primaryShouldActivate(MoveEffectActivation.ActionEnd)) {
            move.activatePrimary(user, null, null, null, 0, null, true, MoveEffectActivation.ActionEnd);
        }

        move.revertType();
        move.setTargets(null);
        user.orderVolatileStatusList();
    }

    private static void endOfTurnEffects(List<Pokemon> activePokemon) {
        // clima
        weather.countDown();
        for (Pokemon pokemon : activePokemon) {
            if (!faintCheck(pokemon, null, false)) {
                if (getWeather(null).shouldActivate(FieldActivation.EndOfTurn)) {
                    getWeather(null).activate(pokemon, null, null, null, 0, null, null, 0, false, true, FieldActivation.EndOfTurn);

                    if (battleOver) return;
                }
            }
        }

        // terreno
        terrain.countDown();
        for (Pokemon pokemon : activePokemon) {
            if (!faintCheck(pokemon, null, false)) {
                if (terrain.shouldActivate(pokemon, FieldActivation.EndOfTurn)) {
                    terrain.activate(pokemon, null, null, null, 0, null, null, 0, false, true, FieldActivation.EndOfTurn);
                }
            }
        }

        // habilidades
        for (Pokemon pokemon : activePokemon) {
            if (!faintCheck(pokemon, null, false)) {
                if (pokemon.getAbility().shouldActivate(AbilityActivation.TurnEnd)) {
                    pokemon.getAbility().activate(pokemon, null, null, null, null, 0, null, null, null, 0, true, AbilityActivation.TurnEnd);
                }
            }
        }
        for (Pokemon pokemon : activePokemon) {
            if (pokemon.getAbility().shouldActivate(AbilityActivation.AfterTurnEnd)) {
                pokemon.getAbility().activate(pokemon, null, null, null, null, 0, null, null, null, 0, true, AbilityActivation.AfterTurnEnd);
            }
        }

        // condições de status voláteis
        for (Pokemon pokemon : activePokemon) {
            for (StatusCondition condition : pokemon.getVolatileStatusList()) {
                if (Arrays.asList(condition.getActivation()).contains(StatusActivation.EndOfTurn)) {
                    condition.activate(pokemon, null, null, null, 0, true, StatusActivation.EndOfTurn);
                }

                if (battleOver) return;

                if (faintCheck(pokemon, null, false)) break;
            }
        }

        // condições de status não-voláteis
        for (Pokemon pokemon : activePokemon) {
            if (Arrays.asList(pokemon.getNonVolatileStatus().getActivation()).contains(StatusActivation.EndOfTurn)) {
                pokemon.getNonVolatileStatus().activate(pokemon, null, null, null, 0, true, StatusActivation.EndOfTurn);
            }

            if (battleOver) return;
        }

        // outros efeitos de campo

        // campo geral
        for (FieldCondition condition : generalField) {
            condition.countDown();

            if (condition.shouldActivate(FieldActivation.EndOfTurn)) {
                for (Pokemon pokemon : activePokemon) {
                    if (!faintCheck(pokemon, null, false)) {
                        condition.activate(pokemon, null, null, null, 0, null, null, 0, false, true, FieldActivation.EndOfTurn);

                        if (battleOver) return;
                    }
                }
            }

            if (condition.shouldActivate(FieldActivation.EndOfTurnOnce)) {
                condition.activate(null, null, null, null, 0, null, null, 0, false, true, FieldActivation.EndOfTurnOnce);
            }
        }
        cleanGeneralFieldConditions();

        // campos de equipes
        for (Team team : teams) {
            for (FieldCondition condition : team.getFieldConditions()) {
                condition.countDown();

                if (condition.shouldActivate(FieldActivation.EndOfTurn)) {
                    for (Pokemon pokemon : activePokemon) {
                        if (!faintCheck(pokemon, null, false)) {
                            if (team.getTeamNumber() == pokemon.getTeam()) {
                                condition.activate(pokemon, null, null, null, 0, null, null, 0, false, true, FieldActivation.EndOfTurn);

                                if (battleOver) return;
                            }
                        }
                    }
                }
            }
            team.cleanFieldConditions();
        }

        // movimentos atrasados
        for (Team team : teams) {
            for (Move move : team.getDelayedMoves()) {
                for (MoveEffect effect : move.getPrimaryEffect()) {
                    effect.countDown();

                    if (move.primaryShouldActivate(MoveEffectActivation.DelayedTurnEnd)) {
                        for (Pokemon pokemon : activePokemon) {
                            if (team.getTeamNumber() == pokemon.getTeam()) {
                                for (ActionTarget actionTarget : move.getTargets().getTargets()) {
                                    move.activatePrimarySingle(effect, move.getUser(), actionTarget.convertTarget(), null, null, 0, null, true, MoveEffectActivation.DelayedTurnEnd);

                                    if (battleOver) return;
                                }
                            }
                        }
                    }
                }
            }
            team.cleanDelayedMoves();
        }

        // itens
        for (Pokemon pokemon : activePokemon) {
            if (!faintCheck(pokemon, null, false)) {
                if (pokemon.getItem().shouldActivate(ItemActivation.EndOfTurn)) {
                    pokemon.getItem().activate(pokemon, pokemon, null, null, null, 0, true, ItemActivation.EndOfTurn);
                }
            }
        }
    }

    public static ActionTarget successfulTarget(Move move, Pokemon user, ActionTarget target, boolean[] moveSuccessfulUser, boolean showMessages) {
        boolean[] moveSuccessful = moveSuccessfulUser;
        if (moveSuccessful[0]) {
            int checks = 1;
            if (move.primaryShouldActivate(MoveEffectActivation.ImmunityChecks)) {
                checks = (int) move.activatePrimary(user, null, null, null, 0, null, true, MoveEffectActivation.ImmunityChecks);
            }

            if (target.slot == -1) {
                if (target.team != -1) {
                    for (Pokemon pokemon : orderPokemon(getActivePokemon(target.team))) {
                        boolean[] finalSuccess = new boolean[2];
                        for (int i = 0; i < checks; i++) {
                            boolean[] success = successCheckTarget(move, user, pokemon, i, showMessages);
                            if (!success[1]) finalSuccess[1] = success[1];
                            if (success[0]) {
                                finalSuccess[0] = success[0];
                                break;
                            };
                        }
                        moveSuccessful = finalSuccess;
                    }
                }
            } else {
                boolean[] finalSuccess = new boolean[2];
                for (int i = 0; i < checks; i++) {
                    boolean[] success = successCheckTarget(move, user, target.convertTarget(), i, showMessages);
                    if (!success[1]) finalSuccess[1] = success[1];
                    if (success[0]) {
                        finalSuccess[0] = success[0];
                        break;
                    };
                }
                moveSuccessful = finalSuccess;
            }
        }

        Pokemon targetPokemon = target.convertTarget();
        boolean moveHit = false;
        if (moveSuccessful[0]) {
            moveHit = accuracyCheck(move, user, targetPokemon);
            if (moveHit) {
                return target;
            } else if (showMessages) {
                MessageHandler.add("move", "miss", Map.of(
                    "Pokemon", targetPokemon.getName(true, false)
                ));
            }
        }

        if (!moveHit) {
            if (moveSuccessful[1]) {
                if (move.primaryShouldActivate(MoveEffectActivation.Miss)) {
                    move.activatePrimary(user, targetPokemon, null, null, 0, null, true, MoveEffectActivation.Miss);
                }
                faintCheck(user, null, true);

                // o efeito de Round executa mesmo se o primeiro uso errar
                for (int i = actionOrder.indexOf(currentPriorityBracket); i < actionOrder.size(); i++) {
                    PriorityBracket priorityBracket = actionOrder.get(i);
                    int currentJ = priorityBracket == currentPriorityBracket ? priorityBracket.actions.indexOf(currentAction) : 0;
                    for (int j = currentJ; j < priorityBracket.actions.size(); j++) {
                        Action action = priorityBracket.actions.get(j);

                        if (action.move != null &&
                            Arrays.asList(action.move.getPrimaryConditions()).contains(MoveEffectActivation.OpponentMove) &&
                            action.user != user) {
                            action.move.activatePrimary(action.user, user, null, null, 0, null, true, MoveEffectActivation.OpponentMove);
                            j--;
                        }
                    }
                }
            }
        }

        return null;
    }

    public static boolean[] successCheckUser( // 0: sucesso, 1: acerto
        Move move, Pokemon user, int check, boolean showMessages
    ) {
        // falha por habilidade do usuário
        // ex: Damp
        if (user.getAbility().shouldActivate(move, AbilityActivation.TryUseMove)) {
            boolean[] success = (boolean[]) user.getAbility().activate(user, user, move, null, null, check, null, null, null, 0, showMessages, AbilityActivation.TryUseMove);
            if (!success[0]) {
                return new boolean[] {false, success[1]};
            }
        }

        // falha por item do usuário
        // ex: Choice Band
        if (user.getItem().shouldActivate(ItemActivation.TryUseMove)) {
            boolean[] success = (boolean[]) user.getItem().activate(user, user, user, move, null, check, showMessages, ItemActivation.TryUseMove);
            if (!success[0]) {
                return new boolean[] {false, success[1]};
            }
        }

        // falha por condição de status de qualquer outro Pokémon
        // ex: Snatch e Hydrokinesis
        for (Pokemon opponent : getOpposingPokemon(user.getTeam())) {
            for (StatusCondition condition : opponent.getVolatileStatusList()) {
                if (Arrays.asList(condition.getActivation()).contains(StatusActivation.OpponentTryUseMoveAny)) {
                    boolean[] success = (boolean[]) condition.activate(opponent, user, move, null, check, showMessages, StatusActivation.OpponentTryUseMoveAny);
                    if (!success[0]) {
                        return new boolean[] {false, success[1]};
                    }
                }
            }
        }

        // falha por usuário errado
        // ex: Dark Void, Hyperspace Fury
        if (!move.getTemporaryProperties().contains(TemporaryProperty.Reflected)) {
            if (move.getExclusiveUser() != null) {
                if (!user.compare(move.getExclusiveUser(), false)) {
                    if (showMessages) {
                        MessageHandler.add("move", "fail species", Map.of(
                            "Pokemon", user.getName(true, false)
                        ));
                    }
                    return new boolean[] {false, false};
                } else if (move.isExclusiveForm() &&
                           !user.compareWithForm(move.getExclusiveUser())) {
                    if (showMessages) {
                        MessageHandler.add(move.getTemplate().getID(), "fail form", Map.of(
                            "Pokemon", user.getName(true, false)
                        ));
                    }
                    return new boolean[] {false, false};
                }
            }
        }

        // falha por condição própria independente do alvo
        // ex: Fake Out
        List<boolean[]> effectSuccesses = new ArrayList<>();

        for (MoveEffect moveEffect : move.getPrimaryEffect()) {
            if (moveEffect.shouldActivate(MoveEffectActivation.TryUseSelf)) {
                effectSuccesses.add((boolean[]) move.activatePrimarySingle(moveEffect, user, null, null, null, check, null, showMessages, MoveEffectActivation.TryUseSelf));
            }
        }

        boolean printMessage = true;
        if (!effectSuccesses.isEmpty()) {
            boolean anySuccess = false;
            for (boolean[] success : effectSuccesses) {
                if (success[0] == true) {
                    anySuccess = true;
                    break;
                } else if (success[1] == false) {
                    printMessage = false;
                }
            }

            if (!anySuccess) {
                if (printMessage) {
                    MessageHandler.add("move", "fail", null);
                }
                return new boolean[] {false, false};
            }
        }

        // falha por clima e terreno
        // ex: Desolate Land
        if (getWeather(move).shouldActivate(FieldActivation.TryUseMove)) {
            boolean[] success = (boolean[]) getWeather(move).activate(null, user, move, null, check, null, null, 0, false, showMessages, FieldActivation.TryUseMove);
            if (!success[0]) {
                return new boolean[] {false, success[1]};
            }
        }

        return new boolean[] {true, true};
    }

    public static boolean[] successCheckTarget( // 0: sucesso, 1: acerto
        Move move, Pokemon user, Pokemon target, int check, boolean showMessages
    ) {
        // falha por condição de status do alvo
        // ex: Protect, Magic Coat
        for (StatusCondition condition : target.getVolatileStatusList()) {
            if (Arrays.asList(condition.getActivation()).contains(StatusActivation.OpponentTryUseMoveTargeted)) {
                boolean[] success = (boolean[]) condition.activate(target, user, move, null, check, showMessages, StatusActivation.OpponentTryUseMoveTargeted);
                if (!success[0]) {
                    return new boolean[] {false, success[1]};
                }
            }
        }

        // falha por terreno
        // ex: Psychic Terrain
        if (terrain.shouldActivate(target, FieldActivation.TryUseMove)) {
            boolean[] success = (boolean[]) terrain.activate(target, user, move, null, check, null, null, 0, false, showMessages, FieldActivation.TryUseMove);
            if (!success[0]) {
                return new boolean[] {false, success[1]};
            }
        }

        // falha por condição de campo do lado do alvo
        // ex: Wide Guard
        for (FieldCondition condition : teams.get(target.getTeam()).getFieldConditions()) {
            if (Arrays.asList(condition.getFieldActivation()).contains(FieldActivation.OpponentTryUseMove)) {
                boolean[] success = (boolean[]) condition.activate(target, user, move, null, check, null, null, 0, false, showMessages, FieldActivation.OpponentTryUseMove);
                if (!success[0]) {
                    return new boolean[] {false, success[1]};
                }
            }
        }

        // falha por imunidade
        // imunidade não aplica quando:
        // - o usuário está carregando ou recarregando (ex: tipo Fantasma usando Razor Wind)
        // - o movimento é atrasado e ainda não é hora de acertar
        boolean charging = user.hasVolatileStatus(Data.get().getStatusCondition("charging_turn")) ||
                            user.hasVolatileStatus(Data.get().getStatusCondition("semi_invulnerable_charging_turn"));
        boolean recharging = user.hasVolatileStatus(Data.get().getStatusCondition("recharging_turn"));

        boolean properHit = !move.isMoveType(MoveType.Delayed) ||
                            move.getTemporaryProperties().contains(TemporaryProperty.FutureHit);
        boolean immune = (move.getCategory() != Category.Status || move.hasInherentProperty(InherentProperty.TypeChartAffected)) && Damage.ineffective(move, target, check) ||
                            move.getCategory() == Category.Status && Damage.ineffectiveStatus(move, target);
        if (!charging && !recharging && properHit && immune) {
            if (showMessages) {
                MessageHandler.add("effectiveness", "ineffective", Map.of(
                    "Pokemon", target.getName(true, false)
                ));
            }
            return new boolean[] {false, true};
        }

        // falha por condição própria dependente do alvo normal
        // ex: After You, Charm

        // com prioridade
        List<boolean[]> effectSuccesses = new ArrayList<>();

        for (MoveEffect moveEffect : move.getPrimaryEffect()) {
            if (moveEffect.shouldActivate(MoveEffectActivation.TryUseTargetFirst)) {
                effectSuccesses.add((boolean[]) move.activatePrimarySingle(moveEffect, user, target, null, null, check, null, showMessages, MoveEffectActivation.TryUseTargetFirst));
            }
        }

        boolean firstSuccess = false;
        if (!effectSuccesses.isEmpty()) {
            if (effectSuccesses.stream().allMatch(s -> s[0] == true)) firstSuccess = true;
        } else {
            firstSuccess = true;
        }

        // normal
        if (firstSuccess) {
            effectSuccesses.clear();
            for (MoveEffect moveEffect : move.getPrimaryEffect()) {
                if (moveEffect.shouldActivate(MoveEffectActivation.TryUseTarget)) {
                    effectSuccesses.add((boolean[]) move.activatePrimarySingle(moveEffect, user, target, null, null, check, null, showMessages, MoveEffectActivation.TryUseTarget));
                }
            }
        }

        boolean printMessage = showMessages;
        if (!effectSuccesses.isEmpty()) {
            boolean anySuccess = false;
            for (boolean[] success : effectSuccesses) {
                if (success[0] == true) {
                    anySuccess = true;
                    break;
                } else if (success[1] == false) {
                    printMessage = false;
                }
            }

            if (!anySuccess) {
                if (printMessage) {
                    MessageHandler.add("move", "fail", null);
                }
                return new boolean[] {false, false};
            }
        }

        // falha por habilidade do alvo
        if (target.getAbility().shouldActivate(move, AbilityActivation.TryHitUser)) {
            boolean[] success = (boolean[]) target.getAbility().activate(target, user, move, null, null, check, null, null, null, 0, showMessages, AbilityActivation.TryHitUser);
            if (!success[0]) {
                return new boolean[] {false, success[1]};
            }
        }

        return new boolean[] {true, true};
    }

    public static boolean accuracyCheck(Move move, Pokemon user, Pokemon target) {
        // movimento em carga ou recarga sempre deve executar
        boolean charging = user.hasVolatileStatus(Data.get().getStatusCondition("charging_turn")) ||
                           user.hasVolatileStatus(Data.get().getStatusCondition("semi_invulnerable_charging_turn"));
        boolean recharging = user.hasVolatileStatus(Data.get().getStatusCondition("recharging_turn"));
        if (move.hasInherentProperty(InherentProperty.Charges) && !charging ||
            move.hasInherentProperty(InherentProperty.Recharges) && recharging) {
            return true;
        }

        if (move.primaryShouldActivate(MoveEffectActivation.HitGuarantee)) {
            move.activatePrimary(user, target, null, null, 0, null, true, MoveEffectActivation.HitGuarantee);
        }
        if (user.getAbility().shouldActivate(AbilityActivation.HitGuarantee)) {
            user.getAbility().activate(user, target, move, null, null, 0, null, null, null, 0, true, AbilityActivation.HitGuarantee);
        }
        if (target != null) {
            if (target.getAbility().shouldActivate(AbilityActivation.OpponentHitGuarantee)) {
                target.getAbility().activate(target, user, move, null, null, 0, null, null, null, 0, true, AbilityActivation.OpponentHitGuarantee);
            }
            for (StatusCondition condition : target.getVolatileStatusList()) {
                if (Arrays.asList(condition.getActivation()).contains(StatusActivation.OpponentHitGuarantee)) {
                    condition.activate(target, user, move, null, 0, true, StatusActivation.OpponentHitGuarantee);
                }
            }
        }

        // movimento com CantMiss nunca erra
        if (move.getTemporaryProperties().contains(TemporaryProperty.CantMiss)) {
            return true;
        }

        // semi-invulnerabilidade é ignorada por CantMiss
        if (target != null) {
            StatusCondition charge = target.getVolatileStatus(Data.get().getStatusCondition("semi_invulnerable_charging_turn"));
            if (charge != null) {
                if (Arrays.asList(charge.getActivation()).contains(StatusActivation.Invulnerability) &&
                    !((boolean) charge.activate(target, user, move, null, 0, true, StatusActivation.Invulnerability))) {
                    return false;
                }
            }
        }

        // IgnoresAccuracy não ignora semi-invulnerabilidade
        if (move.getTemporaryProperties().contains(TemporaryProperty.IgnoresAccuracy)) {
            return true;
        }

        // movimento OHKO tem verificação diferente
        if (move.hasInherentProperty(InherentProperty.OneHitKO)) {
            return (boolean) move.activatePrimary(user, target, null, null, 0, null, true, MoveEffectActivation.OneHitKOAccuracy);
        }


        // verificação normal
        double accuracy = move.getAccuracy();

        for (MoveEffect moveEffect : move.getPrimaryEffect()) {
            if (moveEffect.shouldActivate(MoveEffectActivation.AccuracyCalc)) {
                double newAccuracy = (double) move.activatePrimarySingle(moveEffect, user, target, null, null, 0, null, true, MoveEffectActivation.AccuracyCalc);

                if (newAccuracy != accuracy) {
                    accuracy = newAccuracy;
                    break;
                }
            }
        }

        if (accuracy != -1) {
            if (user.getAbility().shouldActivate(AbilityActivation.AccuracyCalc)) {
                accuracy *= (double) user.getAbility().activate(user, target, move, null, null, 0, null, null, null, 0, true, AbilityActivation.AccuracyCalc);
            }
            if (accuracy < 0) {
                accuracy = -1;
            }
        }

        if (accuracy != -1 && target != null) {
            if (target.getAbility().shouldActivate(move, AbilityActivation.OpponentAccuracyCalc)) {
                accuracy *= (double) target.getAbility().activate(target, user, move, null, null, 0, null, null, null, 0, true, AbilityActivation.OpponentAccuracyCalc);
            }
            if (accuracy < 0) {
                accuracy = -1;
            }
        }

        if (accuracy != -1) {
            for (FieldCondition condition : generalField) {
                if (condition.shouldActivate(FieldActivation.AccuracyCalc)) {
                    accuracy *= (double) condition.activate(user, target, move, null, 0, null, null, 0, false, true, FieldActivation.AccuracyCalc);
                }
            }
            if (accuracy < 0) {
                accuracy = -1;
            }
        }

        if (accuracy != -1) {
            double modAccuracy = user.getStat(StatName.Acc).getStages(target, move);
            modAccuracy -= target.getStat(StatName.Eva).getStages(user, move);

            if (modAccuracy > 6) {
                modAccuracy = 6;
            } else if (modAccuracy < -6) {
                modAccuracy = -6;
            }
            accuracy = modAccuracy >= 0 ? accuracy*((Math.abs(modAccuracy) + 3)/3) : accuracy/((Math.abs(modAccuracy) + 3)/3);

            return Math.random() < accuracy/100.0;
        } else {
            return true;
        }
    }

    public static int pokemonToSwitchIn(Team team, boolean mandatory) {
        int pokemonInTeam = 0;
        List<Pokemon> pokemonInBattle = Arrays.asList(team.getActivePokemon());
        List<Integer> pokemonInBattleIndex = Arrays.asList(team.getActiveIndexes());
        List<Integer> pokemonInQueueIndex = team.getQueuedIndexes();
        int limit = mandatory ? 0 : -1;

        System.out.println("- Choose the next Pokémon " + (mandatory ? "" : "(0 to cancel) ") + "-\n");

        int index;
        for (int i = 1; i <= team.getTeam().size(); i++) {
            if (team.getTeam().get(i-1) != null) {
                System.out.println(i + ". " + team.getTeam().get(i-1).getTrueNameAndForm(false, false) +
                                   (faintCheck(team.getTeam().get(i-1), null, false) ? " (Fainted)" : "") +
                                   (pokemonInBattle.contains(team.getTeam().get(i-1)) && !faintCheck(team.getTeam().get(i-1), null, false) ? " (in battle)" : ""));
                pokemonInTeam++;
            }
        }
        do {
            index = App.readOption("\n> ") - 1;

            if (index >= limit && index < pokemonInTeam) {
                if (!(!mandatory && index == -1)) {
                    if (!faintCheck(team.getTeam().get(index), null, false)) {
                        if (pokemonInBattleIndex.contains(index)) {
                            System.out.println("!- " + team.getTeam().get(index).getTrueName(false, false) + " is already in battle -!");
                            index = -2;
                        } else if (pokemonInQueueIndex.contains(index)) {
                            System.out.println("!- " + team.getTeam().get(index).getTrueName(false, false) + " is already coming to battle -!");
                            index = -2;
                        } else {
                            team.queueIndex(index);
                            return index;
                        }
                    } else {
                        System.out.println("!- " + team.getTeam().get(index).getTrueName(false, false) + " is unable to battle -!");
                        index = -2;
                    }
                }
            } else {
                System.out.println("!- There is no Pokémon with this index -!");
            }
        } while (index < limit || index >= pokemonInTeam);

        return index;
    }

    public static int pokemonToRevive(int teamNumber) {
        int pokemonInTeam = 0;
        Team team = teams.get(teamNumber);

        System.out.println("- Choose the Pokémon you want to revive -\n");

        int index;
        for (int i = 1; i <= team.getTeam().size(); i++) {
            if (team.getTeam().get(i-1) != null) {
                System.out.println(i + ". " + team.getTeam().get(i-1).getTrueNameAndForm(false, false) +
                                   (faintCheck(team.getTeam().get(i-1), null, false) ? " (Fainted)" : ""));
                pokemonInTeam++;
            }
        }
        do {
            index = App.readOption("\n> ") - 1;

            if (index >= 0 && index < pokemonInTeam) {
                if (!faintCheck(team.getTeam().get(index), null, false)) {
                    System.out.println("!- " + team.getTeam().get(index).getTrueName(false, false) + " is already up -!");
                    index = -1;
                } else {
                    return index;
                }
            } else {
                System.out.println("!- There is no Pokémon with this index -!");
            }
        } while (index < 0 || index >= pokemonInTeam);

        return index;
    }

    public static void orderActions(List<Action> allActions) {
        for (Action action : new ArrayList<>(allActions)) {
            if (Arrays.asList(action.move.getPrimaryConditions()).contains(MoveEffectActivation.TurnStart)) {
                Move preMove = new Move(action.move, action.user);
                preMove.addProperty(TemporaryProperty.Readying);
                allActions.add(new Action(preMove, action.user, action.targets));
            }

            if (action.user.getBattleAction() == 4) {
                allActions.add(new Action(new Move(Data.get().getMove("_mega_evolve_"), action.user), action.user, action.targets));
            }

            if (action.user.getBattleAction() == 5) {
                allActions.add(new Action(new Move(Data.get().getMove("_ultra_burst_"), action.user), action.user, action.targets));
            }

            if (action.user.getBattleAction() == 6) {
                allActions.add(new Action(new Move(Data.get().getMove("_terastallize_"), action.user), action.user, action.targets));
            }
        }


        int minPriority = Integer.MAX_VALUE;
        int maxPriority = Integer.MIN_VALUE;

        for (int i = 0; i < allActions.size(); i++) {
            int movePriority = allActions.get(i).move.getPriority();
            if (allActions.get(i).move.getTemporaryProperties().contains(TemporaryProperty.Readying)) {
                movePriority = 6;
            }

            if (movePriority < minPriority) {
                minPriority = movePriority;
            }
            if (movePriority > maxPriority) {
                maxPriority = movePriority;
            }
        }

        List<PriorityBracket> actions = new ArrayList<>();

        for (int i = maxPriority; i >= minPriority; i--) {
            List<Action> bracketActions = new ArrayList<>();
            for (Action action : allActions) {
                int movePriority = action.move.getPriority();
                if (action.move.getTemporaryProperties().contains(TemporaryProperty.Readying)) {
                    movePriority = 6;
                }

                if (movePriority == i) {
                    action.priorityBracket = movePriority;
                    bracketActions.add(action);
                }
            }

            PriorityBracket priorityBracket = new PriorityBracket(bracketActions, i);
            actions.add(priorityBracket);
        }

        actionOrder = actions;

        for (PriorityBracket priorityBracket : actionOrder) {
            for (int i = 0; i < priorityBracket.actions.size(); i++) {
                int max = i;
                for (int j = i; j < priorityBracket.actions.size(); j++) {
                    Action actionJ = priorityBracket.actions.get(j);
                    Action actionMax = priorityBracket.actions.get(max);

                    int speJ = actionJ.user.getStat(StatName.Spe).getEffectiveValue(null, actionJ.move, false, null);
                    int speMax = actionMax.user.getStat(StatName.Spe).getEffectiveValue(null, actionMax.move, false, null);

                    for (FieldCondition condition : generalField) {
                        if (condition.compare(Data.get().getFieldCondition("trick_room"))) {
                            speJ = 10000 - speJ;
                            speMax = 10000 - speMax;
                            break;
                        }
                    }

                    priorityBracket.actions.get(j).actionSpeed = speJ;
                    priorityBracket.actions.get(max).actionSpeed = speMax;

                    if (actionJ.user.getAbility().shouldActivate(AbilityActivation.ActionTethers)) {
                        actionJ.user.getAbility().activate(actionJ.user, null, actionJ.move, null, null, 0, null, null, null, 0, true, AbilityActivation.ActionTethers);
                    }
                    if (actionMax.user.getAbility().shouldActivate(AbilityActivation.ActionTethers)) {
                        actionMax.user.getAbility().activate(actionMax.user, null, actionMax.move, null, null, 0, null, null, null, 0, true, AbilityActivation.ActionTethers);
                    }

                    // uma ação fica presa no fim do bracket se o booleano for verdadeiro
                    // e não estiver presa a nenhuma outra ação antes (como por After You)
                    boolean jAtEnd = actionJ.lockedAtEndOfBracket;
                    boolean maxAtEnd = actionMax.lockedAtEndOfBracket;

                    // uma ação fica presa no começo do bracket se o booleano for verdadeiro
                    // e não estiver presa no fim do bracket (como por Quash)
                    boolean jAtStart = actionJ.lockedAtStartOfBracket && !jAtEnd;
                    boolean maxAtStart = actionMax.lockedAtStartOfBracket && !maxAtEnd;

                    // se j estiver preso no começo e max não, j vai antes (e o inverso)
                    // o mesmo se max estiver preso no fim e j não (e o inverso)
                    if (jAtStart && !maxAtStart ||
                             !jAtEnd && maxAtEnd) {
                        max = j;
                    } else if (jAtStart == maxAtStart && jAtEnd == maxAtEnd) {
                        // sem outras considerações de posição fixa,
                        // a posição é determinada pela velocidade
                        if (speJ > speMax) {
                            max = j;
                        } else if (speJ == speMax &&
                                   Math.random() < 0.5) {
                            max = j;
                        }
                    }
                }

                Action temp = priorityBracket.actions.get(i);
                priorityBracket.actions.set(i, priorityBracket.actions.get(max));
                priorityBracket.actions.set(max, temp);
            }
        }
    }

    public static void reorderActions() {
        for (int i = 0; i < actionOrder.size(); i++) {
            PriorityBracket priorityBracket = actionOrder.get(i);
            for (int j = 0; j < priorityBracket.actions.size(); j++) {
                Action action = priorityBracket.actions.get(j);

                if (action.executed) {
                    continue;
                }

                if (action.actionTetheredBefore != null) {
                    if (j > 0 && action.actionTetheredBefore == priorityBracket.actions.get(j-1)) {
                        continue;
                    }
                }

                if (action.move.getPriority() != priorityBracket.priority &&
                    !action.move.getTemporaryProperties().contains(TemporaryProperty.Readying)) {
                    priorityBracket.removeAction(action);
                    action.priorityBracket = action.move.getPriority();

                    PriorityBracket correctBracket = null;

                    for (int k = 0; k < actionOrder.size(); k++) {
                        if (action.move.getPriority() == actionOrder.get(k).priority) {
                            correctBracket = actionOrder.get(k);
                            break;
                        }
                    }

                    if (correctBracket == null) {
                        correctBracket = new PriorityBracket(action.move.getPriority());
                        actionOrder.add(correctBracket);

                        for (int l = 0; l < actionOrder.size(); l++) {
                            int max = l;
                            for (int m = 0; m < actionOrder.size(); m++) {
                                if (actionOrder.get(l).priority < actionOrder.get(m).priority) {
                                    max = m;
                                }
                            }
                            PriorityBracket temp = actionOrder.get(l);
                            actionOrder.set(l, actionOrder.get(max));
                            actionOrder.set(max, temp);
                        }
                    }

                    correctBracket.addAction(action);
                }
            }

            if (priorityBracket.actions.isEmpty()) {
                actionOrder.remove(priorityBracket);
                i--;
            }
        }

        for (int i = 0; i < actionOrder.size(); i++) {
            PriorityBracket priorityBracket = actionOrder.get(i);

            for (Action action : priorityBracket.actions) {
                if (action.executed) {
                    continue;
                }

                if (Arrays.asList(action.move.getPrimaryConditions()).contains(MoveEffectActivation.ChangeTarget)) {
                    Pokemon target = (Pokemon) action.move.activatePrimary(action.user, null, null, null, 0, null, true, MoveEffectActivation.ChangeTarget);
                    action.targets.setTargets(new ArrayList<>(List.of(new ActionTarget(target))));
                }

                if (action.actionTetheredBefore == null) {
                    action.actionSpeed = action.user.getStat(StatName.Spe).getEffectiveValue(null, action.move, false, null);

                    for (FieldCondition condition : generalField) {
                        if (condition.compare(Data.get().getFieldCondition("trick_room"))) {
                            action.actionSpeed = 10000 - action.actionSpeed;
                            break;
                        }
                    }
                }
            }

            for (int j = 0; j < priorityBracket.actions.size(); j++) {
                Action action = priorityBracket.actions.get(j);

                if (action.executed) {
                    continue;
                }

                for (Action otherAction : priorityBracket.actions) {
                    if (otherAction.actionTetheredBefore == action) {
                        otherAction.actionSpeed = action.actionSpeed;
                    }
                }

                int max = j;
                for (int k = j; k < priorityBracket.actions.size(); k++) {
                    Action actionK = priorityBracket.actions.get(k);
                    Action actionMax = priorityBracket.actions.get(max);

                    int speK = actionK.actionSpeed;
                    int speMax = actionMax.actionSpeed;

                    if (actionK.user.getAbility().shouldActivate(AbilityActivation.ActionTethers)) {
                        actionK.user.getAbility().activate(actionK.user, null, actionK.move, null, null, 0, null, null, null, 0, true, AbilityActivation.ActionTethers);
                    }
                    if (actionMax.user.getAbility().shouldActivate(AbilityActivation.ActionTethers)) {
                        actionMax.user.getAbility().activate(actionMax.user, null, actionMax.move, null, null, 0, null, null, null, 0, true, AbilityActivation.ActionTethers);
                    }

                    // uma ação fica presa no fim do bracket se o booleano for verdadeiro
                    // e não estiver presa a nenhuma outra ação antes (como por After You)
                    boolean kAtEnd = actionK.lockedAtEndOfBracket && actionK.actionTetheredBefore == null;
                    boolean maxAtEnd = actionMax.lockedAtEndOfBracket && actionMax.actionTetheredBefore == null;

                    // uma ação fica presa no começo do bracket se o booleano for verdadeiro
                    // e não estiver presa no fim do bracket (como por Quash)
                    boolean kAtStart = actionK.lockedAtStartOfBracket && !kAtEnd;
                    boolean maxAtStart = actionMax.lockedAtStartOfBracket && !maxAtEnd;

                    // k vai antes se estiver preso antes de max
                    if (actionMax.actionTetheredBefore == actionK) {
                        max = k;
                    }

                    // se k estiver preso no começo e max não, k vai antes (e o inverso)
                    // o mesmo se max estiver preso no fim e k não (e o inverso)
                    else if (kAtStart && !maxAtStart ||
                             !kAtEnd && maxAtEnd) {
                        max = k;
                    } else if (kAtStart == maxAtStart && kAtEnd == maxAtEnd) {
                        // sem outras considerações de posição fixa,
                        // a posição é determinada pela velocidade
                        if (speK > speMax) {
                            max = k;
                        }
                        // aleatoriedade não é usada em reordenação
                    }
                }

                Action temp = priorityBracket.actions.get(j);
                priorityBracket.actions.set(j, priorityBracket.actions.get(max));
                priorityBracket.actions.set(max, temp);
            }
        }

        for (int i = 0; i < actionOrder.size(); i++) {
            PriorityBracket priorityBracket = actionOrder.get(i);
            for (int j = 0; j < priorityBracket.actions.size(); j++) {
                if (i == 0 && j == 0) {
                    continue;
                }

                Action action = priorityBracket.actions.get(j);

                if (action.executed) {
                    continue;
                }

                if (action.actionTetheredBefore != null) {
                    int actionIndex = j;
                    int bracketIndex = i;

                    if (actionIndex > 0) {
                        actionIndex--;
                    } else if (bracketIndex > 0) {
                        bracketIndex--;
                        actionIndex = actionOrder.get(bracketIndex).actions.size()-1;
                    }

                    // se a ação a qual está ligada já for a ação anterior, pula
                    if (action.actionTetheredBefore == actionOrder.get(bracketIndex).actions.get(actionIndex)) {
                        continue;
                    }

                    Action targetAction = null;
                    do {
                        if (actionIndex > 0) {
                            actionIndex--;
                        } else if (bracketIndex > 0) {
                            bracketIndex--;
                            actionIndex = actionOrder.get(bracketIndex).actions.size()-1;
                        } else {
                            targetAction = null;
                            break;
                        }

                        targetAction = actionOrder.get(bracketIndex).actions.get(actionIndex);
                    } while (!targetAction.executed &&
                             action.actionTetheredBefore != targetAction);

                    if (targetAction != null) {
                        moveAction(action, targetAction);
                        j--;
                    }
                }
            }
        }
    }

    public static void reorganizeTargets() {
        for (PriorityBracket priorityBracket : actionOrder) {
            for (Action action : priorityBracket.actions) {
                if (action.targets != null) {
                    for (int i = 0; i < action.targets.getTargets().size(); i++) {
                        ActionTarget target = action.targets.getTargets().get(i);
                        if (target.convertTarget() == null) {
                            action.targets.removeTarget(target);
                            i--;
                        }
                    }
                }
            }
        }
    }

    public static void addAction(Action action, Action actionBefore) {
        int priorityBracket = actionOrder.get(0).priority;

        for (int i = 0; i < actionOrder.size(); i++) {
            int j = i + 1;

            int currentBracket = actionOrder.get(i).priority;

            if (currentBracket == actionBefore.priorityBracket) {
                priorityBracket = i;
                break;
            }

            if (currentBracket > actionBefore.priorityBracket) {
                if (j >= actionOrder.size() || actionOrder.get(j).priority < actionBefore.priorityBracket) {
                    actionOrder.add(j, new PriorityBracket(actionBefore.priorityBracket));
                    priorityBracket = j;
                    break;
                }
            }
        }

        for (int i = 0; i < actionOrder.get(priorityBracket).actions.size(); i++) {
            if (actionOrder.get(priorityBracket).actions.get(i) == actionBefore) {
                actionOrder.get(priorityBracket).actions.add(i + 1, action);
                action.tether(actionBefore);
                action.priorityBracket = actionBefore.priorityBracket;
                action.actionSpeed = actionBefore.actionSpeed;
                break;
            }
        }
    }

    public static void removeAction(Action action) {
        for (int i = 0; i < actionOrder.size(); i++) {
            List<Action> actionsInBracket = actionOrder.get(i).actions;
            for (Action actionInBracket : actionsInBracket) {
                if (actionInBracket == action) {
                    actionOrder.get(i).actions.remove(actionInBracket);
                    return;
                }
            }
        }
    }

    public static void moveAction(Action action, Action actionBefore) {
        removeAction(action);
        addAction(action, actionBefore);
    }

    public static List<Pokemon> orderPokemon(List<Pokemon> pokemonList) {
        List<Pokemon> pokemonOrder = new ArrayList<>(pokemonList);

        for (int i = 0; i < pokemonOrder.size(); i++) {
            int max = i;
            for (int j = i; j < pokemonOrder.size(); j++) {
                int speJ = pokemonOrder.get(j).getStat(StatName.Spe).getEffectiveValue(null, null, false, null);
                int speMax = pokemonOrder.get(max).getStat(StatName.Spe).getEffectiveValue(null, null, false, null);

                for (FieldCondition condition : generalField) {
                    if (condition.compare(Data.get().getFieldCondition("trick_room"))) {
                        speJ = 10000 - speJ;
                        speMax = 10000 - speMax;
                        break;
                    }
                }

                if (speJ > speMax) {
                    max = j;
                }

                if (speJ == speMax) {
                    if (Math.random() < 0.5) {
                        max = j;
                    }
                }
            }

            Pokemon temp = pokemonOrder.get(i);
            pokemonOrder.set(i, pokemonOrder.get(max));
            pokemonOrder.set(max, temp);
        }

        return pokemonOrder;
    }

    public static void switchOut(Pokemon switchedPokemon, int incomingPokemonIndex, Move switchMove) {
        int player = switchedPokemon.getTeam() + 1;
        List<Pokemon> opponents = getOpposingPokemon(switchedPokemon.getTeam());

        if (!switchedPokemon.hasVolatileStatus(Data.get().getStatusCondition("readying_switch"))) {
            boolean teamFainted = true;
            for (Pokemon pokemon : teams.get(switchedPokemon.getTeam()).getTeam()) {
                if (pokemon != null &&
                    pokemon != switchedPokemon &&
                    !faintCheck(pokemon, null, false)) {
                    teamFainted = false;
                }
            }

            if (teamFainted) return;

            String key = "switch out";

            if (switchMove.getTemporaryProperties().contains(TemporaryProperty._Pivot_)) {
                key += " pivot";
            } else if (switchMove.getTemporaryProperties().contains(TemporaryProperty._Forced_)) {
                key += " forced";
            }

            MessageHandler.add("switch", key, Map.of(
                "Pokemon", switchedPokemon.getName(
                    switchMove.getTemporaryProperties().contains(TemporaryProperty._Pivot_) ||
                    switchMove.getTemporaryProperties().contains(TemporaryProperty._Forced_),
                    false
                ),
                "Player", "Player " + player
            ));

            switchedPokemon.addVolatileStatus(new StatusCondition(
                Data.get().getStatusCondition("readying_switch"), null, 0, null, null
            ));

            addAction(new Action(switchMove, switchedPokemon, incomingPokemonIndex), switchedPokemon.getCurrentAction());

            if (!switchMove.getTemporaryProperties().contains(TemporaryProperty._Forced_)) {
                for (int i = actionOrder.indexOf(currentPriorityBracket); i < actionOrder.size(); i++) {
                    PriorityBracket priorityBracket = actionOrder.get(i);
                    int currentJ = priorityBracket == currentPriorityBracket ? priorityBracket.actions.indexOf(currentAction) : 0;
                    for (int j = currentJ; j < priorityBracket.actions.size(); j++) {
                        Action action = priorityBracket.actions.get(j);

                        if (action.move != null &&
                            Arrays.asList(action.move.getPrimaryConditions()).contains(MoveEffectActivation.OpponentSwitch) &&
                            action.targets.targetsPosition(getPosition(switchedPokemon))) {
                            action.move.activatePrimary(action.user, switchedPokemon, null, null, 0, null, true, MoveEffectActivation.OpponentSwitch);
                            j--;
                        }
                    }
                }
            }
        } else {
            Pokemon incomingPokemon = incomingPokemonIndex >= 0 && incomingPokemonIndex < teams.get(player-1).getTeam().size() ?
                teams.get(player-1).getTeam().get(incomingPokemonIndex) : null;

            if (incomingPokemon == null) return;

            for (Pokemon opponent : opponents) {
                for (StatusCondition condition : opponent.getVolatileStatusList()) {
                    if (condition.getCauser() == switchedPokemon &&
                        Arrays.asList(condition.getActivation()).contains(StatusActivation.CauserLeaveField)) {
                        condition.activate(opponent, switchedPokemon, null, null, 0, false, StatusActivation.CauserLeaveField);
                    }
                }
            }

            teams.get(player-1).switchActivePokemon(getSlot(switchedPokemon), incomingPokemon);

            if (switchedPokemon.getAbility().shouldActivate(AbilityActivation.SwitchOut)) {
                switchedPokemon.getAbility().activate(switchedPokemon, null, null, null, null, 0, null, null, null, 0, true, AbilityActivation.SwitchOut);
            }

            if (Arrays.asList(switchedPokemon.getNonVolatileStatus().getActivation()).contains(StatusActivation.SwitchOut)) {
                switchedPokemon.getNonVolatileStatus().activate(switchedPokemon, null, null, null, 0, true, StatusActivation.SwitchOut);
            }

            List<StatusCondition> conditionsToActivate = new ArrayList<>();
            if (switchMove.getTemporaryProperties().contains(TemporaryProperty._TransferValues_)) {
                switchedPokemon.transferValues(incomingPokemon);

                for (StatusCondition condition : incomingPokemon.getVolatileStatusList()) {
                    if (Arrays.asList(condition.getActivation()).contains(StatusActivation.End)) {
                        conditionsToActivate.add(condition);
                    }
                }
            }
            switchedPokemon.restoreDefaultValues(false);

            String key = "switch in";

            if (switchMove.getTemporaryProperties().contains(TemporaryProperty._Forced_)) {
                key += " forced";
            }

            MessageHandler.add("switch", key, Map.of(
                "Pokemon", incomingPokemon.getName(false, false),
                "Player", "Player " + player
            ));

            incomingPokemon.setJustSwitchedIn(true);
            teams.get(player-1).dequeueIndex(incomingPokemonIndex);

            for (StatusCondition condition : conditionsToActivate) {
                condition.activate(incomingPokemon, null, null, null, 0, true, StatusActivation.End);
            }

            entryEffects(incomingPokemon, getOpposingPokemon(incomingPokemon.getTeam()));
        }
    }

    public static void faintReplacement() {
        List<Pokemon> replacingPokemon = new ArrayList<>();

        for (Team team : teams) {
            int replacementsNeeded = 0;
            for (Pokemon pokemon : team.getActivePokemon()) {
                if (pokemon == null ||
                    faintCheck(pokemon, null, false)) {
                    replacementsNeeded++;
                }
            }

            for (int i = 0; i < replacementsNeeded; i++) {
                boolean switchesAvailable = false;
                for (Pokemon teammate : team.getInactivePokemon()) {
                    if (teammate != null && !faintCheck(teammate, null, false)) {
                        switchesAvailable = true;
                        break;
                    }
                }

                if (switchesAvailable) {
                    replacingPokemon.add(switchInFaint(team));
                }
            }

            for (int i = 0; i < team.getActivePokemon().length; i++) {
                if (team.getActivePokemon(i) == null ||
                    faintCheck(team.getActivePokemon(i), null, false)) {
                    team.switchActivePokemon(i, null);
                }
            }
        }

        // for (Pokemon pokemon : getAllActivePokemon(null)) {
        //     if (faintCheck(pokemon, null, false)) {
        //         boolean switchesAvailable = false;
        //         for (Pokemon teammate : teams.get(pokemon.getTeam()).getInactivePokemon()) {
        //             if (teammate != null && !faintCheck(teammate, null, false)) {
        //                 switchesAvailable = true;
        //                 break;
        //             }
        //         }

        //         if (switchesAvailable) {
        //             switchInFaint(getPosition(pokemon));
        //             replacingPokemon.add(pokemon);
        //         } else {
        //             teams.get(pokemon.getTeam()).getActivePokemon().remove(pokemon);
        //         }
        //     }
        // }

        if (replacingPokemon.isEmpty()) return;

        MessageHandler.newGroup();
        if (replacingPokemon.size() > 1) {
            for (Pokemon incomingPokemon : orderPokemon(replacingPokemon)) {
                entryEffects(incomingPokemon, getOpposingPokemon(incomingPokemon.getTeam()));
            }
        } else if (replacingPokemon.size() == 1) {
            entryEffects(replacingPokemon.get(0), getOpposingPokemon(replacingPokemon.get(0).getTeam()));
        }
        MessageHandler.endGroup();
        MessageHandler.printStack();

        if (battleOver) return;

        boolean anyFainted = false;
        for (Pokemon pokemon : getAllActivePokemon(null)) {
            if (faintCheck(pokemon, null, false)) {
                anyFainted = true;
            }
        }

        if (anyFainted) faintReplacement();
    }

    public static Pokemon switchInFaint(Team team) {
        System.out.println("\n------------------------------------------\n");

        Pokemon incomingPokemon;
        int slot;
        do {
            incomingPokemon = team.getTeam().get(pokemonToSwitchIn(team, true));

            List<Integer> availableSlots = new ArrayList<>();
            for (int i = 0; i < team.getActivePokemon().length; i++) {
                if (team.getActivePokemon(i) == null ||
                    faintCheck(team.getActivePokemon(i), null, false)) {
                    availableSlots.add(i);
                }
            }
            if (availableSlots.size() > 1) {
                System.out.println("- Choose the slot the Pokémon will come in (1-2) (0 to cancel) -\n");
                do {
                    slot = App.readOption("> ") - 1;
                    if (slot < -1 || slot >= availableSlots.size()) {
                        System.out.println("!- There is no slot with this index -!");
                    }
                } while (slot < -1 || slot >= availableSlots.size());
            } else {
                slot = availableSlots.get(0);
            }
        } while (slot == -1);

        team.switchActivePokemon(slot, incomingPokemon);

        System.out.println();
        Data.get().getMessage("switch").getMessage("switch in", Map.of(
            "Pokemon", incomingPokemon.getName(false, false),
            "Player", "Player " + (team.getTeamNumber() + 1)
        ));

        System.out.println("\n------------------------------------------\n");

        return incomingPokemon;
    }

    public static void entryEffects(Pokemon incomingPokemon, List<Pokemon> opponentPokemon) {
        int slotAcross = getSlot(incomingPokemon);

        MessageHandler.currentType = MessageType.ENTRY_EFFECT;

        for (Move move : teams.get(incomingPokemon.getTeam()).getDelayedMoves()) {
            if (move.primaryShouldActivate(MoveEffectActivation.DelayedSwitch)) {
                move.activatePrimary(move.getUser(), incomingPokemon, null, null, 0, null, true, MoveEffectActivation.DelayedSwitch);
            }
            if (move.zShouldActivate(MoveEffectActivation.ZDelayedSwitch)) {
                move.activateZ(move.getUser(), incomingPokemon, null, null, 0, null, true, MoveEffectActivation.ZDelayedSwitch);
            }
        }
        teams.get(incomingPokemon.getTeam()).cleanDelayedMoves();

        for (FieldCondition condition : teams.get(incomingPokemon.getTeam()).getFieldConditions()) {
            if (condition.shouldActivate(FieldActivation.Entry)) {
                condition.activate(incomingPokemon, null, null, null, 0, null, null, 0, false, true, FieldActivation.Entry);

                if (battleOver) return;
            }
        }

        Pokemon pokemonAcross = slotAcross >= 0 && slotAcross < opponentPokemon.size() ?
            opponentPokemon.get(slotAcross) : null;

        if (incomingPokemon.getAbility().shouldActivate(AbilityActivation.Entry)) {
            incomingPokemon.getAbility().activate(incomingPokemon, pokemonAcross, null, null, null, 0, null, null, null, 0, true, AbilityActivation.Entry);
        }

        if (incomingPokemon.getItem().shouldActivate(ItemActivation.Entry)) {
            incomingPokemon.getItem().activate(incomingPokemon, incomingPokemon, pokemonAcross, null, null, 0, true, ItemActivation.Entry);
        }
    }

    public static Action findAction(Action action) {
        if (action == null) {
            return null;
        }

        for (PriorityBracket priorityBracket : actionOrder) {
            List<Action> actionsInBracket = priorityBracket.actions;
            for (Action actionInBracket : actionsInBracket) {
                if (actionInBracket == action) {
                    return actionInBracket;
                }
            }
        }
        return null;
    }

    public static Action findAction(Move move) {
        if (move == null) {
            return null;
        }

        for (PriorityBracket priorityBracket : actionOrder) {
            List<Action> actionsInBracket = priorityBracket.actions;
            for (Action action : actionsInBracket) {
                if (action.move.compare(move)) {
                    if (action.move.getTemporaryProperties().contains(TemporaryProperty.Readying)) {
                        continue;
                    }
                    return action;
                }
            }
        }
        return null;
    }

    public static Action findAction(Move move, Pokemon user) {
        if (move == null) {
            return null;
        }

        for (PriorityBracket priorityBracket : actionOrder) {
            List<Action> actionsInBracket = priorityBracket.actions;
            for (Action action : actionsInBracket) {
                if (action.move.compare(move) &&
                    action.user == user) {
                    if (action.move.getTemporaryProperties().contains(TemporaryProperty.Readying)) {
                        continue;
                    }
                    return action;
                }
            }
        }
        return null;
    }

    public static Action findAction(MoveTemplate move) {
        if (move == null) {
            return null;
        }

        for (PriorityBracket priorityBracket : actionOrder) {
            List<Action> actionsInBracket = priorityBracket.actions;
            for (Action action : actionsInBracket) {
                if (action.move.compare(move)) {
                    if (action.move.getTemporaryProperties().contains(TemporaryProperty.Readying)) {
                        continue;
                    }
                    return action;
                }
            }
        }
        return null;
    }

    public static Action findAction(MoveTemplate move, Pokemon user) {
        if (move == null) {
            return null;
        }

        for (PriorityBracket priorityBracket : actionOrder) {
            List<Action> actionsInBracket = priorityBracket.actions;
            for (Action action : actionsInBracket) {
                if (action.move.compare(move) &&
                    action.user == user) {
                    if (action.move.getTemporaryProperties().contains(TemporaryProperty.Readying)) {
                        continue;
                    }
                    return action;
                }
            }
        }
        return null;
    }

    public static Action findAction(Pokemon user, boolean notSwitch) {
        for (PriorityBracket priorityBracket : actionOrder) {
            List<Action> actionsInBracket = priorityBracket.actions;
            for (Action action : actionsInBracket) {
                if (action.user == user) {
                    if (action.move.getCategory() == null &&
                        (!action.move.compare(Data.get().getMove("_switch_")) || notSwitch)) {
                        continue;
                    }
                    if (action.move.getTemporaryProperties().contains(TemporaryProperty.Readying)) {
                        continue;
                    }
                    return action;
                }
            }
        }
        return null;
    }

    public static Action nextMove(Action action) {
        for (int i = 0; i < actionOrder.size(); i++) {
            PriorityBracket priorityBracket = actionOrder.get(i);
            for (int j = 0; j < priorityBracket.actions.size(); j++) {
                Action actionInBracket = priorityBracket.actions.get(j);
                if (actionInBracket == action) {
                    if (j < priorityBracket.actions.size()-1) {
                        return priorityBracket.actions.get(j+1);
                    } else if (i < actionOrder.size()-1) {
                        for (int k = 1; i+k < actionOrder.size(); k++) {
                            if (!actionOrder.get(i+k).actions.isEmpty()) {
                                return actionOrder.get(i+k).actions.getFirst();
                            }
                        }
                        break;
                    } else {
                        break;
                    }
                }
            }
        }
        return null;
    }

    public static boolean actionIsAfterOther(Action action, Action other) {
        if (action == null || other == null || action == other) {
            return false;
        }

        boolean foundOther = false;

        for (PriorityBracket priorityBracket : actionOrder) {
            for (Action actionInBracket : priorityBracket.actions) {
                if (actionInBracket == action) {
                    if (foundOther) {
                        return true;
                    } else {
                        return false;
                    }
                }
                if (actionInBracket == other && !actionInBracket.move.getTemporaryProperties().contains(TemporaryProperty.Readying)) {
                    foundOther = true;
                }
            }
        }

        return false;
    }

    public static boolean faintCheck(Pokemon pokemon, Move move, boolean sayMessage) {
        if (pokemon != null && pokemon.getCurrentHP() == 0) {
            if (sayMessage) {
                int team = pokemon.getTeam();

                MessageHandler.add("modify_health", "faint", Map.of(
                    "Pokemon", pokemon.getName(true, false)
                ));

                faintedThisTurn.add(pokemon);

                int remaining = 0;
                for (Pokemon teamPokemon : teams.get(team).getTeam()) {
                    if (!faintCheck(teamPokemon, null, false)) {
                        remaining++;
                    }
                }
                teams.get(team).setRemainingPokemon(remaining);

                pokemon.endNonVolatileStatus(false);

                for (Pokemon opponent : getOpposingPokemon(team)) {
                    for (StatusCondition condition : opponent.getVolatileStatusList()) {
                        if (condition.getCauser() == pokemon &&
                            Arrays.asList(condition.getActivation()).contains(StatusActivation.CauserLeaveField)) {
                            condition.activate(opponent, pokemon, null, null, 0, false, StatusActivation.CauserLeaveField);
                        }
                    }
                }

                List<StatusCondition> conditionsToActivate = new ArrayList<>();

                for (StatusCondition condition : pokemon.getVolatileStatusList()) {
                    if (Arrays.asList(condition.getActivation()).contains(StatusActivation.Faint)) {
                        conditionsToActivate.add(condition);
                    }
                }

                pokemon.restoreDefaultValues(true);
                teams.get(pokemon.getTeam()).getActivePokemon()[getSlot(pokemon)] = null;
                reorganizeTargets();
                teams.get(team).setPokemonFaintedThisTurn(true);

                if (!battleOver) {
                    battleOverCheck();
                }

                if (!battleOver) {
                    if (pokemon.getAbility().shouldActivate(AbilityActivation.FaintUser)) {
                        pokemon.getAbility().activate(pokemon, move.getUser(), move, null, null, 0, null, null, null, 0, true, AbilityActivation.FaintUser);
                    }

                    for (StatusCondition condition : conditionsToActivate) {
                        condition.activate(pokemon, move.getUser(), move, null, 0, true, StatusActivation.Faint);
                    }

                    for (Pokemon activePokemon : getAllActivePokemon(pokemon)) {
                        if (!faintCheck(activePokemon, null, false) &&
                            activePokemon.getAbility().shouldActivate(AbilityActivation.AnyFaint)) {
                            activePokemon.getAbility().activate(activePokemon, pokemon, null, null, null, 0, null, null, null, 0, true, AbilityActivation.AnyFaint);
                        }
                    }
                }
            }
            return true;
        }
        return false;
    }

    public static void battleOverCheck() {
        for (Pokemon faintedPokemon : faintedThisTurn) {
            if (teams.get(faintedPokemon.getTeam()).getRemainingPokemon() == 0) {
                losingTeam = faintedPokemon.getTeam();
                battleOver = true;
                return;
            }
        }
    }

    public static boolean battleIsOver() {
        return battleOver;
    }
}