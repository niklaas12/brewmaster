"""Modelle der kleinen Geraete und des Ruettelpults. Wird von modelle.py aufgerufen.
Stil wie Minecraft: gerade Quader auf ganzen Pixeln, wenige Teile, Texturen aus dem Spiel. Eigene Bilder nur, wo es kein passendes gibt."""
from modelle import M, drehbar, flaeche, kasten, modell, schreibe

MC = 'minecraft:block/'
TEX = {'fass': MC + 'barrel_side', 'fassboden': MC + 'barrel_top', 'holz': MC + 'spruce_planks', 'eisen': MC + 'anvil', 'kupfer': MC + 'copper_block', 'ziegel': MC + 'bricks', 'messing': 'messing', 'sud': 'sud_f'}


def baue(name, el, **mehr):
    benutzt = {f['texture'][1:] for e in el for f in e['faces'].values()}
    modell(name, {k: v for k, v in (TEX | mehr).items() if k in benutzt}, el)


def wanne(a, b, y0, y1, tex, dick=2, rand=None):
    """Vier Waende um eine quadratische Oeffnung, aussen von a bis b."""
    o = {'up': flaeche(rand or tex)}
    return [kasten((a, y0, a), (b, y1, a + dick), tex, **o), kasten((a, y0, b - dick), (b, y1, b), tex, **o),
            kasten((a, y0, a + dick), (a + dick, y1, b - dick), tex, north=None, south=None, **o), kasten((b - dick, y0, a + dick), (b, y1, b - dick), tex, north=None, south=None, **o)]


def spiegel(a, b, y0, y1, boden='holz'):
    """Fluessigkeit in einem Bottich (tintindex 0), darunter der Boden."""
    return [kasten((a, y0, a), (b, y1, b), None, up=flaeche('sud', None, 0), down=flaeche(boden))]


def fuesse(hoehe, tex, a=1, breit=3):
    return [kasten((x, 0, z), (x + breit, hoehe, z + breit), tex, up=None) for x in (a, 16 - a - breit) for z in (a, 16 - a - breit)]


def hahn(y, z):
    """Messinghahn an der Vorderseite, z ist die Wand dahinter."""
    return [kasten((7, y, z - 1), (9, y + 1, z), 'messing', south=None), kasten((7.5, y - 1, z - 1), (8.5, y, z), 'messing')]


def malztenne():
    for an in ('', '_an'):
        el = wanne(0, 16, 2, 8, 'holz') + [kasten((2, 2, 2), (14, 6, 14), None, up=flaeche('bett'), down=flaeche('holz'))] + fuesse(2, 'holz')
        # Malzschaufel zum Wenden, sie lehnt auf dem Rand
        dreh = {'origin': [8, 8, 8], 'axis': 'x', 'angle': -22.5}
        el += [{**k, 'rotation': dreh} for k in (kasten((10, 7, 6), (11, 8, 16), 'holz'), kasten((9, 7, 3), (12, 8, 6), 'eisen'))]
        baue('malztenne' + an, el, bett='malzbett' + an)
    drehbar('malztenne', ('malztenne', 'malztenne_an'))


def darre():
    """Gemauerter Ofen: oben die Horde mit dem Korn, vorn das Feuerloch in einem eisernen Rahmen."""
    for an in ('', '_an'):
        el = [kasten((0, 0, 0), (16, 14, 16), 'ziegel', up=flaeche('korn'))] + wanne(0, 16, 14, 16, 'eisen', 1)
        el += [kasten((x, 14, 1), (x + 1, 15, 15), 'eisen', north=None, south=None) for x in (4, 7.5, 11)]
        el += [kasten((3, 1, -1), (4, 10, 0), 'eisen'), kasten((12, 1, -1), (13, 10, 0), 'eisen'), kasten((4, 9, -1), (12, 10, 0), 'eisen'), kasten((4, 0, -1), (12, 1, 0), 'eisen'),
               kasten((4, 1, -.1), (12, 9, 0), None, north=flaeche('feuer', [0, 0, 8, 8]))]
        baue('darre' + an, el, korn='malzbett', feuer='feuerloch' + an)
    drehbar('darre', ('darre', 'darre_an'))


def maischbottich():
    """Offenes Fass mit Ruehrholz."""
    el = wanne(1, 15, 0, 15, 'fass', 2, 'holz') + spiegel(3, 13, 0, 11) + hahn(3, 1)
    dreh = {'origin': [8, 12, 8], 'axis': 'x', 'angle': 22.5}
    el += [{**k, 'rotation': dreh} for k in (kasten((7, 10, 5), (9, 22, 7), flaeche('holz', [2, 0, 4, 12]), down=None), kasten((5, 22, 5), (11, 24, 7), 'holz'))]
    baue('maischbottich', el)
    drehbar('maischbottich', ('maischbottich', 'maischbottich'))


def sudkessel():
    """Wie der Kessel von Minecraft, nur aus Kupfer, dazu Thermometer und Hahn."""
    el = fuesse(3, 'eisen', 1, 3) + wanne(1, 15, 3, 14, 'kupfer') + spiegel(3, 13, 3, 11, 'kupfer') + wanne(0, 16, 13, 15, 'kupfer', 3)
    el += [kasten((a, 8, 5), (a + 1, 9, 11), 'eisen') for a in (0, 15)]
    el += [kasten((6, 8, 0), (10, 12, 1), 'messing', south=None), kasten((6.5, 8.5, -.1), (9.5, 11.5, 0), None, north=flaeche('blatt', [0, 0, 8, 8]))] + hahn(5, 1)
    baue('sudkessel', el, blatt='thermometer')
    drehbar('sudkessel', ('sudkessel', 'sudkessel'))


def gaerbottich():
    """Geschlossenes Fass mit Schauglas und kupfernem Gaerspund."""
    el = [kasten((1, 0, 1), (15, 13, 15), 'fass', up=flaeche('fassboden'), down=flaeche('fassboden')), kasten((2, 13, 2), (14, 14, 14), 'holz', up=flaeche('fassboden'), down=None)]
    el += [kasten((6, 3, 0), (7, 11, 1), 'messing'), kasten((9, 3, 0), (10, 11, 1), 'messing'), kasten((7, 3, 0), (9, 4, 1), 'messing', east=None, west=None),
           kasten((7, 10, 0), (9, 11, 1), 'messing', east=None, west=None), kasten((7, 4, .5), (9, 10, 1), None, north=flaeche('sud', [7, 6, 9, 12], 0))]
    # Gaerspund: ein Bogen, durch den die Kohlensaeure entweicht
    el += [kasten((10, 14, 10), (12, 16, 12), 'kupfer', down=None), kasten((7, 15, 10.5), (10, 16, 11.5), 'kupfer'), kasten((6, 14, 10.5), (7, 16, 11.5), 'kupfer', down=None)]
    baue('gaerbottich', el)
    drehbar('gaerbottich', ('gaerbottich', 'gaerbottich'))


def reifefass():
    """Liegendes Fass auf einem Lager. Auf der Tafel vorn stehen Kreidestriche, solange etwas darin ist."""
    for an in ('', '_an'):
        # Die Dauben laufen nach hinten, die Reifen der Textur legen sich um das Fass
        quer = lambda a, b: flaeche('fass', [a, 1, b, 15], dreh=90)
        el = [kasten((2, 2, 1), (14, 14, 15), None, north=flaeche('fassboden'), south=flaeche('fassboden'), up=flaeche('fass'), down=flaeche('fass'), east=quer(2, 14), west=quer(2, 14))]
        # Bauch: in der Mitte, zwischen den Reifen, einen Pixel dicker
        mitte = lambda u, v: flaeche('fass', [u, 5, v, 11])
        seite = lambda u, v: flaeche('fass', [u, 5, v, 11], dreh=90)
        el += [kasten((3, 1, 5), (13, 15, 11), 'holz', up=mitte(3, 13), down=mitte(3, 13), east=seite(1, 15), west=seite(1, 15)), kasten((1, 3, 5), (15, 13, 11), 'holz', up=mitte(1, 15), down=mitte(1, 15), east=seite(3, 13), west=seite(3, 13))]
        el += [kasten((1, 0, z), (15, 2, z + 2), 'holz') for z in (2, 12)] + [kasten((x, 2, z), (x + 1, 5, z + 2), 'holz') for x in (1, 14) for z in (2, 12)]
        # Spund, Hahn und Tafel
        el += [kasten((7, 15, 7), (9, 16, 9), 'kork', down=None)] + hahn(4, 1)
        el += [kasten((4, 8, 0), (12, 12, 1), 'holz', south=None, north=flaeche('tafel', [0, 0, 8, 4]))]
        baue('reifefass' + an, el, kork='kork', tafel='tafel' + an)
    drehbar('reifefass', ('reifefass', 'reifefass_an'))


def kelter():
    """Lattenkorb in einer Wanne, darueber Balken, Spindel und Pressdeckel. Beim Keltern sitzt der Deckel tiefer."""
    for an, tief in (('', 0), ('_an', 2)):
        el = fuesse(2, 'holz') + wanne(1, 15, 2, 6, 'holz', 1) + [kasten((2, 2, 2), (14, 4, 14), None, up=flaeche('sud', None, 0), down=flaeche('holz')), kasten((7, 3, 0), (9, 4, 1), 'messing', south=None)]
        el += wanne(4, 12, 4, 13, 'korb', 1, 'holz') + [kasten((5, 4, 5), (11, 11 - tief, 11), None, up=flaeche('trester'))]
        for y in (5, 11):
            el += [kasten((3.5, y, 3.5), (12.5, y + 1, 4), 'eisen'), kasten((3.5, y, 12), (12.5, y + 1, 12.5), 'eisen'), kasten((3.5, y, 4), (4, y + 1, 12), 'eisen', north=None, south=None),
                   kasten((12, y, 4), (12.5, y + 1, 12), 'eisen', north=None, south=None)]
        stamm = flaeche('holz', [0, 4, 10, 6], dreh=90)
        el += [kasten((x, 6, 7), (x + 2, 16, 9), stamm) for x in (1, 13)]
        el += [kasten((0, 16, 6), (16, 19, 10), flaeche('holz', [0, 4, 16, 7]), east=flaeche('holz', [0, 4, 4, 7]), west=flaeche('holz', [0, 4, 4, 7]), up=flaeche('holz', [0, 4, 16, 8]), down=flaeche('holz', [0, 4, 16, 8])),
               kasten((5, 11 - tief, 5), (11, 12 - tief, 11), 'holz'), kasten((6, 12 - tief, 6), (10, 13 - tief, 10), 'eisen'),
               kasten((7, 13 - tief, 7), (9, 23 - tief, 9), flaeche('eisen', [4, 0, 6, 10])), kasten((3, 22 - tief, 7.5), (13, 23 - tief, 8.5), flaeche('holz', [0, 4, 10, 5]))]
        baue('kelter' + an, el, korb='korb', trester='trester')
    drehbar('kelter', ('kelter', 'kelter_an'))


def brennblase():
    """Kupferblase mit Helm, das Geistrohr fuehrt in das Kuehlfass daneben."""
    el = [kasten((0, 0, 3), (10, 1, 13), 'eisen'), kasten((1, 1, 4), (9, 2, 12), 'kupfer', up=None, down=None), kasten((0, 2, 3), (10, 8, 13), 'kupfer'), kasten((1, 8, 4), (9, 9, 12), 'kupfer', down=None),
          kasten((3, 9, 6), (7, 13, 10), 'kupfer', down=None), kasten((2, 10, 5), (8, 12, 11), 'kupfer'), kasten((4, 13, 7), (6, 16, 9), 'kupfer', down=None), kasten((6, 14, 7), (14, 16, 9), 'kupfer', west=None),
          kasten((12, 11, 7), (14, 14, 9), 'kupfer', up=None, down=None)]
    el += [kasten((3, 3, 2), (7, 7, 3), 'messing', south=None), kasten((4, 4, 1.9), (6, 6, 2), None, north=flaeche('sud', [4, 4, 6, 6], 0))]
    fass = lambda: flaeche('fass', [5, 2, 10, 13])
    el += [kasten((10.5, 0, 5.5), (15.5, 11, 10.5), None, **{s: fass() for s in ('north', 'south', 'east', 'west')}, up=flaeche('fassboden', [5, 5, 10, 10]), down=flaeche('fassboden', [5, 5, 10, 10])),
           kasten((12, 3, 4.5), (14, 4, 5.5), 'messing', south=None), kasten((12.5, 2, 4.5), (13.5, 3, 5.5), 'messing')]
    baue('brennblase', el)
    drehbar('brennblase', ('brennblase', 'brennblase'))


def ruettelpult():
    """Zwei gelochte Bretter lehnen aneinander, die Flaschen stecken mit dem Hals darin. Jede ist ein eigenes Modell mit eigener Farbe."""
    def lehnt(k, hinten):
        if hinten:
            (a, b, c), (x, y, z) = k['from'], k['to']
            k['from'], k['to'] = [a, b, 16 - z], [x, y, 16 - c]
            f = k['faces']
            f['north'], f['south'] = f.get('south'), f.get('north')
            k['faces'] = {s: t for s, t in f.items() if t}
        return {**k, 'rotation': {'origin': [8, 15, 8], 'axis': 'x', 'angle': -22.5 if hinten else 22.5}}

    tex = {'holz': MC + 'spruce_planks', 'brett': 'pultbrett', 'eisen': MC + 'anvil', 'leib': 'flasche_f', 'boden': 'flaschenboden', 'kreide': 'kreide', 'kapsel': 'kapsel'}
    # Achse der Welle auf zwei Querhoelzern, oben der First
    gestell = [kasten((0, 7, 7), (16, 9, 9), flaeche('holz', [0, 4, 16, 6]), east=flaeche('eisen', [4, 4, 6, 6]), west=flaeche('eisen', [4, 4, 6, 6])), kasten((0, 14, 6), (16, 16, 10), 'holz')]
    gestell += [kasten((x, 5, 4), (x + 1, 7, 12), 'holz') for x in (1, 14)]
    stamm = flaeche('holz', [0, 4, 16, 6], dreh=90)
    for hinten in (False, True):
        gestell.append(lehnt(kasten((2, 0, 7), (14, 15, 8), 'brett', east=None, west=None, up=None, down=flaeche('holz', [2, 0, 14, 1])), hinten))
        gestell += [lehnt(kasten((x, -1, 6.5), (x + 2, 15, 8.5), stamm, up=None, down=flaeche('holz', [0, 0, 2, 2])), hinten) for x in (0, 14)]
    modell('ruettelpult', tex, gestell)

    def flasche(i, tint):
        hinten, reihe, spalte = i // 6, i // 3 % 2, i % 3
        x, y = 4 + spalte * 4, (10.5, 4.5)[reihe]
        l = lambda b, h: flaeche('leib', [0, 0, b, h], tint)
        aussen = 'south' if hinten else 'north'
        teile = [kasten((x - 1.5, y - 1.5, 1), (x + 1.5, y + 1.5, 5), l(3, 4), **{aussen: flaeche('boden', [0, 0, 3, 3], tint)}), kasten((x - .5, y - .5, 5), (x + .5, y + .5, 9), l(1, 4), north=None),
                 kasten((x - 1, y - 1, 8), (x + 1, y + 1, 9.5), flaeche('kapsel', [0, 0, 2, 2])),
                 # Kreidestrich: So sieht der Kellermeister, wie weit er gedreht hat
                 kasten((x - .5, y + .5, .9), (x + .5, y + 1.5, 1), None, **{aussen: flaeche('kreide', [0, 0, 1, 1])})]
        return [lehnt(k, hinten) for k in teile]

    teile = []
    for r, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
        dreh = {'y': y} if y else {}
        teile.append({'when': {'facing': r}, 'apply': {'model': M + 'ruettelpult', **dreh}})
        teile += [{'when': {'facing': r, 'flaschen': '|'.join(str(n) for n in range(i + 1, 13))}, 'apply': {'model': M + f'ruettelpult_{i}', **dreh}} for i in range(12)]
    for i in range(12):
        modell(f'ruettelpult_{i}', tex, flasche(i, i))
    schreibe('blockstates/ruettelpult', {'multipart': teile})
    modell('ruettelpult_voll', tex, gestell + [k for i in range(12) for k in flasche(i, 0)])
    schreibe('models/item/ruettelpult', {'parent': M + 'ruettelpult_voll'})


def alles():
    malztenne()
    darre()
    maischbottich()
    sudkessel()
    gaerbottich()
    reifefass()
    kelter()
    brennblase()
    ruettelpult()
