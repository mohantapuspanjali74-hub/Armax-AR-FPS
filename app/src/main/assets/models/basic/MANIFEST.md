# Workflow B — Basic CC0 Starter Models

All `.glb` models in this directory originate from **CC0 1.0 Public Domain** packs by
[Kenney](https://kenney.nl) and [Quaternius](https://quaternius.com), mirrored in
[`Touhid-HZ/shooter-asset-library`](https://github.com/Touhid-HZ/shooter-asset-library).

| Local Asset | Weapon / Entity | Source Path (`Touhid-HZ/shooter-asset-library`) | Fallback |
|---|---|---|---|
| `pistol.glb` | Desert Eagle | `assets/weapons/q-guns50-pistol-1.glb` | `ProceduralFallbacks.PISTOL` |
| `rifle.glb` | M416 | `assets/weapons/q-guns50-assaultrifle-1.glb` | `ProceduralFallbacks.RIFLE` |
| `shotgun.glb` | Shotgun | `assets/weapons/q-guns50-shotgun-1.glb` | `ProceduralFallbacks.SHOTGUN` |
| `smg.glb` | MP5 | `assets/weapons/q-guns50-submachinegun-1.glb` | `ProceduralFallbacks.SMG` |
| `ump45.glb` | UMP45 | `assets/weapons/q-guns50-submachinegun-2.glb` | `ProceduralFallbacks.UMP45` |
| `sniper.glb` | AWM | `assets/weapons/q-guns50-sniperrifle-1.glb` | `ProceduralFallbacks.SNIPER` |
| `rpg7.glb` | RPG-7 | `assets/weapons/k-weapon-rocketlaunchermodern.glb` | `ProceduralFallbacks.RPG7` |
| `drone.glb` | Eye Drone | `assets/sci-fi/q-scifi-ess-enemy-eyedrone.glb` | `ProceduralFallbacks.DRONE` |
| `zombie.glb` | Zombie | `assets/buildings/k-graveyard-character-zombie.glb` | `ProceduralFallbacks.ZOMBIE` |

If any file is missing or fails glTF 2.0 header validation (`glTF` magic bytes), `ModelCatalog`
and `HybridRenderer` automatically fall back to `ProceduralFallback25D` so Armax never crashes.
