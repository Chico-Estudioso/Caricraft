"""Texturas del cinturón de herramientas de Caricraft (arte propio): el objeto cinturón y la bolsa (16x16) y el cinturón que
se dibuja en la cintura del jugador (32x16, caja de 8x2x4).

Uso: python3 tools/tool_belt_textures.py src/main/resources/assets/caricraft/textures
"""
import os, sys
from PIL import Image

OUT = sys.argv[1]
os.makedirs(f"{OUT}/item", exist_ok=True)
os.makedirs(f"{OUT}/entity", exist_ok=True)

COLORS = {
    ".": (0, 0, 0, 0),
    "O": (52, 30, 16, 255),      # contorno
    "D": (104, 62, 32, 255),     # cuero oscuro
    "M": (142, 88, 46, 255),     # cuero
    "L": (176, 118, 66, 255),    # cuero claro
    "S": (214, 184, 128, 255),   # costura y cordón
    "K": (58, 58, 64, 255),      # contorno del hierro
    "I": (204, 204, 210, 255),   # hierro
    "i": (138, 138, 146, 255),   # hierro en sombra
    "P": (124, 76, 40, 255),     # bolsa
    "p": (92, 56, 28, 255),      # bolsa en sombra
    "H": (156, 114, 62, 255),    # mango
    "h": (104, 72, 40, 255),     # mango en sombra
    "T": (176, 176, 182, 255),   # cabeza de la herramienta
    "t": (112, 112, 118, 255),   # cabeza en sombra
}


def draw(rows, size, path):
    img = Image.new("RGBA", size)
    px = img.load()
    for y, row in enumerate(rows):
        assert len(row) == size[0], (path, y, row)
        for x, c in enumerate(row):
            px[x, y] = COLORS[c]
    img.save(path)


BELT = [
    "................",
    "................",
    "................",
    "..........KKKK..",
    "OOOOOOOOOOKIIKOO",
    "LLLLLLLLLLKIMKLL",
    "MSMMSMMSMMKIMKMS",
    "DDDDDDDDDDKiiKDD",
    "OOOOOOOOOOKKKKOO",
    "..OpppO..h......",
    "..OPPPO..H......",
    "..OPSPO..H......",
    "..OPPPO..H......",
    "..OpppOtTTTt....",
    "...OOO.t...t....",
    "................",
]

POUCH = [
    "................",
    "................",
    "......OOOO......",
    ".....OSSSSO.....",
    "......OMMO......",
    ".....OLMMDO.....",
    "....OLMMMMDO....",
    "...OLMMMMMMDO...",
    "...OLMMiiMMDO...",
    "...OLMMIIMMDO...",
    "...OLMMMMMMDO...",
    "...OMMMMMMMDO...",
    "....ODDDDDDO....",
    ".....OOOOOO.....",
    "................",
    "................",
]

# Caja de 8x2x4 con texOffs(0, 0): arriba (4..12, 0..4), abajo (12..20, 0..4); lados en v 4..6: derecho (0..4),
# delante (4..12), izquierdo (12..16) y detrás (16..24).
ENTITY = [
    "....DDDDDDDDMMMMMMMM............",
    "....DMMMMMMDMMMMMMMM............",
    "....DMMMMMMDMMMMMMMM............",
    "....DDDDDDDDMMMMMMMM............",
    "LLLLLLLKIIKLLLLLLSLLSLLSLL......",
    "DSDDDDDKiiKDDSDDDDDDDDDDDD......",
    "................................",
    "................................",
    "................................",
    "................................",
    "................................",
    "................................",
    "................................",
    "................................",
    "................................",
    "................................",
]

# Las filas del lado ocupan 24 columnas; se recortan al ancho de la textura.
ENTITY = [row[:32].ljust(32, ".") for row in ENTITY]

draw(BELT, (16, 16), f"{OUT}/item/tool_belt.png")
draw(POUCH, (16, 16), f"{OUT}/item/belt_pouch.png")
draw(ENTITY, (32, 16), f"{OUT}/entity/tool_belt.png")
print("ok")
