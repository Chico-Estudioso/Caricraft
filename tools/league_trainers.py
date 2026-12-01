"""Genera los entrenadores de la Mini Liga de CobbleCari (formato de equipo de rctapi). Diseño propio.

Uso: python3 tools/league_trainers.py  (escribe src/main/resources/data/caricraft/league/*.json y roster.json)
"""
import json
import os

OUT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "data", "caricraft", "league")

# categoría: (nivel, IV, ia)
TIERS = {
    "bronze": (30, 15, {"type": "rct", "data": {"maxSelectMargin": 0.2}}),
    "silver": (45, 22, {"type": "rct", "data": {"maxSelectMargin": 0.12}}),
    "gold": (60, 31, {"type": "cbl", "data": {"skill": 3}}),
    "platinum": (75, 31, {"type": "cbl", "data": {"skill": 4}}),
    "master": (90, 31, {"type": "cbl", "data": {"skill": 5}}),
}

# Cada Pokémon: especie, naturaleza, habilidad, movimientos, objeto, EV (ej. "atk,spe")
def mon(species, nature, ability, moves, item=None, evs="hp,atk"):
    return {"species": species, "nature": nature, "ability": ability, "moves": moves, "item": item, "evs": evs}

TRAINERS = {
    "bronze": [
        ("bronze_lia", "Novata Lía", [
            mon("pidgeotto", "jolly", "keeneye", ["aerialace", "quickattack", "uturn", "featherdance"], evs="atk,spe"),
            mon("growlithe", "adamant", "intimidate", ["firefang", "bite", "takedown", "roar"], evs="atk,spe"),
            mon("marill", "adamant", "hugepower", ["aquatail", "playrough", "rollout", "defensecurl"], evs="hp,atk")]),
        ("bronze_teo", "Montañero Teo", [
            mon("graveler", "adamant", "sturdy", ["rockslide", "bulldoze", "defensecurl", "rollout"], evs="hp,atk"),
            mon("machoke", "adamant", "guts", ["lowkick", "knockoff", "bulkup", "rocktomb"], evs="hp,atk"),
            mon("onix", "impish", "sturdy", ["rockslide", "dig", "screech", "stealthrock"], evs="hp,def")]),
        ("bronze_sara", "Botánica Sara", [
            mon("ivysaur", "modest", "overgrow", ["razorleaf", "sludge", "leechseed", "sleeppowder"], evs="spa,spe"),
            mon("gloom", "bold", "chlorophyll", ["megadrain", "acid", "stunspore", "moonlight"], evs="hp,def"),
            mon("skiploom", "jolly", "chlorophyll", ["bulletseed", "acrobatics", "leechseed", "stunspore"], evs="atk,spe")]),
        ("bronze_dani", "Marinero Dani", [
            mon("wartortle", "bold", "torrent", ["waterpulse", "bite", "rapidspin", "protect"], evs="hp,def"),
            mon("magneton", "modest", "sturdy", ["spark", "thunderwave", "flashcannon", "mirrorshot"], evs="spa,spe"),
            mon("kingler", "adamant", "hypercutter", ["crabhammer", "stomp", "metalclaw", "harden"], evs="atk,spe")]),
    ],
    "silver": [
        ("silver_rocio", "Cazadora Rocío", [
            mon("arcanine", "adamant", "intimidate", ["flareblitz", "extremespeed", "crunch", "willowisp"], "leftovers", "atk,spe"),
            mon("jolteon", "timid", "voltabsorb", ["thunderbolt", "shadowball", "voltswitch", "thunderwave"], None, "spa,spe"),
            mon("vaporeon", "bold", "waterabsorb", ["scald", "icebeam", "wish", "protect"], "leftovers", "hp,def"),
            mon("espeon", "timid", "magicbounce", ["psychic", "shadowball", "calmmind", "morningsun"], None, "spa,spe")]),
        ("silver_hugo", "Karateka Hugo", [
            mon("machamp", "adamant", "noguard", ["dynamicpunch", "stoneedge", "knockoff", "bulletpunch"], "sitrus_berry", "hp,atk"),
            mon("hitmonchan", "jolly", "ironfist", ["drainpunch", "machpunch", "icepunch", "thunderpunch"], None, "atk,spe"),
            mon("primeape", "jolly", "defiant", ["closecombat", "uturn", "stoneedge", "bulkup"], None, "atk,spe"),
            mon("heracross", "jolly", "guts", ["megahorn", "closecombat", "stoneedge", "knockoff"], None, "atk,spe")]),
        ("silver_ines", "Psíquica Inés", [
            mon("alakazam", "timid", "magicguard", ["psychic", "shadowball", "focusblast", "calmmind"], "life_orb", "spa,spe"),
            mon("slowbro", "bold", "regenerator", ["scald", "psyshock", "slackoff", "thunderwave"], "leftovers", "hp,def"),
            mon("gardevoir", "modest", "trace", ["moonblast", "psychic", "mysticalfire", "calmmind"], None, "spa,spe"),
            mon("hypno", "calm", "insomnia", ["psychic", "thunderpunch", "toxic", "nastyplot"], None, "hp,spd")]),
        ("silver_marco", "Domador Marco", [
            mon("gyarados", "jolly", "intimidate", ["waterfall", "earthquake", "dragondance", "icefang"], "leftovers", "atk,spe"),
            mon("tauros", "jolly", "sheerforce", ["bodyslam", "earthquake", "rockslide", "zenheadbutt"], None, "atk,spe"),
            mon("ninetales", "timid", "flashfire", ["flamethrower", "extrasensory", "willowisp", "nastyplot"], None, "spa,spe"),
            mon("sandslash", "adamant", "sandrush", ["earthquake", "rockslide", "swordsdance", "knockoff"], None, "atk,spe")]),
    ],
    "gold": [
        ("gold_alba", "Capitana Alba (lluvia)", [
            mon("pelipper", "bold", "drizzle", ["hurricane", "scald", "uturn", "roost"], "damp_rock", "hp,def"),
            mon("kingdra", "modest", "swiftswim", ["hydropump", "dracometeor", "icebeam", "raindance"], "life_orb", "spa,spe"),
            mon("ludicolo", "modest", "swiftswim", ["hydropump", "gigadrain", "icebeam", "fakeout"], None, "spa,spe"),
            mon("ferrothorn", "relaxed", "ironbarbs", ["gyroball", "powerwhip", "leechseed", "stealthrock"], "leftovers", "hp,def"),
            mon("jolteon", "timid", "voltabsorb", ["thunder", "voltswitch", "shadowball", "hypervoice"], "choice_specs", "spa,spe")]),
        ("gold_iker", "Ranchero Iker (sol)", [
            mon("torkoal", "bold", "drought", ["lavaplume", "stealthrock", "rapidspin", "yawn"], "heat_rock", "hp,def"),
            mon("venusaur", "modest", "chlorophyll", ["gigadrain", "sludgebomb", "sleeppowder", "growth"], "life_orb", "spa,spe"),
            mon("charizard", "timid", "solarpower", ["fireblast", "airslash", "solarbeam", "roost"], "heavy_duty_boots", "spa,spe"),
            mon("exeggutor", "modest", "chlorophyll", ["leafstorm", "psychic", "sleeppowder", "gigadrain"], None, "spa,spe"),
            mon("arcanine", "adamant", "intimidate", ["flareblitz", "extremespeed", "closecombat", "morningsun"], None, "atk,spe")]),
        ("gold_nora", "Arqueóloga Nora (arena)", [
            mon("tyranitar", "adamant", "sandstream", ["stoneedge", "crunch", "earthquake", "dragondance"], "smooth_rock", "hp,atk"),
            mon("excadrill", "jolly", "sandrush", ["earthquake", "ironhead", "rapidspin", "swordsdance"], "life_orb", "atk,spe"),
            mon("hippowdon", "impish", "sandstream", ["earthquake", "slackoff", "stealthrock", "whirlwind"], "leftovers", "hp,def"),
            mon("skarmory", "impish", "sturdy", ["bravebird", "roost", "spikes", "whirlwind"], "rocky_helmet", "hp,def"),
            mon("sandslash", "jolly", "sandrush", ["earthquake", "stoneedge", "knockoff", "swordsdance"], None, "atk,spe")]),
        ("gold_leo", "Velocista Leo", [
            mon("crobat", "jolly", "innerfocus", ["bravebird", "uturn", "roost", "taunt"], "heavy_duty_boots", "atk,spe"),
            mon("weavile", "jolly", "pressure", ["knockoff", "iciclecrash", "iceshard", "swordsdance"], "life_orb", "atk,spe"),
            mon("starmie", "timid", "naturalcure", ["hydropump", "psyshock", "icebeam", "rapidspin"], None, "spa,spe"),
            mon("electrode", "timid", "aftermath", ["thunderbolt", "voltswitch", "foulplay", "taunt"], None, "spa,spe"),
            mon("aerodactyl", "jolly", "rockhead", ["stoneedge", "earthquake", "doubleedge", "stealthrock"], "focus_sash", "atk,spe")]),
    ],
    "platinum": [
        ("platinum_vera", "Estratega Vera", [
            mon("gliscor", "impish", "poisonheal", ["earthquake", "knockoff", "protect", "toxic"], None, "hp,def"),
            mon("rotom", "timid", "levitate", ["thunderbolt", "shadowball", "voltswitch", "willowisp"], "leftovers", "spa,spe"),
            mon("clefable", "bold", "magicguard", ["moonblast", "flamethrower", "softboiled", "calmmind"], "life_orb", "hp,def"),
            mon("swampert", "relaxed", "torrent", ["earthquake", "waterfall", "stealthrock", "flipturn"], "leftovers", "hp,def"),
            mon("scizor", "adamant", "technician", ["bulletpunch", "uturn", "knockoff", "swordsdance"], "choice_band", "hp,atk"),
            mon("dragonite", "adamant", "multiscale", ["dragondance", "extremespeed", "earthquake", "firepunch"], "heavy_duty_boots", "atk,spe")]),
        ("platinum_oscar", "Dragonero Óscar", [
            mon("garchomp", "jolly", "roughskin", ["earthquake", "dragonclaw", "stoneedge", "swordsdance"], "life_orb", "atk,spe"),
            mon("salamence", "naive", "moxie", ["dragondance", "outrage", "earthquake", "fireblast"], None, "atk,spe"),
            mon("haxorus", "jolly", "moldbreaker", ["dragondance", "outrage", "earthquake", "poisonjab"], "lum_berry", "atk,spe"),
            mon("hydreigon", "timid", "levitate", ["dracometeor", "darkpulse", "flamethrower", "uturn"], "choice_specs", "spa,spe"),
            mon("flygon", "jolly", "levitate", ["earthquake", "outrage", "uturn", "defog"], "choice_scarf", "atk,spe"),
            mon("kingdra", "modest", "sniper", ["dracometeor", "hydropump", "icebeam", "focusenergy"], "scope_lens", "spa,spe")]),
        ("platinum_luna", "Hada Luna", [
            mon("togekiss", "timid", "serenegrace", ["airslash", "dazzlinggleam", "roost", "nastyplot"], "leftovers", "spa,spe"),
            mon("sylveon", "modest", "pixilate", ["hypervoice", "shadowball", "wish", "protect"], "leftovers", "hp,spa"),
            mon("azumarill", "adamant", "hugepower", ["aquajet", "playrough", "knockoff", "bellydrum"], "sitrus_berry", "hp,atk"),
            mon("mimikyu", "jolly", "disguise", ["playrough", "shadowclaw", "shadowsneak", "swordsdance"], "life_orb", "atk,spe"),
            mon("whimsicott", "timid", "prankster", ["moonblast", "gigadrain", "uturn", "encore"], None, "spa,spe"),
            mon("granbull", "adamant", "intimidate", ["playrough", "earthquake", "thunderwave", "healbell"], "leftovers", "hp,atk")]),
        ("platinum_rubén", "Acerero Rubén", [
            mon("metagross", "jolly", "clearbody", ["meteormash", "earthquake", "bulletpunch", "icepunch"], "life_orb", "atk,spe"),
            mon("aegislash", "quiet", "stancechange", ["shadowball", "flashcannon", "shadowsneak", "kingsshield"], "leftovers", "hp,spa"),
            mon("excadrill", "jolly", "moldbreaker", ["earthquake", "ironhead", "rockslide", "rapidspin"], "choice_scarf", "atk,spe"),
            mon("magnezone", "modest", "magnetpull", ["thunderbolt", "flashcannon", "voltswitch", "bodypress"], "assault_vest", "hp,spa"),
            mon("corviknight", "impish", "pressure", ["bravebird", "bodypress", "roost", "defog"], "leftovers", "hp,def"),
            mon("lucario", "timid", "innerfocus", ["aurasphere", "flashcannon", "nastyplot", "vacuumwave"], "life_orb", "spa,spe")]),
    ],
    "master": [
        ("master_cari", "Maestra Cari", [
            mon("dragonite", "adamant", "multiscale", ["dragondance", "extremespeed", "earthquake", "roost"], "heavy_duty_boots", "atk,spe"),
            mon("gholdengo", "timid", "goodasgold", ["makeitrain", "shadowball", "nastyplot", "recover"], "leftovers", "spa,spe"),
            mon("kingambit", "adamant", "supremeoverlord", ["kowtowcleave", "ironhead", "suckerpunch", "swordsdance"], "leftovers", "hp,atk"),
            mon("greattusk", "jolly", "protosynthesis", ["headlongrush", "closecombat", "icespinner", "rapidspin"], "choice_band", "atk,spe"),
            mon("gliscor", "impish", "poisonheal", ["earthquake", "knockoff", "uturn", "toxic"], None, "hp,def"),
            mon("primarina", "modest", "liquidvoice", ["moonblast", "hypervoice", "psychicnoise", "calmmind"], "leftovers", "hp,spa")]),
        ("master_dario", "Maestro Darío", [
            mon("garchomp", "jolly", "roughskin", ["earthquake", "scaleshot", "stoneedge", "swordsdance"], "loaded_dice", "atk,spe"),
            mon("volcarona", "timid", "flamebody", ["quiverdance", "fierydance", "bugbuzz", "gigadrain"], "heavy_duty_boots", "spa,spe"),
            mon("toxapex", "bold", "regenerator", ["scald", "toxic", "recover", "haze"], "black_sludge", "hp,def"),
            mon("dragapult", "jolly", "infiltrator", ["dragondarts", "phantomforce", "uturn", "dragondance"], "choice_band", "atk,spe"),
            mon("corviknight", "impish", "pressure", ["bravebird", "bodypress", "roost", "defog"], "rocky_helmet", "hp,def"),
            mon("rotom", "bold", "levitate", ["hydropump", "voltswitch", "willowisp", "painsplit"], "leftovers", "hp,def")]),
        ("master_elena", "Maestra Elena", [
            mon("tyranitar", "adamant", "sandstream", ["stoneedge", "knockoff", "earthquake", "dragondance"], "lum_berry", "atk,spe"),
            mon("excadrill", "jolly", "sandrush", ["earthquake", "ironhead", "rockslide", "swordsdance"], "life_orb", "atk,spe"),
            mon("clefable", "bold", "magicguard", ["moonblast", "flamethrower", "moonlight", "stealthrock"], "leftovers", "hp,def"),
            mon("weavile", "jolly", "pressure", ["tripleaxel", "knockoff", "iceshard", "swordsdance"], "heavy_duty_boots", "atk,spe"),
            mon("hydreigon", "timid", "levitate", ["dracometeor", "darkpulse", "flashcannon", "nastyplot"], "life_orb", "spa,spe"),
            mon("hippowdon", "impish", "sandstream", ["earthquake", "slackoff", "stealthrock", "whirlwind"], "leftovers", "hp,def")]),
        ("master_carlos", "Maestro Carlos", [
            mon("baxcalibur", "adamant", "thermalexchange", ["glaiverush", "iciclecrash", "earthquake", "dragondance"], "loaded_dice", "atk,spe"),
            mon("annihilape", "careful", "defiant", ["ragefist", "drainpunch", "bulkup", "taunt"], "leftovers", "hp,spd"),
            mon("ironvaliant", "timid", "quarkdrive", ["moonblast", "closecombat", "knockoff", "calmmind"], "life_orb", "spa,spe"),
            mon("garganacl", "careful", "purifyingsalt", ["saltcure", "recover", "stealthrock", "protect"], "leftovers", "hp,spd"),
            mon("gholdengo", "modest", "goodasgold", ["makeitrain", "shadowball", "trick", "focusblast"], "choice_scarf", "spa,spe"),
            mon("dondozo", "impish", "unaware", ["wavecrash", "bodypress", "rest", "curse"], "leftovers", "hp,def")]),
    ],
}

STAT = {"hp": "hp", "atk": "atk", "def": "def", "spa": "spa", "spd": "spd", "spe": "spe"}


def model(tier, name, team):
    level, iv, ai = TIERS[tier]
    out = []
    for m in team:
        evs = {s: 252 for s in m["evs"].split(",")}
        third = next(s for s in ("hp", "spe", "def", "spd", "atk", "spa") if s not in evs)
        evs[third] = 4
        entry = {"species": m["species"], "level": level, "nature": m["nature"], "ability": m["ability"],
                 "moveset": m["moves"], "ivs": {s: iv for s in STAT}, "evs": evs}
        if m["item"]:
            entry["heldItem"] = [m["item"]]
        out.append(entry)
    return {"name": name, "ai": ai, "battleRules": {"maxItemUses": 0}, "bag": [], "team": out}


def main():
    os.makedirs(OUT, exist_ok=True)
    roster = []
    for tier, trainers in TRAINERS.items():
        for tid, name, team in trainers:
            tid = tid.replace("ú", "u").replace("é", "e")
            with open(os.path.join(OUT, tid + ".json"), "w", encoding="utf-8") as f:
                json.dump(model(tier, name, team), f, ensure_ascii=False, indent=2)
                f.write("\n")
            roster.append({"id": tid, "tier": tier, "name": name, "size": len(team)})
    with open(os.path.join(OUT, "roster.json"), "w", encoding="utf-8") as f:
        json.dump(roster, f, ensure_ascii=False, indent=2)
        f.write("\n")
    print(len(roster), "entrenadores")


if __name__ == "__main__":
    main()
