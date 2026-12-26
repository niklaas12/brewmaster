"""Vorschau der Blockmodelle mit Tiefenpruefung, Drehung und Einfaerbung.
Aufruf: python werkzeuge/vorschau_bloecke.py   -> bilder/geraete.png"""
import glob
import io
import json
import math
import os
import zipfile
from concurrent.futures import ProcessPoolExecutor

from PIL import Image, ImageDraw, ImageFont

HIER = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(HIER, '..', 'src', 'main', 'resources', 'assets', 'brewmaster')
AUS = os.path.join(HIER, '..', '..', 'bilder', 'geraete.png')
GROSS = 320
LICHT = {'up': 1.0, 'down': 0.5, 'north': 0.8, 'south': 0.8, 'east': 0.6, 'west': 0.6}
BIER = 0xD9922E
FELDER = [('malztenne', 'Malztenne', 0), ('malztenne_an', 'Malztenne, keimt', 0), ('darre', 'Darre', 0), ('darre_an', 'Darre, heizt', 0), ('maischbottich', 'Maischbottich', BIER), ('sudkessel', 'Sudkessel', BIER),
          ('gaerbottich', 'Gärbottich', BIER), ('reifefass', 'Reifefass, leer', 0), ('reifefass_an', 'Reifefass, gefüllt', 0), ('fangglas_1', 'Fangglas mit Würze', 0),
          ('fangglas_3', 'Fangglas mit Hefe', 0), ('bier_1', 'Bierkrug', BIER), ('bier_3', 'Drei Krüge', BIER), ('kelter', 'Kelter', 0), ('kelter_an', 'Kelter, presst', 0x9A2A40), ('flasche_1', 'Weinflasche', 0x7A1E38),
          ('flasche_3', 'Drei Flaschen', 0xC86A6A), ('brennblase', 'Brennblase', BIER), ('schnaps_1', 'Schnaps', 0xE6EEF0), ('schnaps_3', 'Drei Schnäpse', 0xC98A3C), ('ruettelpult', 'Rüttelpult', 0), ('ruettelpult_voll', 'Rüttelpult, zwölf Flaschen', 0xE8D07A)]


def textur(kennung):
    """Eigenes Bild oder eines aus Minecraft, das Gradle ohnehin bereitlegt."""
    ns, pfad = kennung.split(':')
    if ns != 'minecraft':
        return Image.open(os.path.join(ASSETS, 'textures', pfad + '.png')).convert('RGBA')
    jar = glob.glob(os.path.join(HIER, '..', 'build', 'moddev', 'artifacts', '*minecraft-resources.jar'))[0]
    with zipfile.ZipFile(jar) as z:
        return Image.open(io.BytesIO(z.read(f'assets/minecraft/textures/{pfad}.png'))).convert('RGBA')


def laden(name):
    with open(os.path.join(ASSETS, 'models', 'block', name + '.json'), encoding='utf-8') as f:
        m = json.load(f)
    if m['parent'].endswith('orientable_with_bottom'):
        t = dict(north='front', south='side', east='side', west='side', up='top', down='bottom')
        m['elements'] = [{'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': {s: {'texture': '#' + k} for s, k in t.items()}}]
    return m


def uv_standard(s, a, b):
    return {'north': [16 - b[0], 16 - b[1], 16 - a[0], 16 - a[1]], 'south': [a[0], 16 - b[1], b[0], 16 - a[1]], 'east': [16 - b[2], 16 - b[1], 16 - a[2], 16 - a[1]], 'west': [a[2], 16 - b[1], b[2], 16 - a[1]],
            'up': [a[0], a[2], b[0], b[2]], 'down': [a[0], 16 - b[2], b[0], 16 - a[2]]}[s]


def ecken(s, a, b):
    """Oben links, oben rechts, unten links der Flaeche, von aussen gesehen."""
    (x, y, z), (X, Y, Z) = a, b
    return {'north': ((X, Y, z), (x, Y, z), (X, y, z)), 'south': ((x, Y, Z), (X, Y, Z), (x, y, Z)), 'east': ((X, Y, Z), (X, Y, z), (X, y, Z)), 'west': ((x, Y, z), (x, Y, Z), (x, y, z)),
            'up': ((x, Y, z), (X, Y, z), (x, Y, Z)), 'down': ((x, y, Z), (X, y, Z), (x, y, z))}[s]


def drehen(p, r):
    if not r:
        return p
    q = [p[i] - r['origin'][i] for i in range(3)]
    w = math.radians(r['angle'])
    i, j = {'x': (1, 2), 'y': (2, 0), 'z': (0, 1)}[r['axis']]
    c, s = math.cos(w), math.sin(w)
    q[i], q[j] = q[i] * c - q[j] * s, q[i] * s + q[j] * c
    if r.get('rescale'):
        q[i] /= c
        q[j] /= c
    return [q[i] + r['origin'][i] for i in range(3)]


def gross(name, bewegt):
    """Ganzes Grossgeraet aus seinen 27 Teilen, dazu bewegte Teile als (Modell, Hoehe, Hoehenfaktor, Tiefe)."""
    m = {'textures': {}, 'elements': []}

    def dazu(teil, versatz, faktor=1):
        t = laden(teil)
        for k, v in t['textures'].items():
            m['textures'][teil + k] = v
        for e in t['elements']:
            f = {}
            for s, x in e['faces'].items():
                f[s] = x | {'texture': '#' + teil + x['texture'][1:], 'uv': x.get('uv') or uv_standard(s, e['from'], e['to'])}
            lage = [[e[k][0] + versatz[0], e[k][1] * faktor + versatz[1], e[k][2] + versatz[2]] for k in ('from', 'to')]
            neu = {'from': lage[0], 'to': lage[1], 'faces': f}
            if 'rotation' in e:
                neu['rotation'] = e['rotation'] | {'origin': [e['rotation']['origin'][i] + versatz[i] for i in range(3)]}
            m['elements'].append(neu)
    for t in range(27):
        dazu(f'gross/{name}_{t}', (t % 3 * 16 - 16, t // 9 * 16 - 16, t // 3 % 3 * 16 - 16))
    for teil, hoehe, faktor, tiefe, quer in bewegt:
        dazu('teil/' + teil, (quer, hoehe - 16, tiefe), faktor)
    return m


def rendern(name, farbe, massstab=27):
    m = name if isinstance(name, dict) else laden(name)
    tex = {}
    n = GROSS
    bild = Image.new('RGBA', (n, n), (0, 0, 0, 0))
    ziel = bild.load()
    tiefe = [[-1e9] * n for _ in range(n)]
    k = n / massstab
    w, h = math.radians(35), math.radians(30)

    def schirm(p):
        # Blick von schraeg oben auf die Vorderseite (Norden) und die Seite daneben
        x, y, z = 8 - p[0], p[1] - 8, 8 - p[2]
        x, z = x * math.cos(w) - z * math.sin(w), x * math.sin(w) + z * math.cos(w)
        return n / 2 + x * k, n / 2 - (y * math.cos(h) - z * math.sin(h)) * k, z * math.cos(h) + y * math.sin(h)

    for e in m['elements']:
        for s, f in e['faces'].items():
            t = f['texture']
            while t.startswith('#'):
                t = m['textures'][t[1:]]
            if t not in tex:
                bildchen = textur(t)
                tex[t] = (bildchen.load(), bildchen.width)
            uv = f.get('uv') or uv_standard(s, e['from'], e['to'])
            p0, pu, pv = (schirm(drehen(p, e.get('rotation'))) for p in ecken(s, e['from'], e['to']))
            u, v = [pu[i] - p0[i] for i in range(3)], [pv[i] - p0[i] for i in range(3)]
            det = u[0] * v[1] - u[1] * v[0]
            if det < 1e-6:
                continue
            xs, ys = [p0[0], pu[0], pv[0], pu[0] + v[0]], [p0[1], pu[1], pv[1], pu[1] + v[1]]
            hell = 1 if e.get('shade') is False else LICHT[s]
            ton = [(farbe >> i & 255) / 255 * hell for i in (16, 8, 0)] if 'tintindex' in f else [hell] * 3
            for y in range(max(0, int(min(ys))), min(n, int(max(ys)) + 1)):
                for x in range(max(0, int(min(xs))), min(n, int(max(xs)) + 1)):
                    dx, dy = x + 0.5 - p0[0], y + 0.5 - p0[1]
                    a, b = (dx * v[1] - dy * v[0]) / det, (u[0] * dy - u[1] * dx) / det
                    if not (0 <= a < 1 and 0 <= b < 1):
                        continue
                    z = p0[2] + a * u[2] + b * v[2]
                    if z < tiefe[y][x] - 1e-6:
                        continue
                    for _ in range(f.get('rotation', 0) // 90):
                        a, b = b, 1 - a
                    px, g = tex[t]
                    c = px[min(g - 1, max(0, int((uv[0] + a * (uv[2] - uv[0])) * g / 16))), min(g - 1, max(0, int((uv[1] + b * (uv[3] - uv[1])) * g / 16)))]
                    if c[3] > 127:
                        ziel[x, y] = tuple(int(c[i] * ton[i]) for i in range(3)) + (255,)
                        tiefe[y][x] = z
    return bild


def gemalt(f):
    return rendern(gross(*f[0]) if isinstance(f[0], tuple) else f[0], f[2] or 0x443322, f[3] if len(f) > 3 else 27)


def bogen(FELDER, AUS, spalten=5):
    schrift = ImageFont.truetype('arial.ttf', 17)
    reihen = (len(FELDER) - 1) // spalten + 1
    b = Image.new('RGB', (spalten * GROSS, reihen * (GROSS + 26)), (150, 172, 196))
    d = ImageDraw.Draw(b)
    with ProcessPoolExecutor(6) as pool:
        bilder = list(pool.map(gemalt, FELDER))
    for i, f in enumerate(FELDER):
        titel = f[1]
        x, y = i % spalten * GROSS, i // spalten * (GROSS + 26)
        r = bilder[i]
        b.paste(r, (x, y), r)
        d.text((x + 12, y + GROSS), titel, fill=(30, 26, 20), font=schrift)
    os.makedirs(os.path.dirname(AUS), exist_ok=True)
    b.save(AUS)


ANLAGE = [(('maischbottich', [('spiegel_maischbottich', 27, 1, 0, 0), ('ruehrwerk_maischbottich', 0, 1, 0, 0)]), 'Großer Maischbottich', BIER, 78),
          (('sudkessel', [('spiegel_sudkessel', 24, 1, 0, 0), ('ruehrwerk_sudkessel', 0, 1, 0, 0)]), 'Großer Sudkessel', BIER, 78),
          (('gaerbottich', [('saeule', 17, 13 / 16, -15, 0), ('glocke', 45, 1, 0, 0)]), 'Großer Gärbottich', BIER, 78), (('reifefass', [('saeule', 16, 1, -14.4, 10.5)]), 'Großes Reifefass', BIER, 78),
          (('kelter', [('presse', 0, 1, 0, 0)]), 'Große Kelter', BIER, 78), (('brennblase', []), 'Große Brennblase', BIER, 78),
          ('kesselblech', 'Kesselblech', 0), ('rohr_stueck', 'Rohr', 0), ('ventil_leer_auf', 'Ventil, offen', 0), ('ventil_sud_zu', 'Ventil, zu', 0), ('pumpe_ganz', 'Pumpe', 0), ('getriebe_ganz', 'Getriebe', 0),
          ('teil/welle', 'Welle', 0), ('teil/rad', 'Wasserrad', 0, 78), ('stirlingmotor_ganz', 'Stirlingmotor', 0)]


def main():
    bogen(FELDER, AUS)
    bogen(ANLAGE, os.path.join(os.path.dirname(AUS), 'brauanlage.png'))


if __name__ == '__main__':
    main()
