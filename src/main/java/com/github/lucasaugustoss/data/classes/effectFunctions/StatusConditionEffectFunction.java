package com.github.lucasaugustoss.data.classes.effectFunctions;

import com.github.lucasaugustoss.data.activationConditions.StatusActivation;
import com.github.lucasaugustoss.data.classes.Move;
import com.github.lucasaugustoss.data.classes.Pokemon;
import com.github.lucasaugustoss.data.classes.StatusCondition;
import com.github.lucasaugustoss.simulator.Damage;


public interface StatusConditionEffectFunction {
    public Object activate(
        StatusCondition thisCondition,
        Pokemon pokemon,
        Pokemon opponent,
        Move move,
        Damage damage,
        int hit,
        boolean showMessages,
        StatusActivation activation
    );
}
