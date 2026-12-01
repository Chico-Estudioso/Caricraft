"""Texturas de Caritech (arte propio, estilo técnico clásico): carcasas de metal gris con remaches y franjas de nivel."""
import os, random, sys
from PIL import Image

OUT = sys.argv[1]
os.makedirs(f"{OUT}/block", exist_ok=True)
os.makedirs(f"{OUT}/item", exist_ok=True)

TIERS = {  # franja de color por nivel
    "copper": ((214, 124, 72), (160, 82, 45)),
    "iron": ((216, 216, 216), (150, 150, 150)),
    "gold": ((250, 214, 70), (196, 150, 30)),
    "diamond": ((95, 226, 222), (40, 160, 160)),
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
        px[i, 0] = rgba(light); px[0, i] = rgba(light)
        px[i, 15] = rgba(dark); px[15, i] = rgba(dark)
    for (x, y) in [(2, 2), (13, 2), (2, 13), (13, 13)]:
        px[x, y] = rgba((200, 204, 210)); px[x + 1 if x < 8 else x - 1, y] = rgba(dark)
    return noise(img, seed, 5)

def stripe(img, tier, y0=6, h=4):
    c1, c2 = TIERS[tier]
    px = img.load()
    for y in range(y0, y0 + h):
        for x in range(1, 15):
            px[x, y] = rgba(c1 if (y - y0) < h - 1 else c2)
    return img

def save(img, path):
    img.save(f"{OUT}/{path}.png")

# --------------------------------------------------------------- cables (núcleo y brazo)
for tier, (c1, c2) in TIERS.items():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    # Funda aislante gris oscuro con el hilo del metal en el centro
    for y in range(16):
        for x in range(16):
            px[x, y] = rgba((52, 54, 60))
    for y in range(5, 11):
        for x in range(16):
            px[x, y] = rgba(c1 if y in (6, 7, 8, 9) else c2)
    for x in range(0, 16, 4):
        for y in range(16):
            if y < 5 or y > 10:
                px[x, y] = rgba((40, 42, 46))
    save(noise(img, hash(tier) & 0xFFFF, 4), f"block/cable_{tier}")

# --------------------------------------------------------------- baterías
for i, tier in enumerate(["copper", "iron", "diamond"]):
    side = stripe(casing(10 + i), tier, 7, 3)
    px = side.load()
    # Barras de carga
    for x in range(4, 12, 2):
        for y in range(3, 6):
            px[x, y] = rgba((60, 200, 90))
    save(side, f"block/battery_{tier}_side")
    front = casing(20 + i, (96, 100, 108))
    fp = front.load()
    for y in range(4, 12):
        for x in range(4, 12):
            fp[x, y] = rgba((28, 30, 34))
    c1, _ = TIERS[tier]
    for y in range(6, 10):
        for x in range(6, 10):
            fp[x, y] = rgba(c1)
    fp[7, 5] = rgba((255, 80, 60)); fp[8, 5] = rgba((255, 80, 60))  # salida
    save(front, f"block/battery_{tier}_front")
    top = stripe(casing(30 + i), tier, 7, 2)
    save(top, f"block/battery_{tier}_top")

# --------------------------------------------------------------- panel solar
top = Image.new("RGBA", (16, 16), rgba((70, 74, 82)))
tp = top.load()
for y in range(1, 15):
    for x in range(1, 15):
        cell = ((x - 1) % 7 == 6) or ((y - 1) % 7 == 6)
        tp[x, y] = rgba((40, 52, 110)) if cell else rgba((52, 86, 170) if (x + y) % 5 else (90, 130, 210))
save(noise(top, 40, 4), "block/solar_panel_top")
side = casing(41)
sp = side.load()
for x in range(16):
    for y in range(0, 10):
        sp[x, y] = (0, 0, 0, 0)
save(side, "block/solar_panel_side")
save(casing(42), "block/solar_panel_bottom")

# --------------------------------------------------------------- aerogenerador canalizado (textura animada del rotor)
frames = 8
anim = Image.new("RGBA", (16, 16 * frames))
import math
for f in range(frames):
    fr = casing(50, (110, 116, 124))
    p = fr.load()
    cx, cy = 7.5, 7.5
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            if 2 <= d <= 6.6:
                ang = (math.atan2(y - cy, x - cx) + f * (math.pi / 2) / frames) % (math.pi / 2)
                blade = ang < 0.55
                p[x, y] = rgba((225, 228, 232) if blade else (34, 38, 44))
            elif d < 2:
                p[x, y] = rgba((240, 160, 40))
            elif d <= 7.4:
                p[x, y] = rgba((70, 74, 80))
    anim.paste(fr, (0, 16 * f))
anim.save(f"{OUT}/block/wind_turbine_front.png")
with open(f"{OUT}/block/wind_turbine_front.png.mcmeta", "w") as m:
    m.write('{"animation":{"frametime":2,"interpolate":false}}\n')
save(stripe(casing(51), "iron", 6, 3), "block/wind_turbine_side")
save(casing(52), "block/wind_turbine_top")

# --------------------------------------------------------------- resonador de sculk (vibraciones)
res_top = Image.new("RGBA", (16, 16), rgba((14, 32, 40)))
rp = res_top.load()
r = random.Random(60)
for y in range(16):
    for x in range(16):
        if r.random() < 0.18:
            rp[x, y] = rgba((22, 60, 70))
for (x, y) in [(3, 3), (12, 4), (7, 8), (4, 12), (11, 12), (8, 2)]:
    rp[x, y] = rgba((40, 230, 230)); rp[x, y + 1] = rgba((25, 150, 160))
for i in range(16):
    rp[i, 0] = rgba((90, 96, 104)); rp[0, i] = rgba((90, 96, 104)); rp[i, 15] = rgba((60, 64, 70)); rp[15, i] = rgba((60, 64, 70))
save(res_top, "block/sculk_resonator_top")
res_side = stripe(casing(61, (84, 90, 98)), "diamond", 3, 2)
sp = res_side.load()
for y in range(7, 14):
    for x in range(3, 13):
        sp[x, y] = rgba((18, 40, 48)) if (x + y) % 3 else rgba((36, 200, 200))
save(res_side, "block/sculk_resonator_side")

# --------------------------------------------------------------- generador de rancho (CobbleCari)
ranch = stripe(casing(70), "gold", 2, 2)
rp = ranch.load()
# Rayo dentro de una Poké Ball estilizada (círculo rojo y blanco)
for y in range(5, 15):
    for x in range(3, 13):
        d = math.hypot(x - 7.5, y - 9.5)
        if d <= 4.6:
            rp[x, y] = rgba((214, 52, 52)) if y < 9 else rgba((236, 236, 236))
            if y == 9 or y == 10 and abs(x - 7.5) > 3:
                rp[x, y] = rgba((30, 30, 30))
for (x, y) in [(7, 8), (8, 9), (7, 10), (8, 11)]:
    rp[x, y] = rgba((255, 222, 60))
save(ranch, "block/ranch_generator_side")
save(stripe(casing(71), "gold", 7, 2), "block/ranch_generator_top")

# --------------------------------------------------------------- molino de la aldea
mill = Image.new("RGBA", (16, 16), rgba((128, 92, 54)))
mp = mill.load()
for y in range(16):
    for x in range(16):
        if x % 4 == 0:
            mp[x, y] = rgba((96, 68, 40))
for y in range(4, 12):
    for x in range(4, 12):
        mp[x, y] = rgba((110, 114, 120))
for i in range(4, 12):
    mp[i, 7] = rgba((220, 170, 60)); mp[7, i] = rgba((220, 170, 60))
mp[7, 7] = rgba((60, 60, 60))
save(noise(mill, 80, 6), "block/village_mill_side")
mt = casing(81)
save(stripe(mt, "copper", 7, 2), "block/village_mill_top")

# --------------------------------------------------------------- objetos
def item(draw, name):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    draw(img.load())
    img.save(f"{OUT}/item/{name}.png")

def wrench(p):
    steel, dark, red = (196, 200, 206), (110, 114, 120), (200, 50, 50)
    for i in range(3, 12):
        p[i, 15 - i] = rgba(steel); p[i + 1, 15 - i] = rgba(dark)
    for (x, y) in [(10, 2), (11, 2), (13, 3), (13, 4), (12, 5), (11, 5), (10, 4), (10, 3), (12, 2), (13, 2)]:
        p[x, y] = rgba(steel)
    p[12, 3] = (0, 0, 0, 0); p[11, 3] = rgba(dark); p[11, 4] = rgba(dark)
    for i in range(2, 6):
        p[i, 15 - i] = rgba(red); p[i + 1, 15 - i] = rgba((140, 30, 30))
item(wrench, "wrench")

def circuit(p):
    for y in range(3, 13):
        for x in range(2, 14):
            p[x, y] = rgba((30, 120, 60))
    for x in range(3, 13):
        p[x, 7] = rgba((230, 190, 80))
    for y in range(4, 12):
        p[7, y] = rgba((230, 190, 80))
    for (x, y) in [(5, 5), (10, 5), (5, 10), (10, 10)]:
        p[x, y] = rgba((20, 20, 24)); p[x + 1, y] = rgba((20, 20, 24))
    for x in range(3, 13, 2):
        p[x, 2] = rgba((200, 200, 200)); p[x, 13] = rgba((200, 200, 200))
item(circuit, "circuit")

def coil(p):
    for y in range(4, 13):
        for x in range(4, 12):
            p[x, y] = rgba((214, 124, 72) if y % 2 else (160, 82, 45))
    for y in range(3, 14):
        p[7, y] = rgba((90, 90, 96)); p[8, y] = rgba((70, 70, 76))
item(coil, "copper_coil")

def casing_item(p):
    src = casing(90).load()
    for y in range(2, 14):
        for x in range(2, 14):
            p[x, y] = src[x + 1 if x < 8 else x + 1, y]
    for i in range(2, 14):
        p[i, 2] = rgba((170, 174, 180)); p[2, i] = rgba((170, 174, 180)); p[i, 13] = rgba((70, 74, 80)); p[13, i] = rgba((70, 74, 80))
item(casing_item, "machine_casing")

def upgrade(color, symbol):
    def draw(p):
        for y in range(2, 14):
            for x in range(3, 13):
                p[x, y] = rgba((60, 64, 70))
        for y in range(3, 13):
            for x in range(4, 12):
                p[x, y] = rgba(color)
        for (x, y) in symbol:
            p[x, y] = rgba((255, 255, 255))
        for x in range(4, 12, 2):
            p[x, 14] = rgba((214, 180, 70))
    return draw
bolt = [(8, 4), (7, 5), (7, 6), (6, 7), (7, 7), (8, 7), (9, 7), (8, 8), (8, 9), (7, 10), (7, 11)]
box = [(5, 5), (6, 5), (7, 5), (8, 5), (9, 5), (10, 5), (5, 10), (6, 10), (7, 10), (8, 10), (9, 10), (10, 10)] + [(5, y) for y in range(6, 10)] + [(10, y) for y in range(6, 10)]
item(upgrade((220, 150, 30), bolt), "speed_upgrade")
item(upgrade((40, 120, 200), box), "capacity_upgrade")

for tier in ["iron", "gold", "diamond"]:
    c1, c2 = TIERS[tier]
    def kit(p, c1=c1, c2=c2):
        for y in range(5, 12):
            for x in range(1, 15):
                p[x, y] = rgba((52, 54, 60))
        for y in range(7, 10):
            for x in range(1, 15):
                p[x, y] = rgba(c1 if y == 8 else c2)
        for (x, y) in [(12, 2), (12, 3), (11, 3), (13, 3), (12, 4)]:
            p[x, y] = rgba((120, 255, 120))
    item(kit, f"cable_kit_{tier}")

def orb(p):
    """Orbe mecánico: esfera turquesa con brillo y un engranaje de latón dentro."""
    import math
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d > 6.6:
                continue
            light = max(0.0, 1.0 - math.hypot(x - 5.5, y - 5.0) / 9.0)
            base = (30, 150, 140) if d > 5.4 else (46, 196, 182)
            p[x, y] = rgba(tuple(min(255, int(c + 90 * light)) for c in base))
    brass, dark = (226, 180, 72), (150, 108, 34)
    for (x, y) in [(7, 5), (8, 5), (6, 6), (9, 6), (5, 7), (10, 7), (5, 8), (10, 8), (6, 9), (9, 9), (7, 10), (8, 10)]:
        p[x, y] = rgba(brass)
    for (x, y) in [(7, 4), (8, 4), (4, 7), (4, 8), (11, 7), (11, 8), (7, 11), (8, 11)]:
        p[x, y] = rgba(dark)
    for (x, y) in [(7, 7), (8, 7), (7, 8), (8, 8)]:
        p[x, y] = rgba((24, 60, 58))
    p[4, 4] = rgba((230, 255, 250)); p[5, 4] = rgba((200, 250, 240))
item(orb, "mechanical_orb")
print("ok")
