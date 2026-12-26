"""Erzeugt alle Datendateien des Mods aus kompakten Tabellen: Brauprofile, Zutaten, Hefen, Stile, Wirkungen, Tags, Rezepte
und die Sprachdateien. Aufruf: python werkzeuge/daten.py
Werte aendern: hier in der Tabelle, nie in den erzeugten JSON-Dateien unter src/main/resources."""
import json, os, shutil

HIER = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HIER, '..', 'src', 'main', 'resources')
DATEN = os.path.join(RES, 'data', 'brewmaster')
DE, EN = {}, {}
AROMA = {'m': 'malzig', 's': 'suess', 'b': 'bitter', 'r': 'roestig', 'k': 'rauchig', 'f': 'fruchtig', 'l': 'blumig', 'w': 'wuerzig', 'a': 'sauer'}


def schreibe(pfad, inhalt):
    os.makedirs(os.path.dirname(pfad), exist_ok=True)
    with open(pfad, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(inhalt, f, ensure_ascii=False, indent=2)
        f.write('\n')


def aromen(text):
    """'m0.8 s0.2' -> {'malzig': 0.8, 'suess': 0.2}"""
    return {AROMA[t[0]]: float(t[1:]) for t in text.split()}


def profil(gruppe, a, zucker=0, staerke=0, bitter=0, ebc=3, fluechtig=0.5, hitze=0, belastung=0, eigenheit=None, rot=0, nahrung=None):
    p = {'gruppe': gruppe, 'aromen': aromen(a), 'ebc': ebc, 'fluechtig': fluechtig}
    for k, v in (('zucker', zucker), ('staerke', staerke), ('bitterkraft', bitter), ('hitze', hitze), ('belastung', belastung), ('eigenheit', eigenheit), ('rot', rot)):
        if v:
            p[k] = v
    if nahrung is not None:
        p['nahrung'] = nahrung
    return p


# ---------------------------------------------------------------------------------------------------------------- Brauprofile
# Sorten, Kreuzungen, Klima und Namen stehen in Botanik (_tools/botanik/mod/werkzeuge/daten.py). Hier steht nur, was eine Sorte im Sud bewirkt.
# Eine Sorte ohne Zeile schmeckt wie ihr Ernte-Gegenstand
BRAUPROFILE = {}


def brauprofil(name, gruppe, a, **werte):
    BRAUPROFILE[name] = profil(gruppe, a, **werte)


brauprofil('weizen', 'getreide', 'm0.8 s0.15', staerke=0.9, ebc=3, fluechtig=0.1)
brauprofil('gerste', 'getreide', 'm1.0', staerke=0.85, ebc=3, fluechtig=0.1)
brauprofil('hafer', 'getreide', 'm0.6 s0.3', staerke=0.7, ebc=3, fluechtig=0.1)
brauprofil('mais', 'getreide', 's0.6 m0.3', staerke=0.9, ebc=3, fluechtig=0.1)
brauprofil('reis', 'getreide', 'm0.25', staerke=0.95, ebc=1, fluechtig=0.1)
brauprofil('klebreis', 'getreide', 's0.45 m0.2', staerke=0.95, ebc=1, fluechtig=0.1)
brauprofil('hartweizen', 'getreide', 'm0.7 w0.25', staerke=0.95, ebc=3, fluechtig=0.1)
brauprofil('emmer', 'getreide', 'm0.7 w0.4', staerke=0.75, ebc=3, fluechtig=0.1)
brauprofil('hirse', 'getreide', 'm0.4 s0.3 l0.15', staerke=0.7, ebc=3, fluechtig=0.1)
brauprofil('buchweizen', 'getreide', 'w0.5 m0.5 r0.15', staerke=0.7, ebc=6, fluechtig=0.1)
brauprofil('roggen', 'getreide', 'm0.7 w0.75', staerke=0.85, ebc=5, fluechtig=0.1)
brauprofil('dinkel', 'getreide', 'm0.9 w0.2 l0.2', staerke=0.85, ebc=3, fluechtig=0.1)
brauprofil('nackthafer', 'getreide', 'm0.7 s0.5', staerke=0.8, ebc=3, fluechtig=0.1)
brauprofil('braugerste', 'getreide', 'm1.3', staerke=1.0, ebc=3, fluechtig=0.1)
brauprofil('triticale', 'getreide', 'm1.0 w0.35', staerke=1.0, ebc=4, fluechtig=0.1)
brauprofil('schwarzgerste', 'getreide', 'r0.8 m0.9', staerke=0.85, ebc=18, fluechtig=0.1)
brauprofil('goldaehre', 'getreide', 'm1.4 s0.5 l0.2', staerke=1.1, ebc=3, fluechtig=0.1)

brauprofil('landhopfen', 'hopfen', 'w0.5 l0.3 b0.2', bitter=5, ebc=4, fluechtig=1)
brauprofil('berghopfen', 'hopfen', 'w0.8 l0.35', bitter=7, ebc=4, fluechtig=1)
brauprofil('sonnenhopfen', 'hopfen', 'f0.9 b0.1', bitter=6, ebc=4, fluechtig=1)
brauprofil('hallertauer', 'hopfen', 'l0.9 w0.5', bitter=4.5, ebc=4, fluechtig=1)
brauprofil('cascade', 'hopfen', 'f1.4 l0.4', bitter=8, ebc=4, fluechtig=1)
brauprofil('saazer', 'hopfen', 'l1.2 w0.6', bitter=4, ebc=4, fluechtig=1)
brauprofil('golding', 'hopfen', 'l0.6 s0.5 w0.4', bitter=6, ebc=4, fluechtig=1)
brauprofil('fuggle', 'hopfen', 'w1.3 m0.3', bitter=6.5, ebc=4, fluechtig=1)

brauprofil('koriander', 'kraut', 'w0.9 f0.5', hitze=0.4, fluechtig=0.4)
brauprofil('wacholder', 'kraut', 'w1.0 f0.4 b0.1', bitter=2, hitze=0.4, fluechtig=0.4)
brauprofil('gagel', 'kraut', 'w0.9 l0.4', bitter=5.5, hitze=0.2, fluechtig=0.7)
brauprofil('schafgarbe', 'kraut', 'l0.8 w0.4', bitter=4.5, fluechtig=0.7)
brauprofil('waldmeister', 'kraut', 'l1.2 s0.5', fluechtig=0.8)
brauprofil('ingwer', 'kraut', 'w1.5 f0.3', hitze=0.3, fluechtig=0.3)

brauprofil('suessbeere', 'beere', 'f1.0 s0.5', zucker=0.35, fluechtig=0.7, ebc=10, rot=0.7)
brauprofil('leuchtbeere', 'beere', 'f0.8 s0.6 l0.3', zucker=0.3, fluechtig=0.7, ebc=10)
brauprofil('erdbeere', 'beere', 'f1.2 s0.5', zucker=0.4, fluechtig=0.7, ebc=10, rot=0.5)
brauprofil('rote_baerentraube', 'beere', 'f0.8 a0.6', zucker=0.25, fluechtig=0.7, ebc=10, rot=0.7)
brauprofil('gruene_baerentraube', 'beere', 'a1.0 f0.5', zucker=0.2, fluechtig=0.7, ebc=5)
brauprofil('violette_baerentraube', 'beere', 'f0.9 w0.4 a0.2', zucker=0.3, fluechtig=0.7, ebc=16, rot=0.9)
brauprofil('dawnberry', 'beere', 'f1.0 s0.7', zucker=0.4, fluechtig=0.7, ebc=10)
brauprofil('gloomberry', 'beere', 'f0.8 b0.4 w0.3', zucker=0.3, fluechtig=0.7, ebc=18, rot=0.9)
brauprofil('holunder', 'beere', 'l0.9 f0.8', zucker=0.25, fluechtig=0.7, ebc=20, rot=1.0)
brauprofil('himbeere', 'beere', 'f1.3 a0.5', zucker=0.35, fluechtig=0.7, ebc=10, rot=0.7)
brauprofil('brombeere', 'beere', 'f1.2 a0.3 w0.3', zucker=0.4, fluechtig=0.7, ebc=22, rot=1.0)
brauprofil('loganbeere', 'beere', 'f1.6 a0.5 s0.3', zucker=0.5, fluechtig=0.7, ebc=16, rot=0.9)
brauprofil('daemmerbeere', 'beere', 'f1.2 l0.9 s0.3', zucker=0.45, fluechtig=0.7, ebc=12, rot=0.5)

brauprofil('rote_traube', 'traube', 'f1.0 s0.4 w0.2', zucker=0.55, rot=1, ebc=18, fluechtig=0.6)
brauprofil('weisse_traube', 'traube', 'f0.9 l0.4 a0.3', zucker=0.55, ebc=4, fluechtig=0.6)
brauprofil('rote_taigatraube', 'traube', 'f1.0 a0.4 l0.2', zucker=0.52, rot=0.9, ebc=16, fluechtig=0.6)
brauprofil('weisse_taigatraube', 'traube', 'a0.7 f0.7 l0.3', zucker=0.52, ebc=4, fluechtig=0.6)
brauprofil('rote_savannentraube', 'traube', 'f0.8 w0.5 s0.3', zucker=0.57, rot=1, ebc=22, fluechtig=0.6)
brauprofil('weisse_savannentraube', 'traube', 's0.7 f0.6 w0.2', zucker=0.57, ebc=6, fluechtig=0.6)
brauprofil('rote_dschungeltraube', 'traube', 'f1.0 b0.3 w0.3', zucker=0.55, rot=1, ebc=26, fluechtig=0.6)
brauprofil('weisse_dschungeltraube', 'traube', 'f1.1 s0.4 l0.2', zucker=0.55, ebc=4, fluechtig=0.6)
brauprofil('muskateller', 'traube', 'l1.4 s0.4 f0.4', zucker=0.6, ebc=4, fluechtig=0.6)
brauprofil('riesling', 'traube', 'a1.1 f0.5 l0.4', zucker=0.58, ebc=4, fluechtig=0.6)
brauprofil('spaetburgunder', 'traube', 'f1.5 l0.4 w0.3', zucker=0.6, rot=0.8, ebc=14, fluechtig=0.6)
brauprofil('dornfelder', 'traube', 'b0.9 f0.5 w0.3', zucker=0.6, rot=1, ebc=34, fluechtig=0.6, bitter=2)
brauprofil('traminer', 'traube', 'w1.4 l0.6 s0.2', zucker=0.63, ebc=7, fluechtig=0.6)
brauprofil('mitternachtsrebe', 'traube', 'f1.4 r0.5 s0.4', zucker=0.65, rot=1, ebc=48, fluechtig=0.6)

# ---------------------------------------------------------------------------------------------------------------- Zutaten
ZUTATEN = {}
# Pflanzen, die im Zuchtrahmen einen Einschlag dieser Zutat geben koennen
FREMDPFLANZEN = {}


def zutat(name, de, en, gegenstaende, gruppe, a, pflanzen='', klasse=1, **k):
    ZUTATEN[name] = {'gegenstaende': gegenstaende.split(), 'profil': profil(gruppe, a, **k)}
    if pflanzen:
        FREMDPFLANZEN[name] = pflanzen.split()
    if klasse > 1:
        ZUTATEN[name]['klasse'] = klasse
    DE['zutat.brewmaster.' + name], EN['zutat.brewmaster.' + name] = de, en


zutat('kartoffel', 'Kartoffel', 'Potato', 'minecraft:potato #c:crops/potato', 'gemuese', 'm0.3 w0.2', 'minecraft:potatoes farm_and_charm:wild_potatoes', staerke=0.75, belastung=0.5)
zutat('suesskartoffel', 'Süßkartoffel', 'Sweet Potato', 'veggiesdelight:sweet_potato #c:crops/sweet_potato', 'gemuese', 's0.7 m0.2', 'veggiesdelight:sweet_potato_crop', staerke=0.6, zucker=0.15, ebc=8, belastung=0.5)
zutat('ruebe', 'Rübe', 'Turnip', 'veggiesdelight:turnip #c:crops/turnip', 'gemuese', 's0.5 w0.4', 'veggiesdelight:turnip_crop', zucker=0.25, belastung=0.5)
zutat('wuestenruebe', 'Wüstenrübe', 'Desert Turnip', 'natures_spirit:desert_turnip', 'gemuese', 'w0.7 s0.3', 'natures_spirit:desert_turnip_stem natures_spirit:desert_turnip_block', zucker=0.2, staerke=0.2, ebc=8, belastung=0.5)
zutat('rote_bete', 'Rote Bete', 'Beetroot', 'minecraft:beetroot #c:crops/beetroot', 'gemuese', 's0.6 w0.3', 'minecraft:beetroots farm_and_charm:wild_beetroots', zucker=0.35, ebc=30, belastung=0.5, rot=0.9)
zutat('karotte', 'Karotte', 'Carrot', 'minecraft:carrot #c:crops/carrot', 'gemuese', 's0.6 f0.3', 'minecraft:carrots farm_and_charm:wild_carrots', zucker=0.3, ebc=12, belastung=0.5)
zutat('kuerbis', 'Kürbis', 'Pumpkin', 'minecraft:pumpkin minecraft:carved_pumpkin #c:crops/pumpkin', 'gemuese', 's0.8 w0.7', 'minecraft:pumpkin minecraft:pumpkin_stem minecraft:attached_pumpkin_stem', zucker=0.3, staerke=0.3, ebc=14, belastung=0.5)
zutat('butternuss', 'Butternusskürbis', 'Butternut Squash', 'minecolonies:butternut_squash', 'gemuese', 's0.9 w0.4', 'minecolonies:butternut_squash', zucker=0.3, staerke=0.2, ebc=12, belastung=0.5)
zutat('paprika', 'Paprika', 'Bell Pepper', 'veggiesdelight:bellpepper minecolonies:bell_pepper #c:crops/bell_pepper', 'gemuese', 'w0.8 f0.5', 'veggiesdelight:bellpepper_crop minecolonies:bell_pepper', zucker=0.1, ebc=10, belastung=1)
zutat('netherpfeffer', 'Netherpfeffer', 'Nether Pepper', 'minecolonies:nether_pepper', 'wild', 'w1.8 k0.4', 'minecolonies:nether_pepper', ebc=14, hitze=0.3, fluechtig=0.1, belastung=4, eigenheit='scharf')
zutat('knoblauch', 'Knoblauch', 'Garlic', 'veggiesdelight:garlic veggiesdelight:garlic_clove minecolonies:garlic #c:crops/garlic', 'gemuese', 'w1.4', 'veggiesdelight:garlic_crop minecolonies:garlic', belastung=5)
zutat('erbsen', 'Erbsen', 'Peas', 'minecolonies:peas', 'gemuese', 'm0.4 s0.2', 'minecolonies:peas', staerke=0.5, belastung=1)
zutat('soja', 'Sojabohne', 'Soybean', 'minecolonies:soybean #c:crops/soybean', 'gemuese', 'm0.5 w0.2', 'minecolonies:soybean', staerke=0.5, belastung=1)
zutat('kichererbse', 'Kichererbse', 'Chickpea', 'minecolonies:chickpea #c:crops/chickpea', 'gemuese', 'm0.5 w0.1', 'minecolonies:chickpea', staerke=0.6, belastung=1)
zutat('tomate', 'Tomate', 'Tomato', 'farmersdelight:tomato farm_and_charm:tomato #c:crops/tomato', 'gemuese', 'f0.6 a0.7 w0.2', 'farmersdelight:tomatoes farm_and_charm:tomato_crop farm_and_charm:tomato_crop_body', zucker=0.15, ebc=16, belastung=1.5)

zutat('apfel', 'Apfel', 'Apple', 'minecraft:apple', 'frucht', 'f0.9 a0.4 s0.3', 'vinery:apple_leaves', zucker=0.5, ebc=6, fluechtig=0.6)
zutat('melone', 'Melone', 'Melon', 'minecraft:melon_slice minecraft:melon', 'frucht', 'f0.7 s0.6', 'minecraft:melon minecraft:melon_stem minecraft:attached_melon_stem', zucker=0.2, ebc=8, fluechtig=0.8)
zutat('kirsche', 'Kirsche', 'Cherry', 'vinery:cherry', 'frucht', 'f1.2 a0.4 s0.3', 'vinery:dark_cherry_leaves minecraft:cherry_leaves', zucker=0.4, ebc=18, fluechtig=0.6, rot=0.8)
zutat('sourlemone', 'Sourlemone', 'Sourlemone', 'moresnifferflowers:sour_spice', 'frucht', 'a1.8 f0.4', 'moresnifferflowers:sourlemone', ebc=3, fluechtig=0.4, belastung=1)
zutat('olive', 'Olive', 'Olive', 'natures_spirit:olives', 'frucht', 'w0.7 b0.4', 'natures_spirit:olive_branch natures_spirit:olive_leaves', bitter=1.5, ebc=8, belastung=3)
zutat('kokosnuss', 'Kokosnuss', 'Coconut', 'natures_spirit:coconut natures_spirit:coconut_half beachparty:coconut beachparty:coconut_open', 'frucht', 's1.0 f0.4', 'natures_spirit:coconut natures_spirit:coconut_sprout beachparty:hanging_coconut', zucker=0.25, ebc=2, fluechtig=0.3)
zutat('kaktus', 'Kaktus', 'Cactus', 'minecraft:cactus', 'gemuese', 'a0.7 w0.3 f0.2', 'minecraft:cactus', bitter=1, ebc=5, belastung=2)

zutat('haselnuss', 'Haselnuss', 'Hazelnut', 'wildernature:hazelnut', 'nuss', 'm0.5 s0.5 r0.3', 'wildernature:hazelnut_bush', ebc=12, fluechtig=0.1)
zutat('kakao', 'Kakao', 'Cocoa', 'minecraft:cocoa_beans', 'nuss', 'r0.9 b0.4 s0.4', 'minecraft:cocoa', bitter=1.5, ebc=60, fluechtig=0.15)
zutat('kaffee', 'Kaffee', 'Coffee', 'herbalbrews:coffee_beans', 'nuss', 'r1.2 b0.5 f0.2', 'herbalbrews:coffee_plant herbalbrews:wild_coffee_plant', bitter=2.5, ebc=80, fluechtig=0.3)
zutat('gruener_tee', 'Teeblatt', 'Tea Leaf', 'herbalbrews:green_tea_leaf herbalbrews:tea_blossom', 'kraut', 'l0.7 b0.3', 'herbalbrews:tea_plant', bitter=2, ebc=6, fluechtig=0.6)
zutat('rooibos', 'Rooibos', 'Rooibos', 'herbalbrews:rooibos_leaf', 'kraut', 's0.6 w0.5 l0.2', 'herbalbrews:rooibos_plant herbalbrews:wild_rooibos_plant', ebc=26, hitze=0.3, fluechtig=0.2)
zutat('mate', 'Mate', 'Yerba Mate', 'herbalbrews:yerba_mate_leaf', 'kraut', 'w0.6 b0.4 k0.3', 'herbalbrews:yerba_mate_plant herbalbrews:wild_yerba_mate_plant', bitter=3, ebc=12, fluechtig=0.3)
zutat('lavendel', 'Lavendel', 'Lavender', 'herbalbrews:lavender herbalbrews:lavender_blossom', 'kraut', 'l1.7', 'herbalbrews:lavender', bitter=0.8, fluechtig=0.8, belastung=0.5)
zutat('hibiskus', 'Hibiskus', 'Hibiscus', 'herbalbrews:hibiscus', 'kraut', 'l0.9 a0.9', 'herbalbrews:hibiscus', ebc=24, fluechtig=0.5)
zutat('ysop', 'Ysop', 'Hyssop', 'bloomingnature:hyssop', 'kraut', 'w0.8 l0.6', 'bloomingnature:hyssop', bitter=3, hitze=0.2)
zutat('enzian', 'Enzian', 'Gentian', 'meadow:enzian', 'kraut', 'b0.8 l0.4', 'meadow:enzian', bitter=11, ebc=5, fluechtig=0.4)
zutat('minze', 'Minze', 'Mint', 'minecolonies:mint #c:crops/mint', 'kraut', 'w0.8 l0.7', 'minecolonies:mint', fluechtig=0.8)
zutat('brennnessel', 'Brennnessel', 'Nettle', 'farm_and_charm:wild_nettle', 'kraut', 'w0.5 m0.3 a0.2', 'farm_and_charm:wild_nettle', bitter=2, ebc=6)

# Honig ist gute Ware. 16 Flaschen oder 4 Bloecke ergeben einen Met mit etwa 12 %. Der Hefe fehlt darin Nahrung, die Wabe bringt sie mit
zutat('honig', 'Honig', 'Honey', 'minecraft:honey_bottle', 'honig', 's0.9 l0.8', klasse=2, zucker=2.2, ebc=8, fluechtig=0.7)
zutat('honigblock', 'Honigblock', 'Honey Block', 'minecraft:honey_block', 'honig', 's3.6 l3.2', klasse=2, zucker=8.8, ebc=32, fluechtig=0.7)
zutat('honigwabe', 'Honigwabe', 'Honeycomb', 'minecraft:honeycomb', 'honig', 's0.4 l0.7', klasse=2, zucker=0.5, ebc=8, fluechtig=0.6, nahrung=1)
zutat('zucker', 'Zucker', 'Sugar', 'minecraft:sugar', 'suess', 's0.15', zucker=1.0, ebc=1, fluechtig=0)
zutat('zuckerrohr', 'Zuckerrohr', 'Sugar Cane', 'minecraft:sugar_cane', 'suess', 's0.4 f0.2', 'minecraft:sugar_cane', zucker=0.4, ebc=3, fluechtig=0.2)
zutat('maissirup', 'Maissirup', 'Corn Syrup', 'cornexpansion:corn_syrup', 'suess', 's0.8', zucker=1.2, ebc=6, fluechtig=0.1)

zutat('netherwarze', 'Netherwarze', 'Nether Wart', 'minecraft:nether_wart', 'wild', 'w0.8 b0.5', 'minecraft:nether_wart', bitter=5, ebc=40, belastung=5, eigenheit='nether')
zutat('chorus', 'Chorusfrucht', 'Chorus Fruit', 'minecraft:chorus_fruit minecraft:popped_chorus_fruit', 'wild', 'f1.0 a0.5 l0.3', 'minecraft:chorus_plant minecraft:chorus_flower', zucker=0.2, ebc=12, belastung=5, eigenheit='chorus')
zutat('lohenstaub', 'Lohenstaub', 'Blaze Powder', 'minecraft:blaze_powder', 'wild', 'k1.2 w0.8', ebc=20, fluechtig=0, belastung=5, eigenheit='glut')
zutat('leuchtstein', 'Leuchtsteinstaub', 'Glowstone Dust', 'minecraft:glowstone_dust', 'wild', 'l0.5 s0.4', ebc=4, fluechtig=0.2, belastung=5, eigenheit='leuchten')
zutat('schleim', 'Schleim', 'Slime', 'minecraft:slime_ball', 'wild', 's0.4 a0.4', ebc=3, belastung=6, eigenheit='klebrig')
zutat('brauner_pilz', 'Brauner Pilz', 'Brown Mushroom', 'minecraft:brown_mushroom', 'gemuese', 'm0.5 w0.6', 'minecraft:brown_mushroom', ebc=14, belastung=2)
zutat('fliegenpilz', 'Roter Pilz', 'Red Mushroom', 'minecraft:red_mushroom', 'wild', 'w0.7 s0.2', 'minecraft:red_mushroom', ebc=10, belastung=5, eigenheit='pilz')
zutat('shiitake', 'Shiitake', 'Shiitake', 'natures_spirit:shiitake_mushroom', 'gemuese', 'w1.0 m0.4', 'natures_spirit:shiitake_mushroom', ebc=16, belastung=2)
zutat('seetang', 'Seetang', 'Kelp', 'minecraft:kelp minecraft:dried_kelp', 'wild', 'w0.6 a0.4', 'minecraft:kelp minecraft:kelp_plant', ebc=8, belastung=3, eigenheit='meer')
zutat('fremdhonig', 'Fremdhonig', 'Strange Honey', 'fremde:fremdhonig', 'honig', 's0.9 l1.2', klasse=2, zucker=2.0, ebc=10, fluechtig=0.6, belastung=1)
zutat('dornenbluete', 'Dornenblüte', 'Thorn Blossom', 'fremde:dornenbluete', 'kraut', 'l1.4 w0.4', bitter=2, fluechtig=0.7, belastung=1)
zutat('silbermoos', 'Silbermoos', 'Silver Moss', 'fremde:silbermoos', 'kraut', 'w0.9 l0.4 a0.2', bitter=4, belastung=1)
zutat('sporenbeutel', 'Sporenbeutel', 'Spore Sac', 'fremde:sporenbeutel', 'wild', 'w0.9 m0.4', ebc=12, belastung=5, eigenheit='pilz')
zutat('sternstaub', 'Sternstaub', 'Stardust', 'fremde:sternstaub', 'wild', 'l0.9 s0.4', ebc=3, belastung=4, eigenheit='leuchten')
# Materialien aus "Wesen der Fremde": Die Eigenheit entspricht dem Getraenk, das die Fremde selbst daraus braut
zutat('glutschleim', 'Glutschleim', 'Ember Slime', 'fremde:glutschleim', 'wild', 'k1.0 s0.4', ebc=18, fluechtig=0.1, belastung=5, eigenheit='waerme')
zutat('frostessenz', 'Frostessenz', 'Frost Essence', 'fremde:frostessenz', 'wild', 'a0.8 l0.5', ebc=1, fluechtig=0.7, belastung=5, eigenheit='frost')
zutat('wolkenflaum', 'Wolkenflaum', 'Cloud Down', 'fremde:wolkenflaum', 'wild', 's0.7 l0.5', ebc=1, fluechtig=0.7, belastung=4, eigenheit='wolke')
zutat('bernsteinsplitter', 'Bernsteinsplitter', 'Amber Shard', 'fremde:bernsteinsplitter', 'wild', 'w0.7 r0.5', ebc=22, fluechtig=0.1, belastung=4, eigenheit='bernstein')
zutat('mondsplitter', 'Mondsplitter', 'Moon Shard', 'fremde:mondsplitter', 'wild', 'l0.8 b0.4', bitter=2, ebc=1, fluechtig=0.3, belastung=5, eigenheit='mond')
zutat('glimmsporen', 'Glimmsporen', 'Glimmer Spores', 'fremde:glimmsporen', 'wild', 'w0.6 l0.5', 'fremde:glimmsporen', ebc=4, belastung=4, eigenheit='leuchten')
zutat('tatzelwurmschuppe', 'Tatzelwurmschuppe', 'Tatzelwurm Scale', 'fremde:tatzelwurmschuppe', 'wild', 'b0.6 w0.6', bitter=6, ebc=12, fluechtig=0.1, belastung=5, eigenheit='theriak')
zutat('gelbes_tuch', 'Gelbes Tuch', 'Yellow Cloth', 'fremde:gelbes_tuch', 'wild', 'b0.8 l0.7', bitter=6, ebc=6, fluechtig=0.4, belastung=6, eigenheit='gelb')

for n, de, en, tag, a in (('eiche', 'Eichenholz', 'Oak Wood', '#minecraft:oak_logs', 's0.6 w0.4'), ('birke', 'Birkenholz', 'Birch Wood', '#minecraft:birch_logs meadow:alpine_birch_log', 'l0.6 s0.3'),
                          ('fichte', 'Fichtenholz', 'Spruce Wood', '#minecraft:spruce_logs', 'w0.9 b0.2'), ('tropen', 'Tropenholz', 'Jungle Wood', '#minecraft:jungle_logs natures_spirit:coconut_log', 'f0.5 s0.5'),
                          ('akazie', 'Akazienholz', 'Acacia Wood', '#minecraft:acacia_logs', 'w0.5 k0.5'), ('schwarzeiche', 'Schwarzeichenholz', 'Dark Oak Wood', '#minecraft:dark_oak_logs', 'r0.6 m0.5'),
                          ('mangrove', 'Mangrovenholz', 'Mangrove Wood', '#minecraft:mangrove_logs', 'k0.6 a0.4'), ('kirsche', 'Kirschholz', 'Cherry Wood', '#minecraft:cherry_logs vinery:dark_cherry_log', 'f0.8 s0.3'),
                          ('apfel', 'Apfelholz', 'Apple Wood', 'vinery:apple_log', 'f0.7 a0.3'), ('karmesin', 'Karmesinholz', 'Crimson Wood', '#minecraft:crimson_stems', 'w1.1 r0.2'),
                          ('wirr', 'Wirrholz', 'Warped Wood', '#minecraft:warped_stems', 'l0.7 a0.5')):
    zutat('holz_' + n, de, en, tag, 'holz', a, fluechtig=0)

# ---------------------------------------------------------------------------------------------------------------- Hefen
HEFEN = {}


def hefe(name, de, en, fenster, vergaerung, grenze, tage, reifung, a, farbe, fund=None, gegenstand=None):
    h = {'min_temperatur': fenster[0], 'max_temperatur': fenster[1], 'vergaerung': vergaerung, 'alkoholgrenze': grenze, 'tage': tage, 'reifung': reifung, 'aromen': aromen(a), 'farbe': farbe}
    if gegenstand:
        h['gegenstand'] = gegenstand
    if fund:
        t, hoehle, naehe, gewicht = fund
        h['fund'] = {'min_temperatur': t[0], 'max_temperatur': t[1], 'gewicht': gewicht, 'naehe': naehe}
        if hoehle is not None:
            h['fund']['hoehle'] = hoehle
    HEFEN[name] = h
    DE['hefe.brewmaster.' + name], EN['hefe.brewmaster.' + name] = de, en


# Reben und Weinregale von Vinery: Dort sitzt die Weinhefe
REBEN = ['botanik:rebe'] + ['vinery:' + b + '_grape_bush_' + f for b in ('taiga', 'savanna', 'jungle') for f in ('red', 'white')] + ['vinery:red_grape_bush', 'vinery:white_grape_bush', 'vinery:grapevine_stem', 'vinery:red_grapevine',
         'vinery:white_vine', 'vinery:fermentation_barrel', 'vinery:apple_press'] + ['vinery:' + h + '_wine_rack_' + g for h in (
    'oak', 'spruce', 'birch', 'dark_oak', 'acacia', 'jungle', 'mangrove', 'cherry', 'dark_cherry', 'bamboo') for g in ('small', 'mid', 'big')]

hefe('backhefe', 'Backhefe', "Baker's Yeast", (20, 30), 0.72, 5.5, 1.0, 0.9, 'm0.8 w0.6', 0xE8D9B0, gegenstand='farm_and_charm:yeast')
hefe('obergaerig', 'Obergärige Hefe', 'Ale Yeast', (15, 22), 0.80, 9.0, 1.0, 1.0, 'f2.0 s0.4', 0xE0B060, ((6, 24), False, [], 10))
hefe('untergaerig', 'Untergärige Hefe', 'Lager Yeast', (7, 13), 0.82, 8.5, 2.0, 1.3, 'm0.8', 0xD8E0C0, ((-50, 13), True, [], 20))
hefe('weizenhefe', 'Weizenhefe', 'Wheat Beer Yeast', (18, 24), 0.78, 8.0, 0.9, 0.8, 'f2.6 w2.2', 0xF0D880, ((8, 30), None, ['minecraft:wheat', 'minecraft:hay_block', 'botanik:getreide'], 25))
hefe('klosterhefe', 'Klosterhefe', 'Abbey Yeast', (20, 28), 0.88, 13.0, 1.4, 1.5, 'w3.0 f1.6', 0xC89858, ((2, 34), None, ['minecraft:lectern', 'minecraft:bell', 'minecraft:chiseled_bookshelf'], 30))
hefe('kveik', 'Kveik', 'Kveik', (30, 40), 0.80, 11.0, 0.4, 0.8, 'f3.4 a0.3', 0xE88A48, ((27, 60), None, [], 20))
hefe('wildhefe', 'Wildhefe', 'Wild Yeast', (15, 25), 0.95, 11.0, 2.5, 2.2, 'w2.0 a1.6 f0.8', 0xB8A070, ((2, 34), None, ['minecraft:sweet_berry_bush', 'minecraft:cherry_leaves', 'minecraft:bee_nest', 'minecraft:beehive', 'botanik:strauch', 'botanik:wild_holunder', 'vinery:apple_leaves', 'vinery:dark_cherry_leaves', 'vinery:red_grape_bush', 'vinery:white_grape_bush'], 25))
hefe('milchsaeure', 'Milchsäurekultur', 'Lactic Culture', (30, 40), 0.10, 0.5, 1.5, 1.0, 'a16.0', 0xF4F4F0, ((10, 60), None, ['minecraft:composter', 'minecraft:cauldron', 'meadow:wooden_cauldron'], 30))

hefe('weinhefe', 'Weinhefe', 'Wine Yeast', (12, 24), 0.97, 14.0, 1.8, 1.2, 'f1.4 l0.4', 0xC86A78, ((2, 34), None, REBEN, 40))
hefe('sekthefe', 'Sekthefe', 'Sparkling Wine Yeast', (10, 18), 1.0, 17.0, 2.4, 1.6, 'm0.5 a0.3', 0xE8E0B8, ((-50, 14), True, ['minecraft:calcite', 'minecraft:dripstone_block', 'minecraft:pointed_dripstone'], 45))
hefe('methefe', 'Methefe', 'Mead Yeast', (16, 24), 0.96, 15.0, 3.0, 1.4, 'l1.8 w0.4', 0xE8B040, ((4, 34), None, ['minecraft:bee_nest', 'minecraft:beehive'], 35))

# ---------------------------------------------------------------------------------------------------------------- Stile
STILE = {}


def stil(name, de, en, prio, hefen='', leit='', quellen='', ohne='', haupt='', arten='bier', **werte):
    def namen(text):
        return [q if '/' in q[:7] else ('botanik:sorte/' if q in BRAUPROFILE else 'brewmaster:zutat/') + q for q in text.split()]

    s = {'prioritaet': prio}
    if werte:
        s['werte'] = {AROMA.get(k, k): list(v) for k, v in werte.items()}
    for k, v in (('hefen', ['brewmaster:' + h for h in hefen.split()]), ('leit', [AROMA[x] for x in leit]), ('quellen', namen(quellen)),
                 ('ohne', ohne.split()), ('haupt', namen(haupt)), ('arten', [] if arten == 'bier' else arten.split())):
        if v:
            s[k] = v
    STILE[name] = s
    DE['stil.brewmaster.' + name], EN['stil.brewmaster.' + name] = de, en


OBER = 'obergaerig kveik'
STARK, IMMER = (6.5, 30), (0, 500)
stil('leichtbier', 'Leichtbier', 'Light Beer', 1, alkohol=(0.5, 3))
stil('alkoholfrei', 'Alkoholfreies Bier', 'Alcohol-Free Beer', 40, alkohol=(0, 0.5))
stil('helles', 'Helles', 'Pale Lager', 4, 'untergaerig', alkohol=(3, 6.5), ebc=(0, 14), bitter=(0, 24))
stil('pils', 'Pils', 'Pilsner', 5, 'untergaerig', alkohol=(3, 6.5), ebc=(0, 14), bitter=(24, 70))
stil('maerzen', 'Märzen', 'Märzen', 4, 'untergaerig', alkohol=(3, 6.5), ebc=(14, 36))
stil('dunkles', 'Dunkles', 'Dark Lager', 4, 'untergaerig', alkohol=(3, 6.5), ebc=(36, 80))
stil('schwarzbier', 'Schwarzbier', 'Black Lager', 5, 'untergaerig', alkohol=(3, 6.5), ebc=(80, 250))
stil('bock', 'Bock', 'Bock', 6, 'untergaerig', alkohol=(6.5, 8))
stil('doppelbock', 'Doppelbock', 'Doppelbock', 7, 'untergaerig', alkohol=(8, 30))
stil('weissbier', 'Weißbier', 'Wheat Beer', 8, 'weizenhefe', quellen='weizen dinkel hartweizen', ebc=(0, 22))
stil('dunkelweizen', 'Dunkelweizen', 'Dark Wheat Beer', 8, 'weizenhefe', quellen='weizen dinkel hartweizen', ebc=(22, 250))
stil('weizenbock', 'Weizenbock', 'Wheat Bock', 9, 'weizenhefe', quellen='weizen dinkel hartweizen', alkohol=STARK)
stil('roggenbier', 'Roggenbier', 'Rye Beer', 9, quellen='roggen', w=(20, 100))
stil('berliner_weisse', 'Berliner Weiße', 'Berliner Weisse', 14, 'milchsaeure', 'a', alkohol=(0.5, 5))
stil('gose', 'Gose', 'Gose', 16, 'milchsaeure', quellen='koriander seetang')
stil('sauerbier', 'Sauerbier', 'Sour Beer', 10, leit='a')
stil('lambic', 'Lambic', 'Lambic', 15, 'wildhefe', 'aw', quellen='weizen')
stil('kriek', 'Fruchtlambic', 'Fruit Lambic', 17, 'wildhefe', quellen='gruppe/beere gruppe/frucht gruppe/traube')
stil('brett', 'Brett-Ale', 'Brett Ale', 7, 'wildhefe')
stil('pale_ale', 'Pale Ale', 'Pale Ale', 4, OBER, alkohol=(3, 6.5), ebc=(0, 28), bitter=(18, 45))
stil('goldales', 'Golden Ale', 'Golden Ale', 3, OBER, alkohol=(3, 6.5), ebc=(0, 28), bitter=(0, 18))
stil('ipa', 'IPA', 'IPA', 8, OBER, 'bfl', alkohol=(4.5, 8.5), bitter=(45, 400), ebc=(0, 40))
stil('doppel_ipa', 'Doppel-IPA', 'Double IPA', 9, OBER, 'bfl', alkohol=(8.5, 30), bitter=(45, 400), ebc=(0, 50))
stil('schwarzes_ipa', 'Schwarzes IPA', 'Black IPA', 9, OBER, bitter=(45, 400), ebc=(70, 250), alkohol=(4.5, 30))
stil('brown_ale', 'Brown Ale', 'Brown Ale', 4, OBER, alkohol=(3, 6.5), ebc=(28, 70))
stil('porter', 'Porter', 'Porter', 6, OBER + ' backhefe', 'msr', ebc=(50, 250), alkohol=(3, 8))
stil('stout', 'Stout', 'Stout', 8, OBER + ' backhefe', 'r', ebc=(60, 250))
stil('haferstout', 'Haferstout', 'Oatmeal Stout', 9, OBER + ' backhefe', 'r', 'hafer nackthafer', ebc=(60, 250))
stil('kaffeestout', 'Kaffee-Stout', 'Coffee Stout', 11, leit='r', quellen='kaffee')
stil('schokostout', 'Schokoladen-Stout', 'Chocolate Stout', 11, leit='r', quellen='kakao')
stil('imperial_stout', 'Imperial Stout', 'Imperial Stout', 12, leit='r', alkohol=(8, 30), ebc=(80, 250))
stil('gerstenwein', 'Gerstenwein', 'Barleywine', 9, 'obergaerig klosterhefe', 'ms', alkohol=(9, 30))
stil('dubbel', 'Dubbel', 'Dubbel', 7, 'klosterhefe', ebc=(26, 250), alkohol=(5, 9))
stil('tripel', 'Tripel', 'Tripel', 7, 'klosterhefe', ebc=(0, 26), alkohol=(7, 11))
stil('quadrupel', 'Quadrupel', 'Quadrupel', 8, 'klosterhefe', ebc=(26, 250), alkohol=(9, 30))
stil('klosterbier', 'Klosterbier', 'Abbey Beer', 5, 'klosterhefe')
stil('kveikbier', 'Norwegisches Farmbier', 'Norwegian Farmhouse Ale', 3, 'kveik')
stil('hausbier', 'Hausbier', 'Home Brew', 1, 'backhefe')
stil('rauchbier', 'Rauchbier', 'Smoked Beer', 13, leit='k')
stil('grutbier', 'Grutbier', 'Gruit', 12, quellen='gagel schafgarbe wacholder', ohne='gruppe/hopfen')
stil('ingwerbier', 'Ingwerbier', 'Ginger Beer', 11, leit='wsf', quellen='ingwer')
stil('kuerbisbier', 'Kürbisbier', 'Pumpkin Beer', 12, quellen='kuerbis butternuss')
stil('honigbier', 'Honigbier', 'Honey Beer', 11, quellen='gruppe/honig')
stil('fruchtbier', 'Fruchtbier', 'Fruit Beer', 10, leit='fa', quellen='gruppe/beere gruppe/frucht gruppe/traube')
stil('kraeuterbier', 'Kräuterbier', 'Herbal Beer', 6, leit='lw', quellen='gruppe/kraut')
stil('maibowle', 'Waldmeisterbier', 'Woodruff Beer', 11, leit='ls', quellen='waldmeister')
stil('lavendelbier', 'Lavendelbier', 'Lavender Beer', 11, leit='l', quellen='lavendel')
stil('emmerbier', 'Emmerbier', 'Emmer Beer', 7, quellen='emmer')
stil('dinkelbier', 'Dinkelbier', 'Spelt Beer', 6, quellen='dinkel')
stil('reisbier', 'Reisbier', 'Rice Beer', 6, quellen='reis klebreis')
stil('chicha', 'Chicha', 'Chicha', 6, 'wildhefe backhefe', quellen='mais')
stil('hirsebier', 'Hirsebier', 'Millet Beer', 6, quellen='hirse')
stil('nussbier', 'Nussbier', 'Nut Beer', 8, quellen='haselnuss', leit='msr')
stil('knoblauchbier', 'Knoblauchbier', 'Garlic Beer', 13, leit='w', quellen='knoblauch')
stil('pilzbier', 'Pilzbier', 'Mushroom Beer', 13, quellen='fliegenpilz brauner_pilz shiitake sporenbeutel')
stil('enderbraeu', 'Enderbräu', 'Ender Brew', 20, quellen='chorus')
stil('netherbraeu', 'Netherbräu', 'Nether Brew', 20, quellen='netherwarze netherpfeffer lohenstaub')
stil('sternenbraeu', 'Sternenbräu', 'Star Brew', 20, quellen='leuchtstein sternstaub')

# Wein: Farbe aus rot (unter 8 weiss, unter 40 rose), Suesse aus rest in Grad Plato (ab 4 suess)
WEISS, ROSE, ROT, SUESS = (0, 8), (8, 40), (40, 100), (4, 100)


def wein(*a, **k):
    stil(*a, arten='wein', **k)


def obstwein(*a, **k):
    stil(*a, arten='obstwein', **k)


wein('landwein', 'Landwein', 'Country Wine', 1)
wein('weisswein', 'Weißwein', 'White Wine', 3, 'weinhefe sekthefe', rot=WEISS)
wein('rose', 'Rosé', 'Rosé', 3, 'weinhefe sekthefe', rot=ROSE)
wein('rotwein', 'Rotwein', 'Red Wine', 3, 'weinhefe sekthefe', rot=ROT)
wein('naturwein', 'Naturwein', 'Natural Wine', 6, 'wildhefe')
wein('barrique', 'Barrique', 'Barrique', 7, 'weinhefe sekthefe', quellen='gruppe/holz', rot=ROT)
wein('auslese', 'Auslese', 'Late Harvest Wine', 8, rest=SUESS, rot=WEISS)
wein('suesswein', 'Süßwein', 'Dessert Wine', 7, rest=SUESS)
wein('likoerwein', 'Likörwein', 'Fortified Wine', 10, alkohol=(15, 30))
wein('gluehwein', 'Gewürzwein', 'Spiced Wine', 11, leit='wsfb', quellen='ingwer koriander wacholder', rot=ROT)
wein('maiwein', 'Maiwein', 'May Wine', 11, quellen='waldmeister', rot=WEISS)
# Lese: Anteil spaet oder gefroren gelesener Trauben. Eigene Rebsorten behalten dabei ihren Namen
SPAET, EIS = {'spaetlese': (60, 100)}, {'eiswein': (60, 100)}
wein('spaetlese', 'Spätlese', 'Spätlese', 8, **SPAET)
wein('eiswein', 'Eiswein', 'Ice Wine', 12, **EIS)
for n, de, en, eis_de in (('muskateller', 'Muskateller', 'Muscat', 'Muskateller-Eiswein'), ('riesling', 'Riesling', 'Riesling', 'Riesling-Eiswein'), ('spaetburgunder', 'Spätburgunder', 'Pinot Noir', 'Spätburgunder-Eiswein'),
                          ('dornfelder', 'Dornfelder', 'Dornfelder', 'Dornfelder-Eiswein'), ('traminer', 'Traminer', 'Traminer', 'Traminer-Eiswein'), ('mitternachtsrebe', 'Mitternachtswein', 'Midnight Wine', 'Mitternachts-Eiswein')):
    wein(n, de, en, 5, haupt=n)
    wein(n + '_spaetlese', de + ' Spätlese', en + ' Spätlese', 9, haupt=n, **SPAET)
    wein(n + '_eiswein', eis_de, en.replace(' Wine', '') + ' Ice Wine', 13, haupt=n, **EIS)
obstwein('hauswein', 'Hauswein', 'Homemade Fruit Wine', 1)
obstwein('apfelwein', 'Apfelwein', 'Apple Wine', 5, haupt='apfel')
obstwein('cidre', 'Cidre', 'Cider', 6, haupt='apfel', alkohol=(0.5, 7))
obstwein('kirschwein', 'Kirschwein', 'Cherry Wine', 5, haupt='kirsche')
obstwein('beerenwein', 'Beerenwein', 'Berry Wine', 4, haupt='gruppe/beere')
obstwein('erdbeerwein', 'Erdbeerwein', 'Strawberry Wine', 5, haupt='erdbeere')
obstwein('holunderwein', 'Holunderwein', 'Elder Wine', 5, haupt='holunder')
obstwein('leuchtbeerenwein', 'Leuchtbeerenwein', 'Glow Berry Wine', 5, haupt='leuchtbeere')
obstwein('melonenwein', 'Melonenwein', 'Melon Wine', 5, haupt='melone')
obstwein('ruebenwein', 'Rübenwein', 'Root Wine', 5, haupt='rote_bete ruebe wuestenruebe karotte')
obstwein('kuerbiswein', 'Kürbiswein', 'Pumpkin Wine', 5, haupt='kuerbis butternuss')
obstwein('zuckerwein', 'Zuckerwein', 'Sugar Wine', 7, haupt='gruppe/suess')


def met(*a, **k):
    stil(*a, arten='met', **k)


# Eine Handvoll Obst als Hefenahrung macht noch keinen Fruchtmet: Man muss sie schmecken
met('met', 'Met', 'Mead', 3)
met('trockener_met', 'Trockener Met', 'Dry Mead', 4, rest=(0, 0.9))
met('suessmet', 'Süßmet', 'Sweet Mead', 5, rest=SUESS)
met('skaldenmet', 'Skaldenmet', 'Skaldic Mead', 6, 'kveik')
met('fassmet', 'Fassmet', 'Oaked Mead', 7, quellen='gruppe/holz', w=(12, 100))
met('koenigsmet', 'Königsmet', 'Sack Mead', 8, alkohol=(14.5, 30))
met('melomel', 'Fruchtmet', 'Melomel', 9, quellen='gruppe/beere gruppe/frucht', f=(26, 100))
met('metheglin', 'Gewürzmet', 'Metheglin', 10, quellen='gruppe/kraut', w=(22, 100))
met('kraeutermet', 'Blütenmet', 'Blossom Mead', 10, leit='l', quellen='gruppe/kraut')
met('braggot', 'Braggot', 'Braggot', 10, quellen='gruppe/getreide', m=(24, 100))
met('pyment', 'Traubenmet', 'Pyment', 11, quellen='gruppe/traube', f=(22, 100))
met('cyser', 'Apfelmet', 'Cyser', 11, quellen='apfel', f=(22, 100))
met('bochet', 'Bochet', 'Bochet', 12, leit='rk')
ALLE_WEINE = 'wein obstwein met'
stil('enderwein', 'Enderwein', 'Ender Wine', 20, quellen='chorus', arten=ALLE_WEINE)
stil('netherwein', 'Netherwein', 'Nether Wine', 20, quellen='netherwarze netherpfeffer lohenstaub', arten=ALLE_WEINE)
stil('sternenwein', 'Sternenwein', 'Star Wine', 20, quellen='leuchtstein sternstaub', arten=ALLE_WEINE)



def sekt(name, de, en, prio, grund='', arten='wein', **werte):
    """Nach der Flaschengaerung. Die Flasche kennt nur noch ihre Werte und den Stil, der sie vorher war."""
    stil(name, de, en, prio, arten=arten, **werte)
    STILE[name]['perlt'] = True
    for g in grund.split():
        assert g in STILE, g
    if grund:
        STILE[name]['grund'] = ['brewmaster:' + g for g in grund.split()]


sekt('sekt', 'Sekt', 'Sparkling Wine', 1)
sekt('rosesekt', 'Rosé-Sekt', 'Sparkling Rosé', 3, rot=ROSE)
sekt('rotsekt', 'Roter Sekt', 'Sparkling Red', 3, rot=ROT)
sekt('rieslingsekt', 'Riesling-Sekt', 'Sparkling Riesling', 5, 'riesling riesling_spaetlese')
sekt('muskatsekt', 'Muskatsekt', 'Sparkling Muscat', 5, 'muskateller muskateller_spaetlese')
sekt('blanc_de_noirs', 'Blanc de Noirs', 'Blanc de Noirs', 6, 'spaetburgunder spaetburgunder_spaetlese', rot=WEISS)
sekt('eissekt', 'Eissekt', 'Sparkling Ice Wine', 7, 'eiswein ' + ' '.join(n for n in list(STILE) if n.endswith('_eiswein')))
sekt('cremant', 'Crémant', 'Crémant', 9, klar=(100, 100), tage=(8, 100))
sekt('petnat', 'Pét-Nat', 'Pét-Nat', 12, arten='wein obstwein', klar=(0, 0), tage=(0, 3), druck=(0, 4))
sekt('fruchtsekt', 'Obstschaumwein', 'Sparkling Fruit Wine', 1, arten='obstwein')
sekt('perlcidre', 'Cidre bouché', 'Sparkling Cider', 4, 'apfelwein cidre', arten='obstwein')
sekt('beerensekt', 'Beerensekt', 'Sparkling Berry Wine', 4, 'kirschwein beerenwein erdbeerwein holunderwein leuchtbeerenwein', arten='obstwein')
sekt('perlmet', 'Perlmet', 'Sparkling Mead', 1, arten='met')
sekt('bluetenperle', 'Blütenperle', 'Blossom Sparkler', 4, arten='met', leit='l')
sekt('endersekt', 'Endersekt', 'Ender Sparkler', 20, 'enderwein', arten=ALLE_WEINE)
sekt('nethersekt', 'Nethersekt', 'Nether Sparkler', 20, 'netherwein', arten=ALLE_WEINE)
sekt('sternensekt', 'Sternensekt', 'Star Sparkler', 20, 'sternenwein', arten=ALLE_WEINE)


def schnaps(name, de, en, prio, basis='', **k):
    """Gebrannt. basis sagt, woraus: bier (Getreide), wein, obstwein, met."""
    stil(name, de, en, prio, arten='schnaps', **k)
    if basis:
        STILE[name]['basis'] = basis.split()


FASS, LIKOER, KLAR = 'gruppe/holz', (8, 100), 'gruppe/holz gruppe/kraut gruppe/hopfen'
schnaps('korn', 'Korn', 'Grain Spirit', 1, 'bier')
schnaps('traubenbrand', 'Traubenbrand', 'Grape Spirit', 1, 'wein')
schnaps('obstbrand', 'Obstbrand', 'Fruit Brandy', 1, 'obstwein')
schnaps('honigbrand', 'Honigbrand', 'Honey Spirit', 1, 'met')
schnaps('weizenkorn', 'Weizenkorn', 'Wheat Spirit', 3, 'bier', haupt='weizen dinkel hartweizen')
schnaps('reisbrand', 'Reisbrand', 'Rice Spirit', 4, 'bier', haupt='reis klebreis')
schnaps('bierbrand', 'Bierbrand', 'Beer Spirit', 2, 'bier', quellen='gruppe/hopfen')
schnaps('wodka', 'Wodka', 'Vodka', 5, 'bier', durchgaenge=(3, 3), ohne=KLAR)
schnaps('kartoffelbrand', 'Kartoffelbrand', 'Potato Spirit', 6, haupt='kartoffel suesskartoffel')
schnaps('kirschwasser', 'Kirschwasser', 'Cherry Brandy', 6, 'obstwein', haupt='kirsche')
schnaps('apfelbrand', 'Apfelbrand', 'Apple Brandy', 6, 'obstwein', haupt='apfel')
schnaps('beerenbrand', 'Beerenbrand', 'Berry Brandy', 5, 'obstwein', haupt='gruppe/beere')
schnaps('holunderbrand', 'Holunderbrand', 'Elder Brandy', 6, 'obstwein', haupt='holunder')
schnaps('ruebenbrand', 'Rübenbrand', 'Root Spirit', 6, 'obstwein', haupt='rote_bete ruebe wuestenruebe karotte')
schnaps('rum', 'Weißer Rum', 'White Rum', 7, 'obstwein', haupt='gruppe/suess')
# Im Fass gereift
schnaps('whisky', 'Whisky', 'Whisky', 8, 'bier', quellen=FASS)
schnaps('maiswhisky', 'Maiswhisky', 'Corn Whisky', 9, 'bier', quellen=FASS, haupt='mais')
schnaps('roggenwhisky', 'Roggenwhisky', 'Rye Whisky', 9, 'bier', quellen=FASS, haupt='roggen')
schnaps('rauchwhisky', 'Rauchwhisky', 'Smoky Whisky', 10, 'bier', quellen=FASS, leit='k')
schnaps('weinbrand', 'Weinbrand', 'Brandy', 8, 'wein', quellen=FASS)
schnaps('fassobstler', 'Fassobstler', 'Oaked Fruit Brandy', 8, 'obstwein', quellen=FASS)
schnaps('fassapfelbrand', 'Alter Apfelbrand', 'Aged Apple Brandy', 9, 'obstwein', quellen=FASS, haupt='apfel')
schnaps('dunkler_rum', 'Dunkler Rum', 'Dark Rum', 9, 'obstwein', quellen=FASS, haupt='gruppe/suess')
schnaps('fasshonigbrand', 'Alter Honigbrand', 'Aged Honey Spirit', 8, 'met', quellen=FASS)
# Mit Kraeutern aus dem Aromakorb
schnaps('kraeutergeist', 'Kräutergeist', 'Herbal Spirit', 10, quellen='gruppe/kraut', leit='lwas')
schnaps('hopfengeist', 'Hopfengeist', 'Hop Spirit', 10, quellen='gruppe/hopfen', leit='lfbw')
schnaps('gin', 'Gin', 'Gin', 12, quellen='wacholder', leit='wlfa')
schnaps('ingwergeist', 'Ingwergeist', 'Ginger Spirit', 11, quellen='ingwer', leit='wsf')
schnaps('magenbitter', 'Magenbitter', 'Bitters', 14, leit='b')
# Mit Zucker, Honig oder Obst nach dem Brennen
schnaps('likoer', 'Likör', 'Liqueur', 13, rest=LIKOER)
schnaps('fruchtlikoer', 'Fruchtlikör', 'Fruit Liqueur', 14, quellen='gruppe/beere gruppe/frucht gruppe/traube', leit='fas', rest=LIKOER)
schnaps('kraeuterlikoer', 'Kräuterlikör', 'Herbal Liqueur', 15, quellen='gruppe/kraut', leit='lwsb', rest=LIKOER)
schnaps('honiglikoer', 'Bärenfang', 'Honey Liqueur', 15, 'met', leit='sl', rest=LIKOER)
schnaps('kaffeelikoer', 'Kaffeelikör', 'Coffee Liqueur', 16, quellen='kaffee', rest=LIKOER)
schnaps('schokolikoer', 'Schokoladenlikör', 'Chocolate Liqueur', 16, quellen='kakao', rest=LIKOER)
schnaps('enderbrand', 'Enderbrand', 'Ender Spirit', 20, quellen='chorus')
schnaps('netherbrand', 'Netherbrand', 'Nether Spirit', 20, quellen='netherwarze netherpfeffer lohenstaub')
schnaps('sternenbrand', 'Sternenbrand', 'Star Spirit', 20, quellen='leuchtstein sternstaub')

# ---------------------------------------------------------------------------------------------------------------- Wirkungen
WIRKUNGEN = {}


def wirkung(name, *effekte, art='bier', **bedingung):
    WIRKUNGEN[art + '/' + name] = {**({} if art == 'bier' else {'art': art}), **bedingung, 'effekte': [{'effekt': e, 'hoechststufe': s, 'dauer': d} for e, s, d in effekte]}


for a, e, s in (('malzig', 'farm_and_charm:sustenance', 2), ('suess', 'farm_and_charm:satiation', 2), ('bitter', 'brewery:stoutheart', 2), ('roestig', 'brewery:mining', 2), ('rauchig', 'minecraft:fire_resistance', 0),
                ('fruchtig', 'brewery:pintcharisma', 2), ('blumig', 'brewery:snowwhite', 2), ('wuerzig', 'brewery:repulsion', 2), ('sauer', 'farm_and_charm:rested', 2)):
    wirkung(a, (e, s, 1.0), aroma=a)
# Wein staerkt den Koerper, statt wie Bier bei der Arbeit zu helfen. 0 = nur Stufe I, wo eine hoehere nichts bringt oder zu stark waere
for a, e, s in (('malzig', 'farm_and_charm:sustenance', 2), ('suess', 'vinery:health_effect', 1), ('bitter', 'vinery:armor_effect', 1), ('roestig', 'vinery:resistance_effect', 1), ('rauchig', 'minecraft:night_vision', 0),
                ('fruchtig', 'vinery:luck_effect', 1), ('blumig', 'vinery:experience_effect', 1), ('wuerzig', 'vinery:climbing_effect', 0), ('sauer', 'vinery:water_walker', 0)):
    for art in ('wein', 'obstwein'):
        wirkung(a, (e, s, 1.0), art=art, aroma=a)
# Met ist der Trunk fuer unterwegs. Die Effekte von Herbal Brews taugen nicht: Wild und Balance sind zu stark, Glueck bleibt nach dem Ablauf haengen
for a, e, s in (('malzig', 'farm_and_charm:satiation', 2), ('suess', 'minecraft:speed', 0), ('bitter', 'minecraft:water_breathing', 0), ('roestig', 'minecraft:fire_resistance', 0), ('rauchig', 'minecraft:fire_resistance', 0),
                ('fruchtig', 'minecraft:jump_boost', 1), ('blumig', 'brewmaster:bienenfreund', 1), ('wuerzig', 'brewery:pacify', 0), ('sauer', 'minecraft:dolphins_grace', 0)):
    wirkung(a, (e, s, 1.0), art='met', aroma=a)
# Schnaps ist der Mutmacher. Aus der Brewery passt wenig: Verbrennung zuendet auch Dorfbewohner und Tiere an, Heilende Beruehrung nimmt dem Schlag die Kraft
for a, e, s in (('malzig', 'minecraft:strength', 0), ('suess', 'minecraft:absorption', 1), ('bitter', 'brewmaster:magenputzer', 0), ('roestig', 'minecraft:resistance', 0), ('rauchig', 'minecraft:invisibility', 0),
                ('fruchtig', 'minecraft:hero_of_the_village', 0), ('blumig', 'minecraft:slow_falling', 0), ('wuerzig', 'minecraft:haste', 1), ('sauer', 'minecraft:regeneration', 0)):
    wirkung(a, (e, s, 0.25 if a == 'sauer' else 1.0), art='schnaps', aroma=a)
for q, effekte in {'chorus': [('brewmaster:sprunghaft', 0, 0.5)], 'leuchten': [('minecraft:night_vision', 0, 1.0), ('minecraft:glowing', 0, 1.0)],
                   'scharf': [('brewmaster:feuerzunge', 0, 0.4), ('minecraft:hunger', 0, 0.15)], 'klebrig': [('minecraft:jump_boost', 1, 0.6), ('minecraft:slowness', 0, 0.6)],
                   'glut': [('minecraft:speed', 0, 0.6), ('minecraft:hunger', 0, 0.3)], 'nether': [('minecraft:absorption', 0, 0.6), ('minecraft:slowness', 0, 0.6)],
                   'meer': [('minecraft:water_breathing', 0, 0.6), ('minecraft:mining_fatigue', 0, 0.3)], 'pilz': [('minecraft:slow_falling', 0, 0.4), ('minecraft:nausea', 0, 0.05)],
                   # Zutaten der Fremde, daher duerfen auch ihre Wirkungen vorkommen. Der Gelbe Rausch bringt seinen Preis (Entrueckung) selbst mit
                   'waerme': [('fremde:kaelteschutz', 0, 1.0), ('minecraft:hunger', 0, 0.2)], 'frost': [('fremde:hitzeschutz', 0, 1.0), ('minecraft:slowness', 0, 0.2)],
                   'wolke': [('minecraft:slow_falling', 0, 1.0), ('minecraft:weakness', 0, 0.4)], 'bernstein': [('brewery:mining', 0, 1.0), ('minecraft:slowness', 0, 0.3)],
                   'mond': [('fremde:mondsegen', 0, 0.6), ('minecraft:glowing', 0, 1.0)], 'theriak': [('fremde:giftfest', 0, 1.0), ('minecraft:nausea', 0, 0.05)],
                   'gelb': [('fremde:gelber_rausch', 0, 0.5)]}.items():
    for art in ('bier', 'wein', 'obstwein', 'met', 'schnaps'):
        wirkung('eigenheit_' + q, *effekte, art=art, eigenheit=q)

# Kohlensaeure: kurz Partystarter, bunte Funken bei jedem Treffer, ohne Schaden
for art in ('wein', 'obstwein', 'met'):
    wirkung('perlage', ('brewery:partystarter', 0, 0.4), art=art, eigenheit='perlage')

def opt(eintraege):
    return [e if e.lstrip('#').startswith(('minecraft:', 'brewmaster:', 'botanik:')) else {'id': e, 'required': False} for e in eintraege]


def tag(pfad, eintraege, ns='brewmaster'):
    schreibe(os.path.join(RES, 'data', ns, 'tags', pfad + '.json'), {'values': opt(eintraege)})


# ---------------------------------------------------------------------------------------------------------------- Tags und Rezepte
def tags():
    tag('block/waermequellen', ['minecraft:campfire', 'minecraft:soul_campfire', 'minecraft:fire', 'minecraft:soul_fire', 'minecraft:lava', 'minecraft:magma_block', 'minecraft:furnace', 'minecraft:smoker', 'minecraft:blast_furnace',
                                'farm_and_charm:stove', 'brewery:brew_oven', 'herbalbrews:stove', '#farmersdelight:heat_sources', '#farm_and_charm:allows_cooking'])
    tag('item/rauchholz', ['#minecraft:logs', '#minecraft:planks', '#minecraft:wooden_slabs', '#minecraft:wooden_stairs', '#minecraft:saplings', 'minecraft:stick', 'minecraft:bamboo'])
    tag('block/mineable/axe', ['brewmaster:' + x for x in ('malztenne', 'maischbottich', 'gaerbottich', 'reifefass', 'kelter', 'ruettelpult', 'bier', 'gross_maischbottich', 'gross_gaerbottich', 'gross_reifefass', 'gross_kelter', 'welle', 'getriebe', 'wasserrad')], 'minecraft')
    tag('block/mineable/pickaxe', ['brewmaster:' + x for x in ('darre', 'sudkessel', 'gross_sudkessel', 'brennblase', 'gross_brennblase', 'kesselblech', 'rohr', 'ventil', 'pumpe', 'stirlingmotor')], 'minecraft')
    tag('item/drinks', ['brewmaster:bier', 'brewmaster:flasche', 'brewmaster:schnaps'], 'c')
    # Geduckt mit leerer Hand hat hier eine eigene Bedeutung, Carry On wuerde den Block sonst aufheben
    # Braugeraete zaehlen in "Wesen der Fremde" als Zivilisation, Kategorie Werkstatt. Ein grosses Geraet besteht aus 27 Bloecken, deshalb der niedrige Deckel
    klein = ('malztenne', 'darre', 'maischbottich', 'sudkessel', 'gaerbottich', 'reifefass', 'kelter', 'brennblase', 'ruettelpult')
    gross = ('maischbottich', 'sudkessel', 'gaerbottich', 'reifefass', 'kelter', 'brennblase')
    for n, bloecke, gewicht, deckel in (('brauerei', ['brewmaster:' + x for x in klein], 3, 8), ('grosse_brauerei', ['brewmaster:gross_' + x for x in gross], 6, 3)):
        schreibe(f'{DATEN}/fremde/zivilisation/{n}.json', {'bloecke': bloecke, 'gewicht': gewicht, 'kategorie': 'werkstatt', 'deckel_pro_chunk': deckel})
    tag('block/block_blacklist', ['brewmaster:ruettelpult', 'brewmaster:pumpe'], 'carryon')
    # Damit passen unsere Flaschen in die Weinregale von Vinery
    tag('item/small_bottle', ['brewmaster:flasche'], 'vinery')
    for name, farbe in (('rot', 'red'), ('weiss', 'white')):
        tag('item/saft/' + name, ['vinery:' + b + farbe + '_grapejuice' for b in ('',)] + ['vinery:' + farbe + '_' + b + '_grapejuice' for b in ('taiga', 'savanna', 'jungle')])
    tag('item/saft/apfel', ['vinery:apple_juice'])
    schreibe(os.path.join(RES, 'data', 'neoforge', 'data_maps', 'item', 'compostables.json'), {'values': {'brewmaster:' + i: {'chance': c} for i, c in (('gruenmalz', 0.65), ('malz', 0.65), ('roestgut', 0.5))}})


def rezepte():
    def form(name, muster, zutaten, zahl=1, art='misc'):
        schreibe(f'{DATEN}/recipe/{name}.json', {'type': 'minecraft:crafting_shaped', 'category': art, 'pattern': muster, 'key': {k: ({'tag': v[1:]} if v[0] == '#' else {'item': v}) for k, v in zutaten.items()},
                                                 'result': {'id': 'brewmaster:' + name, 'count': zahl}})

    def lose(name, zutaten, zahl=1):
        schreibe(f'{DATEN}/recipe/{name}.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'tag': v[1:]} if v[0] == '#' else {'item': v} for v in zutaten],
                                                 'result': {'id': 'brewmaster:' + name, 'count': zahl}})
    form('malztenne', ['SWS', 'PPP'], {'S': '#minecraft:wooden_slabs', 'W': '#minecraft:wool', 'P': '#minecraft:planks'})
    form('darre', ['BIB', 'BFB', 'BBB'], {'B': 'minecraft:bricks', 'I': 'minecraft:iron_bars', 'F': 'minecraft:furnace'})
    form('maischbottich', ['PCP', 'PWP', 'IPI'], {'P': '#minecraft:planks', 'C': '#c:ingots/copper', 'W': 'minecraft:water_bucket', 'I': '#c:ingots/iron'})
    form('sudkessel', ['C C', 'CKC', 'CCC'], {'C': '#c:ingots/copper', 'K': 'minecraft:cauldron'})
    form('gaerbottich', ['PSP', 'PYP', 'IPI'], {'P': '#minecraft:planks', 'S': '#minecraft:wooden_slabs', 'Y': 'farm_and_charm:yeast', 'I': '#c:ingots/iron'})
    form('reifefass', ['PIP', 'PBP', 'PIP'], {'P': '#minecraft:planks', 'B': 'minecraft:barrel', 'I': '#c:ingots/iron'})
    form('kelter', ['SDS', 'PIP', 'PIP'], {'S': '#minecraft:wooden_slabs', 'D': 'minecraft:piston', 'P': '#minecraft:planks', 'I': '#c:ingots/iron'})
    form('brennblase', ['CGC', 'CKC', 'BCB'], {'C': '#c:ingots/copper', 'G': 'minecraft:glass_bottle', 'K': 'minecraft:cauldron', 'B': 'minecraft:copper_block'})
    form('schnapsflasche', [' P ', 'G G', ' G '], {'P': '#minecraft:planks', 'G': '#c:glass_panes'}, 4)
    form('ruettelpult', ['PWP', 'PSP', 'PSP'], {'P': '#minecraft:planks', 'W': 'brewmaster:welle', 'S': '#c:rods/wooden'})
    form('sudkanne', [' I ', 'CBC', 'CCC'], {'C': '#c:ingots/copper', 'I': '#c:ingots/iron', 'B': 'minecraft:bucket'})
    form('kuehlaufsatz', ['CEC', 'E E', 'CEC'], {'C': '#c:ingots/copper', 'E': 'minecraft:ice'})
    form('heizaufsatz', ['CMC', 'M M', 'CMC'], {'C': '#c:ingots/copper', 'M': 'minecraft:magma_block'})
    form('kesselblech', ['CCC', 'CIC', 'CCC'], {'C': '#c:ingots/copper', 'I': '#c:ingots/iron'}, 9, 'building')
    form('rohr', ['CCC', 'G G', 'CCC'], {'C': '#c:ingots/copper', 'G': '#c:glass_panes'}, 12)
    form('ventil', [' R ', 'OIO'], {'R': '#c:dyes/red', 'O': 'brewmaster:rohr', 'I': '#c:ingots/iron'}, 2)
    form('pumpe', ['CPC', 'ORO', 'CWC'], {'C': '#c:ingots/copper', 'P': 'minecraft:piston', 'O': 'brewmaster:rohr', 'R': '#c:dusts/redstone', 'W': 'brewmaster:welle'})
    form('welle', ['L', 'I', 'L'], {'L': '#minecraft:logs', 'I': '#c:nuggets/iron'}, 6)
    form('getriebe', ['PWP', 'WIW', 'PWP'], {'P': '#minecraft:planks', 'W': 'brewmaster:welle', 'I': '#c:ingots/iron'}, 2)
    form('wasserrad', ['PSP', 'SWS', 'PSP'], {'P': '#minecraft:planks', 'S': '#minecraft:wooden_slabs', 'W': 'brewmaster:welle'})
    form('stirlingmotor', ['IWI', 'CPC', 'III'], {'I': '#c:ingots/iron', 'W': 'brewmaster:welle', 'C': '#c:ingots/copper', 'P': 'minecraft:piston'})
    lose('fangglas', ['minecraft:glass_bottle', 'minecraft:paper', 'minecraft:string'], 2)
    lose('rezeptkarte', ['minecraft:paper', 'minecraft:paper', '#c:dyes/black'], 2)
    lose('braubuch', ['minecraft:book', 'brewery:beer_mug'])


# ---------------------------------------------------------------------------------------------------------------- Ausgabe
def main():
    # Alles unter data kommt von hier
    shutil.rmtree(os.path.join(RES, 'data'), ignore_errors=True)
    for art, eintraege in (('zutat', ZUTATEN), ('hefe', HEFEN), ('stil', STILE), ('wirkung', WIRKUNGEN)):
        for n, e in eintraege.items():
            schreibe(f'{DATEN}/brewmaster/{art}/{n}.json', e)
    for n, e in BRAUPROFILE.items():
        schreibe(os.path.join(RES, 'data', 'botanik', 'brewmaster', 'brauprofil', n + '.json'), e)
    # Botanik kennt den Einschlag unter dem Schluessel der Zutat, so finden die Rechner das Profil
    for n, p in FREMDPFLANZEN.items():
        schreibe(f'{DATEN}/botanik/fremdpflanze/zutat/{n}.json', {'pflanzen': p, 'name': 'zutat.brewmaster.' + n})
    tags()
    rezepte()
    with open(os.path.join(HIER, 'texte.txt'), encoding='utf-8') as f:
        for z in f:
            if z.strip() and not z.startswith('//'):
                k, de, en = (t.strip() for t in z.split(' | '))
                assert k not in DE, 'doppelt: ' + k
                DE[k], EN[k] = de.replace('\\n', '\n'), en.replace('\\n', '\n')
    for datei, t in (('de_de', DE), ('en_us', EN)):
        schreibe(os.path.join(RES, 'assets', 'brewmaster', 'lang', datei + '.json'), dict(sorted(t.items())))
    print(len(BRAUPROFILE), 'Brauprofile,', len(ZUTATEN), 'Zutaten,', len(HEFEN), 'Hefen,', len(STILE), 'Stile,', len(DE), 'Texte')


if __name__ == '__main__':
    main()
