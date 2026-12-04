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

# --------------------------------------------------------------- acuñadora (Carins pasivos de noche)
mint_side = stripe(casing(100, (92, 84, 60)), "gold", 2, 2)
mp = mint_side.load()
for y in range(6, 14):
    for x in range(4, 12):
        mp[x, y] = rgba((30, 26, 18))
for (x, y) in [(6, 8), (7, 8), (8, 8), (9, 8), (5, 9), (10, 9), (5, 10), (10, 10), (6, 11), (7, 11), (8, 11), (9, 11)]:
    mp[x, y] = rgba((250, 210, 70))
mp[7, 9] = rgba((200, 150, 40)); mp[8, 10] = rgba((200, 150, 40))
save(mint_side, "block/minter_side")
mint_top = stripe(casing(101, (92, 84, 60)), "gold", 7, 2)
tp = mint_top.load()
for x in range(5, 11):
    tp[x, 7] = rgba((20, 20, 24))  # ranura de la moneda
tp[2, 2] = rgba((230, 230, 255)); tp[13, 2] = rgba((200, 200, 240))  # estrellas
save(mint_top, "block/minter_top")

# --------------------------------------------------------------- procesador de menas
proc_side = stripe(casing(110), "iron", 2, 2)
pp = proc_side.load()
for y in range(5, 14):
    for x in range(3, 13):
        pp[x, y] = rgba((40, 42, 48))
for i in range(4, 12):
    pp[i, 8 + (i % 2)] = rgba((150, 154, 160)); pp[i, 11 - (i % 2)] = rgba((150, 154, 160))
for (x, y, c) in [(5, 6, (214, 124, 72)), (9, 6, (250, 214, 70)), (7, 12, (95, 226, 222))]:
    pp[x, y] = rgba(c)
save(proc_side, "block/ore_processor_side")
proc_top = casing(111)
tp = proc_top.load()
for y in range(4, 12):
    for x in range(4, 12):
        tp[x, y] = rgba((24, 26, 30)) if (x + y) % 2 else rgba((60, 62, 70))
save(proc_top, "block/ore_processor_top")

# --------------------------------------------------------------- destilador de pociones
dist_side = stripe(casing(120, (100, 96, 110)), "diamond", 2, 2)
dp = dist_side.load()
for y in range(5, 14):
    for x in range(5, 11):
        d = abs(x - 7.5)
        if y > 7 or d < 1.6:
            dp[x, y] = rgba((210, 236, 240)) if (x in (5, 10) or y == 13) else rgba((170, 80, 200) if y > 9 else (190, 220, 230))
save(dist_side, "block/potion_distiller_side")
dist_top = casing(121, (100, 96, 110))
tp = dist_top.load()
for y in range(5, 11):
    for x in range(5, 11):
        tp[x, y] = rgba((60, 120, 200))
tp[7, 7] = rgba((170, 210, 255)); tp[8, 8] = rgba((170, 210, 255))
save(dist_top, "block/potion_distiller_top")

# --------------------------------------------------------------- terminal Caritech (puesto del técnico)
term_side = stripe(casing(130), "diamond", 12, 2)
tp = term_side.load()
for y in range(2, 10):
    for x in range(2, 14):
        tp[x, y] = rgba((18, 30, 34))
for (x, y) in [(3, 3), (4, 3), (5, 3), (3, 5), (4, 5), (6, 5), (7, 5), (3, 7), (4, 7), (5, 7), (6, 7)]:
    tp[x, y] = rgba((60, 230, 180))
for x in range(9, 13):
    tp[x, 4] = rgba((46, 209, 110)); tp[x, 6] = rgba((46, 209, 110))
save(term_side, "block/caritech_terminal_side")
save(stripe(casing(131), "diamond", 7, 2), "block/caritech_terminal_top")

# --------------------------------------------------------------- concentrados y almas
CONCENTRATES = {"coal": (58, 58, 58), "copper": (224, 122, 69), "iron": (216, 175, 147), "gold": (245, 209, 64),
                "lapis": (47, 95, 208), "redstone": (208, 40, 28), "quartz": (234, 226, 214), "emerald": (46, 209, 110),
                "diamond": (95, 226, 222), "netherite": (90, 63, 56)}
for name, c in CONCENTRATES.items():
    def conc(p, c=c):
        dark = tuple(max(0, v - 70) for v in c)
        light = tuple(min(255, v + 70) for v in c)
        shape = [(7, 2), (8, 2), (6, 3), (9, 3), (5, 4), (10, 4), (4, 5), (11, 5), (3, 6), (12, 6), (3, 7), (12, 7), (3, 8), (12, 8),
                 (4, 9), (11, 9), (5, 10), (10, 10), (6, 11), (9, 11), (7, 12), (8, 12)]
        for y in range(3, 12):
            for x in range(4, 12):
                if abs(x - 7.5) + abs(y - 7.2) <= 5.2:
                    p[x, y] = rgba(c)
        for (x, y) in shape:
            p[x, y] = rgba(dark)
        for (x, y) in [(6, 5), (7, 4), (6, 6)]:
            p[x, y] = rgba(light)
        p[10, 13] = rgba((150, 150, 150)); p[11, 13] = rgba((110, 110, 110)); p[4, 13] = rgba((150, 150, 150))
    item(conc, f"concentrate_{name}")

SOULS = {"zombie": (92, 138, 74), "husk": (194, 166, 107), "drowned": (62, 156, 154), "skeleton": (217, 217, 217),
         "stray": (157, 187, 196), "spider": (91, 74, 62), "cave_spider": (31, 90, 99), "witch": (107, 58, 140),
         "slime": (111, 192, 90), "enderman": (42, 26, 58)}
for name, c in SOULS.items():
    def soul(p, c=c):
        glow = tuple(min(255, v + 90) for v in c)
        for y in range(2, 15):
            for x in range(3, 13):
                d = math.hypot(x - 7.5, (y - 9.0) * 1.1)
                if y >= 9 and d <= 4.6 or y < 9 and abs(x - 7.5 + (9 - y) * 0.35) <= (y - 1) * 0.55:
                    p[x, y] = rgba(c, 220)
        for (x, y) in [(6, 9), (9, 9)]:
            p[x, y] = rgba((250, 250, 255))
        for (x, y) in [(7, 11), (8, 11)]:
            p[x, y] = rgba((20, 20, 24))
        for (x, y) in [(5, 7), (6, 5), (9, 12)]:
            p[x, y] = rgba(glow)
    item(soul, f"soul_{name}")

# --------------------------------------------------------------- Técnico de Caritech (capa de oficio del aldeano, 64×64)
tech = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
tp = tech.load()
# Gafas en la cara (cabeza: cara delantera en x 8..15, y 8..17)
for x in range(8, 16):
    tp[x, 11] = rgba((40, 42, 48))
for (x, y) in [(9, 11), (10, 11), (13, 11), (14, 11)]:
    tp[x, y] = rgba((80, 230, 220))
# Cinta de las gafas por los lados y la nuca (y 11)
for x in list(range(0, 8)) + list(range(16, 32)):
    tp[x, 11] = rgba((40, 42, 48))
# Delantal turquesa sobre la túnica (túnica: delante en x 6..13, y 44..61)
for y in range(46, 62):
    for x in range(6, 14):
        tp[x, y] = rgba((46, 196, 182) if (x + y) % 7 else (30, 150, 140))
for x in range(6, 14):
    tp[x, 46] = rgba((226, 180, 72))
tp[9, 52] = rgba((226, 180, 72)); tp[10, 52] = rgba((226, 180, 72))
# Pecho del cuerpo (x 22..29, y 26..37): cinturón de herramientas
for x in range(22, 30):
    tp[x, 36] = rgba((96, 70, 44)); tp[x, 37] = rgba((96, 70, 44))
tp[24, 35] = rgba((190, 194, 200)); tp[27, 35] = rgba((214, 124, 72))
os.makedirs(f"{OUT}/entity/villager/profession", exist_ok=True)
os.makedirs(f"{OUT}/entity/zombie_villager/profession", exist_ok=True)
tech.save(f"{OUT}/entity/villager/profession/caritech_technician.png")
tech.save(f"{OUT}/entity/zombie_villager/profession/caritech_technician.png")
# --------------------------------------------------------------- gadgets de Caritech 4 y portabaterías
def gadget(accent, symbol):
    """Gadget: cuerpo de metal con pantalla, cañón con emisor del color del gadget y empuñadura."""
    glow = tuple(min(255, c + 80) for c in accent)
    def draw(p):
        body, light, dark, grip = (120, 126, 134), (176, 182, 190), (70, 74, 80), (52, 54, 60)
        for y in range(4, 10):
            for x in range(1, 11):
                p[x, y] = rgba(body)
        for x in range(1, 11):
            p[x, 4] = rgba(light); p[x, 9] = rgba(dark)
        for y in range(4, 10):
            p[1, y] = rgba(light); p[10, y] = rgba(dark)
        for y in range(5, 9):
            for x in range(11, 14):
                p[x, y] = rgba(dark if y == 8 else body)
        for y in range(4, 10):
            p[14, y] = rgba(accent)
        p[15, 6] = rgba(glow); p[15, 7] = rgba(glow); p[15, 5] = rgba(accent, 150); p[15, 8] = rgba(accent, 150)
        for y in range(5, 9):
            for x in range(3, 9):
                p[x, y] = rgba((24, 52, 56))
        for (x, y) in symbol:
            p[x, y] = rgba(glow)
        for y in range(10, 15):
            for x in range(3, 6):
                p[x, y] = rgba(grip)
        for y in range(10, 15):
            p[3, y] = rgba((80, 84, 92))
        p[6, 10] = rgba(dark); p[7, 10] = rgba(dark)
        p[5, 11] = rgba(accent)
    return draw
item(gadget((46, 196, 182), [(4, 7), (5, 6), (6, 7), (7, 6), (5, 7), (6, 6)]), "building_gadget")
item(gadget((250, 190, 60), [(4, 6), (5, 6), (6, 6), (7, 7), (6, 7), (5, 7)]), "exchanging_gadget")
item(gadget((230, 70, 60), [(4, 5), (5, 6), (6, 7), (7, 8), (7, 5), (6, 6), (5, 7), (4, 8)]), "destruction_gadget")
item(gadget((150, 110, 240), [(4, 5), (5, 5), (4, 6), (6, 7), (7, 7), (7, 8), (6, 8)]), "copy_paste_gadget")

def battery_pack(p):
    """Portabaterías: caja con correa y cuatro celdas de colores."""
    strap, body, edge = (120, 84, 50), (64, 68, 76), (40, 42, 48)
    for x in range(5, 11):
        p[x, 1] = rgba(strap)
    p[5, 2] = rgba(strap); p[10, 2] = rgba(strap)
    for y in range(3, 15):
        for x in range(1, 15):
            p[x, y] = rgba(body)
    for x in range(1, 15):
        p[x, 3] = rgba((100, 104, 112)); p[x, 14] = rgba(edge)
    for y in range(3, 15):
        p[1, y] = rgba((100, 104, 112)); p[14, y] = rgba(edge)
    cells = [(214, 124, 72), (216, 216, 216), (95, 226, 222), (46, 196, 182)]
    for i, c in enumerate(cells):
        x0 = 2 + i * 3
        for y in range(6, 12):
            for x in (x0, x0 + 1):
                p[x, y] = rgba(c if y > 7 else (120, 255, 120))
    for x in range(2, 14):
        p[x, 12] = rgba((214, 180, 70))
item(battery_pack, "battery_pack")

# --------------------------------------------------------------- terminal del club (casino de la aldea)
club_side = stripe(casing(140, (70, 52, 92)), "gold", 2, 2)
cp = club_side.load()
for y in range(6, 14):
    for x in range(3, 13):
        cp[x, y] = rgba((18, 16, 30))
# Dos equipos en la pantalla: azul contra rojo, con un rayo dorado en medio
for y in range(8, 12):
    for x in range(4, 7):
        cp[x, y] = rgba((70, 140, 240))
    for x in range(9, 12):
        cp[x, y] = rgba((230, 70, 70))
for (x, y) in [(8, 7), (7, 8), (8, 9), (7, 10), (8, 11), (7, 12)]:
    cp[x, y] = rgba((250, 210, 70))
save(club_side, "block/club_terminal_side")
club_top = stripe(casing(141, (70, 52, 92)), "gold", 7, 2)
tp2 = club_top.load()
for (x, y) in [(4, 4), (11, 4), (4, 11), (11, 11)]:
    tp2[x, y] = rgba((250, 210, 70))
save(club_top, "block/club_terminal_top")

# --------------------------------------------------------------- hornos de Caritech por niveles (Caritech 5)
FURNACE_TIERS = {  # color claro y oscuro de cada nivel
    "copper": ((214, 124, 72), (160, 82, 45)),
    "iron": ((216, 216, 216), (150, 150, 150)),
    "gold": ((250, 214, 70), (196, 150, 30)),
    "diamond": ((95, 226, 222), (40, 160, 160)),
    "emerald": ((70, 214, 120), (30, 150, 70)),
    "obsidian": ((110, 78, 170), (44, 26, 76)),
    "netherite": ((110, 98, 104), (58, 50, 54)),
}

def blend(a, b, t):
    return tuple(int(a[i] * (1 - t) + b[i] * t) for i in range(3))

def furnace_casing(tier, seed):
    c1, c2 = FURNACE_TIERS[tier]
    base = blend((118, 122, 128), c2, 0.55)
    img = casing(seed, base)
    px = img.load()
    # Franja del nivel arriba y abajo
    for x in range(1, 15):
        px[x, 1] = rgba(c1); px[x, 14] = rgba(c2)
    return img

for i, tier in enumerate(FURNACE_TIERS):
    c1, c2 = FURNACE_TIERS[tier]
    side = furnace_casing(tier, 200 + i)
    sp = side.load()
    # Rejillas de ventilación en los lados
    for y in (5, 7, 9, 11):
        for x in range(4, 12):
            sp[x, y] = rgba((34, 36, 40))
    save(side, f"block/caritech_furnace_{tier}_side")
    top = furnace_casing(tier, 210 + i)
    tp = top.load()
    for y in range(5, 11):
        for x in range(5, 11):
            tp[x, y] = rgba((30, 30, 34) if (x + y) % 2 else (52, 54, 60))
    for x in range(4, 12):
        tp[x, 4] = rgba(c1); tp[x, 11] = rgba(c2)
    save(top, f"block/caritech_furnace_{tier}_top")
    for lit in (False, True):
        front = furnace_casing(tier, 220 + i)
        fp = front.load()
        # Boca del horno con marco del color del nivel
        for y in range(6, 14):
            for x in range(3, 13):
                fp[x, y] = rgba(c2 if y in (6, 13) or x in (3, 12) else (18, 18, 22))
        for x in range(4, 12):
            fp[x, 6] = rgba(c1)
        if lit:
            for y in range(7, 13):
                t = (y - 7) / 5
                for x in range(4, 12):
                    flame = blend((236, 96, 28), (255, 214, 80), t)
                    if (x + y) % 3 == 0 and y < 10:
                        flame = blend(flame, (18, 18, 22), 0.6)
                    fp[x, y] = rgba(flame)
        else:
            for x in range(4, 12, 2):
                for y in range(8, 13):
                    fp[x, y] = rgba((44, 44, 50))
        # Piloto de Caritech: turquesa encendido, oscuro apagado
        for x in (11, 12):
            fp[x, 3] = rgba((46, 196, 182) if lit else (30, 60, 58))
        fp[3, 3] = rgba(c1); fp[4, 3] = rgba(c1)
        save(noise(front, 230 + i, 3), f"block/caritech_furnace_{tier}_front" + ("_on" if lit else ""))

for tier in FURNACE_TIERS:
    c1, c2 = FURNACE_TIERS[tier]
    def furnace_kit(p, c1=c1, c2=c2):
        """Kit de mejora: placa del color del nivel con una flecha hacia arriba y una llama."""
        for y in range(2, 14):
            for x in range(2, 14):
                p[x, y] = rgba(c2 if y in (2, 13) or x in (2, 13) else c1)
        for y in range(6, 12):
            p[7, y] = rgba((255, 255, 255)); p[8, y] = rgba((255, 255, 255))
        for x in range(5, 11):
            p[x, 6] = rgba((255, 255, 255))
        for x in range(6, 10):
            p[x, 5] = rgba((255, 255, 255))
        p[7, 4] = rgba((255, 255, 255)); p[8, 4] = rgba((255, 255, 255))
        for (x, y) in [(11, 10), (10, 11), (11, 11), (12, 11), (11, 12), (10, 12), (12, 12)]:
            p[x, y] = rgba((255, 150, 40) if y < 12 else (255, 214, 80))
        for (x, y) in [(3, 3), (12, 3), (3, 12)]:
            p[x, y] = rgba((210, 214, 220))
    item(furnace_kit, f"furnace_kit_{tier}")

letter_e = [(x, 4) for x in range(5, 11)] + [(x, 7) for x in range(5, 10)] + [(x, 10) for x in range(5, 11)] + [(5, y) for y in range(4, 11)]
ring = [(6, 4), (7, 4), (8, 4), (9, 4), (5, 5), (10, 5), (4, 6), (11, 6), (4, 7), (11, 7), (4, 8), (11, 8), (5, 9), (10, 9),
        (6, 10), (7, 10), (8, 10), (9, 10), (7, 7), (8, 7)]
bars = [(x, y) for y in (5, 7, 9) for x in range(5, 11)] + [(7, 11), (8, 11)]
flame = [(8, 4), (7, 5), (8, 5), (7, 6), (8, 6), (9, 6), (6, 7), (7, 7), (8, 7), (9, 7), (6, 8), (9, 8), (6, 9), (9, 9), (7, 10), (8, 10)]
item(upgrade((50, 160, 80), letter_e), "efficiency_upgrade")
item(upgrade((130, 80, 200), ring), "range_upgrade")
item(upgrade((210, 110, 40), bars), "factory_module")
item(upgrade((190, 50, 50), flame), "generator_module")

print("ok")
