"""Build the app's bundled SQLite database from the processed Tanzil JSON.
Usage: python3 -I build_db.py <qdata/out dir> <output quran.db>"""
import sys, json, sqlite3, os
src, out = sys.argv[1], sys.argv[2]
L = lambda n: json.load(open(os.path.join(src, n), encoding='utf-8'))
surahs, pages, juz, quran, attr = L('surahs.json'), L('pages.json'), L('juz.json'), L('quran.json'), L('attribution.json')
sajdas = {(x['sura'], x['aya']) for x in L('sajdas.json')} if os.path.exists(os.path.join(src,'sajdas.json')) else set()
if os.path.exists(out): os.remove(out)
db = sqlite3.connect(out)
db.executescript('''
PRAGMA user_version = 2;
CREATE TABLE surah (number INTEGER PRIMARY KEY NOT NULL, name_ar TEXT NOT NULL, name_translit TEXT NOT NULL, name_en TEXT NOT NULL,
  ayah_count INTEGER NOT NULL, revelation_type TEXT NOT NULL, revelation_order INTEGER NOT NULL, start_page INTEGER NOT NULL, end_page INTEGER NOT NULL);
CREATE TABLE ayah (id INTEGER PRIMARY KEY NOT NULL, sura INTEGER NOT NULL, aya INTEGER NOT NULL, page INTEGER NOT NULL, juz INTEGER NOT NULL,
  hizb_quarter INTEGER NOT NULL, sajda INTEGER NOT NULL, text_ar TEXT NOT NULL, text_ar_display TEXT NOT NULL);
CREATE UNIQUE INDEX idx_ayah_sura_aya ON ayah(sura, aya);
CREATE INDEX idx_ayah_page ON ayah(page);
CREATE TABLE page (page INTEGER PRIMARY KEY NOT NULL, start_sura INTEGER NOT NULL, start_aya INTEGER NOT NULL, end_sura INTEGER NOT NULL, end_aya INTEGER NOT NULL, juz INTEGER NOT NULL);
CREATE TABLE juz (juz INTEGER PRIMARY KEY NOT NULL, sura INTEGER NOT NULL, aya INTEGER NOT NULL, page INTEGER NOT NULL);
CREATE TABLE meta (key TEXT PRIMARY KEY NOT NULL, value TEXT NOT NULL);
-- Pluggable text layers: translations and tafsirs from any scholar, in any language.
CREATE TABLE text_source (id TEXT PRIMARY KEY NOT NULL, kind TEXT NOT NULL CHECK (kind IN ('translation','tafsir')),
  language_code TEXT NOT NULL, language_name TEXT NOT NULL, name TEXT NOT NULL, author TEXT NOT NULL,
  rtl INTEGER NOT NULL DEFAULT 0, licence TEXT NOT NULL, source_url TEXT NOT NULL, source_version TEXT NOT NULL,
  is_default INTEGER NOT NULL DEFAULT 0, sort_order INTEGER NOT NULL DEFAULT 0);
-- One row per ayah for translations; a tafsir row may cover a run of ayahs (ayah_from..ayah_to, by ayah.id).
CREATE TABLE source_text (source_id TEXT NOT NULL REFERENCES text_source(id), ayah_from INTEGER NOT NULL, ayah_to INTEGER NOT NULL,
  text TEXT NOT NULL, PRIMARY KEY (source_id, ayah_from)) WITHOUT ROWID;
''')
for s in surahs:
    db.execute('INSERT INTO surah VALUES (?,?,?,?,?,?,?,?,?)', (s['number'], s['nameArabic'], s['nameTransliterated'], s['nameEnglish'],
        s['ayahCount'], s['revelationType'], s['revelationOrder'], s['startPage'], s['endPage']))
page_juz = {}
stripped = 0
for i, a in enumerate(quran, 1):
    ar = a['ar']; disp = ar
    if a.get('basmalaPrefixed'):
        w = ar.split(' ')
        disp = ' '.join(w[4:]); stripped += 1
        assert disp, (a['s'], a['a'])
    page_juz.setdefault(a['page'], a['juz'])
    db.execute('INSERT INTO ayah VALUES (?,?,?,?,?,?,?,?,?)', (i, a['s'], a['a'], a['page'], a['juz'], a['hizbQuarter'],
        1 if (a['s'], a['a']) in sajdas else 0, ar, disp))
    db.execute('INSERT INTO source_text VALUES (?,?,?,?)', ('ha.gumi', i, i, a['ha']))
db.execute('INSERT INTO text_source VALUES (?,?,?,?,?,?,?,?,?,?,?,?)', ('ha.gumi', 'translation', 'ha', 'Hausa',
    'Fassarar Gumi', 'Sheikh Abubakar Mahmoud Gumi', 0,
    'Tanzil translations: non-commercial use only; other use needs permission from the translator or publisher.',
    'https://tanzil.net/trans/', 'Tanzil ha.gumi, last update 2010-08-16', 1, 1))
for p in pages:
    db.execute('INSERT INTO page VALUES (?,?,?,?,?,?)', (p['page'], p['startSura'], p['startAya'], p['endSura'], p['endAya'], page_juz[p['page']]))
for j in juz:
    db.execute('INSERT INTO juz VALUES (?,?,?,?)', (j['juz'], j['sura'], j['aya'], j['page']))
meta = {'data_version': '2', 'arabic_source': 'Tanzil Quran Text (Uthmani, Version 1.1), tanzil.net, CC BY 3.0',
        'hausa_source': 'Tanzil ha.gumi, Abubakar Mahmoud Gumi (Hausa), tanzil.net, non-commercial use',
        'metadata_source': 'Tanzil Quran Metadata 1.0, CC BY 3.0', 'attribution_json': json.dumps(attr, ensure_ascii=False)}
db.executemany('INSERT INTO meta VALUES (?,?)', meta.items())
db.commit()
c = db.execute
print('ayahs', c('select count(*) from ayah').fetchone(), 'surahs', c('select count(*) from surah').fetchone(),
      'pages', c('select count(*) from page').fetchone(), 'juz', c('select count(*) from juz').fetchone(), 'basmala stripped', stripped,
      'sajdas', c('select count(*) from ayah where sajda=1').fetchone(), 'gumi rows', c("select count(*) from source_text where source_id='ha.gumi'").fetchone())
for s,a in [(2,1),(95,1),(97,1),(9,1),(1,1)]:
    print(s,a,c('select text_ar_display from ayah where sura=? and aya=?',(s,a)).fetchone()[0][:60])
db.execute('VACUUM'); db.close()
print('size', os.path.getsize(out))
