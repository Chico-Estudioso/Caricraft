# Caricraft Mod

Mod Fabric para Minecraft 1.21.1, pensado para el servidor privado **Caricraft 2** (modpack **COBBLEVERSE 1.8.0**) y para jugar en **dúo**.

Gira en torno al **CariPhone**, un teléfono dentro del juego con:
- apps desbloqueables y una moneda propia, los **Carins**;
- misiones, crónicas del dúo y viajes;
- el **Desafío Dúo** (noches de monstruos cada vez más duras);
- **CobbleCari**, la parte de Pokémon (con Cobblemon);
- **Caricraft & Compañía**: vecinos, familia y una aldea propia, con **casino y club de entrenadores Pokémon**;
- **Caritech**: energía y máquinas compatibles con Oritech y Tech Reborn, y **gadgets de construcción**;
- un **libro de misiones** de FTB Quests con todo lo anterior.

![CariPhone](docs/img/cariphone.png)

- **Versión:** 0.9.0, completa para el servidor Caricraft 2. La 1.0.0 llegará tras una temporada de juego real en dúo (ver [`ROADMAP.md`](ROADMAP.md)). Cambios en [`CHANGELOG.md`](CHANGELOG.md).
- **Servidor autoritativo:** el saldo, las compras, las misiones, los premios y el progreso se deciden en el servidor; el cliente solo enseña la interfaz.
- **Sin** IA, servicios externos, telemetría ni pagos reales.

## Versiones

| Componente | Versión | Obligatorio |
|---|---|---|
| Minecraft | 1.21.1 | Sí |
| Java | 21 | Sí |
| Fabric Loader | 0.19.5 o superior | Sí |
| Fabric API | 0.116.18+1.21.1 o superior | Sí |
| Team Reborn Energy | 4.1.0 | Va **dentro** del JAR |
| Cobblemon | 1.8.4+1.21.1 | No: activa CobbleCari |
| CobbleDollars, Radical Cobblemon Trainers (rctmod y rctapi), MobsBeGone | Las de COBBLEVERSE 1.8.0 | No: tienda en ₽, level cap y Mini Liga, Desafío |
| FTB Quests + Cobblemon Quests Reloaded | 2101.1.39 / 2.0.2 | No: libro de misiones |
| Oritech | 1.2.14 | No: comparte la energía con Caritech y suma un capítulo al libro |

Detalle y licencias: [`docs/DEPENDENCIES.md`](docs/DEPENDENCIES.md) y [`docs/COMPATIBILITY_AND_LICENSES.md`](docs/COMPATIBILITY_AND_LICENSES.md). Versiones comprobadas del modpack: [`docs/ENVIRONMENT_AUDIT.md`](docs/ENVIRONMENT_AUDIT.md).

## Instalación

1. Compila (ver abajo) o descarga el JAR del CI.
2. Pon `caricraft-<versión>.jar` en la carpeta `mods` del **servidor y de cada cliente**, junto a Fabric API.
3. Arranca. Se crea `config/caricraft.json`. Si están FTB Quests y Cobblemon Quests, también se instala el libro de misiones.
4. La parte de Pokémon se enciende con `cobbleverse.enabled: true` en `config/caricraft.json` (necesita Cobblemon).

## Qué trae

| Parte | Qué es | Documentación |
|---|---|---|
| **CariPhone y apps** | Teléfono personal e indestructible, apps por secciones, avisos y consejos | [`PHONE_AND_APPS.md`](docs/PHONE_AND_APPS.md) |
| **Carins y economía** | Monedero del dúo, historial, Hucha con intereses, mercader extranjero y **Banco XP** | [`ECONOMY.md`](docs/ECONOMY.md), [`XP_BANK.md`](docs/XP_BANK.md) |
| **HUD de bloques** | Al estilo de Jade: bloque, mod, cultivos y energía de generadores, baterías, máquinas y cables; se apaga desde Ajustes | [`HUD.md`](docs/HUD.md) |
| **Mercado y Tienda Élite** | Objetos por Carins; equipo encantado y cambio de monedas | [`MARKET.md`](docs/MARKET.md), [`ELITE_SHOP.md`](docs/ELITE_SHOP.md) |
| **Misiones del CariPhone** | Individuales y cooperativas, ampliables por JSON | [`MISSIONS.md`](docs/MISSIONS.md) |
| **Dúo y crónicas** | Vínculo del dúo, crónicas compartidas, campamento, viajes y GPS de biomas | [`DUO_AND_CHRONICLES.md`](docs/DUO_AND_CHRONICLES.md), [`CARICAMP.md`](docs/CARICAMP.md), [`TPDUO.md`](docs/TPDUO.md) |
| **CariLens y CariBox** | Álbum de fotos del dúo y cofre compartido | [`CARILENS.md`](docs/CARILENS.md), [`CARIBOX.md`](docs/CARIBOX.md) |
| **Rutina** | Racha diaria, eventos semanales y Vitrina de medallas | [`ROUTINE.md`](docs/ROUTINE.md) |
| **Desafío Dúo** | Noches de desafío por niveles y categorías, escuadrones, cofres, jefes y pases | [`CHALLENGE.md`](docs/CHALLENGE.md) |
| **CobbleCari** | CobbleCentro con modelos 3D: regalos, intercambio prodigioso, tienda en ₽, caza del día, expediciones, Pokédex del dúo, cajas y suerte, paneles destacados y **Mini Liga semanal** | [`COBBLEVERSE.md`](docs/COBBLEVERSE.md), [`LEAGUE_TRAINERS.md`](docs/LEAGUE_TRAINERS.md) |
| **Caricraft & Compañía** | Vecinos con personalidad y CariChat, oficios y construcciones, bodas e hijos, alcalde, defensa, comercio y banco | [`COMPANY.md`](docs/COMPANY.md) |
| **Casino de la aldea** | Club de entrenadores Pokémon: apunta vecinos, recomiéndales Pokémon, entrénalos y apuesta Carins en combates contra otros clubes, con visor animado. Necesita CobbleCari, Compañía y Caritech | [`CLUB.md`](docs/CLUB.md) |
| **Caritech** | Cables y baterías hasta el nivel estelar y generadores (energía común de Fabric): solares, lunar, eólico, sculk, rancho, molino, termoeléctrico, turbina hidráulica, dinamo Voltio y los **pesados de multibloque** (caldera de vapor y núcleo estelar), con módulos de velocidad, capacidad, eficiencia y alcance; **hornos por niveles** (cobre a netherita) con kits de mejora y modos fábrica y generador; acuñadora, procesador de menas, destilador, Infusor mecánico (herramientas y armaduras) y **Gigaconstructor** con gadgets de construcción, intercambio, destrucción y copiar y pegar, y portabaterías | [`CARITECH.md`](docs/CARITECH.md) |
| **Taller** | Infusor de encantamientos a la carta, Desencantador y **encantamientos por encima del máximo con el yunque** (Fortuna VII, Eficiencia X…) | [`WORKSHOP.md`](docs/WORKSHOP.md) |
| **Lápidas** | Al morir, lo que cae se guarda en una lápida; clic derecho y cada cosa vuelve a su hueco. Se apagan desde su app | [`GRAVES.md`](docs/GRAVES.md) |
| **Comodidades** | Ordenar inventario, relleno de la mano, mochila de Poké Balls sin límite (cofre portátil), cinturón de herramientas con menú radial, ascensores, papelera integrada y limpieza del suelo contra el lag | [`SORT.md`](docs/SORT.md), [`REFILL.md`](docs/REFILL.md), [`POKE_BALL_BAG.md`](docs/POKE_BALL_BAG.md), [`TOOL_BELT.md`](docs/TOOL_BELT.md), [`ELEVATOR.md`](docs/ELEVATOR.md), [`TRASH.md`](docs/TRASH.md), [`CLEANER.md`](docs/CLEANER.md) |
| **Recolector del rancho** | CobbleCari: guarda lo que sueltan los ranchos de Cobblemon (PastureLoot), también lo de cuando no estáis (hasta 24 h). Se vincula solo a los ranchos cercanos o con la llave inglesa, y el generador de rancho recupera su energía | [`RANCH_COLLECTOR.md`](docs/RANCH_COLLECTOR.md) |
| **Bloques comprimidos** | 22 bloques comunes (roca, tierra, arena, netherrack, obsidiana…) en 9 niveles: el IX guarda 387 420 489 | [`COMPRESSED.md`](docs/COMPRESSED.md) |
| **Libro de misiones** | 80 capítulos y 1.521 misiones para FTB Quests + Cobblemon Quests (81 con Oritech) | [`QUESTS.md`](docs/QUESTS.md) |

## Uso rápido

- **CariPhone:** al entrar por primera vez recibes uno. Se abre con clic derecho o con la tecla `O`.
- **Teclas configurables:** ordenar inventario y papelera.
- **Jugadores:**
  - `/carins` (saldo);
  - `/caricraft duo invite|accept|decline <jugador>`;
  - `/caricraft duo leave`.
- **Administración (nivel 2):**
  - `/carins give|take|set <jugadores> <cantidad>`;
  - `/caricraft info <jugador>`;
  - `/caricraft reload`;
  - `/caricraft copia` y `/caricraft copia lista` (nivel 3; copias de seguridad, ver [`BACKUPS.md`](docs/BACKUPS.md));
  - `/caricraft misiones`;
  - `/caricraft liga recargar`.

  Cada parte documenta sus propios comandos.

## Configuración

| Archivo | Qué contiene |
|---|---|
| `config/caricraft.json` | Todas las opciones, por bloques (`economy`, `challenge`, `cobbleverse`, `company`, `caritech`, `club`, `quests`…) |
| `config/caricraft_missions.json` | Misiones del CariPhone ([`MISSIONS.md`](docs/MISSIONS.md)) |
| `config/caricraft_cobbleverse.json` | Catálogo del CobbleCentro: ofertas, premios y precios ([`COBBLEVERSE.md`](docs/COBBLEVERSE.md)) |
| `config/caricraft_league.json` | Entrenadores de la Mini Liga, si quieres los tuyos ([`LEAGUE_TRAINERS.md`](docs/LEAGUE_TRAINERS.md)) |

Si un archivo no existe, se usa el que trae el mod.

## Compilar y probar

Compilar y pasar los tests:

```bash
./gradlew build
```

- Deja el JAR en `build/libs/caricraft-<versión>.jar`.
- Los tests cubren economía, misiones, vínculo, persistencia, red, liga, libro y más; también se pasan en el CI de cada PR.

QA en partida real (servidor COBBLEVERSE y cliente de producción):

```bash
python3 tools/cobblemon_qa.py <servidor> <carpeta> <ROL>
```

Roles y resultados: [`docs/TESTING.md`](docs/TESTING.md) y [`docs/QA_REPORT.md`](docs/QA_REPORT.md).

## Mantenimiento y actualizaciones

- **[`docs/UPDATING.md`](docs/UPDATING.md)**: cómo subir Minecraft, Fabric, Cobblemon, RCT u otro mod. Dónde está cada versión, qué número interno subir (protocolo, datos guardados, configuración, libro), qué código toca cada dependencia, cómo comprobarlo y cómo añadir contenido sin romper los mundos.
- Arquitectura (`core` en Java puro, `server`, `network`, `client` e `integration/*` para los mods opcionales): [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md).
- Forma de trabajar: [`00_LEEME_PRIMERO.md`](00_LEEME_PRIMERO.md). Una rama y un PR por cambio; nunca directo a `main`.

## Licencia

Todos los derechos reservados (ver `fabric.mod.json`). Caricraft no incluye ni redistribuye código, assets ni configuraciones de COBBLEVERSE, Cobblemon, RCT, CobbleDollars ni Oritech. Solo usa sus APIs o los lee si están instalados. Team Reborn Energy (MIT) va dentro del JAR.
