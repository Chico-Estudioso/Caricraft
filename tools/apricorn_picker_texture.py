"""Textura del Recogebonguris de Caricraft (arte propio, 16x16): un mango de madera en diagonal con una cesta de alambre
en la punta que sujeta un bonguri rojo.

Uso: python3 tools/apricorn_picker_texture.py src/main/resources/assets/caricraft/textures
"""
import os, sys
from PIL import Image

OUT = sys.argv[1]
os.makedirs(f"{OUT}/item", exist_ok=True)

T = (0, 0, 0, 0)
W = (40, 26, 14, 255)      # contorno de la madera
w = (110, 74, 40, 255)     # madera oscura
m = (150, 104, 58, 255)    # madera
K = (44, 46, 52, 255)      # contorno del alambre
I = (150, 156, 166, 255)   # hierro
i = (206, 212, 220, 255)   # hierro claro
O = (70, 16, 18, 255)      # contorno del bonguri
R = (206, 40, 40, 255)     # rojo
r = (150, 24, 28, 255)     # rojo en sombra
H = (250, 170, 160, 255)   # brillo
C = (32, 30, 30, 255)      # tapa negra del bonguri

ROWS = [
    "........K.K.K...",
    ".......KiKIKiK..",
    "......KIOOOOOIK.",
    "......KOCCCCrOK.",
    "......iORHRRrOi.",
    "......KORRRRrOK.",
    "......KIOrrrOIK.",
    ".......KIOOOIK..",
    "......WmKKIKK...",
    ".....WmwW.......",
    "....WmwW........",
    "...WmwW.........",
    "..WmwW..........",
    ".WmwW...........",
    ".WwW............",
    "..W.............",
]
COLORS = {".": T, "W": W, "w": w, "m": m, "K": K, "I": I, "i": i, "O": O, "R": R, "r": r, "H": H, "C": C}

img = Image.new("RGBA", (16, 16))
px = img.load()
for y, row in enumerate(ROWS):
    assert len(row) == 16, (y, row)
    for x, c in enumerate(row):
        px[x, y] = COLORS[c]
img.save(f"{OUT}/item/apricorn_picker.png")
print("ok")
