"""Genera los entrenadores de la Mini Liga de CobbleCari (formato de equipo de rctapi). Diseño propio.

Ocho personajes que aparecen en todas las categorías: en cada una llevan la etapa evolutiva más alta que su nivel máximo
permite (la misma regla que se aplica a los Pokémon del jugador, con los datos de evolución de Cobblemon) y un equipo más
grande y mejor preparado cuanto más alta es la categoría.

Uso: python3 tools/league_trainers.py [ruta al JAR de Cobblemon]
     (escribe src/main/resources/data/caricraft/league/trainers.json, que también se puede ampliar a mano)
"""
import glob
import json
import os
import sys
import zipfile

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
OUT = os.path.join(ROOT, "src", "main", "resources", "data", "caricraft", "league")

# IA de RCT: «casi al máximo» en las dos primeras categorías y al máximo en las demás.
AI_NEAR_MAX = {"type": "rct", "data": {"moveBias": 0.95, "statusMoveBias": 0.6, "switchBias": 0.95, "maxSelectMargin": 0.05}}
AI_MAX = {"type": "rct", "data": {"moveBias": 1.0, "statusMoveBias": 0.65, "switchBias": 1.0, "maxSelectMargin": 0.0}}

# categoría: (nivel máximo, tamaño del equipo, IV, EV por estadística, IA por defecto, objetos)
TIERS = [
    ("bronze", 20, 3, 12, 0, AI_NEAR_MAX, False),
    ("silver", 35, 4, 20, 128, AI_NEAR_MAX, False),
    ("gold", 50, 5, 31, 252, AI_MAX, True),
    ("platinum", 65, 6, 31, 252, AI_MAX, True),
    ("master", 80, 6, 31, 252, AI_MAX, True),
    ("champion", 100, 6, 31, 252, AI_MAX, True),
]
# Las evoluciones sin nivel (piedra, amistad, intercambio) los rivales no las usan hasta esta categoría.
SPECIAL_EVOLUTION_FROM = 35


def line(stages, nature, ability, moves, item, evs):
    """stages: especies de la línea de menos a más evolucionada."""
    return {"stages": stages, "nature": nature, "ability": ability, "moves": moves, "item": item, "evs": evs}


CHARACTERS = [
    ("lia", "Lía, la de los cielos", [
        line(["pidgey", "pidgeotto", "pidgeot"], "jolly", "keeneye", ["bravebird", "uturn", "quickattack", "roost"], "heavy_duty_boots", "atk,spe"),
        line(["starly", "staravia", "staraptor"], "jolly", "intimidate", ["bravebird", "closecombat", "uturn", "quickattack"], "choice_band", "atk,spe"),
        line(["rookidee", "corvisquire", "corviknight"], "impish", "pressure", ["bravebird", "bodypress", "roost", "defog"], "leftovers", "hp,def"),
        line(["skarmory"], "impish", "sturdy", ["bravebird", "spikes", "roost", "whirlwind"], "rocky_helmet", "hp,def"),
        line(["noibat", "noivern"], "timid", "infiltrator", ["dracometeor", "hurricane", "flamethrower", "uturn"], "choice_specs", "spa,spe"),
        line(["murkrow", "honchkrow"], "adamant", "moxie", ["bravebird", "suckerpunch", "knockoff", "roost"], "life_orb", "atk,spe")]),
    ("teo", "Teo, el montañero", [
        line(["larvitar", "pupitar", "tyranitar"], "adamant", "sandstream", ["stoneedge", "crunch", "earthquake", "dragondance"], "smooth_rock", "hp,atk"),
        line(["gible", "gabite", "garchomp"], "jolly", "roughskin", ["earthquake", "dragonclaw", "stoneedge", "swordsdance"], "life_orb", "atk,spe"),
        line(["sandshrew", "sandslash"], "jolly", "sandrush", ["earthquake", "stoneedge", "knockoff", "rapidspin"], None, "atk,spe"),
        line(["geodude", "graveler", "golem"], "adamant", "sturdy", ["stoneedge", "earthquake", "explosion", "stealthrock"], "custap_berry", "hp,atk"),
        line(["rhyhorn", "rhydon", "rhyperior"], "adamant", "solidrock", ["rockwrecker", "earthquake", "megahorn", "icepunch"], "assault_vest", "hp,atk"),
        line(["drilbur", "excadrill"], "jolly", "moldbreaker", ["earthquake", "ironhead", "rockslide", "rapidspin"], "choice_scarf", "atk,spe")]),
    ("sara", "Sara, la botánica", [
        line(["bulbasaur", "ivysaur", "venusaur"], "modest", "chlorophyll", ["gigadrain", "sludgebomb", "sleeppowder", "synthesis"], "black_sludge", "spa,spe"),
        line(["turtwig", "grotle", "torterra"], "adamant", "overgrow", ["woodhammer", "earthquake", "stoneedge", "shellsmash"], "white_herb", "hp,atk"),
        line(["chikorita", "bayleef", "meganium"], "bold", "overgrow", ["gigadrain", "dragontail", "synthesis", "leechseed"], "leftovers", "hp,def"),
        line(["oddish", "gloom", "vileplume"], "bold", "effectspore", ["gigadrain", "sludgebomb", "strengthsap", "sleeppowder"], "black_sludge", "hp,def"),
        line(["budew", "roselia", "roserade"], "timid", "naturalcure", ["leafstorm", "sludgebomb", "spikes", "toxicspikes"], "focus_sash", "spa,spe"),
        line(["hoppip", "skiploom", "jumpluff"], "jolly", "infiltrator", ["acrobatics", "leechseed", "uturn", "sleeppowder"], None, "hp,spe")]),
    ("dani", "Dani, el marinero", [
        line(["squirtle", "wartortle", "blastoise"], "bold", "raindish", ["scald", "icebeam", "rapidspin", "shellsmash"], "white_herb", "hp,def"),
        line(["magikarp", "gyarados"], "jolly", "intimidate", ["waterfall", "earthquake", "dragondance", "icefang"], "leftovers", "atk,spe"),
        line(["horsea", "seadra", "kingdra"], "modest", "swiftswim", ["hydropump", "dracometeor", "icebeam", "raindance"], "life_orb", "spa,spe"),
        line(["staryu", "starmie"], "timid", "naturalcure", ["hydropump", "psyshock", "icebeam", "rapidspin"], "life_orb", "spa,spe"),
        line(["azurill", "marill", "azumarill"], "adamant", "hugepower", ["aquajet", "playrough", "knockoff", "bellydrum"], "sitrus_berry", "hp,atk"),
        line(["froakie", "frogadier", "greninja"], "timid", "protean", ["hydropump", "darkpulse", "icebeam", "uturn"], "choice_specs", "spa,spe")]),
    ("rocio", "Rocío, la de las chispas", [
        line(["charmander", "charmeleon", "charizard"], "timid", "solarpower", ["fireblast", "airslash", "focusblast", "roost"], "heavy_duty_boots", "spa,spe"),
        line(["growlithe", "arcanine"], "adamant", "intimidate", ["flareblitz", "extremespeed", "closecombat", "morningsun"], "leftovers", "atk,spe"),
        line(["ponyta", "rapidash"], "jolly", "flashfire", ["flareblitz", "highhorsepower", "wildcharge", "morningsun"], None, "atk,spe"),
        line(["pichu", "pikachu", "raichu"], "timid", "lightningrod", ["thunderbolt", "grassknot", "focusblast", "nastyplot"], "life_orb", "spa,spe"),
        line(["shinx", "luxio", "luxray"], "adamant", "intimidate", ["wildcharge", "crunch", "icefang", "voltswitch"], "choice_band", "atk,spe"),
        line(["magnemite", "magneton", "magnezone"], "modest", "magnetpull", ["thunderbolt", "flashcannon", "voltswitch", "bodypress"], "assault_vest", "hp,spa")]),
    ("hugo", "Hugo, el karateka", [
        line(["machop", "machoke", "machamp"], "adamant", "noguard", ["dynamicpunch", "stoneedge", "knockoff", "bulletpunch"], "sitrus_berry", "hp,atk"),
        line(["riolu", "lucario"], "timid", "innerfocus", ["aurasphere", "flashcannon", "nastyplot", "vacuumwave"], "life_orb", "spa,spe"),
        line(["mankey", "primeape", "annihilape"], "jolly", "defiant", ["closecombat", "ragefist", "uturn", "bulkup"], "leftovers", "atk,spe"),
        line(["tyrogue", "hitmonchan"], "jolly", "ironfist", ["drainpunch", "machpunch", "icepunch", "thunderpunch"], "assault_vest", "atk,spe"),
        line(["timburr", "gurdurr", "conkeldurr"], "adamant", "guts", ["drainpunch", "machpunch", "knockoff", "icepunch"], "flame_orb", "hp,atk"),
        line(["makuhita", "hariyama"], "adamant", "thickfat", ["closecombat", "knockoff", "bulletpunch", "heavyslam"], "assault_vest", "hp,atk")]),
    ("ines", "Inés, la vidente", [
        line(["abra", "kadabra", "alakazam"], "timid", "magicguard", ["psychic", "shadowball", "focusblast", "calmmind"], "life_orb", "spa,spe"),
        line(["ralts", "kirlia", "gardevoir"], "modest", "trace", ["moonblast", "psychic", "mysticalfire", "calmmind"], "choice_scarf", "spa,spe"),
        line(["gastly", "haunter", "gengar"], "timid", "cursedbody", ["shadowball", "sludgebomb", "focusblast", "nastyplot"], "life_orb", "spa,spe"),
        line(["slowpoke", "slowbro"], "bold", "regenerator", ["scald", "psyshock", "slackoff", "thunderwave"], "leftovers", "hp,def"),
        line(["togepi", "togetic", "togekiss"], "timid", "serenegrace", ["airslash", "dazzlinggleam", "roost", "nastyplot"], "leftovers", "spa,spe"),
        line(["eevee", "espeon"], "timid", "magicbounce", ["psychic", "shadowball", "dazzlinggleam", "calmmind"], None, "spa,spe")]),
    ("marco", "Marco, el domador de dragones", [
        line(["dratini", "dragonair", "dragonite"], "adamant", "multiscale", ["dragondance", "extremespeed", "earthquake", "roost"], "heavy_duty_boots", "atk,spe"),
        line(["bagon", "shelgon", "salamence"], "naive", "moxie", ["dragondance", "outrage", "earthquake", "fireblast"], "life_orb", "atk,spe"),
        line(["axew", "fraxure", "haxorus"], "jolly", "moldbreaker", ["dragondance", "outrage", "earthquake", "poisonjab"], "lum_berry", "atk,spe"),
        line(["trapinch", "vibrava", "flygon"], "jolly", "levitate", ["earthquake", "outrage", "uturn", "defog"], "choice_scarf", "atk,spe"),
        line(["swablu", "altaria"], "careful", "naturalcure", ["dragondance", "earthquake", "roost", "bravebird"], "leftovers", "hp,spd"),
        line(["deino", "zweilous", "hydreigon"], "timid", "levitate", ["dracometeor", "darkpulse", "flashcannon", "nastyplot"], "life_orb", "spa,spe")]),
]

# El «as» de cada personaje: solo lo saca en la categoría de Campeones (en lugar de su sexto Pokémon).
ACES = {
    "lia": line(["fletchling", "fletchinder", "talonflame"], "jolly", "galewings", ["bravebird", "flareblitz", "uturn", "swordsdance"], "heavy_duty_boots", "atk,spe"),
    "teo": line(["sandile", "krokorok", "krookodile"], "jolly", "intimidate", ["earthquake", "knockoff", "stoneedge", "gunkshot"], "choice_scarf", "atk,spe"),
    "sara": line(["rowlet", "dartrix", "decidueye"], "adamant", "longreach", ["spiritshackle", "leafblade", "shadowsneak", "swordsdance"], "life_orb", "atk,spe"),
    "dani": line(["lapras"], "modest", "waterabsorb", ["freezedry", "hydropump", "thunderbolt", "icebeam"], "assault_vest", "hp,spa"),
    "rocio": line(["larvesta", "volcarona"], "timid", "flamebody", ["quiverdance", "fierydance", "bugbuzz", "gigadrain"], "heavy_duty_boots", "spa,spe"),
    "hugo": line(["jangmoo", "hakamoo", "kommoo"], "jolly", "bulletproof", ["clangingscales", "closecombat", "clangoroussoul", "poisonjab"], "throat_spray", "atk,spe"),
    "ines": line(["hatenna", "hattrem", "hatterene"], "quiet", "magicbounce", ["psychic", "dazzlinggleam", "mysticalfire", "trickroom"], "life_orb", "hp,spa"),
    "marco": line(["dreepy", "drakloak", "dragapult"], "jolly", "infiltrator", ["dragondarts", "phantomforce", "uturn", "dragondance"], "choice_band", "atk,spe"),
}

STATS = ("hp", "atk", "def", "spa", "spd", "spe")


def cobblemon_jar():
    if len(sys.argv) > 1:
        return sys.argv[1]
    found = glob.glob(os.path.join(ROOT, ".gradle", "loom-cache", "remapped_mods", "**", "fabric-*1.21.1.jar"), recursive=True)
    found = [f for f in found if "cobblemon" in f]
    if not found:
        sys.exit("No encuentro el JAR de Cobblemon; pásalo como argumento.")
    return found[0]


def load_species(jar):
    """especie → (preevolución, nivel que pide la evolución desde ella, o 0 si no es por nivel)."""
    data = {}
    with zipfile.ZipFile(jar) as z:
        for name in z.namelist():
            if name.startswith("data/cobblemon/species/") and name.endswith(".json"):
                d = json.loads(z.read(name))
                data[os.path.basename(name)[:-5]] = d
    pre = {}
    for species, d in data.items():
        for evo in d.get("evolutions", []) or []:
            result = str(evo.get("result", "")).split(" ")[0]
            level = 0
            for req in evo.get("requirements", []) or []:
                if req.get("variant") == "level":
                    level = max(level, int(req.get("minLevel", 0)))
            pre.setdefault(result, (species, level))
    return data, pre


def min_level(species, pre):
    """Nivel mínimo al que puede existir una etapa: el mayor requisito de nivel de su cadena (1 si no hay)."""
    level = 1
    seen = set()
    while species in pre and species not in seen:
        seen.add(species)
        parent, need = pre[species]
        level = max(level, need)
        species = parent
    return level


def special_evolution(species, pre):
    """Si alguna evolución de la cadena no es por nivel (piedra, amistad, intercambio…)."""
    seen = set()
    while species in pre and species not in seen:
        seen.add(species)
        parent, need = pre[species]
        if need == 0:
            return True
        species = parent
    return False


def pick_stage(stages, max_level, pre):
    best = stages[0]
    for s in stages:
        if min_level(s, pre) <= max_level and (not special_evolution(s, pre) or max_level >= SPECIAL_EVOLUTION_FROM):
            best = s
    return best


def build(character, name, lines, tier, pre):
    tier_id, max_level, size, iv, ev, ai, items = tier
    chosen = lines[:size]
    if tier_id == "champion":
        chosen = [ACES[character]] + lines[:size - 1]
    team = []
    for ln in chosen:
        species = pick_stage(ln["stages"], max_level, pre)
        evs = {}
        if ev:
            for stat in ln["evs"].split(","):
                evs[stat] = ev
            spare = next(s for s in ("hp", "spe", "def", "spd", "atk", "spa") if s not in evs)
            evs[spare] = 4 if ev == 252 else 0
        entry = {"species": species, "level": max_level, "nature": ln["nature"], "ability": ln["ability"],
                 "moveset": ln["moves"], "ivs": {s: iv for s in STATS}, "evs": evs}
        if items and ln["item"]:
            entry["heldItem"] = [ln["item"]]
        team.append(entry)
    return {"name": name, "team": team}


INFO = [
    "Entrenadores de la Mini Liga de CobbleCari (Caricraft). Se pueden añadir más copiando el formato.",
    "Guía completa para añadirlos (también para otra IA): docs/LEAGUE_TRAINERS.md.",
    "Cada entrenador: id único, tier (bronze, silver, gold, platinum, master o champion), character (personaje: el mismo en",
    "todas las categorías en las que aparezca), name (lo que se ve en el combate), team (de 1 a 6 Pokémon en el formato de",
    "rctapi) y, si se quiere, ai (si no, la de su categoría en 'tiers'). Los Pokémon van al nivel máximo de su categoría",
    "y solo pueden ser etapas que existan a ese nivel (Charizard, que evoluciona al 36, no vale en Bronce, máximo 20).",
    "Para usarlo en un servidor sin recompilar: copiarlo a config/caricraft_league.json y /caricraft liga recargar.",
]


def main():
    jar = cobblemon_jar()
    data, pre = load_species(jar)
    os.makedirs(OUT, exist_ok=True)
    for old in glob.glob(os.path.join(OUT, "*.json")):
        os.remove(old)
    trainers = []
    problems = []
    for character, name, lines in CHARACTERS:
        for ln in lines + [ACES[character]]:
            for s in ln["stages"]:
                if s not in data:
                    problems.append(f"{character}: especie desconocida {s}")
        for tier in TIERS:
            model = build(character, name, lines, tier, pre)
            trainers.append({"id": f"{tier[0]}_{character}", "tier": tier[0], "character": character, "name": name,
                             "team": model["team"]})
    doc = {"_info": INFO, "format": 1,
           "tiers": {t[0]: {"maxLevel": t[1], "ai": t[5]} for t in TIERS},
           "trainers": trainers}
    with open(os.path.join(OUT, "trainers.json"), "w", encoding="utf-8") as f:
        json.dump(doc, f, ensure_ascii=False, indent=2)
        f.write("\n")
    for p in problems:
        print("AVISO", p)
    print(len(trainers), "entrenadores en trainers.json")


if __name__ == "__main__":
    main()
