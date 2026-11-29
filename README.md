# Nyx's Eclipse — Fabric 26.1.x

A black-sun relic of the shadow assassins. One item, three powers.

| Input | Power | What it does | Cooldown |
|---|---|---|---|
| Right-click (aim at a mob/player) | **Shadowstep Execution** | Teleports you behind the target (up to 128 blocks, through walls), deals 5000 damage, heals you 5 hearts | 0.5 s |
| Right-click (no target) | **Void Blink** | Shadow-teleports you 32 blocks where you look | 0.5 s |
| Sneak + right-click | **Black Sun** | A dying black star falls on the spot you aim at (up to 256 blocks away). For 3 s it grows, blinding everything within 80 blocks and dragging everything within 48 blocks into it. Then it implodes: every living thing within 80 blocks takes 5000 damage, and a 24-block-radius sphere of terrain is erased (bedrock stays). You are never hurt by your own Black Sun and get Slow Falling so the crater doesn't kill you | 10 s |
| Hold in either hand | **Veil of Night** | Invisibility, Night Vision, Speed III, Resistance IV, Regeneration III, Fire Resistance, Jump Boost II, Saturation | — |
| Melee (main hand) | — | +2047 attack damage (the game's limit), very fast swings, +6 block reach | — |

## Getting it
- Creative: Combat tab, or `/give @s nyx_eclipse:nyx_eclipse`
- Survival recipe (crafting table):
  ```
  Echo Shard   Nether Star   Echo Shard
  Netherite    Dragon Egg    Netherite
  Echo Shard   Nether Star   Echo Shard
  ```

## Building
Requires **Java 25**.

- **GitHub (easiest):** push this folder to a new repo. The included workflow builds it. Download the jar from the run's **Artifacts** (`nyx-eclipse-mod`).
- **Locally:** `./gradlew build` → `build/libs/nyx-eclipse-1.0.0.jar`

Put the jar in `.minecraft/mods` together with **Fabric API** for 26.1.x and **Fabric Loader 0.18.4+**.

## Tuning
- `NyxEclipseItem.java`: damage, Shadowstep range, Black Sun aim range, cooldowns
- `BlackSun.java`: charge time, kill/pull radius, crater size, `DESTROY_TERRAIN` (set to `false` to keep the kill wave but leave the land intact), and `LAYERS_PER_TICK` (lower it if the crater causes lag)

Note: the crater deletes blocks outright, so chests caught in it lose their contents and nothing drops.

---

# Nightfall Kit (in `nightfall-kit/`)

Shadow-assassin artifacts for **Trinkets Updated** (Fabric 26.1.x). Needs Fabric API and Trinkets Updated 4.0+ for 26.1.

| Artifact | Slot | Effect |
|---|---|---|
| **Shadow Cloak** | Back | The lower your health, the faster you move and the harder you hit (up to +100% speed and +150% melee damage near death) |
| **Grappling Hook** | Held item (either hand) | Right-click: hook a block or entity up to 48 blocks away and get pulled to it. Keeps your current momentum and doesn't reset fall distance, so hold it in your offhand with a mace in your main hand to combo into a smash. Sneak + right-click an entity to drag it to you; right-click again to let go. No cooldown |
| **Raven Mask** | Face | In the air, tap sneak to dash where you look. Adds to your momentum, doesn't reset fall distance. One dash per jump, recharges on landing |
| **Shadowmeld Ring** | Ring | Crouch and stay still for 1.5 s: you turn invisible and mobs within 24 blocks lose track of you. Moving or standing up breaks it |
| **Hollow Steps** | Shoes | Step up full blocks, +25% speed, no fall damage |
| **Bloodfang Pendant** | Necklace | Melee hits heal you for 25% of the damage dealt |

All are in the Creative "Tools & Utilities" tab and have survival recipes (see `nightfall-kit/src/main/resources/data/nightfall_kit/recipe/`).
