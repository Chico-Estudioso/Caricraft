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


# --------------------------------------------------------------- corazones de colores (HUD)
# En gris: el juego los tiñe con el color de cada capa de vida (rojo, naranja, amarillo, verde…).
os.makedirs(f"{OUT}/gui/sprites/hud/heart", exist_ok=True)
OUTLINE = [(1, 0), (2, 0), (6, 0), (7, 0), (0, 1), (3, 1), (5, 1), (8, 1), (0, 2), (4, 2), (8, 2), (0, 3), (8, 3),
           (1, 4), (7, 4), (2, 5), (6, 5), (3, 6), (5, 6), (4, 7)]
INSIDE = [(1, 1), (2, 1), (6, 1), (7, 1), (1, 2), (2, 2), (3, 2), (5, 2), (6, 2), (7, 2)] + [(x, 3) for x in range(1, 8)] \
    + [(x, 4) for x in range(2, 7)] + [(x, 5) for x in range(3, 6)] + [(4, 6)]
LIGHT = {(1, 1), (2, 1), (1, 2), (6, 1)}
DARK = {(6, 4), (5, 5), (4, 6), (7, 3)}

def heart(name, pixels):
    img = Image.new("RGBA", (9, 9), (0, 0, 0, 0))
    px = img.load()
    for (x, y), c in pixels.items():
        px[x, y] = c
    img.save(f"{OUT}/gui/sprites/hud/heart/{name}.png")

heart("container", {**{p: (24, 24, 24, 255) for p in OUTLINE}, **{p: (40, 40, 40, 170) for p in INSIDE}})
heart("container_blink", {**{p: (255, 255, 255, 255) for p in OUTLINE}, **{p: (40, 40, 40, 170) for p in INSIDE}})
fill = {p: ((255, 255, 255, 255) if p in LIGHT else (150, 150, 150, 255) if p in DARK else (215, 215, 215, 255)) for p in INSIDE}
heart("full", fill)
heart("half", {p: c for p, c in fill.items() if p[0] <= 4})
print("corazones en", OUT)
