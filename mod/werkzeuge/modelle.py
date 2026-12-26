"""Erzeugt Blockstates sowie Block- und Itemmodelle. Aufruf: python werkzeuge/modelle.py   (Vorschau: vorschau_bloecke.py)"""
import json
import os
import shutil

HIER = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(HIER, '..', 'src', 'main', 'resources', 'assets', 'brewmaster')
M = 'brewmaster:block/'
I = 'brewmaster:item/'
SEITEN = ('north', 'east', 'south', 'west', 'up', 'down')
STUFE = [0, 0, 1, 1, 2, 2, 3, 4]
zahl = 0


def schreibe(pfad, daten):
    global zahl
    p = os.path.join(ASSETS, pfad + '.json')
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(daten, f, ensure_ascii=False, indent=1)
    zahl += 1


def flaeche(tex, uv=None, tint=None, dreh=None):
    f = {'texture': '#' + tex}
    if uv:
        f['uv'] = uv
    if tint is not None:
        f['tintindex'] = tint
    if dreh:
        f['rotation'] = dreh
    return f


def kasten(von, bis, tex, **seiten):
    """Quader. tex gilt fuer alle Seiten, einzelne Seiten ueberschreiben (None = weglassen)."""
    f = {}
    for s in SEITEN:
        t = seiten.get(s, tex)
        if t is not None:
            f[s] = t if isinstance(t, dict) else flaeche(t)
    return {'from': list(von), 'to': list(bis), 'faces': f}


def im_bild(elemente):
    """Ragt ein Quader ueber den Block hinaus, braucht er eigene Bildausschnitte: Sonst zeigt das Spiel das naechste Bild im Atlas."""
    for e in elemente:
        for s, f in e['faces'].items():
            i, j = (2, 1) if s in ('east', 'west') else (0, 2) if s in ('up', 'down') else (0, 1)
            if 'uv' not in f and any(not 0 <= e[k][n] <= 16 for k in ('from', 'to') for n in (i, j)):
                f['uv'] = [0, 0, min(16, round(e['to'][i] - e['from'][i], 3)), min(16, round(e['to'][j] - e['from'][j], 3))]


def modell(name, texturen, elemente, eltern='minecraft:block/block', cutout=False):
    im_bild(elemente)
    d = {'parent': eltern, 'textures': {k: M + v if ':' not in v else v for k, v in texturen.items()}, 'elements': elemente}
    d['textures'].setdefault('particle', next(iter(d['textures'].values())))
    if cutout:
        d['render_type'] = 'minecraft:cutout'
    schreibe('models/block/' + name, d)


def drehbar(name, modelle):
    """Blockstate mit Richtung und an/aus."""
    v = {}
    for r, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
        for an in (False, True):
            m = {'model': M + modelle[an]}
            if y:
                m['y'] = y
            v[f'an={str(an).lower()},facing={r}'] = m
    schreibe('blockstates/' + name, {'variants': v})
    schreibe('models/item/' + name, {'parent': M + modelle[False]})


def kleines():
    # Fangglas: leer, mit Wuerze, mit Hefeschaum
    v = {}
    for s in range(4):
        el = []
        if s:
            h = 5.5
            el.append(kasten((5.5, 0.5, 5.5), (10.5, h, 10.5), 'wuerze'))
            if s > 1:
                el.append(kasten((5.5, h, 5.5), (10.5, h + (0.7 if s == 2 else 1.6), 10.5), 'schaum', down=None))
        el += [kasten((5, 0, 5), (11, 8, 11), flaeche('glas', [0, 0, 16, 16])), kasten((5.5, 8, 5.5), (10.5, 9, 10.5), 'tuch', down=None)]
        modell(f'fangglas_{s}', {'glas': 'minecraft:block/glass', 'wuerze': 'wuerze', 'schaum': 'hefeschaum', 'tuch': 'minecraft:block/white_wool'}, el, cutout=True)
        v[f'stand={s}'] = {'model': M + f'fangglas_{s}'}
    schreibe('blockstates/fangglas', {'variants': v})
    schreibe('models/item/fangglas', {'parent': M + 'fangglas_0', 'display': {'gui': {'rotation': [30, 225, 0], 'translation': [0, 3, 0], 'scale': [1.05, 1.05, 1.05]}}})

    # Bier: bis zu drei Kruege, jeder faerbt sein Bier selbst
    def krug(x, z, i):
        w = flaeche('krug', [0, 0, 6, 8])
        inn = flaeche('krug', [1, 0, 5, 2])
        rand = flaeche('krug', [0, 1, 6, 2])
        return [kasten((x, 0, z), (x + 6, 8, z + 1), w, down=None, up=rand, south=inn), kasten((x, 0, z + 5), (x + 6, 8, z + 6), w, down=None, up=rand, north=inn),
                kasten((x, 0, z + 1), (x + 1, 8, z + 5), None, west=flaeche('krug', [1, 0, 5, 8]), east=inn, up=rand), kasten((x + 5, 0, z + 1), (x + 6, 8, z + 5), None, east=flaeche('krug', [1, 0, 5, 8]), west=inn, up=rand),
                kasten((x + 1, 0, z + 1), (x + 5, 7.5, z + 5), None, up=flaeche('bier', [4, 4, 8, 8], i), down=flaeche('krug', [0, 9, 4, 13])),
                # Der Schaum bedeckt nur die vordere Haelfte, dahinter sieht man die Farbe des Biers
                kasten((x + 1, 7.5, z + 1), (x + 5, 9, z + 2.8), 'schaum', down=None), kasten((x + 1, 7.5, z + 2.8), (x + 2.2, 8.4, z + 3.8), 'schaum', down=None),
                # Schaum laeuft vorn ueber
                kasten((x + 1.5, 5.6, z - 0.15), (x + 3, 8.2, z), 'schaum', south=None),
                kasten((x + 6, 6, z + 2.4), (x + 8, 7, z + 3.6), 'krug', west=None), kasten((x + 6, 1.5, z + 2.4), (x + 8, 2.5, z + 3.6), 'krug', west=None), kasten((x + 7, 2.5, z + 2.4), (x + 8, 6, z + 3.6), 'krug', up=None, down=None)]

    plaetze = {1: [(5, 5)], 2: [(1.2, 3.5), (8, 6.5)], 3: [(1.2, 1.5), (8, 3), (3.6, 9)]}
    v = {}
    for n, p in plaetze.items():
        el = [e for i, (x, z) in enumerate(p) for e in krug(x, z, i)]
        modell(f'bier_{n}', {'krug': 'krug', 'bier': 'sud_f', 'schaum': 'schaum'}, el)
        for r, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            v[f'facing={r},kruege={n}'] = {'model': M + f'bier_{n}', **({'y': y} if y else {})}
    schreibe('blockstates/bier', {'variants': v})

    # Weinflaschen: Der Leib nimmt die Farbe des Weins an. Die Mitte passt in die Weinregale von Vinery
    def flasche(x, z, i):
        leib = lambda h, b=4: flaeche('leib', [0, 0, b, h], i)
        paar = {s: flaeche('etikett', [0, 0, 4, 6]) for s in ('north', 'south', 'east', 'west')}
        return [kasten((x - 2, 0, z - 2), (x + 2, 8.5, z + 2), leib(8.5), up=leib(4)),
                kasten((x - 2.05, 2, z - 2.05), (x + 2.05, 6.5, z + 2.05), None, **paar),
                kasten((x - 1.5, 8.5, z - 1.5), (x + 1.5, 9.8, z + 1.5), leib(1.3, 3), down=None), kasten((x - 0.8, 9.8, z - 0.8), (x + 0.8, 11.5, z + 0.8), leib(1.7, 2), down=None),
                kasten((x - 0.95, 11.5, z - 0.95), (x + 0.95, 13.4, z + 0.95), flaeche('kapsel', [0, 0, 2, 2])), kasten((x - 0.6, 13.4, z - 0.6), (x + 0.6, 14, z + 0.6), 'kork', down=None)]

    plaetze = {1: [(8, 8)], 2: [(4.6, 6.4), (11.2, 9.4)], 3: [(4.4, 4.6), (11.4, 6), (7, 11.6)]}
    v = {}
    for n, p in plaetze.items():
        modell(f'flasche_{n}', {'leib': 'flasche_f', 'etikett': 'etikett', 'kapsel': 'kapsel', 'kork': 'kork'}, [e for i, (x, z) in enumerate(p) for e in flasche(x, z, i)])
        for r, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            v[f'facing={r},kruege={n}'] = {'model': M + f'flasche_{n}', **({'y': y} if y else {})}
    schreibe('blockstates/flasche', {'variants': v})

    # Schnaps: kleine, kantige Flasche mit dickem Korken
    def flaeschchen(x, z, i):
        leib = lambda h, b=4: flaeche('leib', [0, 0, b, h], i)
        return [kasten((x - 2, 0, z - 1.6), (x + 2, 5.4, z + 1.6), leib(5.4), up=leib(3)),
                kasten((x - 1.5, 1.2, z - 1.65), (x + 1.5, 4.2, z + 1.65), None, north=flaeche('etikett', [0, 0, 4, 6]), south=flaeche('etikett', [0, 0, 4, 6])),
                kasten((x - 0.8, 5.4, z - 0.8), (x + 0.8, 7, z + 0.8), leib(1.6, 2), down=None), kasten((x - 1, 7, z - 1), (x + 1, 8.4, z + 1), 'kork')]

    plaetze = {1: [(8, 8)], 2: [(5.2, 7), (10.8, 9)], 3: [(5, 5.6), (11, 6.4), (7.6, 11)]}
    v = {}
    for n, p in plaetze.items():
        modell(f'schnaps_{n}', {'leib': 'flasche_f', 'etikett': 'etikett', 'kork': 'kork'}, [e for i, (x, z) in enumerate(p) for e in flaeschchen(x, z, i)])
        for r, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            v[f'facing={r},kruege={n}'] = {'model': M + f'schnaps_{n}', **({'y': y} if y else {})}
    schreibe('blockstates/schnaps', {'variants': v})


def gegenstaende():
    def lagen(name, *tex, **mehr):
        schreibe('models/item/' + name, {'parent': 'minecraft:item/generated', 'textures': {f'layer{i}': I + t for i, t in enumerate(tex)}, **mehr})

    lagen('gruenmalz', 'gruenmalz', 'gruenmalz_triebe')
    for n in ('malz', 'roestgut', 'kuehlaufsatz', 'heizaufsatz', 'braubuch', 'rezeptkarte_voll'):
        lagen(n, n)
    lagen('rezeptkarte', 'rezeptkarte', overrides=[{'predicate': {'brewmaster:voll': 1}, 'model': I + 'rezeptkarte_voll'}])
    for n in ('hefe', 'sudkanne'):
        lagen(n, n, n + '_f')
    lagen('bier', 'bier', 'bier_f', 'bier_schaum')
    lagen('flasche', 'flasche', 'flasche_f', overrides=[{'predicate': {'brewmaster:perlt': 1}, 'model': I + 'sekt'}])
    lagen('sekt', 'sekt', 'flasche_f')
    lagen('schnaps', 'schnaps', 'schnaps_f')
    lagen('schnapsflasche', 'schnapsflasche')


def main():
    for d in ('blockstates', 'models'):
        shutil.rmtree(os.path.join(ASSETS, d), ignore_errors=True)
    kleines()
    gegenstaende()
    import anlage
    import kleingeraete
    kleingeraete.alles()
    anlage.alles()
    print(zahl, 'Modelle und Blockstates')


if __name__ == '__main__':
    # anlage.py benutzt dieses Modul: nicht zweimal laden
    import sys
    sys.modules['modelle'] = sys.modules['__main__']
    main()
