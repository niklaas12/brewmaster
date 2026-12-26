"""Schnelle Pruefung der erzeugten Dateien ohne Spiel. Aufruf: python werkzeuge/pruefe.py   (Exit 1 bei Fehlern)
Prueft: Modelle und Texturen vorhanden, Texte vollstaendig und in beiden Sprachen, Platzhalter gleich, jede Zutat mit Aroma, zu jeder Sorte aus Botanik ein Brauprofil."""
import glob
import json
import os
import re
import sys

R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main')
A = os.path.join(R, 'resources', 'assets', 'brewmaster')
D = os.path.join(R, 'resources', 'data')
BOTANIK = os.path.join(R, '..', '..', '..', '..', 'botanik', 'mod', 'src', 'main', 'resources', 'data')
fehler = []


def lies(p):
    with open(p, encoding='utf-8') as f:
        return json.load(f)


def da(art, ref, endung):
    ns, p = ref.split(':') if ':' in ref else ('minecraft', ref)
    return ns != 'brewmaster' or os.path.exists(os.path.join(A, art, p + endung))


benutzt = set()
for f in glob.glob(A + '/models/**/*.json', recursive=True) + glob.glob(A + '/blockstates/*.json'):
    n = os.path.relpath(f, A)
    m = lies(f)
    refs = [m.get('parent')] + [o['model'] for o in m.get('overrides', [])] + [v['model'] for v in m.get('variants', {}).values()] + [t['apply']['model'] for t in m.get('multipart', [])]
    fehler += [f'{n}: Modell {r} fehlt' for r in refs if r and not da('models', r, '.json')]
    for r in m.get('textures', {}).values():
        benutzt.add(r)
        if not r.startswith('#') and not da('textures', r, '.png'):
            fehler.append(f'{n}: Textur {r} fehlt')
    for e in m.get('elements', []):
        if any(not -16 <= c <= 32 for c in e['from'] + e['to']):
            fehler.append(f'{n}: Quader ausserhalb')
        # Ohne eigene uv nimmt das Spiel die Masse des Quaders. Ausserhalb von 0 bis 16 liegt im Atlas schon das naechste Bild
        for s, x in e.get('faces', {}).items():
            quer = {'x': (1, 2), 'y': (0, 2), 'z': (0, 1)}['x' if s in ('east', 'west') else 'y' if s in ('up', 'down') else 'z']
            if any(not 0 <= u <= 16 for u in x.get('uv') or [e[k][i] for k in ('from', 'to') for i in quer]):
                fehler.append(f'{n}: Bildausschnitt ausserhalb ({s})')
for f in glob.glob(A + '/textures/**/*.png', recursive=True):
    r = 'brewmaster:' + os.path.relpath(f, A + '/textures')[:-4].replace('\\', '/')
    if r not in benutzt and '/mob_effect/' not in f.replace('\\', '/'):
        fehler.append('unbenutzte Textur ' + r)

de, en = lies(A + '/lang/de_de.json'), lies(A + '/lang/en_us.json')
fehler += [f'Text {k} nur in einer Sprache' for k in set(de) ^ set(en)]
fehler += [f'Platzhalter in {k} verschieden' for k in set(de) & set(en) if len(re.findall(r'%s|%\d', de[k])) != len(re.findall(r'%s|%\d', en[k]))]
code = ''.join(open(f, encoding='utf-8').read() for f in glob.glob(R + '/java/**/*.java', recursive=True))
for k in set(re.findall(r'"((?:[a-z_]+\.)+brewmaster(?:\.[a-z0-9_]+)+)"', code)):
    if k not in de:
        fehler.append('Text fehlt: ' + k)
for k in set(re.findall(r'"((?:[a-z_]+\.)+brewmaster(?:\.[a-z0-9_]+)*\.)" \+', code)):
    if not any(x.startswith(k) for x in de):
        fehler.append('Kein Text beginnt mit ' + k)
inhalt = open(R + '/java/fantasyserver/brewmaster/inhalt/Inhalt.java', encoding='utf-8').read()
bloecke = {os.path.basename(f)[:-5] for f in glob.glob(A + '/blockstates/*.json')}
gegenstaende = {os.path.basename(f)[:-5] for f in glob.glob(A + '/models/item/*.json')}
for b in bloecke:
    if b.removeprefix('gross_') not in inhalt:
        fehler.append('Blockstate ohne Block: ' + b)


def daten(art):
    return {os.path.basename(f)[:-5]: lies(f) for f in glob.glob(f'{D}/brewmaster/brewmaster/{art}/*.json')}


profile = {os.path.basename(f)[:-5]: lies(f) for f in glob.glob(f'{D}/botanik/brewmaster/brauprofil/*.json')}
sorten = {os.path.basename(f)[:-5]: lies(f) for f in glob.glob(BOTANIK + '/botanik/botanik/sorte/*.json')}
zutaten = daten('zutat')
for art, x in (('zutat', zutaten), ('hefe', daten('hefe')), ('stil', daten('stil'))):
    for n, d in x.items():
        if not any(k.split('.')[-1] == n for k in de):
            fehler.append(f'{art} {n} ohne Namen')
        if art == 'zutat' and not d['profil']['aromen']:
            fehler.append(f'{art} {n} ohne Aroma')
fehler += [f'Text fehlt: wert.brewmaster.{w} (Stil {n})' for n, d in daten('stil').items() for w in d.get('werte', {}) if 'wert.brewmaster.' + w not in de]
fehler += [f'Sorte {n} ohne Brauprofil' for n in set(sorten) - set(profile)] + [f'Brauprofil {n} ohne Sorte' for n in set(profile) - set(sorten)]
fehler += [f'Brauprofil {n} ohne Aroma' for n, d in profile.items() if not d['aromen']] + [f'Brauprofil {n}: Gruppe {d["gruppe"]} statt {sorten[n]["gruppe"]}' for n, d in profile.items() if n in sorten and d['gruppe'] != sorten[n]['gruppe']]
# Schluessel in Stilen und Wirkungen: Sorten gehoeren Botanik, Zutaten dem Braumeister
for art in ('stil', 'wirkung'):
    for n, d in daten(art).items():
        for k in re.findall(r'"([a-z_]+:(?:sorte|zutat)/[a-z_]+)"', json.dumps(d)):
            ns, p = k.split(':')
            if not (ns == 'botanik' and p[:6] == 'sorte/' and p[6:] in sorten or ns == 'brewmaster' and p[:6] == 'zutat/' and p[6:] in zutaten):
                fehler.append(f'{art} {n}: {k} gibt es nicht')
print('\n'.join(fehler[:40]) or f'Alles vollstaendig: {len(de)} Texte, {len(benutzt)} Texturen, {len(profile)} Brauprofile, {len(zutaten)} Zutaten')
sys.exit(bool(fehler))
