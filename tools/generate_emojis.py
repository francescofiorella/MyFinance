"""Downloads the list of emojis for the icon picker.

Run from the repository root, with no dependencies: python tools/generate_emojis.py

Writes one line per emoji and group with the emoji, the group, its names in English and Italian (separated by a comma),
its search words in both languages and its variants (skin tones and genders), separated by tabs. The list comes from
Google's emoji2-emojipicker library, under the Apache License 2.0, and the names from Unicode's CLDR, under the Unicode
License.
"""

import io
import json
import re
import unicodedata
import urllib.request
import zipfile
from pathlib import Path

LIBRARY_VERSION = "1.7.0"
CLDR_VERSION = "48.0.0"
LIBRARY_URL = (
    "https://dl.google.com/android/maven2/androidx/emoji2/emoji2-emojipicker/"
    f"{LIBRARY_VERSION}/emoji2-emojipicker-{LIBRARY_VERSION}.aar"
)
CLDR_URL = f"https://raw.githubusercontent.com/unicode-org/cldr-json/{CLDR_VERSION}/cldr-json"

LANGUAGES = ("en", "it")

EMOJIS = Path("app/src/main/assets/emojis.tsv")

# The library's files, in its order, and the groups shown in the picker.
GROUPS = {
    "emotions": "smileys",
    "people_gender_inclusive": "people",
    "animals_nature": "nature",
    "food_drink": "food",
    "travel_places": "travel",
    "activity": "activities",
    "objects": "objects",
    "symbols": "symbols",
    "flags": "flags",
}
VARIATION_SELECTOR = "\ufe0f"


def download(url):
    with urllib.request.urlopen(url) as response:
        return response.read()


def annotations(language):
    result = {}
    for package, key in (("cldr-annotations-derived-full", "annotationsDerived"), ("cldr-annotations-full", "annotations")):
        result |= json.loads(download(f"{CLDR_URL}/{package}/{key}/{language}/annotations.json"))[key]["annotations"]
    return result


# As PickerCatalog.kt splits the query.
def words(text):
    plain = "".join(char for char in unicodedata.normalize("NFKD", text) if not unicodedata.combining(char)).lower()
    return re.findall(r"[a-z0-9]+", plain)


def main():
    library = zipfile.ZipFile(io.BytesIO(download(LIBRARY_URL)))
    annotations_by_language = [annotations(language) for language in LANGUAGES]
    lines = []
    for file, group in GROUPS.items():
        for line in filter(None, library.read(f"res/raw/emoji_category_{file}.csv").decode("utf-8").splitlines()):
            emoji, *variants = line.split(",")
            names, search_words = [], set()
            for annotations_of in annotations_by_language:
                annotation = annotations_of.get(emoji) or annotations_of[emoji.replace(VARIATION_SELECTOR, "")]
                names.append(" ".join(words(annotation["tts"][0])))
                search_words |= {word for keyword in annotation.get("default", []) for word in words(keyword)}
            search_words -= set(" ".join(names).split())
            lines.append("\t".join([
                emoji, group, ",".join(dict.fromkeys(names)), " ".join(sorted(search_words)), " ".join(variants)
            ]))
    EMOJIS.write_text("\n".join(lines) + "\n", encoding="utf-8", newline="\n")
    print(f"{len(lines)} emojis, {EMOJIS.stat().st_size // 1024} KB")


if __name__ == "__main__":
    main()
