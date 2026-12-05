# Cómo actualizar Caricraft (versiones, dependencias y contenido)

Esta guía es para mantener el mod con el tiempo:
- subir Minecraft, Fabric, Cobblemon, RCT u otro mod;
- adaptarse a una versión nueva de COBBLEVERSE;
- añadir contenido sin romper los mundos ni el progreso guardado.

El mod está hecho para que cada cambio toque **un solo sitio**:
- las versiones están fijadas en un archivo;
- cada mod opcional tiene su adaptador;
- la lógica de juego es Java puro con tests.

## 1. Principios que lo hacen actualizable

| Principio | Dónde | Por qué ayuda |
|---|---|---|
| Versiones fijadas en un solo archivo | `gradle.properties` | Subir una dependencia es cambiar una línea y recompilar |
| Lógica en Java puro (`core`) | `src/main/java/.../core` | No depende de Minecraft ni de otros mods: sobrevive a cualquier actualización y la cubren los tests (`./gradlew test`) |
| Un adaptador por mod opcional | `integration/cobblemon`, `integration/rct`, `integration/cobbledollars` | Si Cobblemon, RCT o CobbleDollars cambian su API, solo se toca su carpeta. Si faltan, el resto del mod funciona |
| Reflexión con red de seguridad | `RctBridge`, `CobbleDollarsBridge`, `QuestReminder` | Si un método cambia de nombre, esa función se desactiva y el registro lo dice; el servidor no se cae |
| Datos en JSON editables | `config/caricraft*.json`, `data/caricraft/league/trainers.json` | Precios, catálogos, misiones y entrenadores se cambian sin recompilar |
| Versiones internas con migración | Ver §3 | Mundos, configuraciones y libros viejos se actualizan solos |
| QA automática en partida real | `tools/cobblemon_qa.py` (ver `docs/TESTING.md`) | Tras actualizar, un comando arranca servidor y cliente reales y prueba cada parte |

## 2. Dónde está cada versión

| Qué | Archivo y clave | Notas |
|---|---|---|
| Minecraft | `gradle.properties` → `minecraft_version` | Mappings oficiales de Mojang (`build.gradle`) |
| Fabric Loader | `gradle.properties` → `loader_version` | También `fabric.mod.json` → `depends.fabricloader` |
| Fabric Loom | `gradle.properties` → `loom_version` | Plugin de compilación |
| Fabric API | `gradle.properties` → `fabric_api_version` | También `fabric.mod.json` → `depends.fabric-api` |
| Team Reborn Energy | `gradle.properties` → `reborn_energy_version` | Va **dentro** del JAR (jar-in-jar) |
| Cobblemon | `gradle.properties` → `cobblemon_version` | Solo para compilar (`modCompileOnly`); `suggests` en `fabric.mod.json` |
| RCT API (Mini Liga) | `gradle.properties` → `rctapi_version` | Es el **id de versión de Modrinth** (`DoQNDXAU` = 0.16.2-beta), no el número |
| Kotlin stdlib | `gradle.properties` → `kotlin_stdlib_version` | La que usa Cobblemon |
| Versión del mod | `gradle.properties` → `mod_version` | Nombre del JAR |
| Versiones del modpack | `docs/ENVIRONMENT_AUDIT.md` | **Obligatorio actualizarlo** si cambia cualquier dependencia (`CLAUDE.md`) |

## 3. Números internos que hay que subir

| Si cambias… | Sube | Archivo | Qué pasa si no |
|---|---|---|---|
| Un mensaje de red: un `record` de `PhoneSnapshot`, un payload o el orden de `PhoneAction` | `PROTOCOL_VERSION` | `CaricraftConstants.java` | Un cliente viejo y un servidor nuevo se entenderían mal. Con el número subido, el teléfono avisa de que hay que actualizar |
| Cómo se guardan los datos del mundo (`StateCodec`) | `CaricraftState.SCHEMA_VERSION` y un paso en `StateCodec.migrate` | `core/CaricraftState.java`, `server/StateCodec.java` | Los mundos viejos se leerían mal. Un campo nuevo con valor por defecto no necesita migración |
| Una clave de `config/caricraft.json` que cambia de significado | `CaricraftConfig.CURRENT_VERSION` y su migración | `config/CaricraftConfig.java` | Las claves nuevas con valor por defecto no la necesitan: se añaden solas al cargar |
| El contenido del libro de misiones | `CaricraftQuestBook.VERSION` | `core/quests/content/CaricraftQuestBook.java` | Los servidores no actualizarían el libro. **No cambies claves de misiones**: de ellas salen los ids y el progreso |
| El formato de `trainers.json` (campos nuevos obligatorios) | `"format"` del JSON | `data/caricraft/league/trainers.json` | Añadir entrenadores no lo necesita |

Reglas de red:
- `PhoneAction` solo crece **por el final**.
- Cada `record` nuevo de `PhoneSnapshot` va en `PayloadCodecTest`.

## 4. Actualizar una dependencia, paso a paso

En todos los casos:

1. Cambia la versión en `gradle.properties`.
2. Compila y pasa los tests:

   ```bash
   ./gradlew build
   ```

3. Arregla lo que no compile. Comprueba las firmas en el JAR nuevo con `javap`; **no supongas APIs**.
4. Haz la QA de la parte afectada (tabla de abajo) con servidor y cliente reales:

   ```bash
   python3 tools/cobblemon_qa.py <servidor> <carpeta> <ROL>
   ```

5. Actualiza `docs/ENVIRONMENT_AUDIT.md`, `docs/DEPENDENCIES.md` y el `CHANGELOG.md`, y abre el PR.

| Dependencia | Código que la usa | Cómo comprobarla |
|---|---|---|
| **Minecraft / Fabric API / Loom** | Todo `server`, `client`, `network`; mixins en `mixin/` y `caricraft.mixins.json` | Los mixins son lo más frágil: si cambia el método al que se enganchan, el juego falla al arrancar con un error claro. Arranca `./gradlew runServer` y `runClient` y pasa los roles de QA principales |
| **Cobblemon** | `integration/cobblemon/*` (`CobblemonBackend`, `CobblemonHooks`, `CobblemonRanch`, `CobblemonPastures`, `PokemonAssist`, `FeaturedAura`) e `integration/rct/LeagueBattles` (etapas evolutivas) | `/caricraft cobbleverse prueba` en el servidor. Roles `W`, `D`, `L`, `GA` y `LG`. `python3 tools/league_trainers.py check` (detecta especies, movimientos o evoluciones que cambian) |
| **RCT (rctmod) / RCT API** | `integration/rct/RctBridge` (por reflexión: level cap, series y entrenadores vencidos) e `integration/rct/LeagueBattles` (`compileOnly`) | Rol `LG` (combate de liga real) y `/caricraft cobbleverse cap`. Revisa los ids de los campeones en `cobbleverse.league.championTrainers` |
| **CobbleDollars** | `integration/cobbledollars/CobbleDollarsBridge` (por reflexión) | `/caricraft cobbleverse prueba` (suma y resta ₽) |
| **FTB Quests / Cobblemon Quests Reloaded** | `core/quests/QuestBookWriter` (formato SNBT) y `server/quests/QuestReminder` (reflexión) | Rol `Q`. Mira `docs/QUESTS.md` → «Código» |
| **Oritech** | Solo el capítulo `oritech` del libro (`CaritechChapters`), por ids de objetos. La energía es la API común (Team Reborn Energy) | Comprueba los ids en el JAR nuevo (`assets/oritech/lang/en_us.json`) |
| **Team Reborn Energy** | `energy/` y bloques de Caritech | Rol `CT` y `CM` |
| **PastureLoot** | `server/ranch/PastureLootBridge` (por reflexión: `PastureLoot.settings()` → `dropsPerHour()` y `friendshipMaxBonus()`, `PastureLoot.itemFilter()` → `allows(String, Collection)`) | Rol `RN`. Si cambia su API, el Recolector lo dice en la consola y solo recoge del suelo |
| **MobsBeGone** | `server/challenge/ChallengeManager` (detección) | `/caricraft desafio preparar` |

## 5. Nueva versión de COBBLEVERSE

1. Descarga el `.mrpack` nuevo y prepara el servidor de pruebas:

   ```bash
   python3 tools/cobbleverse_server_test.py
   ```

2. Compara `modrinth.index.json` con `docs/ENVIRONMENT_AUDIT.md`: Minecraft, Fabric, Cobblemon, RCT, CobbleDollars y los mods del libro.
3. Si alguna versión cambia, sigue la §4 para cada una.
4. Contenido que viene de datapacks del modpack y puede cambiar de id:
   - las medallas de `cobbleversebadges` (libro, grupo Liga);
   - los campeones de RCT (`cobbleverse.league.championTrainers`, `championSeries`);
   - los objetos de los capítulos del libro (`QuestBookTest` lista los esperados).
5. Arranca el servidor completo y mira el registro: las integraciones con Cobblemon, CobbleDollars, RCT (level cap y Mini Liga) y el libro de misiones dicen si se activan o por qué se desactivan.

## 6. Añadir contenido sin romper nada

| Quiero añadir… | Dónde | No olvides |
|---|---|---|
| Una app del CariPhone | `core/shop/AppCatalog`, página en `client/phone`, acciones al **final** de `PhoneAction`, datos en `PhoneSnapshot` | `PROTOCOL_VERSION`, `PayloadCodecTest`, textos ES/EN en `lang/`, doc en `docs/` |
| Una opción de configuración | Campo con valor por defecto en `CaricraftConfig` | Tabla de la doc de esa parte |
| Misiones del CariPhone | `config/caricraft_missions.json` | `docs/MISSIONS.md` |
| Ofertas, premios y precios del CobbleCentro | `config/caricraft_cobbleverse.json` | `docs/COBBLEVERSE.md` |
| Entrenadores de la Mini Liga | `data/caricraft/league/trainers.json` (o `config/caricraft_league.json`) | `docs/LEAGUE_TRAINERS.md` y `python3 tools/league_trainers.py check` |
| Misiones del libro | `core/quests/content/*Chapters.java` | Sube `CaricraftQuestBook.VERSION`. Si la tarea es de Caricraft, añade la estadística a `QuestStats` (y su texto `stat.caricraft.*`) |
| Un mod opcional nuevo | Carpeta propia en `integration/<mod>`, comprobada con `FabricLoader.isModLoaded` | `suggests` en `fabric.mod.json`, `docs/DEPENDENCIES.md`, `docs/ENVIRONMENT_AUDIT.md`, licencia en `docs/COMPATIBILITY_AND_LICENSES.md` |

## 7. Lista de comprobación antes de publicar

- [ ] `./gradlew build` en verde (compila y pasa los tests).
- [ ] QA en partida de lo que se ha tocado (`docs/TESTING.md`).
- [ ] Números internos subidos si hacía falta (§3).
- [ ] `CHANGELOG.md`, la doc de la parte y, si cambió alguna dependencia, `docs/ENVIRONMENT_AUDIT.md`.
- [ ] Rama propia y PR. Nunca directo a `main` ni `push --force`.
