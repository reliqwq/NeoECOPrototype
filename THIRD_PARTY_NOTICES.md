# Third-Party Notices

Neo ECO Prototype is an addon. It ships no dependency JARs and no third-party source; each project below stays the property of its authors, and users are pointed at the official download pages.

## Code

Dependencies this addon builds or runs against:

| Component | Mod ID | Version this addon builds against | License as published upstream |
|---|---|---|---|
| Neo ECO AE Extension | `neoecoae` | `21.3.1-beta2` (declared floor `[21.3.0,)`) | GNU GPL-3.0 |
| Applied Energistics 2 | `ae2` | `19.2.17` | LGPL v3 / GPL v3 for code; **textures and models CC BY-NC-SA 3.0** |
| GuideME | `guideme` | `21.1.1` | see upstream |
| LDLib2 | `ldlib2` | `2.2.40` (hard dependency, inherited from upstream's floor) | LGPL-3.0 per mod metadata |
| Mega Cells | `megacells` | `4.11.0` (optional) | LGPL-3.0 per mod metadata |
| Extended AE | `extendedae` | `1.21-2.2.28` (compile-time reference only) | GNU LGPLv3 |
| AE2 OmniCells | `ae2omnicells` | `1.1.6` (optional) | see upstream |
| AppliedFlux | `appflux` | `1.21-2.1.5` (optional) | see upstream |
| Beyond Dimensions | `beyonddimensions` | `0.7.30` (optional) | see upstream |
| Data Energistics | `data_energistics` | `1.21.1-3.4.0` (optional; `compileOnly` for one plugin class) | **AGPL-3.0-or-later for code; All Rights Reserved for its own resources — we ship none of them (API connection only).** |
| Just Enough Items | `jei` | `19.57.0.445` (compile-time only) | MIT |
| Jade | `jade` | Curse file `7428884` (compile-time only) | CC-BY-NC-SA-4.0 per mod metadata |
| Mekanism / Applied Mekanistics / AE2-JEI-Integration | — | local runtime only, never bundled | see upstream |

Facts about the code we distribute:

- **Data Energistics**: one class, `integration/dataenergistics/MusicDataEnergisticsPlugin`, implements its published `api.entrypoint.DataEnergisticsPlugin` and registers one AE key type through `api.registry.digitalsupply`. No upstream internals are named, no upstream resources ship, and the gametest probe that imports its internals is excluded from the release jar.
- **Inlined model**: `models/block/simplify_casing.json` carries the geometry of upstream `assets/neoecoae/models/block/casing_base.json` with our own texture slots. It is inlined so an upstream rename cannot silently break our casing; the surface artwork is ours.
- Development JARs are resolved from local files. A fresh clone will not compile until they are placed; the build stops with the exact missing paths. These JARs are published upstream by their authors.
- The addon's own code is `GPL-3.0-only`; see `LICENSE`.

Upstream metadata lists the Neo ECO AE Extension authors as DancingSnow, ZhuRuoLing and Yang120231. Special thanks to `Yang120` for substantial help from the original Neo ECO AE Extension team.

## Artwork

- Artists: `Neo-TiX` (original lead artist) and `kyln默寒寒冰` (original artwork contributor). Both artists have contributed directly to Neo ECO Prototype and granted explicit authorization for the use of the adapted assets. Attribution retained with permission.
- Developer: `reliqwq` — code and miscellaneous artwork. Neo ECO Prototype is maintained by `reliqwq`.
- The addon's own `textures/` tree: **349 PNGs** — **305 original**, **27 adapted from Neo ECO AE Extension**, **17 adapted from Applied Energistics 2**. The original group includes 42 flat or near-flat sheets (fewer than three colours, which the classifier refuses to match by accident).
- **300 original** — drawn by the artists above, or produced inside this repository from their own files. **All Rights Reserved (ARR)**: not to be extracted, reused or redistributed separately without permission. Permission to use them as part of NeoECOPrototype does not transfer ownership or grant a separate redistribution license.
- **27 adapted from Neo ECO AE Extension** — copies and palette variants, including the cell-light variants, the workstation panel icons and module card, and the recent working-station front/top tiles. Upstream's GPLv3 covers the project's **code**; its textures are **All Rights Reserved** and are not released under that license. But `Neo-TiX` drew those textures and is also this addon's lead artist (with `kyln默寒寒冰` as the other contributing artist), and he has explicitly said the eco textures may be used freely. That personal grant from the copyright holder — not the GPL — is what covers our use of these adapted images. We keep the attribution out of respect, not because a license term forces it.
- **17 adapted from Applied Energistics 2** — copies and palette variants, including the pattern-provider faces, part backs, the Grette crystal dust, ME-chest faces, the energized energy-cell face, and the four 4M crafting-storage tiles re-cut from AE2's unit base and ring sprites. AE2's asset notice reads, verbatim: *"Textures and Models (c) 2020, Ridanisaurus Rid, (c) 2013 - 2020 AlgorithmX2 et al / License: CC BY-NC-SA 3.0"*. That license requires attribution, carries a non-commercial term, and requires derivatives to be shared under the same terms. **This addon makes no ARR claim over those seventeen files**; anyone reusing them follows AE2's terms rather than ours. Until 2026-12-27 this group also held the four `*_budding_grette.png` mother-rock tiles, which kept AE2's pixel layout (256/256 light-dark band agreement) and only recoloured it, and `grette_crystal_block.png`, which was a palette variant of AE2's certus block; both were redrawn that day with their own layouts (measured by `tools/artwork_census.py`: the mother-rock tiles agree with AE2's bands on 183–193 of 256 pixels, the crystal block on 55 of 256, versus 234 of 256 for EAEP's untouched lattra re-colour), so they moved to the original ARR group and the AE2 count went 22 → 17. The Grette crystal dust was re-palette onto our Grette board on 2026-12-27; the content classifier no longer flags it by colour (it reads 16), but 83 of its 88 opaque pixels still sit inside AE2's charged-crystal silhouette, so this notice keeps it in the AE2 group by shape provenance and the count stays 17.
- Classification was checked by file content against `ae2-19.2.17.jar` and `neoecoae-21.3.0.jar` with `tools/artwork_census.py`; the script is local tooling and is not part of the release.
- The jar ships **497 PNGs** in total. `legacy_art/` is a built-in fallback resource pack of 144 PNGs, re-cut from a released tag by `tools/legacy_pack.py`; every texture in it stays under the same upstream terms as the group it came from. Three GUI tiles live in the AE2 namespace (`assets/ae2/textures/guis/neoecoprototype/{l1_pattern_provider,l1_powered_me_interface,superconductive_interface}.png`) because AE2's screen loader resolves them from there; they are our own drawings.
- `textures/block/dolls/{reliqwq,yang120,kouooki,tedxenon}.png` are the actual player skins of four named people, shipped so their dolls show the right face without reaching the session service. Each stands on that person's own say-so. **Adding another doll's face requires asking first, not fetching.**

## Distribution

- Do not copy dependency JARs into this repository or bundle them into a release without checking each upstream project's current redistribution terms. Link users to the official project pages instead.

Upstream projects: <https://github.com/DancingSnow0517/NeoECOAEExtension> · <https://github.com/AppliedEnergistics/Applied-Energistics-2> · <https://github.com/AppliedEnergistics/GuideME> · <https://github.com/Low-Drag-MC/LDLib2> · <https://github.com/mezz/JustEnoughItems> · <https://github.com/Snownee/Jade>
