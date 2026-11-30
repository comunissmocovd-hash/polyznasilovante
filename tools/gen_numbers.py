# Genera core/layouts/src/main/resources/layouts/numbers.json
# Uso: python3 tools/gen_numbers.py core/layouts/src/main/resources/layouts/numbers.json
import json, sys
def k(t, p="", w=None):
    d = {"type": "char", "text": t}
    if p: d["popup"] = p.split()
    if w: d["width"] = w
    return d
rows = [
  [k("1","¹ ₁ ½ ⅓ ¼ ⅛"),k("2","² ₂ ⅔"),k("3","³ ₃ ¾ ⅜"),k("4","⁴ ₄ ⅘"),k("5","⁵ ₅ ⅝"),
   k("6","⁶ ₆"),k("7","⁷ ₇ ⅞"),k("8","⁸ ₈ ∞"),k("9","⁹ ₉"),k("0","⁰ ₀ ° ∅")],
  [k("@"),k("#","№ ♯"),k("€","$ £ ¥ ₽ ₾ ₪ ₩ ¢ ₹"),k("_","‾"),k("&","§ ¶"),
   k("-","– — ‐ − ±"),k("+","± ∓"),k("(","[ { < ⟨"),k(")","] } > ⟩"),k("/","\\ | ÷ ⁄")],
  [{"type":"action","action":"TAB_SYMBOLS","label":"=\\<","width":1.5},
   k("*","† ‡ ★ ×"),k("\"","“ ” „ « » ″"),k("'","‘ ’ ‚ ‹ › ′"),k(":"),k(";"),k("!","¡ ‼"),k("?","¿ ⁇"),
   {"type":"action","action":"BACKSPACE","width":1.5}],
]
out = {"id":"numbers","name":"Números","version":1,"rows":[{"keys":r} for r in rows]}
json.dump(out, open(sys.argv[1],"w"), ensure_ascii=False, indent=2)
