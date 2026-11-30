#!/usr/bin/env python3
"""
Recorta las fuentes Noto (OFL) a los caracteres que usa el teclado y las copia a
core/designsystem/src/main/res/font. Así los bloques poco comunes se ven en cualquier móvil
sin añadir decenas de megas al APK.

Uso:  python3 tools/gen_fonts.py <carpeta con las .ttf de Google Fonts> <raíz del proyecto>

Fuentes (https://github.com/google/fonts/tree/main/ofl): NotoSans, NotoSansGeorgian, NotoSansHebrew,
NotoSansArabic, NotoSansCoptic, NotoSansKR, NotoSansSymbols, NotoSansSymbols2, NotoSansMath y NotoColorEmoji.
"""
import glob
import json
import os
import sys

from fontTools import subset
from fontTools.ttLib import TTFont
from fontTools.varLib import instancer

SRC, ROOT = sys.argv[1], sys.argv[2]
RES = os.path.join(ROOT, "core/designsystem/src/main/res/font")
os.makedirs(RES, exist_ok=True)

# 1. Todos los puntos de código que puede mostrar el teclado.
used = set()
for path in glob.glob(os.path.join(ROOT, "core/layouts/src/main/resources/layouts/*.json")):
    def walk(node):
        if isinstance(node, dict):
            for key in ("text", "shifted", "label", "shiftedLabel", "hint"):
                if isinstance(node.get(key), str):
                    used.update(map(ord, node[key]))
            for p in node.get("popup", []):
                used.update(map(ord, p))
            for v in node.values():
                if isinstance(v, (list, dict)):
                    walk(v)
        elif isinstance(node, list):
            for v in node:
                walk(v)
    walk(json.load(open(path, encoding="utf-8")))
for m in json.load(open(os.path.join(ROOT, "core/unicode/src/main/resources/unicode/combining.json")))["marks"]:
    used.add(int(m["cp"], 16))
used.update([0x25CC, 0x00A0, 0x0640] + list(range(0x20, 0x7F)))  # círculo punteado, NBSP, tatweel, ASCII
used = {c for c in used if c > 0x1F and not (0x1F000 <= c <= 0x1FAFF)}

# 2. Cadena de respaldo: cada fuente se queda solo con lo que las anteriores no cubren.
CHAIN = [
    ("poly_noto_sans", "NotoSans[wdth,wght].ttf"),
    ("poly_noto_georgian", "NotoSansGeorgian[wdth,wght].ttf"),
    ("poly_noto_coptic", "NotoSansCoptic-Regular.ttf"),
    ("poly_noto_hebrew", "NotoSansHebrew[wdth,wght].ttf"),
    ("poly_noto_arabic", "NotoSansArabic[wdth,wght].ttf"),
    ("poly_noto_kr_jamo", "NotoSansKR[wght].ttf"),
    ("poly_noto_math", "NotoSansMath-Regular.ttf"),
    ("poly_noto_symbols", "NotoSansSymbols[wght].ttf"),
    ("poly_noto_symbols2", "NotoSansSymbols2-Regular.ttf"),
]
remaining = set(used)
for res_name, file_name in CHAIN:
    font = TTFont(os.path.join(SRC, file_name))
    if "fvar" in font:
        axes = {a.axisTag: (400 if a.axisTag == "wght" else 100) for a in font["fvar"].axes}
        font = instancer.instantiateVariableFont(font, axes)
    cmap = font.getBestCmap()
    # Para árabe, hebreo y hangul se conserva todo su bloque: el modelado necesita formas contextuales.
    keep = {c for c in remaining if c in cmap}
    if res_name in ("poly_noto_arabic", "poly_noto_hebrew", "poly_noto_kr_jamo", "poly_noto_georgian"):
        keep |= {c for c in cmap if c in used}
    if not keep:
        continue
    options = subset.Options()
    options.layout_features = ["*"]
    options.name_IDs = ["*"]
    options.notdef_outline = True
    options.glyph_names = False
    sub = subset.Subsetter(options)
    sub.populate(unicodes=sorted(keep))
    sub.subset(font)
    out = os.path.join(RES, res_name + ".ttf")
    font.save(out)
    remaining -= keep
    print(f"{res_name:22s} {len(keep):5d} caracteres  {os.path.getsize(out) // 1024:5d} KB")

# 3. Emoji en color (COLRv1, Android 12+): se quita la tabla SVG, que Android no usa.
emoji = TTFont(os.path.join(SRC, "NotoColorEmoji-Regular.ttf"))
if "SVG " in emoji:
    del emoji["SVG "]
out = os.path.join(RES, "poly_noto_color_emoji.ttf")
emoji.save(out)
print(f"poly_noto_color_emoji  {os.path.getsize(out) // 1024:5d} KB")

missing = sorted(remaining)
print(f"Sin cubrir por las fuentes incluidas ({len(missing)}):", " ".join(f"U+{c:04X}" for c in missing[:60]))
