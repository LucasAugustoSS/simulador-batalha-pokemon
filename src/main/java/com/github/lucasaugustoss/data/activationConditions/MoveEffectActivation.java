package com.github.lucasaugustoss.data.activationConditions;

public enum MoveEffectActivation {
/* MOMENTO */

    ActionEnd,
    AfterCharge,
    AfterHit,
    AfterMove,
    AfterMoveCharged,
    BeforeMove,
    BeforeDamage,
    DelayedSwitch,
    DelayedTurnEnd,
    Fail,
    Miss,
    OpponentMove,
    OpponentSwitch,
    PrimarySuccess,
    Redirected,
    TryActivate,
    TryUseSelf,
    TryUseTarget,
    TryUseTargetFirst,
    TurnStart,


/* CÁLCULOS */

    AccuracyCalc,
    DamageCalc,
    EffectivenessCalc,


/* CHAMADAS */

    CallAttackingStat,
    CallCategory,
    CallDefendingStat,
    CallEffectTarget,
    CallHits,
    CallIneffective,
    CallMoveData,
    CallMoveTarget,
    CallMoveTargetTrue,
    CallNotVeryEffective,
    CallOpponentStatStages,
    CallPower,
    CallSuperEffective,
    CallType,
    CallTypeStart,
    CallUserStatStages,


/* PROPRIEDADES */

    ChangeTarget,
    FinalDamage,
    FixedDamage,
    HitGuarantee,
    HitImmunity,
    ImmunityChecks,
    OneHitKOAccuracy,
    Recoil,
    RedirectTarget,
    TestImmunities,


/* Z-MOVES */

    ZNormal,
    ZPrimarySuccess,
    ZDelayedSwitch,
    ZCallType,
}