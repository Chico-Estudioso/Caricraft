"""Herramienta de la plantilla de entrenadores de la Mini Liga de CobbleCari (Caricraft).

La plantilla es UN solo fichero JSON: src/main/resources/data/caricraft/league/trainers.json (la que trae el mod). Un
servidor puede usar la suya copiándola a config/caricraft_league.json y ejecutando /caricraft liga recargar.
El formato está explicado en docs/LEAGUE_TRAINERS.md y en la clave "_guide" de la propia plantilla.

Uso:
  python3 tools/league_trainers.py check [plantilla.json] [--jar JAR_DE_COBBLEMON]
      Revisa una plantilla con los datos reales de Cobblemon (especies, etapas por nivel, habilidades, movimientos,
      objetos, sexo, IV/EV, naturalezas...). Sin ruta, revisa la del mod. Devuelve 1 si hay errores.
  python3 tools/league_trainers.py generate --force [--jar JAR_DE_COBBLEMON]
      Vuelve a crear los 48 entrenadores base (8 personajes x 6 categorías). OJO: sobrescribe trainers.json entero,
      así que borra lo que se haya añadido a mano. Solo hace falta si se cambian los personajes de este fichero.
  python3 tools/league_trainers.py guide
      Actualiza solo la clave "_guide" de trainers.json (sin tocar los entrenadores).

Diseño propio: ocho personajes que aparecen en todas las categorías; en cada una llevan la etapa evolutiva más alta que
su nivel máximo permite (la misma regla que se aplica a los Pokémon del jugador) y un equipo más grande y mejor preparado
cuanto más alta es la categoría.
"""
import glob
import json
import os
import sys
import zipfile
import zlib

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
NATURES = ["hardy", "lonely", "brave", "adamant", "naughty", "bold", "docile", "relaxed", "impish", "lax", "timid", "hasty",
           "serious", "jolly", "naive", "modest", "mild", "quiet", "bashful", "rash", "calm", "gentle", "sassy", "careful", "quirky"]
GENDERS = ["MALE", "FEMALE", "GENDERLESS"]
TERA_TYPES = ["normal", "fire", "water", "grass", "electric", "ice", "fighting", "poison", "ground", "flying", "psychic", "bug",
              "rock", "ghost", "dragon", "dark", "steel", "fairy", "stellar"]
TIER_IDS = [t[0] for t in TIERS]
TIER_MAX = {t[0]: t[1] for t in TIERS}
TEMPLATE_PATH = os.path.join(OUT, "trainers.json")
# Recomendaciones por categoría (no obligatorias; son las que siguen los entrenadores base).
TIER_HINTS = {
    "bronze": "nivel máximo 20 · 3 Pokémon · IV 12 · sin EV · sin objeto · IA casi al máximo",
    "silver": "nivel máximo 35 · 4 Pokémon · IV 20 · 128 EV en dos estadísticas · sin objeto · IA casi al máximo",
    "gold": "nivel máximo 50 · 5 Pokémon · IV 31 · EV 252/252/4 · con objeto · IA al máximo",
    "platinum": "nivel máximo 65 · 6 Pokémon · IV 31 · EV 252/252/4 · con objeto · IA al máximo",
    "master": "nivel máximo 80 · 6 Pokémon · IV 31 · EV 252/252/4 · con objeto · IA al máximo",
    "champion": "nivel máximo 100 · 6 Pokémon · IV 31 · EV 252/252/4 · con objeto · IA al máximo · solo se abre tras vencer "
                "a los campeones de las 4 regiones de COBBLEVERSE",
}

GUIDE = {
    "about": "Entrenadores de la Mini Liga de CobbleCari (Caricraft). Este bloque '_guide' es solo documentación: el mod no lo "
             "lee (cualquier clave que empiece por '_' se ignora, también dentro de un entrenador o de un Pokémon, así que "
             "sirven de comentario). Guía completa con ejemplos y un texto para pedírselo a otra IA: docs/LEAGUE_TRAINERS.md.",
    "where": "La plantilla del mod está en src/main/resources/data/caricraft/league/trainers.json. Para cambiarla en un "
             "servidor sin recompilar: copiarla a config/caricraft_league.json, editarla y usar /caricraft liga recargar "
             "(dice cuántos entrenadores se cargaron y por qué se descartó cada uno que falle).",
    "how_to_add": [
        "1. Copia un entrenador de la lista 'trainers' (o el de '_guide.template') y pégalo al final de la lista, con una coma entre entrenadores.",
        "2. Ponle un 'id' nuevo que no exista (recomendado: categoría_personaje, p. ej. gold_nuria).",
        "3. Elige su 'tier' (categoría) según la dificultad: bronze < silver < gold < platinum < master < champion.",
        "4. Escribe su 'name' y su equipo 'team' (de 1 a 6 Pokémon) con los campos de 'pokemon_fields'.",
        "5. Todos los Pokémon del rival van SIEMPRE al nivel máximo de su categoría y tienen que ser etapas que existan a ese nivel.",
        "6. Revisa el fichero: python3 tools/league_trainers.py check ruta/al/fichero.json (o /caricraft liga recargar en el servidor).",
    ],
    "trainer_fields": {
        "id": "OBLIGATORIO · texto único, en minúsculas y sin espacios (p. ej. 'gold_nuria'). Si se repite, el segundo se descarta.",
        "tier": "OBLIGATORIO · categoría (liga) a la que pertenece: bronze, silver, gold, platinum, master o champion. "
                "Marca la dificultad y el nivel máximo (ver 'tiers').",
        "name": "OBLIGATORIO · nombre visible en el combate y en el CariPhone (p. ej. 'Nuria, la jardinera').",
        "character": "opcional · personaje al que pertenece (p. ej. 'nuria'). Sirve para que el mismo personaje aparezca "
                     "mejorado en varias categorías. Si falta, se usa el id.",
        "team": "OBLIGATORIO · lista de 1 a 6 Pokémon (ver 'pokemon_fields'). El orden es el de salida al combate.",
        "ai": "opcional · IA de RCT solo para este entrenador; si falta, se usa la de su categoría en 'tiers'. "
              "Formato: {\"type\": \"rct\", \"data\": {\"moveBias\": 1.0, \"statusMoveBias\": 0.65, \"switchBias\": 1.0, \"maxSelectMargin\": 0.0}}.",
        "battleTheme": "opcional · música del combate (id de un sonido, p. ej. 'cobblemon:battle.pvn.default').",
    },
    "pokemon_fields": {
        "species": "OBLIGATORIO · especie de Cobblemon en minúsculas y sin espacios ni guiones raros: 'charizard', "
                   "'mrmime', 'ironvaliant'. Sin 'cobblemon:' (se añade solo).",
        "level": "recomendado · nivel = SIEMPRE el nivel máximo de la categoría (bronze 20, silver 35, gold 50, platinum 65, "
                 "master 80, champion 100). Los rivales combaten siempre a ese nivel: si falta o pone otro, el mod pone el máximo.",
        "gender": "recomendado · sexo: MALE (macho), FEMALE (hembra) o GENDERLESS (sin sexo), en mayúsculas. Tiene que ser "
                  "posible para la especie (Chansey solo FEMALE, Magnemite solo GENDERLESS). Si falta o no es posible, el mod "
                  "elige uno válido.",
        "nature": "recomendado · naturaleza en minúsculas e inglés: ver 'values.natures'. Si falta, al azar.",
        "ability": "recomendado · habilidad en minúsculas, inglés y sin espacios: 'intimidate', 'swiftswim', 'hugepower'. "
                   "Puede ser la oculta. Tiene que poder tenerla la especie.",
        "moveset": "OBLIGATORIO · de 1 a 4 movimientos en minúsculas, inglés y sin espacios ni guiones: 'flamethrower', "
                   "'uturn', 'closecombat', 'willowisp'. Deberían ser movimientos que la especie puede aprender.",
        "ivs": "recomendado · IV de 0 a 31 por estadística: {\"hp\":31,\"atk\":31,\"def\":31,\"spa\":31,\"spd\":31,\"spe\":31}. "
               "Las que falten valen 0.",
        "evs": "recomendado · EV de 0 a 252 por estadística y 510 como mucho en total: {\"atk\":252,\"spe\":252,\"hp\":4}. "
               "Las que falten valen 0. {} = sin EV.",
        "heldItem": "opcional · objeto equipado: un id ('life_orb', 'leftovers', 'choice_scarf') o una lista de ids (se usa el "
                    "primero que exista). Sin prefijo se entiende 'cobblemon:'; los objetos de Minecraft necesitan "
                    "'minecraft:' (p. ej. 'minecraft:stick').",
        "shiny": "opcional · true para que sea variocolor (solo estético). Por defecto false.",
        "aspects": "opcional · formas: [\"alolan\"], [\"galarian\"], [\"hisuian\"], [\"paldean\"]… (p. ej. Ninetales de Alola: "
                   "species 'ninetales' + aspects [\"alolan\"]).",
        "nickname": "opcional · mote (texto).",
    },
    "tiers": TIER_HINTS,
    "rules": [
        "Nivel: los rivales van SIEMPRE al nivel máximo de su categoría (bronze 20, silver 35, gold 50, platinum 65, master 80, "
        "champion 100). El mod lo fuerza al cargar.",
        "Etapa: solo especies que existan a ese nivel por su evolución (Charizard evoluciona al 36: no vale en bronze ni silver; "
        "Charmeleon, al 16, sí vale en bronze). Si no, el entrenador se descarta al cargar.",
        "Evoluciones sin nivel (piedra, amistad, intercambio) se permiten, pero los entrenadores base no las usan antes de silver.",
        "Sin legendarios, míticos ni ultraentes (no es obligatorio, pero es la norma de la liga; el comprobador avisa).",
        "Cada categoría necesita al menos 5 entrenadores (cada semana salen 5 al azar). Cuantos más, más variedad.",
        "Los objetos de la mochila no se usan en la liga.",
    ],
    "values": {
        "natures": NATURES,
        "stats": list(STATS),
        "gender": GENDERS,
    },
    "ai_help": "IA de RCT (type 'rct'): moveBias y switchBias de 0 a 1 (1 = elige siempre el mejor movimiento / cambio), "
               "statusMoveBias de 0 a 1 (cuánto usa movimientos de estado), maxSelectMargin (0 = sin margen de error). "
               "Bronze y silver vienen 'casi al máximo' (0.95 / 0.6 / 0.95 / 0.05) y el resto 'al máximo' (1.0 / 0.65 / 1.0 / 0.0). "
               "Para subir o bajar la dificultad de una categoría, cambia su 'ai' en 'tiers'.",
    "template": {
        "id": "gold_nuria",
        "tier": "gold",
        "character": "nuria",
        "name": "Nuria, la jardinera",
        "team": [
            {"species": "venusaur", "level": 50, "gender": "FEMALE", "nature": "modest", "ability": "chlorophyll",
             "moveset": ["gigadrain", "sludgebomb", "sleeppowder", "synthesis"],
             "ivs": {"hp": 31, "atk": 31, "def": 31, "spa": 31, "spd": 31, "spe": 31},
             "evs": {"spa": 252, "spe": 252, "hp": 4}, "heldItem": "black_sludge"},
            {"species": "ninetales", "aspects": ["alolan"], "level": 50, "gender": "FEMALE", "nature": "timid",
             "ability": "snowwarning", "moveset": ["blizzard", "moonblast", "auroraveil", "freezedry"],
             "ivs": {"hp": 31, "atk": 31, "def": 31, "spa": 31, "spd": 31, "spe": 31},
             "evs": {"spa": 252, "spe": 252, "hp": 4}, "heldItem": "light_clay"},
        ],
    },
}


def cobblemon_jar(args):
    if "--jar" in args:
        return args[args.index("--jar") + 1]
    patterns = [os.path.join(ROOT, ".gradle", "loom-cache", "remapped_mods", "**", "*.jar"),
                os.path.join(ROOT, "build", "loom-cache", "remapped_working", "*.jar")]
    for pattern in patterns:
        found = [f for f in glob.glob(pattern, recursive=True) if "cobblemon" in f.lower() and "fabric" in f.lower()
                 and "sources" not in f]
        if found:
            return found[0]
    sys.exit("No encuentro el JAR de Cobblemon (ejecuta antes ./gradlew build o pásalo con --jar).")


class Cobblemon:
    """Lo que hace falta de los datos de Cobblemon para revisar entrenadores."""

    def __init__(self, jar):
        self.species = {}
        self.lang = {}
        with zipfile.ZipFile(jar) as z:
            for name in z.namelist():
                if name.startswith("data/cobblemon/species/") and name.endswith(".json"):
                    self.species[os.path.basename(name)[:-5]] = json.loads(z.read(name))
            self.lang = json.loads(z.read("assets/cobblemon/lang/en_us.json"))
        self.pre = {}
        for species, d in self.species.items():
            for evo in d.get("evolutions", []) or []:
                result = str(evo.get("result", "")).split(" ")[0]
                level = 0
                for req in evo.get("requirements", []) or []:
                    if req.get("variant") == "level":
                        level = max(level, int(req.get("minLevel", 0)))
                self.pre.setdefault(result, (species, level))

    def min_level(self, species):
        return min_level(species, self.pre)

    def data(self, species, aspects=()):
        """Datos de la especie o, si se piden aspectos (alolan, galarian…), los de esa forma encima de los de la especie."""
        base = self.species.get(species, {})
        for form in base.get("forms", []) or []:
            if aspects and set(form.get("aspects", []) or []) & set(aspects):
                return {**base, **{k: v for k, v in form.items() if k in ("abilities", "moves", "maleRatio")}}
        return base

    def has_form(self, species, aspects):
        return any(set(f.get("aspects", []) or []) & set(aspects) for f in self.species.get(species, {}).get("forms", []) or [])

    def learnable(self, species, aspects=()):
        out = set()
        for entry in self.data(species, aspects).get("moves", []) or []:
            out.add(entry.split(":", 1)[-1])
        return out

    def levelup(self, species, max_level):
        """Movimientos que aprende subiendo de nivel hasta max_level, del más alto al más bajo."""
        out = []
        for entry in self.species.get(species, {}).get("moves", []) or []:
            head, _, move = entry.partition(":")
            if head.isdigit() and int(head) <= max_level:
                out.append((int(head), move))
        out.sort(key=lambda x: -x[0])
        return [m for _, m in out]

    def ability_list(self, species):
        return list(self.species.get(species, {}).get("abilities", []) or [])

    def abilities(self, species, aspects=()):
        return {a.split(":", 1)[-1] for a in self.data(species, aspects).get("abilities", []) or []}

    def male_ratio(self, species):
        return float(self.species.get(species, {}).get("maleRatio", 0.5))

    def labels(self, species):
        return set(self.species.get(species, {}).get("labels", []) or [])

    def move_exists(self, move):
        return f"cobblemon.move.{move}" in self.lang

    def ability_exists(self, ability):
        return f"cobblemon.ability.{ability}" in self.lang

    def item_exists(self, item):
        if ":" in item and not item.startswith("cobblemon:"):
            return None  # de Minecraft u otro mod: no se puede comprobar aquí
        return f"item.cobblemon.{item.split(':', 1)[-1]}" in self.lang


def load_species(jar):
    c = Cobblemon(jar)
    return c.species, c.pre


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


# Movimientos flojos que no se usan para rellenar huecos.
WEAK_MOVES = {"growl", "tailwhip", "leer", "sandattack", "splash", "harden", "defensecurl", "focusenergy", "smokescreen",
              "withdraw", "stringshot", "poisonpowder", "kinesis", "teleport", "celebrate", "babydolleyes", "charm",
              "tickle", "featherdance", "screech", "minimize", "doubleteam", "lockon", "mindreader", "odorsleuth",
              "foresight", "helpinghand", "followme", "afteryou", "sweetscent", "playnice", "confide", "lunge",
              "astonish", "absorb", "wrap", "bind", "constrict", "leechlife", "peck", "pound", "scratch", "tackle",
              "ember", "watergun", "thundershock", "gust", "lick", "bubble", "powdersnow", "fairywind", "growth",
              "endure", "detect", "protect", "rest", "sleeptalk", "snore", "camouflage", "conversion", "mimic"}


def stage_ability(cob, species, final, wanted):
    """La habilidad pedida si la especie la tiene; si no, la del mismo hueco (normal u oculta) de su lista."""
    own = cob.ability_list(species)
    names = [a.split(":", 1)[-1] for a in own]
    if wanted in names or not own:
        return wanted
    final_list = cob.ability_list(final)
    hidden = any(a == "h:" + wanted for a in final_list)
    if hidden:
        for a in own:
            if a.startswith("h:"):
                return a[2:]
    plain = [a for a in own if not a.startswith("h:")]
    idx = next((i for i, a in enumerate(a for a in final_list if not a.startswith("h:")) if a == wanted), 0)
    return (plain[idx] if idx < len(plain) else (plain or own)[0]).split(":", 1)[-1]


def stage_moves(cob, species, wanted, max_level):
    """Los movimientos pedidos que la especie aprende; los huecos, con sus mejores movimientos por nivel."""
    learn = cob.learnable(species)
    moves = [m for m in wanted if m in learn]
    for m in cob.levelup(species, max_level):
        if len(moves) >= 4:
            break
        if m not in moves and m not in WEAK_MOVES:
            moves.append(m)
    return moves[:4] or wanted[:4]


def gender_for(cob, species, key):
    ratio = cob.male_ratio(species)
    if ratio < 0:
        return "GENDERLESS"
    roll = (zlib.crc32(key.encode()) % 1000) / 1000.0
    return "MALE" if roll < ratio else "FEMALE"


def build(cob, trainer_id, lines, tier, character):
    tier_id, max_level, size, iv, ev, ai, items = tier
    chosen = lines[:size]
    if tier_id == "champion":
        chosen = [ACES[character]] + lines[:size - 1]
    team = []
    for i, ln in enumerate(chosen):
        species = pick_stage(ln["stages"], max_level, cob.pre)
        final = ln["stages"][-1]
        evs = {}
        if ev:
            for stat in ln["evs"].split(","):
                evs[stat] = ev
            spare = next(s for s in ("hp", "spe", "def", "spd", "atk", "spa") if s not in evs)
            evs[spare] = 4 if ev == 252 else 0
            evs = {k: v for k, v in evs.items() if v > 0}
        entry = {"species": species, "level": max_level, "gender": gender_for(cob, species, f"{trainer_id}#{i}"),
                 "nature": ln["nature"], "ability": stage_ability(cob, species, final, ln["ability"]),
                 "moveset": stage_moves(cob, species, ln["moves"], max_level),
                 "ivs": {s: iv for s in STATS}, "evs": evs}
        if items and ln["item"]:
            entry["heldItem"] = ln["item"]
        team.append(entry)
    return team


def write(doc):
    with open(TEMPLATE_PATH, "w", encoding="utf-8") as f:
        json.dump(doc, f, ensure_ascii=False, indent=2)
        f.write("\n")


def generate(args):
    if "--force" not in args and os.path.exists(TEMPLATE_PATH):
        sys.exit("trainers.json ya existe y 'generate' lo sobrescribiría entero (se perdería lo añadido a mano).\n"
                 "Si de verdad quieres regenerar los entrenadores base: python3 tools/league_trainers.py generate --force")
    cob = Cobblemon(cobblemon_jar(args))
    trainers = []
    for character, name, lines in CHARACTERS:
        for ln in lines + [ACES[character]]:
            for s in ln["stages"]:
                if s not in cob.species:
                    print("AVISO", character, "especie desconocida", s)
        for tier in TIERS:
            tid = f"{tier[0]}_{character}"
            trainers.append({"id": tid, "tier": tier[0], "character": character, "name": name,
                             "team": build(cob, tid, lines, tier, character)})
    doc = {"_guide": GUIDE, "format": 1,
           "tiers": {t[0]: {"maxLevel": t[1], "ai": t[5]} for t in TIERS},
           "trainers": trainers}
    write(doc)
    print(len(trainers), "entrenadores en", TEMPLATE_PATH)
    return check([TEMPLATE_PATH] + args)


def guide(args):
    with open(TEMPLATE_PATH, encoding="utf-8") as f:
        doc = json.load(f)
    doc.pop("_info", None)
    rest = {k: v for k, v in doc.items() if k != "_guide"}
    write({"_guide": GUIDE, **rest})
    print("_guide actualizado en", TEMPLATE_PATH)
    return 0


def check(args):
    """Revisa una plantilla. Errores = el mod descartaría al entrenador; avisos = se carga, pero conviene corregirlo."""
    paths = [a for a in args if a.endswith(".json")]
    path = paths[0] if paths else TEMPLATE_PATH
    cob = Cobblemon(cobblemon_jar(args))
    errors, warnings = [], []
    try:
        with open(path, encoding="utf-8") as f:
            doc = json.load(f)
    except json.JSONDecodeError as e:
        print(f"ERROR: {path} no es un JSON válido: {e}")
        return 1
    tiers = doc.get("tiers", {})
    for t in TIER_IDS:
        if t not in tiers:
            warnings.append(f"'tiers' no tiene '{t}' (se usará la IA por defecto de rctapi)")
        elif tiers[t].get("maxLevel") not in (None, TIER_MAX[t]):
            warnings.append(f"tiers.{t}.maxLevel es {tiers[t].get('maxLevel')}, pero el mod usa {TIER_MAX[t]} (no se puede cambiar aquí)")
    seen = set()
    per_tier = {t: 0 for t in TIER_IDS}
    for n, t in enumerate(doc.get("trainers", []), 1):
        if not isinstance(t, dict):
            errors.append(f"entrada {n}: no es un objeto {{ … }}")
            continue
        tid = str(t.get("id", "")).strip()
        label = tid or f"entrada {n}"

        def err(msg):
            errors.append(f"{label}: {msg}")

        def warn(msg):
            warnings.append(f"{label}: {msg}")

        if not tid:
            err("falta 'id'")
        elif tid in seen:
            err("el id está repetido")
        seen.add(tid)
        tier = str(t.get("tier", "")).lower()
        if tier not in TIER_IDS:
            err(f"'tier' = '{t.get('tier')}' no vale: usa {', '.join(TIER_IDS)}")
            continue
        per_tier[tier] += 1
        if not str(t.get("name", "")).strip():
            warn("sin 'name' (se verá el id)")
        team = t.get("team", [])
        if not isinstance(team, list) or not 1 <= len(team) <= 6:
            err("'team' tiene que llevar de 1 a 6 Pokémon")
            continue
        max_level = TIER_MAX[tier]
        names = [str(m.get("species", "")).split(":")[-1].lower() for m in team if isinstance(m, dict)]
        if len(set(names)) != len(names):
            warn("repite especie dentro del equipo")
        for i, mon in enumerate(team, 1):
            where = f"Pokémon {i}"
            if not isinstance(mon, dict):
                err(f"{where} no es un objeto {{ … }}")
                continue
            species = str(mon.get("species", "")).split(":")[-1].lower()
            where = f"Pokémon {i} ({species or '¿?'})"
            if species not in cob.species:
                err(f"{where}: la especie no existe en Cobblemon")
                continue
            level = mon.get("level", max_level)
            if not isinstance(level, int) or level < 1:
                err(f"{where}: 'level' tiene que ser un número entero")
                continue
            if level != max_level:
                warn(f"{where}: nivel {level}; los rivales van siempre al máximo de la categoría y el mod lo pondrá al {max_level}")
                level = max_level
            need = cob.min_level(species)
            if need > level:
                err(f"{where}: esa etapa existe desde el nivel {need} y va al {level} (usa una etapa anterior)")
            if cob.labels(species) & {"legendary", "mythical", "ultra_beast"}:
                warn(f"{where}: es legendario/mítico/ultraente (la liga no los usa)")
            aspects = [a for a in mon.get("aspects", []) or [] if isinstance(a, str)]
            if aspects and not cob.has_form(species, aspects):
                warn(f"{where}: {species} no tiene la forma {aspects} (se usará la normal)")
            gender = mon.get("gender")
            ratio = cob.male_ratio(species)
            if gender is None:
                warn(f"{where}: sin 'gender' (el mod elegirá uno)")
            elif gender not in GENDERS:
                err(f"{where}: 'gender' = '{gender}': usa MALE, FEMALE o GENDERLESS (en mayúsculas)")
            elif (gender == "GENDERLESS") != (ratio < 0) or (gender == "MALE" and ratio == 0) or (gender == "FEMALE" and ratio == 1):
                warn(f"{where}: esa especie no puede ser {gender} (el mod lo corregirá)")
            nature = mon.get("nature")
            if nature is not None and str(nature).split(":")[-1] not in NATURES:
                err(f"{where}: naturaleza '{nature}' desconocida")
            ability = mon.get("ability")
            if ability:
                ab = str(ability).split(":")[-1]
                if not cob.ability_exists(ab):
                    err(f"{where}: habilidad '{ability}' desconocida")
                elif ab not in cob.abilities(species, aspects):
                    warn(f"{where}: {species} no tiene la habilidad '{ab}' (puede: {', '.join(sorted(cob.abilities(species, aspects)))})")
            moves = mon.get("moveset", [])
            if not isinstance(moves, list) or not 1 <= len(moves) <= 4:
                err(f"{where}: 'moveset' tiene que llevar de 1 a 4 movimientos")
                moves = []
            if len(set(moves)) != len(moves):
                warn(f"{where}: movimientos repetidos")
            learn = cob.learnable(species, aspects)
            for mv in moves:
                m = str(mv).split(":")[-1]
                if not cob.move_exists(m):
                    err(f"{where}: movimiento '{mv}' desconocido")
                elif learn and m not in learn:
                    warn(f"{where}: {species} no aprende '{m}'")
            for key, cap in (("ivs", 31), ("evs", 252)):
                stats = mon.get(key, {})
                if not isinstance(stats, dict):
                    err(f"{where}: '{key}' tiene que ser un objeto {{\"hp\": …}}")
                    continue
                for stat, value in stats.items():
                    if stat not in STATS:
                        err(f"{where}: '{key}.{stat}' no existe; usa {', '.join(STATS)}")
                    elif not isinstance(value, int) or not 0 <= value <= cap:
                        err(f"{where}: '{key}.{stat}' = {value}; tiene que estar entre 0 y {cap}")
                if key == "evs" and sum(v for v in stats.values() if isinstance(v, int)) > 510:
                    err(f"{where}: los EV suman más de 510")
            held = mon.get("heldItem")
            if held:
                for item in held if isinstance(held, list) else [held]:
                    ok = cob.item_exists(str(item))
                    if ok is False:
                        err(f"{where}: objeto '{item}' desconocido")
            for aspect in mon.get("aspects", []) or []:
                if not isinstance(aspect, str):
                    err(f"{where}: 'aspects' tiene que ser una lista de textos")
    for t, count in per_tier.items():
        if count < 5:
            warnings.append(f"la categoría {t} tiene {count} entrenadores (cada semana se eligen 5)")
    for w in warnings:
        print("AVISO ", w)
    for e in errors:
        print("ERROR ", e)
    total = len(doc.get("trainers", []))
    print(f"{path}: {total} entrenadores · {len(errors)} errores · {len(warnings)} avisos")
    return 1 if errors else 0


def main():
    args = sys.argv[1:]
    command = args[0] if args else "check"
    rest = args[1:]
    if command == "check":
        return check(rest)
    if command == "generate":
        return generate(rest)
    if command == "guide":
        return guide(rest)
    print(__doc__)
    return 2


if __name__ == "__main__":
    sys.exit(main())
