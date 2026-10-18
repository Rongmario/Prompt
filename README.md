# Prompt

A 1:1 recreation of [Create](https://github.com/Creators-of-Create/Create) for Minecraft 1.12.2,
on the [Cleanroom](https://github.com/CleanroomMC/Cleanroom) loader.

> **Status: stage 0.** Research and planning only. No content exists yet.
> Read [PLAN.md](PLAN.md) for the staged roadmap.

## Attribution and non-affiliation

Prompt ports MIT-licensed code from Create, Ponder, Catnip and Flywheel. It is **not** affiliated
with, endorsed by, or supported by the Create team, Engine-Room, or any of their contributors.
Bugs in Prompt are Prompt's. Do not report them upstream.

Full notices are in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

Create's **assets** are All Rights Reserved and are not covered by its MIT code grant. Prompt
redistributes none of them. On first launch it fetches them from Create's own published jar with
[AssetMover](https://github.com/CleanroomMC/AssetMover), so the assets come from your own copy of
Create. **First launch needs network access.** See
[docs/research/09-assets.md](docs/research/09-assets.md).

## Requirements

- Cleanroom 0.7.4-alpha or newer. Vanilla Forge 1.12.2 is not supported.
- JDK 25 or newer.
- [CrankShaft](https://github.com/Warfactory-Official/CrankShaft) for instanced rendering. Prompt
  runs without it on a legacy render path, with worse performance.
- [AssetMover](https://github.com/CleanroomMC/AssetMover), required. It fetches Create's assets on
  first launch.

## Layout

| Path | What |
|---|---|
| `src/main/` | The Create port |
| `backport/` | Modern-API shims for 1.12.2, no Create knowledge. Planned, stage 1 |
| `ponder/` | Catnip and Ponder, shaped as a Cleanroom API. Planned, stage 2 |
| `docs/research/` | Digested study of every upstream project, and the API gap analysis |
| `tools/` | `fetch-research.sh` recreates the reference checkouts, `asset-manifest.sh` lists a Create jar's assets, `compare-crankshaft.sh` reports Flywheel drift |

## Getting started

```bash
./gradlew runClient
```

Reference checkouts the docs cite:

```bash
./tools/fetch-research.sh
```

## Documentation

- [PLAN.md](PLAN.md), the staged roadmap and the open decisions
- [docs/research/README.md](docs/research/README.md), the research index
- [docs/research/06-api-gap.md](docs/research/06-api-gap.md), what 1.12.2 lacks and how it is shimmed
- [docs/research/07-kirino-requirements.md](docs/research/07-kirino-requirements.md), what Cleanroom
  and Kirino must add
- [docs/research/09-assets.md](docs/research/09-assets.md), how assets are fetched, and why content
  registers under the `create` namespace
- [docs/divergences.md](docs/divergences.md), every deliberate difference from upstream
