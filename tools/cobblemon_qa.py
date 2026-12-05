#!/usr/bin/env python3
"""
QA con Cobblemon real: monta un servidor y un cliente de producción mínimos (Cobblemon, CobbleDollars, Fabric API,
Kotlin, Architectury y Caricraft) y juega un guion de QaAutomation en el cliente. En el entorno de desarrollo no se
puede cargar Cobblemon, así que esta es la forma de ver los modelos 3D y probar las compras de verdad.

Requisitos:
- Un servidor COBBLEVERSE preparado con tools/cobbleverse_server_test.py (de ahí salen los mods y las librerías).
- `./gradlew build remapQaJar` (JAR del mod y JAR de QA remapeados).
- La caché de Loom con el cliente 1.21.1 (cualquier `./gradlew runClient` previo la deja) y, sin pantalla, xvfb-run.

Uso:
    python3 tools/cobblemon_qa.py /ruta/servidor_cobbleverse /ruta/trabajo W

El rol W recorre el Mercado (pestaña Cobbleverse) y el CobbleCentro: regalo, compra, venta, modelos 3D e
intercambio prodigioso. El rol D prueba el bloque del dúo (Centro Pokémon de bolsillo, caza del día, Pokédex del dúo,
expediciones, brújula de variocolor) y, con RCT, la opción de apariciones según el level cap. Capturas en <trabajo>/client/screenshots y registros en <trabajo>/logs.
No redistribuye nada: copia los JAR del servidor que ya tienes.
"""
import glob
import hashlib
import json
import re
import os
import platform
import shutil
import subprocess
import sys
import time
import uuid
import zipfile

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MODS = ("Cobblemon-fabric-", "fabric-api-", "fabric-language-kotlin-", "CobbleDollars-fabric-", "architectury-")
# Mods extra por rol: el D prueba también el level cap de los entrenadores (RCT y sus dependencias).
# El LG (Mini Liga) necesita rctapi para los combates y rctmod para el level cap.
ROLE_MODS = {"D": ("rctmod-", "rctapi-", "ForgeConfigAPIPort-"), "Q": ("rctmod-", "rctapi-", "ForgeConfigAPIPort-"),
             "LG": ("rctmod-", "rctapi-", "ForgeConfigAPIPort-"),
             "U": ("sophisticatedbackpacks-", "sophisticatedcore-", "ForgeConfigAPIPort-"),
             # Centro comercial del modpack (Cobblemon Additions y el datapack de COBBLEVERSE) con sus tenderos.
             "DS": ("cobblemon-additions-",),
             # Recolector del rancho: PastureLoot (el botín de los ranchos) del servidor del modpack.
             "RN": ("PastureLoot-fabric-",)}
# Jars extra para el servidor y el cliente (el rol Q necesita FTB Quests, FTB Library, FTB Teams y Cobblemon Quests).
EXTRA_JARS = os.environ.get("CARICRAFT_QA_EXTRA_JARS", "")
GRADLE = os.path.expanduser("~/.gradle/caches")
MC = "1.21.1"
PORT = 25566


def offline_uuid(name):
    h = bytearray(hashlib.md5(("OfflinePlayer:" + name).encode()).digest())
    h[6] = (h[6] & 0x0F) | 0x30
    h[8] = (h[8] & 0x3F) | 0x80
    return str(uuid.UUID(bytes=bytes(h)))


def copy_mods(source, target, extra, prefixes=MODS):
    os.makedirs(target, exist_ok=True)
    for name in os.listdir(target):
        if name.endswith(".jar"):
            os.remove(os.path.join(target, name))
    for name in sorted(os.listdir(os.path.join(source, "mods"))):
        if name.startswith(prefixes):
            shutil.copy(os.path.join(source, "mods", name), target)
    for path in extra:
        shutil.copy(path, target)


def allowed(library):
    """Reglas de Mojang para Linux."""
    result = not library.get("rules")
    for rule in library.get("rules", []):
        os_name = rule.get("os", {}).get("name")
        if os_name is None or os_name == "linux":
            result = rule["action"] == "allow"
    return result


def gradle_jar(group, name, version, classifier=None):
    file = f"{name}-{version}{'-' + classifier if classifier else ''}.jar"
    hits = glob.glob(os.path.join(GRADLE, "modules-2/files-2.1", group, name, version, "*", file))
    return hits[0] if hits else None


def asset_index():
    """Loom guarda el índice como «1.21.1-17.json»; el cliente lo pide por ese nombre (sin él no hay idiomas)."""
    names = sorted(os.listdir(os.path.join(GRADLE, "fabric-loom/assets/indexes")))
    return next((n[:-5] for n in names if n.startswith(MC)), names[0][:-5])


def client_classpath(server_source):
    info = json.load(open(os.path.join(GRADLE, "fabric-loom", MC, "mojang_minecraft_info.json")))
    jars = []
    for library in info["libraries"]:
        if not allowed(library):
            continue
        group, name, version, *rest = library["name"].split(":")
        if rest and ("aarch" in rest[0]) != (platform.machine() in ("aarch64", "arm64")):
            continue
        jar = gradle_jar(group, name, version, rest[0] if rest else None)
        if jar is None:
            print("falta en la caché de Gradle:", library["name"], file=sys.stderr)
            continue
        jars.append(jar)
    libraries = os.path.join(server_source, "libraries")
    for pattern in ("net/fabricmc/fabric-loader/*/*.jar", "net/fabricmc/intermediary/*/*.jar",
                    "net/fabricmc/sponge-mixin/*/*.jar", "org/ow2/asm/*/*/*.jar"):
        jars += sorted(glob.glob(os.path.join(libraries, pattern)))
    jars.append(os.path.join(GRADLE, "fabric-loom", MC, "minecraft-client.jar"))
    return ":".join(dict.fromkeys(jars))


def mod_version():
    """La versión del mod en gradle.properties (así el guion no hay que tocarlo al subir de versión)."""
    with open(os.path.join(REPO, "gradle.properties"), encoding="utf-8") as f:
        for line in f:
            if line.startswith("mod_version="):
                return line.split("=", 1)[1].strip()
    raise SystemExit("No encuentro mod_version en gradle.properties")


def prepare(server_source, work, role=""):
    prefixes = MODS + ROLE_MODS.get(role, ())
    version = mod_version()
    mod_jar = os.path.join(REPO, "build/libs/caricraft-%s.jar" % version)
    qa_jar = os.path.join(REPO, "build/qa/caricraft-%s-qa.jar" % version)
    for jar in (mod_jar, qa_jar):
        if not os.path.exists(jar):
            sys.exit(f"falta {jar}: ejecuta ./gradlew build remapQaJar")
    server = os.path.join(work, "server")
    os.makedirs(server, exist_ok=True)
    for link in ("libraries", "versions"):
        path = os.path.join(server, link)
        if not os.path.exists(path):
            os.symlink(os.path.join(server_source, link), path)
    shutil.copy(os.path.join(server_source, "fabric-server-launch.jar"), server)
    open(os.path.join(server, "eula.txt"), "w").write("eula=true\n")
    open(os.path.join(server, "server.properties"), "w").write("\n".join([
        "online-mode=false", f"server-port={PORT}", "spawn-protection=0", "level-type=minecraft\\:flat",
        "generate-structures=false", "view-distance=6", "simulation-distance=6", "gamemode=creative",
        "spawn-monsters=false", "motd=Caricraft QA Cobblemon"]) + "\n")
    ops = [{"uuid": offline_uuid(n), "name": n, "level": 4, "bypassesPlayerLimit": False} for n in ("Dev1", "Dev2")]
    json.dump(ops, open(os.path.join(server, "ops.json"), "w"))
    extra = sorted(glob.glob(os.path.join(EXTRA_JARS, "*.jar"))) if EXTRA_JARS else []
    copy_mods(server_source, os.path.join(server, "mods"), [mod_jar] + extra, prefixes)
    if role == "DS":
        packs = os.path.join(server, "world", "datapacks")
        os.makedirs(packs, exist_ok=True)
        # Solo la parte del datapack de COBBLEVERSE que cambia las estructuras de Cobblemon Additions: el resto pide
        # mods que la prueba no carga. Se queda en la copia local del mundo de prueba.
        for pack in glob.glob(os.path.join(server_source, "datapacks", "COBBLEVERSE-DP-v*.zip")):
            with zipfile.ZipFile(pack) as source, zipfile.ZipFile(os.path.join(packs, "bca-" + os.path.basename(pack)), "w") as target:
                for item in source.infolist():
                    if item.filename == "pack.mcmeta" or item.filename.startswith("data/bca/"):
                        target.writestr(item, source.read(item.filename))
    if role == "MM":
        # Minerales de otros mods de mentira: unas piedras evolutivas de Cobblemon con las etiquetas comunes de minerales.
        # Solo en la copia local del mundo de prueba.
        packs = os.path.join(server, "world", "datapacks")
        os.makedirs(packs, exist_ok=True)
        tags = {
            "ingots/platinum": ["cobblemon:dawn_stone"],
            "raw_materials/platinum": ["cobblemon:dusk_stone"],
            "ores/platinum": ["cobblemon:dawn_stone_ore"],
            "storage_blocks/platinum": ["cobblemon:dawn_stone_block"],
            "dusts/uranium": ["cobblemon:ice_stone"],
            "gems/qaorite": ["cobblemon:moon_stone"],
            "ores/qaorite": ["cobblemon:deepslate_moon_stone_ore"],
            "storage_blocks/biomass": ["cobblemon:thunder_stone"],
            "dusts/qadust": ["cobblemon:fire_stone"],
        }
        with zipfile.ZipFile(os.path.join(packs, "qa-mod-minerals.zip"), "w") as pack:
            pack.writestr("pack.mcmeta", json.dumps({"pack": {"pack_format": 48, "description": "QA minerales"}}))
            for path, values in tags.items():
                pack.writestr("data/c/tags/item/%s.json" % path, json.dumps({"replace": False, "values": values}))
    if role in ("CD", "DS"):
        # Banco y tienda de CobbleDollars tal como vienen en el servidor del modpack (solo en la copia local de prueba).
        source = os.path.join(server_source, "config", "cobbledollars")
        if os.path.isdir(source):
            shutil.copytree(source, os.path.join(server, "config", "cobbledollars"), dirs_exist_ok=True)
    if role in ROLE_MODS and role != "RN":
        os.makedirs(os.path.join(server, "config"), exist_ok=True)
        for name in ("rctmod-server.toml",):
            if os.path.exists(os.path.join(server_source, "config", name)):
                shutil.copy(os.path.join(server_source, "config", name), os.path.join(server, "config", name))
        # Datapack de entrenadores de COBBLEVERSE (series y level cap); solo en el mundo de prueba local.
        packs = os.path.join(server, "world", "datapacks")
        os.makedirs(packs, exist_ok=True)
        for pack in glob.glob(os.path.join(server_source, "datapacks", "COBBLEVERSE-RCT-DP-*.zip")):
            shutil.copy(pack, packs)
    config_path = os.path.join(server, "config", "caricraft.json")
    os.makedirs(os.path.dirname(config_path), exist_ok=True)
    config = json.load(open(config_path)) if os.path.exists(config_path) else {}
    config.setdefault("cobbleverse", {})["enabled"] = True
    config.setdefault("tips", {})["enabled"] = False
    # La opción del level cap viene desactivada; el rol D la enciende para comprobar que funciona.
    config["cobbleverse"]["levelCapSpawns"] = role == "D"
    # El rol Z prueba la limpieza automática: cada minuto en vez de cada 15.
    config.setdefault("cleaner", {})["intervalMinutes"] = 1 if role == "Z" else 15
    # El rol F saca muchas fotos seguidas y hace varios intercambios prodigiosos.
    config.setdefault("lens", {})["uploadCooldownSeconds"] = 0 if role == "F" else 10
    config["cobbleverse"]["wonderTradesPerDay"] = 10 if role == "F" else 1
    # El rol U prueba el tope de la papelera con poco dinero.
    config.setdefault("trash", {})["maxCarinsPerPeriod"] = 10 if role == "U" else 150
    config["trash"]["currency"] = "carins"
    json.dump(config, open(config_path, "w"), indent=2)
    if role == "RN":
        # PastureLoot con la configuración del modpack (solo en la copia local de prueba), a 600 tiradas por hora en vez
        # de 7,5 para ver caer objetos en segundos y que una ausencia de un minuto se note.
        for name in ("pastureloot.toml", "pastureloot-overrides.toml"):
            source = os.path.join(server_source, "config", name)
            if os.path.exists(source):
                text = open(source).read()
                if name == "pastureloot.toml":
                    text = re.sub(r"per_hour\s*=\s*[0-9.]+", "per_hour = 600.0", text)
                open(os.path.join(server, "config", name), "w").write(text)

    client = os.path.join(work, "client")
    copy_mods(server_source, os.path.join(client, "mods"), [mod_jar, qa_jar] + extra, prefixes)
    options = os.path.join(client, "options.txt")
    lines = open(options).read().splitlines() if os.path.exists(options) else []
    lines = [line for line in lines if not line.startswith(("lang:", "onboardAccessibility:", "tutorialStep:"))]
    lines += ["lang:es_es", "onboardAccessibility:false", "tutorialStep:none"]
    open(options, "w").write("\n".join(lines) + "\n")
    return server, client


def wait_for(path, needles, timeout):
    end = time.time() + timeout
    while time.time() < end:
        if os.path.exists(path):
            text = open(path, errors="replace").read()
            for needle in needles:
                if needle in text:
                    return needle
        time.sleep(2)
    return None


def run(server_source, work, role):
    server_source = os.path.abspath(server_source)
    work = os.path.abspath(work)
    server, client = prepare(server_source, work, role)
    logs = os.path.join(work, "logs")
    os.makedirs(logs, exist_ok=True)
    java = shutil.which("java")
    server_log = open(os.path.join(logs, "server.log"), "w")
    server_proc = subprocess.Popen([java, "-Xmx3G", "-jar", "fabric-server-launch.jar", "nogui"], cwd=server,
                                   stdin=subprocess.PIPE, stdout=server_log, stderr=subprocess.STDOUT, text=True)
    try:
        ready = wait_for(os.path.join(logs, "server.log"), ["Caricraft Mod listo", "Exception in", "Crash report"], 360)
        if ready != "Caricraft Mod listo":
            sys.exit("el servidor no arrancó; mira logs/server.log")
        command = [java, "-Xmx3G", "-cp", client_classpath(server_source), f"-Dcaricraft.qa.role={role}",
                   "net.fabricmc.loader.impl.launch.knot.KnotClient",
                   "--username", "Dev1", "--uuid", offline_uuid("Dev1"), "--version", MC, "--gameDir", client,
                   "--assetsDir", os.path.join(GRADLE, "fabric-loom/assets"), "--assetIndex", asset_index(),
                   "--accessToken", "0", "--userType", "legacy", "--quickPlayMultiplayer", f"localhost:{PORT}",
                   "--width", "1280", "--height", "720"]
        env = dict(os.environ)
        if not env.get("DISPLAY"):
            env["LIBGL_ALWAYS_SOFTWARE"] = "1"
            command = ["xvfb-run", "-a", "-s", "-screen 0 1280x720x24"] + command
        with open(os.path.join(logs, "client.log"), "w") as client_log:
            subprocess.run(command, cwd=client, env=env, stdout=client_log, stderr=subprocess.STDOUT, timeout=1200)
    finally:
        try:
            server_proc.stdin.write("stop\n")
            server_proc.stdin.flush()
            server_proc.wait(60)
        except Exception:
            server_proc.kill()
        server_log.close()
    qa = [line.split("[QA] ", 1)[1].rstrip() for line in open(os.path.join(logs, "client.log"), errors="replace")
          if "[QA] " in line]
    print("\n".join(qa))
    print("capturas en", os.path.join(client, "screenshots"))


if __name__ == "__main__":
    if len(sys.argv) != 4:
        sys.exit(__doc__)
    run(*sys.argv[1:])
