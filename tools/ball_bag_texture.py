"""Textura de la mochila de Poké Balls de Caricraft (arte propio, 16x16): una mochila pequeña de cuero con correa, solapa
y un broche redondo rojo y blanco.

Uso: python3 tools/ball_bag_texture.py src/main/resources/assets/caricraft/textures
"""
import os, sys
from PIL import Image

OUT = sys.argv[1]
os.makedirs(f"{OUT}/item", exist_ok=True)

T = (0, 0, 0, 0)
O = (52, 30, 16, 255)      # contorno
D = (104, 62, 32, 255)     # cuero oscuro
M = (142, 88, 46, 255)     # cuero
L = (176, 118, 66, 255)    # cuero claro
S = (92, 56, 30, 255)      # costura y correa
R = (214, 46, 46, 255)     # rojo del broche
r = (156, 26, 30, 255)     # rojo oscuro
W = (238, 238, 232, 255)   # blanco del broche
w = (186, 186, 180, 255)   # blanco en sombra
K = (34, 30, 30, 255)      # línea del broche
B = (250, 250, 250, 255)   # brillo

ROWS = [
    "................",
    ".....OOOOOO.....",
    "....OSOOOOSO....",
    "....OS....SO....",
    "..OOOOOOOOOOOO..",
    ".OLLLLLLLLLLLMO.",
    ".OLMMMMMMMMMMDO.",
    ".OSSSSKKKKSSSDO.",
    ".OMMMKRRBRKMMDO.",
    ".OLMMKRRRrKMMDO.",
    ".OLMMKKKKKKMMDO.",
    ".OLMMKWWWwKMMDO.",
    ".OLMMMKwwKMMMDO.",
    ".OLMMMMMMMMMDDO.",
    "..ODDDDDDDDDDO..",
    "...OOOOOOOOOO...",
]
COLORS = {".": T, "O": O, "D": D, "M": M, "L": L, "S": S, "R": R, "r": r, "W": W, "w": w, "K": K, "B": B}

img = Image.new("RGBA", (16, 16))
px = img.load()
for y, row in enumerate(ROWS):
    assert len(row) == 16, (y, row)
    for x, c in enumerate(row):
        px[x, y] = COLORS[c]
img.save(f"{OUT}/item/poke_ball_bag.png")
print("ok")
