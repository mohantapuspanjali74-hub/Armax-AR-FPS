package com.promyth74.armax.assets

/**
 * Normalized 2D vertex in [0f..1f] space for lightweight, zero-crash procedural 2.5D rendering.
 */
data class NormPoint(
    val x: Float,
    val y: Float,
)

/**
 * One layered polygon in a procedural 2.5D silhouette.
 * `depthOffset` shifts the rear extrusion layer to produce crisp 2.5D parallax volume.
 */
data class PolyLayer25D(
    val points: List<NormPoint>,
    val fillHex: Long,
    val depthFillHex: Long,
    val depthOffsetX: Float = 0.025f,
    val depthOffsetY: Float = 0.02f,
)

/**
 * Fallback 2.5D blueprint used whenever a Workflow B `.glb` asset is missing or unreadable.
 */
data class ProceduralFallback25D(
    val id: String,
    val displayName: String,
    val category: ModelCategory,
    val layers: List<PolyLayer25D>,
    val accentHex: Long,
)

object ProceduralFallbacks {

    val PISTOL = ProceduralFallback25D(
        id = "pistol",
        displayName = "Desert Eagle",
        category = ModelCategory.WEAPON,
        accentHex = 0xFFFFB300,
        layers = listOf(
            PolyLayer25D(
                points = listOf(NormPoint(0.20f, 0.32f), NormPoint(0.84f, 0.32f), NormPoint(0.84f, 0.47f), NormPoint(0.20f, 0.47f)),
                fillHex = 0xFF6B7885,
                depthFillHex = 0xFF2B3540,
            ),
            PolyLayer25D(
                points = listOf(NormPoint(0.23f, 0.47f), NormPoint(0.41f, 0.47f), NormPoint(0.35f, 0.80f), NormPoint(0.18f, 0.78f)),
                fillHex = 0xFF2F3A45,
                depthFillHex = 0xFF171E24,
            ),
        ),
    )

    val RIFLE = ProceduralFallback25D(
        id = "rifle",
        displayName = "M416",
        category = ModelCategory.WEAPON,
        accentHex = 0xFF00E5FF,
        layers = listOf(
            PolyLayer25D(
                points = listOf(NormPoint(0.08f, 0.40f), NormPoint(0.92f, 0.40f), NormPoint(0.92f, 0.49f), NormPoint(0.08f, 0.52f)),
                fillHex = 0xFF475563,
                depthFillHex = 0xFF222B33,
            ),
            PolyLayer25D(
                points = listOf(NormPoint(0.44f, 0.49f), NormPoint(0.54f, 0.49f), NormPoint(0.58f, 0.74f), NormPoint(0.47f, 0.74f)),
                fillHex = 0xFF28323C,
                depthFillHex = 0xFF141B21,
            ),
            PolyLayer25D(
                points = listOf(NormPoint(0.06f, 0.42f), NormPoint(0.24f, 0.40f), NormPoint(0.24f, 0.62f), NormPoint(0.06f, 0.60f)),
                fillHex = 0xFF33404C,
                depthFillHex = 0xFF1A2229,
            ),
            // Optic rail
            PolyLayer25D(
                points = listOf(NormPoint(0.36f, 0.31f), NormPoint(0.56f, 0.31f), NormPoint(0.56f, 0.40f), NormPoint(0.36f, 0.40f)),
                fillHex = 0xFF222B33,
                depthFillHex = 0xFF11161C,
            ),
        ),
    )

    val SHOTGUN = ProceduralFallback25D(
        id = "shotgun",
        displayName = "Shotgun",
        category = ModelCategory.WEAPON,
        accentHex = 0xFFFFB300,
        layers = listOf(
            PolyLayer25D(
                points = listOf(NormPoint(0.10f, 0.40f), NormPoint(0.90f, 0.38f), NormPoint(0.90f, 0.48f), NormPoint(0.10f, 0.52f)),
                fillHex = 0xFF566470,
                depthFillHex = 0xFF29323A,
            ),
            PolyLayer25D(
                points = listOf(NormPoint(0.48f, 0.48f), NormPoint(0.72f, 0.48f), NormPoint(0.70f, 0.57f), NormPoint(0.46f, 0.57f)),
                fillHex = 0xFF8E5A2B,
                depthFillHex = 0xFF4C2E14,
            ),
            PolyLayer25D(
                points = listOf(NormPoint(0.08f, 0.44f), NormPoint(0.28f, 0.44f), NormPoint(0.26f, 0.66f), NormPoint(0.06f, 0.62f)),
                fillHex = 0xFF7B4B22,
                depthFillHex = 0xFF422710,
            ),
        ),
    )

    val SMG = ProceduralFallback25D(
        id = "smg",
        displayName = "MP5",
        category = ModelCategory.WEAPON,
        accentHex = 0xFF00E5FF,
        layers = listOf(
            PolyLayer25D(
                points = listOf(NormPoint(0.18f, 0.36f), NormPoint(0.84f, 0.36f), NormPoint(0.84f, 0.50f), NormPoint(0.18f, 0.50f)),
                fillHex = 0xFF3E4C59,
                depthFillHex = 0xFF1E262D,
            ),
            PolyLayer25D(
                points = listOf(NormPoint(0.48f, 0.50f), NormPoint(0.57f, 0.50f), NormPoint(0.57f, 0.78f), NormPoint(0.48f, 0.78f)),
                fillHex = 0xFF26313A,
                depthFillHex = 0xFF12181D,
            ),
            PolyLayer25D(
                points = listOf(NormPoint(0.26f, 0.50f), NormPoint(0.38f, 0.50f), NormPoint(0.34f, 0.72f), NormPoint(0.22f, 0.70f)),
                fillHex = 0xFF2B3741,
                depthFillHex = 0xFF151C22,
            ),
        ),
    )

    val UMP45 = ProceduralFallback25D(
        id = "ump45",
        displayName = "UMP45",
        category = ModelCategory.WEAPON,
        accentHex = 0xFF00E5FF,
        layers = listOf(
            PolyLayer25D(
                points = listOf(NormPoint(0.12f, 0.35f), NormPoint(0.80f, 0.35f), NormPoint(0.80f, 0.51f), NormPoint(0.12f, 0.51f)),
                fillHex = 0xFF42515E,
                depthFillHex = 0xFF1C242B,
            ),
            PolyLayer25D(
                points = listOf(NormPoint(0.46f, 0.51f), NormPoint(0.54f, 0.51f), NormPoint(0.54f, 0.80f), NormPoint(0.46f, 0.80f)),
                fillHex = 0xFF25303A,
                depthFillHex = 0xFF12181E,
            ),
            PolyLayer25D(
                points = listOf(NormPoint(0.80f, 0.40f), NormPoint(0.92f, 0.40f), NormPoint(0.92f, 0.47f), NormPoint(0.80f, 0.47f)),
                fillHex = 0xFF2E3A46,
                depthFillHex = 0xFF171E25,
            ),
            PolyLayer25D(
                points = listOf(NormPoint(0.06f, 0.37f), NormPoint(0.18f, 0.37f), NormPoint(0.18f, 0.62f), NormPoint(0.06f, 0.59f)),
                fillHex = 0xFF33404D,
                depthFillHex = 0xFF192027,
            ),
        ),
    )

    val SNIPER = ProceduralFallback25D(
        id = "sniper",
        displayName = "AWM",
        category = ModelCategory.WEAPON,
        accentHex = 0xFF00E676,
        layers = listOf(
            PolyLayer25D(
                points = listOf(NormPoint(0.04f, 0.44f), NormPoint(0.96f, 0.43f), NormPoint(0.96f, 0.49f), NormPoint(0.04f, 0.52f)),
                fillHex = 0xFF4B6B4F,
                depthFillHex = 0xFF203022,
            ),
            PolyLayer25D(
                points = listOf(NormPoint(0.32f, 0.31f), NormPoint(0.62f, 0.31f), NormPoint(0.62f, 0.41f), NormPoint(0.32f, 0.41f)),
                fillHex = 0xFF26333D,
                depthFillHex = 0xFF121A20,
            ),
            PolyLayer25D(
                points = listOf(NormPoint(0.05f, 0.46f), NormPoint(0.26f, 0.45f), NormPoint(0.24f, 0.66f), NormPoint(0.05f, 0.62f)),
                fillHex = 0xFF3D5940,
                depthFillHex = 0xFF18261A,
            ),
        ),
    )

    val RPG7 = ProceduralFallback25D(
        id = "rpg7",
        displayName = "RPG-7",
        category = ModelCategory.WEAPON,
        accentHex = 0xFFFF2A4B,
        layers = listOf(
            // Launch tube
            PolyLayer25D(
                points = listOf(NormPoint(0.08f, 0.42f), NormPoint(0.76f, 0.42f), NormPoint(0.76f, 0.56f), NormPoint(0.08f, 0.56f)),
                fillHex = 0xFF55604E,
                depthFillHex = 0xFF262C22,
            ),
            // Warhead cone
            PolyLayer25D(
                points = listOf(NormPoint(0.76f, 0.38f), NormPoint(0.95f, 0.49f), NormPoint(0.76f, 0.60f)),
                fillHex = 0xFF3E4A36,
                depthFillHex = 0xFF1D2419,
            ),
            // Rear exhaust cone
            PolyLayer25D(
                points = listOf(NormPoint(0.03f, 0.37f), NormPoint(0.11f, 0.42f), NormPoint(0.11f, 0.56f), NormPoint(0.03f, 0.61f)),
                fillHex = 0xFF3B434A,
                depthFillHex = 0xFF1B2024,
            ),
            // Fore grip
            PolyLayer25D(
                points = listOf(NormPoint(0.46f, 0.56f), NormPoint(0.54f, 0.56f), NormPoint(0.51f, 0.78f), NormPoint(0.43f, 0.78f)),
                fillHex = 0xFF7B4B22,
                depthFillHex = 0xFF3F2510,
            ),
        ),
    )

    val DRONE = ProceduralFallback25D(
        id = "drone",
        displayName = "Eye Drone",
        category = ModelCategory.ENEMY,
        accentHex = 0xFFFF2A4B,
        layers = listOf(
            PolyLayer25D(
                points = listOf(NormPoint(0.14f, 0.38f), NormPoint(0.86f, 0.38f), NormPoint(0.76f, 0.54f), NormPoint(0.24f, 0.54f)),
                fillHex = 0xFF3F4C5A,
                depthFillHex = 0xFF1D252E,
                depthOffsetX = 0.03f,
                depthOffsetY = 0.03f,
            ),
            PolyLayer25D(
                points = listOf(NormPoint(0.34f, 0.24f), NormPoint(0.66f, 0.24f), NormPoint(0.74f, 0.48f), NormPoint(0.50f, 0.68f), NormPoint(0.26f, 0.48f)),
                fillHex = 0xFF5D6B78,
                depthFillHex = 0xFF2B343C,
            ),
            PolyLayer25D(
                points = listOf(NormPoint(0.43f, 0.38f), NormPoint(0.57f, 0.38f), NormPoint(0.57f, 0.52f), NormPoint(0.43f, 0.52f)),
                fillHex = 0xFFFF2A4B,
                depthFillHex = 0xFF8C1F28,
            ),
        ),
    )

    val ZOMBIE = ProceduralFallback25D(
        id = "zombie",
        displayName = "Zombie",
        category = ModelCategory.ENEMY,
        accentHex = 0xFF00E676,
        layers = listOf(
            PolyLayer25D(
                points = listOf(NormPoint(0.34f, 0.36f), NormPoint(0.66f, 0.36f), NormPoint(0.62f, 0.68f), NormPoint(0.38f, 0.68f)),
                fillHex = 0xFF3A4E59,
                depthFillHex = 0xFF1C272E,
            ),
            PolyLayer25D(
                points = listOf(NormPoint(0.38f, 0.14f), NormPoint(0.62f, 0.14f), NormPoint(0.62f, 0.36f), NormPoint(0.38f, 0.36f)),
                fillHex = 0xFF69A870,
                depthFillHex = 0xFF345938,
            ),
            PolyLayer25D(
                points = listOf(NormPoint(0.38f, 0.68f), NormPoint(0.48f, 0.68f), NormPoint(0.46f, 0.90f), NormPoint(0.36f, 0.90f)),
                fillHex = 0xFF2E3840,
                depthFillHex = 0xFF151B20,
            ),
            PolyLayer25D(
                points = listOf(NormPoint(0.52f, 0.68f), NormPoint(0.62f, 0.68f), NormPoint(0.64f, 0.90f), NormPoint(0.54f, 0.90f)),
                fillHex = 0xFF2E3840,
                depthFillHex = 0xFF151B20,
            ),
        ),
    )

    val SUPPLY_CRATE = ProceduralFallback25D(
        id = "supply_crate",
        displayName = "Supply Crate",
        category = ModelCategory.PROP,
        accentHex = 0xFFFFB300,
        layers = listOf(
            // Crate body
            PolyLayer25D(
                points = listOf(NormPoint(0.20f, 0.34f), NormPoint(0.80f, 0.34f), NormPoint(0.80f, 0.80f), NormPoint(0.20f, 0.80f)),
                fillHex = 0xFF2D4759,
                depthFillHex = 0xFF16242E,
                depthOffsetX = 0.04f,
                depthOffsetY = -0.04f,
            ),
            // Reinforcement lid
            PolyLayer25D(
                points = listOf(NormPoint(0.18f, 0.28f), NormPoint(0.82f, 0.28f), NormPoint(0.82f, 0.38f), NormPoint(0.18f, 0.38f)),
                fillHex = 0xFFD84315,
                depthFillHex = 0xFF7B240C,
            ),
            // Tactical amber cross-stripe
            PolyLayer25D(
                points = listOf(NormPoint(0.45f, 0.38f), NormPoint(0.55f, 0.38f), NormPoint(0.55f, 0.80f), NormPoint(0.45f, 0.80f)),
                fillHex = 0xFFFFB300,
                depthFillHex = 0xFF996B00,
            ),
        ),
    )

    val allById: Map<String, ProceduralFallback25D> = listOf(
        PISTOL,
        RIFLE,
        SHOTGUN,
        SMG,
        UMP45,
        SNIPER,
        RPG7,
        DRONE,
        ZOMBIE,
        SUPPLY_CRATE,
    ).associateBy { it.id }
}
