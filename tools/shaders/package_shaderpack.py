#!/usr/bin/env python3
"""Build the Starhaven Shaders pack: release/StarhavenShaders-<mod_version>.zip.

Steps
  1. Write one folder of tiny program stubs per dimension profile (shaders/<folder>/*.vsh|fsh) and dimension.properties.
     A stub only picks the profile and the program kind, then includes the shared source in shaders/program/.
  2. Lint the pack: every include resolves, every folder has every program, every Starhaven dimension is mapped, and
     no GLSL feature beyond what macOS OpenGL 4.1 offers is used (#version > 410, compute shaders, SSBOs, images).
  3. Zip it (shaders/ at the zip root, plus LICENSE) and re-open the zip to check its structure.

Usage
  python3 tools/shaders/package_shaderpack.py               # stubs + lint + zip
  python3 tools/shaders/package_shaderpack.py --install DIR # also copy the zip into DIR (e.g. run/shaderpacks)

Adding a destination: add a Profile entry in shaders/lib/profiles.glsl and one line in DIMENSIONS below.
"""
import argparse
import re
import shutil
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
PACK = ROOT / "shaderpacks" / "StarhavenShaders"
SHADERS = PACK / "shaders"

# folder, profile macro (lib/profiles.glsl), dimension ids
DIMENSIONS = [
    ("world0",            "PROFILE_OVERWORLD",     ["minecraft:overworld", "*"]),
    ("world-1",           "PROFILE_NETHER",        ["minecraft:the_nether"]),
    ("world1",            "PROFILE_END",           ["minecraft:the_end"]),
    ("moon",              "PROFILE_MOON",          ["starhaven:moon"]),
    ("mars",              "PROFILE_MARS",          ["starhaven:mars"]),
    ("earth_orbit",       "PROFILE_EARTH_ORBIT",   ["starhaven:earth_orbit"]),
    ("lunar_orbit",       "PROFILE_LUNAR_ORBIT",   ["starhaven:lunar_orbit"]),
    ("mars_orbit",        "PROFILE_MARS_ORBIT",    ["starhaven:mars_orbit"]),
    ("mercury",           "PROFILE_MERCURY",       ["starhaven:mercury"]),
    ("venus",             "PROFILE_VENUS",         ["starhaven:venus"]),
    ("asteroid_belt",     "PROFILE_ASTEROID_BELT", ["starhaven:asteroid_belt"]),
    ("jupiter_orbit",     "PROFILE_JUPITER_ORBIT", ["starhaven:jupiter_orbit"]),
    ("europa",            "PROFILE_EUROPA",        ["starhaven:europa"]),
    ("saturn_orbit",      "PROFILE_SATURN_ORBIT",  ["starhaven:saturn_orbit"]),
    ("titan",             "PROFILE_TITAN",         ["starhaven:titan"]),
    ("enceladus",         "PROFILE_ENCELADUS",     ["starhaven:enceladus"]),
    ("vessel_interiors",  "PROFILE_VESSEL",        ["starhaven:vessel_interiors"]),
    # Stage 5 worlds around Halcyon
    ("halcyon_orbit",     "PROFILE_HALCYON_ORBIT", ["starhaven:halcyon_orbit"]),
    ("viridia",           "PROFILE_VIRIDIA",       ["starhaven:viridia"]),
    ("neridia",           "PROFILE_NERIDIA",       ["starhaven:neridia"]),
    ("aetheris",          "PROFILE_AETHERIS",      ["starhaven:aetheris"]),
    ("vulkar",            "PROFILE_VULKAR",        ["starhaven:vulkar"]),
    # Stage 6 (0.6.0): Elysian, Obsidian, Nyx and the deep-space places
    ("elysian_orbit",     "PROFILE_ELYSIAN_ORBIT", ["starhaven:elysian_orbit"]),
    ("zephyria",          "PROFILE_ZEPHYRIA",      ["starhaven:zephyria"]),
    ("aurora",            "PROFILE_AURORA",        ["starhaven:aurora"]),
    ("pelagia",           "PROFILE_PELAGIA",       ["starhaven:pelagia"]),
    ("obsidian_orbit",    "PROFILE_OBSIDIAN_ORBIT", ["starhaven:obsidian_orbit"]),
    ("ferrus",            "PROFILE_FERRUS",        ["starhaven:ferrus"]),
    ("tempest",           "PROFILE_TEMPEST",       ["starhaven:tempest"]),
    ("infernum",          "PROFILE_INFERNUM",      ["starhaven:infernum"]),
    ("nyx_orbit",         "PROFILE_NYX_ORBIT",     ["starhaven:nyx_orbit"]),
    ("noctis",            "PROFILE_NOCTIS",        ["starhaven:noctis"]),
    ("glacius",           "PROFILE_GLACIUS",       ["starhaven:glacius"]),
    ("umbra",             "PROFILE_UMBRA",         ["starhaven:umbra"]),
    ("derelict_field",    "PROFILE_DEEP_SOL",      ["starhaven:derelict_field"]),
    ("abandoned_station", "PROFILE_DEEP_HALCYON",  ["starhaven:abandoned_station"]),
    ("elysian_derelict",  "PROFILE_DEEP_ELYSIAN",  ["starhaven:elysian_derelict"]),
    ("ember_nebula",      "PROFILE_EMBER_NEBULA",  ["starhaven:ember_nebula"]),
    ("erebus_black_hole", "PROFILE_EREBUS",        ["starhaven:erebus_black_hole"]),
]

# Every Starhaven dimension that exists in the mod's data must be mapped (checked against src/main/resources).
DIMENSION_DATA = ROOT / "src" / "main" / "resources" / "data" / "starhaven" / "dimension"

# Iris program name -> (shared source in shaders/program/, PROGRAM_KIND value)
PROGRAMS = {
    "shadow":                 ("shadow.glsl", 0),
    "gbuffers_basic":         ("unlit.glsl", 1),
    "gbuffers_textured":      ("unlit.glsl", 2),
    "gbuffers_textured_lit":  ("lit.glsl", 6),
    "gbuffers_skybasic":      ("sky.glsl", 1),
    "gbuffers_skytextured":   ("sky.glsl", 2),
    "gbuffers_clouds":        ("unlit.glsl", 6),
    "gbuffers_terrain":       ("lit.glsl", 1),
    "gbuffers_damagedblock":  ("unlit.glsl", 5),
    "gbuffers_block":         ("lit.glsl", 2),
    "gbuffers_beaconbeam":    ("unlit.glsl", 3),
    "gbuffers_entities":      ("lit.glsl", 3),
    "gbuffers_armor_glint":   ("unlit.glsl", 4),
    "gbuffers_spidereyes":    ("unlit.glsl", 3),
    "gbuffers_hand":          ("lit.glsl", 4),
    "gbuffers_weather":       ("unlit.glsl", 7),
    "gbuffers_water":         ("translucent.glsl", 1),
    "gbuffers_hand_water":    ("translucent.glsl", 2),
    "gbuffers_particles":     ("lit.glsl", 5),
    "composite":              ("composite_atmosphere.glsl", 0),
    "composite1":             ("composite_bloom.glsl", 1),
    "composite2":             ("composite_bloom.glsl", 2),
    "final":                  ("final.glsl", 0),
    # Distant Horizons (Iris uses these only when the DH mod is installed)
    "dh_terrain":             ("dh.glsl", 1),
    "dh_water":               ("dh.glsl", 2),
    "dh_generic":             ("dh.glsl", 3),
    "dh_shadow":              ("shadow.glsl", 1),
}

DH_PROGRAMS = ("dh_terrain", "dh_water", "dh_generic", "dh_shadow")
# Uniforms that only exist with Distant Horizons: outside the dh_* programs they must sit inside #ifdef DISTANT_HORIZONS.
DH_UNIFORMS = re.compile(r"\b(dhDepthTex[01]|dhProjection\w*|dhPreviousProjection|dhRenderDistance|dhNearPlane|dhFarPlane)\b")
# Passes that test depth for sky/fog/bloom must merge vanilla depth with DH depth through lib/distant.glsl.
DEPTH_PASSES = ("composite_atmosphere.glsl", "composite_bloom.glsl", "final.glsl")

GLSL_VERSION = "#version 330 compatibility"
STAGES = {".vsh": "STAGE_VERTEX", ".fsh": "STAGE_FRAGMENT"}

# Things Apple's OpenGL 4.1 core cannot run (and that Iris would need a newer context for).
FORBIDDEN = [
    (re.compile(r"#version\s+(4[2-9]\d|[5-9]\d\d)"), "GLSL version above 410"),
    (re.compile(r"\bimage[123]D\b|\bimageLoad\b|\bimageStore\b"), "image load/store"),
    (re.compile(r"\bbuffer\s+\w+\s*\{|std430"), "shader storage buffers"),
    (re.compile(r"#extension"), "GLSL extensions"),
    (re.compile(r"\btextureGather\b"), "textureGather (GL 4.0+, avoided for safety)"),
]


def read_version():
    for line in (ROOT / "gradle.properties").read_text().splitlines():
        if line.startswith("mod_version="):
            return line.split("=", 1)[1].strip()
    raise SystemExit("mod_version missing from gradle.properties")


def write_stubs():
    known = {f for f, _, _ in DIMENSIONS}
    # remove folders of profiles that were dropped from the table (only folders that look generated)
    for d in SHADERS.iterdir():
        if d.is_dir() and d.name not in known and d.name not in ("lib", "program", "lang"):
            if all(p.suffix in (".vsh", ".fsh") for p in d.iterdir()):
                shutil.rmtree(d)
    count = 0
    for folder, profile, ids in DIMENSIONS:
        out = SHADERS / folder
        out.mkdir(exist_ok=True)
        for p in out.iterdir():
            if p.suffix in (".vsh", ".fsh") and p.stem not in PROGRAMS:
                p.unlink()
        for name, (source, kind) in PROGRAMS.items():
            for ext, stage in STAGES.items():
                text = (f"{GLSL_VERSION}\n"
                        f"// Generated by tools/shaders/package_shaderpack.py ({', '.join(ids)}). Do not edit.\n"
                        f"#define DIM_PROFILE {profile}\n"
                        f"#define PROGRAM_KIND {kind}\n"
                        f"#define {stage} 1\n"
                        f"#include \"/program/{source}\"\n")
                path = out / f"{name}{ext}"
                if not path.exists() or path.read_text() != text:
                    path.write_text(text)
                count += 1
    lines = ["# Starhaven Shaders - which look each dimension gets (folder = profile).",
             "# Generated by tools/shaders/package_shaderpack.py from its DIMENSIONS table. Do not edit by hand.",
             "# The * entry is the fallback for any other dimension (it uses the overworld look)."]
    for folder, _, ids in DIMENSIONS:
        lines.append(f"dimension.{folder} = {' '.join(ids)}")
    (SHADERS / "dimension.properties").write_text("\n".join(lines) + "\n")
    return count


INCLUDE = re.compile(r'^\s*#include\s+"([^"]+)"', re.M)


def resolve(base: Path, inc: str) -> Path:
    return SHADERS / inc.lstrip("/") if inc.startswith("/") else base.parent / inc


def lint():
    errors = []
    profiles = set(re.findall(r"#define\s+(PROFILE_\w+)\s+\d+", (SHADERS / "lib" / "profiles.glsl").read_text()))
    for folder, profile, _ in DIMENSIONS:
        if profile not in profiles:
            errors.append(f"{folder}: unknown profile {profile}")
        for name in PROGRAMS:
            for ext in STAGES:
                if not (SHADERS / folder / f"{name}{ext}").is_file():
                    errors.append(f"{folder}: missing {name}{ext}")
    mapped = {i for _, _, ids in DIMENSIONS for i in ids}
    if DIMENSION_DATA.is_dir():
        for f in sorted(DIMENSION_DATA.glob("*.json")):
            if f"starhaven:{f.stem}" not in mapped:
                errors.append(f"dimension starhaven:{f.stem} has no profile")
    for f in sorted(SHADERS.rglob("*")):
        if f.suffix not in (".glsl", ".vsh", ".fsh", ".gsh", ".csh"):
            continue
        if f.suffix in (".gsh", ".csh"):
            errors.append(f"{f.relative_to(PACK)}: geometry/compute shaders are not allowed (macOS)")
        text = f.read_text()
        for m in INCLUDE.finditer(text):
            if not resolve(f, m.group(1)).is_file():
                errors.append(f"{f.relative_to(PACK)}: include {m.group(1)} not found")
        for rx, why in FORBIDDEN:
            if rx.search(text):
                errors.append(f"{f.relative_to(PACK)}: uses {why}")
    errors += lint_distant_horizons()
    for required in ("shaders.properties", "dimension.properties", "block.properties", "lang/en_us.lang"):
        if not (SHADERS / required).is_file():
            errors.append(f"missing shaders/{required}")
    if not (PACK / "LICENSE").is_file():
        errors.append("missing LICENSE")
    # every option on the settings screen needs a name in the language file
    props = (SHADERS / "shaders.properties").read_text().replace("\\\n", " ")
    lang = (SHADERS / "lang" / "en_us.lang").read_text()
    for m in re.finditer(r"^screen(?:\.(?!columns)\w+)?\s*=\s*(.+)$", props, re.M):
        for tok in m.group(1).split():
            if tok.startswith("<") or tok.startswith("["):
                continue
            if f"option.{tok}=" not in lang:
                errors.append(f"lang: option.{tok} missing")
    return errors


def lint_distant_horizons():
    """DH support: the programs exist and are generated, DH-only uniforms are guarded, depth passes merge DH depth."""
    errors = []
    for name in DH_PROGRAMS:
        if name not in PROGRAMS:
            errors.append(f"DH program {name} missing from PROGRAMS")
    dh_sources = {PROGRAMS[n][0] for n in DH_PROGRAMS if PROGRAMS[n][0] == "dh.glsl"}
    for f in sorted((SHADERS / "lib").glob("*.glsl")) + sorted((SHADERS / "program").glob("*.glsl")):
        if f.name in dh_sources:
            continue
        depth = 0          # nesting of #if blocks
        guarded = []       # stack: is this #if block a DISTANT_HORIZONS guard?
        for no, line in enumerate(f.read_text().splitlines(), 1):
            t = line.strip()
            if t.startswith("#if"):
                guarded.append("DISTANT_HORIZONS" in t)
            elif t.startswith("#endif") and guarded:
                guarded.pop()
            elif DH_UNIFORMS.search(line) and not t.startswith("//") and not any(guarded):
                errors.append(f"{f.relative_to(PACK)}:{no}: Distant Horizons uniform outside #ifdef DISTANT_HORIZONS")
    for name in DEPTH_PASSES:
        text = (SHADERS / "program" / name).read_text()
        if '#include "/lib/distant.glsl"' not in text:
            errors.append(f"program/{name}: depth pass does not merge Distant Horizons depth (lib/distant.glsl)")
        if re.search(r"texture\(depthtex0[^)]*\)\.r\s*>=\s*1\.0", text):
            errors.append(f"program/{name}: sky test on vanilla depth only (use screenIsSky / screenViewPos)")
    return errors


def build_zip(version):
    out_dir = ROOT / "release"
    out_dir.mkdir(exist_ok=True)
    target = out_dir / f"StarhavenShaders-{version}.zip"
    files = [p for p in sorted(PACK.rglob("*")) if p.is_file() and "__pycache__" not in p.parts]
    with zipfile.ZipFile(target, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for p in files:
            info = zipfile.ZipInfo(p.relative_to(PACK).as_posix(), date_time=(2026, 1, 1, 0, 0, 0))
            info.compress_type = zipfile.ZIP_DEFLATED
            info.external_attr = 0o644 << 16
            z.writestr(info, p.read_bytes())
    # re-open and check the structure Iris expects
    with zipfile.ZipFile(target) as z:
        names = set(z.namelist())
        bad = z.testzip()
        problems = []
        if bad:
            problems.append(f"corrupt entry {bad}")
        for req in ("shaders/shaders.properties", "shaders/dimension.properties", "shaders/world0/final.fsh",
                    "shaders/lang/en_us.lang", "LICENSE"):
            if req not in names:
                problems.append(f"zip lacks {req}")
        if any(n.startswith("StarhavenShaders/") for n in names):
            problems.append("zip has an extra top folder (shaders/ must be at the root)")
    if problems:
        raise SystemExit("zip check failed:\n  " + "\n  ".join(problems))
    return target, len(names)


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--install", metavar="DIR", help="copy the zip into this shaderpacks folder")
    args = ap.parse_args()
    n = write_stubs()
    errors = lint()
    if errors:
        print("Shader pack lint failed:")
        for e in errors:
            print("  -", e)
        sys.exit(1)
    version = read_version()
    target, entries = build_zip(version)
    size = target.stat().st_size
    print(f"{n} program stubs in {len(DIMENSIONS)} dimension folders; lint OK")
    print(f"wrote {target.relative_to(ROOT)} ({entries} entries, {size / 1024:.1f} KiB)")
    if args.install:
        dest = Path(args.install)
        dest.mkdir(parents=True, exist_ok=True)
        shutil.copy2(target, dest / "StarhavenShaders.zip")
        print(f"installed as {dest / 'StarhavenShaders.zip'}")


if __name__ == "__main__":
    main()
