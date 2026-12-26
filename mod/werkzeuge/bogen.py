"""Vorschaubogen der Texturen, eingefaerbt wie im Spiel. Aufruf: python werkzeuge/bogen.py   -> docs/brewmaster/bilder/{gegenstaende,flaechen}.png"""
import os
from PIL import Image, ImageDraw
import bilder

AUS = os.path.join(bilder.HIER, '..', '..', 'bilder')
TEX = bilder.TEX


def lade(n):
    return Image.open(os.path.join(TEX, n + '.png')).convert('RGBA')


def schicht(n, farbe=None, zusatz=None):
    i = lade(n)
    f = os.path.join(TEX, n + '_f.png')
    if os.path.exists(f):
        i.alpha_composite(bilder.faerben(lade(n + '_f'), farbe if farbe is not None else 0xFFFFFF))
    if zusatz:
        i.alpha_composite(lade(zusatz))
    return i


def bogen(name, felder, spalten, k=5):
    z = 16 * k + 8
    h = z + 11
    b = Image.new('RGBA', (spalten * z, ((len(felder) - 1) // spalten + 1) * h), (176, 176, 176, 255))
    d = ImageDraw.Draw(b)
    for i, (t, bild) in enumerate(felder):
        x, y = i % spalten * z + 4, i // spalten * h + 3
        b.alpha_composite(bild.resize((16 * k, 16 * k), 0), (x, y))
        d.text((x, y + 16 * k), t[:15], fill=(0, 0, 0, 255))
    os.makedirs(AUS, exist_ok=True)
    b.convert('RGB').save(os.path.join(AUS, name + '.png'))


def main():
    i = [('gruenmalz', Image.alpha_composite(bilder.faerben(lade('item/gruenmalz'), 0xC8C070), lade('item/gruenmalz_triebe'))), ('malz hell', bilder.faerben(lade('item/malz'), 0xEBC060)), ('malz dunkel', bilder.faerben(lade('item/malz'), 0x74361A)),
          ('roestgut', bilder.faerben(lade('item/roestgut'), 0xA85A1E)), ('hefe', schicht('item/hefe', 0xE0B060)), ('sudkanne', schicht('item/sudkanne', 0xD08A2A))]
    i += [(n, lade('item/' + n)) for n in ('kuehlaufsatz', 'heizaufsatz', 'rezeptkarte', 'rezeptkarte_voll', 'braubuch')]
    i += [('bier', schicht('item/bier', 0xEBB545, 'item/bier_schaum')), ('stout', schicht('item/bier', 0x3E1F16, 'item/bier_schaum'))]
    bogen('gegenstaende', i, 10)
    bogen('flaechen', [(n, lade('block/' + n)) for n in ('gross_dauben', 'korb', 'messing', 'kesselblech', 'sud_f', 'malzbett', 'malzbett_an', 'trester', 'feuerloch', 'feuerloch_an', 'pultbrett', 'tafel_an', 'wuerze', 'hefeschaum', 'krug', 'schaum', 'welle', 'eisenecke', 'pfeilschild')], 10)


if __name__ == '__main__':
    main()
