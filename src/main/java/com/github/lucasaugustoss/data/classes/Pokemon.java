package com.github.lucasaugustoss.data.classes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.github.lucasaugustoss.App;
import com.github.lucasaugustoss.data.activationConditions.AbilityActivation;
import com.github.lucasaugustoss.data.activationConditions.ItemActivation;
import com.github.lucasaugustoss.data.messages.Message;
import com.github.lucasaugustoss.data.objects.Data;
import com.github.lucasaugustoss.data.objects.effects.MoveEffect;
import com.github.lucasaugustoss.data.objects.templates.AbilityTemplate;
import com.github.lucasaugustoss.data.objects.templates.ItemTemplate;
import com.github.lucasaugustoss.data.objects.templates.MoveTemplate;
import com.github.lucasaugustoss.data.objects.templates.PokemonTemplate;
import com.github.lucasaugustoss.data.objects.templates.StatusConditionTemplate;
import com.github.lucasaugustoss.data.objects.templates.TypeTemplate;
import com.github.lucasaugustoss.data.properties.moves.InherentProperty;
import com.github.lucasaugustoss.data.properties.stats.StatName;
import com.github.lucasaugustoss.simulator.Battle;
import com.github.lucasaugustoss.simulator.actions.Action;
import com.github.lucasaugustoss.simulator.actions.ActionTargetList;

public class Pokemon implements MessagedObject {
    private PokemonTemplate template;

    private String name;
    private String species;
    private String originalSpecies;
    private String form;
    private boolean formChangeInBattle;
    private boolean resetFormOnSwitch;
    private int generation;
    private Type[] types;
    private double[] genderRatio;
    private String gender;
    private double weight;
    private Ability ability;
    private AbilityTemplate[] abilityList;
    private Move[] moves;
    private MoveTemplate[] moveList;
    private PokemonTemplate baseForm;
    private ItemTemplate[] itemsNeededForForm;
    private MoveTemplate moveNeededForForm;
    private PokemonTemplate[] forms;
    private boolean transformed;
    private Pokemon pokemonTransformedInto;
    private PokemonTemplate[] evolutions;
    private Item item;
    private int level;
    private int baseHP, baseAtk, baseDef, baseSpA, baseSpD, baseSpe;
    private int HP;
    private Stat Atk, Def, SpA, SpD, Spe, Acc, Eva;
    private int ivHP, ivAtk, ivDef, ivSpA, ivSpD, ivSpe;
    private int evHP, evAtk, evDef, evSpA, evSpD, evSpe;
    private Nature nature;
    private int currentHP;
    private StatusCondition nonVolatileStatus;
    private List<StatusCondition> volatileStatus;
    private int team;
    private int battleAction;
    private Action currentAction;
    private Move lastUsedMove;
    private Move readiedMove;
    private ActionTargetList readiedMoveTarget;
    private Item consumedItem;
    private boolean itemConsumedThisTurn;
    private int turnsOnField;
    private int damageDealt;
    private int consecutiveProtections;
    private boolean damagedThisTurn;
    private List<Pokemon> damagers;
    private boolean currentMoveFailed;
    private boolean lastMoveFailed;
    private boolean justSwitchedIn;

    private Map<String, Object> defaultValues;

    private Message messages;

    private boolean dummy;

    public Pokemon(PokemonTemplate template, int team) { // create
        this.template = template;
        this.name = template.getName();
        this.species = template.getName();
        this.originalSpecies = template.getName();
        this.form = template.getForm();
        this.formChangeInBattle = template.formChangeIsInBattle();
        this.resetFormOnSwitch = template.formResetsOnSwitch();
        this.generation = template.getGeneration();
        this.types = new Type[] {new Type(template.getTypes()[0], this), new Type(template.getTypes()[1], this), new Type(Data.get().getType("typeless"), this)};
        this.ability = new Ability(template.getAbilityList()[0], false, this);
        this.abilityList = template.getAbilityList();
        this.moves = new Move[4];
        this.moveList = template.getLearnset();
        this.baseForm = template.getBaseForm();
        this.itemsNeededForForm = template.getItemsNeededForForm();
        this.moveNeededForForm = template.getMoveNeededForForm();
        this.forms = template.getForms();
        this.evolutions = template.getEvolutions();
        this.item = new Item(Data.get().getItem("none"), this);
        this.consumedItem = new Item(Data.get().getItem("none"), this);

        this.level = 100;
        this.genderRatio = template.getGenderRatio();

        double ratio = genderRatio[0] + genderRatio[1];
        if (ratio == 0) {
            gender = "Unknown";
        } else {
            if (genderRatio[0] + genderRatio[1] != 100) {
                double newM = genderRatio[0]/ratio * 100;
                double newF = genderRatio[1]/ratio * 100;

                genderRatio[0] = newM;
                genderRatio[1] = newF;
            }

            gender = Math.random()*100 < genderRatio[0] ? "Male" : "Female";
        }

        this.weight = template.getWeight();

        this.baseHP = template.getBaseHP();
        this.baseAtk = template.getBaseAtk();
        this.baseDef = template.getBaseDef();
        this.baseSpA = template.getBaseSpA();
        this.baseSpD = template.getBaseSpD();
        this.baseSpe = template.getBaseSpe();

        this.ivHP = 31;
        this.ivAtk = 31;
        this.ivDef = 31;
        this.ivSpA = 31;
        this.ivSpD = 31;
        this.ivSpe = 31;

        this.nature = Data.get().getNature("hardy");

        this.HP = !compare(Data.get().getPokemon("shedinja"), true) ?
            (int) Math.floor(0.01*(2 * baseHP + ivHP + Math.floor(0.25 * evHP) )*level) + level + 10 :
            1;

        int valueAtk = (int) ((Math.floor(0.01*(2 * baseAtk + ivAtk + Math.floor(0.25 * evAtk))*level) + 5) * nature.multiplier(Atk));
        int valueDef = (int) ((Math.floor(0.01*(2 * baseDef + ivDef + Math.floor(0.25 * evDef))*level) + 5) * nature.multiplier(Def));
        int valueSpA = (int) ((Math.floor(0.01*(2 * baseSpA + ivSpA + Math.floor(0.25 * evSpA))*level) + 5) * nature.multiplier(SpA));
        int valueSpD = (int) ((Math.floor(0.01*(2 * baseSpD + ivSpD + Math.floor(0.25 * evSpD))*level) + 5) * nature.multiplier(SpD));
        int valueSpe = (int) ((Math.floor(0.01*(2 * baseSpe + ivSpe + Math.floor(0.25 * evSpe))*level) + 5) * nature.multiplier(Spe));

        this.Atk = new Stat(Data.get().getStat("Atk"), this, valueAtk);
        this.Def = new Stat(Data.get().getStat("Def"), this, valueDef);
        this.SpA = new Stat(Data.get().getStat("SpA"), this, valueSpA);
        this.SpD = new Stat(Data.get().getStat("SpD"), this, valueSpD);
        this.Spe = new Stat(Data.get().getStat("Spe"), this, valueSpe);
        this.Acc = new Stat(Data.get().getStat("Acc"), this, 0);
        this.Eva = new Stat(Data.get().getStat("Eva"), this, 0);

        this.currentHP = HP;

        this.nonVolatileStatus = Data.get().getStatusCondition("none").cause(null, null);
        this.volatileStatus = new ArrayList<>();

        this.team = team;
        this.damagers = new ArrayList<>();

        this.defaultValues = new HashMap<>();
        defaultValues.put("species", species);
        defaultValues.put("type 1", types[0]);
        defaultValues.put("type 2", types[1]);
        defaultValues.put("type 3", types[2]);
        defaultValues.put("gender", gender);
        defaultValues.put("weight", weight);
        defaultValues.put("ability", ability);
        defaultValues.put("move 1", moves[0]);
        defaultValues.put("move 2", moves[1]);
        defaultValues.put("move 3", moves[2]);
        defaultValues.put("move 4", moves[3]);
        defaultValues.put("base atk", baseAtk);
        defaultValues.put("base def", baseDef);
        defaultValues.put("base spa", baseSpA);
        defaultValues.put("base spd", baseSpD);
        defaultValues.put("base spe", baseSpe);
        defaultValues.put("atk", valueAtk);
        defaultValues.put("def", valueDef);
        defaultValues.put("spa", valueSpA);
        defaultValues.put("spd", valueSpD);
        defaultValues.put("spe", valueSpe);

        this.messages = template.getMessages();
    }

    public Pokemon(Pokemon original, int team) { // copy
        this.template = original.template;
        this.name = original.name;
        this.species = original.species;
        this.originalSpecies = original.originalSpecies;
        this.form = original.form;
        this.formChangeInBattle = original.formChangeInBattle;
        this.generation = original.generation;
        this.types = new Type[] {new Type(original.types[0], this), new Type(original.types[1], this), new Type(original.types[2], this)};
        this.ability = new Ability(original.ability, false, this);
        this.abilityList = original.abilityList;
        this.moves = new Move[4];
        this.moveList = original.moveList;
        this.baseForm = original.baseForm;
        this.itemsNeededForForm = original.itemsNeededForForm;
        this.moveNeededForForm = original.moveNeededForForm;
        this.forms = original.forms;
        this.resetFormOnSwitch = original.resetFormOnSwitch;
        this.evolutions = original.evolutions;
        this.item = new Item(Data.get().getItem("none"), this);
        this.consumedItem = new Item(Data.get().getItem("none"), this);

        this.level = 100;
        this.genderRatio = original.genderRatio;
        if (genderRatio[0] == 0 && genderRatio[1] == 0) {
            gender = "Unknown";
        } else if (genderRatio[0] < genderRatio[1]) {
            gender = "Female";
        } else {
            gender = "Male";
        }
        this.weight = original.weight;

        this.baseHP = original.baseHP;
        this.baseAtk = original.baseAtk;
        this.baseDef = original.baseDef;
        this.baseSpA = original.baseSpA;
        this.baseSpD = original.baseSpD;
        this.baseSpe = original.baseSpe;

        this.ivHP = 31;
        this.ivAtk = 31;
        this.ivDef = 31;
        this.ivSpA = 31;
        this.ivSpD = 31;
        this.ivSpe = 31;

        this.nature = Data.get().getNature("hardy");

        this.HP = !compare(Data.get().getPokemon("shedinja"), true) ?
            (int) Math.floor(0.01*(2 * baseHP + ivHP + Math.floor(0.25 * evHP) )*level) + level + 10 :
            1;

        int valueAtk = (int) ((Math.floor(0.01*(2 * baseAtk + ivAtk + Math.floor(0.25 * evAtk))*level) + 5) * nature.multiplier(Atk));
        int valueDef = (int) ((Math.floor(0.01*(2 * baseDef + ivDef + Math.floor(0.25 * evDef))*level) + 5) * nature.multiplier(Def));
        int valueSpA = (int) ((Math.floor(0.01*(2 * baseSpA + ivSpA + Math.floor(0.25 * evSpA))*level) + 5) * nature.multiplier(SpA));
        int valueSpD = (int) ((Math.floor(0.01*(2 * baseSpD + ivSpD + Math.floor(0.25 * evSpD))*level) + 5) * nature.multiplier(SpD));
        int valueSpe = (int) ((Math.floor(0.01*(2 * baseSpe + ivSpe + Math.floor(0.25 * evSpe))*level) + 5) * nature.multiplier(Spe));

        this.Atk = new Stat(Data.get().getStat("Atk"), this, valueAtk);
        this.Def = new Stat(Data.get().getStat("Def"), this, valueDef);
        this.SpA = new Stat(Data.get().getStat("SpA"), this, valueSpA);
        this.SpD = new Stat(Data.get().getStat("SpD"), this, valueSpD);
        this.Spe = new Stat(Data.get().getStat("Spe"), this, valueSpe);
        this.Acc = new Stat(Data.get().getStat("Acc"), this, 0);
        this.Eva = new Stat(Data.get().getStat("Eva"), this, 0);

        this.currentHP = HP;

        this.nonVolatileStatus = Data.get().getStatusCondition("none").cause(null, null);
        this.volatileStatus = new ArrayList<>();

        this.team = team;
        this.damagers = new ArrayList<>();

        this.defaultValues = new HashMap<>();

        this.messages = original.messages;
    }

    public Pokemon(Pokemon original, boolean dummy) { // dummy
        this.template = original.template;
        this.name = original.name;
        this.species = original.species;
        this.originalSpecies = original.originalSpecies;
        this.form = original.form;
        this.types = new Type[] {
            new Type(original.types[0], this, original.types[0].isSuppressed()),
            new Type(original.types[1], this, original.types[1].isSuppressed()),
            new Type(original.types[2], this, original.types[2].isSuppressed())
        };
        this.ability = new Ability(original.ability, original.ability.isActive(), this);
        this.item = new Item(original.item, this);

        this.level = original.level;
        this.genderRatio = original.genderRatio;
        this.gender = original.gender;

        this.HP = original.HP;
        this.Atk = new Stat(original.Atk, this, original.Atk.getValue(), original.Atk.getStages(null, null));
        this.Def = new Stat(original.Def, this, original.Def.getValue(), original.Def.getStages(null, null));
        this.SpA = new Stat(original.SpA, this, original.SpA.getValue(), original.SpA.getStages(null, null));
        this.SpD = new Stat(original.SpD, this, original.SpD.getValue(), original.SpD.getStages(null, null));
        this.Spe = new Stat(original.Spe, this, original.Spe.getValue(), original.Spe.getStages(null, null));
        this.Acc = new Stat(original.Acc, this, original.Acc.getValue(), original.Acc.getStages(null, null));
        this.Eva = new Stat(original.Eva, this, original.Eva.getValue(), original.Eva.getStages(null, null));

        this.currentHP = original.currentHP;

        this.nonVolatileStatus = original.nonVolatileStatus.cause(null, null);
        this.volatileStatus = new ArrayList<>(original.volatileStatus);

        this.team = original.team;
        this.damagers = new ArrayList<>();

        this.dummy = dummy;
    }



    public PokemonTemplate getTemplate() {
        return template;
    }

    public boolean isDummy() {
        return dummy;
    }

    public String getName(boolean hasPrefix, boolean capitalized) {
        Pokemon self = this;
        if (ability.shouldActivate(AbilityActivation.CallUserData)) {
            self = (Pokemon) ability.activate(this, this, null, null, null, 0, null, null, null, 0, true, AbilityActivation.CallUserData);
        }

        return self.getTrueName(hasPrefix, capitalized);
    }

    public String getTrueName(boolean hasPrefix, boolean capitalized) {
        String prefix = "";
        if (hasPrefix && team == 1) {
            if (capitalized) {
                prefix = "The opposing ";
            } else {
                prefix = "the opposing ";
            }
        }

        return prefix + name;
    }

    public String getSpecies() {
        return species;
    }

    public String getOriginalSpecies() {
        return originalSpecies;
    }

    public String getForm() {
        Pokemon self = this;
        if (ability != null &&
            ability.shouldActivate(AbilityActivation.CallUserData)) {
            self = (Pokemon) ability.activate(this, this, null, null, null, 0, null, null, null, 0, true, AbilityActivation.CallUserData);
        }

        return self.getTrueForm();
    }

    public String getTrueForm() {
        return form;
    }

    public String getNameAndForm(boolean hasPrefix, boolean capitalized) {
        Pokemon self = this;
        if (ability.shouldActivate(AbilityActivation.CallUserData)) {
            self = (Pokemon) ability.activate(this, this, null, null, null, 0, null, null, null, 0, true, AbilityActivation.CallUserData);
        }

        if (self.getForm() != null && !self.getForm().isEmpty()) {
            return self.getName(hasPrefix, capitalized) + " (" + self.getForm() + ")";
        }
        return self.getName(hasPrefix, capitalized);
    }

    public String getTrueNameAndForm(boolean hasPrefix, boolean capitalized) {
        if (form != null && !form.isEmpty()) {
            return getTrueName(hasPrefix, capitalized) + " (" + form + ")";
        }
        return getTrueName(hasPrefix, capitalized);
    }

    public boolean formChangeIsInBattle() {
        return formChangeInBattle;
    }

    public int getGeneration() {
        return generation;
    }

    public PokemonTemplate[] getEvolutions() {
        return evolutions;
    }

    public void setEvolutions(PokemonTemplate[] evolutions) {
        this.evolutions = evolutions;
    }

    public Type[] getTypes() {
        return types;
    }

    public Type getType(int index) {
        return types[index];
    }

    public Type getType(Type type) {
        for (Type userType : types) {
            if (!userType.compare(Data.get().getType("typeless")) &&
                userType.compare(type)) {
                return userType;
            }
        }

        return new Type(Data.get().getType("typeless"), this);
    }

    public Type getType(TypeTemplate type) {
        for (Type userType : types) {
            if (!userType.compare(Data.get().getType("typeless")) &&
                userType.compare(type)) {
                return userType;
            }
        }

        return new Type(Data.get().getType("typeless"), this);
    }

    public boolean hasType(Type type) {
        for (Type userType : types) {
            if (!userType.compare(Data.get().getType("typeless")) &&
                userType.compare(type)) {
                return true;
            }
        }

        return false;
    }

    public boolean hasType(TypeTemplate type) {
        for (Type userType : types) {
            if (!userType.compare(Data.get().getType("typeless")) &&
                userType.compare(type)) {
                return true;
            }
        }

        return false;
    }

    public void setTypes(Type[] types) {
        Type[] newTypes = new Type[3];
        for (int i = 0; i < 3; i++) {
            if (types.length >= (i+1)) {
                newTypes[i] = new Type(types[i], this);
            } else {
                newTypes[i] = new Type(Data.get().getType("typeless"), this);
            }
        }

        this.types = newTypes;
    }

    public void setTypes(TypeTemplate[] types) {
        Type[] newTypes = new Type[3];
        for (int i = 0; i < 3; i++) {
            if (types.length >= (i+1)) {
                newTypes[i] = new Type(types[i], this);
            } else {
                newTypes[i] = new Type(Data.get().getType("typeless"), this);
            }
        }

        this.types = newTypes;
    }

    public void addType(TypeTemplate type) {
        types[2] = new Type(type, this);
    }

    public void removeType(TypeTemplate type) {
        for (int i = 0; i < 3; i++) {
            if (types[i].compare(type)) {
                types[i] = new Type(Data.get().getType("typeless"), this);
            }
        }
    }

    public double[] getGenderRatio() {
        return genderRatio;
    }

    public String getGender() {
        Pokemon self = this;
        if (ability.shouldActivate(AbilityActivation.CallUserData)) {
            self = (Pokemon) ability.activate(this, this, null, null, null, 0, null, null, null, 0, true, AbilityActivation.CallUserData);
        }

        return self.getTrueGender();
    }

    public String getTrueGender() {
        return gender;
    }

    public void setGender(int value) {
        switch (value) {
            case 1:
                this.gender = "Male";
                break;

            case 2:
                this.gender = "Female";
                break;

            default:
                break;
        }
    }

    public double getWeight(Move move) {
        double weight = this.weight;

        if (ability.shouldActivate(move, AbilityActivation.WeightCalc)) {
            weight *= (double) ability.activate(this, null, null, null, null, 0, null, null, null, 0, true, AbilityActivation.WeightCalc);
            weight = Math.floor(weight*10)/10;
        }

        return weight;
    }

    public double getTrueWeight() {
        return weight;
    }

    public void setWeight(double weight) {
        if (weight < 0.1) {
            this.weight = 0.1;
        } else if (weight > 999.9) {
            this.weight = 999.9;
        } else {
            this.weight = weight;
        }
    }

    public Ability getAbility() {
        return ability;
    }

    public void setAbility(AbilityTemplate ability, boolean active, Pokemon opponent) {
        Ability oldAbility = this.ability;
        this.ability = new Ability(ability, active, this);

        if (App.battleStarted &&
            !Battle.battleIsOver()) {
            if (oldAbility.shouldActivate(AbilityActivation.Removed)) {
                oldAbility.activate(this, opponent, null, null, null, 0, null, null, null, 0, true, AbilityActivation.Removed);
            }

            if (getVolatileStatus(Data.get().getStatusCondition("readying_switch")) == null &&
                this.ability.shouldActivate(AbilityActivation.AbilityUpdate)) {
                this.ability.activate(this, opponent, null, null, null, 0, null, null, null, 0, true, AbilityActivation.AbilityUpdate);
            }
        }
    }

    public void setAbility(Ability ability, boolean active) {
        Ability oldAbility = this.ability;
        this.ability = new Ability(ability, active, this);

        if (App.battleStarted &&
            !Battle.battleIsOver()) {
            if (oldAbility.shouldActivate(AbilityActivation.Removed)) {
                oldAbility.activate(this, null, null, null, null, 0, null, null, null, 0, true, AbilityActivation.Removed);
            }

            if (getVolatileStatus(Data.get().getStatusCondition("readying_switch")) == null &&
                this.ability.shouldActivate(AbilityActivation.AbilityUpdate)) {
                this.ability.activate(this, null, null, null, null, 0, null, null, null, 0, true, AbilityActivation.AbilityUpdate);
            }
        }
    }

    public void swapAbilities(Pokemon target) {
        Ability selfOldAbility = ability;
        Ability targetOldAbility = target.ability;

        this.ability = new Ability(target.getAbility(), true, this);
        target.ability = new Ability(selfOldAbility, true, target);

        List<Pokemon> pokemonList = new ArrayList<>(List.of(this, target));

        for (Pokemon pokemon : pokemonList) {
            if (pokemon == this) {
                if (selfOldAbility.shouldActivate(AbilityActivation.Removed)) {
                    selfOldAbility.activate(this, target, null, null, null, 0, null, null, null, 0, true, AbilityActivation.Removed);
                }
            } else {
                if (targetOldAbility.shouldActivate(AbilityActivation.Removed)) {
                    targetOldAbility.activate(target, this, null, null, null, 0, null, null, null, 0, true, AbilityActivation.Removed);
                }
            }
        }

        for (Pokemon pokemon : pokemonList) {
            if (pokemon == this) {
                if (ability.shouldActivate(AbilityActivation.AbilityUpdate)) {
                    ability.activate(this, target, null, null, null, 0, null, null, null, 0, true, AbilityActivation.AbilityUpdate);
                }
            } else {
                if (target.ability.shouldActivate(AbilityActivation.AbilityUpdate)) {
                    target.ability.activate(target, this, null, null, null, 0, null, null, null, 0, true, AbilityActivation.AbilityUpdate);
                }
            }
        }
    }

    public AbilityTemplate[] getAbilityList() {
        return abilityList;
    }

    public Move[] getMoves() {
        if (ability.shouldActivate(AbilityActivation.CallMove)) {
            Move[] newMoves = new Move[4];
            for (int i = 0; i < moves.length; i++) {
                newMoves[i] = (Move) ability.activate(this, null, moves[i], null, null, 0, null, null, null, 0, true, AbilityActivation.CallMove);
            }
            return newMoves;
        }

        return moves;
    }

    public Move[] getTrueMoves() {
        return moves;
    }

    public void setMoves(Move[] moves) {
        Move[] newMoves = new Move[4];
        for (int i = 0; i < 4; i++) {
            if (moves.length >= (i+1) &&
                moves[i] != null) {
                newMoves[i] = new Move(moves[i], this);
            }
        }

        this.moves = newMoves;
    }

    public Move getMove(MoveTemplate chosenMove) {
        for (Move move : moves) {
            if (move != null &&
                move.compare(chosenMove)) {
                return move;
            }
        }
        return null;
    }

    public void setMove(Move move, int slot) {
        this.moves[slot] = move;
    }

    public MoveTemplate[] getMoveList() {
        return moveList;
    }

    public PokemonTemplate getBaseForm() {
        return baseForm;
    }

    public ItemTemplate[] getItemsNeededForForm() {
        return itemsNeededForForm;
    }

    public boolean needsItemForForm(ItemTemplate item) {
        for (ItemTemplate itemNeeded : itemsNeededForForm) {
            if (itemNeeded.compare(item)) {
                return true;
            }
        }
        return false;
    }

    public void setItemsNeededForForm(ItemTemplate[] itemsNeededForForm) {
        this.itemsNeededForForm = itemsNeededForForm;
    }

    public MoveTemplate getMoveNeededForForm() {
        return moveNeededForForm;
    }

    public void setMoveNeededForForm(MoveTemplate moveNeededForForm) {
        this.moveNeededForForm = moveNeededForForm;
    }

    public PokemonTemplate[] getForms() {
        return forms;
    }

    public void setForms(PokemonTemplate[] forms) {
        this.forms = forms;
    }

    public void changeForm(String formName) {
        if (transformed) {
            return;
        }

        if (form.equals(formName)) {
            return;
        }

        PokemonTemplate newForm = null;
        for (PokemonTemplate altForm : forms) {
            if (altForm.getForm().equals(formName)) {
                newForm = altForm;
                break;
            }
        }

        if (newForm == null) {
            return;
        }

        name = newForm.getName();
        form = newForm.getForm();
        types = new Type[] {new Type(newForm.getTypes()[0], this), new Type(newForm.getTypes()[1], this), types[2]};
        genderRatio = newForm.getGenderRatio();
        weight = newForm.getWeight();

        int abilityIndex = 0;
        for (int i = 0; i < abilityList.length; i++) {
            if (abilityList[i].compare(ability)) {
                abilityIndex = i;
                break;
            }
        }
        boolean active = ability.isActive();
        abilityList = newForm.getAbilityList();
        Ability newAbility = newForm.getAbilityList().length > abilityIndex ?
            new Ability(newForm.getAbilityList()[abilityIndex], true, this) :
            new Ability(newForm.getAbilityList()[0], true, this);
        setAbility(newAbility, active);

        moveList = newForm.getLearnset();

        itemsNeededForForm = newForm.getItemsNeededForForm();
        moveNeededForForm = newForm.getMoveNeededForForm();
        forms = newForm.getForms();
        resetFormOnSwitch = newForm.formResetsOnSwitch();
        setBaseHP(newForm.getBaseHP());
        endVolatileStatus(Data.get().getStatusCondition("power_trick"), false);
        for (Stat stat : getStats()) {
            setBaseStat(stat.getNameShort(), newForm.getBaseStat(stat.getNameShort()));
        }

        if (App.battleStarted) {
            setDefaultValues();
        }
    }

    public boolean isTransformed() {
        return transformed;
    }

    public Pokemon getPokemonTransformedInto() {
        return pokemonTransformedInto;
    }

    public boolean transform(Pokemon pokemon, boolean transformTest) {
        if (transformed) {
            return false;
        }

        if (pokemon.transformed) {
            return false;
        }

        if (pokemon.getAbility().compare(Data.get().getAbility("illusion")) &&
            pokemon.getAbility().isActive()) {
            return false;
        }

        if (transformTest) {
            return true;
        }

        setDefaultValues();

        transformed = true;
        pokemonTransformedInto = pokemon;

        species = pokemon.species;
        setTypes(pokemon.types);
        gender = pokemon.gender;
        weight = pokemon.weight;
        setMoves(pokemon.moves);
        for (Move move : moves) {
            if (move != null) {
                move.setPP(5);
                move.setCurrentPP(5);
            }
        }

        endVolatileStatus(Data.get().getStatusCondition("power_trick"), false);
        for (Stat stat : getStats()) {
            setBaseStat(stat.getNameShort(), pokemon.getBaseStat(stat.getNameShort()));
            stat.setStages(pokemon.getStat(stat.getNameShort()).getStages(null, null));
        }

        setAbility(pokemon.ability, true);

        return true;
    }

    public Item getItem() {
        return item;
    }

    public void setItem(Item item) {
        this.item = item;
    }

    public void setItem(ItemTemplate item) {
        this.item = new Item(item, this);
    }

    public void giveItem(Item item) {
        this.item = item;
        item.setHolder(this);

        if (ability.shouldActivate(AbilityActivation.ItemGained)) {
            ability.activate(this, this, null, null, null, 0, null, null, null, 0, true, AbilityActivation.ItemGained);
        }
        if (item.shouldActivate(ItemActivation.Given)) {
            item.activate(this, this, this, null, null, 0, true, ItemActivation.Given);
        }
    }

    public Item takeItem() {
        if (ability.shouldActivate(AbilityActivation.ItemConsumed)) {
            ability.activate(this, this, null, null, null, 0, null, null, null, 0, true, AbilityActivation.ItemConsumed);
        }
        Item takenItem = item;
        item = new Item(Data.get().getItem("none"), this);
        return takenItem;
    }

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
        updateHP();
        for (Stat stat : getStats()) {
            updateStat(stat.getNameShort());
        }
    }

    public int getBaseHP() {
        return baseHP;
    }

    public int getBaseStat(StatName stat) {
        switch (stat) {
            case Atk:
                return baseAtk;

            case Def:
                return baseDef;

            case SpA:
                return baseSpA;

            case SpD:
                return baseSpD;

            case Spe:
                return baseSpe;

            default:
                return 0;
        }
    }

    public void setBaseHP(int value) {
        baseHP = value;
        updateHP();
    }

    public void setBaseStat(StatName stat, int value) {
        switch (stat) {
            case Atk:
                baseAtk = value;
                updateAtk();
                break;

            case Def:
                baseDef = value;
                updateDef();
                break;

            case SpA:
                baseSpA = value;
                updateSpA();
                break;

            case SpD:
                baseSpD = value;
                updateSpD();
                break;

            case Spe:
                baseSpe = value;
                updateSpe();
                break;

            default:
                break;
        }
    }

    public int getHP() {
        return HP;
    }

    public Stat getStat(StatName stat) {
        switch (stat) {
            case Atk:
                return Atk;

            case Def:
                return Def;

            case SpA:
                return SpA;

            case SpD:
                return SpD;

            case Spe:
                return Spe;

            case Acc:
                return Acc;

            case Eva:
                return Eva;

            default:
                return null;
        }
    }

    public Stat[] getStats() {
        return new Stat[] {Atk, Def, SpA, SpD, Spe, Acc, Eva};
    }

    public int getIV(StatName stat) {
        switch (stat) {
            case HP:
                return ivHP;

            case Atk:
                return ivAtk;

            case Def:
                return ivDef;

            case SpA:
                return ivSpA;

            case SpD:
                return ivSpD;

            case Spe:
                return ivSpe;

            default:
                return 0;
        }
    }

    public int getEV(StatName stat) {
        switch (stat) {
            case HP:
                return evHP;

            case Atk:
                return evAtk;

            case Def:
                return evDef;

            case SpA:
                return evSpA;

            case SpD:
                return evSpD;

            case Spe:
                return evSpe;

            default:
                return 0;
        }
    }

    public void setIV(StatName stat, int value) {
        if (value < 0) {
            System.out.println("!- The minimum value for IVs is 0 -!");
            value = 0;
        } else if (value > 31) {
            System.out.println("!- The maximum value for IVs is 31 -!");
            value = 31;
        }

        switch (stat) {
            case HP:
                ivHP = value;
                updateHP();
                break;

            case Atk:
                ivAtk = value;
                updateAtk();
                break;

            case Def:
                ivDef = value;
                updateDef();
                break;

            case SpA:
                ivSpA = value;
                updateSpA();
                break;

            case SpD:
                ivSpD = value;
                updateSpD();
                break;

            case Spe:
                ivSpe = value;
                updateSpe();
                break;

            default:
                break;
        }
    }

    public void setEV(StatName stat, int value) {
        if (value < 0) {
            System.out.println("!- The minimum value for a singular EV is 0 -!");
            value = 0;
        } else if (value > 252) {
            System.out.println("!- The maximum value for a singular EV is 252 -!");
            value = 252;
        }

        int totalEVs = stat == StatName.HP ? value : evHP;
        for (Stat pokemonStat : getStats()) {
            if (pokemonStat.getNameShort() == stat) {
                totalEVs += value;
            } else {
                totalEVs += getEV(pokemonStat.getNameShort());
            }
        }

        if (totalEVs > 510) {
            System.out.println("!- The maximum total value for EVs is 510 -!");
            value = 510 - totalEVs + value;
        }

        switch (stat) {
            case HP:
                evHP = value;
                updateHP();
                break;

            case Atk:
                evAtk = value;
                updateAtk();
                break;

            case Def:
                evDef = value;
                updateDef();
                break;

            case SpA:
                evSpA = value;
                updateSpA();
                break;

            case SpD:
                evSpD = value;
                updateSpD();
                break;

            case Spe:
                evSpe = value;
                updateSpe();
                break;

            default:
                break;
        }
    }

    public Nature getNature() {
        return nature;
    }

    public void setNature(Nature nature) {
        this.nature = nature;
        updateHP();
        for (Stat stat : getStats()) {
            updateStat(stat.getNameShort());
        }
    }

    public void updateStat(StatName stat) {
        switch (stat) {
            case Atk:
                updateAtk();
                break;

            case Def:
                updateDef();
                break;

            case SpA:
                updateSpA();
                break;

            case SpD:
                updateSpD();
                break;

            case Spe:
                updateSpe();
                break;

            default:
                break;
        }
    }

    public void updateHP() {
        int newHP;
        if (compare(Data.get().getPokemon("shedinja"), true)) {
            newHP = 1;
        } else {
            newHP = (int) Math.floor(0.01*(2 * baseHP + ivHP + Math.floor(0.25 * evHP) )*level) + level + 10;
            if (ability.compare(Data.get().getAbility("darkest_day"))) {
                newHP *= 1.5;
            }
        }

        int newCurrentHP = currentHP;
        if (compare(Data.get().getPokemon("eternatus"), true) &&
            compareWithForm(Data.get().getPokemon("eternatus_eternamax"))) {
            newCurrentHP = (newHP*currentHP)/HP;
        } else {
            newCurrentHP = currentHP + newHP - HP;
        }

        if (newCurrentHP <= 0) {
            if (!Battle.faintCheck(this, null, false)) {
                newCurrentHP = 1;
            } else {
                newCurrentHP = 0;
            }
        }

        HP = newHP;

        setCurrentHP(newCurrentHP);
    }

    public void updateAtk() {
        int ivValue = ivAtk;
        int evValue = evAtk;
        int levelValue = level;
        double natureMultiplier = nature.multiplier(Atk);
        if (transformed) {
            ivValue = pokemonTransformedInto.ivAtk;
            evValue = pokemonTransformedInto.evAtk;
            levelValue = pokemonTransformedInto.level;
            natureMultiplier = pokemonTransformedInto.nature.multiplier(Atk);
        }

        int valueAtk = (int) ((Math.floor(0.01*(2 * baseAtk + ivValue + Math.floor(0.25 * evValue))*levelValue) + 5) * natureMultiplier);
        Atk.setValue(valueAtk);
    }

    public void updateDef() {
        int ivValue = ivDef;
        int evValue = evDef;
        int levelValue = level;
        double natureMultiplier = nature.multiplier(Def);
        if (transformed) {
            ivValue = pokemonTransformedInto.ivDef;
            evValue = pokemonTransformedInto.evDef;
            levelValue = pokemonTransformedInto.level;
            natureMultiplier = pokemonTransformedInto.nature.multiplier(Def);
        }

        int valueDef = (int) ((Math.floor(0.01*(2 * baseDef + ivValue + Math.floor(0.25 * evValue))*levelValue) + 5) * natureMultiplier);
        Def.setValue(valueDef);
    }

    public void updateSpA() {
        int ivValue = ivSpA;
        int evValue = evSpA;
        int levelValue = level;
        double natureMultiplier = nature.multiplier(SpA);
        if (transformed) {
            ivValue = pokemonTransformedInto.ivSpA;
            evValue = pokemonTransformedInto.evSpA;
            levelValue = pokemonTransformedInto.level;
            natureMultiplier = pokemonTransformedInto.nature.multiplier(SpA);
        }

        int valueSpA = (int) ((Math.floor(0.01*(2 * baseSpA + ivValue + Math.floor(0.25 * evValue))*levelValue) + 5) * natureMultiplier);
        SpA.setValue(valueSpA);
    }

    public void updateSpD() {
        int ivValue = ivSpD;
        int evValue = evSpD;
        int levelValue = level;
        double natureMultiplier = nature.multiplier(SpD);
        if (transformed) {
            ivValue = pokemonTransformedInto.ivSpD;
            evValue = pokemonTransformedInto.evSpD;
            levelValue = pokemonTransformedInto.level;
            natureMultiplier = pokemonTransformedInto.nature.multiplier(SpD);
        }

        int valueSpD = (int) ((Math.floor(0.01*(2 * baseSpD + ivValue + Math.floor(0.25 * evValue))*levelValue) + 5) * natureMultiplier);
        SpD.setValue(valueSpD);
    }

    public void updateSpe() {
        int ivValue = ivSpe;
        int evValue = evSpe;
        int levelValue = level;
        double natureMultiplier = nature.multiplier(Spe);
        if (transformed) {
            ivValue = pokemonTransformedInto.ivSpe;
            evValue = pokemonTransformedInto.evSpe;
            levelValue = pokemonTransformedInto.level;
            natureMultiplier = pokemonTransformedInto.nature.multiplier(Spe);
        }

        int valueSpe = (int) ((Math.floor(0.01*(2 * baseSpe + ivValue + Math.floor(0.25 * evValue))*levelValue) + 5) * natureMultiplier);
        Spe.setValue(valueSpe);
    }

    public int getCurrentHP() {
        return currentHP;
    }

    public void setCurrentHP(int currentHP) {
        if (currentHP <= HP) {
            this.currentHP = currentHP;
        } else {
            this.currentHP = HP;
        }
    }

    public StatusCondition getNonVolatileStatus() {
        return nonVolatileStatus;
    }

    public void setNonVolatileStatus(StatusCondition nonVolatileStatus) {
        this.nonVolatileStatus = nonVolatileStatus;
    }

    public void endNonVolatileStatus(boolean showMessages) {
        nonVolatileStatus.end(this, showMessages);
    }

    public List<StatusCondition> getVolatileStatusList() {
        return volatileStatus;
    }

    public List<StatusCondition> orderVolatileStatusList() {
        List<StatusCondition> newVolatileStatus = new ArrayList<>();

        for (StatusCondition statusCondition : volatileStatus) {
            if (!statusCondition.compare(Data.get().getStatusCondition("placeholder"))) {
                newVolatileStatus.add(statusCondition);
            }
        }

        volatileStatus = newVolatileStatus;
        return volatileStatus;
    }

    public StatusCondition getVolatileStatus(StatusCondition original) {
        if (original == null) {
            return null;
        }

        for (StatusCondition status : volatileStatus) {
            if (status.compare(original)) {
                return status;
            }
        }

        return null;
    }

    public StatusCondition getVolatileStatus(StatusCondition original, Pokemon causer) {
        if (original == null) {
            return null;
        }

        for (StatusCondition status : volatileStatus) {
            if (status.compare(original) && status.getCauser() == causer) {
                return status;
            }
        }

        return null;
    }

    public StatusCondition getVolatileStatus(StatusConditionTemplate original) {
        for (StatusCondition status : volatileStatus) {
            if (status.compare(original)) {
                return status;
            }
        }

        return null;
    }

    public StatusCondition getVolatileStatus(StatusConditionTemplate original, Pokemon causer) {
        for (StatusCondition status : volatileStatus) {
            if (status.compare(original) && status.getCauser() == causer) {
                return status;
            }
        }

        return null;
    }

    public StatusCondition getVolatileOrSimilar(StatusCondition original) {
        for (StatusCondition status : volatileStatus) {
            if (status.compareOrSimilar(original)) {
                return status;
            }
        }

        return null;
    }

    public StatusCondition getVolatileOrSimilar(StatusConditionTemplate original) {
        for (StatusCondition status : volatileStatus) {
            if (status.compareOrSimilar(original)) {
                return status;
            }
        }

        return null;
    }

    public boolean hasVolatileStatus(StatusCondition original) {
        for (StatusCondition status : volatileStatus) {
            if (status.compare(original)) {
                return true;
            }
        }

        return false;
    }

    public boolean hasVolatileStatus(StatusConditionTemplate original) {
        for (StatusCondition status : volatileStatus) {
            if (status.compare(original)) {
                return true;
            }
        }

        return false;
    }

    public boolean hasVolatileStatus(StatusConditionTemplate original, Pokemon causer) {
        for (StatusCondition status : volatileStatus) {
            if (status.compare(original) && status.getCauser() == causer) {
                return true;
            }
        }

        return false;
    }

    public boolean hasVolatileOrSimilar(StatusCondition original) {
        for (StatusCondition status : volatileStatus) {
            if (status.compareOrSimilar(original)) {
                return true;
            }
        }

        return false;
    }

    public boolean hasVolatileOrSimilar(StatusConditionTemplate original) {
        for (StatusCondition status : volatileStatus) {
            if (status.compareOrSimilar(original)) {
                return true;
            }
        }

        return false;
    }

    public void addVolatileStatus(StatusCondition volatileStatus) {
        this.volatileStatus.add(volatileStatus);
    }

    public void removeVolatileStatus(StatusCondition volatileStatus, Pokemon causer) {
        for (StatusCondition status : this.volatileStatus) {
            if (status.compare(volatileStatus) &&
                (causer == null || status.getCauser() == causer)) {
                int index = this.volatileStatus.indexOf(status);
                this.volatileStatus.set(index, Data.get().getStatusCondition("placeholder").cause(null, null));
                break;
            }
        }
    }

    public void endVolatileStatus(StatusCondition volatileStatus, boolean showMessages) {
        if (volatileStatus == null) {
            return;
        }

        for (StatusCondition status : this.volatileStatus) {
            if (volatileStatus.compare(status)) {
                volatileStatus = status;
                break;
            }
        }
        volatileStatus.end(this, showMessages);
    }

    public void endVolatileStatus(StatusCondition volatileStatus, Pokemon causer, boolean showMessages) {
        if (volatileStatus == null) {
            return;
        }

        for (StatusCondition status : this.volatileStatus) {
            if (volatileStatus.compare(status) && status.getCauser() == causer) {
                volatileStatus = status;
                break;
            }
        }
        volatileStatus.end(this, showMessages);
    }

    public void endVolatileStatus(StatusConditionTemplate volatileStatus, boolean showMessages) {
        StatusCondition endedStatus = null;
        for (StatusCondition status : this.volatileStatus) {
            if (volatileStatus.compare(status)) {
                endedStatus = status;
                break;
            }
        }

        if (endedStatus != null) {
            endedStatus.end(this, showMessages);
        }
    }

    public void endVolatileStatus(StatusConditionTemplate volatileStatus, Pokemon causer, boolean showMessages) {
        StatusCondition endedStatus = null;
        for (StatusCondition status : this.volatileStatus) {
            if (volatileStatus.compare(status) && status.getCauser() == causer) {
                endedStatus = status;
                break;
            }
        }

        if (endedStatus != null) {
            endedStatus.end(this, showMessages);
        }
    }

    public int getTeam() {
        return team;
    }

    public void setTeam(int team) {
        this.team = team;
    }

    public int getBattleAction() {
        return battleAction;
    }

    public void setBattleAction(int battleAction) {
        this.battleAction = battleAction;
    }

    public Map<String, Object> getDefaultValues() {
        return defaultValues;
    }

    public Action getCurrentAction() {
        return currentAction;
    }

    public void setCurrentAction(Action action) {
        currentAction = action;
    }

    public Move getLastUsedMove() {
        return lastUsedMove;
    }

    public void setLastUsedMove(Move lastUsedMove) {
        if (lastUsedMove == null) {
            consecutiveProtections = 0;
            this.lastUsedMove = null;
            return;
        }

        boolean noProtect = true;
        for (MoveEffect effect : lastUsedMove.getPrimaryEffect()) {
            if (effect.getType().equals("add_protection")) {
                noProtect = false;
                break;
            }
        }
        if (noProtect) {
            consecutiveProtections = 0;
        }

        if (lastUsedMove.getMoveOrigin() != null) {
            lastUsedMove = lastUsedMove.getMoveOrigin();
        }

        this.lastUsedMove = lastUsedMove;
    }

    public Move getReadiedMove() {
        return readiedMove;
    }

    public void setReadiedMove(Move readiedMove) {
        this.readiedMove = readiedMove;
    }

    public ActionTargetList getReadiedMoveTarget() {
        return readiedMoveTarget;
    }

    public void setReadiedMoveTarget(ActionTargetList readiedMoveTarget) {
        this.readiedMoveTarget = readiedMoveTarget;
    }

    public Item getConsumedItem() {
        return consumedItem;
    }

    public void setConsumedItem(Item consumedItem) {
        this.consumedItem = consumedItem;
        if (consumedItem != null &&
            !consumedItem.compare(Data.get().getItem("none"))) {
            itemConsumedThisTurn = true;
        }
    }

    public void restoreConsumedItem() {
        giveItem(new Item(consumedItem, this));
        consumedItem = new Item(Data.get().getItem("none"), this);
    }

    public boolean consumedItemThisTurn() {
        return itemConsumedThisTurn;
    }

    public void setItemConsumedThisTurn(boolean itemConsumedThisTurn) {
        this.itemConsumedThisTurn = itemConsumedThisTurn;
    }

    public int getTurnsOnField() {
        return turnsOnField;
    }

    public void addTurnOnField() {
        turnsOnField++;
    }

    public int getDamageDealt() {
        return damageDealt;
    }

    public void addDamageDealt(int damage) {
        damageDealt += damage;
    }

    public void setDefaultValues() {
        defaultValues.replace("species", species);
        defaultValues.replace("type 1", types[0]);
        defaultValues.replace("type 2", types[1]);
        defaultValues.replace("type 3", types[2]);
        defaultValues.replace("gender", gender);
        defaultValues.replace("weight", weight);
        defaultValues.replace("ability", ability);
        defaultValues.replace("move 1", moves[0]);
        defaultValues.replace("move 2", moves[1]);
        defaultValues.replace("move 3", moves[2]);
        defaultValues.replace("move 4", moves[3]);
        defaultValues.replace("base atk", baseAtk);
        defaultValues.replace("base def", baseDef);
        defaultValues.replace("base spa", baseSpA);
        defaultValues.replace("base spd", baseSpD);
        defaultValues.replace("base spe", baseSpe);
        defaultValues.replace("atk", (int) ((Math.floor(0.01*(2 * baseAtk + ivAtk + Math.floor(0.25 * evAtk))*level) + 5) * nature.multiplier(Atk)));
        defaultValues.replace("def", (int) ((Math.floor(0.01*(2 * baseDef + ivDef + Math.floor(0.25 * evDef))*level) + 5) * nature.multiplier(Def)));
        defaultValues.replace("spa", (int) ((Math.floor(0.01*(2 * baseSpA + ivSpA + Math.floor(0.25 * evSpA))*level) + 5) * nature.multiplier(SpA)));
        defaultValues.replace("spd", (int) ((Math.floor(0.01*(2 * baseSpD + ivSpD + Math.floor(0.25 * evSpD))*level) + 5) * nature.multiplier(SpD)));
        defaultValues.replace("spe", (int) ((Math.floor(0.01*(2 * baseSpe + ivSpe + Math.floor(0.25 * evSpe))*level) + 5) * nature.multiplier(Spe)));
    }

    public void restoreDefaultValues(boolean faint) {
        species = (String) defaultValues.get("species");
        types[0] = (Type) defaultValues.get("type 1");
        types[1] = (Type) defaultValues.get("type 2");
        types[2] = (Type) defaultValues.get("type 3");
        gender = (String) defaultValues.get("gender");
        weight = (double) defaultValues.get("weight");
        ability = (Ability) defaultValues.get("ability");
        moves[0] = (Move) defaultValues.get("move 1");
        moves[1] = (Move) defaultValues.get("move 2");
        moves[2] = (Move) defaultValues.get("move 3");
        moves[3] = (Move) defaultValues.get("move 4");
        baseAtk = (int) defaultValues.get("base atk");
        baseDef = (int) defaultValues.get("base def");
        baseSpA = (int) defaultValues.get("base spa");
        baseSpD = (int) defaultValues.get("base spd");
        baseSpe = (int) defaultValues.get("base spe");

        for (Stat stat : getStats()) {
            stat.setStages(0);
        }

        transformed = false;
        pokemonTransformedInto = null;

        for (StatusCondition status : volatileStatus) {
            if (faint && status.compare(Data.get().getStatusCondition("readying_switch"))) {
                continue;
            }

            status.end(this, false);
        }

        Atk.setValue((int) defaultValues.get("atk"));
        Def.setValue((int) defaultValues.get("def"));
        SpA.setValue((int) defaultValues.get("spa"));
        SpD.setValue((int) defaultValues.get("spd"));
        Spe.setValue((int) defaultValues.get("spe"));

        ability.setPersistentActive(false);
        ability.setAffectedMove(null);

        item.setAffectedMove(null);

        battleAction = 0;
        readiedMove = null;
        lastUsedMove = null;
        turnsOnField = 0;

        currentMoveFailed = false;
        lastMoveFailed = false;

        for (Move move : moves) {
            if (move != null) {
                move.setUsed(false);
                move.setConsecutiveUses(0);
            }
        }

        if (resetFormOnSwitch) {
            changeForm(baseForm.getForm());
        }
    }

    public void transferValues(Pokemon receiver) {
        for (Stat stat : getStats()) {
            receiver.getStat(stat.getNameShort()).setStages(stat.getTrueStages());
        }

        for (StatusCondition condition : volatileStatus) {
            if (condition.compare(Data.get().getStatusCondition("confusion")) ||
                condition.compare(Data.get().getStatusCondition("pumped")) ||
                condition.compare(Data.get().getStatusCondition("trapped")) ||
                condition.compare(Data.get().getStatusCondition("suppressed_ability")) && !receiver.getAbility().isNotSuppressable() ||
                condition.compare(Data.get().getStatusCondition("seed")) ||
                condition.compare(Data.get().getStatusCondition("curse")) ||
                condition.compare(Data.get().getStatusCondition("substitute")) ||
                condition.compare(Data.get().getStatusCondition("ingrain")) ||
                condition.compare(Data.get().getStatusCondition("power_trick")) ||
                // Heal Block
                // Embargo
                condition.compare(Data.get().getStatusCondition("perish_song")) ||
                condition.compare(Data.get().getStatusCondition("magnet_rise")) ||
                condition.compare(Data.get().getStatusCondition("aqua_ring"))
                ) {
                receiver.volatileStatus.add(condition);
            }
        }
    }

    public int getConsecutiveProtections() {
        return consecutiveProtections;
    }

    public void setConsecutiveProtections(int protections) {
        consecutiveProtections = protections;
    }

    public void addConsecutiveProtection() {
        consecutiveProtections++;
    }

    public boolean wasDamagedThisTurn() {
        return damagedThisTurn;
    }

    public void setDamagedThisTurn(boolean damagedThisTurn, Pokemon damager) {
        this.damagedThisTurn = damagedThisTurn;
        if (!damagers.contains(damager)) damagers.add(damager);
    }

    public List<Pokemon> getDamagers() {
        return damagers;
    }

    public boolean currentMoveFailed() {
        return currentMoveFailed;
    }

    public void setCurrentMoveFailed(boolean currentMoveFailed) {
        this.currentMoveFailed = currentMoveFailed;
    }

    public boolean lastMoveFailed() {
        return lastMoveFailed;
    }

    public void setLastMoveFailed(boolean lastMoveFailed) {
        this.lastMoveFailed = lastMoveFailed;
    }

    public boolean justSwitchedIn() {
        return justSwitchedIn;
    }

    public void setJustSwitchedIn(boolean justSwitchedIn) {
        this.justSwitchedIn = justSwitchedIn;
    }

    public boolean isGrounded(Move move) {
        boolean flyingType = (hasType(Data.get().getType("flying")) &&
                              !getType(Data.get().getType("flying")).isSuppressed());

        boolean levitate = (ability.compare(Data.get().getAbility("levitate")) &&
                            ability.isActive() &&
                            getVolatileStatus(Data.get().getStatusCondition("suppressed_ability")) == null);
        if (levitate && move != null && !ability.shouldActivate(move, null)) {
            levitate = false;
        }

        boolean magnetRise = getVolatileStatus(Data.get().getStatusCondition("magnet_rise")) != null;

        boolean gravity = false;
        for (FieldCondition fieldCondition : Battle.generalField) {
            if (fieldCondition.compare(Data.get().getFieldCondition("gravity"))) {
                gravity = true;
                break;
            }
        }

        boolean ingrain = getVolatileStatus(Data.get().getStatusCondition("ingrain")) != null;

        boolean groundedCondition = getVolatileStatus(Data.get().getStatusCondition("grounded")) != null;

        boolean moveHitsAirborne = move != null && move.hasInherentProperty(InherentProperty.HitsAirborne);


        return ((!flyingType && !levitate && !magnetRise) || gravity || ingrain || groundedCondition || moveHitsAirborne);
    }

    public Message getMessages() {
        return messages;
    }


    public boolean compare(Pokemon other, boolean trueSpecies) {
        return trueSpecies ? this.originalSpecies.equals(other.originalSpecies) : this.species.equals(other.species);
    }

    public boolean compare(PokemonTemplate template, boolean trueSpecies) {
        return trueSpecies ? this.originalSpecies.equals(template.getName()) : this.species.equals(template.getName());
    }

    public boolean compareWithForm(Pokemon other) {
        return this.species.equals(other.species) && this.form.equals(other.form);
    }

    public boolean compareWithForm(PokemonTemplate template) {
        return this.species.equals(template.getName()) && this.form.equals(template.getForm());
    }
}