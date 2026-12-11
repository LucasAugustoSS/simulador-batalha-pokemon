package com.github.lucasaugustoss.data.activationConditions;

public enum StatusActivation {
/* MOMENTO */

    AfterCountDown,
    BeforeHit,
    CauserLeaveField,
    ChangeMove,
    DeductHP,
    End,
    EndOfTurn,
    FailMove,
    Faint,
    PPChange,
    RedirectMove,
    Repeat,
    Start,
    UseMove,


/* CÁLCULOS */

    CritRatioCalc,
    DamageCalc,
    OpponentDamageCalc,


/* AÇÕES */

    Hit,
    OpponentHitGuarantee,
    OpponentTryAct,
    OpponentTrySelectMove,
    OpponentTryUseMoveAny,
    OpponentTryUseMoveTargeted,
    ProtectContact,
    SwitchOut,
    TryAct,
    TryForceSwitch,
    TryMove,
    TrySelectMove,
    TrySwitch,


/* EFEITOS */

    Invulnerability,
    PostHitMessage,
    PrimaryEffectActivation,
    SecondaryEffectActivation,
}