package com.github.lucasaugustoss.loader.factories.otherEffects;

import java.util.Map;

import com.github.lucasaugustoss.data.activationConditions.ItemActivation;
import com.github.lucasaugustoss.data.classes.effectFunctions.ItemEffectFunction;
import com.github.lucasaugustoss.data.messages.MessageHandler;
import com.github.lucasaugustoss.data.objects.templates.PokemonTemplate;

public class OtherItemEffects {
    public static final ItemEffectFunction focus_sash =
        (thisItem, holder, user, opponent, move, damage, hit, showMessages, activation) -> {
            if (activation == ItemActivation.DeductHP) {
                if (damage.amount >= user.getHP() &&
                    user.getCurrentHP() == user.getHP()) {
                    thisItem.setConsumed(true);
                    return true;
                }
                return false;
            }

            if (activation == ItemActivation.Consumed) {
                MessageHandler.add(thisItem.getMessages().getName(), "activate", Map.of(
                    "Pokemon", user.getName(true, true)
                ));

                thisItem.consume(true, false);
            }

            return null;
        };

    public static final ItemEffectFunction choice_lock =
        (thisItem, holder, user, opponent, move, damage, hit, showMessages, activation) -> {
            if (activation == ItemActivation.UseMove) {
                thisItem.setAffectedMove(move);
            }

            if (activation == ItemActivation.TryUseMove) {
                if (thisItem.getAffectedMove() == null || move.compareTrue(thisItem.getAffectedMove())) {
                    return new boolean[] {true, true};
                }

                MessageHandler.add(thisItem.getMessages().getName(), "block move", Map.of(
                    "Pokemon", user.getName(true, false),
                    "Move", thisItem.getAffectedMove().getName()
                ));

                return new boolean[] {false, false};
            }

            return null;
        };

    public static final ItemEffectFunction force_use =
        (thisItem, holder, user, opponent, move, damage, hit, showMessages, activation) -> {
            return thisItem.activate(holder, opponent, user, move, damage, hit, showMessages, ItemActivation.ForceUse);
        };

    public static final ItemEffectFunction primal_reversion =
        (thisItem, holder, user, opponent, move, damage, hit, showMessages, activation) -> {
            PokemonTemplate baseForm = thisItem.getUsers()[0].getBaseForm();

            if (holder.compare(baseForm, true) && holder.compareWithForm(baseForm)) {
                MessageHandler.add("gimmick", "primal reversion", Map.of(
                    "Pokemon", user.getName(true, true)
                ));
                holder.changeForm(thisItem.getTransformsInto().getForm());
            }

            return null;
        };
}
