#!/usr/bin/env python3
"""
Genera las distribuciones de AFI, griego, cirílico, georgiano, árabe, hebreo y hangul jamo.

Uso:  python3 tools/gen_scripts.py core/layouts/src/main/resources/layouts

Las variantes de pulsación larga combinan listas elegidas a mano con las que se deducen
de la base de datos Unicode (letras cuya descomposición canónica empieza por la tecla).
"""
import json
import os
import sys
import unicodedata as ud

MAX_POPUP = 32


def ch(cp):
    return chr(cp)


def k(text, popup=(), shifted=None, label=None, shifted_label=None, width=None, hint=None):
    popup = [p for p in dict.fromkeys(popup) if p and p != text]
    assert len(popup) <= MAX_POPUP, (text, len(popup))
    d = {"type": "char", "text": text}
    if shifted is not None:
        d["shifted"] = shifted
    if label is not None:
        d["label"] = label
    if shifted_label is not None:
        d["shiftedLabel"] = shifted_label
    if hint is not None:
        d["hint"] = hint
    if popup:
        d["popup"] = popup
    if width is not None:
        d["width"] = width
    return d


def act(action, width=1.0, label=None):
    d = {"type": "action", "action": action, "width": width}
    if label:
        d["label"] = label
    return d


def spacer(width=0.5):
    return {"type": "spacer", "width": width}


def layout(id_, name, script, rows):
    return {"id": id_, "name": name, "script": script, "version": 1, "rows": [{"keys": r} for r in rows]}


def derived(base, ranges, limit=MAX_POPUP):
    """Letras precompuestas (en NFC) cuya descomposición canónica empieza por `base`."""
    out = []
    for lo, hi in ranges:
        for cp in range(lo, hi + 1):
            c = chr(cp)
            if ud.category(c) not in ("Ll", "Lu", "Lo", "Lm"):
                continue
            if ud.normalize("NFC", c) != c:
                continue
            d = ud.normalize("NFD", c)
            if len(d) > 1 and d[0] == base:
                out.append(c)
    return out[:limit]


def split(s):
    return s.split()


# ───────────────────────────── AFI ─────────────────────────────
# Fila 1 vocales, fila 2 oclusivas/nasales/líquidas, fila 3 fricativas/aproximantes,
# fila 4 suprasegmentales y modificadores. Cubre IPA Extensions, Spacing Modifier Letters,
# Phonetic Extensions (+ Supplement) y Latin Extended-F/G (extIPA y logopedia).
LATIN_EXT_G = [chr(c) for c in list(range(0x1DF00, 0x1DF1F)) + list(range(0x1DF25, 0x1DF2B))
               if ud.name(chr(c), None)]
LATIN_EXT_F = [chr(c) for c in range(0x10780, 0x107BB) if ud.name(chr(c), None)]

ipa = layout("ipa", "Alfabeto Fonético Internacional", "IPA", [
    [
        k("i", split("y ɪ ʏ ɨ ʉ ᵻ ᵿ ɩ ᶖ")),
        k("e", split("ø ɘ ɵ ɛ œ ɜ ɞ ɤ ᴇ ⱸ")),
        k("a", split("æ ɐ ɶ ɑ ɒ ᴀ ᴂ ᴁ ᶏ ᶐ")),
        k("o", split("ɔ ɤ ʌ ɒ ɞ ᴏ ᴐ ᴑ ⱺ ᶗ")),
        k("u", split("ɯ ʊ ʉ ɷ ᴜ ᵾ ᶙ ᴝ ᴞ")),
        k("ə", split("ɚ ɘ ɵ ɜ ɝ ᵊ ᶕ ᶔ")),
        k("ɛ", split("ɜ ɞ ɝ ᶓ ᴈ ɛ̃")),
        k("ɔ", split("ɒ ʌ ᶗ ᴐ ɔ̃")),
        k("ɪ", split("ʏ ᵻ ᴉ ɩ")),
        k("ʊ", split("ʉ ᵿ ɷ ᶷ")),
    ],
    [
        k("p", split("b ʙ ɓ ᵽ ᶈ ᵱ ᶀ ᵬ")),
        k("t", split("d ʈ ɖ ɗ ʇ ᶑ ƫ ᵵ ᵭ ȶ ȡ")),
        k("k", split("g ɡ ɠ ʞ ᶄ ᶃ ɢ ʛ")),
        k("q", split("ɢ ʛ ʠ ꝗ")),
        k("ʔ", split("ʡ ʕ ʢ ʖ ʘ ǀ ǁ ǂ ǃ")),
        k("m", split("ɱ ɯ ᵯ ᶆ ɰ")),
        k("n", split("ɲ ŋ ɳ ɴ ɺ ᵰ ᶇ ȵ")),
        k("ɾ", split("r ɽ ɹ ɻ ʀ ʁ ⱱ ɺ ɼ ɿ ᵲ ᵳ ᶉ ʴ")),
        k("l", split("ɫ ɬ ɮ ɭ ʎ ʟ ɺ ᶅ ȴ ꞎ")),
        k("ŋ", split("ɴ ɲ ɳ ᵑ")),
    ],
    [
        k("f", split("v ɸ β ʋ ⱱ ⱴ ᶂ ᵮ ᶌ")),
        k("θ", split("ð ᶿ")),
        k("s", split("z ʃ ʒ ʂ ʐ ɕ ʑ ᶊ ᶎ ᵴ ᵶ ʆ ʓ")),
        k("ʃ", split("ʒ ʂ ʐ ʄ ᶋ ᶚ ʆ ʓ")),
        k("ç", split("ʝ x ɣ χ ʁ ʍ ɧ")),
        k("x", split("ɣ ɰ χ ʁ ꭓ ꭔ")),
        k("h", split("ɦ ħ ʕ ɧ ʜ ʢ ɥ")),
        k("j", split("ʝ ɟ ʄ ɥ ɰ ʎ")),
        k("w", split("ʍ ɥ ɰ ʬ ʭ")),
        k("ʒ", split("ʐ ʑ ʓ ǯ")),
    ],
    [
        act("TAB_DIACRITICS", 1.5, "◌̃"),
        k("ˈ", split("ˌ ꞉ ˑ ˘ ˔ ˕ ˖ ˗")),
        k("ː", split("ˑ ꞉ ˘")),
        k("ʰ", split("ʱ ʲ ʷ ˠ ˤ ⁿ ˡ ᵊ ᵝ ᶣ ᶹ ᶿ ᵐ ᵑ ʳ ʴ ʵ ʶ ˀ ˁ ᶻ ᶼ ᶽ ᶾ ʼ") + LATIN_EXT_F[:7]),
        k("ʼ", split("ʻ ʽ ˀ ˁ ˮ ˭ ˬ")),
        k("˥", split("˦ ˧ ˨ ˩ ꜛ ꜜ ˩˥ ˥˩ ˧˥ ˨˩˦ ꜒ ꜓ ꜔ ꜕ ꜖")),
        k("‿", split("͡ ͜ ‖ |"), label="‿"),
        k("𝼄", LATIN_EXT_G[:MAX_POPUP], label="ext"),
        act("BACKSPACE", 1.5),
    ],
])

# ───────────────────────────── Griego ─────────────────────────────
GREEK_RANGES = [(0x0370, 0x03FF), (0x1F00, 0x1FFF)]


def gk(base, extra=(), shifted=None):
    pop = list(extra) + derived(base, GREEK_RANGES)
    return k(base, pop[:MAX_POPUP], shifted=shifted)


greek = layout("greek", "Griego (moderno y politónico)", "GREEK", [
    [
        k(";", split("· ʹ ͵ ΄ ΅ ͺ ᾽ ᾿ ῾ ῀ ῁ ῍ ῎ ῏ ῝ ῞ ῟ ῭ ΅ ` ´ ῾"), shifted=":"),
        gk("ς", ["ϲ", "ϛ", "ϸ"]),
        gk("ε", ["έ", "ϵ", "϶", "ͱ"]),
        gk("ρ", ["ϱ", "ϼ", "ῥ", "ῤ"]),
        gk("τ", ["ϯ", "ͳ"]),
        gk("υ", ["ύ", "ϋ", "ΰ", "ϒ"]),
        gk("θ", ["ϑ"]),
        gk("ι", ["ί", "ϊ", "ΐ", "ͺ", "ϳ"]),
        gk("ο", ["ό"]),
        gk("π", ["ϖ", "ϡ", "ͳ", "ͷ"]),
    ],
    [
        gk("α", ["ά"]),
        gk("σ", ["ϲ", "ϣ", "ϭ", "ϻ", "ϸ"]),
        gk("δ", ["ϝ", "ͷ"]),
        gk("φ", ["ϕ", "ϥ"]),
        gk("γ", ["ϫ"]),
        gk("η", ["ή", "ϩ", "ͱ"]),
        gk("ξ", ["ϗ"]),
        gk("κ", ["ϰ", "ϟ", "ϙ", "ϗ"]),
        gk("λ", []),
        k("ϝ", split("ϛ ϙ ϟ ϡ ϳ ͱ ͳ ͷ ϸ ϻ ϣ ϥ ϧ ϩ ϫ ϭ ϯ"), label="ϝ"),
    ],
    [
        act("SHIFT", 1.5),
        gk("ζ", []),
        gk("χ", ["ϧ"]),
        gk("ψ", []),
        gk("ω", ["ώ"]),
        gk("β", ["ϐ"]),
        gk("ν", []),
        gk("μ", ["µ"]),
        act("BACKSPACE", 1.5),
    ],
])

# ───────────────────────────── Cirílico ─────────────────────────────
CYR_RANGES = [(0x0400, 0x04FF), (0x0500, 0x052F), (0xA640, 0xA69F), (0x1C80, 0x1C8F)]
# Las letras y dígrafos del abjasio van al principio de su tecla base
# (ә = labialización, ь = palatalización): г → ӷ гь гә ӷь ӷә, к → қ ҟ кь кә…
CYR_EXTRA = {
    "й": "ҋ ј ӣ",
    "ц": "ҵ цә ҵә ꙡ ꚏ",
    "у": "ў ү ұ ҩ ӯ ӱ ӳ ѹ ꙋ ᲂ ѵ ѷ",
    "к": "қ ҟ кь кә қь қә ҟь ҟә ҝ ҡ ӄ ԟ ԛ ќ ꚃ ѯ ҁ",
    "е": "ё є ѐ ә ӛ ѣ ᲇ ꙓ ѥ",
    "н": "ң ҥ ӈ ӊ ԣ ԩ њ ԋ ꚍ",
    "г": "ӷ гь гә ӷь ӷә ґ ғ ҕ ӻ ѓ ԍ",
    "ш": "шь шә щ ꚗ ꙟ",
    "щ": "ꚗ ш",
    "з": "ӡ ӡә ҙ ӟ ԅ ԑ ѕ ꙁ ꙃ ꙅ ꚅ ѯ",
    "х": "ҳ хь хә ҳә ҩ ӽ ӿ һ ԧ ꚕ",
    "ф": "ѳ ꚞ",
    "ы": "ӹ ꙑ ꙏ",
    "в": "ᲀ ԝ ꚉ",
    "а": "ә ӑ ӓ ӕ ѧ ꙗ ꙙ ꙛ",
    "п": "ԥ ҧ ѱ ꚑ",
    "р": "ҏ ԗ ԛ",
    "о": "ӧ ө ӫ ѻ ѡ ѽ ѿ ᲂ ꙩ ꙫ ꙭ ꙮ ꚙ ꚛ",
    "л": "љ ԓ ӆ ԯ ԉ ԕ ꙥ",
    "д": "дә џ џь ђ ԁ ԃ ԭ ᲁ ꚁ ꙣ",
    "ж": "жь жә җ ӂ ӝ ԃ ԫ ꚅ",
    "э": "є ӭ",
    "я": "ѧ ѩ ꙗ ꙙ ѫ ѭ ԙ",
    "ч": "ҷ ҽ ҿ џ ҹ ӌ ӵ ԇ ꚇ ꚓ ћ",
    "с": "ҫ ԍ ᲃ ꙅ",
    "м": "ӎ ԡ ꙧ",
    "и": "і ї ӣ ӥ ѝ ӏ ꙇ",
    "т": "ҭ тә ҭә ҭ ԏ ᲄ ᲅ ꚋ ћ",
    "ь": "ә ъ ӏ ꙏ ꙍ ҍ ᲆ ꙑ",
    "б": "ѱ",
    "ю": "ꙕ ꙉ",
}


def cy(base):
    extra = split(CYR_EXTRA.get(base, ""))
    return k(base, (extra + derived(base, CYR_RANGES))[:MAX_POPUP])


cyrillic = layout("cyrillic", "Cirílico (ЙЦУКЕН ampliado)", "CYRILLIC", [
    [cy(c) for c in "йцукенгшщзх"],
    [cy(c) for c in "фывапролджэ"],
    [act("SHIFT", 1.0)] + [cy(c) for c in "ячсмитьбю"] + [act("BACKSPACE", 1.0)],
])

# ───────────────────────────── Georgiano ─────────────────────────────
# Mayús → Mtavruli (Georgian Extended, U+1C90…). Variantes: letra «de Mayús» tradicional,
# Asomtavruli (U+10A0…) y Nuskhuri (Georgian Supplement, U+2D00…).
TRADITIONAL_SHIFT = {"წ": "ჭ", "რ": "ღ", "ტ": "თ", "ს": "შ", "ჯ": "ჟ", "ზ": "ძ", "ც": "ჩ"}
ARCHAIC = {"ე": "ჱ", "ი": "ჲ", "უ": "ჳ", "ხ": "ჴ", "ო": "ჵ", "ფ": "ჶ", "ყ": "ჷ", "ა": "ჸ ჺ", "გ": "ჹ", "ნ": "ჼ ჽ", "ბ": "ჾ ჿ"}


def mtavruli(c):
    cp = ord(c)
    return chr(cp - 0x10D0 + 0x1C90) if 0x10D0 <= cp <= 0x10FF else c


def ancient(c):
    cp = ord(c)
    out = []
    if 0x10D0 <= cp <= 0x10F5:
        out += [chr(cp - 0x10D0 + 0x10A0), chr(cp - 0x10D0 + 0x2D00)]
    elif cp == 0x10F7:
        out += ["Ⴧ", "ⴧ"]
    elif cp == 0x10FD:
        out += ["Ⴭ", "ⴭ"]
    return out


def ge(c):
    pop = []
    trad = TRADITIONAL_SHIFT.get(c)
    if trad:
        pop += [trad, mtavruli(trad)] + ancient(trad)
    pop += split(ARCHAIC.get(c, ""))
    pop += ancient(c)
    for a in split(ARCHAIC.get(c, "")):
        pop += ancient(a)
    return k(c, pop, shifted=mtavruli(c))


georgian = layout("georgian", "Georgiano (mjedruli · mtavruli · asomtavruli · nuskhuri)", "GEORGIAN", [
    [ge(c) for c in "ქწერტყუიოპ"],
    [ge(c) for c in "ასდფგჰჯკლ"] + [k("ჿ", ["ჼ", "ჽ", "ჾ", "჻"], shifted=mtavruli("ჿ"))],
    [act("SHIFT", 1.5)] + [ge(c) for c in "ზხცვბნმ"] + [act("BACKSPACE", 1.5)],
])

# ───────────────────────────── Árabe ─────────────────────────────
# Mayús = capa de harakat (como en los teclados de PC). Variantes: letras de Arabic Supplement
# y del bloque árabe para persa, urdu, pastún, kurdo, sindhi, uigur…
TATWEEL = "ـ"
ARABIC_DIGITS = list("١٢٣٤٥٦٧٨٩٠")
PERSIAN_DIGITS = list("۱۲۳۴۵۶۷۸۹۰")
AR_POP = {
    "ض": "ڝ ۻ", "ص": "ڝ ڞ ۻ", "ث": "ٽ ٿ", "ق": "ٯ ڧ ڨ", "ف": "ڡ ڢ ڣ ڤ ڥ ڦ ݠ ݡ",
    "غ": "ۼ ݝ ݞ ݟ", "ع": "ڠ ۼ ݝ ݞ ݟ", "ه": "ھ ہ ۂ ۃ ە ۿ", "خ": "ݗ ݮ", "ح": "ځ ڂ څ ݗ ݮ ݯ ݲ ݼ",
    "ج": "چ ڃ ڄ ڇ ڿ ݘ", "ش": "ښ ڛ ڜ ۺ ݜ", "س": "ښ ڛ ڜ ݜ ݭ ݰ ݽ ݾ", "ي": "ی ئ ى ێ ې ۍ ے ۓ ٸ ݵ ݶ ݷ",
    "ب": "پ ٻ ڀ ݐ ݑ ݒ ݓ ݔ ݕ ݖ", "ل": "لا لأ لإ لآ ڵ ڶ ڷ ڸ ݪ", "ا": "أ إ آ ٱ ٲ ٳ ٵ ٴ ء ݳ ݴ",
    "ت": "ٹ ٺ ټ ٽ ٿ ة ۃ", "ن": "ں ڻ ڼ ڽ ڹ ݧ ݨ ݩ", "م": "ݥ ݦ ۾", "ك": "ک ڪ ګ ڬ ڭ ڮ گ ڰ ڱ ڲ ڳ ڴ ݢ ݣ ݤ ػ ؼ",
    "ط": "ڟ", "ظ": "ڟ", "ء": "ٔ ٕ ٴ", "ؤ": "ٶ", "ر": "ڑ ڒ ړ ڔ ڕ ږ ڗ ژ ڙ ۯ ݛ ݫ ݬ ݱ", "ى": "ئ ی ے ۓ ݺ ݻ ݵ ݶ ݷ",
    "ة": "ۃ ۀ ە", "و": "ۆ ۇ ۈ ۉ ۊ ۋ ۏ ۄ ۅ ٶ ٷ ؤ ݸ ݹ", "ز": "ژ ڒ ڗ ڙ ݫ ݬ", "د": "ڈ ډ ڊ ڋ ڌ ڍ ڎ ڏ ڐ ۮ ݙ ݚ", "ذ": "ڈ ڌ",
}
AR_SHIFT = {
    "ض": "َ", "ص": "ً", "ث": "ُ", "ق": "ٌ", "ف": "ِ", "غ": "ٍ",
    "ع": "ّ", "ه": "ْ", "خ": "ٰ", "ح": "ٓ", "ج": "ٔ",
    "ش": "ٕ", "س": TATWEEL, "ي": "ئ", "ا": "أ", "ل": "لا", "ت": "ـٰ",
    # Marcas vocálicas de kurdo, pastún, sindhi, uigur…:
    "ب": "\u065A",  # carón árabe (v pequeña encima)
    "ن": "\u065B",  # circunflejo árabe (v invertida encima)
    "م": "\u065C",  # punto debajo
    "ك": "\u0656",  # alif suscrita
    "ط": "\u0657",  # damma invertida
}


def ar(c, digit=None):
    pop = ([digit, PERSIAN_DIGITS[ARABIC_DIGITS.index(digit)]] if digit else []) + split(AR_POP.get(c, ""))
    shifted = AR_SHIFT.get(c)
    shifted_label = None
    if shifted and ud.category(shifted[0]) == "Mn":
        shifted_label = TATWEEL + shifted
    return k(c, pop, shifted=shifted, shifted_label=shifted_label, hint=digit)


arabic_row1 = "ضصثقفغعهخحج"
arabic = layout("arabic", "Árabe (con harakat y letras de otros idiomas)", "ARABIC", [
    [ar(c, ARABIC_DIGITS[i] if i < 10 else None) for i, c in enumerate(arabic_row1)],
    [ar(c) for c in "شسيبلاتنمكط"],
    [act("SHIFT", 1.0, TATWEEL + "\u064E")] + [ar(c) for c in "ذءؤرىةوزظد"] + [act("BACKSPACE", 1.0)],
])

# ───────────────────────────── Hebreo ─────────────────────────────
# Mayús = capa de niqqud (como la capa AltGr de SI-1452).
HE_SHIFT = {
    "ש": "ְ", "ד": "ֱ", "ג": "ֲ", "כ": "ֳ", "ע": "ִ", "י": "ֵ",
    "ח": "ֶ", "ל": "ַ", "ך": "ָ", "ף": "ֹ",
    "ז": "ֻ", "ס": "ּ", "ב": "ׁ", "ה": "ׂ", "נ": "ֿ", "מ": "ׇ",
    "צ": "ֺ", "ת": "׃", "ץ": "ׄ",
    "ק": "ֽ", "ר": "־", "א": "׀", "ט": "׆", "ו": "ׅ",
}
HE_POP = {
    "ש": "שׁ שׂ שּׁ שּׂ", "ב": "בּ בֿ", "כ": "כּ כֿ", "פ": "פּ פֿ ף", "ו": "וּ וֹ װ ױ", "י": "יִ ײ ײַ ױ",
    "א": "אַ אָ אּ ﭏ", "ה": "הּ", "ת": "תּ", "ד": "דּ", "ג": "גּ ג׳", "ז": "ז׳", "צ": "צ׳ ץ׳", "ח": "ח׳",
    "׳": "״ ' \" ־ ֑ ֒ ֓ ֔ ֕ ֖ ֗ ֘ ֙ ֚ ֛ ֜ ֝ ֞ ֟ ֠ ֡ ֢ ֣ ֤ ֥ ֦ ֧ ֨ ֩",  # + te'amim (cantilación)
}


def he(c):
    shifted = HE_SHIFT.get(c)
    label = ("◌" + shifted) if shifted else None
    return k(c, split(HE_POP.get(c, "")), shifted=shifted, shifted_label=label)


hebrew = layout("hebrew", "Hebreo (con niqqud)", "HEBREW", [
    [he(c) for c in "׳קראטוןםפ"] + [k("־", split("״ ׀ ׆ ׳"), label="־")],
    [he(c) for c in "שדגכעיחלךף"],
    [act("SHIFT", 1.0, "\u25CC\u05B8")] + [he(c) for c in "זסבהנמצתץ"] + [act("BACKSPACE", 1.0)],
])

# ───────────────────────────── Hangul jamo ─────────────────────────────
# Dubeolsik. Las teclas escriben jamo conjuntivos del bloque Hangul Jamo (U+1100…11FF):
# consonantes como iniciales (choseong) y vocales (jungseong). El motor convierte
# en finales (jongseong) según el contexto y, si se activa, compone sílabas (NFC).
def compat_label(conj):
    """Rótulo de compatibilidad (U+3131…) a partir del nombre Unicode del jamo."""
    name = ud.name(conj)
    short = name.split()[-1]
    for cp in range(0x3131, 0x318F):
        if ud.name(chr(cp)).endswith(" " + short):
            return chr(cp)
    return conj


def hg(conj, shifted=None, popup=()):
    return k(
        conj,
        list(popup),
        shifted=shifted,
        label=compat_label(conj),
        shifted_label=compat_label(shifted) if shifted else None,
    )


L = lambda cp: chr(cp)
hangul = layout("hangul", "Hangul jamo (dubeolsik)", "HANGUL", [
    [
        hg(L(0x1107), L(0x1108), [L(0x112B), L(0x112C), L(0x1121)]),  # ㅂ ㅃ · ᄫ ᄬ ᄡ
        hg(L(0x110C), L(0x110D), [L(0x114E), L(0x1150)]),             # ㅈ ㅉ
        hg(L(0x1103), L(0x1104), [L(0x1117)]),                         # ㄷ ㄸ
        hg(L(0x1100), L(0x1101), [L(0x115A)]),                         # ㄱ ㄲ
        hg(L(0x1109), L(0x110A), [L(0x1140), L(0x113C), L(0x113E)]),  # ㅅ ㅆ · ᅀ ᄼ ᄾ
        hg(L(0x116D), None, [L(0x1184), L(0x1185), L(0x1188)]),        # ㅛ
        hg(L(0x1167), None, [L(0x1180), L(0x1181)]),                   # ㅕ
        hg(L(0x1163), None, [L(0x1178), L(0x1179)]),                   # ㅑ
        hg(L(0x1162), L(0x1164)),                                      # ㅐ ㅒ
        hg(L(0x1166), L(0x1168)),                                      # ㅔ ㅖ
    ],
    [
        spacer(0.5),
        hg(L(0x1106), None, [L(0x111D)]),                              # ㅁ · ᄝ
        hg(L(0x1102), None, [L(0x1113), L(0x1114), L(0x1115)]),        # ㄴ
        hg(L(0x110B), None, [L(0x114C), L(0x1159), L(0x115F)]),        # ㅇ · ᅌ ᅙ (relleno)
        hg(L(0x1105), None, [L(0x111B), L(0x1118)]),                   # ㄹ · ᄛ
        hg(L(0x1112), None, [L(0x1159)]),                              # ㅎ · ᅙ
        hg(L(0x1169), None, [L(0x116A), L(0x116B), L(0x116C), L(0x1182)]),  # ㅗ
        hg(L(0x1165), None, [L(0x117C), L(0x117E)]),                   # ㅓ
        hg(L(0x1161), None, [L(0x119E), L(0x11A2), L(0x1160)]),        # ㅏ · ᆞ ᆢ (relleno)
        hg(L(0x1175), None, [L(0x1198), L(0x119C)]),                   # ㅣ
        spacer(0.5),
    ],
    [
        act("SHIFT", 1.5),
        hg(L(0x110F)),                                                 # ㅋ
        hg(L(0x1110)),                                                 # ㅌ
        hg(L(0x110E), None, [L(0x1154), L(0x1155)]),                   # ㅊ
        hg(L(0x1111), None, [L(0x1157)]),                              # ㅍ · ᅗ
        hg(L(0x1172), None, [L(0x1194), L(0x1191)]),                   # ㅠ
        hg(L(0x116E), None, [L(0x116F), L(0x1170), L(0x1171), L(0x1189)]),  # ㅜ
        hg(L(0x1173), None, [L(0x1174), L(0x1196)]),                   # ㅡ
        act("BACKSPACE", 1.5),
    ],
])

# ───────────────────────────── Salida ─────────────────────────────
ALL = [ipa, greek, cyrillic, georgian, arabic, hebrew, hangul]

if __name__ == "__main__":
    out_dir = sys.argv[1]
    for lay in ALL:
        for row in lay["rows"]:
            for key in row["keys"]:
                for s in [key.get("text", "")] + key.get("popup", []) + [key.get("shifted") or ""]:
                    for c in s:
                        assert ud.name(c, None) or ud.category(c) != "Cn", (lay["id"], hex(ord(c)))
        path = os.path.join(out_dir, lay["id"] + ".json")
        with open(path, "w", encoding="utf-8") as f:
            json.dump(lay, f, ensure_ascii=False, indent=1)
        n = sum(len(r["keys"]) for r in lay["rows"])
        v = sum(len(kk.get("popup", [])) for r in lay["rows"] for kk in r["keys"])
        print(f"{lay['id']:9s} {n:3d} teclas, {v:4d} variantes")
