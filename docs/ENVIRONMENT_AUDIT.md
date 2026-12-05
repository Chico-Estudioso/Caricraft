# Auditoría del entorno (M0)

Fecha: 2026-11-24. Fuente principal: `modrinth.index.json` del archivo oficial `COBBLEVERSE 1.8.0.mrpack` (Modrinth, proyecto `cobbleverse`, versión `DxzQzMLR`, publicada el 2026-11-17).

Leyenda: **[H]** hecho comprobado · **[I]** inferencia · **[D]** duda abierta.

## Versiones base

| Componente | Versión | Estado |
|---|---|---|
| Modpack | COBBLEVERSE 1.8.0 | [H] `versionId` del índice |
| Minecraft | 1.21.1 | [H] `dependencies.minecraft` |
| Fabric Loader | 0.19.5 | [H] `dependencies.fabric-loader` |
| Fabric API | 0.116.18+1.21.1 | [H] `mods/fabric-api-0.116.18+1.21.1.jar` |
| Cobblemon | 1.8.4+1.21.1 | [H] `mods/Cobblemon-fabric-1.8.4+1.21.1.jar` |
| Fabric Language Kotlin | 1.14.2+kotlin.2.4.21 | [H] |
| Java | 21 | [H] `depends.java` de Cobblemon; Minecraft 1.21.1 exige Java 21 |

Nota sobre el aviso del kit ("Cobbleverse 1.8 ≠ Cobblemon 1.8"): en esta versión concreta **sí** coinciden. COBBLEVERSE 1.8.0 incluye Cobblemon 1.8.4. Aun así, las versiones se fijan por JAR comprobado y no por el nombre del modpack.

## Decisiones derivadas

- Caricraft Mod compila contra exactamente esas versiones (`gradle.properties`).
- Mappings: oficiales de Mojang (`loom.officialMojangMappings()`), los mismos que usa Cobblemon internamente.
- Cobblemon se usa solo como dependencia `modCompileOnly`; no se empaqueta.
- El mod es un JAR aparte: no se modifica ni redistribuye nada del modpack.

## Entorno cliente/servidor

- [H] COBBLEVERSE marca la mayoría de mods como `required` en ambos lados (cliente y servidor).
- [H] Caricraft Mod debe instalarse en **servidor y clientes** (tiene ítem, red y UI). `environment: "*"`.
- [I] Un servidor dedicado con COBBLEVERSE 1.8.0 + Caricraft Mod no necesita más dependencias que Fabric API.

## Mods relevantes del modpack (resumen)

Lista completa: 166 entradas en el índice. Los que afectan al diseño están analizados en `docs/MODPACK_FEATURE_AUDIT.md`:
CobbleDollars 2.0.0-Beta-5.1, cobblenav 2.4.2, Xaero's Minimap 26.6.0 y World Map 1.47.0, Waystones 21.1.46, Radical Cobblemon Trainers (rctmod 0.19.2, rctapi 0.16.2), CobbleverseBadges 1.3, Cobblemon Raid Dens 0.13.5, Comforts 9.0.5, Cobbreeding 2.4.1, Mega Showdown 1.3.3, CobbleCuisine 2.2.0, Sophisticated Backpacks/Storage, Tom's Storage, RoughlyEnoughItems, Ping Wheel, Trinkets/Accessories, owo-lib, Placeholder API.

## Persistencia y red (verificado en JAR de Minecraft 1.21.1 con mappings de Mojang)

- [H] `SavedData.save(CompoundTag, HolderLookup.Provider)` y `SavedData.Factory(Supplier, BiFunction<CompoundTag, HolderLookup.Provider, T>, DataFixTypes)`.
- [H] `DimensionDataStorage.computeIfAbsent(Factory, String)`.
- [H] `CustomPacketPayload.Type(ResourceLocation)` y `StreamCodec` para payloads.
- [H] Fabric API 0.116.18: `PayloadTypeRegistry.playC2S()/playS2C()` y `ServerPlayNetworking.PlayPayloadHandler`, cuyo javadoc garantiza ejecución **en el hilo del servidor**.
- [H] `ItemStack.onCraftedBy(Level, Player, int)` existe y se usa para el objetivo de fabricar.

## Prueba real con COBBLEVERSE 1.8.0 (servidor)

Se montó un servidor de producción (Fabric Server Launcher, sin entorno de desarrollo) con los 94 mods de servidor del índice, las carpetas `config/` y `datapacks/` del modpack y el JAR de Caricraft Mod. Script: `tools/cobbleverse_server_test.py`.

- [H] Arranca con **251 mods** (contando los anidados) y llega a `Done`.
- [H] `Caricraft Mod listo: … 26 misiones` e `Integración con Cobblemon 1.8.4+1.21.1 activa.`
- [H] `/caricraft reload` funciona desde consola.
- [H] **Java:** Cobblemon 1.8.4 exige exactamente Java 21. C2ME incluye un submódulo (`c2me-opts-natives-math`) que pide Java 25; con Java 21 se omite y el servidor arranca bien. Con Java 25, Cobblemon se niega a cargar. **El servidor debe usar Java 21.**
- [H] `athena` y `fusion` figuran como "solo cliente" en el índice, pero CobbleFurnies y Rechiseled los requieren también en el servidor. Un servidor montado a mano tiene que incluirlos.
- [H] La tecla por defecto del CariPhone (`O`) no está asignada en `config/defaultoptions/keybindings.txt` del modpack.
- [H] Cobblemon no arranca en el entorno de desarrollo de Loom (mappings de Mojang + reflexión de Kotlin: `ClassNotFoundException: net.minecraft.class_2960`). Las pruebas con Cobblemon se hacen en un servidor de producción.

## CobbleDollars (integración opcional en tiempo de ejecución)

- [H] CobbleDollars 2.0.0+Beta-5.1 (licencia «All rights reserved»): `PlayerMixin` añade a `Player` la interfaz `fr.harmex.cobbledollars.common.utils.CobbleDollarsPlayer` con `cobbleDollars$getCobbleDollars()` y `cobbleDollars$setCobbleDollars(BigInteger)`. El saldo va en `SynchedEntityData`.
- [H] Caricraft Mod la usa por reflexión (`CobbleDollarsBridge`). **No hay dependencia nueva de compilación** y no se incluye nada de CobbleDollars.
- [H] Probado en el servidor COBBLEVERSE 1.8.0 real con `/caricraft cobbleverse prueba` (ver `QA_REPORT.md`).

## PastureLoot (integración opcional en tiempo de ejecución)

- [H] PastureLoot 2.0.0+1.21.1 (`pastureloot`, AGPL-3.0-or-later, en COBBLEVERSE 1.8.0): hace que los Pokémon de los ranchos suelten objetos mientras su chunk mueve entidades. Comprobado con `javap` en su JAR: `com.dremixam.pastureloot.PastureLoot.settings()` (record `config.Settings` con `dropsPerHour()` y `friendshipMaxBonus()`) e `itemFilter()` (`loot.ItemFilter.allows(String, Collection<String>)`).
- [H] Caricraft la usa por reflexión (`PastureLootBridge`) para el botín de ausencia del Recolector del rancho. **No hay dependencia nueva de compilación** y no se incluye nada de PastureLoot. Se añade a `suggests`.
- [H] Cobblemon 1.8.4 para el Recolector (`CobblemonPastures`, comprobado con `javap`): `PokemonPastureBlockEntity.getTetheredPokemon()`, `getMinRoamPos()`/`getMaxRoamPos()`, `Tethering.getPokemon()`, `PastureBlock.getBasePosition(BlockState, BlockPos)`, `Pokemon.getFriendship()`/`isFainted()`/`getForm().getDrops()`, `DropTable.getDrops(IntRange, Pokemon)`/`getAmount()`, `ItemDropEntry` (`getItem()`, `getQuantity()`, `getQuantityRange()`, `getComponents()`) y `CobblemonSpawnPools.WORLD_SPAWN_POOL` con `PokemonSpawnDetail.getDrops()` y las condiciones de bioma y dimensión.

## Dependencias declaradas de Caricraft (`fabric.mod.json`)

- [H] `depends` (obligatorias): `fabricloader` ≥ 0.19.5, `minecraft` 1.21.1, `java` ≥ 21, `fabric-api` ≥ 0.116.18+1.21.1 y `team_reborn_energy` ≥ 4.1.0.
- [H] **Team Reborn Energy 4.1.0** (`teamreborn:energy:4.1.0` de maven.fabricmc.net, MIT) para Caritech: la API de energía común de Fabric, la que usan Oritech 1.2.14 (lleva la misma 4.1.0 dentro) y Tech Reborn. Va **dentro del JAR** de Caricraft (jar-in-jar, `include` en `build.gradle`): no hay que instalar nada, y si otro mod trae la misma o una más nueva, Fabric carga una sola copia. Solo pide `fabric-transfer-api-v1` ≥ 5.1.0, que viene en Fabric API. Comprobado en su `fabric.mod.json` y con `javap` (`EnergyStorage.SIDED`, `SimpleEnergyStorage`, `LimitingEnergyStorage`, `EnergyStorageUtil.move`).
- [H] Cobblemon 1.8.4 para el generador de rancho: `PokemonPastureBlockEntity.getTetheredPokemon()` → `Tethering.getPokemon()` → `Pokemon.getTypes()` y `ElementalType.getName()` (comprobado con `javap`). Solo en el adaptador opcional.
- [H] **Radical Cobblemon Trainers API 0.16.2-beta** (`rctapi`, LGPL-3.0) para la Mini Liga.
  - **Compilación:** solo `modCompileOnly`, sin dependencias transitivas. Se descarga del maven de Modrinth como
    `maven.modrinth:rctapi:DoQNDXAU`: `DoQNDXAU` es el id de la versión 0.16.2-beta en Modrinth, fijado en
    `gradle.properties` (`rctapi_version`).
  - **No va dentro del JAR.** En el juego se usa la que trae COBBLEVERSE (la misma 0.16.2-beta).
  - **API comprobada con `javap` en su JAR:**
    - `RCTApi.initInstance` / `getInstance`, `getTrainerRegistry().registerNPC` / `registerPlayer` / `unregisterById`;
    - `TrainerNPC.getDummyEntity`, `TrainerPlayer.getTeam`;
    - `getBattleManager().startBattle(List, List, BattleFormat, BattleRules)` y `BattleRules.Builder`;
    - `Events.BATTLE_ENDED`, `StrongBattleAIConfig.register()`;
    - el formato de `TrainerModel` / `PokemonModel` (especie, sexo `MALE` / `FEMALE` / `GENDERLESS`, nivel,
      naturaleza, habilidad, movimientos, IV / EV, `heldItem` texto o lista con espacio de nombres `cobblemon`
      por defecto, `shiny`, `aspects`, `gimmicks`).
  - Para actualizarla:
    1. Cambia `rctapi_version` por el id de la versión nueva en Modrinth.
    2. Recompila.
    3. Revisa `integration/rct/LeagueBattles.java`.
    4. Pasa `python3 tools/league_trainers.py check` (ver `docs/LEAGUE_TRAINERS.md`).
- [H] `suggests` (opcionales): `cobblemon` ≥ 1.8.4, `cobbledollars`, `rctmod`, `rctapi`, `pastureloot`, `mobsbegone`, `ftbquests` ≥ 2101.1.39 y `cobblemon_quests-reloaded` ≥ 2.0.2. Son los ids que el código consulta con `FabricLoader.isModLoaded` (comprobados en sus JAR).
- [H] Fabric Loader 0.19.5 trata `suggests` como dependencia blanda (`ModDependency.Kind.isSoft()`): no impide arrancar ni avisa si falta o no coincide la versión.
- Detalle, para qué sirve cada una y mods de tecnología recomendados (Oritech, Refined Storage 2) con sus propias dependencias: `docs/DEPENDENCIES.md`.

## Mods opcionales fuera del modpack: libro de misiones

COBBLEVERSE 1.8.0 **no incluye** FTB Quests, FTB Library, FTB Teams ni ningún sistema de misiones (comprobado en `modrinth.index.json`). Para el libro de misiones de Caricraft (`docs/QUESTS.md`) se recomiendan, instalados aparte en servidor y clientes:

| Mod | Versión | Requisitos comprobados en su `fabric.mod.json` | Estado |
|---|---|---|---|
| FTB Quests (Fabric) | 2101.1.39 | ftblibrary ≥ 2101.1.40, ftbteams ≥ 2101.1.9, architectury ≥ 13.0.11, fabric ≥ 0.116.0 | [H] probado en servidor y cliente de QA |
| FTB Library (Fabric) | 2101.1.40 | — | [H] |
| FTB Teams (Fabric) | 2101.1.12 | — | [H] |
| Cobblemon Quests Reloaded | 2.0.2+1.8 | cobblemon ≥ 1.8.0, ftbquests ≥ 2101.0.0 | [H] |

- [H] Las versiones de FTB salen de `maven.ftb.dev` (FTB no publica en Modrinth). Architectury 13.0.11 y Fabric API 0.116.18 ya están en COBBLEVERSE.
- [H] Caricraft Mod **no cambia sus dependencias**: no compila contra estos mods ni los incluye. Solo escribe archivos SNBT y comprueba con `FabricLoader.isModLoaded("ftbquests")`.
- [H] Formato del libro: archivos guardados por el propio FTB Quests 2101.1.39 (`data.snbt` versión 13, `lang/<idioma>.snbt`) y campos leídos de las clases de las tareas y recompensas de FTB Quests y Cobblemon Quests Reloaded.
- [H] Mobs de Cobbleverse (`config/mobsbegone-blacklist.json`, 84 entradas): no aparece ningún monstruo vanilla. Tras `/caricraft desafio preparar`, los diez del Desafío Dúo (zombi, husk, ahogado, esqueleto, stray, araña, araña de cueva, enderman, bruja y slime) salen solo en sus noches y emboscadas; blazes, ghasts, creepers, phantoms, shulkers, guardianes, piglins, hoglins, illagers, breezes y wardens no salen nunca. El datapack «No Ender Dragon» deja la vida del dragón a 0 al aparecer.

## Dudas abiertas

- [D] Si el servidor real de Caricraft 2 añade mods fuera del modpack. Si es así, revisar conflictos de teclas y de red.
- [D] Si Cobbreeding dispara `HATCH_EGG_POST` de Cobblemon al eclosionar huevos (no se usa todavía).
- [D] No se ha probado un cliente con el modpack completo (requiere GPU); el cliente del CariPhone se probó con Minecraft + Fabric API.
