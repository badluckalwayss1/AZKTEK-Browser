#!/usr/bin/env python3
"""Apply AZKTEK's matte-slate chrome palette after source ZIP extraction and UI patches."""
from pathlib import Path

ROOT = Path("app/src/main/java/com/azktek/browser")
REPLACEMENTS = {
    # Main browser background, panels, dialogs, toolbars and list surfaces.
    "Color.rgb(12, 12, 13)": "Color.rgb(42, 49, 61)",
    "Color.rgb(9, 9, 10)": "Color.rgb(42, 49, 61)",
    "Color.rgb(27, 27, 29)": "Color.rgb(54, 63, 77)",
    "Color.rgb(27, 27, 30)": "Color.rgb(54, 63, 77)",
    "Color.rgb(36, 36, 40)": "Color.rgb(59, 68, 82)",
    "Color.rgb(47, 47, 52)": "Color.rgb(68, 78, 94)",
    "Color.rgb(38, 38, 40)": "Color.rgb(58, 67, 82)",
    "Color.rgb(48, 48, 50)": "Color.rgb(65, 75, 91)",
    "Color.rgb(48,48,50)": "Color.rgb(65,75,91)",
    "Color.rgb(18, 18, 20)": "Color.rgb(35, 41, 51)",
    "Color.rgb(18, 18, 18)": "Color.rgb(35, 42, 53)",
    "Color.rgb(43, 43, 47)": "Color.rgb(57, 66, 80)",
    "Color.rgb(19, 19, 21)": "Color.rgb(33, 39, 49)",
    "Color.rgb(39, 39, 41)": "Color.rgb(55, 64, 78)",
    "Color.rgb(39,39,41)": "Color.rgb(55,64,78)",
    "Color.rgb(33, 33, 35)": "Color.rgb(50, 59, 73)",
    "Color.rgb(65, 65, 68)": "Color.rgb(82, 93, 109)",
    "Color.rgb(29, 29, 31)": "Color.rgb(43, 51, 64)",
    "Color.rgb(39, 39, 42)": "Color.rgb(55, 64, 78)",
    "Color.rgb(17, 17, 18)": "Color.rgb(31, 37, 47)",
    "Color.rgb(55,55,58)": "Color.rgb(72,83,100)",
    "Color.rgb(55, 55, 58)": "Color.rgb(72, 83, 100)",
    "Color.rgb(55, 55, 55)": "Color.rgb(72, 83, 100)",
    "Color.rgb(45, 45, 45)": "Color.rgb(58, 68, 83)",
    # Settings screens from both the compact and expanded source snapshots.
    "Color.rgb(39, 39, 39)": "Color.rgb(42, 49, 61)",
    "Color.rgb(56, 56, 56)": "Color.rgb(58, 67, 82)",
    "Color.rgb(72, 72, 72)": "Color.rgb(72, 83, 100)",
    "Color.rgb(72,72,72)": "Color.rgb(72,83,100)",
}

changed = []
for filename in ("MainActivity.kt", "SettingsActivity.kt"):
    path = ROOT / filename
    if not path.exists():
        continue
    original = path.read_text(encoding="utf-8")
    updated = original
    for old, new in REPLACEMENTS.items():
        updated = updated.replace(old, new)
    if updated != original:
        path.write_text(updated, encoding="utf-8")
        changed.append(str(path))

if not changed:
    raise SystemExit("Matte-slate theme patch found no supported browser source files.")
print("Applied matte-slate palette to: " + ", ".join(changed))
