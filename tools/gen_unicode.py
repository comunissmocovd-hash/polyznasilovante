#!/usr/bin/env python3
"""
Genera core/unicode/src/main/resources/unicode/combining.json: todas las marcas combinantes
de los bloques que usa el teclado, con nombre, clase combinante canónica (ccc) y sección.

Uso:  python3 tools/gen_unicode.py core/unicode/src/main/resources/unicode/combining.json
"""
import json
import sys
import unicodedata as ud

BLOCKS = [
    ("COMBINING_DIACRITICAL_MARKS", 0x0300, 0x036F),
    ("COMBINING_DIACRITICAL_MARKS_EXTENDED", 0x1AB0, 0x1AFF),
    ("COMBINING_DIACRITICAL_MARKS_SUPPLEMENT", 0x1DC0, 0x1DFF),
    ("COMBINING_HALF_MARKS", 0xFE20, 0xFE2F),
    ("CYRILLIC", 0x0483, 0x0489),
    ("CYRILLIC_EXTENDED_A", 0x2DE0, 0x2DFF),
    ("CYRILLIC_EXTENDED_B", 0xA66F, 0xA69F),
    # Marcas árabes: harakat, signos coránicos, marcas para otras lenguas (Kurdo, Pastún, Sindhi…).
    ("ARABIC", 0x0610, 0x061A),
    ("ARABIC", 0x064B, 0x065F),
    ("ARABIC", 0x0670, 0x0670),
    ("ARABIC", 0x06D6, 0x06ED),
    ("ARABIC_EXTENDED_B", 0x0898, 0x089F),
    ("ARABIC_EXTENDED_A", 0x08CA, 0x08FF),
]

ABOVE = {230, 232, 228, 216, 214, 199}
BELOW = {220, 202, 222, 218, 200, 204}
DOUBLE = {233, 234}


def section(cp, block, ccc, name):
    if block.startswith("ARABIC"):
        return "ARABIC"
    if block.startswith("CYRILLIC"):
        return "CYRILLIC"
    if ccc in DOUBLE or "DOUBLE" in name or block == "COMBINING_HALF_MARKS":
        return "DOUBLE"
    if ccc == 1 or "OVERLAY" in name or "STROKE" in name:
        return "OVERLAY"
    if ccc in BELOW or " BELOW" in name:
        return "BELOW"
    if ccc in ABOVE or " ABOVE" in name:
        return "ABOVE"
    return "OTHER"


def main(out):
    marks = []
    for block, lo, hi in BLOCKS:
        for cp in range(lo, hi + 1):
            c = chr(cp)
            name = ud.name(c, None)
            if not name or ud.category(c) not in ("Mn", "Me", "Mc"):
                continue
            if cp == 0x034F:  # COMBINING GRAPHEME JOINER: invisible, no es un diacrítico
                continue
            ccc = ud.combining(c)
            marks.append({
                "cp": f"{cp:04X}",
                "name": name,
                "ccc": ccc,
                "block": block,
                "section": section(cp, block, ccc, name),
            })
    data = {"unicodeVersion": ud.unidata_version, "marks": marks}
    with open(out, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=0)
    counts = {}
    for m in marks:
        counts[m["section"]] = counts.get(m["section"], 0) + 1
    print(len(marks), "marcas", counts)


if __name__ == "__main__":
    main(sys.argv[1])
