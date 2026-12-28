# Workflow B — Basic CC0 Starter Models

All `.glb` models in this directory originate from **CC0 1.0 Public Domain** packs by
[Kenney](https://kenney.nl) and [Quaternius](https://quaternius.com), mirrored in
[`Touhid-HZ/shooter-asset-library`](https://github.com/Touhid-HZ/shooter-asset-library).

| Local Asset | Category | Source Path (`Touhid-HZ/shooter-asset-library`) | Fallback |
|---|---|---|---|
| `pistol.glb` | Weapon | `assets/weapons/q-guns50-pistol-1.glb` | `ProceduralFallbacks.PISTOL` |
| `rifle.glb` | Weapon | `assets/weapons/q-guns50-assaultrifle-1.glb` | `ProceduralFallbacks.RIFLE` |
| `shotgun.glb` | Weapon | `assets/weapons/q-guns50-shotgun-1.glb` | `ProceduralFallbacks.SHOTGUN` |
| `smg.glb` | Weapon | `assets/weapons/q-guns50-submachinegun-1.glb` | `ProceduralFallbacks.SMG` |
| `sniper.glb` | Weapon | `assets/weapons/q-guns50-sniperrifle-1.glb` | `ProceduralFallbacks.SNIPER` |
| `drone.glb` | Enemy | `assets/sci-fi/q-scifi-ess-enemy-eyedrone.glb` | `ProceduralFallbacks.DRONE` |
| `zombie.glb` | Enemy | `assets/buildings/k-graveyard-character-zombie.glb` | `ProceduralFallbacks.ZOMBIE` |

If any file is missing or fails glTF 2.0 header validation (`glTF` magic bytes), `ModelCatalog`
automatically resolves its procedural 2.5D fallback definition so Armax never crashes.
