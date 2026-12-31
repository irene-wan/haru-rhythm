#!/usr/bin/env python3
"""Preserve the original outlines for built-in headings; no user-entered text uses this font.

Usage (from project root, with fonttools==4.61.1):
  git show 997671a2ae5e0aae2890d70a8507f765c7988991:app/src/main/assets/fonts/Gaegu-Bold.ttf > /tmp/hr-gaegu-source.ttf
  python3 tools/subset-report-font.py /tmp/hr-gaegu-source.ttf
"""
import hashlib
import sys
from pathlib import Path

from fontTools import subset
from fontTools.ttLib import TTFont

PROJECT = Path(__file__).resolve().parents[1]
MAIN = PROJECT / "app/src/main"
OUT = MAIN / "assets/fonts/HaruJournalHeadings-Bold.ttf"
SOURCE_SHA256 = "cc38a4af9506a45254d1ce07c589ec473d9e5f0be319e5a77b17c214903f8c1c"


def build(source):
    if hashlib.sha256(source.read_bytes()).hexdigest() != SOURCE_SHA256:
        raise SystemExit("Source font differs from the documented OFL release.")
    original = TTFont(source, recalcTimestamp=False)
    # Keep all printable Latin/ASCII, Korean jamo, common punctuation and every
    # character appearing in native application strings/code/resources. Unicode
    # fallback remains the Android system font, as before.
    points = set(range(0x20, 0x100)) | set(range(0x1100, 0x1200)) | set(range(0x3130, 0x3190)) | set(range(0x2000, 0x2070))
    for folder, suffix in (("java", "*.java"), ("res", "*.xml")):
        for file in sorted((MAIN / folder).rglob(suffix)):
            points.update(map(ord, file.read_text(encoding="utf8")))
    options = subset.Options()
    options.name_IDs = ["*"]
    options.name_languages = ["*"]
    options.name_legacy = True
    options.glyph_names = True
    options.hinting = True
    options.recalc_timestamp = False
    engine = subset.Subsetter(options)
    engine.populate(unicodes=points)
    engine.subset(original)
    # This is an OFL derivative, not the complete Google Fonts release.
    replacement = {1:"Haru Journal Headings", 2:"Bold", 3:"HaruJournalHeadings-Bold-1.0", 4:"Haru Journal Headings Bold", 6:"HaruJournalHeadings-Bold", 16:"Haru Journal Headings", 17:"Bold"}
    for record in original["name"].names:
        if record.nameID in replacement:
            record.string = replacement[record.nameID].encode(record.getEncoding())
    original.save(OUT)
    # Confirm the font subset covers the same original codepoints and preserves
    # the exact glyph outlines, metrics and font-wide ascent/descent.
    sourceFont = TTFont(source)
    result = TTFont(OUT)
    originalMap, newMap = sourceFont.getBestCmap(), result.getBestCmap()
    expected = set(originalMap) & points
    assert expected <= newMap.keys()
    for code in expected:
        a, b = originalMap[code], newMap[code]
        assert sourceFont["glyf"][a].getCoordinates(sourceFont["glyf"]) == result["glyf"][b].getCoordinates(result["glyf"]), hex(code)
        assert sourceFont["hmtx"][a] == result["hmtx"][b], hex(code)
    assert (result["hhea"].ascent, result["hhea"].descent) == (sourceFont["hhea"].ascent, sourceFont["hhea"].descent)
    assert result["name"].getDebugName(0)==sourceFont["name"].getDebugName(0)
    assert result["name"].getDebugName(13)==sourceFont["name"].getDebugName(13)
    print(f"{len(expected)} mapped codepoints verified, {OUT.stat().st_size} bytes")


if __name__ == "__main__":
    if len(sys.argv) != 2:
        raise SystemExit("Pass the path to the unmodified source TTF.")
    build(Path(sys.argv[1]))
