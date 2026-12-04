package com.github.lucasaugustoss.data.activationConditions;

public enum AbilityActivation {
/* CÁLCULOS */

    // stats

    AttackCalc,
    DefenseCalc,
    SpecialAttackCalc,
    SpecialDefenseCalc,
    SpeedCalc,
    AccuracyCalc,

    OpponentAttackCalc,
    OpponentSpecialAttackCalc,
    OpponentAccuracyCalc,

    AnyStatCalc,

    // dano

    UserDamageCalc,
    UserPowerCalc,

    OpponentDamageCalc,
    OpponentPowerCalc,

    IndirectDamageCalc,

    AnyPowerCalc,

    // outros

    CritRatioCalc,
    EffectChanceCalc,
    PriorityCalc,
    STABCalc,
    WeightCalc,


/* CHAMADAS */

    // dados de Pokémon

    CallUserData,

    CallUserSuperEffective,
    CallUserNotVeryEffective,
    CallUserIneffective,

    CallOpponentStatStages,

    CallOpponentSuperEffective,
    CallOpponentNotVeryEffective,
    CallOpponentIneffective,

    ChangeOpponentSuperEffective,
    ChangeOpponentNotVeryEffective,
    ChangeOpponentIneffective,

    // dados de movimentos

    CallMove,
    CallContact,
    CallMoveType,
    CallHits,

    // dados de item

    CallPinchHP,

    // dados de status

    CallStatusTimerDec,

    // dados de campo

    CallWeather,
    CallWeatherSelf,
    CallFieldTimerDec,

    // dados de dano

    CallSTAB,


/* AÇÕES */

    // ativação da habilidade

    AfterActivation,

    // ordenação de ações

    ActionTethers,

    // antes de movimento

    RedirectMove,
    StartMessage,
    UseMove,
    BeforeHit,

    // depois de movimento

    HitTarget,
    HitUser,
    PPConsumption,

    AnyMoveSuccess,

    // fim do turno

    TurnEnd,
    AfterTurnEnd,

    // troca de Pokémon

    SwitchOut,
    Entry,

    // desmaio

    AnyFaint,
    FaintTarget,
    FaintUser,

    // impedimento

    BlockSwitch,
    TryCritUser,
    TryDamage,
    TryFieldCountDown,
    TryForceSwitch,
    TryHitUser,
    TryHitUserTest,
    TryIntimidate,
    TryRemoveItem,
    TrySelectMove,
    TryStatChangeOnUser,
    TryStatusConditionOnUser,
    TryUseMove,
    AfterBlockMove,

    OpponentTryProtect,
    OpponentTrySwitch,
    OpponentTryUseBerry,

    // garantia de acerto

    HitGuarantee,
    OpponentHitGuarantee,

    // movimento

    OpponentSecondaryEffectActivation,

    // item

    EatBerry,

    // dano

    Crit,
    DeductHP,
    PostHitMessage,

    // campo

    WeatherChange,
    TerrainChange,


/* EFEITOS */

    FieldConditionStart,
    Flinch,
    IgnoreAbility,
    Intimidated,
    ItemConsumed,
    ItemGained,
    ModifyBerryEffect,
    ModifyStatChangeStages,
    StatChangeOnUser,
    StatusConditionOnTarget,
    StatusConditionOnUser,


/* ALTERAÇÕES DE ESTADO DA HABILIDADE */

    AbilityUpdate,
    Removed
}