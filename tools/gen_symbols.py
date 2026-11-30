#!/usr/bin/env python3
"""
Genera las subpestañas de símbolos: puntuación, unidades, matemáticas, monedas y ordenantes textuales.

Uso:  python3 tools/gen_symbols.py core/layouts/src/main/resources/layouts
"""
import json
import os
import sys

MAX_POPUP = 32


def k(text, popup="", label=None):
    pop = [p for p in dict.fromkeys(popup.split()) if p != text]
    assert len(pop) <= MAX_POPUP, (text, len(pop))
    d = {"type": "char", "text": text}
    if label:
        d["label"] = label
    if pop:
        d["popup"] = pop
    return d


def row(items):
    """Lista de (texto, variantes); las variantes se separan con espacios o, si contienen espacios, se dan como lista."""
    return [k(t, p) if isinstance(p, str) else k(t, "", None) | ({"popup": p} if p else {}) for t, p in items]


BACKSPACE = {"type": "action", "action": "BACKSPACE", "width": 2.0}


def layout(id_, name, rows):
    rows = [row(r) for r in rows]
    rows[-1].append(BACKSPACE)
    return {"id": id_, "name": name, "version": 1, "rows": [{"keys": r} for r in rows]}


punctuation = layout("symbols_punctuation", "Puntuación", [
    [(".", "… ․ ‥"), (",", "‚ ،"), (";", "⁏ ؛"), (":", "∶ ꞉"), ("!", "¡ ‼ ⁉ ǃ"), ("?", "¿ ⁇ ⁈ ‽ ⸘ ؟"),
     ("\"", "“ ” „ ‟ « » ″"), ("'", "‘ ’ ‚ ‛ ‹ › ′"), ("(", "[ { ⟨ ⸨ ⁽ ₍"), (")", "] } ⟩ ⸩ ⁾ ₎")],
    [("-", "‐ ‑ ‒ – — ― ⸺ ⸻ ⁃"), ("_", "‗ ‾ ﹏"), ("/", "⁄ ∕ ⧸"), ("\\", "⧹ ∖"), ("|", "¦ ‖"),
     ("·", "• ‧ ∙ ⋅ ・"), ("*", "⁎ ⁑ ⁂ ✱ ✲"), ("&", "⁊ ﹠"), ("@", "﹫"), ("#", "♯ ﹟")],
    [("«", "‹ ⟪"), ("»", "› ⟫"), ("„", "“ ‚ ‘"), ("“", "” ‟"), ("‘", "’ ‛"), ("¶", "⁋ ❡ ⸿"), ("§", "⸹"),
     ("†", "‡ ⸸ ⹋"), ("※", "⁜ ⁛ ⁘ ⁙"), ("~", "⁓ ∼ 〜")],
    [("…", "⋯ ⋮ ⋰ ⋱"), ("`", "´ ˋ ˊ"), ("^", "ˆ ‸ ⁁"), ("¨", "˝"), ("¸", "˛"), ("¬", "⌐"), ("⸮", "⁇"), ("°", "º ˚")],
])

units = layout("symbols_units", "Unidades", [
    [("°", "℃ ℉ ˚"), ("′", "″ ‴ ⁗"), ("%", "‰ ‱ ٪"), ("µ", "μ"), ("Ω", "℧"), ("ℓ", ""), ("№", "℅ ℆"),
     ("℮", ""), ("℃", ""), ("℉", "")],
    [("m", "mm cm dm km µm nm Å"), ("m²", "cm² mm² km² ha"), ("m³", "cm³ dm³ mm³ L"), ("L", "mL cL dL hL"),
     ("g", "mg µg kg t"), ("s", "ms µs ns min h"), ("Hz", "kHz MHz GHz THz"), ("W", "kW MW Wh kWh"),
     ("V", "mV kV A mA"), ("N", "kN Pa kPa MPa bar")],
    [("km/h", "mph kn m/s"), ("J", "kJ cal kcal eV"), ("B", "KB MB GB TB PB bit"), ("dB", "dBm"),
     ("mol", "mmol"), ("cd", "lm lx"), ("ppm", "ppb"), ("in", "ft yd mi"), ("oz", "lb st"), ("gal", ["fl oz", "pt", "qt"])],
    [("²", "³ ⁴ ¹ ⁰"), ("⁻¹", "⁻² ⁻³"), ("½", "⅓ ⅔ ¼ ¾ ⅕ ⅖ ⅗ ⅘ ⅙ ⅚ ⅐ ⅛ ⅜ ⅝ ⅞ ⅑ ⅒ ↉"), ("×", "· ⋅"),
     ("/", "⁄ ∕"), ("±", "∓"), ("≈", "∼ ≃"), ("°C", "°F K")],
])

math = layout("symbols_math", "Matemáticas", [
    [("+", "± ∓ ∔ ⊕"), ("−", "∸ ⊖ ∓ -"), ("×", "⋅ ∙ ∗ ⊗ ⨯"), ("÷", "∕ ⁄ ⊘"), ("=", "≝ ≜ ≡ ≣ ⩵"),
     ("≠", "≢ ≉ ≇"), ("≈", "≅ ≃ ∼ ≊ ≋"), ("<", "≤ ≪ ⋘ ≲ ⊂ ⟨"), (">", "≥ ≫ ⋙ ≳ ⊃ ⟩"), ("≤", "≥ ≦ ≧ ⩽ ⩾")],
    [("√", "∛ ∜"), ("∞", "⧜ ⧝"), ("∑", "⅀ ⨁"), ("∏", "∐ ⨂"), ("∫", "∬ ∭ ∮ ∯ ∰ ∱ ∲ ∳ ⨌"), ("∂", "∇ ∆"),
     ("π", "ℼ ϖ"), ("∈", "∉ ∋ ∌ ∊"), ("⊂", "⊃ ⊆ ⊇ ⊄ ⊅ ⊊ ⊋"), ("∪", "∩ ⋃ ⋂ ∖ △")],
    [("∀", "∃ ∄ ∴ ∵"), ("¬", "∧ ∨ ⊻ ⊼ ⊽"), ("⇒", "⇐ ⇔ ⟹ ⟸ ⟺ → ← ↔ ↦"), ("∅", "⌀"), ("⊥", "⊤ ∥ ∦ ⟂"),
     ("∠", "∡ ∢ ⦜"), ("∝", "∼"), ("⌊", "⌋ ⌈ ⌉"), ("‖", "∣ ∤"), ("∘", "∙ ⊙ ⊚")],
    [("ℕ", "ℤ ℚ ℝ ℂ ℍ ℙ"), ("ℵ", "ℶ ℷ ℸ"), ("ⁿ", "ⁱ ⁺ ⁻ ⁼ ⁽ ⁾"), ("ₙ", "ᵢ ₊ ₋ ₌ ₍ ₎ ₓ"), ("∎", "□ ■"),
     ("′", "″ ‴"), ("!", "‼"), ("%", "‰")],
])

# U+20C0 som y U+20C1 riyal saudí (Unicode 17); U+20C2 rufiyaa y U+20C3 dírham de los EAU (Unicode 18).
currency = layout("symbols_currency", "Monedas", [
    [("€", "₠"), ("$", "¢ ﹩"), ("£", "₤"), ("¥", "円 元"), ("¢", "₵ ₡"), ("₽", "₱ ₲"), ("₹", "₨ ৳ ৲ ૱ ௹"),
     ("₩", "₭ ₮"), ("₪", "₸ ₼"), ("₾", "₺ ₴")],
    [("₿", "₳"), ("¤", ""), ("₦", "₰"), ("₫", "₯"), ("₣", "₢ ₥ ₧"), ("₶", "₷ ₻"), ("฿", "៛"), ("؋", "﷼"),
     ("₺", ""), ("₴", "")],
    [("\u20C3", ""), ("\u20C2", ""), ("\u20C1", ""), ("\u20C0", ""), ("﷼", ""), ("₸", ""), ("₼", ""), ("₱", ""),
     ("₲", ""), ("₵", "")],
    [("%", "‰ ‱"), ("#", "№"), ("+", "±"), ("−", ""), ("×", ""), ("÷", ""), ("=", ""), (".", ",")],
])

ordinals = layout("symbols_ordinals", "Ordenantes textuales", [
    [("º", "ª °"), ("ª", "º"), ("1.º", "1.ª 2.º 2.ª 3.º 3.ª"), ("№", "# ℔"), ("§", "§§ ¶"), ("•", "◦ ‣ ⁃ ∙ ● ○"),
     ("▪", "▫ ■ □ ◆ ◇ ◾ ◽"), ("➤", "▶ ► ▸ ➢ ➣ ➔ → ☞"), ("★", "☆ ✦ ✧ ✪ ✯ ✰"), ("✓", "✔ ☑ ✅")],
    [("①", "② ③ ④ ⑤ ⑥ ⑦ ⑧ ⑨ ⑩ ⑪ ⑫ ⑬ ⑭ ⑮ ⑯ ⑰ ⑱ ⑲ ⑳ ⓪"), ("❶", "❷ ❸ ❹ ❺ ❻ ❼ ❽ ❾ ❿ ⓫ ⓬ ⓭ ⓮ ⓯ ⓰ ⓱ ⓲ ⓳ ⓴ ⓿"),
     ("⑴", "⑵ ⑶ ⑷ ⑸ ⑹ ⑺ ⑻ ⑼ ⑽ ⑾ ⑿ ⒀ ⒁ ⒂ ⒃ ⒄ ⒅ ⒆ ⒇"), ("⒈", "⒉ ⒊ ⒋ ⒌ ⒍ ⒎ ⒏ ⒐ ⒑ ⒒ ⒓ ⒔ ⒕ ⒖ ⒗ ⒘ ⒙ ⒚ ⒛"),
     ("➀", "➁ ➂ ➃ ➄ ➅ ➆ ➇ ➈ ➉ ➊ ➋ ➌ ➍ ➎ ➏ ➐ ➑ ➒ ➓"), ("⓵", "⓶ ⓷ ⓸ ⓹ ⓺ ⓻ ⓼ ⓽ ⓾"),
     ("1.", "2. 3. 4. 5."), ("1)", "2) 3) 4) 5)"), ("(1)", "(2) (3) (4) (5)"), ("1.1.", "1.2. 1.3. 2.1.")],
    [("Ⅰ", "Ⅱ Ⅲ Ⅳ Ⅴ Ⅵ Ⅶ Ⅷ Ⅸ Ⅹ Ⅺ Ⅻ Ⅼ Ⅽ Ⅾ Ⅿ ↀ ↁ ↂ"), ("ⅰ", "ⅱ ⅲ ⅳ ⅴ ⅵ ⅶ ⅷ ⅸ ⅹ ⅺ ⅻ ⅼ ⅽ ⅾ ⅿ"),
     ("Ⓐ", "Ⓑ Ⓒ Ⓓ Ⓔ Ⓕ Ⓖ Ⓗ Ⓘ Ⓙ Ⓚ Ⓛ Ⓜ Ⓝ Ⓞ Ⓟ Ⓠ Ⓡ Ⓢ Ⓣ Ⓤ Ⓥ Ⓦ Ⓧ Ⓨ Ⓩ"), ("ⓐ", "ⓑ ⓒ ⓓ ⓔ ⓕ ⓖ ⓗ ⓘ ⓙ ⓚ ⓛ ⓜ ⓝ ⓞ ⓟ ⓠ ⓡ ⓢ ⓣ ⓤ ⓥ ⓦ ⓧ ⓨ ⓩ"),
     ("⒜", "⒝ ⒞ ⒟ ⒠ ⒡ ⒢ ⒣ ⒤ ⒥ ⒦ ⒧ ⒨ ⒩ ⒪ ⒫ ⒬ ⒭ ⒮ ⒯ ⒰ ⒱ ⒲ ⒳ ⒴ ⒵"), ("I.", "II. III. IV. V."), ("i.", "ii. iii. iv. v."),
     ("A.", "B. C. D. E."), ("a)", "b) c) d) e)"), ("(a)", "(b) (c) (d) (e)")],
    [("☐", "☑ ☒"), ("✗", "✘ ✕ ✖ ❌"), ("¹", "² ³ ⁴ ⁵ ⁶ ⁷ ⁸ ⁹ ⁰"), ("₁", "₂ ₃ ₄ ₅ ₆ ₇ ₈ ₉ ₀"), ("※", "⁂ ⁑ ⁕"),
     ("¶", "⁋ ❡"), ("†", "‡ ⹋"), ("°", "º")],
])

ALL = [punctuation, units, math, currency, ordinals]

if __name__ == "__main__":
    out = sys.argv[1]
    for lay in ALL:
        with open(os.path.join(out, lay["id"] + ".json"), "w", encoding="utf-8") as f:
            json.dump(lay, f, ensure_ascii=False, indent=1)
        widths = [sum(kk.get("width", 1) for kk in r["keys"]) for r in lay["rows"]]
        print(f"{lay['id']:22s} anchos {widths}, variantes {sum(len(kk.get('popup', [])) for r in lay['rows'] for kk in r['keys'])}")
