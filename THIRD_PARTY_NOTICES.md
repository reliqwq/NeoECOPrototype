# Third-Party Notices

Neo ECO Prototype is an addon. It ships no dependency JARs and no third-party source; each project below stays the property of its authors, and users are pointed at the official download pages.

## Code

Dependencies this addon builds or runs against:

| Component | Mod ID | Version this addon builds against | License as published upstream |
|---|---|---|---|
| Neo ECO AE Extension | `neoecoae` | `21.3.3-164f178b0` (declared floor `[21.3.3,)`) | GNU GPL-3.0 for code; artwork by permission, see below |
| Applied Energistics 2 | `ae2` | `19.2.17` | MIT for the API; LGPL v3 for the mod; **CC BY-NC-SA 3.0 for textures and models**; CC0 for text and translations |
| GuideME | `guideme` | `21.1.1` | see upstream |
| LDLib2 | `ldlib2` | `2.2.40` (hard dependency, inherited from upstream's floor) | LGPL-3.0 per mod metadata |
| Mega Cells | `megacells` | `4.11.0` (optional) | LGPL-3.0 per mod metadata |
| Extended AE | `extendedae` | `1.21-2.2.28` (compile-time reference only) | GNU LGPLv3 |
| AE2 OmniCells | `ae2omnicells` | `1.1.6` (optional) | see upstream |
| AppliedFlux | `appflux` | `1.21-2.1.5` (optional) | see upstream |
| Beyond Dimensions | `beyonddimensions` | `0.7.30` (optional) | see upstream |
| Data Energistics | `data_energistics` | `1.21.1-3.4.0` (optional; `compileOnly` for one plugin class) | **AGPL-3.0-or-later for code; All Rights Reserved for its own resources — we ship none of them (API connection only).** |
| Pigmee Craft | `pigmeecraft` | `1.1.2-alpha.1` (optional; no code references, data-driven compat only) | GNU LGPL 3.0 |
| Just Enough Items | `jei` | `19.57.0.445` (compile-time only) | MIT |
| Jade | `jade` | Curse file `7428884` (compile-time only) | CC-BY-NC-SA-4.0 per mod metadata |
| Mekanism / Applied Mekanistics / AE2-JEI-Integration | — | local runtime only, never bundled | see upstream |

Facts about the code we distribute:

- **Data Energistics**: one class, `integration/dataenergistics/MusicDataEnergisticsPlugin`, implements its published `api.entrypoint.DataEnergisticsPlugin` and registers one AE key type through `api.registry.digitalsupply`. No upstream internals are named, no upstream resources ship, and the gametest probe that imports its internals is excluded from the release jar.
- **Inlined model**: `models/block/simplify_casing.json` carries the geometry of upstream `assets/neoecoae/models/block/casing_base.json` with our own texture slots. It is inlined so an upstream rename cannot silently break our casing; the surface artwork is ours.
- Development JARs are resolved from local files. A fresh clone will not compile until they are placed; the build stops with the exact missing paths. These JARs are published upstream by their authors.
- The addon's own code is `GPL-3.0-only`; see `LICENSE`.
- **Pigmee Craft**: an optional cross-mod integration, entirely data-driven. We reference its item ids only inside recipes gated on `mod_loaded pigmeecraft` plus per-item `item_exists` conditions, and the pigmee crossover items (`pigmee_portable_storage_cell`, `pigmee_processor_assembler`) register only while the mod is loaded. No PigmeeCraft class is loaded by our code, no PigmeeCraft asset ships in this jar, and the recipes vanish cleanly when it is absent.

Upstream metadata lists the Neo ECO AE Extension authors as DancingSnow, ZhuRuoLing, Yang120231 and y271727uy. Special thanks to `Yang120` for substantial help from the original Neo ECO AE Extension team.

## Artwork

`Neo-TiX` (lead artist), `kyln默寒寒冰` (contributing artist) and `reliqwq` (developer, maintainer and additional artwork) contributed to Neo ECO Prototype. The artists have authorized use of their work in the addon. **All Rights Reserved** applies to this project's own original artwork unless otherwise stated. It does not override any third-party license or permission below. The GPL in `LICENSE` covers the addon's code, not its artwork.

### Applied Energistics 2

[Applied Energistics 2, Minecraft 1.21.1 branch](https://github.com/AppliedEnergistics/Applied-Energistics-2/tree/1.21.1) · [upstream licensing notice](https://github.com/AppliedEnergistics/Applied-Energistics-2/blob/1.21.1/README.md) · source assets from AE2 19.2.17.

**Textures and Models** © 2020 Ridanisaurus Rid; © 2013–2020 AlgorithmX2 et al. The AE2 assets and our adaptations of them are distributed under [Creative Commons Attribution–NonCommercial–ShareAlike 3.0 Unported](https://creativecommons.org/licenses/by-nc-sa/3.0/). Retain the credits, identify changes, use the material non-commercially and share adaptations under the same terms. We claim no ARR rights over these files.

Paths below are relative to `assets/neoecoprototype/textures/`. The 30 main-tree PNGs identified for this notice are:

- `block/grette_pillar_{side,top,bottom}.png`: AE2's `quartz_pillar_*` recoloured in the Grette palette with vertical pillar flutes; the two pillar caps share the adapted cut face described below. The Grette stair and wall blockstate tables under `blockstates/` also adapt AE2's `quartz_stairs.json` and `quartz_pillar_wall.json`, with local model references. We apply the same terms to those adapted tables.
- `block/grette_smooth_crystal_block.png`: a four-colour Grette remap of AE2's `smooth_quartz_block.png`, rotated and rearranged by hand while keeping the diagonal soft-band layout. The four source tones `#83B1DF`, `#8ABBEF`, `#97CDFB`, `#ACE9FF` become `#168BB4`, `#1E9CC2`, `#2DA5CB` and `#AFF0EE`, sharing one clean cyan ramp with `grette_crystal_block.png` (13 colours after its grey-blue tones `#3C6580` / `#3D6681` / `#3E87AC` / `#0F7EA6` were retired to `#1A789E` / `#1E9CC2` / `#168BB4`) so tiled walls read as one calm cyan surface instead of speckled or dirty. On `grette_smooth_crystal_block.png` alone, the 8 highlight cells are toned down from `#AFF0EE` to `#68CEDE`; the cut bevel, carved grooves and pillar faces keep `#AFF0EE`. `block/grette_cut_crystal_block.png` adds the one-pixel bevel ring over this field; `block/grette_chiseled_crystal_block_side.png` and `_side_pulse.png` composite the contributor's hand-drawn groove, edge and crystal-core overlays over the same field (78 cells change between the two animation frames). The pillar, cut and carved faces use the same palette.
- `block/machines/me_chest/{ec1,energized}/{bottom,top,lights_on_dark,lights_on_medium,lights_on_bright}.png`: copies or recolours of the generic bottom, chest top and three chest light masks. The masks retain AE2's alpha shapes with green or blue highlights.
- `block/crafting/simplify_crafting_storage_4m_{base,ring_corner,ring_side_hor,ring_side_ver}.png`: recoloured unit base and crafting ring sprites.
- `block/green_pattern_provider{,_alternate,_alternate_arrow}.png`, `block/powered_me_interface.png`, `part/{green_pattern_provider,powered_me_interface,superconductive_interface}_back.png` and `block/energized_energy_cell/16g_face_0.png`: palette variants of the corresponding provider, interface, part and energy-cell artwork.
- `item/grette_crystal_dust.png`: reworked in Grette colours from AE2's charged-crystal silhouette.

The stair and wall models bind the main-block (or dedicated pillar and chiseled side) sprites directly, matching AE2's per-face bindings; no phase-shifted variants are shipped. `block/grette_crystal_bricks.png` is the contributor's hand-drawn staggered large-brick artwork (大大专) with its two mortar highlight rows toned down one step (`#CAF0F5` -> `#AFF0EE`, `#AFF0EE` -> `#68CEDE`) to match the same cyan ramp; it is an original ARR work, not an AE2 adaptation.

The earlier newly drawn frosted field was replaced by the AE2-derived smooth field above; the cut bevel and the chiseled groove overlays now build on that field. The old connected-texture strips are not shipped.

`gui/vendor/ae2/cellworkbench.png` and `gui/vendor/ae2/extra_panels.png` are unchanged copies of AE2's `assets/ae2/textures/guis/cellworkbench.png` and `extra_panels.png`, vendored under our own namespace the same way eco keeps its `vendor/ae2` copies. `screens/paged_cell_config.json`, `screens/processor_assembler.json` and `screens/pigmee_processor_assembler.json` read these local copies instead of asking `ae2:` at runtime.

### Neo ECO AE Extension

[Neo ECO AE Extension](https://github.com/DancingSnow0517/NeoECOAEExtension) publishes its code under GPLv3. Its textures are ARR by default. `Neo-TiX`, their artist and this addon's lead artist, explicitly permitted free use of the eco textures. That grant from the artist, not the code license, covers the copies, crops and palette variants used here. These include the communication casings, cable and drive sprites, storage-cell layers and lights, controller artwork, workstation faces, panel icons and module card. The cryotheum solution supply matrix icon (`item/eco_cells/cryotheum_infinite_cell.png`) and drive chip housing (`block/storage/drive/cryotheum_infinite_cell_housing.png`) are palette variants of eco's `item/eco_cells/infinite_resource_cell.png` and `block/storage/drive_cells/infinite_resource_housing.png`, with the blue and amber accents remapped to the cryotheum cyan ramp while the grey metal stays; `item/eco_cells/cell_status_light.png` is an unchanged copy of eco's status light.

### Other sources and scope

- `particle/migration_spark_0.png` through `migration_spark_7.png` are unchanged copies of Minecraft 1.21.1's `assets/minecraft/textures/particle/generic_0.png` through `generic_7.png` (Mojang Studios / Microsoft). No ownership or separate license to these assets is claimed here. See the [Minecraft Usage Guidelines](https://www.minecraft.net/usage-guidelines).
- `item/aluminum_{helmet,chestplate,leggings,boots}.png`, `models/armor/aluminum_layer_{1,2}.png`, `item/aluminum_alloy_{helmet,chestplate,leggings,boots}.png` and `models/armor/aluminum_alloy_layer_{1,2}.png` recolour Minecraft 1.21.1's iron armour silhouettes and shading (Mojang Studios / Microsoft) with the ten blue-grey tones measured from Neo ECO AE Extension's `aluminum_ingot.png` / `aluminum_sword.png` and the nine violet-grey tones measured from its `aluminum_alloy_ingot.png`. The wear layers smooth vanilla's 1px dither and interpolate continuously between each set's own tones; no new hue family is introduced and all alpha values are unchanged. The palettes are used under Neo-TiX's permission for eco artwork; no ownership of the vanilla geometry or the eco palettes is claimed here. See the [Minecraft Usage Guidelines](https://www.minecraft.net/usage-guidelines).
- `block/dolls/{reliqwq,yang120,kouooki,tedxenon}.png` are player skins supplied or authorized by their respective players. Ask before adding another player's skin.
- **Pigmee Craft**: the PigmeeCraft team's artists have granted this project permission to reuse their artwork. The earlier placeholder for `block/pigmee_processor_assembler.png` was a copy of PigmeeCraft's molecular assembler texture used under that grant; since 2026-12-31 the shipped sprite is this project artist's own pigmee drawing (original ARR art). `gui/pigmee_assembler.png` is likewise this project artist's own drawing of the assembler GUI in the PigmeeCraft pink style; layout, geometry and slot placement stay ours, and the earlier programmatic recolour was only a placeholder that has since been replaced.
- The 1.5.9 build contains 527 PNG entries: 386 in the main texture tree, 136 textures plus `pack.png` in the `legacy_art/` fallback pack, three original GUI images under `assets/ae2/textures/guis/neoecoprototype/` for AE2's screen loader, and `logo.png`. The fallback pack no longer overrides the L1 powered interface or pattern provider; those two use the current main-tree art in both modes. Fallback assets retain their respective source terms, including the AE2 interface and part backs.
- `tools/artwork_census.py` checks the main tree against the local build dependencies and recorded sources. The 375 entries break down as 37 eco and 35 AE2 matches or source records, 20 Minecraft sprites, four player skins, 247 unmatched images and 32 low-colour images without an assigned source. These are audit results, not a declaration that every unmatched image is original.

## Distribution

- Do not copy dependency JARs into this repository or bundle them into a release without checking each upstream project's current redistribution terms. Link users to the official project pages instead.

Upstream projects: <https://github.com/DancingSnow0517/NeoECOAEExtension> · <https://github.com/AppliedEnergistics/Applied-Energistics-2> · <https://github.com/AppliedEnergistics/GuideME> · <https://github.com/Low-Drag-MC/LDLib2> · <https://github.com/mezz/JustEnoughItems> · <https://github.com/Snownee/Jade> · <https://github.com/AE2-Lightning-Tech-Reborn/Pigmee-Craft>
