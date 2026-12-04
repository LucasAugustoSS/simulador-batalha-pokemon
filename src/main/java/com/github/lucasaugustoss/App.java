package com.github.lucasaugustoss;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

import com.github.lucasaugustoss.data.classes.Item;
import com.github.lucasaugustoss.data.classes.Move;
import com.github.lucasaugustoss.data.classes.Nature;
import com.github.lucasaugustoss.data.classes.Pokemon;
import com.github.lucasaugustoss.data.objects.Data;
import com.github.lucasaugustoss.data.objects.templates.AbilityTemplate;
import com.github.lucasaugustoss.data.objects.templates.ItemTemplate;
import com.github.lucasaugustoss.data.objects.templates.MoveTemplate;
import com.github.lucasaugustoss.data.objects.templates.PokemonTemplate;
import com.github.lucasaugustoss.data.properties.items.ItemCategory;
import com.github.lucasaugustoss.data.properties.other.BattleFormat;
import com.github.lucasaugustoss.data.properties.stats.StatName;
import com.github.lucasaugustoss.simulator.Battle;

public class App {
    private static final Scanner sc = new Scanner(System.in);

    public static BattleFormat format = null;

    public static List<Pokemon> playerTeam = new ArrayList<>();
    public static List<Pokemon> opposingTeam = new ArrayList<>();

    public static Pokemon playerPokemon = null;
    public static Pokemon opposingPokemon = null;

    public static boolean battleStarted = false;

    public static boolean debug = false;

    public static void main(String[] args) throws Exception {
        Data.get();

        System.out.println("- Format -\n");

        System.out.println("1. Singles");
        System.out.println("2. Doubles");

        int option;
        do {
            System.out.println();
            option = readOption("> ");
            switch (option) {
                case 1:
                    format = BattleFormat.Singles;
                    break;

                case 2:
                    format = BattleFormat.Doubles;
                    break;

                default:
                    System.out.println("!- There is no option with this number -!");
                    break;
            }
        } while (option < 1 || option > 2);

        System.out.println("\n- Your Team -\n");

        playerTeam = teamBuilder(0);

        System.out.println("\n-------------------------\n");

        System.out.println("Opponent's Team:\n");

        opposingTeam = teamBuilder(1);

        System.out.println("\n-------------------------\n");
        System.out.println("- Your Pokémon -");
        System.out.println("\n-------------------------\n");
        for (Pokemon pokemon : playerTeam) {
            if (pokemon != null) {
                pokemonBuilder(pokemon);
            }
        }
        System.out.println("\n-------------------------\n");
        System.out.println("\n-------------------------\n");
        System.out.println("- Opponent's Pokémon -");
        System.out.println("\n-------------------------\n");
        for (Pokemon pokemon : opposingTeam) {
            if (pokemon != null) {
                pokemonBuilder(pokemon);
            }
        }

        for (Pokemon pokemon : playerTeam) {
            if (pokemon != null) {
                pokemon.setDefaultValues();
            }
        }
        for (Pokemon pokemon : opposingTeam) {
            if (pokemon != null) {
                pokemon.setDefaultValues();
            }
        }

        System.out.println("\n");

        battleStarted = true;
        Battle.start(playerTeam, opposingTeam, format);

        sc.close();
    }

    private static List<Pokemon> teamBuilder(int teamNumber) {
        int option;
        int slot = 0;
        List<PokemonTemplate> list = null;

        List<Pokemon> team = new ArrayList<>();

        do {
            System.out.println("0. All Pokémon");
            System.out.println("1. Generation 1");
            System.out.println("2. Generation 2");
            System.out.println("3. Generation 3");
            System.out.println("4. Generation 4");
            System.out.println("5. Generation 5");
            System.out.println("6. Generation 6");
            System.out.println("7. Generation 7");
            System.out.println("8. Generation 8");
            System.out.println("9. Generation 9");
            System.out.println("10. Fakémon");

            do {
                System.out.println("\nGeneration:");
                option = readOption("> ");

                switch (option) {
                    case 0:
                        list = new ArrayList<>(Data.get().getSelectablePokemonList());
                        break;

                    case 1:
                        list = pokemonByGeneration(1);
                        break;

                    case 2:
                        list = pokemonByGeneration(2);
                        break;

                    case 3:
                        list = pokemonByGeneration(3);
                        break;

                    case 4:
                        list = pokemonByGeneration(4);
                        break;

                    case 5:
                        list = pokemonByGeneration(5);
                        break;

                    case 6:
                        list = pokemonByGeneration(6);
                        break;

                    case 7:
                        list = pokemonByGeneration(7);
                        break;

                    case 8:
                        list = pokemonByGeneration(8);
                        break;

                    case 9:
                        list = pokemonByGeneration(9);
                        break;

                    case 10:
                        list = pokemonByGeneration(-1);
                        break;

                    default:
                        System.out.println("!- There is no option with this number -!");
                        break;
                }
            } while (option < 0 || option > 10);

            System.out.println("\n");

            for (int i = 1; i <= list.size(); i++) {
                System.out.println(i + "- " + list.get(i-1).getName());
            }

            do {
                System.out.println("\nTeam:");
                for (int i = 1; i <= 6; i++) {
                    if (i-1 < team.size()) {
                        System.out.println(i + ". " + team.get(i-1).getTrueName(false, false));
                    } else {
                        System.out.println(i + ". ");
                    }
                }
                System.out.println(
                    "\n- Insert a maximum of 6 Pokémon -\n" +
                    "(0 to finish, -1 to remove a Pokémon, -2 to return to generation selection)\n"
                );

                do {
                    option = readOption("> ");

                    if (option >= 1 && option <= list.size()) {
                        if (team.size() < 6) {
                            team.add(new Pokemon(list.get(option-1), teamNumber));
                        } else {
                            do {
                                slot = readOption("\nSlot (1-6) (0 to cancel): ");

                                if (slot >= 1 && slot <= 6) {
                                    team.set(slot-1, new Pokemon(list.get(option-1), teamNumber));
                                } else if (slot != 0) {
                                    System.out.println("!- There is no slot with this index -!\n");
                                }
                            } while (slot < 0 || slot > 6);
                        }
                    } else if (option == -1) {
                        int count = 0;
                        int removalSlot;
                        for (Pokemon pokemon : team) {
                            if (count == 0) {
                                System.out.println("\n");
                            }
                            count++;
                            System.out.println(count + ". " + pokemon.getName(false, false));
                        }

                        if (count > 0) {
                            System.out.println();
                            do {
                                removalSlot = readOption("\nPokémon to remove (0 to cancel): ");

                                if (removalSlot < 0 || removalSlot > count) {
                                    System.out.println("!- There is no Pokémon with this index -!\n");
                                }
                            } while (removalSlot < 0 || removalSlot > count);
                        } else {
                            System.out.println("!- There are no Pokémon to remove -!");
                            removalSlot = -1;
                        }

                        if (removalSlot > 0) {
                            team.remove(removalSlot-1);
                        }
                    } else if (option != -2 && option != 0) {
                        System.out.println("!- There is no Pokémon with this index -!\n");
                    }
                } while (option < -2 || option > list.size());

                if (option == 0) {
                    if (team.isEmpty()) {
                        System.out.println("!- Your team is empty -!");
                    } else {
                        return team;
                    }
                } else if (option == -1) {
                    slot = 0;
                    for (Pokemon pokemon : team) {
                        System.out.println(pokemon.getName(false, false));
                        slot++;
                    }
                } else if (option != -2) {
                    if (team.size() < 6) {
                        slot++;
                    }
                } else {
                    System.out.println();
                }
                System.out.println();
            } while (option != -2);
        } while (true);
    }

    private static void pokemonBuilder(Pokemon pokemon) {
        int option;
        boolean canConfirm;

        do {
            canConfirm = true;

            System.out.println("\n-------------------------\n");
            System.out.println("- Build the Pokémon -\n");
            System.out.println(pokemon.getTrueNameAndForm(false, false));
            System.out.print("Type: " + pokemon.getType(0).getName());
            if (!pokemon.getType(1).compare(Data.get().getType("typeless"))) {
                System.out.print("/" + pokemon.getType(1).getName());
            }
            System.out.println("\n");

            System.out.println("1. Level");
            System.out.println("- " + pokemon.getLevel() + "\n");

            System.out.println("2. Gender");
            System.out.println("- " + pokemon.getGender() + "\n");

            System.out.println("3. Form");
            System.out.println("- " + ((pokemon.getForm() != null && !pokemon.getForm().isBlank()) ? pokemon.getForm() : "Normal") + "\n");

            System.out.println("4. Ability");
            System.out.println("- " + pokemon.getAbility().getName() + "\n");

            System.out.println("5. Item");
            System.out.println("- " + pokemon.getItem().getName() + "\n");

            System.out.println("6. Moves");
            System.out.println("- " + (pokemon.getTrueMoves()[0] != null ? pokemon.getTrueMoves()[0].getTrueName() : "[None]"));
            System.out.println("- " + (pokemon.getTrueMoves()[1] != null ? pokemon.getTrueMoves()[1].getTrueName() : "[None]"));
            System.out.println("- " + (pokemon.getTrueMoves()[2] != null ? pokemon.getTrueMoves()[2].getTrueName() : "[None]"));
            System.out.println("- " + (pokemon.getTrueMoves()[3] != null ? pokemon.getTrueMoves()[3].getTrueName() : "[None]") + "\n");

            System.out.println("7. IVs");
            System.out.println("- " +
                pokemon.getIV(StatName.HP) + " HP | " +
                pokemon.getIV(StatName.Atk) + " Attack | " +
                pokemon.getIV(StatName.Def) + " Defense | " +
                pokemon.getIV(StatName.SpA) + " Sp. Atk | " +
                pokemon.getIV(StatName.SpD) + " Sp. Def | " +
                pokemon.getIV(StatName.Spe) + " Speed\n"
            );

            System.out.println("8. EVs");
            System.out.println("- " +
                pokemon.getEV(StatName.HP) + " HP | " +
                pokemon.getEV(StatName.Atk) + " Attack | " +
                pokemon.getEV(StatName.Def) + " Defense | " +
                pokemon.getEV(StatName.SpA) + " Sp. Atk | " +
                pokemon.getEV(StatName.SpD) + " Sp. Def | " +
                pokemon.getEV(StatName.Spe) + " Speed\n"
            );

            System.out.println("9. Nature");
            System.out.println("- " + pokemon.getNature().getName() + "\n");

            System.out.println("0. Confirm");

            System.out.println("\n.  .  .  .  .  .  .  .  .\n");

            option = readOption("> ");

            int count;

            switch (option) {
                case 1:
                    int level;

                    do {
                        level = readOption("\n" + pokemon.getTrueName(false, false) + "'s level (0 to cancel): ");
                        if (level < 0 || level > 100) {
                            System.out.println("!- A Pokémon's level must be between 1 and 100 -!\n");
                        }
                    } while (level < 0 || level > 100);

                    if (level != 0) {
                        pokemon.setLevel(level);
                    }
                    break;

                case 2:
                    if (pokemon.getGenderRatio()[0] == 100 ||
                        pokemon.getGenderRatio()[1] == 100 ||
                        pokemon.getGender().equals("Unknown")) {
                        System.out.println("\n!- " + pokemon.getTrueName(false, false) + "'s gender can only be " + pokemon.getGender() + " -!");
                    } else {
                        int gender;

                        System.out.println("\n" + pokemon.getTrueName(false, false) + "'s possible genders:\n");
                        System.out.println("1. Male");
                        System.out.println("2. Female");

                        do {
                            gender = readOption("\nGender (0 to cancel): ");
                            if (gender < 0 || gender > 2) {
                                System.out.println("!- There is no gender with this index -!\n");
                            }
                        } while (gender < 0 || gender > 2);

                        if (gender != 0) {
                            pokemon.setGender(gender);
                        }
                    }
                    break;

                case 3:
                    boolean onlyChangeableForm = true;
                    for (PokemonTemplate form : pokemon.getForms()) {
                        if (!form.formChangeIsInBattle() &&
                            !form.compareWithForm(pokemon)) {
                            onlyChangeableForm = false;
                            break;
                        }
                    }

                    if (pokemon.getForms().length == 0) {
                        System.out.println("\n!- " + pokemon.getTrueName(false, false) + " has no alternate forms -!");
                    } else if (onlyChangeableForm) {
                        System.out.println("\n!- " + pokemon.getTrueName(false, false) + " can only change form in battle -!");
                    } else {
                        count = 0;
                        System.out.println("\n" + pokemon.getTrueName(false, false) + "'s forms:\n");

                        List<PokemonTemplate> forms = new ArrayList<>();
                        for (PokemonTemplate form : pokemon.getForms()) {
                            if (!form.formChangeIsInBattle()) {
                                count++;
                                System.out.println(count + ". " + form.getForm());
                                forms.add(form);
                            }
                        }

                        int chosenForm;

                        do {
                            chosenForm = readOption("\nForm (0 to cancel): ");
                            if (chosenForm < 0 || chosenForm > count) {
                                System.out.println("!- There is no form with this index -!\n");
                            }
                        } while (chosenForm < 0 || chosenForm > count);

                        if (chosenForm != 0) {
                            boolean keepItem = false;
                            if (pokemon.getItemsNeededForForm().length == 0 &&
                                forms.get(chosenForm-1).getItemsNeededForForm().length == 0) {
                                keepItem = true;
                            }
                            for (ItemTemplate item : forms.get(chosenForm-1).getItemsNeededForForm()) {
                                if (pokemon.needsItemForForm(item)) {
                                    keepItem = true;
                                    break;
                                }
                            }
                            if (pokemon.getItem() != null && !keepItem) {
                                pokemon.setItem(new Item(Data.get().getItem("none"), pokemon));
                            }

                            if (pokemon.getMoveNeededForForm() != forms.get(chosenForm-1).getMoveNeededForForm()) {
                                for (int i = 0; i < pokemon.getTrueMoves().length; i++) {
                                    Move move = pokemon.getTrueMoves()[i];
                                    if (move != null &&
                                        pokemon.getMoveNeededForForm() != null &&
                                        pokemon.getMoveNeededForForm().compareTrue(move)) {
                                        pokemon.setMove(null, i);
                                        break;
                                    }
                                }
                            }

                            boolean cantMoveSlotsFull = true;
                            for (Move move : pokemon.getTrueMoves()) {
                                if (move == null) {
                                    cantMoveSlotsFull = false;
                                    break;
                                }
                            }
                            if (cantMoveSlotsFull) {
                                System.out.println("!- " + pokemon.getName(false, false) + " needs " + forms.get(chosenForm-1).getMoveNeededForForm().getName() + " to change form, but it already has 4 moves -!\n");
                                break;
                            }

                            pokemon.changeForm(forms.get(chosenForm-1).getForm());

                            if (pokemon.getItemsNeededForForm().length != 0) {
                                pokemon.setItem(new Item(pokemon.getItemsNeededForForm()[0], pokemon));
                            }

                            if (pokemon.getGenderRatio()[0] == 100) {
                                pokemon.setGender(1);
                            } else if (pokemon.getGenderRatio()[1] == 100) {
                                pokemon.setGender(2);
                            }

                            Move[] newMoveList = new Move[pokemon.getTrueMoves().length];
                            int j = 0;
                            for (Move move : pokemon.getTrueMoves()) {
                                if (move != null) {
                                    for (MoveTemplate learnableMove : pokemon.getMoveList()) {
                                        if (move.compare(learnableMove)) {
                                            newMoveList[j] = move;
                                            j++;
                                            break;
                                        }
                                    }
                                }
                            }
                            if (pokemon.getMoveNeededForForm() != null) {
                                for (int i = 0; i < newMoveList.length; i++) {
                                    Move move = newMoveList[i];

                                    if (move == null) {
                                        newMoveList[i] = new Move(pokemon.getMoveNeededForForm(), pokemon);
                                        break;
                                    }
                                }
                            }
                            pokemon.setMoves(newMoveList);
                        }
                    }
                    break;

                case 4:
                    count = 0;
                    System.out.println("\n" + pokemon.getTrueName(false, false) + "'s abilities:\n");
                    for (AbilityTemplate ability : pokemon.getAbilityList()) {
                        count++;
                        System.out.println(count + ". " + ability.getName());
                    }

                    int chosenAbility;

                    do {
                        chosenAbility = readOption("\nAbility (0 to cancel): ");
                        if (chosenAbility < 0 || chosenAbility > count) {
                            System.out.println("!- There is no ability with this index -!\n");
                        }
                    } while (chosenAbility < 0 || chosenAbility > count);

                    if (chosenAbility != 0) {
                        pokemon.setAbility(pokemon.getAbilityList()[chosenAbility-1], false, null);
                    }
                    break;

                case 5:
                    count = 0;
                    System.out.println("\nHeld items:\n");

                    System.out.println("1. Berries");
                    System.out.println("2. Form-Changing");
                    System.out.println("3. Mega Stones");
                    System.out.println("4. Stat-Enhancing");
                    System.out.println("5. Type-Enhancing");
                    System.out.println("6. Z-Crystals");
                    System.out.println("7. Others");
                    System.out.println("8. Signature");
                    System.out.println("9. All Items");

                    int itemType = 0;
                    do {
                        itemType = readOption("\nItem Type (0 to cancel) (-1 to remove item): ");

                        if (itemType < -1 || itemType > 10) {
                            System.out.println("!- There is no type with this index -!\n");
                        }
                    } while (itemType < -1 || itemType > 10);

                    if (itemType == 0) {
                        break;
                    }

                    boolean remove = itemType == -1;

                    List<ItemTemplate> list = new ArrayList<>();
                    switch (itemType) {
                        case 1:
                            list = itemsByCategory(ItemCategory.Berry);
                            break;

                        case 2:
                            list = itemsByCategory(ItemCategory.FormChanging);
                            break;

                        case 3:
                            list = itemsByCategory(ItemCategory.MegaStone);
                            break;

                        case 4:
                            list = itemsByCategory(ItemCategory.StatEnhancing);
                            break;

                        case 5:
                            list = itemsByCategory(ItemCategory.TypeEnhancing);
                            break;

                        case 6:
                            list = itemsByCategory(ItemCategory.ZCrystal);
                            break;

                        case 7:
                            list = itemsByCategory(ItemCategory.Other);
                            break;

                        case 8:
                            list = new ArrayList<>(Data.get().getSignatureItemList());
                            break;

                        case 9:
                            list = new ArrayList<>(Data.get().getOrderedItemList());
                            break;

                        default:
                            break;
                    }

                    if (!remove) {
                        System.out.println();
                        for (ItemTemplate item : list) {
                            count++;
                            System.out.println(count + ". " + item.getName());
                        }

                        int chosenItem;

                        do {
                            chosenItem = readOption("\nItem (0 to cancel) (-1 to remove): ");
                            if (chosenItem < -1 || chosenItem > count) {
                                System.out.println("!- There is no item with this index -!\n");
                            }
                        } while (chosenItem < -1 || chosenItem > count);

                        if (chosenItem == 0) {
                            break;
                        }

                        remove = chosenItem == -1;

                        if (!remove) {
                            pokemon.setItem(new Item(list.get(chosenItem-1), pokemon));

                            for (PokemonTemplate form : pokemon.getForms()) {
                                if (!form.formChangeIsInBattle() &&
                                    form.needsItemForForm(list.get(chosenItem-1)) &&
                                    !form.compareWithForm(pokemon)) {
                                    pokemon.changeForm(form.getForm());
                                    System.out.println("\n- " + pokemon.getName(false, false) + "'s form changed to " + pokemon.getForm() + " -");
                                    break;
                                }
                            }

                            if (pokemon.getItemsNeededForForm().length != 0 &&
                                !pokemon.needsItemForForm(list.get(chosenItem-1))) {
                                pokemon.changeForm(pokemon.getBaseForm().getForm());
                                System.out.println("\n- " + pokemon.getName(false, false) + "'s form changed to " + pokemon.getForm() + " -");
                            }
                        }
                    }

                    if (remove) {
                        if (!pokemon.getItem().compare(Data.get().getItem("none"))) {
                            pokemon.setItem(new Item(Data.get().getItem("none"), pokemon));

                            if (!pokemon.formChangeIsInBattle()) {
                                if (pokemon.getItemsNeededForForm().length != 0) {
                                    pokemon.changeForm(pokemon.getBaseForm().getForm());
                                    System.out.println("\n- " + pokemon.getName(false, false) + "'s form changed to " + pokemon.getForm() + " -");
                                }
                            }
                        } else {
                            System.out.println("!- " + pokemon.getTrueName(false, false) + " has no item to remove -!");
                        }
                    }
                    break;

                case 6:
                    count = 0;
                    System.out.println("\n" + pokemon.getTrueName(false, false) + "'s moves:\n");
                    for (MoveTemplate move : pokemon.getMoveList()) {
                        count++;
                        System.out.println(count + ". " + move.getName());
                        System.out.println("Type: " + move.getType().getName());
                        System.out.println("Category: " + move.getCategory());
                        System.out.print("Power: " );
                        if (move.getPower() != 0) {
                            System.out.println((int) Math.floor(move.getPower()));
                        } else {
                            System.out.println("-");
                        }
                        System.out.print("Accuracy: ");
                        if (move.getAccuracy() > 0) {
                            System.out.println(move.getAccuracy());
                        } else {
                            System.out.println("-");
                        }
                        System.out.println("PP: " + move.getPP() + "\n");
                    }

                    int chosenMove;
                    boolean moveAlreadyChosen;

                    do {
                        chosenMove = readOption("\nMove (0 to cancel) (-1 to remove): ");
                        moveAlreadyChosen = false;

                        if (chosenMove < -1 || chosenMove > count) {
                            System.out.println("!- There is no move with this index -!\n");
                        } else if (chosenMove > 0) {
                            for (Move move : pokemon.getTrueMoves()) {
                                if (move != null &&
                                    move.compare(pokemon.getMoveList()[chosenMove-1])) {
                                    System.out.println("!- " + pokemon.getTrueName(false, false) + " already knows this move -!\n");
                                    moveAlreadyChosen = true;
                                }
                            }
                        }
                    } while (chosenMove < -1 || chosenMove > count || moveAlreadyChosen);

                    if (chosenMove != 0) {
                        int slot = 1;

                        if (chosenMove != -1) {
                            if (pokemon.getTrueMoves()[3] == null) {
                                while (pokemon.getTrueMoves()[slot-1] != null) {
                                    slot++;
                                }
                            } else {
                                do {
                                    slot = readOption("\nSlot (1-4) (0 to cancel): ");
                                    if (slot < 0 || slot > 4) {
                                        System.out.println("!- The chosen move slot must be between 1 and 4 -!\n");
                                    }
                                } while (slot < 0 || slot > 4);
                            }
                        } else {
                            count = 0;
                            for (Move move : pokemon.getTrueMoves()) {
                                if (move != null) {
                                    if (count == 0) {
                                        System.out.println("\n");
                                    }
                                    count++;
                                    System.out.println(count + ". " + move.getTrueName());
                                }
                            }

                            if (count > 0) {
                                System.out.println();
                                do {
                                    slot = readOption("\nMove to remove (0 to cancel): ");

                                    if (slot < 0 || slot > count) {
                                        System.out.println("!- There is no move with this index -!\n");
                                    }
                                } while (slot < 0 || slot > count);
                            } else {
                                System.out.println("!- " + pokemon.getTrueName(false, false) + " has no moves to remove -!");
                                slot = 0;
                            }
                        }

                        if (slot != 0) {
                            if (chosenMove != -1) {
                                pokemon.setMove(new Move(pokemon.getMoveList()[chosenMove-1], pokemon), slot-1);

                                for (PokemonTemplate form : pokemon.getForms()) {
                                    if (!form.formChangeIsInBattle() &&
                                        form.getMoveNeededForForm() != null &&
                                        form.getMoveNeededForForm().compare(pokemon.getMoveList()[chosenMove-1])) {
                                        pokemon.changeForm(form.getForm());
                                        System.out.println("\n- " + pokemon.getName(false, false) + "'s form changed to " + pokemon.getForm() + " -");
                                        break;
                                    }
                                }

                                if (pokemon.getMoveNeededForForm() != null) {
                                    boolean neededMoveRemoved = true;
                                    for (Move move : pokemon.getTrueMoves()) {
                                        if (move != null && move.compare(pokemon.getMoveNeededForForm())) {
                                            neededMoveRemoved = false;
                                        }
                                    }
                                    if (neededMoveRemoved) {
                                        pokemon.changeForm(pokemon.getBaseForm().getForm());
                                        System.out.println("\n- " + pokemon.getName(false, false) + "'s form changed to " + pokemon.getForm() + " -");
                                    }
                                }
                            } else {
                                if (pokemon.getMoveNeededForForm() != null &&
                                    pokemon.getMoveNeededForForm().compareTrue(pokemon.getTrueMoves()[slot-1])) {
                                    pokemon.changeForm(pokemon.getBaseForm().getForm());
                                    System.out.println("\n- " + pokemon.getName(false, false) + "'s form changed to " + pokemon.getForm() + " -");
                                }

                                pokemon.setMove(null, slot-1);
                                Move[] reorderedMoves = new Move[4];
                                int reorderedCount = 0;
                                for (Move move : pokemon.getTrueMoves()) {
                                    if (move != null) {
                                        reorderedMoves[reorderedCount] = move;
                                        reorderedCount++;
                                    }
                                }
                                pokemon.setMoves(reorderedMoves);
                            }
                        }
                    }
                    break;

                case 7:
                    System.out.println("\n1. HP");
                    System.out.println("2. Attack");
                    System.out.println("3. Defense");
                    System.out.println("4. Special Attack");
                    System.out.println("5. Special Defense");
                    System.out.println("6. Speed");

                    int ivStat = 0;
                    do {
                        ivStat = readOption("\nStat (0 to cancel): ");

                        if (ivStat < 0 || ivStat > 6) {
                            System.out.println("!- There is no stat with this index -!\n");
                        }
                    } while (ivStat < 0 || ivStat > 6);

                    if (ivStat != 0) {
                        int ivValue = readOption("\nValue: ");

                        switch (ivStat) {
                            case 1:
                                pokemon.setIV(StatName.HP, ivValue);
                                break;

                            case 2:
                                pokemon.setIV(StatName.Atk, ivValue);
                                break;

                            case 3:
                                pokemon.setIV(StatName.Def, ivValue);
                                break;

                            case 4:
                                pokemon.setIV(StatName.SpA, ivValue);
                                break;

                            case 5:
                                pokemon.setIV(StatName.SpD, ivValue);
                                break;

                            case 6:
                                pokemon.setIV(StatName.Spe, ivValue);
                                break;

                            default:
                                break;
                        }
                    }

                    break;

                case 8:
                    System.out.println("\n1. HP");
                    System.out.println("2. Attack");
                    System.out.println("3. Defense");
                    System.out.println("4. Special Attack");
                    System.out.println("5. Special Defense");
                    System.out.println("6. Speed");

                    int evStat = 0;
                    do {
                        evStat = readOption("\nStat (0 to cancel): ");

                        if (evStat < 0 || evStat > 6) {
                            System.out.println("!- There is no stat with this index -!\n");
                        }
                    } while (evStat < 0 || evStat > 6);

                    if (evStat != 0) {
                        int evValue = readOption("\nValue: ");

                        switch (evStat) {
                            case 1:
                                pokemon.setEV(StatName.HP, evValue);
                                break;

                            case 2:
                                pokemon.setEV(StatName.Atk, evValue);
                                break;

                            case 3:
                                pokemon.setEV(StatName.Def, evValue);
                                break;

                            case 4:
                                pokemon.setEV(StatName.SpA, evValue);
                                break;

                            case 5:
                                pokemon.setEV(StatName.SpD, evValue);
                                break;

                            case 6:
                                pokemon.setEV(StatName.Spe, evValue);
                                break;

                            default:
                                break;
                        }
                    }

                    break;

                case 9:
                    count = 0;
                    System.out.println("\nNatures:\n");
                    for (Nature nature : Data.get().getOrderedNatureList()) {
                        count++;
                        System.out.print(count + ". " + nature.getName() + "  ");
                        for (int i = 11; i > (count + ". " + nature.getName()).length(); i--) {
                            System.out.print(".");
                        }

                        System.out.println("...  + " + nature.getBoostedStat().getName() + "  - " + nature.getReducedStat().getName());
                    }

                    int chosenNature;

                    do {
                        chosenNature = readOption("\nNature (0 to cancel): ");
                        if (chosenNature < 0 || chosenNature > count) {
                            System.out.println("!- There is no nature with this index -!\n");
                        }
                    } while (chosenNature < 0 || chosenNature > count);

                    if (chosenNature > 0) {
                        pokemon.setNature(Data.get().getOrderedNatureList().get(chosenNature-1));
                    }
                    break;

                case 0:
                    if (pokemon.getTrueMoves()[0] == null) {
                        System.out.println("\n!- " + pokemon.getTrueName(false, false) + " doesn't know any moves -!");
                        canConfirm = false;
                    }
                    break;

                default:
                    System.out.println("\n!- There is no option with this index -!");
                    break;
            }
        } while (option != 0 || !canConfirm);
    }

    private static List<PokemonTemplate> pokemonByGeneration(int generation) {
        List<PokemonTemplate> genPokemon = new ArrayList<>();

        for (PokemonTemplate pokemon : Data.get().getSelectablePokemonList()) {
            if (pokemon.getGeneration() == generation) {
                genPokemon.add(pokemon);
            }
        }

        return genPokemon;
    }

    private static List<ItemTemplate> itemsByCategory(ItemCategory category) {
        List<ItemTemplate> categoryItems = new ArrayList<>();

        for (ItemTemplate item : Data.get().getOrderedItemList()) {
            if (item.isCategory(category)) {
                categoryItems.add(item);
            }
        }

        return categoryItems;
    }

    public static int readOption(String prompt) {
        while (true) {
            System.out.print(prompt);
            String option = sc.nextLine();

            try {
                if (!option.equals("debug")) {
                    return Integer.parseInt(option);
                } else {
                    if (!debug) {
                        System.out.println("\n--- Debug Mode active ---\n");
                        debug = true;
                    } else {
                        System.out.println("\n--- Debug Mode inactive ---\n");
                        debug = false;
                    }
                }
            } catch (Exception e) {
                System.out.println("\n!- Option must be a number -!\n");
            }
        }
    }
}