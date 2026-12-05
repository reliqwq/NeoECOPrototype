"""Classify the addon's shipped PNGs against the two upstream jars it builds against.

Run from the repository root:
    py tools/artwork_census.py
    py tools/artwork_census.py --textures /path/to/snapshot/textures --eco neoecobeta/neoecoae-21.3.0.jar

A tile's signature is its size, its non-transparent distinct-colour count and its
per-pixel colour-equality map. Matching signatures at equal size with at least
three colours mean "same layout, different palette"; an identical index-to-colour
map means a pixel-identical copy. Tiles with fewer than three colours are refused
rather than matched by accident.

Double matches follow the published census: grette_crystal_block is counted as
AE2-derived, the fully transparent energy-cell light sheet as eco-derived. Eight
further eco tiles are placed by provenance (see PROVENANCE_ECO). The script is a
local counting tool; THIRD_PARTY_NOTICES.md publishes only the totals.
"""

import argparse
import io
import zipfile
from pathlib import Path

from PIL import Image

AE2_JAR = "libs/ae2-19.2.17.jar"
ECO_JAR = "neoecobeta/neoecoae-21.3.0.jar"
TEXTURES = Path("src/main/resources/assets/neoecoprototype/textures")

PROVENANCE_ECO = {
    "item/storage_recolor/eco_cell_light_1k.png",
    "item/storage_recolor/eco_cell_light_16k.png",
    "item/storage_recolor/eco_cell_light_64k.png",
    "item/storage_recolor/eco_cell_light_1m.png",
    "item/storage_recolor/eco_cell_light_4m_still.png",
    "gui/workstation/processor_assembly_circuit.png",
    "gui/workstation/processor_assembly_icon.png",
    "item/processor_assembly_workstation_card.png",
}
DOUBLE_TO_AE2 = "block/grette_crystal_block.png"
DOUBLE_TO_ECO = "block/energized_energy_cell/16g_face_0.png"


def signature(image):
    image = image.convert("RGBA")
    lut = {}
    eq = []
    for pixel in image.getdata():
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
            try:
                sig = signature(Image.open(io.BytesIO(jar.read(name))))
            except Exception:
                continue
            index.setdefault((sig[0], sig[1]), []).append((name, sig[2], sig[3]))
    return index


def match(sig, index):
    size, colours, eq, inv = sig
    hits = []
    for name, eq2, inv2 in index.get((size, colours), []):
        if eq != eq2:
            continue
        exact = all(inv.get(i) == inv2.get(i) for i in set(inv) | set(inv2))
        hits.append((name, exact))
    return hits


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--textures", type=Path, default=TEXTURES)
    parser.add_argument("--ae2", default=AE2_JAR)
    parser.add_argument("--eco", default=ECO_JAR)
    args = parser.parse_args()

    ae2, eco = index_jar(args.ae2), index_jar(args.eco)
    buckets = {"eco": [], "ae2": [], "original": [], "refused": []}
    details = []

    for png in sorted(args.textures.rglob("*.png")):
        rel = png.relative_to(args.textures).as_posix()
        sig = signature(Image.open(png))
        if sig[1] < 3:
            buckets["refused"].append(rel)
            continue
        eco_hits, ae2_hits = match(sig, eco), match(sig, ae2)
        if not eco_hits and not ae2_hits:
            if rel in PROVENANCE_ECO:
                buckets["eco"].append(rel)
                details.append((rel, "eco", "provenance"))
            else:
                buckets["original"].append(rel)
            continue
        both = bool(eco_hits and ae2_hits)
        if both and rel == DOUBLE_TO_AE2:
            group = "ae2"
        elif both and rel == DOUBLE_TO_ECO:
            group = "eco"
        elif ae2_hits:
            group = "ae2"
        else:
            group = "eco"
        buckets[group].append(rel)
        kind = "exact" if any(e for _, e in (ae2_hits if group == "ae2" else eco_hits)) else "layout"
        details.append((rel, group, f"{'both/' if both else ''}{kind}"))

    print(f"textures: {args.textures}")
    print(f"jars: ae2={args.ae2} eco={args.eco}")
    for group in ("eco", "ae2", "original", "refused"):
        print(f"  {group:9s} {len(buckets[group])}")
    print(f"  TOTAL     {sum(len(v) for v in buckets.values())}")
    print()
    for group in ("eco", "ae2"):
        print(f"=== {group} ===")
        for rel in buckets[group]:
            print(f"  {rel}")


if __name__ == "__main__":
    main()
