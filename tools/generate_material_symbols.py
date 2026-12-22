"""Downloads the Material Symbols font and the list of its icons for the icon picker.

Run from the repository root, with no dependencies: python tools/generate_material_symbols.py

Writes the filled Rounded font, and one line per icon, most popular first, with its name, codepoint (hex),
group and search words, separated by tabs. Both come from Google Fonts, under the Apache License 2.0.
"""

import json
import re
import urllib.request
from pathlib import Path

FAMILY = "Material Symbols Rounded"
METADATA_URL = "https://fonts.google.com/metadata/icons?key=material_symbols&incomplete=true"
CSS_URL = "https://fonts.googleapis.com/css2?family=Material+Symbols+Rounded:opsz,wght,FILL,GRAD@24,400,1,0"

MAIN = Path("app/src/main")
FONT = MAIN / "res/font/material_symbols_rounded_filled.ttf"
ICONS = MAIN / "assets/material_symbols.tsv"

# Google's categories shown as groups in the picker; the other icons are only found by searching.
GROUPS = {
    "Travel": "travel",
    "Transit": "transport",
    "Maps": "maps",
    "Household": "home",
    "Home": "home",
    "Activities": "activities",
    "Business": "business",
    "Social": "people",
}


def download(url):
    # Without a browser's user agent Google serves the font as TTF, which Android needs.
    with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "Mozilla/4.0"})) as response:
        return response.read()


def search_words(icon):
    name_words = set(icon["name"].split("_"))
    words = {word for tag in icon["tags"] for word in re.split(r"[^a-z0-9]+", tag.lower()) if word}
    return sorted(words - name_words)


def main():
    metadata = download(METADATA_URL).decode()
    icons = json.loads(metadata[metadata.index("{"):])["icons"]
    symbols = {icon["name"]: icon for icon in icons if FAMILY not in icon["unsupported_families"]}
    lines = [
        "\t".join([
            icon["name"],
            format(icon["codepoint"], "x"),
            next((GROUPS[category] for category in icon["categories"] if category in GROUPS), ""),
            " ".join(search_words(icon)),
        ])
        for icon in sorted(symbols.values(), key=lambda icon: (-icon["popularity"], icon["name"]))
    ]
    ICONS.parent.mkdir(parents=True, exist_ok=True)
    ICONS.write_text("\n".join(lines) + "\n", encoding="utf-8", newline="\n")

    css = download(CSS_URL).decode()
    FONT.write_bytes(download(re.search(r"url\((https://[^)]+\.ttf)\)", css).group(1)))
    print(f"{len(lines)} icons, {ICONS.stat().st_size // 1024} KB; font {FONT.stat().st_size // 1024} KB")


if __name__ == "__main__":
    main()
