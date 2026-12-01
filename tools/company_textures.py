"""Texturas de Caricraft & Compañía (arte propio): la lápida de los aldeanos."""
import os, random, sys
from PIL import Image

OUT = sys.argv[1]
os.makedirs(f"{OUT}/block", exist_ok=True)

def rgba(c, a=255):
    return (c[0], c[1], c[2], a)

r = random.Random(7)
img = Image.new("RGBA", (16, 16))
px = img.load()
for y in range(16):
    for x in range(16):
        v = 128 + r.randint(-14, 10)
        px[x, y] = rgba((v, v + 2, v + 4))
# Borde biselado
for i in range(16):
    px[i, 0] = rgba((168, 170, 174)); px[0, i] = rgba((160, 162, 166))
    px[i, 15] = rgba((84, 86, 90)); px[15, i] = rgba((92, 94, 98))
# Cruz grabada
for y in range(3, 12):
    px[7, y] = rgba((70, 72, 76)); px[8, y] = rgba((96, 98, 102))
for x in range(5, 11):
    px[x, 5] = rgba((70, 72, 76)); px[x, 6] = rgba((96, 98, 102))
# Musgo abajo
for x in range(1, 15):
    if r.random() < 0.6:
        px[x, 14] = rgba((74, 118, 52))
    if r.random() < 0.25:
        px[x, 13] = rgba((92, 140, 62))
img.save(f"{OUT}/block/tombstone.png")
print("ok")
