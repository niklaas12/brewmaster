"""Modelle der Brauanlage: Grossgeraete (48 x 48 x 48, in 27 Bloecke geschnitten), Rohre, Pumpe und Antrieb. Wird von modelle.py aufgerufen.
Was sich im Spiel bewegt, liegt als eigenes Modell unter models/block/teil und wird von client/AnlageBilder.java gezeichnet."""
import json
import math
import os

from modelle import M, HIER, SEITEN, flaeche, kasten, modell, schreibe

GROESSE = 48
ACHSE = {'west': (0, 0), 'east': (0, 1), 'down': (1, 0), 'up': (1, 1), 'north': (2, 0), 'south': (2, 1)}
STUFEN = ((1, .43), (.87, .65), (.65, .87), (.43, 1))


# ------------------------------------------------------------------------------------------------ Koerper aus geraden Quadern
# Wie bei Minecraft selbst ist nichts abgeschraegt. Grosse Behaelter haben an den Ecken eine Stufe, kleine Teile sind eckig
def kerbe(r):
    return 4 if r >= 12 else 0


def breite(r, b, c):
    """Halbe Breite in Hoehe b, 0 ausserhalb."""
    return 0 if abs(b) >= r else r - c if abs(b) > r - c else r


def ring(r, i, c):
    """Streifen (a0, b0, a1, b1) um den Nullpunkt. i ist die lichte Weite, 0 = voll."""
    grenzen = sorted({s * g for q in (r, i) if q for g in (q, q - c) for s in (1, -1)})
    aus = []
    for u, o in zip(grenzen, grenzen[1:]):
        m = (u + o) / 2
        a, n = breite(r, m, c), breite(i, m, c) if i else 0
        aus += [(x0, u, x1, o) for x0, x1 in ([(-a, -n), (n, a)] if n else [(-a, a)])]
    return aus


def scheibe(r):
    return ring(r, 0, kerbe(r))


def stehend(teile, y0, y1, tex, mitte=24, **seiten):
    return [kasten((mitte + a, y0, mitte + b), (mitte + c, y1, mitte + d), tex, **seiten) for a, b, c, d in teile]


def rund(r, a0, a1, tex, i=0, m=(24, 24), achse='y', unten=None, oben=None, c=None):
    """Behaelter von a0 bis a1 um die Achse, m ist die Mitte in den beiden anderen Richtungen (x und z oder x und y).
    i > 0: hohl mit dieser lichten Weite. unten und oben sind die Texturen der Enden, sonst wie tex. c ist die Eckstufe."""
    seite = laengs if achse == 'z' else flaeche
    enden = dict(zip(('down', 'up') if achse == 'y' else ('north', 'south'), (unten or tex, oben or tex)))
    aus = []
    for u0, v0, u1, v1 in ring(r, i, kerbe(r) if c is None else c):
        von, bis = ((m[0] + u0, a0, m[1] + v0), (m[0] + u1, a1, m[1] + v1)) if achse == 'y' else ((m[0] + u0, m[1] + v0, a0), (m[0] + u1, m[1] + v1, a1))
        aus.append(kasten(von, bis, None, **{s: flaeche(enden[s]) if s in enden else seite(tex) for s in SEITEN}))
    return aus


def liegend(teile, z0, z1, tex, y, **seiten):
    return [kasten((24 + a, y + b, z0), (24 + c, y + d, z1), tex, **seiten) for a, b, c, d in teile]


# ------------------------------------------------------------------------------------------------ Schneiden
# Dicht genug, dass schmale Reifen nicht eine ganze Wand verdecken
PROBEN = [.02 + .06 * n for n in range(17)]


def verdeckt(k, seite, alle):
    """Liegt eine Flaeche ganz an anderen Quadern an, sieht man sie nie."""
    a, ende = ACHSE[seite]
    p = [0, 0, 0]
    p[a] = k['to' if ende else 'from'][a] + (.1 if ende else -.1)
    b, c = [i for i in range(3) if i != a]
    for i in PROBEN:
        for j in PROBEN:
            p[b] = k['from'][b] + (k['to'][b] - k['from'][b]) * i
            p[c] = k['from'][c] + (k['to'][c] - k['from'][c]) * j
            if not any(o is not k and all(o['from'][n] < p[n] < o['to'][n] for n in range(3)) for o in alle):
                return False
    return True


def uv(seite, a, b, f):
    x, y, z = a
    X, Y, Z = b
    if f.get('laengs'):
        # Bretter laufen von vorn nach hinten
        return {'uv': [16 - Y, z, 16 - y, Z], 'rotation': 90} if seite in ('east', 'west') else {'uv': [x, z, X, Z]}
    return {}


def schneide(elemente, textur):
    """27 Elementlisten, je Block eine, dazu die Umrisse."""
    teile, umrisse = [], []
    schraeg = [e for e in elemente if 'rotation' in e]
    elemente = [e for e in elemente if 'rotation' not in e]
    sichtbar = [{s for s in e['faces'] if not verdeckt(e, s, elemente)} for e in elemente]
    for t in range(27):
        ecke = [t % 3 * 16, t // 9 * 16, t // 3 % 3 * 16]
        liste, um = [], None
        for e, da in zip(elemente, sichtbar):
            von = [max(e['from'][i], ecke[i]) for i in range(3)]
            bis = [min(e['to'][i], ecke[i] + 16) for i in range(3)]
            if any(bis[i] - von[i] < .01 for i in range(3)):
                continue
            a, b = [von[i] - ecke[i] for i in range(3)], [bis[i] - ecke[i] for i in range(3)]
            um = [min(x, y) for x, y in zip(um[:3], a)] + [max(x, y) for x, y in zip(um[3:], b)] if um else a + b
            f = {}
            for s in da:
                n, ende = ACHSE[s]
                if abs((bis if ende else von)[n] - e['to' if ende else 'from'][n]) > .01:
                    continue
                g = {k: v for k, v in e['faces'][s].items() if k not in ('laengs', 'ganz')}
                if e['faces'][s].get('ganz'):
                    # Ein grosses Bild ueber die ganze Vorderseite
                    x0, x1 = (48 - bis[0], 48 - von[0]) if s == 'north' else (von[0], bis[0])
                    g['uv'] = [round(v / 3, 4) for v in (x0, 48 - bis[1], x1, 48 - von[1])]
                else:
                    g |= uv(s, a, b, e['faces'][s])
                f[s] = g
            if f:
                liste.append({'from': a, 'to': b, 'faces': f})
        # Gedrehte Stuecke lassen sich nicht schneiden: Sie gehoeren ganz zu dem Block, in dem ihre Mitte liegt
        for e in schraeg:
            c = e['rotation']['origin']
            if any(not ecke[i] <= c[i] < ecke[i] + 16 for i in range(3)):
                continue
            liste.append({k: [round(e[k][i] - ecke[i], 3) for i in range(3)] for k in ('from', 'to')}
                         | {'faces': e['faces'], 'rotation': e['rotation'] | {'origin': [round(c[i] - ecke[i], 3) for i in range(3)]}})
            h = [(e['to'][i] - e['from'][i]) / 2 for i in range(3)]
            n = 'xyz'.index(e['rotation']['axis'])
            h = [h[i] if i == n else (sum(h) - h[n]) * .7071 for i in range(3)]
            a, b = [max(0, c[i] - h[i] - ecke[i]) for i in range(3)], [min(16, c[i] + h[i] - ecke[i]) for i in range(3)]
            um = [min(x, y) for x, y in zip(um[:3], a)] + [max(x, y) for x, y in zip(um[3:], b)] if um else a + b
        teile.append(liste)
        umrisse.append(um or [0, 0, 0, 16, 16, 16])
    return teile, umrisse


def laengs(tex):
    return flaeche(tex) | {'laengs': True}


def stutzen(tiefe):
    """Rohransatz unten in der Mitte jeder Seite. tiefe je Seite: so weit reicht er nach innen."""
    el = []
    for s, t in tiefe.items():
        for h, a, b in ((3, 0, t), (4.5, 1, 2.5)):
            u, o = 8 - h, 8 + h
            m, n = 24 - h, 24 + h
            el.append({'north': kasten((m, u, a), (n, o, b), 'stutzen'), 'south': kasten((m, u, 48 - b), (n, o, 48 - a), 'stutzen'),
                       'west': kasten((a, u, m), (b, o, n), 'stutzen'), 'east': kasten((48 - b, u, m), (48 - a, o, n), 'stutzen')}[s])
    return el


ALLE = ('north', 'east', 'south', 'west')


def uhr(x, y, z, r=4):
    """Anzeige mit Messingring an der Vorderseite, Mitte bei x und y, Rueckseite bei z."""
    return [kasten((x - r - 1, y - r - 1, z - 1.5), (x + r + 1, y + r + 1, z), 'messing'),
            kasten((x - r, y - r, z - 1.9), (x + r, y + r, z - 1.5), None, north=flaeche('blatt', [0, 0, 8, 8]))]


def maischbottich():
    el = rund(23, 0, 34, 'wand', 20, oben='rand') + stehend(scheibe(20), 0, 3, None, up=flaeche('rand'), down=flaeche('rand'))
    for y in (1, 13, 27):
        el += rund(23.6, y, y + 2.5, 'kupfer', 22)
    el += stutzen({s: 3 for s in ALLE})
    # Balken mit eisernen Schuhen, in der Mitte die Haube des Ruehrwerks
    for x in (1, 43):
        el.append(kasten((x, 28, 21), (x + 4, 42, 27), 'rand'))
        el.append(kasten((x - .4, 28.5, 20.5), (x + 4.4, 33, 27.5), 'eisen'))
    el += [kasten((.5, 42, 20.5), (47.5, 45.5, 27.5), 'rand')]
    el += [kasten((x, 41.6, 20.1), (x + 2, 45.9, 27.9), 'eisen') for x in (2, 13, 33, 44)]
    el += rund(6, 40.5, 46.6, 'kupfer') + rund(4, 46.6, 48, 'messing')
    # Oberes Stueck der Ruehrwelle: Bewegte Modelle duerfen nur bis 32 reichen
    el.append(kasten((23, 32, 23), (25, 40.5, 25), 'eisen'))
    return el, {'wand': 'gross_dauben', 'rand': 'minecraft:block/spruce_planks', 'kupfer': 'minecraft:block/copper_block', 'stutzen': 'minecraft:block/copper_block', 'eisen': 'minecraft:block/anvil', 'messing': 'messing'}


def sudkessel():
    # Gemauerter Sockel, darauf der Kessel
    el = rund(23.5, 0, 4, 'ziegel', 13) + rund(22, 4, 28, 'kupfer', 19, oben='rand') + stehend(scheibe(19), 4, 6, None, up=flaeche('rand'), down=flaeche('rand'))
    el += rund(22.8, 4, 6, 'rand', 21) + rund(22.8, 14.5, 16.5, 'rand', 21) + rund(23.2, 26, 29, 'messing', 20)
    for x in (4, 41):
        for z in (14, 31):
            el.append(kasten((x, 28, z), (x + 3, 35, z + 3), 'eisen'))
    # Gewoelbte Haube mit Dunstabzug und Messingkranz
    el += rund(23, 34, 36.5, 'rand', 18, oben='kupfer') + rund(21, 36, 38.5, 'kupfer') + rund(17.5, 38.5, 40.5, 'kupfer') + rund(13, 40.5, 42.5, 'kupfer') + rund(9, 42.5, 44, 'rand')
    el += rund(5.5, 44, 48, 'messing', 3.5)
    el += uhr(24, 21, 2.2, 3)
    el += stutzen({s: 5 for s in ALLE})
    return el, {'kupfer': 'minecraft:block/cut_copper', 'rand': 'minecraft:block/copper_block', 'ziegel': 'minecraft:block/bricks', 'eisen': 'minecraft:block/anvil', 'stutzen': 'minecraft:block/copper_block', 'messing': 'messing', 'blatt': 'thermometer'}


def gaerbottich():
    el = rund(21.5, 0, 38, 'wand', unten='rand', oben='rand')
    for y in (1, 13, 24, 34.5):
        el += rund(22.3, y, y + 2.5, 'kupfer', 20)
    el += rund(19.5, 38, 40, 'blech') + rund(15, 40, 42, 'blech') + rund(10, 42, 43.5, 'blech') + rund(4.5, 43.5, 46, 'messing', 2.5)
    # Schauglas vorn: Rahmen, dahinter dunkel. Den Stand zeichnet das Spiel
    el += [kasten((20, 15, .5), (22, 37, 3), 'messing'), kasten((26, 15, .5), (28, 37, 3), 'messing'), kasten((22, 15, .5), (26, 17, 3), 'messing'), kasten((22, 35, .5), (26, 37, 3), 'messing'),
           kasten((22, 17, 2.2), (26, 35, 2.4), 'dunkel')]
    el += stutzen({s: 5 for s in ALLE})
    return el, {'wand': 'gross_dauben', 'rand': 'minecraft:block/spruce_planks', 'kupfer': 'minecraft:block/copper_block', 'blech': 'minecraft:block/cut_copper', 'dunkel': 'dunkel', 'stutzen': 'minecraft:block/copper_block', 'messing': 'messing'}


def reifefass():
    # Bauchiges Fass: in der Mitte dicker als an den Enden. Die Boeden sitzen ein Stueck zurueck
    y, m = 26, (24, 26)
    boden = flaeche('boden') | {'ganz': True}
    el = [kasten(k['from'], k['to'], None, north=boden, south=boden) for k in liegend(scheibe(17.8), 4, 44, 'wand', y)]
    for a, b, r in ((2, 9, 19), (9, 39, 20.5), (39, 46, 19)):
        el += rund(r, a, b, 'wand', r - 2.3, m, 'z', unten='holz', oben='holz')
    for z, r in ((2.8, 19), (10, 20.5), (16.5, 20.5), (29, 20.5), (35.5, 20.5), (42.7, 19)):
        el += rund(r + .7, z, z + 2.5, 'eisen', r - 1, m, 'z')
    # Lager
    for z in (7, 36):
        el += [kasten((5, 0, z), (43, 5.5, z + 5), 'holz'), kasten((5, 5.5, z), (11, 14, z + 5), 'holz'), kasten((37, 5.5, z), (43, 14, z + 5), 'holz')]
        el += [kasten((x, 1, z - .4), (x + 2, 4.5, z + 5.4), 'eisen') for x in (7, 39)]
    # Hahn und Schauglas an der Vorderseite
    el += [kasten((22.5, 15, 0), (25.5, 18, 4.5), 'messing'), kasten((23, 13, 0), (25, 15, 2), 'messing'), kasten((23, 18, .5), (25, 21, 1.5), 'holz')]
    el += [kasten((33, 14, 1), (36, 16, 4.5), 'messing'), kasten((33, 36, 1), (36, 38, 4.5), 'messing'), kasten((33.2, 16, 2.6), (35.8, 36, 4.5), 'dunkel')]
    el += stutzen({'north': 5, 'south': 5, 'east': 20, 'west': 20})
    return el, {'wand': 'gross_dauben', 'boden': 'gross_boden', 'eisen': 'minecraft:block/anvil', 'holz': 'minecraft:block/spruce_planks', 'messing': 'messing', 'dunkel': 'dunkel', 'stutzen': 'minecraft:block/copper_block'}


def kelter():
    # Wanne, darin der Korb. Deckel und Most zeichnet das Spiel
    el = stehend(scheibe(21), 0, 3, 'rand') + rund(23, 0, 10, 'wand', 21, oben='rand')
    for y in (1, 6.5):
        el += rund(23.6, y, y + 2, 'kupfer', 22)
    el += rund(17, 3, 29, 'korb', 15, oben='rand') + stehend(scheibe(15), 3, 13, 'trester')
    for y in (5, 15, 25):
        el += rund(17.7, y, y + 2, 'eisen', 16)
    for x in (1, 42):
        el += [kasten((x, 3, 21), (x + 5, 40, 27), 'rand'), kasten((x - .4, 9.5, 20.6), (x + 5.4, 12, 27.4), 'eisen'), kasten((x - .4, 36, 20.6), (x + 5.4, 38.5, 27.4), 'eisen')]
    el += [kasten((0, 40, 20), (48, 45.5, 28), 'rand'), kasten((22.5, 13, 22.5), (25.5, 38.5, 25.5), 'eisen')] + rund(6, 38.5, 46.5, 'kupfer') + rund(4, 46.5, 48, 'messing')
    el += stutzen({s: 3 for s in ALLE})
    return el, {'wand': 'gross_dauben', 'rand': 'minecraft:block/spruce_planks', 'korb': 'korb', 'trester': 'trester', 'kupfer': 'minecraft:block/copper_block', 'eisen': 'minecraft:block/anvil', 'stutzen': 'minecraft:block/copper_block', 'messing': 'messing'}


def brennblase():
    """Links die Blase auf dem Ofen, rechts das Kuehlfass, oben verbindet sie das Geistrohr."""
    blase, fass = (17, 24), (39, 24)
    el = rund(16, 0, 7, 'ziegel', m=blase) + rund(15, 7, 29, 'kupfer', m=blase, oben='rand') + rund(15.8, 7, 9, 'rand', 14, blase) + rund(15.8, 26.5, 29, 'messing', 14, blase)
    el += rund(12.5, 29, 32, 'kupfer', m=blase) + rund(9, 32, 35.5, 'kupfer', m=blase) + rund(5.5, 35.5, 39, 'kupfer', m=blase) + rund(3.5, 39, 46, 'rand', m=blase) + rund(4.3, 38.5, 40, 'messing', m=blase)
    el += [kasten((19, 42, 22), (41, 46, 26), 'rand'), kasten((37, 33, 22), (41, 42, 26), 'rand'), kasten((28, 41.6, 21.6), (30, 46.4, 26.4), 'messing')]
    el += rund(8, 0, 33, 'wand', m=fass, unten='holz', oben='holz')
    for y in (4, 27):
        el += rund(8.7, y, y + 2.5, 'eisen', 7, fass)
    # Schauglas an der Blase, den Stand zeichnet das Spiel. Am Kuehlfass sitzt das Thermometer
    el += [kasten((13, 11, 7.4), (15, 27, 10), 'messing'), kasten((19, 11, 7.4), (21, 27, 10), 'messing'), kasten((15, 11, 7.4), (19, 13, 10), 'messing'), kasten((15, 25, 7.4), (19, 27, 10), 'messing'),
           kasten((15, 13, 8.6), (19, 25, 9), 'dunkel')]
    el += [kasten((34, 13, 14.6), (44, 23, 16.5), 'messing'), kasten((35, 14, 14.2), (43, 22, 14.6), None, north=flaeche('blatt', [0, 0, 8, 8]))]
    el += stutzen({'north': 9.5, 'south': 9.5, 'west': 4, 'east': 3})
    return el, {'kupfer': 'minecraft:block/cut_copper', 'rand': 'minecraft:block/copper_block', 'ziegel': 'minecraft:block/bricks', 'wand': 'gross_dauben', 'holz': 'minecraft:block/spruce_planks', 'eisen': 'minecraft:block/anvil', 'dunkel': 'dunkel', 'blatt': 'zifferblatt',
                'stutzen': 'minecraft:block/copper_block', 'messing': 'messing'}


GROSS = {'maischbottich': maischbottich, 'sudkessel': sudkessel, 'gaerbottich': gaerbottich, 'reifefass': reifefass, 'kelter': kelter, 'brennblase': brennblase}


def grossgeraete():
    formen = {}
    for name, bau in GROSS.items():
        el, tex = bau()
        teile, formen[name] = schneide(el, tex)
        # In den offenen Bottich und auf den Kessel tritt niemand hinein
        v = {}
        for t, liste in enumerate(teile):
            benutzt = {f['texture'][1:] for e in liste for f in e['faces'].values()}
            modell(f'gross/{name}_{t}', {'particle': next(iter(tex.values()))} | {k: x for k, x in tex.items() if k in benutzt}, liste)
            for r, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
                v[f'facing={r},teil={t}'] = {'model': f'{M}gross/{name}_{t}', **({'y': y} if y else {})}
        schreibe('blockstates/gross_' + name, {'variants': v})
    with open(os.path.join(HIER, '..', 'src', 'main', 'resources', 'brewmaster_formen.json'), 'w', encoding='utf-8', newline='\n') as f:
        json.dump(formen, f)


# ------------------------------------------------------------------------------------------------ Bewegte Teile
def verschoben(el):
    """Von 0..48 auf -16..32 um den unteren mittleren Block."""
    for e in el:
        e['from'] = [e['from'][0] - 16, e['from'][1], e['from'][2] - 16]
        e['to'] = [e['to'][0] - 16, e['to'][1], e['to'][2] - 16]
    return el


def teil(name, texturen, el):
    modell('teil/' + name, texturen, el)


def flaechenuv(el):
    """Feste uv innerhalb von 0..16, auch fuer Quader ausserhalb des Blocks."""
    for e in el:
        a, b = e['from'], e['to']
        for s, f in e['faces'].items():
            if 'uv' not in f:
                n = ACHSE[s][0]
                i, j = {0: (2, 1), 1: (0, 2), 2: (0, 1)}[n]
                f['uv'] = [0, 0, min(16, b[i] - a[i]), min(16, b[j] - a[j])]
    return el


def spiegel(r):
    """Fluessigkeitsspiegel, an den Blockgrenzen geteilt, damit das Bild sich wiederholt."""
    aus = []
    for a, b, c, d in scheibe(r):
        for i in range(3):
            for j in range(3):
                x0, x1 = max(24 + a, i * 16), min(24 + c, i * 16 + 16)
                z0, z1 = max(24 + b, j * 16), min(24 + d, j * 16 + 16)
                if x1 > x0 and z1 > z0:
                    aus.append({'from': [x0, 0, z0], 'to': [x1, 0, z1], 'faces': {'up': flaeche('sud', [x0 - i * 16, z0 - j * 16, x1 - i * 16, z1 - j * 16], 0)}})
    return verschoben(aus)


def gedreht(e, achse, w, mitte=(8, 8, 8)):
    return e | {'rotation': {'origin': list(mitte), 'axis': achse, 'angle': w}}


def gewendet(e, seite):
    """Legt ein nach Norden gebautes Teil auf eine andere Seite des Blocks."""
    if seite == 'north':
        return e
    ab = {'south': lambda p: (16 - p[0], p[1], 16 - p[2]), 'east': lambda p: (16 - p[2], p[1], p[0]), 'west': lambda p: (p[2], p[1], 16 - p[0]),
          'up': lambda p: (p[0], 16 - p[2], p[1]), 'down': lambda p: (p[0], p[2], 16 - p[1])}[seite]
    a, b = ab(e['from']), ab(e['to'])
    null = ab((0, 0, 0))

    def richtung(s):
        n, ende = ACHSE[s]
        v = ab([(1 if ende else -1) if i == n else 0 for i in range(3)])
        d = [v[i] - null[i] for i in range(3)]
        return next(t for t, (m, o) in ACHSE.items() if d[m] == (1 if o else -1))
    neu = {'from': [min(x, y) for x, y in zip(a, b)], 'to': [max(x, y) for x, y in zip(a, b)], 'faces': {richtung(s): f for s, f in e['faces'].items()}}
    if 'rotation' in e:
        plus = richtung({'x': 'east', 'y': 'up', 'z': 'south'}[e['rotation']['axis']])
        n, ende = ACHSE[plus]
        neu['rotation'] = {'origin': list(ab(e['rotation']['origin'])), 'axis': 'xyz'[n], 'angle': e['rotation']['angle'] * (1 if ende else -1)}
    return neu


def lagerbock():
    return [e for n in ('lager', 'wellenstumpf') for e in json.load(open(os.path.join(HIER, '..', 'src', 'main', 'resources', 'assets', 'brewmaster', 'models', 'block', 'teil', n + '.json'), encoding='utf-8'))['elements']]


def bewegtes():
    teil('spiegel_maischbottich', {'sud': 'sud_f'}, spiegel(20.5))
    teil('spiegel_sudkessel', {'sud': 'sud_f'}, spiegel(19.5))
    # Saeule im Schauglas: ein Block hoch, das Spiel staucht sie auf den Stand
    teil('saeule', {'sud': 'sud_f'}, [kasten((6, 0, 0), (10, 16, .4), None, north=flaeche('sud', [6, 0, 10, 16], 0), up=flaeche('sud', [6, 0, 10, 1], 0))])
    # Ruehrwerke drehen um die Mitte des unteren Blocks
    for name, unten, oben, arm in (('maischbottich', 5, 32, 17), ('sudkessel', 8, 32, 16)):
        el = [kasten((7, unten, 7), (9, oben, 9), 'eisen')]
        for h in (unten, unten + 9):
            el += [kasten((8 - arm, h, 7.4), (8 + arm, h + 2, 8.6), 'holz')]
            el += [kasten((x, h - 1, 6.6), (x + 1.6, h + 5, 9.4), 'holz') for x in (8 - arm, 2 - arm / 2, 12.4 + arm / 2 - 8, 6.4 + arm)] if name == 'maischbottich' else []
        el.append(kasten((7.4, unten + (4 if name == 'sudkessel' else 13), 8 - arm), (8.6, unten + (6 if name == 'sudkessel' else 15), 8 + arm), 'holz'))
        # Ein Arm laeuft knapp ueber dem hoechsten Stand, damit man die Bewegung auch bei vollem Geraet sieht
        oben_y = 30.1 if name == 'maischbottich' else 28.5
        el.append(kasten((8 - arm, oben_y, 7), (8 + arm, oben_y + 1.9, 9), 'holz'))
        el += [kasten((x, oben_y - 5, 6.8), (x + 1.6, oben_y + 1.9, 9.2), 'eisen') for x in (8 - arm, 8 - arm * .6, 6.4 + arm * .6, 6.4 + arm)]
        teil('ruehrwerk_' + name, {'eisen': 'minecraft:block/anvil', 'holz': 'minecraft:block/spruce_planks' if name == 'maischbottich' else 'minecraft:block/copper_block'}, flaechenuv(el))
    # Pressdeckel der Kelter: sinkt beim Keltern in den Korb
    teil('spiegel_kelter', {'sud': 'sud_f'}, spiegel(21))
    deckel = verschoben(stehend(scheibe(14.5), 26, 28, 'holz') + [kasten((13, 28, 22), (35, 30.5, 26), 'holz'), kasten((22, 28, 13), (26, 30.4, 35), 'holz'), kasten((20.5, 28, 20.5), (27.5, 31.8, 27.5), 'kupfer')])
    teil('presse', {'holz': 'minecraft:block/spruce_planks', 'kupfer': 'minecraft:block/copper_block'}, flaechenuv(deckel))
    # Zeiger am Thermometer der Brennblase, dreht um die Mitte
    teil('zeiger', {'lack': 'minecraft:block/red_terracotta'}, flaechenuv([kasten((7.6, 7.2, 0), (8.4, 11.2, .3), 'lack')]))
    # Glocke auf dem Gaerspund, huepft beim Gaeren
    teil('glocke', {'kupfer': 'minecraft:block/copper_block'}, flaechenuv([kasten((4.5, 0, 4.5), (11.5, 3, 11.5), 'kupfer'), kasten((7, 3, 7), (9, 4, 9), 'kupfer')]))
    # Welle laengs x
    welle = lambda a, b: [kasten((a, 6, 6), (b, 10, 10), flaeche('welle', [a % 16, 6, a % 16 + b - a, 10]))]
    teil('welle', {'welle': 'welle'}, welle(0, 16))
    # Wasserrad um x
    el = welle(0, 16) + [kasten((2.5, 4.5, 4.5), (13.5, 11.5, 11.5), 'eisen')]
    for w in (0, 45):
        for x in (3.5, 10.5):
            el += [gedreht(kasten((x, -13, 7), (x + 2, 29, 9), 'holz'), 'x', w), gedreht(kasten((x, 7, -13), (x + 2, 9, 29), 'holz'), 'x', w)]
            for a, b in (((x - .2, 25, -.7), (x + 2.2, 27.5, 16.7)), ((x - .2, -11.5, -.7), (x + 2.2, -9, 16.7)), ((x - .2, -.7, 25), (x + 2.2, 16.7, 27.5)), ((x - .2, -.7, -11.5), (x + 2.2, 16.7, -9))):
                el.append(gedreht(kasten(a, b, 'rand'), 'x', w))
        for a, b in (((2, 22, 7.4), (14, 31, 8.6)), ((2, -15, 7.4), (14, -6, 8.6)), ((2, 7.4, 22), (14, 8.6, 31)), ((2, 7.4, -15), (14, 8.6, -6))):
            el.append(gedreht(kasten(a, b, 'schaufel'), 'x', w))
    teil('rad', {'welle': 'welle', 'holz': 'minecraft:block/spruce_planks', 'rand': 'minecraft:block/barrel_side', 'schaufel': 'gross_dauben', 'eisen': 'minecraft:block/anvil'}, flaechenuv(el))
    # Schwungrad des Stirlingmotors um z, hinten, mit Welle nach vorn
    el = [gedreht(kasten((6.5, 6.5, 0), (9.5, 9.5, 15), flaeche('welle', [0, 6, 15, 9]), north=flaeche('welle', [6, 6, 9, 9]), south=flaeche('welle', [6, 6, 9, 9])), 'z', w) for w in (0, 45)]
    for w in (0, 45):
        el += [gedreht(kasten((7.4, 2, 13.2), (8.6, 14, 14.4), 'eisen'), 'z', w), gedreht(kasten((2, 7.4, 13.2), (14, 8.6, 14.4), 'eisen'), 'z', w)]
        for a, b in (((5, 13, 12.8), (11, 15, 14.8)), ((5, 1, 12.8), (11, 3, 14.8)), ((1, 5, 12.8), (3, 11, 14.8)), ((13, 5, 12.8), (15, 11, 14.8))):
            el.append(gedreht(kasten(a, b, 'rot'), 'z', w))
    teil('schwungrad', {'welle': 'welle', 'eisen': 'minecraft:block/anvil', 'rot': 'minecraft:block/red_terracotta'}, flaechenuv(el))
    teil('kolben', {'eisen': 'minecraft:block/anvil', 'rand': 'minecraft:block/copper_block'}, flaechenuv([kasten((7.3, 0, 7.3), (8.7, 5, 8.7), 'eisen'), kasten((6.5, 5, 6.5), (9.5, 6, 9.5), 'rand')]))
    teil('zahnrad', {'metall': 'messing', 'eisen': 'minecraft:block/anvil'}, zahnrad())
    teil('wellenstumpf', {'welle': 'welle'}, [gedreht(kasten((6, 6, 0), (10, 10, 3), flaeche('welle', [0, 6, 3, 10]), **{s: flaeche('welle', [6, 0, 10, 3]) for s in ('up', 'down')}), 'z', 0)])
    # Lagerbock: haelt die Welle, wo sie in das Getriebe geht. An der Pumpe nur die Platte
    platte = achteck(3.7, .2, 1.8, 'eisen', 2.2)
    teil('lager', {'eisen': 'minecraft:block/anvil', 'holz': 'minecraft:block/spruce_planks'}, flaechenuv([kasten((2.8, 6.8, .6), (13.2, 9.2, 1.6), 'holz')] + platte))
    teil('lagerplatte', {'eisen': 'minecraft:block/anvil'}, flaechenuv(platte))
    teil('laufrad', {'metall': 'messing', 'eisen': 'minecraft:block/anvil'}, laufrad())


def achteck(r, z0, z1, tex, i=0):
    """Kleine Scheibe um z in der Blockmitte."""
    el = rund(r, z0, z1, tex, i, (8, 8), 'z', c=2 if r > 5 else 1 if r > 2.5 else 0)
    for e in el:
        for f in e['faces'].values():
            f.pop('laengs', None)
    return el


def zahnrad():
    """Kegelrad um z an der Nordseite: Scheibe mit acht Zaehnen, dahinter eine kleinere Stufe und die Achse zur Mitte."""
    el = achteck(3.8, 2.7, 4.1, 'metall') + achteck(2.6, 4.1, 5.3, 'eisen') + achteck(1.8, 2.3, 2.7, 'eisen') + [kasten((7, 7, 5), (9, 9, 8), 'eisen')]
    for w in (0, 45):
        for a, b in (((7.2, 11.3, 2.9), (8.8, 13.3, 4.3)), ((7.2, 2.7, 2.9), (8.8, 4.7, 4.3)), ((11.3, 7.2, 2.9), (13.3, 8.8, 4.3)), ((2.7, 7.2, 2.9), (4.7, 8.8, 4.3))):
            el.append(gedreht(kasten(a, b, 'metall'), 'z', w))
    return flaechenuv(el)


def laufrad():
    """Vier schraeg gestellte Schaufeln auf einer Achse laengs z."""
    el = achteck(1.7, 4.6, 11.4, 'eisen') + achteck(2.4, 5.2, 6.4, 'metall')
    for a, b, achse, w, o in (((7.4, 9, 5.6), (8.6, 13.9, 10.8), 'y', 22.5, (8, 11, 8)), ((7.4, 2.1, 5.6), (8.6, 7, 10.8), 'y', -22.5, (8, 5, 8)),
                              ((9, 7.4, 5.6), (13.9, 8.6, 10.8), 'x', -22.5, (11, 8, 8)), ((2.1, 7.4, 5.6), (7, 8.6, 10.8), 'x', 22.5, (5, 8, 8))):
        el.append(gedreht(kasten(a, b, 'metall'), achse, w, o))
    return flaechenuv(el)


# ------------------------------------------------------------------------------------------------ Rohre, Pumpe, Antrieb
FLUSS = ('leer', 'sud', 'wasser')
DREH = {'north': {}, 'east': {'y': 90}, 'south': {'y': 180}, 'west': {'y': 270}, 'up': {'x': 270}, 'down': {'x': 90}}
KLEIN = {'gui': {'rotation': [30, 225, 0], 'scale': [.625, .625, .625]}}


def technik():
    modell('kesselblech', {'alle': 'kesselblech'}, [kasten((0, 0, 0), (16, 16, 16), 'alle')])
    schreibe('blockstates/kesselblech', {'variants': {'': {'model': M + 'kesselblech'}}})
    schreibe('models/item/kesselblech', {'parent': M + 'kesselblech'})
    # Rohr: Knoten und je Richtung ein Arm
    modell('rohr_knoten', {'knoten': 'rohr_knoten'}, [kasten((4.5, 4.5, 4.5), (11.5, 11.5, 11.5), 'knoten')])
    mehr = [{'apply': {'model': M + 'rohr_knoten'}}]
    for f in FLUSS:
        modell('rohr_arm_' + f, {'rohr': 'rohr_' + f}, [kasten((5, 5, 0), (11, 11, 5), 'rohr', south=None, north=flaeche('rohr', [5, 5, 11, 11])), kasten((4.6, 4.6, 0), (11.4, 11.4, 1), flaeche('rand', [4, 4, 11, 5]))])
        mehr += [{'when': {r: 'true', 'fluss': f}, 'apply': {'model': M + 'rohr_arm_' + f, **d}} for r, d in DREH.items()]
    for f in FLUSS:
        d = json.load(open(os.path.join(HIER, '..', 'src', 'main', 'resources', 'assets', 'brewmaster', 'models', 'block', f'rohr_arm_{f}.json'), encoding='utf-8'))
        d['textures']['rand'] = 'minecraft:block/copper_block'
        schreibe('models/block/rohr_arm_' + f, d)
    schreibe('blockstates/rohr', {'multipart': mehr})
    modell('rohr_stueck', {'rohr': 'rohr_leer', 'rand': 'minecraft:block/copper_block', 'knoten': 'rohr_knoten'}, [kasten((0, 5, 5), (16, 11, 11), 'rohr')] + [kasten((x, 4.6, 4.6), (x + 1, 11.4, 11.4), flaeche('rand', [4, 4, 11, 5])) for x in (0, 15)]
           + [kasten((4.5, 4.5, 4.5), (11.5, 11.5, 11.5), 'knoten')])
    schreibe('models/item/rohr', {'parent': M + 'rohr_stueck', 'display': {'gui': {'rotation': [30, 225, 0], 'scale': [.8, .8, .8]}}})
    # Ventil laengs z
    v = {}
    for f in FLUSS:
        for offen in (True, False):
            el = [kasten((5, 5, 0), (11, 11, 16), 'rohr'), kasten((4, 4, 5), (12, 12, 11), 'eisen'), kasten((7, 12, 7), (9, 14, 9), 'eisen')]
            el += [kasten((4.6, 4.6, z), (11.4, 11.4, z + 1), flaeche('rand', [4, 4, 11, 5])) for z in (0, 15)]
            el.append(kasten((7, 13.5, 3), (9, 15, 13), 'rot') if offen else kasten((3, 13.5, 7), (13, 15, 9), 'rot'))
            n = f'ventil_{f}_{"auf" if offen else "zu"}'
            modell(n, {'rohr': 'rohr_' + f, 'rand': 'minecraft:block/copper_block', 'eisen': 'minecraft:block/anvil', 'rot': 'minecraft:block/red_terracotta'}, el)
            for a, d in (('z', {}), ('x', {'y': 90}), ('y', {'x': 90})):
                v[f'axis={a},fluss={f},open={str(offen).lower()}'] = {'model': M + n, **d}
    schreibe('blockstates/ventil', {'variants': v})
    schreibe('models/item/ventil', {'parent': M + 'ventil_leer_auf', 'display': {'gui': {'rotation': [30, 225, 0], 'scale': [.75, .75, .75]}}})
    # Pumpe: Ausgang nach Norden. Zwischen zwei Kupferplatten dreht sich das Laufrad hinter Glas, Pfeile auf den vier Pfosten zeigen die Richtung
    platte = lambda r, z0, z1, tex: kasten((8 - r, 8 - r, z0), (8 + r, 8 + r, z1), tex)
    el = [platte(5, 0, 1, 'eisen'), platte(4, 1, 2, 'rand'), platte(7, 2, 5, 'kupfer'), platte(7, 11, 14, 'kupfer'), platte(4, 14, 15, 'rand'), platte(5, 15, 16, 'eisen')]
    pfeil = {'up': flaeche('schild', [0, 0, 3, 6]), 'down': flaeche('schild', [0, 0, 3, 6], dreh=180), 'east': flaeche('schild', [0, 0, 3, 6], dreh=90), 'west': flaeche('schild', [0, 0, 3, 6], dreh=270)}
    el += [kasten((x, y, 5), (x + 3, y + 3, 11), None, **pfeil) for x in (1, 12) for y in (1, 12)]
    flaechenuv(el)
    for a, b, f in (((4, 13.5, 5), (12, 13.5, 11), ('up', 'down')), ((4, 2.5, 5), (12, 2.5, 11), ('up', 'down')), ((13.5, 4, 5), (13.5, 12, 11), ('east', 'west')), ((2.5, 4, 5), (2.5, 12, 11), ('east', 'west'))):
        el.append(kasten(a, b, None, **{s: flaeche('glas', [0, 0, 16, 16]) for s in f}))
    tex = {'kupfer': 'minecraft:block/copper_block', 'rand': 'minecraft:block/copper_block', 'eisen': 'minecraft:block/anvil', 'messing': 'messing', 'schild': 'pfeilschild', 'glas': 'minecraft:block/glass'}
    modell('pumpe', tex, el, cutout=True)
    modell('pumpe_ganz', tex | {'metall': 'messing'}, el + laufrad(), cutout=True)
    schreibe('blockstates/pumpe', {'variants': {f'facing={r}': {'model': M + 'pumpe', **d} for r, d in DREH.items()}})
    schreibe('models/item/pumpe', {'parent': M + 'pumpe_ganz', 'display': {'gui': {'rotation': [30, 225, 0], 'scale': [.7, .7, .7]}}})
    # Getriebe: offener Rahmen aus Holz mit Eisenecken. Zahnraeder und Lager zeichnet das Spiel
    el = [kasten((6.4, 6.4, 6.4), (9.6, 9.6, 9.6), 'eisen')]
    for a in (.4, 13.2):
        for b in (.4, 13.2):
            c, d = a + 2.4, b + 2.4
            el += [kasten((3, a, b), (13, c, d), 'holz', west=None, east=None), kasten((a, 3, b), (c, 13, d), 'holz', up=None, down=None), kasten((a, b, 3), (c, d, 13), 'holz', north=None, south=None)]
            el += [kasten((0 if x == 0 else 13, 0 if a < 1 else 13, 0 if b < 1 else 13), (3 if x == 0 else 16, 3 if a < 1 else 16, 3 if b < 1 else 16), 'ecke') for x in (0, 1)]
    tex = {'holz': 'minecraft:block/spruce_planks', 'ecke': 'eisenecke', 'eisen': 'minecraft:block/anvil'}
    modell('getriebe', tex, el)
    ganz = list(el)
    for s in SEITEN:
        ganz += [gewendet(e, s) for e in zahnrad() + (lagerbock() if s in ('north', 'east', 'up') else [])]
    modell('getriebe_ganz', tex | {'metall': 'messing', 'welle': 'welle'}, ganz)
    schreibe('blockstates/getriebe', {'variants': {'': {'model': M + 'getriebe'}}})
    schreibe('models/item/getriebe', {'parent': M + 'getriebe_ganz'})
    # Welle und Wasserrad zeichnet das Spiel ganz selbst, der Block hat nur Bruchstuecke
    for n, t, d in (('welle', 'welle', [.9, .9, .9]), ('wasserrad', 'rad', [.36, .36, .36])):
        modell(n, {'particle': 'minecraft:block/spruce_planks'}, [])
        schreibe('blockstates/' + n, {'variants': {'': {'model': M + n}}})
        lage = {'rotation': [20, 60, 0], 'scale': d}
        schreibe('models/item/' + n, {'parent': M + 'teil/' + t, 'display': {'gui': lage, 'ground': {'scale': [x * .6 for x in d]}, 'fixed': {'rotation': [0, 90, 0], 'scale': d},
                                                                          'thirdperson_righthand': {'rotation': [75, 45, 0], 'scale': [x * .6 for x in d]}, 'firstperson_righthand': {'rotation': [0, 45, 0], 'scale': [x * .6 for x in d]}}})
    # Stirlingmotor: Welle nach Norden, links der heisse, rechts der gekuehlte Zylinder
    el = [kasten((1, 0, 1), (15, 2, 15), 'eisen'), kasten((2, 2, 3), (6, 11, 9), 'kupfer'), kasten((1.5, 9.5, 2.5), (6.5, 11, 9.5), 'rand'), kasten((10, 2, 3), (14, 11, 9), 'eisen')]
    el += [kasten((9.4, y, 2.4), (14.6, y + .8, 9.6), 'eisen') for y in (3, 5, 7, 9)]
    el += [kasten((5.5, 2, z), (10.5, 10.5, z + 1.6), 'rand') for z in (1.6, 10.4)]
    modell('stirlingmotor', {'eisen': 'minecraft:block/anvil', 'kupfer': 'minecraft:block/copper_block', 'rand': 'minecraft:block/copper_block'}, el)
    schreibe('blockstates/stirlingmotor', {'variants': {f'facing={r}': {'model': M + 'stirlingmotor', **DREH[r]} for r in ALLE}})
    from modelle import ASSETS
    rad = json.load(open(os.path.join(ASSETS, 'models', 'block', 'teil', 'schwungrad.json'), encoding='utf-8'))
    modell('stirlingmotor_ganz', {'eisen': 'minecraft:block/anvil', 'kupfer': 'minecraft:block/copper_block', 'rand': 'minecraft:block/copper_block', 'welle': 'welle', 'rot': 'minecraft:block/red_terracotta'}, el + rad['elements'])
    schreibe('models/item/stirlingmotor', {'parent': M + 'stirlingmotor_ganz'})


def alles():
    grossgeraete()
    bewegtes()
    technik()
