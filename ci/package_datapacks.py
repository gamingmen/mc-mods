"""Zips the data pack mods into jars. Usage: package_datapacks.py OUTPUT_DIR"""
import json
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent

# folder, jar name (the version comes from fabric.mod.json), files to leave out
MODS = [
    ("Battle Towers/battle-towers-1.3.0", "battle-towers-{}", ()),
    ("Blossom Blade/blossom-blade-1.3.extracted", "blossom-blade-{}", ()),
    ("Luki's Grand Capitals/lukis-grand-capitals-1.1.3 (1)", "lukis-grand-capitals-{}", ()),
    ("Spellbound Weapons", "spellbound-weapons-v{}",
     ("README.md", "log.log", "unused", "spellbound-weapons-v4.1.6b.jar", "spellbound-weapons-v4.1.6b.zip")),
]

out = Path(sys.argv[1])
for folder, name, skip in MODS:
    src = ROOT / folder
    version = json.loads((src / "fabric.mod.json").read_text(encoding="utf-8"))["version"]
    files = sorted(p for p in src.rglob("*") if p.is_file() and p.relative_to(src).parts[0] not in skip)
    # A broken JSON file only shows up as a log line in game, so stop here instead.
    for p in files:
        if p.suffix in (".json", ".mcmeta"):
            try:
                json.loads(p.read_text(encoding="utf-8-sig"))
            except ValueError as e:
                sys.exit(f"{p.relative_to(ROOT)}: invalid JSON: {e}")
    jar = out / f"{name.format(version)}.jar"
    with zipfile.ZipFile(jar, "w", zipfile.ZIP_DEFLATED) as z:
        for p in files:
            # Fixed timestamp, so the same sources always give the same jar.
            info = zipfile.ZipInfo(p.relative_to(src).as_posix(), (2026, 1, 1, 0, 0, 0))
            info.compress_type = zipfile.ZIP_DEFLATED
            info.external_attr = 0o644 << 16
            z.writestr(info, p.read_bytes())
    print(f"{jar.name}: {len(files)} files")
