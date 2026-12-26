"""Sucht in der Kopie einer Welt die Chunks mit Bloecken von Braumeister und benennt auf Wunsch einen Block um. Aufruf nur ueber welt.sh"""
import glob, os, re, sys, zlib

ordner, um = sys.argv[1], sys.argv[2] if len(sys.argv) > 2 else ''
HOECHSTENS = 60
treffer = []
for f in glob.glob(ordner + '/world/region/*.mca'):
    d = bytearray(open(f, 'rb').read())
    if len(d) < 8192:
        continue
    rx, rz = map(int, os.path.basename(f).split('.')[1:3])
    anders = False
    for i in range(1024):
        o, sektoren = int.from_bytes(d[i * 4:i * 4 + 3], 'big'), d[i * 4 + 3]
        if not o:
            continue
        p = o * 4096
        n = int.from_bytes(d[p:p + 4], 'big')
        if d[p + 4] != 2:
            continue
        r = zlib.decompress(bytes(d[p + 5:p + 4 + n]))
        namen = {x.decode() for x in re.findall(rb'brewmaster:[a-z_]+', r)}
        if not namen:
            continue
        gesucht = um and 'brewmaster:' + um.split('=')[0] in namen
        treffer.append((2 if gesucht else any(not x.startswith('brewmaster:wild_') for x in namen), rx * 32 + i % 32, rz * 32 + i // 32))
        if um:
            a, b = ('brewmaster:' + x for x in um.split('='))
            neu = r.replace(len(a).to_bytes(2, 'big') + a.encode(), len(b).to_bytes(2, 'big') + b.encode())
            z = zlib.compress(neu, 9)
            if neu != r and len(z) + 5 <= sektoren * 4096:
                d[p:p + 4] = (len(z) + 1).to_bytes(4, 'big')
                d[p + 5:p + 5 + len(z)] = z
                anders = True
    if anders:
        open(f, 'wb').write(d)
treffer.sort(reverse=True)
with open(ordner + '/chunks.txt', 'w') as f:
    f.writelines(f'{x} {z}\n' for _, x, z in treffer[:HOECHSTENS])
print(len(treffer), 'Chunks mit Braumeister, geoeffnet werden', min(len(treffer), HOECHSTENS))
