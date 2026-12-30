"""Compare one texture tree with the AE2 and eco jars selected in build.gradle.

Run at the repository root: python tools/artwork_census.py
Use --textures for a different tree and --ae2 / --eco to override the jars.
The recorded sources below refer to the current main tree only. A layout hit
is a lead, not a license; an unmatched or low-colour tile is not proof of authorship.
"""

import argparse
import io
import zipfile
from pathlib import Path

from PIL import Image

if __package__:
    from .recipe_overview import gradle_jar
else:
    from recipe_overview import gradle_jar

TEXTURES = Path("src/main/resources/assets/neoecoprototype/textures")

# Record the source even when a crop, a changed palette or a one-colour mask
# defeats the layout test. Never apply these paths to an older pack by name alone.
PROVENANCE_ECO = {
    "item/storage_recolor/eco_cell_light_1k.png",
    "item/storage_recolor/eco_cell_light_16k.png",
    "item/storage_recolor/eco_cell_light_64k.png",
    "item/storage_recolor/eco_cell_light_1m.png",
    "item/storage_recolor/eco_cell_light_4m_still.png",
    "gui/workstation/processor_assembly_circuit.png",
    "gui/workstation/processor_assembly_icon.png",
    "item/processor_assembly_workstation_card.png",
    "block/working_station/screen_off.png",
    "item/storage_recolor/eco_cell_status_light.png",
    "item/eco_cells/cryotheum_infinite_cell.png",
    "item/eco_cells/cell_status_light.png",
    "block/storage_recolor/drive/cryotheum_infinite_cell_housing.png",
}
PROVENANCE_AE2 = {
    "item/grette_crystal_dust.png",
    "block/grette_smooth_crystal_block.png",
    "block/grette_pillar_side.png",
    "block/grette_pillar_top.png",
    "block/grette_pillar_bottom.png",
    "block/grette_cut_crystal_block.png",
    "block/grette_chiseled_crystal_block_side.png",
    "block/grette_chiseled_crystal_block_side_pulse.png",
} | {
    f"block/{chest}/lights_on_{layer}.png"
    for chest in ("ec1_me_chest", "energized_me_chest")
    for layer in ("bright", "medium", "dark")
}
SOURCES = {
    "eco": PROVENANCE_ECO,
    "ae2": PROVENANCE_AE2,
    # The armor geometry is vanilla iron; both sets' tones (and wear-layer interpolations) come from eco's aluminum and aluminum-alloy ingots (see notices).
    "minecraft": {f"particle/migration_spark_{i}.png" for i in range(8)}
    | {f"item/{prefix}_{piece}.png" for prefix in ("aluminum", "aluminum_alloy")
       for piece in ("helmet", "chestplate", "leggings", "boots")}
    | {f"models/armor/{prefix}_layer_{layer}.png" for prefix in ("aluminum", "aluminum_alloy")
       for layer in (1, 2)},
    "skins": {f"block/dolls/{name}.png" for name in ("reliqwq", "yang120", "kouooki", "tedxenon")},
}


def signature(image):
    image = image.convert("RGBA")
    lut = {}
    eq = []
    pixels = image.get_flattened_data() if hasattr(image, "get_flattened_data") else image.getdata()
    for pixel in pixels:
        if pixel[3] == 0:
            eq.append(0)
        else:
            if pixel not in lut:
                lut[pixel] = len(lut) + 1
            eq.append(lut[pixel])
    return image.size, len(lut), tuple(eq), {v: k for k, v in lut.items()}


def index_jar(path):
    index = {}
    with zipfile.ZipFile(path) as jar:
        for name in jar.namelist():
            if not name.endswith(".png"):
                continue
            with Image.open(io.BytesIO(jar.read(name))) as image:
                sig = signature(image)
            index.setdefault((sig[0], sig[1]), []).append((name, sig[2], sig[3]))
    if not index:
        raise ValueError(f"No PNGs indexed in {path}")
    return index


def match(sig, index):
    size, colours, eq, inv = sig
    return [(name, inv == inv2) for name, eq2, inv2 in index.get((size, colours), []) if eq == eq2]


def classify(rel, sig, ae2, eco, recorded):
    if recorded:
        for group, paths in SOURCES.items():
            if rel in paths:
                return group, "recorded"
    if sig[1] < 3:
        return "low-colour", ""
    ae2_hits, eco_hits = match(sig, ae2), match(sig, eco)
    if ae2_hits and eco_hits:
        return "ambiguous", "both jars"
    hits = ae2_hits or eco_hits
    if not hits:
        return "unmatched", ""
    exact = next((name for name, same in hits if same), None)
    reason = f"visible pixels: {exact}" if exact else f"layout: {hits[0][0]}"
    return ("ae2" if ae2_hits else "eco"), reason


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--textures", type=Path, default=TEXTURES)
    parser.add_argument("--ae2", type=Path, default=gradle_jar("libs/ae2-"))
    parser.add_argument("--eco", type=Path, default=gradle_jar("neoecobeta/"))
    args = parser.parse_args()
    if not args.ae2 or not args.eco:
        parser.error("Specify --ae2 and --eco when build.gradle does not name both jars")
    files = sorted(args.textures.rglob("*.png"))
    if not files:
        parser.error(f"No PNGs under {args.textures}")
    recorded = args.textures.resolve() == TEXTURES.resolve()
    if recorded:
        missing = set.union(*SOURCES.values()) - {p.relative_to(args.textures).as_posix() for p in files}
        if missing:
            parser.error(f"Stale artwork records: {sorted(missing)}")
    ae2, eco = index_jar(args.ae2), index_jar(args.eco)
    buckets = {key: [] for key in (*SOURCES, "ambiguous", "unmatched", "low-colour")}
    for png in files:
        rel = png.relative_to(args.textures).as_posix()
        with Image.open(png) as image:
            group, reason = classify(rel, signature(image), ae2, eco, recorded)
        buckets[group].append((rel, reason))

    print(f"textures: {args.textures} (main-tree records: {recorded})")
    print(f"jars: ae2={args.ae2} eco={args.eco}")
    for group, rows in buckets.items():
        print(f"  {group:11s} {len(rows)}")
    print(f"  TOTAL       {len(files)}")
    for group in (*SOURCES, "ambiguous"):
        if buckets[group]:
            print(f"=== {group} ===")
            for rel, reason in buckets[group]:
                print(f"  {rel} [{reason}]")


if __name__ == "__main__":
    main()
