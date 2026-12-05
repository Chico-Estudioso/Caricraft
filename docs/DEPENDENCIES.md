# Dependencias

Qué necesita Caricraft Mod para funcionar, qué mods opcionales aprovecha y qué hace falta para los mods de tecnología recomendados para el servidor. Todo se instala en **servidor y clientes**.

Leyenda: **Obligatoria** = sin ella no arranca. **Opcional** = si está, se activa algo más; si no, el resto funciona igual.

Las versiones y requisitos salen del `fabric.mod.json` de cada JAR (comprobado el 2026-11-29; revisado para la 0.9.0 el 2026-12-02: Caritech 4 y el casino **no añaden dependencias**, usan Team Reborn Energy, que ya iba dentro, y Cobblemon como opcional). Caricraft no incluye ni redistribuye ningún mod de esta lista, salvo **Team Reborn Energy**, la librería de energía de Caritech (MIT), que va dentro de su JAR.

## Caricraft Mod

Declaradas en `src/main/resources/fabric.mod.json`: las obligatorias en `depends` y las opcionales en `suggests`. Fabric no se queja si falta una opcional.

### Obligatorias

| Dependencia | Id | Versión | En COBBLEVERSE 1.8.0 |
|---|---|---|---|
| Minecraft | `minecraft` | 1.21.1 | Sí |
| Java | `java` | 21 o superior | — |
| Fabric Loader | `fabricloader` | 0.19.5 o superior | Sí (0.19.5) |
| Fabric API | `fabric-api` | 0.116.18+1.21.1 o superior | Sí (0.116.18) |
| Team Reborn Energy | `team_reborn_energy` | 4.1.0 o superior | **Va dentro del JAR de Caricraft**: no hay que instalarla (MIT). Es la API de energía común que usan Oritech y Tech Reborn; con ella Caritech se conecta a sus máquinas |

### Opcionales

| Mod | Id | Versión probada | Qué activa en Caricraft | En COBBLEVERSE 1.8.0 | Licencia |
|---|---|---|---|---|---|
| Cobblemon | `cobblemon` | 1.8.4+1.21.1 | Todo lo de Pokémon: CobbleCentro (regalo misterioso, intercambio prodigioso, caza del día, expediciones, Pokédex del dúo, Centro Pokémon de bolsillo, entrenador personal), guardianes de los cofres del desafío, kills de tus Pokémon y misiones de Pokémon | Sí | MPL-2.0 |
| CobbleDollars | `cobbledollars` | 2.0.0+Beta-5.1+1.21.1 | Tienda de Cobbleverse en ₽, venta de Pokémon, curas del Centro Pokémon y cambio de Carins ↔ CobbleDollars de la Tienda Élite. Necesita Cobblemon | Sí | Todos los derechos reservados |
| Radical Cobblemon Trainers | `rctmod` | 0.19.2-beta | Lee el level cap de los entrenadores: tope del entrenador personal y apariciones según el level cap. Necesita RCT API (`rctapi` 0.16.2-beta) y Forge Config API Port | Sí | LGPL-3.0 |
| RCT API | `rctapi` | 0.16.2-beta | **Mini Liga semanal** (pestaña Liga del CobbleCentro): entrenadores propios, combates con copias del equipo y su IA. Se compila contra ella (`compileOnly`), pero no va dentro del JAR. Necesita Cobblemon | Sí (la trae RCT) | LGPL-3.0 |
| PastureLoot | `pastureloot` | 2.0.0+1.21.1 | Botín de ausencia del **Recolector del rancho** (`docs/RANCH_COLLECTOR.md`): lee su ritmo, el extra por amistad y su filtro de objetos por reflexión. Sin él, el Recolector solo recoge del suelo. Necesita Cobblemon | Sí | AGPL-3.0-or-later |
| MobsBeGone | `mobsbegone` | 0.0.9 | El Desafío Dúo detecta qué mobs bloquea el modpack y avisa (`/caricraft desafio preparar`) | Sí | MIT |
| FTB Quests | `ftbquests` | 2101.1.39 | Libro de misiones (`docs/QUESTS.md`) y aviso de misiones por recoger. Necesita FTB Library 2101.1.40 y FTB Teams 2101.1.12 | **No**, se instala aparte | Todos los derechos reservados |
| Cobblemon Quests Reloaded | `cobblemon_quests-reloaded` | 2.0.2+1.8 | Tareas de Pokémon del libro. Sin él, el libro no se instala (FTB Quests rompería sus tareas) | **No**, se instala aparte | CC-BY-NC-4.0 |

Dependencias de las opcionales que no vienen en COBBLEVERSE (solo para el libro de misiones):

| Mod | Id | Versión | Obligatoria para | Dónde |
|---|---|---|---|---|
| FTB Library | `ftblibrary` | 2101.1.40 | FTB Quests | CurseForge / maven.ftb.dev |
| FTB Teams | `ftbteams` | 2101.1.12 | FTB Quests | CurseForge / maven.ftb.dev |

Architectury 13.0.11, que piden FTB y Cobblemon Quests Reloaded, ya está en COBBLEVERSE.

## Mods de tecnología recomendados para el servidor (opcionales)

COBBLEVERSE 1.8.0 no trae ningún mod de tecnología. Estos dos son oficiales para Fabric 1.21.1 y casi todo lo que piden ya viene en el modpack. **Caricraft no los necesita**: son una recomendación para el servidor. Caritech (`docs/CARITECH.md`) usa la misma API de energía que Oritech, así que sus cables, baterías y generadores se conectan a las máquinas de Oritech sin hacer nada. Todavía no se han probado juntos en el servidor de QA.

### Oritech 1.2.14 (`oritech`, CC0-1.0): máquinas, energía y automatización

| Dependencia | Id | Versión que pide | Tipo | ¿Hay que instalarla? |
|---|---|---|---|---|
| Fabric API | `fabric-api` | cualquiera | Obligatoria | No, ya en COBBLEVERSE (0.116.18) |
| Architectury API | `architectury` | 13.0.2 o superior | Obligatoria | No, ya en COBBLEVERSE (13.0.11) |
| GeckoLib | `geckolib` | cualquiera | Obligatoria | No, ya en COBBLEVERSE (4.9.3) |
| Athena | `athena` | cualquiera | Obligatoria | No, ya en COBBLEVERSE (4.0.6) |
| Forge Config API Port | `forgeconfigapiport` | cualquiera | Obligatoria | No, ya en COBBLEVERSE (21.1.6) |
| Team Reborn Energy | `team_reborn_energy` | 4.0.0 o superior | Obligatoria | No, viene dentro del JAR de Oritech (4.1.0) |
| Oracle Index | `oracle_index` | cualquiera | **Opcional** | Solo si quieres la guía dentro del juego |
| EMI | `emi` | cualquiera | **Opcional** | No hace falta: COBBLEVERSE usa REI |

Solo hay que añadir el JAR de Oritech (y, si quieres, Oracle Index).

### Refined Storage 2.0.9 (`refinedstorage`, MIT): almacenamiento en red, índice de cofres y autocrafteo

| Dependencia | Id | Versión que pide | Tipo | ¿Hay que instalarla? |
|---|---|---|---|---|
| Fabric API | `fabric-api` | 0.101.0 o superior | Obligatoria | No, ya en COBBLEVERSE (0.116.18) |
| Cloth Config | `cloth-config2` | cualquiera | Obligatoria | No, ya en COBBLEVERSE y dentro del JAR (15.0.140) |
| Team Reborn Energy | `team_reborn_energy` | cualquiera | Obligatoria | No, viene dentro del JAR (4.1.0) |
| Mod Menu | `modmenu` | cualquiera | **Opcional** | No, ya en COBBLEVERSE (11.0.5) |

Solo hay que añadir el JAR de Refined Storage. Su bloque *External Storage* conecta cofres normales o de Sophisticated Storage a la red, y la *Grid* muestra todo en una lista con buscador.

### Ya incluido en COBBLEVERSE

Tom's Simple Storage 2.4.2 (`toms_storage`) ya indexa cofres sin instalar nada: Inventory Connector junto a los cofres, Storage Terminal o Crafting Terminal encima, y terminal inalámbrico.

### No recomendados en Fabric 1.21.1

- **Create:** el equipo oficial ha dejado Fabric 1.21.1 como «Skipped» en su wiki: solo hay ports no oficiales.
- **Applied Energistics 2:** solo hay versión oficial para NeoForge en 1.21.1.
- **Tech Reborn:** no tiene versión para 1.21.1.
