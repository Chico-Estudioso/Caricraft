"""Texturas de Caricraft & Compañía (arte propio): la lápida de los aldeanos, el cofre comunitario de la aldea
y los corazones de colores del HUD.

Uso: python3 tools/company_textures.py src/main/resources/assets/caricraft/textures
"""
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

# --------------------------------------------------------------- cofre comunitario
WOOD = (142, 98, 56)
WOOD_DARK = (96, 64, 34)
WOOD_LIGHT = (176, 128, 78)
GOLD = (236, 196, 64)
GOLD_DARK = (170, 128, 30)
EMERALD = (60, 200, 110)

def noise(img, seed, amount=7):
    r = random.Random(seed)
    px = img.load()
    for y in range(img.height):
        for x in range(img.width):
            p = px[x, y]
            d = r.randint(-amount, amount)
            px[x, y] = (max(0, min(255, p[0] + d)), max(0, min(255, p[1] + d)), max(0, min(255, p[2] + d)), p[3])
    return img

def planks(seed):
    """Tablones verticales con juntas oscuras y un marco de madera oscura."""
    img = Image.new("RGBA", (16, 16), rgba(WOOD))
    px = img.load()
    for y in range(16):
        for x in range(16):
            if x % 4 == 3:
                px[x, y] = rgba(WOOD_DARK)
            elif x % 4 == 0:
                px[x, y] = rgba(WOOD_LIGHT)
    for i in range(16):
        for (x, y) in [(i, 0), (i, 15), (0, i), (15, i)]:
            px[x, y] = rgba(WOOD_DARK)
    return noise(img, seed)

def band(img, y):
    """Fleje dorado horizontal con remaches."""
    px = img.load()
    for x in range(1, 15):
        px[x, y] = rgba(GOLD)
        px[x, y + 1] = rgba(GOLD_DARK)
    for x in (2, 13):
        px[x, y] = rgba((255, 236, 150))
    return img

def save(img, name):
    img.save(f"{OUT}/block/{name}.png")

side = band(band(planks(11), 3), 11)
save(side, "communal_chest_side")

top = planks(12)
px = top.load()
for i in range(1, 15):
    for (x, y) in [(i, 1), (i, 14), (1, i), (14, i)]:
        px[x, y] = rgba(GOLD_DARK)
for y in range(6, 10):
    for x in range(6, 10):
        px[x, y] = rgba(GOLD if (x + y) % 3 else GOLD_DARK)
save(top, "communal_chest_top")

# Frente: los flejes y, en medio, una placa dorada con una casita (la aldea) y una esmeralda.
front = band(band(planks(13), 3), 11)
px = front.load()
for y in range(5, 11):
    for x in range(4, 12):
        px[x, y] = rgba(GOLD_DARK if x in (4, 11) or y in (5, 10) else GOLD)
roof = [(7, 6), (8, 6), (6, 7), (9, 7), (5, 8), (10, 8)]
for (x, y) in roof:
    px[x, y] = rgba(WOOD_DARK)
for y in (8, 9):
    for x in (6, 9):
        px[x, y] = rgba(WOOD_DARK)
px[7, 9] = rgba(EMERALD)
px[8, 9] = rgba(EMERALD)
save(front, "communal_chest_front")
print("texturas del cofre comunitario en", OUT)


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
