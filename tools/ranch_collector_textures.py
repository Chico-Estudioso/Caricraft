"""Texturas del Recolector del rancho (arte propio): una caja de madera con flejes de hierro, un embudo dorado en los lados
y una rejilla de recogida arriba.

Uso: python3 tools/ranch_collector_textures.py
"""
import random
from pathlib import Path

from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/caricraft/textures/block"

WOOD = (156, 112, 66)
WOOD_DARK = (112, 78, 44)
WOOD_LIGHT = (184, 138, 86)
IRON = (176, 180, 186)
IRON_DARK = (96, 100, 108)
GOLD = (246, 204, 92)
GOLD_DARK = (190, 142, 40)
HOLE = (34, 28, 24)


def rgba(c):
    return (c[0], c[1], c[2], 255)


def noise(img, seed, amount=6):
    r = random.Random(seed)
    px = img.load()
    for y in range(img.height):
        for x in range(img.width):
            p = px[x, y]
            d = r.randint(-amount, amount)
            px[x, y] = (max(0, min(255, p[0] + d)), max(0, min(255, p[1] + d)), max(0, min(255, p[2] + d)), p[3])
    return img


def planks(seed):
    """Tablas horizontales de madera con sus juntas oscuras."""
    img = Image.new("RGBA", (16, 16), rgba(WOOD))
    px = img.load()
    for y in range(16):
        for x in range(16):
            if y % 4 == 3:
                px[x, y] = rgba(WOOD_DARK)
            elif y % 4 == 0:
                px[x, y] = rgba(WOOD_LIGHT)
    return noise(img, seed)


def frame(img):
    """Marco de hierro con remaches en las esquinas."""
    px = img.load()
    for i in range(16):
        for (x, y) in ((i, 0), (i, 15), (0, i), (15, i)):
            px[x, y] = rgba(IRON_DARK)
        for (x, y) in ((i, 1), (1, i)):
            if 0 < i < 15:
                px[x, y] = rgba(IRON)
    for (x, y) in ((1, 1), (14, 1), (1, 14), (14, 14)):
        px[x, y] = rgba((222, 224, 228))
    return img


def side():
    img = frame(planks(11))
    px = img.load()
    # Embudo dorado: boca ancha arriba que se estrecha hacia abajo, con un objeto cayendo.
    rows = [(4, 11), (5, 10), (6, 9), (7, 8), (7, 8)]
    for i, (a, b) in enumerate(rows):
        y = 5 + i
        for x in range(a, b + 1):
            edge = x in (a, b) or i == 0
            px[x, y] = rgba(GOLD_DARK if edge else GOLD)
    px[7, 3] = rgba((214, 52, 52))
    px[8, 3] = rgba((236, 236, 236))
    for x in range(5, 11):
        px[x, 12] = rgba(IRON_DARK)
    return img


def top():
    img = frame(planks(12))
    px = img.load()
    # Rejilla de recogida: hueco oscuro con barras de hierro.
    for y in range(4, 12):
        for x in range(4, 12):
            px[x, y] = rgba(IRON if (x % 3 == 1 or y % 3 == 1) else HOLE)
    for i in range(3, 13):
        for (x, y) in ((i, 3), (i, 12), (3, i), (12, i)):
            px[x, y] = rgba(GOLD_DARK)
    return img


def bottom():
    return frame(planks(13))


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    side().save(OUT / "ranch_collector_side.png")
    top().save(OUT / "ranch_collector_top.png")
    bottom().save(OUT / "ranch_collector_bottom.png")
    print("ok")


if __name__ == "__main__":
    main()
