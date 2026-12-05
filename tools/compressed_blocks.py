"""Recursos de los bloques comprimidos de Caricraft (9 niveles por bloque).

Genera, para cada bloque de BASES y cada nivel del 1 al 9:
  - estado, modelo de bloque y modelo de objeto (la textura del bloque de Minecraft, oscurecida por nivel desde el cliente,
    más un marco propio con tantos puntos dorados como el nivel);
  - tabla de botín (se suelta a sí mismo);
  - recetas: 9 del nivel anterior en la mesa de trabajo hacen 1, y 1 se deshace en 9;
  - nombres en español e inglés.
También las texturas del marco (compressed_overlay_1..9) y las etiquetas de herramienta.

La lista tiene que coincidir con com.chicoestudioso.caricraft.core.compress.Compression.BASES (lo comprueba
CompressedResourcesTest). Uso: python3 tools/compressed_blocks.py
"""
import collections
import json
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent / "src/main/resources"
ASSETS = ROOT / "assets/caricraft"
DATA = ROOT / "data"
TIERS = 9
ROMAN = ["I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX"]

# (id de Minecraft, herramienta, texturas, nombre en inglés, nombre comprimido en español)
# texturas: una para todas las caras, o (lados, arriba y abajo) para los de columna.
BASES = [
    ("cobblestone", "pickaxe", "cobblestone", "Cobblestone", "Roca comprimida"),
    ("stone", "pickaxe", "stone", "Stone", "Piedra comprimida"),
    ("cobbled_deepslate", "pickaxe", "cobbled_deepslate", "Cobbled Deepslate", "Pizarra profunda rocosa comprimida"),
    ("deepslate", "pickaxe", ("deepslate", "deepslate_top"), "Deepslate", "Pizarra profunda comprimida"),
    ("andesite", "pickaxe", "andesite", "Andesite", "Andesita comprimida"),
    ("diorite", "pickaxe", "diorite", "Diorite", "Diorita comprimida"),
    ("granite", "pickaxe", "granite", "Granite", "Granito comprimido"),
    ("tuff", "pickaxe", "tuff", "Tuff", "Toba comprimida"),
    ("calcite", "pickaxe", "calcite", "Calcite", "Calcita comprimida"),
    ("dirt", "shovel", "dirt", "Dirt", "Tierra comprimida"),
    ("gravel", "shovel", "gravel", "Gravel", "Grava comprimida"),
    ("sand", "shovel", "sand", "Sand", "Arena comprimida"),
    ("red_sand", "shovel", "red_sand", "Red Sand", "Arena roja comprimida"),
    ("clay", "shovel", "clay", "Clay", "Arcilla comprimida"),
    ("snow_block", "shovel", "snow", "Snow", "Nieve comprimida"),
    ("netherrack", "pickaxe", "netherrack", "Netherrack", "Netherrack comprimido"),
    ("soul_sand", "shovel", "soul_sand", "Soul Sand", "Arena de almas comprimida"),
    ("soul_soil", "shovel", "soul_soil", "Soul Soil", "Tierra de almas comprimida"),
    ("blackstone", "pickaxe", ("blackstone", "blackstone_top"), "Blackstone", "Piedra negra comprimida"),
    ("basalt", "pickaxe", ("basalt_side", "basalt_top"), "Basalt", "Basalto comprimido"),
    ("end_stone", "pickaxe", "end_stone", "End Stone", "Piedra del End comprimida"),
    ("obsidian", "pickaxe", "obsidian", "Obsidian", "Obsidiana comprimida"),
]
NEEDS_DIAMOND = {"obsidian"}
FACES = ("down", "up", "north", "south", "west", "east")


def block_id(base, tier):
    return f"compressed_{base}_{tier}"


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write("\n")


def overlay(tier):
    """Marco oscuro de 1 píxel y, abajo a la derecha, un punto dorado (con sombra) por nivel, en una rejilla de 3x3."""
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = image.load()
    frame = (30, 26, 32, 255)
    gold = (246, 204, 92, 255)
    shadow = (24, 20, 26, 255)
    for i in range(16):
        for x, y in ((i, 0), (i, 15), (0, i), (15, i)):
            px[x, y] = frame
    for k in range(tier):
        x, y = 10 + (k % 3) * 2, 10 + (k // 3) * 2
        px[x, y] = gold
        for sx, sy in ((x + 1, y), (x, y + 1), (x + 1, y + 1)):
            if px[sx, sy][3] == 0:
                px[sx, sy] = shadow
    return image


def element(textures):
    """Dos cubos iguales: el bloque teñido (tintindex 0, el cliente lo oscurece por nivel) y el marco encima."""
    base_faces = {}
    for face in FACES:
        tex = textures if isinstance(textures, str) else ("#end" if face in ("up", "down") else "#side")
        base_faces[face] = {"texture": tex, "cullface": face, "tintindex": 0}
    overlay_faces = {face: {"texture": "#overlay", "cullface": face} for face in FACES}
    return [
        {"from": [0, 0, 0], "to": [16, 16, 16], "faces": base_faces},
        {"from": [0, 0, 0], "to": [16, 16, 16], "faces": overlay_faces},
    ]


def parents():
    write(ASSETS / "models/block/compressed_all.json", {
        "parent": "minecraft:block/block",
        "textures": {"particle": "#all"},
        "elements": element("#all"),
    })
    write(ASSETS / "models/block/compressed_column.json", {
        "parent": "minecraft:block/block",
        "textures": {"particle": "#side"},
        "elements": element(("#side", "#end")),
    })


def ingredient(base, tier):
    return {"item": f"minecraft:{base}"} if tier == 0 else {"item": f"caricraft:{block_id(base, tier)}"}


def result(base, tier, count):
    return {"id": f"minecraft:{base}" if tier == 0 else f"caricraft:{block_id(base, tier)}", "count": count}


def blocks():
    pickaxe, shovel, diamond, every = [], [], [], []
    es, en = collections.OrderedDict(), collections.OrderedDict()
    for base, tool, textures, en_name, es_name in BASES:
        for tier in range(1, TIERS + 1):
            bid = block_id(base, tier)
            full = f"caricraft:{bid}"
            every.append(full)
            (pickaxe if tool == "pickaxe" else shovel).append(full)
            if base in NEEDS_DIAMOND:
                diamond.append(full)
            write(ASSETS / f"blockstates/{bid}.json", {"variants": {"": {"model": f"caricraft:block/{bid}"}}})
            if isinstance(textures, str):
                model = {"parent": "caricraft:block/compressed_all",
                         "textures": {"all": f"minecraft:block/{textures}", "overlay": f"caricraft:block/compressed_overlay_{tier}"}}
            else:
                model = {"parent": "caricraft:block/compressed_column",
                         "textures": {"side": f"minecraft:block/{textures[0]}", "end": f"minecraft:block/{textures[1]}",
                                      "overlay": f"caricraft:block/compressed_overlay_{tier}"}}
            write(ASSETS / f"models/block/{bid}.json", model)
            write(ASSETS / f"models/item/{bid}.json", {"parent": f"caricraft:block/{bid}"})
            write(DATA / f"caricraft/loot_table/blocks/{bid}.json", {
                "type": "minecraft:block",
                "pools": [{
                    "rolls": 1,
                    "entries": [{"type": "minecraft:item", "name": full}],
                    "conditions": [{"condition": "minecraft:survives_explosion"}],
                }],
                "random_sequence": f"caricraft:blocks/{bid}",
            })
            write(DATA / f"caricraft/recipe/compressed/{base}_{tier}.json", {
                "type": "minecraft:crafting_shaped",
                "category": "building",
                "group": f"caricraft_compressed_{base}",
                "pattern": ["###", "###", "###"],
                "key": {"#": ingredient(base, tier - 1)},
                "result": result(base, tier, 1),
            })
            write(DATA / f"caricraft/recipe/compressed/{base}_{tier}_unpack.json", {
                "type": "minecraft:crafting_shapeless",
                "category": "building",
                "group": f"caricraft_decompressed_{base}",
                "ingredients": [ingredient(base, tier)],
                "result": result(base, tier - 1, 9),
            })
            es[f"block.caricraft.{bid}"] = f"{es_name} {ROMAN[tier - 1]}"
            en[f"block.caricraft.{bid}"] = f"Compressed {en_name} {ROMAN[tier - 1]}"
    tags = DATA / "caricraft/tags"
    write(tags / "block/compressed/pickaxe.json", {"replace": False, "values": pickaxe})
    write(tags / "block/compressed/shovel.json", {"replace": False, "values": shovel})
    write(tags / "block/compressed/needs_diamond_tool.json", {"replace": False, "values": diamond})
    write(tags / "block/compressed_blocks.json", {"replace": False, "values": every})
    write(tags / "item/compressed_blocks.json", {"replace": False, "values": every})
    for vanilla, own in (("mineable/pickaxe", "pickaxe"), ("mineable/shovel", "shovel"), ("needs_diamond_tool", "needs_diamond_tool")):
        path = DATA / f"minecraft/tags/block/{vanilla}.json"
        data = json.load(open(path, encoding="utf-8")) if path.exists() else {"replace": False, "values": []}
        ref = f"#caricraft:compressed/{own}"
        if ref not in data["values"]:
            data["values"].append(ref)
        write(path, data)
    return es, en


def lang(es, en):
    for name, entries in (("es_es.json", es), ("en_us.json", en)):
        path = ASSETS / "lang" / name
        data = json.load(open(path, encoding="utf-8"), object_pairs_hook=collections.OrderedDict)
        data.update(entries)
        write(path, data)


def main():
    for tier in range(1, TIERS + 1):
        overlay(tier).save(ASSETS / f"textures/block/compressed_overlay_{tier}.png")
    parents()
    es, en = blocks()
    lang(es, en)
    print("ok", len(BASES), "bloques x", TIERS, "niveles")


if __name__ == "__main__":
    main()
