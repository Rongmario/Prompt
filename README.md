# Prompt

<img src="src/main/resources/assets/prompt/icon.png" alt="Prompt icon" width="128">

Prompt is an unofficial slopped 1:1 recreation of [Create](https://github.com/Creators-of-Create/Create) for Minecraft 1.12.2, built on [Cleanroom](https://github.com/CleanroomMC/Cleanroom). Not affiliated with or endorsed by the Create team.

Build with shafts, cogs, belts and contraptions to turn rotational power into working, moving factories.

> **Status: in development.** Most of Create's blocks and systems are in. Ponder is not,
> and some visuals still differ from Create.

## What is in so far

The reference version is Create 6.0.11.

| Area | Included |
|---|---|
| Kinetics | Shafts, cogwheels, gearboxes, clutches, gearshifts, speed controllers, chain drives, gauges, flywheels, belts, stress and speed |
| Power | Hand crank, valve handles, water wheels, windmill bearing, steam engine, creative motor |
| Processing | Press, mixer, millstone, crushing wheels, encased fan, saw, drill, deployer, mechanical crafter, mechanical arm, basin, blaze burner, sequenced assembly |
| Fluids | Pipes, pumps, multiblock tanks, spouts, item drains, hose pulleys, potions, tea and milk |
| Item logistics | Funnels, tunnels, chutes, depots, weighted ejectors, vaults, crates, item hatches, filters |
| Package logistics | Packagers, repackagers, stock links, stock ticker, postboxes, frogports, chain conveyors, redstone requester, factory gauge |
| Contraptions | Pistons, pulleys, bearings, gantries, elevators, cart contraptions, chassis, sliding doors, super glue, mounted storage, moving drills, saws, harvesters and deployers |
| Trains | Curved and sloped track, bogeys, carriages, stations, signals, observers, schedules and their screens, driving controls, nether portals, postbox mail |
| Redstone and displays | Diodes, analog lever, redstone links, linked controller, display links, display board, nixie tubes, observers, threshold switch |
| Equipment | Wrench, goggles, toolboxes, clipboard, extendo grip, potato cannon, symmetry wand, worldshaper, builder's tea, tree fertilizer |
| Decoration | Building palettes, connected textures, windows, copycats, girders, brackets, casings, table cloths, placards |
| Schematics | Schematic and quill, schematic table, schematicannon, printing with deployers |
| World and recipes | Zinc, copper and layered stone generation, survival crafting and smelting, recipes as JSON, [HEI](https://github.com/CleanroomMC/HadEnoughItems) recipe pages |
| Other | Create's settings in `config/prompt`, sounds, particles, advancements and `/create` commands, English and Traditional Chinese |
| Compatibility | Baubles, ComputerCraft, JourneyMap, Xaero's World Map, Storage Drawers, ores and casting tables of other mods |

Every processing and recipe package on the backlog is done.

### Known limits

- Ponder scenes are not in.
- There are no in-game config screens and no Create main menu screen.
- Trains have one track material and no upside-down bogeys. Girders do not shape themselves under rails.
- Flap display boards do not animate.
- Belts and presses on moving contraptions stay still, and their translucent blocks are unsorted.
- Block entity models are instanced through CrankShaft. Belts, scrolling textures and contraptions
  are still drawn the ordinary way.

The full list of open work is in [docs/parity.md](docs/parity.md).

## What comes next

| Order | Goal | Highlights |
|---|---|---|
| 1 | Ponder | The Ponder UI and Create's scenes |
| 2 | Trains | Track materials, tilted track, upside-down bogeys, girders under track |
| 3 | Visuals | Block entities on contraptions, flap display, signal lamps, instancing |
| 4 | Screens and tests | Config screens, main menu screen, Create's game tests |

## Requirements

- Cleanroom 0.7.4-alpha or newer. Vanilla Forge 1.12.2 is not supported.
- JDK 25 or newer.
- [AssetMover](https://github.com/CleanroomMC/AssetMover), required. It fetches Create's assets on
  first launch.
- [CrankShaft](https://github.com/Warfactory-Official/CrankShaft), required.
- HadEnoughItems, optional, for recipe pages.
- Baubles, CC: Tweaked, JourneyMap and Xaero's World Map, all optional.

## Assets

Create's **assets** are All Rights Reserved and are not covered by its MIT code grant. Prompt
redistributes none of them. On first launch it fetches them from Create's own published jar with
AssetMover. **First launch needs network access.**

## Attribution and non-affiliation

Prompt ports MIT-licensed code from Create, Ponder, Catnip and Flywheel. It is **not** affiliated
with, endorsed by, or supported by the Create team, Engine-Room, or any of their contributors.
Bugs in Prompt are Prompt's. Do not report them upstream.

Full notices are in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## Development

```bash
./gradlew runClient
```

| Path | What |
|---|---|
| `src/main/` | The Create port |
| `module/backport/` | Modern-API shims for 1.12.2 |
| `module/collision/` | Oriented box collision |
| `module/level/` | Virtual and delegating worlds |
| `tools/` | Asset manifest script |
