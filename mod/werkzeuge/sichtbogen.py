"""Fasst die Bilder der Sichtpruefung zusammen. Aufruf: python werkzeuge/sichtbogen.py   -> docs/brewmaster/bilder/{menues,braubuch,jei,anlage_im_spiel,sekt,wein,schnaps}.png"""
import os
from PIL import Image

HIER = os.path.dirname(os.path.abspath(__file__))
VON = os.path.join(HIER, '..', 'run-client', 'screenshots')
AUS = os.path.join(HIER, '..', '..', 'bilder')


def bogen(name, bilder, ausschnitt, spalten):
    x0, y0, x1, y1 = ausschnitt
    b, h = x1 - x0, y1 - y0
    b0 = Image.new('RGB', (spalten * (b + 6) + 6, ((len(bilder) - 1) // spalten + 1) * (h + 6) + 6), (40, 36, 32))
    for i, n in enumerate(bilder):
        p = os.path.join(VON, n + '.png')
        if os.path.exists(p):
            b0.paste(Image.open(p).convert('RGB').crop(ausschnitt), (6 + i % spalten * (b + 6), 6 + i // spalten * (h + 6)))
    b0.save(os.path.join(AUS, name + '.png'))


bogen('menues', ['menue_' + n for n in ('malztenne', 'darre', 'maischbottich', 'sudkessel', 'gaerbottich', 'reifefass', 'kelter', 'pult_12', 'brennblase', 'schnapsfass')], (392, 142, 888, 578), 4)
bogen('braubuch', ['buch_%d' % i for i in range(1, 7)], (232, 112, 1048, 606), 2)
bogen('jei', ['jei_geraete', 'jei_kreuzung', 'jei_zutat'], (420, 10, 860, 710), 3)


def anlage():
    """Grosse Geraete, Pumpe und Antrieb, wie sie im Spiel aussehen."""
    b, h = 640, 360
    aus = Image.new('RGB', (2 * b + 6, 3 * h + 12), (40, 36, 32))
    for i, n in enumerate(('anlage_kessel', 'anlage_antrieb', 'anlage_pumpe_nah', 'anlage_getriebe', 'anlage_ruehren', 'anlage_brennblase')):
        p = os.path.join(VON, n + '.png')
        if os.path.exists(p):
            aus.paste(Image.open(p).convert('RGB').resize((b, h), Image.LANCZOS), (i % 2 * (b + 6), i // 2 * (h + 6)))
    aus.save(os.path.join(AUS, 'anlage_im_spiel.png'))



def paar(name, welt, etikett):
    """Links ein Bild aus der Welt, rechts ein Etikett. Beide mit Ausschnitt."""
    aus = Image.new('RGB', (1200, 330), (40, 36, 32))
    for (n, kasten), x in ((welt, 0), (etikett, 640)):
        p = os.path.join(VON, n + '.png')
        if os.path.exists(p):
            b = Image.open(p).convert('RGB').crop(kasten)
            breite = (634, 560)[x > 0]
            b = b.resize((breite, breite * b.height // b.width), Image.LANCZOS)
            aus.paste(b, (x, (330 - b.height) // 2))
    aus.save(os.path.join(AUS, name + '.png'))


anlage()
paar('sekt', ('welt_pulte', (240, 330, 1040, 600)), ('etikett_sekt', (606, 380, 1140, 655)))
paar('wein', ('welt_flaschen', (240, 250, 1040, 600)), ('etikett_wein', (530, 380, 1060, 600)))
paar('schnaps', ('welt_schnaps', (330, 280, 960, 600)), ('etikett_schnaps', (640, 380, 1070, 600)))
