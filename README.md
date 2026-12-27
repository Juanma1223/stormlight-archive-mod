# Stormlight Archive Mod (Minecraft 1.21.1 · NeoForge)

A Minecraft `1.21.1` NeoForge mod inspired by ***The Way of Kings*** and ***Words of Radiance***.

## Core Features

### 1. Stormlight, Spheres & Highstorms
- **Ten Rosharan Polestones:** Diamond, Garnet, Ruby, Sapphire, Emerald, Heliodor, Topaz, Zircon, Amethyst, and Smokestone — mine **Polestone Ore** underground in stone & deepslate.
- **Spheres (Chip, Mark, Broam):** Craft cut polestones with glass into Dun Spheres. Press **`R`** (or right-click an infused sphere) to breathe in Stormlight for rapid healing, mist trails, and Surgebinding.
- **Sphere Lantern (Infusion Cage):** Insert up to 16 spheres and leave outdoors under open sky during a Highstorm to safely infuse them; bring indoors for glowing Stormlight illumination.
- **Highstorms:** Periodic storms sweep east-to-west across the Overworld with stormwall warnings, gale-force westward winds, debris damage if unsheltered, and rapid infusion of all exposed spheres.

### 2. Surgebinding & Radiant Oaths (Books 1–2)
Attract a spren using a **Spren Focus** item (*Honorspren Ribbon*, *Cryptic Pattern*, or *Cultivationspren Vine*) — or organically attract an Honorspren by slaying monsters near villagers — then **speak the Immortal Words in chat** (press **`O`** anytime for Oath guidance):
- **1st Ideal (All Orders):** *"Life before death, strength before weakness, journey before destination."*
- **Windrunner (Honorspren):**
  - 2nd Ideal: *"I will protect those who cannot protect themselves."* → Unlocks **Gravitation** (Basic Self-Lashing, Target Sky-Lashing, Sneak = Reverse Lashing projectile shield) & **Adhesion** (Full Lashing binding).
  - 3rd Ideal: *"I will protect even those I hate, so long as it is right."* → Unlocks **Living Sylblade** (Shift + **`B`** morphs between **Sylblade** and **Sylspear**!).
- **Lightweaver (Cryptic):**
  - 2nd Ideal: Speak a personal Truth starting with `"Truth: ..."` → Unlocks **Illumination** (Lightweaving Illusion Decoy, Sneak = Stealth Veil) & **Transformation** (Soulcasting stone/dirt/sand/netherrack into iron, wood, hay, glass, gold).
  - 3rd Ideal: Speak a deeper Truth (`"Truth: ..."`) → Unlocks **Living Patternblade**.
- **Edgedancer (Cultivationspren):**
  - 2nd Ideal: *"I will remember those who have been forgotten."* → Unlocks **Abrasion** (frictionless skating toggle) & **Progression** (Regrowth healing & AoE crop/plant growth).
  - 3rd Ideal: *"I will listen to those who have been ignored."* → Unlocks **Living Cultivationspren Shardrod**.

### 3. 3D Shardblades, Jezrien's Honorblade & Shardplate
- **8 Custom 3D Shardblade Models:** *Alethi Shardblade*, *Oathbringer*, *Sunraiser*, *Sylblade*, *Sylspear*, *Patternblade*, *Cultivationspren Shardrod*, and *Jezrien's Honorblade*.
- **Dead Shardblades:** Found in high-tier dungeon chests (Ancient Cities, Strongholds, Bastions, End Cities). Hold any Polestone in your offhand and right-click to set the pommel gem and bond it; press **`B`** for the iconic **10-heartbeat summon** (or instant dismiss into mist). Holding a dead blade as a 2nd+ Ideal Radiant triggers agonizing screams and blocks Surges.
- **Jezrien's Honorblade:** Grants **Gravitation** and **Adhesion** without a spren bond (consuming 1.6× Stormlight).
- **Shardplate:** Full 4-piece Stormlight-powered armor granting Strength, Speed, and Chasm-Leap Jump Boost; cracks/shatters under heavy hits (especially Shardblades) and automatically regrows from Stormlight.

## Keybinds
| Key | Action |
| :--- | :--- |
| `R` | Draw Stormlight from infused spheres |
| `G` | Cycle Active Surge |
| `V` | Cast / Toggle Active Surge (hold `Shift` for alternate mode) |
| `B` | Summon / Dismiss Shardblade (`Shift + B` morphs Sylblade ↔ Sylspear) |
| `O` | View Radiant Oath Status & Next Words |

## Admin & Testing Commands
- `/stormlight status` — Show Stormlight, Order, Ideal, and next Oath words
- `/stormlight fill` — Refill Stormlight to maximum
- `/stormlight order <windrunner|lightweaver|edgedancer|none>` — Set Radiant Order
- `/stormlight ideal <0-3>` — Set Ideal level
- `/stormlight highstorm <start|approach|stop|status>` — Control Overworld Highstorms

## Building & Running
> **Note:** Requires a full **JDK 21** (not just a JRE). If your system default `java` is a JRE without `javac`/`ct.sym`, pass `-Dorg.gradle.java.home=<path-to-jdk-21>` (or install `openjdk-21-jdk`).

```bash
# Build the mod JAR (output: build/libs/stormlight-0.1.0.jar)
./gradlew build

# Launch Minecraft 1.21.1 client with the mod loaded
./gradlew runClient
```
