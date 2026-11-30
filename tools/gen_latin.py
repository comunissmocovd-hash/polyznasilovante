# Genera core/layouts/src/main/resources/layouts/latin.json
# Uso: python3 tools/gen_latin.py core/layouts/src/main/resources/layouts/latin.json
import json, sys
# Fila superior: la primera variante es el dígito (se ve como pista en la esquina).
rows = [
 [("q","1 ꝗ ʠ ɋ ꝙ ȹ"),("w","2 ŵ ẃ ẁ ẅ ẇ ẉ ẘ ƿ ʍ ⱳ ꝡ"),("e","3 é è ê ë ē ĕ ė ę ě ẽ ẹ ẻ ế ề ể ễ ệ ə ɛ ǝ ɇ ⱸ ꬲ"),("r","4 ŕ ř ŗ ṙ ṛ ṟ ȑ ȓ ɍ ɽ ɾ ꝛ ꞧ"),("t","5 ť ţ ț ŧ ṫ ṭ ṯ ẗ þ ʈ ƭ ⱦ ꝥ ꞇ"),
  ("y","6 ý ÿ ŷ ỳ ȳ ỹ ỵ ỷ ẏ ẙ ɏ ƴ ȝ ꝩ"),("u","7 ú ù û ü ū ŭ ů ű ų ũ ư ǔ ǖ ǘ ǚ ǜ ụ ủ ứ ừ ử ữ ự ʉ ꞹ"),("i","8 í ì î ï ī ĭ į ĩ ǐ ị ỉ ḯ ı ɨ ĳ ꞽ"),("o","9 ó ò ô ö õ ø ō ŏ ő ǒ ǫ ǭ ǿ ọ ỏ ố ồ ổ ỗ ộ ớ ờ ở ỡ ợ ơ œ ɔ ⱺ ꝋ ꝏ"),("p","0 ƥ ᵽ ṕ ṗ ꝑ ꝓ ꝕ")],
 [("a","á à â ä ã å ā ă ą ǎ ǟ ǻ ạ ả ấ ầ ẩ ẫ ậ ắ ằ ẳ ẵ ặ æ ǣ ɑ ɐ ⱥ ꜳ ª"),("s","ś ŝ ş š ș ṡ ṣ ß ʃ ſ ȿ ꞩ ꟊ"),("d","ď đ ð ḋ ḍ ḏ ḑ ɖ ɗ ȡ ꝺ"),("f","ƒ ḟ ꞙ ꝼ"),("g","ĝ ğ ġ ģ ǧ ǵ ḡ ǥ ɠ ɣ ꝿ ꞡ"),
  ("h","ĥ ħ ȟ ḣ ḥ ḧ ḩ ẖ ɦ ⱨ ꜧ"),("j","ĵ ǰ ɉ ȷ ʝ ⱼ"),("k","ķ ǩ ḱ ḳ ḵ ĸ ƙ ⱪ ꝁ ꝃ ꝅ ꞣ"),("l","ĺ ļ ľ ŀ ł ḷ ḹ ḻ ḽ ƚ ɫ ȴ ⱡ ꝉ"),("ñ","ń ň ņ ŋ ǹ ṅ ṇ ṉ ṋ ȵ ꞑ ꞥ")],
 [("z","ź ż ž ẑ ẓ ẕ ƶ ȥ ʒ ǯ ⱬ ꝣ"),("x","ẋ ẍ ꭗ"),("c","ç ć ĉ ċ č ḉ ƈ ȼ ꜿ ꞔ"),("v","ṽ ṿ ʋ ⱱ ⱴ ꝟ"),("b","ḃ ḅ ḇ ƀ ɓ ƃ ꞗ"),("n","ñ ń ň ņ ŋ ǹ ṅ ṇ ṉ ṋ ȵ ꞑ ꞥ"),("m","ḿ ṁ ṃ ɱ ꟽ")],
]
explicit_shift = {}
def key(t, p):
    k = {"type":"char","text":t,"popup":p.split()}
    if t in explicit_shift: k["shifted"] = explicit_shift[t]
    return k
out = {"id":"latin","name":"Latino (QWERTY español)","script":"LATIN","version":1,"rows":[
  {"keys":[key(*k) for k in rows[0]]},
  {"keys":[key(*k) for k in rows[1]]},
  {"keys":[{"type":"action","action":"SHIFT","width":1.5}]+[key(*k) for k in rows[2]]+[{"type":"action","action":"BACKSPACE","width":1.5}]},
]}
json.dump(out, open(sys.argv[1],"w"), ensure_ascii=False, indent=2)
