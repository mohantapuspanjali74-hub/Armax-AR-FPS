package com.promyth74.armax.game

import com.promyth74.armax.data.GameMode
import com.promyth74.armax.data.TeamPreference
import com.promyth74.armax.vision.ShotHitResult
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin

enum class CustomMatchRule(val label: String) {
    STANDARD("STANDARD"),
    HEADSHOTS_ONLY("HEADSHOTS ONLY"),
    AWM_ONLY("AWM ONLY"),
    RPG_CHAOS("RPG CHAOS"),
}

enum class LootType(val label: String) {
    AWM("AWM SNIPER"),
    RPG7("RPG-7"),
    MEDKIT("MEDKIT"),
    BANDAGE("BANDAGE"),
    ENERGY_DRINK("ENERGY DRINK"),
    AMMO("AMMO PACK"),
    RECALL_BEACON("RECALL BEACON"),
}

data class LootDrop(
    val id: String,
    val type: LootType,
    val isAirdrop: Boolean = false,
)

data class LeaderboardEntry(
    val callsign: String,
    val kills: Int,
    val team: TeamPreference,
    val isPlayer: Boolean = false,
)

enum class EnemyKind {
    DRONE,
    ZOMBIE,
}

/**
 * 360-degree orientation-projected arena enemy used in Solo (Drones & Zombies).
 * Works identically with 3DoF Rotation Vector or 6DoF ARCore planes.
 */
data class ArenaEnemy(
    val id: String,
    val kind: EnemyKind,
    val worldYawDeg: Float,       // [-180..180]
    val verticalNorm: Float,      // [0.28..0.60]
    val distanceNorm: Float,      // 1.0 (far) -> 0.0 (melee range)
    val hp: Int,
    val maxHp: Int,
    val strafeDir: Float = 1f,
    val laserCharge: Float = 0f,  // Drones telegraph laser [0..1] before firing
    val attackCooldownSec: Float = 0f,
) {
    val hpFraction: Float
        get() = (hp.toFloat() / maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)

    /** Smooth 2.5D depth scaling / 3D transform scale as entity approaches. */
    val approachScale: Float
        get() = (1.35f - distanceNorm * 0.85f).coerceIn(0.42f, 1.40f)
}

/**
 * 5-phase shrinking Safe Zone state for Battle Royale (virtual indoors or GPS radius outdoors).
 */
data class SafeZoneState(
    val phase: Int = 1,             // 1..5
    val maxPhases: Int = 5,
    val phaseRemainingSec: Float = 30f,
    val radiusMeters: Float = 120f, // Shrinking circle radius
    val playerDistanceMeters: Float = 0f,
    val tickDamagePerSec: Int = 2,
    val isUsingGps: Boolean = false,
) {
    val isOutsideSafeZone: Boolean
        get() = playerDistanceMeters > radiusMeters
}

data class MatchSummary(
    val mode: GameMode,
    val customRule: CustomMatchRule,
    val isVictory: Boolean,
    val headline: String,
    val kills: Int,
    val headshots: Int,
    val shotsFired: Int,
    val shotsHit: Int,
    val damageDealt: Int,
    val wavesCleared: Int,
    val placement: Int,
    val totalPlayers: Int,
    val redScore: Int,
    val blueScore: Int,
    val durationSec: Float,
) {
    val accuracyPercent: Int
        get() = if (shotsFired <= 0) 0 else ((shotsHit * 100f) / shotsFired).toInt().coerceIn(0, 100)
}

data class MatchState(
    val mode: GameMode = GameMode.SOLO,
    val customRule: CustomMatchRule = CustomMatchRule.STANDARD,
    val isFinished: Boolean = false,
    val elapsedSec: Float = 0f,
    val timeLimitSec: Float = 180f,
    val killLimit: Int = 15,
    val kills: Int = 0,
    val headshots: Int = 0,
    val shotsFired: Int = 0,
    val shotsHit: Int = 0,
    val damageDealt: Int = 0,
    val redScore: Int = 0,
    val blueScore: Int = 0,
    val respawnCountdownSec: Float = 0f,
    val wave: Int = 1,
    val enemies: List<ArenaEnemy> = emptyList(),
    val aliveCount: Int = 16,
    val totalPlayers: Int = 16,
    val safeZone: SafeZoneState = SafeZoneState(),
    val availableLoot: LootDrop? = null,
    val survival: SurvivalState = SurvivalState(),
    val leaderboard: List<LeaderboardEntry> = emptyList(),
    val pendingDamageToPlayer: Int = 0,
    val lastBannerMessage: String? = null,
    val summary: MatchSummary? = null,
)

/**
 * Unified Phase 5 match engine powering all 4 core modes + Host custom rules:
 * - Free-For-All (FFA): kill/time limit, live leaderboard, respawn countdown.
 * - Team Deathmatch (TDM Red vs Blue): team scoreboard, HSV friendly-fire blocker, squad spawn timer.
 * - Solo (Drones & Zombies): escalating 360-degree orientation-projected waves, telegraphed drone lasers,
 *   approaching zombie depth scaling, and off-screen directional edge warnings.
 * - Battle Royale (BGMI / Free Fire style): 5-phase shrinking Safe Zone, blue-zone tick damage,
 *   airdrop/virtual loot pickups, Alive counter, and Booyah victory screen.
 */
object MatchEngine {
    const val FOV_HALF_ANGLE_DEG = 28f
    private val BR_PHASE_RADII = floatArrayOf(120f, 82f, 52f, 28f, 10f)
    private val BR_PHASE_DAMAGE = intArrayOf(2, 5, 10, 15, 25)
    private const val BR_PHASE_DURATION_SEC = 28f

    fun startMatch(
        mode: GameMode,
        customRule: CustomMatchRule = CustomMatchRule.STANDARD,
        playerCallsign: String = "OPERATOR-74",
        playerTeam: TeamPreference = TeamPreference.RED,
        gpsEnabled: Boolean = false,
    ): MatchState {
        val initialLeaderboard = when (mode) {
            GameMode.FFA -> listOf(
                LeaderboardEntry(playerCallsign, 0, TeamPreference.AUTO, isPlayer = true),
                LeaderboardEntry("VORTEX-9", 0, TeamPreference.AUTO),
                LeaderboardEntry("SPECTRE-4", 0, TeamPreference.AUTO),
                LeaderboardEntry("KESTREL-7", 0, TeamPreference.AUTO),
            )
            GameMode.TDM -> listOf(
                LeaderboardEntry(playerCallsign, 0, playerTeam, isPlayer = true),
                LeaderboardEntry("NOVA-2", 0, TeamPreference.RED),
                LeaderboardEntry("AEGIS-8", 0, TeamPreference.BLUE),
                LeaderboardEntry("VIPER-5", 0, TeamPreference.BLUE),
            )
            else -> emptyList()
        }

        val initialEnemies = if (mode == GameMode.SOLO) spawnWave(1) else emptyList()
        val initialLoot = if (mode == GameMode.BR) LootDrop("drop_1", LootType.MEDKIT, isAirdrop = false) else null

        return MatchState(
            mode = mode,
            customRule = customRule,
            timeLimitSec = when (mode) {
                GameMode.FFA -> 180f
                GameMode.TDM -> 240f
                GameMode.BR -> 300f
                GameMode.SOLO -> 600f
            },
            killLimit = when (mode) {
                GameMode.FFA -> 15
                GameMode.TDM -> 25
                else -> 999
            },
            wave = 1,
            enemies = initialEnemies,
            aliveCount = if (mode == GameMode.BR) 16 else 4,
            totalPlayers = if (mode == GameMode.BR) 16 else 4,
            safeZone = SafeZoneState(
                phase = 1,
                radiusMeters = BR_PHASE_RADII[0],
                phaseRemainingSec = BR_PHASE_DURATION_SEC,
                tickDamagePerSec = BR_PHASE_DAMAGE[0],
                isUsingGps = gpsEnabled,
            ),
            availableLoot = initialLoot,
            leaderboard = initialLeaderboard,
        )
    }

    fun enforcedWeaponForRule(rule: CustomMatchRule, currentWeaponId: String): String = when (rule) {
        CustomMatchRule.AWM_ONLY -> "awm"
        CustomMatchRule.RPG_CHAOS -> "rpg7"
        else -> currentWeaponId
    }

    fun spawnWave(wave: Int): List<ArenaEnemy> {
        val list = mutableListOf<ArenaEnemy>()
        val zombieCount = (2 + wave).coerceAtMost(7)
        val droneCount = (1 + (wave / 2)).coerceAtMost(4)

        for (i in 0 until zombieCount) {
            val yaw = ((i * 360f / zombieCount) - 180f)
            list.add(
                ArenaEnemy(
                    id = "z_${wave}_$i",
                    kind = EnemyKind.ZOMBIE,
                    worldYawDeg = wrapYawDeg(yaw),
                    verticalNorm = 0.54f,
                    distanceNorm = (0.78f + (i % 3) * 0.08f).coerceAtMost(1.0f),
                    hp = 80 + wave * 20,
                    maxHp = 80 + wave * 20,
                ),
            )
        }
        for (i in 0 until droneCount) {
            val yaw = (((i + 0.5f) * 360f / droneCount) - 180f)
            list.add(
                ArenaEnemy(
                    id = "d_${wave}_$i",
                    kind = EnemyKind.DRONE,
                    worldYawDeg = wrapYawDeg(yaw),
                    verticalNorm = 0.34f + (i % 2) * 0.07f,
                    distanceNorm = 0.65f,
                    hp = 60 + wave * 15,
                    maxHp = 60 + wave * 15,
                    strafeDir = if (i % 2 == 0) 1f else -1f,
                ),
            )
        }
        return list
    }

    /**
     * Converts an enemy's world yaw relative to the player's current heading into
     * normalized screen X (`[0..1]`), returning `null` if outside horizontal FOV.
     */
    fun projectEnemyScreenX(enemyYawDeg: Float, playerYawDeg: Float): Float? {
        val delta = wrapYawDeg(enemyYawDeg - playerYawDeg)
        if (abs(delta) > FOV_HALF_ANGLE_DEG) return null
        return 0.5f + (delta / (FOV_HALF_ANGLE_DEG * 2f))
    }

    /**
     * Computes directional edge warning arrow angles (degrees, 0 = up) for off-screen enemies.
     */
    fun offscreenThreatAngles(enemies: List<ArenaEnemy>, playerYawDeg: Float): List<Float> =
        enemies.mapNotNull { enemy ->
            val delta = wrapYawDeg(enemy.worldYawDeg - playerYawDeg)
            if (abs(delta) > FOV_HALF_ANGLE_DEG) delta else null
        }

    /**
     * Records a fired shot (canceling any active healing cast) and updates kills, headshots,
     * accuracy, damage, team score, wave progression, and victory states.
     */
    fun registerShot(
        state: MatchState,
        hitResult: ShotHitResult,
        rawBodyDamage: Int,
        rawHeadshotDamage: Int,
        playerTeam: TeamPreference,
        targetEnemyId: String? = null,
    ): MatchState {
        if (state.isFinished) return state

        // Firing immediately cancels any healing wheel cast
        var next = state.copy(
            shotsFired = state.shotsFired + 1,
            survival = SurvivalSystem.cancelHealCast(state.survival),
        )

        // Friendly fire blocked in TDM
        if (hitResult == ShotHitResult.FRIENDLY) {
            return next.copy(lastBannerMessage = "FRIENDLY FIRE BLOCKED")
        }

        // Custom rule: Headshots Only ignores body hits
        if (next.customRule == CustomMatchRule.HEADSHOTS_ONLY && hitResult == ShotHitResult.BODY) {
            return next.copy(lastBannerMessage = "HEADSHOTS ONLY!")
        }

        if (hitResult == ShotHitResult.NONE) return next

        val isHead = hitResult == ShotHitResult.HEAD
        val dmg = if (isHead) rawHeadshotDamage else rawBodyDamage
        var killScored = false
        var updatedEnemies = next.enemies

        if (targetEnemyId != null && next.mode == GameMode.SOLO) {
            updatedEnemies = next.enemies.mapNotNull { enemy ->
                if (enemy.id != targetEnemyId) return@mapNotNull enemy
                val remainingHp = enemy.hp - dmg
                if (remainingHp <= 0) {
                    killScored = true
                    null
                } else {
                    enemy.copy(hp = remainingHp)
                }
            }
        } else if (next.mode != GameMode.SOLO) {
            // In FFA/TDM/BR live target hit counts toward elimination if lethal damage threshold hit
            if (isHead || dmg >= 60) {
                killScored = true
            }
        }

        next = next.copy(
            shotsHit = next.shotsHit + 1,
            damageDealt = next.damageDealt + dmg,
            headshots = next.headshots + if (isHead) 1 else 0,
            kills = next.kills + if (killScored) 1 else 0,
            enemies = updatedEnemies,
        )

        if (killScored) {
            next = when (next.mode) {
                GameMode.FFA -> {
                    val board = next.leaderboard.map { entry ->
                        if (entry.isPlayer) entry.copy(kills = next.kills) else entry
                    }.sortedByDescending { it.kills }
                    next.copy(leaderboard = board)
                }
                GameMode.TDM -> {
                    val red = if (playerTeam != TeamPreference.BLUE) next.redScore + 1 else next.redScore
                    val blue = if (playerTeam == TeamPreference.BLUE) next.blueScore + 1 else next.blueScore
                    next.copy(redScore = red, blueScore = blue)
                }
                GameMode.BR -> {
                    val alive = (next.aliveCount - 1).coerceAtLeast(1)
                    next.copy(aliveCount = alive)
                }
                GameMode.SOLO -> next
            }
        }

        // Check Solo wave clear -> escalate wave
        if (next.mode == GameMode.SOLO && next.enemies.isEmpty()) {
            val nextWave = next.wave + 1
            next = next.copy(
                wave = nextWave,
                enemies = spawnWave(nextWave),
                lastBannerMessage = "WAVE $nextWave INCOMING",
                survival = SurvivalSystem.addLootItem(next.survival, HealingItem.BANDAGE, 1),
            )
        }

        return checkWinConditions(next, playerTeam)
    }

    fun collectLoot(state: MatchState): Pair<MatchState, LootType?> {
        val drop = state.availableLoot ?: return state to null
        val updatedSurvival = when (drop.type) {
            LootType.MEDKIT -> SurvivalSystem.addLootItem(state.survival, HealingItem.MEDKIT, 1)
            LootType.BANDAGE -> SurvivalSystem.addLootItem(state.survival, HealingItem.BANDAGE, 2)
            LootType.ENERGY_DRINK -> SurvivalSystem.addLootItem(state.survival, HealingItem.ENERGY_DRINK, 1)
            LootType.RECALL_BEACON -> state.survival.copy(recallBeacons = state.survival.recallBeacons + 1)
            else -> state.survival
        }
        return state.copy(
            survival = updatedSurvival,
            availableLoot = null,
            lastBannerMessage = "PICKED UP ${drop.type.label}",
        ) to drop.type
    }

    fun tick(
        state: MatchState,
        dtSec: Float,
        playerTeam: TeamPreference = TeamPreference.RED,
        gpsDistanceFromZoneCenterMeters: Float? = null,
        blueZoneAccumulator: FloatArray? = null,
        regenAccumulator: FloatArray? = null,
    ): MatchState {
        if (state.isFinished || dtSec <= 0f) return state

        var pendingDamage = 0
        var next = state.copy(
            elapsedSec = state.elapsedSec + dtSec,
            pendingDamageToPlayer = 0,
        )

        // 1. Respawn countdown in FFA / TDM
        if (next.respawnCountdownSec > 0f) {
            val rem = (next.respawnCountdownSec - dtSec).coerceAtLeast(0f)
            next = if (rem <= 0f) {
                next.copy(
                    respawnCountdownSec = 0f,
                    survival = next.survival.copy(
                        hp = next.survival.maxHp,
                        lifeState = PlayerLifeState.ALIVE,
                    ),
                    lastBannerMessage = "DEPLOYED",
                )
            } else {
                next.copy(respawnCountdownSec = rem)
            }
        }

        // 2. Solo Drones & Zombies AI simulation
        if (next.mode == GameMode.SOLO && next.survival.lifeState == PlayerLifeState.ALIVE) {
            val updatedEnemies = next.enemies.map { enemy ->
                when (enemy.kind) {
                    EnemyKind.DRONE -> {
                        val strafedYaw = wrapYawDeg(enemy.worldYawDeg + enemy.strafeDir * 14f * dtSec)
                        val charge = enemy.laserCharge + dtSec * 0.22f
                        if (charge >= 1f) {
                            pendingDamage += 10
                            enemy.copy(
                                worldYawDeg = strafedYaw,
                                laserCharge = 0f,
                                strafeDir = -enemy.strafeDir,
                            )
                        } else {
                            enemy.copy(worldYawDeg = strafedYaw, laserCharge = charge)
                        }
                    }
                    EnemyKind.ZOMBIE -> {
                        val nextDist = (enemy.distanceNorm - dtSec * 0.065f).coerceAtLeast(0.08f)
                        val cd = (enemy.attackCooldownSec - dtSec).coerceAtLeast(0f)
                        if (nextDist <= 0.12f && cd <= 0f) {
                            pendingDamage += 14
                            enemy.copy(distanceNorm = nextDist, attackCooldownSec = 1.6f)
                        } else {
                            enemy.copy(distanceNorm = nextDist, attackCooldownSec = cd)
                        }
                    }
                }
            }
            next = next.copy(enemies = updatedEnemies)
        }

        // 3. Battle Royale 5-phase Safe Zone + Blue-zone tick damage + periodic airdrops
        if (next.mode == GameMode.BR) {
            var zone = next.safeZone
            val newRem = zone.phaseRemainingSec - dtSec
            if (newRem <= 0f && zone.phase < zone.maxPhases) {
                val nextPhase = zone.phase + 1
                zone = zone.copy(
                    phase = nextPhase,
                    phaseRemainingSec = BR_PHASE_DURATION_SEC,
                    radiusMeters = BR_PHASE_RADII[nextPhase - 1],
                    tickDamagePerSec = BR_PHASE_DAMAGE[nextPhase - 1],
                )
                // Spawn airdrop loot on phase shrink
                val airdropType = when (nextPhase) {
                    2 -> LootType.AWM
                    3 -> LootType.RPG7
                    4 -> LootType.MEDKIT
                    else -> LootType.ENERGY_DRINK
                }
                next = next.copy(
                    availableLoot = LootDrop("airdrop_$nextPhase", airdropType, isAirdrop = true),
                    lastBannerMessage = "SAFE ZONE PHASE $nextPhase · AIRDROP!",
                )
            } else {
                zone = zone.copy(phaseRemainingSec = newRem.coerceAtLeast(0f))
            }

            // Use real GPS distance if provided outdoors, else gentle virtual indoor drift
            val playerDist = gpsDistanceFromZoneCenterMeters
                ?: (abs(sin(next.elapsedSec * 0.05f)) * (zone.radiusMeters + 22f))
            zone = zone.copy(playerDistanceMeters = playerDist)

            if (zone.isOutsideSafeZone) {
                val acc = zone.tickDamagePerSec * dtSec + (blueZoneAccumulator?.get(0) ?: 0f)
                val whole = acc.toInt()
                if (blueZoneAccumulator != null) {
                    blueZoneAccumulator[0] = acc - whole
                }
                if (whole > 0) pendingDamage += whole
            }
            next = next.copy(safeZone = zone)
        }

        // 4. Apply incoming damage & survival tick
        val allowDbno = next.mode == GameMode.BR || next.mode == GameMode.TDM
        var survival = next.survival
        if (pendingDamage > 0) {
            survival = SurvivalSystem.applyDamage(survival, pendingDamage, allowDbno = allowDbno)
        }
        survival = SurvivalSystem.tick(survival, dtSec, regenAccumulator)

        // Start respawn timer automatically when eliminated in FFA/TDM
        if ((next.mode == GameMode.FFA || next.mode == GameMode.TDM) &&
            survival.lifeState == PlayerLifeState.ELIMINATED &&
            next.respawnCountdownSec <= 0f
        ) {
            next = next.copy(
                respawnCountdownSec = if (next.mode == GameMode.FFA) 3.0f else 4.0f,
            )
        }

        next = next.copy(
            survival = survival,
            pendingDamageToPlayer = pendingDamage,
        )

        return checkWinConditions(next, playerTeam)
    }

    private fun checkWinConditions(
        state: MatchState,
        playerTeam: TeamPreference,
    ): MatchState {
        if (state.isFinished) return state

        val timeExpired = state.elapsedSec >= state.timeLimitSec
        val won: Boolean
        val finished: Boolean
        val headline: String

        when (state.mode) {
            GameMode.FFA -> {
                val hitKills = state.kills >= state.killLimit
                finished = hitKills || timeExpired
                won = hitKills || (timeExpired && state.leaderboard.firstOrNull()?.isPlayer == true)
                headline = if (won) "VICTORY" else "MATCH COMPLETE"
            }
            GameMode.TDM -> {
                val redWon = state.redScore >= state.killLimit
                val blueWon = state.blueScore >= state.killLimit
                finished = redWon || blueWon || timeExpired
                won = if (playerTeam == TeamPreference.BLUE) {
                    state.blueScore >= state.redScore
                } else {
                    state.redScore >= state.blueScore
                }
                headline = if (won) "SQUAD VICTORY" else "DEFEATED"
            }
            GameMode.BR -> {
                val booyah = state.aliveCount <= 1
                val eliminated = state.survival.lifeState == PlayerLifeState.ELIMINATED && state.survival.recallTimerSec <= 0f
                finished = booyah || eliminated
                won = booyah
                headline = if (booyah) "BOOYAH! #1" else "ELIMINATED #${state.aliveCount}"
            }
            GameMode.SOLO -> {
                val dead = state.survival.lifeState == PlayerLifeState.ELIMINATED
                finished = dead
                won = false
                headline = "WAVE ${state.wave} FALLEN"
            }
        }

        if (!finished) return state

        val summary = MatchSummary(
            mode = state.mode,
            customRule = state.customRule,
            isVictory = won,
            headline = headline,
            kills = state.kills,
            headshots = state.headshots,
            shotsFired = state.shotsFired,
            shotsHit = state.shotsHit,
            damageDealt = state.damageDealt,
            wavesCleared = (state.wave - 1).coerceAtLeast(0),
            placement = if (state.mode == GameMode.BR) state.aliveCount else 1,
            totalPlayers = state.totalPlayers,
            redScore = state.redScore,
            blueScore = state.blueScore,
            durationSec = state.elapsedSec,
        )
        return state.copy(isFinished = true, summary = summary)
    }

    fun wrapYawDeg(deg: Float): Float {
        var x = (deg + 180f) % 360f
        if (x < 0f) x += 360f
        return x - 180f
    }

    fun distanceMetersApprox(dx: Float, dy: Float): Float = hypot(dx, dy)
}
