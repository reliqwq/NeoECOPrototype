<div align="center">

<img src="docs/images/readme-logo.png" alt="Neo ECO Prototype logo" width="720" style="max-width: 100%;">

# Neo ECO Prototype

**L1 storage, crafting and computation for Applied Energistics 2.**

<a href="https://modrinth.com/mod/neo-eco-prototype"><img src="https://img.shields.io/modrinth/dt/3HO3APHb?style=for-the-badge&amp;logo=modrinth&amp;logoColor=white&amp;label=Modrinth&amp;color=1bd96a" alt="Modrinth downloads"></a>
<a href="https://www.curseforge.com/minecraft/mc-mods/neoecoprototype"><img src="https://img.shields.io/curseforge/dt/1695260?style=for-the-badge&amp;logo=curseforge&amp;logoColor=white&amp;label=CurseForge&amp;color=f16436" alt="CurseForge downloads"></a>
<a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-a31f34?style=for-the-badge" alt="GPL-3.0-only"></a>

[English](README.md) · [简体中文](README_ZH_CN.md)

</div>

---

An unofficial addon for Applied Energistics 2, built on Neo ECO AE Extension. It provides **L1-tier** storage, crafting and computation, along with infinite storage matrices, KubeJS integration, world generation and decorative content.

A separate [1.20.1 + Forge 47.4.20 port](https://github.com/reliqwq/NeoECOPrototype1201) is available; it is a trimmed line with its own releases.

**[Releases](https://github.com/reliqwq/NeoECOPrototype/releases)** · **[Documentation](docs/README.md)** · **[KubeJS guide](docs/guides/kubejs.md)** · **[Report an issue](https://github.com/reliqwq/NeoECOPrototype/issues)** · **[Contributing](CONTRIBUTING.md)**

## Highlights

| Storage | Crafting | Computation |
| --- | --- | --- |
| L1 Storage Subsystem Host<br>Energized Superconductive Interface<br>Energized ME Chest | F1 Crafting Subsystem Host<br>L1 Pattern Provider<br>L1 Processor Assembler | C1 Computation Subsystem Host<br>Energized Computation Core<br>Energized Threading Core<br>Experimental Trinity system |

> **Experimental content:** Trinity is still unfinished and is currently hidden from JEI.

## Requirements

| Required | Version |
| --- | --- |
| Minecraft | 1.21.1 |
| NeoForge | 21.1.x — built against 21.1.251 |
| Applied Energistics 2 | 19.2.17 or newer |
| Neo ECO AE Extension | **21.3.1 or newer** |
| LDLib2 | 2.2.40 or newer |
| Java | 21 |

The addon is required on **both client and server**. Release jars do not bundle dependencies.

## Install

1. Install Minecraft 1.21.1 and a compatible NeoForge 21.1.x release.
2. Install AE2, LDLib2 and Neo ECO AE Extension at the versions above. GuideME is recommended for the in-game guide.
3. Add optional integrations only for the content you want:
   - **MegaCells** — small-bulk matrices.
   - **AE2 Omni Cells** — universal, complex universal and quantum matrices; spent nuclear waste matrices with Mekanism + Applied Mekanistics.
   - **Mekanism + Applied Mekanistics** — chemical cells and matrices.
   - **Ars Nouveau + Ars Énergistique** — source cells and matrices.
   - **AppliedFlux** — FE storage matrices.
   - **KubeJS** — custom scripts and recipes.
   - **Advanced AE** — reaction chamber recipes and pattern provider upgrade integration.
   - **AE2 Crystal Science** — conditional crystal pulverizer and resonating aggregator recipes; the full grette seed and purified crystal line lives on the `compat/ae2cs-crystal-growth` branch.
4. Put the Neo ECO Prototype release jar in `mods` and launch the game.

## Optional details

<details>
<summary>Drive whitelist, KubeJS and building from source</summary>

### L1 drive whitelist

An L1 drive mounts L1 cells by default. Other cells can be inserted but remain unmounted until a server administrator allows them:

```toml
[l1_storage]
additional_storage_cells = ["neoecoae:eco_mega_long_bulk_cell"]
```

### KubeJS

Scripts can register items and recipes, including eco's integrated working station recipe type. There are four item builders: `storage_matrix` (finite/infinite storage matrices), `infinite_storage_matrix` (one bound key), `eco_supply_cell` (eco-engine supply cells) and `computation_cell` (tier 1/4/6/9 flash arrays), plus an assembler recipe schema. Startup scripts also get a global `Coolants` object — `Coolants.register('fluid_id')` adds a fluid to the workstation coolant whitelist. Scripts cannot change multiblock definitions or controller behavior.

Full parameters and copyable examples live in [docs/guides/kubejs.md](docs/guides/kubejs.md) and [kubejs-example.js](docs/guides/kubejs-example.js).

### Build

Place lawful copies of the exact dependencies listed in `build.gradle` into `libs/`, then run:

```bash
# Windows
gradlew.bat build --offline

# macOS / Linux
./gradlew build --offline
```

The output is `build/libs/neoecoprototype-<version>.jar`. Dependency-floor reasoning and release procedures live in [_internal/dev-process/ae2-extension-playbook.md](_internal/dev-process/ae2-extension-playbook.md) and [_internal/publishing/publishing.md](_internal/publishing/publishing.md).

</details>

## License & credits

Code is licensed under **GPL-3.0-only**. Artwork assets remain All Rights Reserved unless a specific upstream license is stated in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

Maintained by **reliqwq**. Artwork by **Neo-TiX** and **kyln默寒寒冰**, with permission. Thanks to **DancingSnow** and **Yang120** of the Neo ECO AE Extension team.

Neo ECO Prototype is not affiliated with or endorsed by Mojang, Microsoft, Applied Energistics 2 or Neo ECO AE Extension. Minecraft and related names are trademarks of their respective owners.
