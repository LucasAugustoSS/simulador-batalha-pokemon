package com.github.lucasaugustoss.data.activationConditions;

public enum FieldActivation {
/* MOMENTO */

    EndOfTurn,
    EndOfTurnOnce,
    Entry,
    Repeat,
    Start,
    TryRepeat,


/* CÁLCULOS */

    AccuracyCalc,
    DamageCalcAtk,
    DamageCalcDef,
    DefenseCalc,
    SpecialDefenseCalc,
    SpeedCalc,


/* AÇÕES */

    OpponentTryUseMove,
    TryAct,
    TrySelectMove,
    TryStatChange,
    TryStatus,
    TryUseItem,
    TryUseMove,


/* CHAMADAS */

    CallAttackingStat,
    CallDefendingStat,
    CallSuperEffective,
    CallType,
}