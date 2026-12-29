package com.promyth74.armax.game

enum class HealingItem(
    val id: String,
    val label: String,
    val castDurationSec: Float,
    val healAmount: Int,
    val maxCapHp: Int,
    val boostAmount: Float,
) {
    MEDKIT("medkit", "MEDKIT", 6.0f, 100, 100, 0f),
    BANDAGE("bandage", "BANDAGE", 3.0f, 25, 75, 0f),
    ENERGY_DRINK("drink", "ENERGY", 3.5f, 0, 100, 40f),
}

enum class PlayerLifeState {
    ALIVE,
    KNOCKED_DBNO,
    ELIMINATED,
}

data class ActiveHealCast(
    val item: HealingItem,
    val elapsedSec: Float = 0f,
) {
    val progress: Float
        get() = (elapsedSec / item.castDurationSec).coerceIn(0f, 1f)
    val remainingSec: Float
        get() = (item.castDurationSec - elapsedSec).coerceAtLeast(0f)
}

data class SurvivalState(
    val hp: Int = 100,
    val maxHp: Int = 100,
    val boost: Float = 0f, // [0..100] from Energy Drinks
    val lifeState: PlayerLifeState = PlayerLifeState.ALIVE,
    val medkits: Int = 2,
    val bandages: Int = 5,
    val energyDrinks: Int = 3,
    val recallBeacons: Int = 1,
    val activeCast: ActiveHealCast? = null,
    val bleedOutRemainingSec: Float = 0f, // 30s DBNO timer
    val reviveHoldSec: Float = 0f,        // 5s hold to revive
    val recallTimerSec: Float = 0f,       // > 0 when teammate recall beacon is active
    val sosBeaconActive: Boolean = false,
) {
    val speedAndReloadMultiplier: Float
        get() = if (boost > 1f) 1.20f else 1.0f

    val isLowHp: Boolean
        get() = lifeState == PlayerLifeState.ALIVE && hp in 1..25

    fun countFor(item: HealingItem): Int = when (item) {
        HealingItem.MEDKIT -> medkits
        HealingItem.BANDAGE -> bandages
        HealingItem.ENERGY_DRINK -> energyDrinks
    }
}

/**
 * BGMI / Free Fire style survival state machine:
 * - Healing Wheel: Medkit (6s -> 100% HP), Bandage (3s -> +25 up to 75%), Energy Drink (3.5s -> regen + boost)
 * - Cast is automatically canceled when the player fires.
 * - Knockdown (DBNO): 30s bleed-out with red pulse + SOS beacon in Squad/BR modes.
 * - Revive: 5s hold restores operator to 35 HP.
 * - Recall Beacon: timed respawn for eliminated squadmates.
 */
object SurvivalSystem {
    const val DBNO_BLEEDOUT_SEC = 30.0f
    const val REVIVE_HOLD_SEC = 5.0f
    const val REVIVE_RESTORE_HP = 35
    const val RECALL_DURATION_SEC = 10.0f
    private const val BOOST_DRAIN_PER_SEC = 2.0f
    private const val BOOST_REGEN_HP_PER_SEC = 3.0f

    fun startHealCast(state: SurvivalState, item: HealingItem): SurvivalState {
        if (state.lifeState != PlayerLifeState.ALIVE) return state
        if (state.countFor(item) <= 0) return state
        if (item == HealingItem.BANDAGE && state.hp >= item.maxCapHp) return state
        if (item == HealingItem.MEDKIT && state.hp >= state.maxHp) return state
        return state.copy(activeCast = ActiveHealCast(item = item, elapsedSec = 0f))
    }

    fun cancelHealCast(state: SurvivalState): SurvivalState =
        if (state.activeCast != null) state.copy(activeCast = null) else state

    fun applyDamage(
        state: SurvivalState,
        amount: Int,
        allowDbno: Boolean,
    ): SurvivalState {
        if (amount <= 0 || state.lifeState == PlayerLifeState.ELIMINATED) return state

        if (state.lifeState == PlayerLifeState.KNOCKED_DBNO) {
            val bleedPenalty = (amount * 0.25f).coerceAtLeast(1f)
            val remaining = (state.bleedOutRemainingSec - bleedPenalty).coerceAtLeast(0f)
            return if (remaining <= 0f) {
                state.copy(
                    hp = 0,
                    lifeState = PlayerLifeState.ELIMINATED,
                    bleedOutRemainingSec = 0f,
                    sosBeaconActive = false,
                )
            } else {
                state.copy(bleedOutRemainingSec = remaining)
            }
        }

        val nextHp = (state.hp - amount).coerceAtLeast(0)
        return if (nextHp == 0) {
            if (allowDbno) {
                state.copy(
                    hp = 0,
                    lifeState = PlayerLifeState.KNOCKED_DBNO,
                    activeCast = null,
                    bleedOutRemainingSec = DBNO_BLEEDOUT_SEC,
                    reviveHoldSec = 0f,
                    sosBeaconActive = true,
                )
            } else {
                state.copy(
                    hp = 0,
                    lifeState = PlayerLifeState.ELIMINATED,
                    activeCast = null,
                    sosBeaconActive = false,
                )
            }
        } else {
            state.copy(hp = nextHp)
        }
    }

    fun advanceRevive(state: SurvivalState, dtSec: Float): SurvivalState {
        if (state.lifeState != PlayerLifeState.KNOCKED_DBNO || dtSec <= 0f) return state
        val held = state.reviveHoldSec + dtSec
        return if (held >= REVIVE_HOLD_SEC) {
            state.copy(
                hp = REVIVE_RESTORE_HP,
                lifeState = PlayerLifeState.ALIVE,
                bleedOutRemainingSec = 0f,
                reviveHoldSec = 0f,
                sosBeaconActive = false,
            )
        } else {
            state.copy(reviveHoldSec = held)
        }
    }

    fun cancelRevive(state: SurvivalState): SurvivalState =
        if (state.reviveHoldSec > 0f) state.copy(reviveHoldSec = 0f) else state

    fun triggerRecallBeacon(state: SurvivalState): SurvivalState {
        if (state.lifeState != PlayerLifeState.ELIMINATED || state.recallBeacons <= 0) return state
        return state.copy(
            recallBeacons = state.recallBeacons - 1,
            recallTimerSec = RECALL_DURATION_SEC,
        )
    }

    fun addLootItem(state: SurvivalState, item: HealingItem, count: Int = 1): SurvivalState =
        when (item) {
            HealingItem.MEDKIT -> state.copy(medkits = state.medkits + count)
            HealingItem.BANDAGE -> state.copy(bandages = state.bandages + count)
            HealingItem.ENERGY_DRINK -> state.copy(energyDrinks = state.energyDrinks + count)
        }

    fun tick(
        state: SurvivalState,
        dtSec: Float,
        regenAccumulator: FloatArray? = null,
    ): SurvivalState {
        if (dtSec <= 0f) return state
        var next = state

        // 1. Recall beacon respawn countdown
        if (next.lifeState == PlayerLifeState.ELIMINATED && next.recallTimerSec > 0f) {
            val rem = (next.recallTimerSec - dtSec).coerceAtLeast(0f)
            next = if (rem <= 0f) {
                next.copy(
                    hp = next.maxHp,
                    lifeState = PlayerLifeState.ALIVE,
                    recallTimerSec = 0f,
                    bleedOutRemainingSec = 0f,
                    reviveHoldSec = 0f,
                    sosBeaconActive = false,
                )
            } else {
                next.copy(recallTimerSec = rem)
            }
            return next
        }

        // 2. DBNO 30s bleed-out countdown
        if (next.lifeState == PlayerLifeState.KNOCKED_DBNO) {
            val rem = (next.bleedOutRemainingSec - dtSec).coerceAtLeast(0f)
            next = if (rem <= 0f) {
                next.copy(
                    hp = 0,
                    lifeState = PlayerLifeState.ELIMINATED,
                    bleedOutRemainingSec = 0f,
                    reviveHoldSec = 0f,
                    sosBeaconActive = false,
                )
            } else {
                next.copy(bleedOutRemainingSec = rem)
            }
            return next
        }

        if (next.lifeState != PlayerLifeState.ALIVE) return next

        // 3. Active healing cast progression
        val hadBoostBeforeCast = next.boost > 0f
        var boostDt = dtSec
        next.activeCast?.let { cast ->
            val updatedElapsed = cast.elapsedSec + dtSec
            if (updatedElapsed >= cast.item.castDurationSec) {
                next = applyCompletedHeal(next, cast.item)
                if (!hadBoostBeforeCast && cast.item == HealingItem.ENERGY_DRINK) {
                    boostDt = (updatedElapsed - cast.item.castDurationSec).coerceAtLeast(0f)
                }
            } else {
                next = next.copy(activeCast = cast.copy(elapsedSec = updatedElapsed))
            }
        }

        // 4. Energy drink boost drain & passive HP regeneration
        if (next.boost > 0f && boostDt > 0f) {
            val drainedBoost = (next.boost - BOOST_DRAIN_PER_SEC * boostDt).coerceAtLeast(0f)
            val regenRaw = BOOST_REGEN_HP_PER_SEC * boostDt + (regenAccumulator?.get(0) ?: 0f)
            val wholeHp = regenRaw.toInt()
            if (regenAccumulator != null) {
                regenAccumulator[0] = regenRaw - wholeHp
            }
            val healedHp = if (wholeHp > 0) (next.hp + wholeHp).coerceAtMost(next.maxHp) else next.hp
            next = next.copy(hp = healedHp, boost = drainedBoost)
        }

        return next
    }

    private fun applyCompletedHeal(state: SurvivalState, item: HealingItem): SurvivalState =
        when (item) {
            HealingItem.MEDKIT -> state.copy(
                hp = state.maxHp,
                medkits = (state.medkits - 1).coerceAtLeast(0),
                activeCast = null,
            )
            HealingItem.BANDAGE -> state.copy(
                hp = state.hp.coerceAtLeast(0).let { hp ->
                    if (hp >= item.maxCapHp) hp else (hp + item.healAmount).coerceAtMost(item.maxCapHp)
                },
                bandages = (state.bandages - 1).coerceAtLeast(0),
                activeCast = null,
            )
            HealingItem.ENERGY_DRINK -> state.copy(
                boost = (state.boost + item.boostAmount).coerceAtMost(100f),
                energyDrinks = (state.energyDrinks - 1).coerceAtLeast(0),
                activeCast = null,
            )
        }
}
