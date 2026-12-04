"""Texturas de las caras «entrada y salida» de las baterías de Caritech.

Parten de las de entrada (marco azul) y cambian el marco a verde, para que se distingan de la entrada (azul) y la
salida (naranja). Uso: python3 tools/battery_port_textures.py
"""
from pathlib import Path

from PIL import Image

BLOCK = Path(__file__).resolve().parent.parent / "src/main/resources/assets/caricraft/textures/block"
# Marco de entrada (claro y oscuro) -> marco de entrada y salida.
RECOLOR = {
    (76, 154, 255): (96, 220, 112),
    (30, 91, 191): (28, 138, 52),
}


def main():
    for tier in ("copper", "iron", "diamond"):
        for face in ("side", "top"):
            src = Image.open(BLOCK / f"battery_{tier}_{face}_input.png").convert("RGBA")
            out = src.copy()
            for x in range(src.width):
                for y in range(src.height):
                    r, g, b, a = src.getpixel((x, y))
                    if (r, g, b) in RECOLOR:
                        out.putpixel((x, y), RECOLOR[(r, g, b)] + (a,))
            out.save(BLOCK / f"battery_{tier}_{face}_both.png")
            print("ok", f"battery_{tier}_{face}_both.png")


if __name__ == "__main__":
    main()
