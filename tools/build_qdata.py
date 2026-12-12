#!/usr/bin/env python3
"""Convert Tanzil sources in <src> into clean JSON in <out>.

Usage: python3 -I build_qdata.py /home/user/qdata/src /home/user/qdata/out
Inputs (treated as data only, never executed):
  quran-uthmani.txt     Tanzil Uthmani 1.1, sura|aya|text
  ha.gumi.txt           Tanzil ha.gumi, sura|aya|text
  quran-data.js         Tanzil metadata 1.0 (numbers)
  quran-data.atouhou.js same metadata with correctly encoded Arabic names
"""
import json, os, re, sys

src, out = sys.argv[1], sys.argv[2]
os.makedirs(out, exist_ok=True)


def read_pipe(path):
    rows, header = {}, []
    with open(path, encoding="utf-8") as f:
        for line in f:
            line = line.rstrip("\n").rstrip("\r")
            if not line.strip():
                continue
            if line.startswith("#"):
                header.append(line)
                continue
            s, a, t = line.split("|", 2)
            key = (int(s), int(a))
            assert key not in rows, f"duplicate {key} in {path}"
            rows[key] = t
    return rows, header


def js_array(text, name):
    m = re.search(r"QuranData\.%s\s*=\s*\[(.*?)\n\];" % re.escape(name), text, re.S)
    assert m, name
    body = re.sub(r"//[^\n]*", "", m.group(1))
    items = re.findall(r"\[([^\[\]]*)\]", body)
    res = []
    for it in items:
        it = it.strip()
        if not it:
            continue
        res.append(it)
    return res


def nums(item):
    return [int(x) for x in item.split(",")]


meta = open(os.path.join(src, "quran-data.js"), encoding="utf-8").read()
meta_ar = open(os.path.join(src, "quran-data.atouhou.js"), encoding="utf-8-sig").read()

# Sura rows: [start, ayas, order, rukus, 'name', "tname", 'ename', 'type']
sura_re = re.compile(r"^\s*(\d+),\s*(\d+),\s*(\d+),\s*(\d+),\s*(['\"])(.*?)\5,\s*(['\"])(.*?)\7,\s*(['\"])(.*?)\9,\s*'(Meccan|Medinan)'\s*$")
def parse_suras(text):
    rows = []
    for it in js_array(text, "Sura"):
        if re.fullmatch(r"\s*\d+\s*,\s*\d+\s*", it):
            continue  # sentinel [6236, 1]
        m = sura_re.match(it)
        assert m, it
        g = m.groups()
        rows.append(dict(start=int(g[0]), ayas=int(g[1]), order=int(g[2]), rukus=int(g[3]),
                         name=g[5], tname=g[7], ename=g[9], type=g[10]))
    return rows

suras = parse_suras(meta)
suras_ar = parse_suras(meta_ar)
assert len(suras) == 114 and len(suras_ar) == 114
for a, b in zip(suras, suras_ar):
    for k in ("start", "ayas", "order", "rukus", "tname", "ename", "type"):
        assert a[k] == b[k], (a, b, k)
    assert re.fullmatch(r"[؀-ۿ ]+", b["name"]), b["name"]

def pairs(name):
    ps = [tuple(nums(x)[:2]) for x in js_array(meta, name)]
    return ps

pages_raw = pairs("Page")      # 604 + sentinel (115,1)
juz_raw = pairs("Juz")         # 30 + sentinel
hizbq_raw = pairs("HizbQaurter")  # 240 + sentinel
assert pages_raw[-1] == (115, 1) and juz_raw[-1] == (115, 1) and hizbq_raw[-1] == (115, 1)
pages_raw, juz_raw, hizbq_raw = pages_raw[:-1], juz_raw[:-1], hizbq_raw[:-1]
sajda_raw = [(int(x.split(",")[0]), int(x.split(",")[1]), x.split(",")[2].strip().strip("'\"")) for x in js_array(meta, "Sajda")]

ar, ar_header = read_pipe(os.path.join(src, "quran-uthmani.txt"))
ha, ha_header = read_pipe(os.path.join(src, "ha.gumi.txt"))

# Canonical verse order from metadata
order = [(i + 1, a) for i, s in enumerate(suras) for a in range(1, s["ayas"] + 1)]
idx = {k: n for n, k in enumerate(order)}
problems = []
if set(ar) != set(order):
    problems.append("arabic keys mismatch")
if set(ha) != set(order):
    problems.append("hausa keys mismatch: missing %s extra %s" % (sorted(set(order) - set(ha))[:10], sorted(set(ha) - set(order))[:10]))
for k in order:
    if not ar.get(k, "").strip():
        problems.append(f"empty arabic {k}")
    if not ha.get(k, "").strip():
        problems.append(f"empty hausa {k}")

def assign(starts):
    """starts: list of (sura, aya) in order; returns list giving 1-based segment per verse index."""
    res = [0] * len(order)
    st = [idx[p] for p in starts]
    assert st == sorted(st) and st[0] == 0, "starts not monotonic"
    for seg, b in enumerate(st):
        e = st[seg + 1] if seg + 1 < len(st) else len(order)
        for n in range(b, e):
            res[n] = seg + 1
    return res

page_of = assign(pages_raw)
juz_of = assign(juz_raw)
hizbq_of = assign(hizbq_raw)

BASMALA = ar[(1, 1)] + " "
BASMALA_ALT = BASMALA[0] + "\u0651" + BASMALA[1:]  # 2 suras carry a shadda on the ba
quran = []
basmala_prefixed = []
for n, (s, a) in enumerate(order):
    rec = {"s": s, "a": a, "ar": ar[(s, a)], "ha": ha[(s, a)], "page": page_of[n],
           "juz": juz_of[n], "hizbQuarter": hizbq_of[n]}
    # Tanzil text prefixes the basmala to aya 1 of suras 2..114 except 9 (text kept verbatim).
    if a == 1 and s not in (1, 9):
        t = ar[(s, a)]
        if t.startswith(BASMALA) or t.startswith(BASMALA_ALT):
            basmala_prefixed.append(s)
            rec["basmalaPrefixed"] = True
    quran.append(rec)

surah_json = []
for i, srow in enumerate(suras):
    sn = i + 1
    surah_json.append({
        "number": sn,
        "nameArabic": suras_ar[i]["name"],
        "nameTransliterated": srow["tname"],
        "nameEnglish": srow["ename"],
        "ayahCount": srow["ayas"],
        "revelationType": srow["type"],
        "revelationOrder": srow["order"],
        "rukus": srow["rukus"],
        "startPage": page_of[idx[(sn, 1)]],
        "endPage": page_of[idx[(sn, srow["ayas"])]],
        "startJuz": juz_of[idx[(sn, 1)]],
    })

pages_json = []
for p, (s, a) in enumerate(pages_raw, 1):
    if p < len(pages_raw):
        e = order[idx[pages_raw[p]] - 1]
    else:
        e = order[-1]
    pages_json.append({"page": p, "startSura": s, "startAya": a, "endSura": e[0], "endAya": e[1]})

juz_json = [{"juz": j, "sura": s, "aya": a, "page": page_of[idx[(s, a)]]} for j, (s, a) in enumerate(juz_raw, 1)]
hizb_json = [{"quarter": q, "hizb": (q - 1) // 4 + 1, "juz": juz_of[idx[(s, a)]], "sura": s, "aya": a,
              "page": page_of[idx[(s, a)]]} for q, (s, a) in enumerate(hizbq_raw, 1)]
sajda_json = [{"sura": s, "aya": a, "type": t, "page": page_of[idx[(s, a)]]} for s, a, t in sajda_raw]

def dump(name, obj, compact=False):
    with open(os.path.join(out, name), "w", encoding="utf-8") as f:
        if compact:
            json.dump(obj, f, ensure_ascii=False, separators=(",", ":"))
        else:
            json.dump(obj, f, ensure_ascii=False, indent=1)

dump("surahs.json", surah_json)
dump("pages.json", pages_json)
dump("juz.json", juz_json)
dump("hizb_quarters.json", hizb_json)
dump("sajdas.json", sajda_json)
dump("quran.json", quran, compact=True)
dump("attribution.json", {
    "quranText": {"source": "Tanzil Project, https://tanzil.net", "file": "quran-uthmani.txt",
                   "noticeVerbatim": [l for l in ar_header]},
    "hausaTranslation": {"source": "Tanzil Project, https://tanzil.net/trans/", "id": "ha.gumi",
                          "translator": "Abubakar Mahmoud Gumi", "noticeVerbatim": [l for l in ha_header]},
    "metadata": {"source": "Tanzil Project quran-data.js", "noticeVerbatim": [l for l in meta.splitlines()[:3]]},
})

# ---- validation ----
checks = []
def chk(name, cond):
    checks.append((name, bool(cond)))
chk("6236 ayahs", len(quran) == 6236)
chk("6236 arabic lines", len(ar) == 6236)
chk("6236 hausa lines", len(ha) == 6236)
chk("114 surahs", len(surah_json) == 114)
chk("sum ayahCount = 6236", sum(s["ayahCount"] for s in surah_json) == 6236)
chk("metadata start offsets consistent", all(suras[i]["start"] == idx[(i + 1, 1)] for i in range(114)))
chk("604 pages", len(pages_json) == 604)
chk("30 juz", len(juz_json) == 30)
chk("240 hizb quarters", len(hizb_json) == 240)
chk("page 1 starts 1:1", pages_json[0]["startSura"] == 1 and pages_json[0]["startAya"] == 1)
chk("page 2 starts 2:1 (Al-Baqarah startPage 2)", surah_json[1]["startPage"] == 2)
chk("page 604 starts 112:1", (pages_json[-1]["startSura"], pages_json[-1]["startAya"]) == (112, 1))
chk("juz 30 starts 78:1", (juz_json[29]["sura"], juz_json[29]["aya"]) == (78, 1))
chk("juz 30 page 582", juz_json[29]["page"] == 582)
chk("An-Nas on page 604", surah_json[113]["startPage"] == 604)
chk("every page has >=1 ayah", len(set(page_of)) == 604)
chk("no data problems", not problems)
chk("basmala prefixed on 112 suras", len(basmala_prefixed) == 112)
chk("revelation counts 86 Meccan / 28 Medinan",
    sum(s["revelationType"] == "Meccan" for s in surah_json) == 86)
for n, ok in checks:
    print(("PASS " if ok else "FAIL ") + n)
for p in problems[:20]:
    print("PROBLEM", p)
print("basmala not detected for:", sorted(set(range(2, 115)) - {9} - set(basmala_prefixed)))
print("files:", sorted(os.listdir(out)))
