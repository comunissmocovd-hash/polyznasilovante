#!/usr/bin/env python3
"""
Genera core/unicode/src/main/resources/unicode/emoji.json a partir de:
  - emoji-test.txt de Unicode Emoji 18.0
    (https://www.unicode.org/Public/emoji/18.0/emoji-test.txt)
  - anotaciones en español de CLDR: common/annotations/es.xml y common/annotationsDerived/es.xml

Uso:
  python3 tools/gen_emoji.py emoji-test.txt es.xml es-derived.xml core/unicode/src/main/resources/unicode/emoji.json

Solo se guardan los emoji totalmente cualificados. Las variantes de tono de piel se agrupan en su emoji
base (5 variantes con un único tono); las combinaciones de dos tonos distintos se omiten.
"""
import json
import sys
import xml.etree.ElementTree as ET

GROUPS = {
    "Smileys & Emotion": "SMILEYS",
    "People & Body": "PEOPLE",
    "Animals & Nature": "ANIMALS",
    "Food & Drink": "FOOD",
    "Travel & Places": "TRAVEL",
    "Activities": "ACTIVITIES",
    "Objects": "OBJECTS",
    "Symbols": "SYMBOLS",
    "Flags": "FLAGS",
}
TONES = [0x1F3FB, 0x1F3FC, 0x1F3FD, 0x1F3FE, 0x1F3FF]
VS16 = 0xFE0F


def key_of(cps):
    return tuple(c for c in cps if c != VS16 and c not in TONES)


def load_annotations(*paths):
    names, keywords = {}, {}
    for path in paths:
        for node in ET.parse(path).getroot().iter("annotation"):
            cp = node.get("cp", "").replace("️", "")
            text = (node.text or "").strip()
            if not cp or not text:
                continue
            if node.get("type") == "tts":
                names.setdefault(cp, text)
            else:
                keywords.setdefault(cp, [w.strip() for w in text.split("|") if w.strip()])
    return names, keywords


def main(test_path, es_path, es_derived_path, out_path):
    names_es, keywords_es = load_annotations(es_path, es_derived_path)
    entries, by_key = [], {}
    group = None
    version_line = ""
    with open(test_path, encoding="utf-8") as f:
        for raw in f:
            line = raw.rstrip("\n")
            if line.startswith("# Version:"):
                version_line = line.split(":", 1)[1].strip()
            if line.startswith("# group:"):
                group = GROUPS.get(line.split(":", 1)[1].strip())
                continue
            if not line or line.startswith("#") or group is None:
                continue
            codes, rest = line.split(";", 1)
            status, comment = rest.split("#", 1)
            if status.strip() != "fully-qualified":
                continue
            cps = [int(c, 16) for c in codes.split()]
            emoji = "".join(chr(c) for c in cps)
            parts = comment.strip().split(" ", 2)
            version = float(parts[1].lstrip("E"))
            name = parts[2]
            tones_used = {c for c in cps if c in TONES}
            if tones_used:
                if len(tones_used) == 1:
                    base = by_key.get(key_of(cps))
                    if base is not None:
                        base.setdefault("_tones", {})[TONES.index(tones_used.pop())] = emoji
                continue
            plain = emoji.replace("️", "")
            entry = {
                "e": emoji,
                "n": name,
                "c": group,
                "v": version,
            }
            es = names_es.get(plain)
            if es:
                entry["es"] = es
            kw = [k for k in keywords_es.get(plain, []) if k != es]
            if kw:
                entry["k"] = kw
            entries.append(entry)
            by_key.setdefault(key_of(cps), entry)

    for entry in entries:
        tones = entry.pop("_tones", None)
        if tones and len(tones) == 5:
            entry["t"] = [tones[i] for i in range(5)]

    data = {"emojiVersion": version_line, "entries": entries}
    with open(out_path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, separators=(",", ":"))
    new = [e for e in entries if e["v"] >= 18.0]
    print(f"{len(entries)} emoji base, {sum(1 for e in entries if 't' in e)} con tonos, "
          f"{sum(1 for e in entries if 'es' in e)} con nombre en español; Emoji {version_line}")
    print("Nuevos en 18.0:", " ".join(f"{e['e']} {e.get('es', e['n'])}" for e in new))


if __name__ == "__main__":
    main(*sys.argv[1:5])
