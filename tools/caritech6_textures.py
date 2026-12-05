"""Texturas de Caritech 6 (arte propio, mismo estilo que tools/caritech_textures.py): generadores pesados, panel de élite y
lunar, multibloques, cables y baterías de netherita y estelar, circuito avanzado y kits.

Uso: python3 tools/caritech6_textures.py src/main/resources/assets/caricraft/textures

Los cables, baterías y kits nuevos salen de recolorear los de diamante que ya están en esa carpeta (la franja turquesa pasa
al color del nivel), así que conservan exactamente el mismo dibujo. Todo lo demás se dibuja aquí con semillas fijas: volver a
ejecutarlo da las mismas imágenes.
"""
import math
import os
import random
import sys

from PIL import Image

OUT = sys.argv[1]
os.makedirs(f"{OUT}/block", exist_ok=True)
os.makedirs(f"{OUT}/item", exist_ok=True)

DIAMOND = ((95, 226, 222), (40, 160, 160))
TIERS = {
    "netherite": ((150, 112, 126), (86, 60, 72)),
    "stellar": ((236, 210, 255), (170, 110, 235)),
}


def rgba(c, a=255):
    return (c[0], c[1], c[2], a)


def noise(img, seed, amount=8):
    r = random.Random(seed)
    px = img.load()
    for y in range(img.height):
        for x in range(img.width):
            p = px[x, y]
            if p[3] == 0:
                continue
            d = r.randint(-amount, amount)
            px[x, y] = (max(0, min(255, p[0] + d)), max(0, min(255, p[1] + d)), max(0, min(255, p[2] + d)), p[3])
    return img


def casing(seed, base=(118, 122, 128)):
    """Carcasa de metal: placa con borde biselado y remaches en las esquinas."""
    img = Image.new("RGBA", (16, 16), rgba(base))
    px = img.load()
    light = tuple(min(255, c + 34) for c in base)
    dark = tuple(max(0, c - 38) for c in base)
    for i in range(16):
        px[i, 0] = rgba(light)
        px[0, i] = rgba(light)
        px[i, 15] = rgba(dark)
        px[15, i] = rgba(dark)
    for (x, y) in [(2, 2), (13, 2), (2, 13), (13, 13)]:
        px[x, y] = rgba((200, 204, 210))
        px[x + 1 if x < 8 else x - 1, y] = rgba(dark)
    return noise(img, seed, 5)


def band(img, y0, h, c1, c2):
    px = img.load()
    for y in range(y0, y0 + h):
        for x in range(1, 15):
            px[x, y] = rgba(c1 if (y - y0) < h - 1 else c2)
    return img


def rect(img, x0, y0, x1, y1, color):
    px = img.load()
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            px[x, y] = rgba(color) if len(color) == 3 else color
    return img


def save(img, path):
    img.save(f"{OUT}/{path}.png")


def recolor(src, dst, tier):
    """Copia una textura de diamante cambiando su franja turquesa por el color del nivel (la estelar, con destellos)."""
    img = Image.open(f"{OUT}/{src}.png").convert("RGBA")
    px = img.load()
    new = TIERS[tier]
    changed = []
    for y in range(img.height):
        for x in range(img.width):
            p = px[x, y]
            for old, rep in zip(DIAMOND, new):
                d = [p[i] - old[i] for i in range(3)]
                if max(abs(v) for v in d) <= 14:
                    px[x, y] = (max(0, min(255, rep[0] + d[0])), max(0, min(255, rep[1] + d[1])), max(0, min(255, rep[2] + d[2])), p[3])
                    changed.append((x, y))
                    break
    if tier == "stellar":
        for i, (x, y) in enumerate(changed):
            if i % 7 == 3:
                px[x, y] = (255, 255, 255, px[x, y][3])
    img.save(f"{OUT}/{dst}.png")


# --------------------------------------------------------------- cables, baterías y kits (recoloreados)
BATTERY_FACES = ["side", "front", "top", "side_input", "side_output", "side_both", "top_input", "top_output", "top_both"]
for tier in TIERS:
    recolor("block/cable_diamond", f"block/cable_{tier}", tier)
    for face in BATTERY_FACES:
        recolor(f"block/battery_diamond_{face}", f"block/battery_{tier}_{face}", tier)
    recolor("item/cable_kit_diamond", f"item/cable_kit_{tier}", tier)


# --------------------------------------------------------------- paneles
def panel(seed, frame, cell, cell_light, corner=None, grid=(52, 56, 66)):
    img = Image.new("RGBA", (16, 16), rgba(frame))
    px = img.load()
    r = random.Random(seed)
    for y in range(1, 15):
        for x in range(1, 15):
            if x in (7, 8) or y in (7, 8):
                px[x, y] = rgba(grid)
            else:
                lit = (x + y) % 5 == 0 or ((x * 3 + y) % 7 == 0 and r.random() < 0.5)
                px[x, y] = rgba(cell_light if lit else cell)
    if corner:
        for (x, y) in [(0, 0), (15, 0), (0, 15), (15, 15), (1, 0), (0, 1), (14, 0), (15, 1), (0, 14), (1, 15), (15, 14), (14, 15)]:
            px[x, y] = rgba(corner)
    return noise(img, seed, 4)


# Élite: células violeta con marco de netherita y esquinas doradas.
save(panel(601, (64, 54, 62), (88, 42, 160), (150, 96, 230), corner=(250, 214, 70), grid=(40, 34, 44)), "block/solar_panel_elite_top")

# Lunar: células azul noche con marco plateado y una luna creciente.
lunar = panel(602, (176, 182, 196), (18, 26, 64), (44, 60, 120), grid=(90, 96, 110))
px = lunar.load()
for y in range(16):
    for x in range(16):
        dx, dy = x - 7.5, y - 7.5
        if dx * dx + dy * dy <= 12 and (dx - 1.6) ** 2 + (dy + 1.0) ** 2 > 7:
            px[x, y] = rgba((236, 236, 210))
for (x, y) in [(3, 3), (12, 2), (2, 11), (13, 12)]:
    px[x, y] = rgba((255, 255, 240))
save(lunar, "block/lunar_panel_top")

# --------------------------------------------------------------- termoeléctrico
thermo_side = casing(611)
band(thermo_side, 3, 4, (255, 120, 40), (190, 60, 20))   # calor arriba
band(thermo_side, 9, 4, (110, 190, 255), (50, 120, 210))  # frío abajo
px = thermo_side.load()
for x in range(2, 14, 2):
    px[x, 7] = rgba((60, 62, 68))
    px[x, 8] = rgba((60, 62, 68))
save(thermo_side, "block/thermo_generator_side")
thermo_top = casing(612)
px = thermo_top.load()
for y in range(4, 12):
    for x in range(4, 12):
        hot = x < 8
        px[x, y] = rgba((255, 140 - (y - 4) * 8, 40) if hot else (120, 200 - (y - 4) * 6, 255))
for y in range(4, 12):
    px[8, y] = rgba((40, 42, 46))
save(thermo_top, "block/thermo_generator_top")

# --------------------------------------------------------------- turbina hidráulica
hydro_side = casing(621)
band(hydro_side, 12, 2, (70, 140, 230), (40, 90, 180))
px = hydro_side.load()
cx, cy = 7.5, 6.5
for y in range(1, 12):
    for x in range(2, 14):
        d = math.hypot(x - cx, y - cy)
        if d <= 4.6:
            ang = math.atan2(y - cy, x - cx)
            blade = math.sin(ang * 4) > 0.2
            px[x, y] = rgba((210, 214, 222) if blade else (64, 70, 82))
        elif d <= 5.4:
            px[x, y] = rgba((80, 84, 92))
px[7, 6] = rgba((250, 214, 70))
px[8, 7] = rgba((250, 214, 70))
save(hydro_side, "block/hydro_turbine_side")
hydro_top = casing(622)
px = hydro_top.load()
for y in range(3, 13):
    for x in range(3, 13):
        px[x, y] = rgba((40, 90, 180) if (x + y) % 3 else (90, 160, 240))
for i in range(3, 13):
    px[i, 7] = rgba((60, 62, 68))
    px[7, i] = rgba((60, 62, 68))
save(hydro_top, "block/hydro_turbine_top")

# --------------------------------------------------------------- Dinamo Voltio (CobbleCari)
volt_side = casing(631)
band(volt_side, 1, 2, (250, 214, 70), (196, 150, 30))
px = volt_side.load()
bolt = [(9, 3), (8, 4), (8, 5), (7, 5), (7, 6), (6, 7), (6, 8), (7, 8), (8, 8), (9, 8), (8, 9), (8, 10), (7, 11), (7, 12), (6, 13),
        (10, 3), (9, 4), (9, 5), (8, 6), (8, 7), (9, 9), (9, 10), (8, 11)]
for (x, y) in bolt:
    px[x, y] = rgba((255, 230, 60))
for (x, y) in [(10, 4), (9, 6), (10, 9), (9, 11), (8, 12)]:
    px[x, y] = rgba((200, 150, 20))
save(volt_side, "block/volt_dynamo_side")
volt_top = casing(632)
px = volt_top.load()
for y in range(3, 13):
    for x in range(3, 13):
        d = math.hypot(x - 7.5, y - 7.5)
        if d <= 5:
            px[x, y] = rgba((214, 124, 72) if int(d * 2) % 2 == 0 else (160, 82, 45))
for (x, y) in [(7, 7), (8, 7), (7, 8), (8, 8)]:
    px[x, y] = rgba((255, 230, 60))
save(volt_top, "block/volt_dynamo_top")

# --------------------------------------------------------------- caldera de vapor (multibloque)
BRONZE = (150, 104, 62)


def boiler_plate(seed):
    img = casing(seed, BRONZE)
    px = img.load()
    for x in range(1, 15):
        px[x, 5] = rgba((112, 74, 40))
        px[x, 10] = rgba((112, 74, 40))
    for (x, y) in [(4, 7), (11, 7), (4, 8), (11, 8)]:
        px[x, y] = rgba((214, 170, 110))
    return img


save(boiler_plate(641), "block/boiler_casing")


def boiler_front(seed, on):
    img = casing(seed, BRONZE)
    px = img.load()
    # Puerta del hogar.
    rect(img, 3, 6, 12, 13, (40, 30, 26))
    for x in range(3, 13):
        px[x, 6] = rgba((90, 62, 36))
    for y in range(7, 13):
        for x in range(4, 12):
            if on:
                heat = (y - 7) / 6
                px[x, y] = rgba((255, int(200 - 120 * heat), int(60 - 40 * heat))) if (x + y * 3) % 4 else rgba((255, 236, 120))
            elif x % 2 == 0:
                px[x, y] = rgba((28, 22, 20))
    # Manómetro.
    for y in range(1, 5):
        for x in range(6, 10):
            if math.hypot(x - 7.5, y - 2.5) <= 2:
                px[x, y] = rgba((236, 232, 220))
    px[8, 2] = rgba((200, 40, 30) if on else (60, 60, 60))
    px[7, 3] = rgba((60, 60, 60))
    return img


save(boiler_front(642, False), "block/steam_boiler_front")
save(boiler_front(642, True), "block/steam_boiler_front_on")
boiler_top = casing(643, BRONZE)
px = boiler_top.load()
for y in range(4, 12):
    for x in range(4, 12):
        if math.hypot(x - 7.5, y - 7.5) <= 3.6:
            px[x, y] = rgba((60, 60, 64) if math.hypot(x - 7.5, y - 7.5) > 2 else (24, 24, 26))
save(boiler_top, "block/steam_boiler_top")

# --------------------------------------------------------------- núcleo estelar (multibloque)
VOID = (34, 24, 48)


def stellar_plate(seed):
    img = casing(seed, VOID)
    px = img.load()
    r = random.Random(seed)
    for _ in range(9):
        x, y = r.randint(2, 13), r.randint(2, 13)
        px[x, y] = rgba((236, 210, 255) if r.random() < 0.6 else (170, 110, 235))
    for x in range(1, 15):
        px[x, 7] = rgba((80, 50, 110))
    return img


save(stellar_plate(651), "block/stellar_casing")


def star(img, cx, cy, size, color, glow):
    """Estrella de cuatro puntas: brazos finos que se afilan, centro brillante y un halo alrededor."""
    px = img.load()
    for y in range(16):
        for x in range(16):
            # En una rejilla par, las dos columnas y filas del centro cuentan como el centro: brazos de dos píxeles.
            dx, dy = max(0.0, abs(x - cx) - 0.5), max(0.0, abs(y - cy) - 0.5)
            # Forma de astroide: puntas largas en los ejes, cintura estrecha en las diagonales.
            inside = (dx ** 0.5 + dy ** 0.5) <= size ** 0.5
            if inside:
                px[x, y] = rgba(color)
            elif glow and math.hypot(x - cx, y - cy) <= size * 0.75 and px[x, y][:3] == (12, 8, 20):
                px[x, y] = rgba(glow)
    return img


def core_front(seed, on):
    img = casing(seed, VOID)
    rect(img, 3, 3, 12, 12, (12, 8, 20))
    px = img.load()
    for i in range(3, 13):
        px[i, 3] = rgba((120, 80, 170))
        px[i, 12] = rgba((60, 40, 90))
        px[3, i] = rgba((120, 80, 170))
        px[12, i] = rgba((60, 40, 90))
    if on:
        star(img, 7.5, 7.5, 4.0, (255, 250, 230), (150, 100, 230))
    else:
        star(img, 7.5, 7.5, 2.6, (120, 100, 145), None)
    return img


save(core_front(652, False), "block/stellar_core_front")
save(core_front(652, True), "block/stellar_core_front_on")
core_top = stellar_plate(653)
save(core_top, "block/stellar_core_top")

# --------------------------------------------------------------- circuito avanzado
adv = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
px = adv.load()
for y in range(2, 14):
    for x in range(2, 14):
        px[x, y] = rgba((40, 52, 150))
for i in range(2, 14):
    px[i, 2] = rgba((70, 86, 190))
    px[2, i] = rgba((70, 86, 190))
    px[i, 13] = rgba((24, 30, 96))
    px[13, i] = rgba((24, 30, 96))
for x in range(3, 13):
    px[x, 7] = rgba((250, 214, 70))
    px[x, 8] = rgba((196, 150, 30))
for y in range(3, 13):
    px[7, y] = rgba((250, 214, 70))
for (x, y) in [(5, 5), (6, 5), (5, 6), (6, 6)]:
    px[x, y] = rgba((95, 226, 222))
for (x, y) in [(9, 9), (10, 9), (9, 10), (10, 10)]:
    px[x, y] = rgba((170, 110, 235))
for x in (3, 5, 9, 11):
    px[x, 1] = rgba((200, 200, 200))
    px[x, 14] = rgba((200, 200, 200))
save(noise(adv, 661, 3), "item/advanced_circuit")
print("Texturas de Caritech 6 listas en", OUT)
