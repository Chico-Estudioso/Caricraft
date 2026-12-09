"""Texturas del ascensor de Caricraft (arte propio, 16x16). Van en gris: el juego las tiñe con el color del ascensor.

- elevator_top: lana con marco y una flecha doble (arriba y abajo).
- elevator_side: lana con marco y dos flechas pequeñas.

Uso: python3 tools/elevator_textures.py src/main/resources/assets/caricraft/textures
"""
import os, random, sys
from PIL import Image

OUT = sys.argv[1]
os.makedirs(f"{OUT}/block", exist_ok=True)

TOP = [
    "BBBBBBBBBBBBBBBB",
    "B..............B",
    "B......AA......B",
    "B.....AAAA.....B",
    "B....AAAAAA....B",
    "B...AAAAAAAA...B",
    "B......AA......B",
    "B......AA......B",
    "B......AA......B",
    "B......AA......B",
    "B...AAAAAAAA...B",
    "B....AAAAAA....B",
    "B.....AAAA.....B",
    "B......AA......B",
    "B..............B",
    "BBBBBBBBBBBBBBBB",
]

SIDE = [
    "BBBBBBBBBBBBBBBB",
    "B..............B",
    "B......AA......B",
    "B.....AAAA.....B",
    "B....AAAAAA....B",
    "B..............B",
    "B..............B",
    "B.ssssssssssss.B",
    "B.ssssssssssss.B",
    "B..............B",
    "B..............B",
    "B....AAAAAA....B",
    "B.....AAAA.....B",
    "B......AA......B",
    "B..............B",
    "BBBBBBBBBBBBBBBB",
]


def draw(rows, path, seed):
    rnd = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y, row in enumerate(rows):
        assert len(row) == 16, (path, y)
        for x, c in enumerate(row):
            wool = 214 + rnd.randint(-10, 12)
            if c == "B":
                v = 150 + rnd.randint(-6, 6)
            elif c == "A":
                v = 96 + rnd.randint(-5, 5)
            elif c == "s":
                v = 182 + rnd.randint(-5, 5)
            else:
                v = wool
            px[x, y] = (v, v, v, 255)
    img.save(path)


draw(TOP, f"{OUT}/block/elevator_top.png", 1)
draw(SIDE, f"{OUT}/block/elevator_side.png", 2)
