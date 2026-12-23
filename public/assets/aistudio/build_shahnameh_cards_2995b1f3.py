#!/usr/bin/env python3
"""اجرا:  python build_shahnameh_cards.py مسیر/ganjoor-data
shahnameh_source.json را می‌خواند و shahnameh_cards.json و .md را می‌سازد."""
import json, re, sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
DATA = Path(sys.argv[1] if len(sys.argv) > 1 else 'ganjoor-data') / 'poets/ferdousi/shahname'
FA = str.maketrans('0123456789', '۰۱۲۳۴۵۶۷۸۹')

def fa(x): return str(x).translate(FA)
def norm(s): return re.sub(r'[\u064B-\u065F\u200c\s«»؟!،؛:.\-]', '', s.replace('هٔ', 'ه'))
def round5(x): return int(x / 5 + .5) * 5

cards = []
for n, s in enumerate(json.loads((HERE / 'shahnameh_source.json').read_text('utf-8')), 1):
    poem = json.loads((DATA / f"{s['section']}.json").read_text('utf-8'))
    verses = poem['Verses']
    if isinstance(verses, str): verses = json.loads(verses)
    by = {}
    for v in sorted(verses, key=lambda v: v['VOrder']):
        by.setdefault(v['CoupletIndex'], []).append(v['Text'])
    couplets, gaps = [], []
    for a, b in s['ranges']:
        if couplets: gaps.append(len(couplets))
        couplets += [by[i] for i in range(a, b + 1)]
    for q in s['questions']:
        assert len(set(q['options'])) == 4, f'کارت {n}: گزینه‌ی تکراری'
        if 'proof' in q:  # جواب باید واقعاً در ابیات همین کارت باشد
            assert any(norm(q['proof']) in norm(''.join(c)) for c in couplets), f'کارت {n}: مصرع شاهد در کارت نیست'
    words = sum(len(' '.join(c).split()) for c in couplets)
    cards.append(dict(id=n, title=s['title'], source=poem['FullTitle'],
        url='https://ganjoor.net' + poem['FullUrl'], couplets=couplets, gapBefore=gaps,
        wordCount=words, silentSeconds=round5(words / 2 + 5), aloudSeconds=round5(words / 1.65 + 5),
        questions=s['questions'], note=s.get('note', '')))

(HERE / 'shahnameh_cards.json').write_text(json.dumps(dict(
    attribution='متن ابیات: گنجور (ganjoor.net) — https://github.com/ganjoor/ganjoor-data',
    cards=cards), ensure_ascii=False, indent=1), 'utf-8')

md = ['# کارت‌های شاهنامه (برای بازبینی)', 'متن ابیات از [گنجور](https://ganjoor.net)', '']
for c in cards:
    md += [f"## {fa(c['id'])}. {c['title']}", f"[{c['source'].split(' » ', 2)[-1]}]({c['url']})  ",
           f"{fa(len(c['couplets']))} بیت · بی‌صدا {fa(c['silentSeconds'])} ثانیه · بلندخوانی {fa(c['aloudSeconds'])} ثانیه", '']
    if c['note']: md += [f"> {c['note']}", '']
    for i, (a, b) in enumerate(c['couplets']):
        if i in c['gapBefore']: md += ['[…]  ']
        md += [f'{a}  ', f'\u3000\u3000{b}  ']
    for q in c['questions']:
        md += ['', f"**{q['text']}**", '']
        md += [f"- {o}{' ✅' if i == q['correctIndex'] else ''}" for i, o in enumerate(q['options'])]
    md += ['']
(HERE / 'shahnameh_cards.md').write_text('\n'.join(md), 'utf-8')
print(len(cards), 'cards,', sum(len(c['questions']) for c in cards), 'questions')
