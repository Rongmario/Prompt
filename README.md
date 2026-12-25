# Prompt

<img src="src/main/resources/assets/prompt/icon.png" alt="Prompt icon" width="128">

Prompt is an unofficial slopped 1:1 recreation of [Create](https://github.com/Creators-of-Create/Create) for Minecraft 1.12.2, built on [Cleanroom](https://github.com/CleanroomMC/Cleanroom). Not affiliated with or endorsed by the Create team.

Build with shafts, cogs, belts and contraptions to turn rotational power into working, moving factories.

> **Status: in development.** Most of Create's blocks and systems are in, but many
> are trimmed. Expect missing screens, animations and behaviour. [docs/parity.md](docs/parity.md)
> tracks every gap.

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
| Contraptions | Pistons, pulleys, bearings, gantries, elevators, cart contraptions, chassis, super glue, mounted storage, moving drills, saws, harvesters and deployers |
| Trains | Track, switches, bogeys, carriages, stations, signals, observers, schedules |
| Redstone and displays | Diodes, analog lever, redstone links, linked controller, display links, display board, nixie tubes, observers, threshold switch |
| Equipment | Wrench, goggles, toolboxes, clipboard, extendo grip, potato cannon, symmetry wand, worldshaper, builder's tea, tree fertilizer |
| Decoration | Building palettes, copycats, girders, casings, placards |
| World and recipes | Zinc, copper and layered stone generation, survival crafting and smelting, recipes as JSON, [HEI](https://github.com/CleanroomMC/HadEnoughItems) recipe pages |
| Other | Create's settings in `config/prompt`, Create's sounds, English and Traditional Chinese |

Every processing and recipe package on the backlog is done.

### Known limits

- Trains run on straight, diagonal and sloped block track. Curved track is not in.
- Trains have no station, assembly or schedule screens. You work them by clicking.
- Create's value boxes and full filter screens are not in.
- Ponder scenes and advancements are not in.
- Schematics have only the table block.
- Many machines do not animate or draw as they do in Create.
- Block entity models are instanced through CrankShaft. Belts, scrolling textures and contraptions
  are still drawn the ordinary way.

## What comes next

The backlog is ranked by how much each item matters to gameplay.

| Order | Goal | Highlights |
|---|---|---|
| 1 | Close the last item loss bug | What automation can put into and take from ports |
| 2 | Item movement and machine control | Value boxes, filter screens, sloped and vertical belts, belts that carry players and mobs, goggle overlay |
| 3 | Fluids and steam power | Pressure-based pipe transport, pump range and rate, boiler rules, open-ended pipes |
| 4 | Contraptions | Roller paving, contraption controls, elevator screen, storage you can open while it moves |
| 5 | Package logistics | Stock keeper and requester screens, gauge panels and recipes, table cloth shops |
| 6 | Trains | Curved track, station and schedule screens, driving controls, more signal types |
| 7 | Redstone, displays and tools | Settings screens, more display sources, full potato cannon, toolbox menu |
| 8 | Building, schematics and compatibility | Placement helpers, sliding doors, schematicannon, Baubles, ComputerCraft |
| 9 | Ponder and advancements | The Ponder UI, Create's scenes and advancements |
| 10 | Visuals, sounds and debug | Animations, particles, connected textures, instancing for belts and contraptions |

See [docs/parity.md](docs/parity.md) for the full list and [PLAN.md](PLAN.md) for the architecture.

## Requirements

- Cleanroom 0.7.4-alpha or newer. Vanilla Forge 1.12.2 is not supported.
- JDK 25 or newer.
- [AssetMover](https://github.com/CleanroomMC/AssetMover), required. It fetches Create's assets on
  first launch.
- [CrankShaft](https://github.com/Warfactory-Official/CrankShaft), required.
- HadEnoughItems, optional, for recipe pages.

## Assets

Create's **assets** are All Rights Reserved and are not covered by its MIT code grant. Prompt
redistributes none of them. On first launch it fetches them from Create's own published jar with
AssetMover. **First launch needs network access.** See
[docs/research/09-assets.md](docs/research/09-assets.md).

## Attribution and non-affiliation

Prompt ports MIT-licensed code from Create, Ponder, Catnip and Flywheel. It is **not** affiliated
with, endorsed by, or supported by the Create team, Engine-Room, or any of their contributors.
Bugs in Prompt are Prompt's. Do not report them upstream.

Full notices are in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## Development

```bash
./gradlew runClient
```

Reference checkouts the docs cite:

```bash
./tools/fetch-research.sh
```

| Path | What |
|---|---|
| `src/main/` | The Create port |
| `module/backport/` | Modern-API shims for 1.12.2 |
| `module/collision/` | Oriented box collision |
| `module/level/` | Virtual and delegating worlds |
| `docs/research/` | Study of every upstream project, and the API gap analysis |
| `tools/` | Research checkout, asset manifest and CrankShaft drift scripts |

- [docs/parity.md](docs/parity.md), the backlog
- [docs/divergences.md](docs/divergences.md), every deliberate difference from upstream
- [docs/research/README.md](docs/research/README.md), the research index
