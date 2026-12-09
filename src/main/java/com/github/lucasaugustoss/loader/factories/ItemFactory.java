package com.github.lucasaugustoss.loader.factories;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import com.github.lucasaugustoss.data.messages.Message;
import com.github.lucasaugustoss.data.objects.effects.ItemEffect;
import com.github.lucasaugustoss.data.objects.templates.ItemTemplate;
import com.github.lucasaugustoss.data.objects.templates.MoveTemplate;
import com.github.lucasaugustoss.data.objects.templates.PokemonTemplate;
import com.github.lucasaugustoss.data.objects.templates.StatusConditionTemplate;
import com.github.lucasaugustoss.data.objects.templates.TypeTemplate;
import com.github.lucasaugustoss.data.properties.items.ItemCategory;
import com.github.lucasaugustoss.data.properties.items.ItemType;
import com.github.lucasaugustoss.loader.JSONLoader;
import com.github.lucasaugustoss.loader.dtos.ItemDTO;
import com.github.lucasaugustoss.loader.dtos.ItemEffectDTO;
import com.github.lucasaugustoss.loader.factories.tools.FactoryTools;

public class ItemFactory {
    private final Map<String, ItemTemplate> itemList = new HashMap<>();

    public Map<String, ItemTemplate> build(JSONLoader data) {
        createItem(data);
        return Map.copyOf(itemList);
    }

    private void createItem(JSONLoader data) {
        for (ItemDTO dto : data.getItemData().values()) {
            ItemTemplate item = new ItemTemplate(
                dto.index,
                dto.id,
                dto.name,
                dto.consumable,
                dto.categories != null ? FactoryTools.convertEnumArray(dto.categories, ItemCategory.class).toArray(new ItemCategory[0]) : new ItemCategory[] {ItemCategory.Other},
                dto.type != null ? FactoryTools.convertEnum(dto.type, ItemType.class) : ItemType.Other,
                dto.users,
                dto.tetheredToValidUser,
                dto.transformsInto,
                dto.changesTypeTo,
                dto.zMove,
                dto.zMoveOrigin,
                dto.effect,
                dto.cantFling,
                dto.flingPower,
                dto.flingEffect,
                dto.messages
            );

            itemList.put(dto.id, item);
        }
    }

    public void convertObjects(
        Map<String, ItemTemplate> itemMap,
        Map<String, PokemonTemplate> pokemonMap,
        Map<String, TypeTemplate> typeMap,
        Map<String, MoveTemplate> moveMap,
        Map<String, StatusConditionTemplate> statusConditionMap,
        Map<String, Message> messageMap
    ) {
        for (ItemTemplate item : itemMap.values()) {
            item.setUsers(FactoryTools.convertObjectArray(item.getUserIDs(), pokemonMap).toArray(new PokemonTemplate[0]));
            item.setTransformsInto(FactoryTools.convertObject(item.getTransformsIntoID(), pokemonMap));
            item.setChangesTypeTo(FactoryTools.convertObject(item.getChangesTypeToID(), typeMap));
            item.setZMove(FactoryTools.convertObject(item.getZMoveID(), moveMap));
            item.setZMoveOrigin(FactoryTools.convertObject(item.getZMoveOriginID(), moveMap));

            ArrayList<ItemEffect> effects = new ArrayList<>();
            if (item.getEffectDTOs() != null) {
                for (ItemEffectDTO effect : item.getEffectDTOs()) {
                    effects.add(ItemEffectFactory.buildEffect(
                        effect,
                        typeMap,
                        statusConditionMap
                    ));
                }
            }
            item.setEffects(effects.toArray(new ItemEffect[0]));

            item.setFlingEffect(ItemEffectFactory.buildEffect(item.getFlingEffectDTO(), typeMap, statusConditionMap));
            item.setMessages(FactoryTools.convertObject(item.getMessagesID(), messageMap));
        }
    }
}
