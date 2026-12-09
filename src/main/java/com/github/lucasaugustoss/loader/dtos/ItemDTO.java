package com.github.lucasaugustoss.loader.dtos;

public class ItemDTO {
    public int index;
    public String id;
    public String name;
    public boolean consumable;
    public String[] categories;
    public String type;
    public String[] users;
    public boolean tetheredToValidUser;
    public String transformsInto;
    public String changesTypeTo;
    public String zMove;
    public String zMoveOrigin;
    public ItemEffectDTO[] effect;
    public boolean cantFling;
    public int flingPower;
    public ItemEffectDTO flingEffect;
    public String messages;
}
