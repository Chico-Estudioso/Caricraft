# Libro de misiones (FTB Quests + Cobblemon Quests)

Un libro enorme de objetivos, al estilo de los de ATM o All The Mons, con capítulos de **Cobbleverse** y de **Caricraft**. Lo escribe el propio mod en `config/ftbquests/quests`; FTB Quests lo muestra y lleva el progreso.

> COBBLEVERSE 1.8.0 **no trae** FTB Quests ni ningún sistema de misiones propio (comprobado en su `modrinth.index.json`): el libro necesita instalar los mods de abajo.

## Mods necesarios (opcionales para Caricraft)

Se instalan aparte, en **servidor y clientes**. Caricraft Mod no los incluye ni compila contra ellos: sin ellos, el libro simplemente no se instala.

| Mod | Versión probada | Dónde | Licencia |
|---|---|---|---|
| FTB Quests (Fabric) | 2101.1.39 | CurseForge / maven.ftb.dev | Todos los derechos reservados |
| FTB Library (Fabric) | 2101.1.40 | CurseForge / maven.ftb.dev | Todos los derechos reservados |
| FTB Teams (Fabric) | 2101.1.12 | CurseForge / maven.ftb.dev | Todos los derechos reservados |
| Cobblemon Quests Reloaded | 2.0.2+1.8 | Modrinth | CC-BY-NC-4.0 |

Todos piden Architectury 13 y Fabric API 0.116, que ya vienen en COBBLEVERSE 1.8.0. Cobblemon Quests añade las tareas de Pokémon (capturar, evolucionar, eclosionar, megaevolucionar, incursiones…). Trae un modo de guardado opcional en MongoDB que viene **desactivado** (no se conecta a nada si no se configura).

## Cómo se instala y se actualiza

- **Automático:** al arrancar (servidor o mundo de un jugador), si están **FTB Quests y Cobblemon Quests** y no hay libro, Caricraft escribe el suyo. Junto a él guarda `caricraft_book.json` con la versión y una huella del contenido.
- **Sin Cobblemon Quests no se instala:** FTB Quests convertiría sus tareas de Pokémon en tareas vacías y, al guardar, las perdería (se vio en la QA). El registro lo avisa.
- **Actualizaciones:** si el libro instalado es de Caricraft, de una versión anterior y **nadie lo ha tocado**, se sustituye solo por el nuevo (con copia de seguridad en `config/ftbquests/quests_backup_<fecha>`).
- FTB Quests reescribe el libro con su propio formato cada vez que guarda (otra sangría, unidades de las recompensas aparte, `order_index` por grupo…). Por eso la huella se calcula sobre el **contenido** leído (`QuestBookFingerprint`), no sobre el texto: esa reescritura no cuenta como edición, y cambiar un texto, una tarea o añadir una misión sí.
- **Nunca pisa** un libro ajeno ni uno editado en el editor de FTB Quests: lo avisa en el registro y hay que usar el comando.
- El progreso de los jugadores **no se pierde** al actualizar: los ids de las misiones salen de claves fijas (`capitulo/mision`).
- **Oritech (v8):** el capítulo de Oritech solo se escribe si Oritech está instalado (sin él, FTB Quests mostraría sus objetos como «objeto que falta»). Junto a la versión se guarda la variante del libro (`oritech` o vacía): si se instala o se quita Oritech y el libro está sin tocar, se reescribe solo con o sin ese capítulo. El progreso de las demás misiones no cambia.
- `quests.autoInstall` (por defecto `true`) en `config/caricraft.json` lo desactiva.

### Comandos

| Comando | Permiso | Qué hace |
|---|---|---|
| `/caricraft misiones` o `… estado` | 2 | Versión del libro, capítulos y misiones, si están FTB Quests y Cobblemon Quests, y estado de la carpeta (sin libro, al día, versión anterior, editado o ajeno). |
| `/caricraft misiones instalar` | 3 | Hace copia de seguridad del libro actual, escribe el de Caricraft y ejecuta `/ftbquests reload`. Exige FTB Quests y Cobblemon Quests. |
| `/caricraft misiones recordar` | 2 | Lanza ya el aviso de misiones por recoger a todos los conectados (para probarlo) y dice cuántas tiene cada uno. |
| `/caricraft misiones premio <jugador> <clave> <carins>` | 2 | Lo usa el propio libro para pagar los Carins (ver abajo). |

## Contenido (versión 9)

**80 capítulos y 1.521 misiones** (184 opcionales), repartidos en **15 grupos** para separar bien lo de Cobbleverse, lo del Desafío, lo de Caricraft y lo normal. Con **Oritech** instalado se añade su capítulo: **81 capítulos y 1.536 misiones**.

La **v9** añade tres capítulos (28 misiones):
- **Gigaconstructor y gadgets**, en Caritech: la app, los cuatro gadgets, el portabaterías y las armaduras mecanizadas;
- **Casino y club**, en Compañía: casino, entrenadores del club, entrenamientos y apuestas ganadas;
- **Banco y cofre comunitario**, en Compañía: cofre comunitario, lo que reciben, la producción sin cargar y el banco.

El resto del libro no cambia: el progreso se conserva y un libro v8 sin tocar se actualiza solo al arrancar.

| Grupo | Capítulos |
|---|---|
| **Iniciación** | **Guía de Cobbleverse** (ver abajo): un solo capítulo con toda la guía, abierto desde el principio |
| **Primeros pasos** | ¡Bienvenidos! (CariPhone, dúo, primera captura, Centro Pokémon y PC) · Equipo de entrenador (PokeNav, FishingNav, Pokébuscador, Pokédex, tarjeta de entrenador, mochila…) |
| **Cobbleverse · Liga Pokémon** | Liga Kanto, Johto, Hoenn y Sinnoh (8 medallas de `cobbleversebadges` y el trofeo de campeón cada una, en cadena) · Entrenadores (RCT y duelos contra tu dúo) |
| **Cobbleverse · Coleccionista** | Capturas (20 Poké Balls, noche/día, niveles, dimensiones) · Pokédex (hasta 800 especies y cada generación) · Los 18 tipos (premio: teselas teracristal) · Variocolores · Legendarios · Iniciales (los 27) · Pokémon de Kanto, Johto, Hoenn, Sinnoh, Teselia, Kalos, Alola, Galar y Paldea (18 conocidos por región) · Formas regionales (Alola, Galar, Hisui, Paldea) · Pokémon bebé |
| **Cobbleverse · Combate y evolución** | Combate · Dominio de tipos (derrota cada tipo) · Evolución (Eevee, intercambio, iniciales, pseudolegendarios) · Piedras evolutivas (10 piedras y 30 evoluciones) · Entrenamiento · Megas/tera/dinamax/Z (Mega Showdown) · Incursiones (Raid Dens) |
| **Cobbleverse · Vida Pokémon** | Crianza (Cobbreeding) · Fósiles y pesca · Bonguris y bayas · Cocina Pokémon (CobbleCuisine) · Máquinas técnicas (TMCraft) · Hogar Pokémon (CobbleFurnies) |
| **Desafío Dúo** | Noches de desafío (noches, nivel, categorías Infierno y Fin y, en la v8, los pases para saltar noches) · Monstruos del desafío (los 10 monstruos en tres tramos) · Escuadrones y élites · Cofres y emboscadas · Jefes del desafío (y su trofeo) |
| **Caricraft · CariPhone** | Apps y misiones · Mercado y Carins · Tienda Élite · Rutina y medallas · **Taller** (v8: Infusor de encantamientos y Desencantador) |
| **Caricraft · Vida en dúo** | Viajes y campamento · Recuerdos del dúo (fotos y crónicas) · Hucha del dúo |
| **Caricraft · CobbleCentro** | Regalos e intercambios · Expediciones y cazas · Pokédex del dúo · **Paneles y Mini Liga** (v8: tiradas, destacados, victorias, top 4 y ascensos de Bronce a Campeones) |
| **Caricraft · Compañía y aldea** (v8) | Nuestra aldea (fundar, vecinos, inaugurar, construcciones) · Vecinos y familia (corazones, CariChat, boda, hijos) · Defensa y comercio (equipo, asedios, puestos, comprador, mercado negro) · **Casino y club** (v9) · **Banco y cofre comunitario** (v9) |
| **Caritech** (v8) | Energía (cables, paneles, aerogenerador, baterías, mejoras, resonador, rancho y molino) · Máquinas (carcasa, acuñadora, procesador de menas, Terminal, destilador, Infusor mecánico) · **Gigaconstructor y gadgets** (v9: gadgets, portabaterías y armaduras mecanizadas) · **Oritech** (solo si Oritech está instalado: generador, tuberías, pulverizador, ensambladora, fundición, acero, centrifugadora y la red compartida con Caritech) |
| **Aventura** | Supervivencia · Minería · El Nether · El End · Explorador (estructuras y biomas) · Arqueología |
| **Vida en el mundo** | Granja y pesca · Herrería y mesas de trabajo · Redstone · Transporte · Colores · Música · Comercio con aldeanos |
| **Hogar y utilidades** | Mochilas y waystones · Almacenamiento (Sophisticated Storage, Tom's Storage) · Muebles (Handcrafted, Cozy Home, Beautify, Comforts) · Bloques decorativos (Rechiseled, Moar Concrete, Carved Wood) |

Los capítulos normales están adaptados a Cobbleverse: MobsBeGone quita todos los monstruos y animales vanilla (los aldeanos sí están), el datapack «No Ender Dragon» mata al dragón al aparecer (el End y sus ciudades siguen abiertos) y no hay hambre. Por eso no hay misiones de varas de blaze, pociones, tótems, cajas de shulker, huevos, leche ni miel. El polvo de blaze, las perlas de Ender, el cuero, la tinta, el slime y la pólvora salen de Pokémon (Charmander, Kirlia, Ponyta, Octillery, Goomy, Voltorb…), y el libro lo explica. **Monstruos del desafío** está en el grupo del Desafío Dúo, porque sus diez monstruos solo salen en las noches de desafío y en las emboscadas.

Las especies de los capítulos de coleccionista se comprobaron en Cobblemon 1.8.4 y en el datapack de Cobbleverse: todas están implementadas y aparecen en el mundo (o, los bebés, salen de huevos). Cuentan por la Pokédex de Cobblemon, así que vale capturarlas, eclosionarlas, evolucionarlas o recibirlas en un intercambio. Cada objeto de un mod aparece en recetas, botines o etiquetas de los datos de su mod o de los datapacks de COBBLEVERSE 1.8.0.

Las especies y etiquetas se comprobaron en Cobblemon 1.8.4 y en el datapack de Cobbleverse: Cobbleverse implementa casi todos los legendarios, salvo el trío del lago y Shaymin, que no salen en el libro. Los objetos se comprobaron en los JAR de los mods del modpack.

![Capítulo Energía (Caritech, v8): cable y panel solar completados](img/misiones_v8_energia.png)
![«¡Fundamos una aldea!» completada por la estadística del dúo](img/misiones_v8_aldea.png)

### Guía de Cobbleverse (v5, v6 y v7)

Capítulo de lectura para quien no conoce el modpack, solo en el grupo **Iniciación**, el primero del libro (desde la v7; antes estaba en Primeros pasos, y las misiones conservan sus ids). Está abierto desde el principio y va **en filas, una por tema**: ranchos; tipos; Liga y mundo; capturas; evoluciones y megas; legendarios y variocolores. Cada misión se completa marcándola como leída (o con un objeto fácil) y abre la siguiente de su fila. Todos los datos se comprobaron en la configuración y los JAR de COBBLEVERSE 1.8.0:

| Misión | Qué explica | De dónde sale |
|---|---|---|
| ¿Qué es Cobbleverse? | Cobblemon con Liga, regiones, megas, incursiones y crianza; sin hambre ni monstruos (vuelven en las noches de desafío) | Guía oficial del modpack (`help:guidebook`) |
| Ranchos: el bloque redil | Hasta 16 Pokémon por pasto, se alejan hasta 36 bloques (vallar), sin daño (SafePastures) y límite de densidad de unos 4 Pokémon pastando por chunk | `config/cobblemon/main.json` (`defaultPasturedPokemonLimit`, `pastureMaxWanderDistance`, `pastureMaxPerChunk`, que Cobblemon aplica a los Pokémon pastando alrededor) y `safepastures.json` |
| ¿Por qué tapar el rancho? | Los modelos 3D dan lag; Entity Culling no dibuja ni anima lo que no se ve, así que paredes y techo opacos (no cristal, hojas ni vallas) quitan el lag | `entityculling.json` (`tickCulling`, `solidLeaves: false`) |
| Recursos del rancho | PastureLoot: 7,5 tiradas por hora, el doble con amistad máxima, sin carne, lana, Pico afilado ni Cola sabrosa, se para con 50 objetos en el suelo; tolvas (la limpieza del suelo de Caricraft los retiraría) | `pastureloot.toml` |
| ¿Qué suelta cada Pokémon? | Apartado «Recursos» de la Pokédex, wiki de Cobblemon, PokeNav y REI (R y U) | Textos de Cobblemon (`cobblemon.ui.pokedex.info.drops`) |
| Huevos en el rancho | Un huevo cada 7 a 15 minutos, 3 huecos en el pasto y una tolva debajo los saca | `config/cobbreeding/main.json` |
| La tabla de tipos, en corto | Doble, mitad e inmunidades, el +50 % del mismo tipo y las ventajas más útiles | — |
| Los tipos en combate | Cobblemon Battle Extras marca la eficacia de cada movimiento y colorea el equipo según la ventaja | Textos de Battle Extras |
| La Liga y el level cap | Gimnasios de cuatro regiones, el level cap sube con cada líder y se ve en la Tarjeta de entrenador | Guía oficial y RCT |
| Encontrar los gimnasios | Guías Cartógrafos y la Mesa de Cartografía regional junto a un aldeano; el Guía debe estar en la dimensión del gimnasio | Guía oficial y LumyMon |
| El Mercader | Objetos especiales y recursos de monstruos por CobbleDollars; Vitrina junto a un aldeano sin profesión | Guía oficial |
| Tu PC a distancia | Tecla P | LumyMon (`key.lumymon.access_pc`, GLFW 80) |
| Incursiones | Jefes de 1 a 7 estrellas, botín según el daño, sin daño dentro | `cobblemonraiddens/common.json5` |
| Capturar bien (v6) | Vida baja hasta ×3, dormido o congelado ×2,5, paralizado, quemado o envenenado ×1,5, la mitad sin combatir y bonus a nivel bajo (menos de 13) | `CobblemonCaptureCalculator` de Cobblemon 1.8.4 |
| ¿Qué Poké Ball uso? (v6) | Efecto de las Poké Balls útiles (Veloz, Turno, Ocaso, Ensueño, Malla, Buceo, Cebo, Nivel, Nido, Acopio, Lujo, Amigo, Master, Origen antigua) | Descripciones de las Poké Balls en Cobblemon |
| Formas de evolucionar (v6) | Nivel (con hora, movimiento o bioma), piedra usada sobre el Pokémon, intercambio entre el dúo, amistad 160, aceptar con «Evolucionar» y Piedra eterna | Datos de especies de Cobblemon (`level_up`, `item_interact`, `trade`, `friendship` 160) |
| Subir la amistad (v6) | Experiencia y niveles, fuera de la Poké Ball o en el hombro hasta 160, Cascabel alivio, Lujo y Amigo Ball, bayas | `Pokemon` y `PlayerPartyStore` de Cobblemon |
| Megaevolución (v6) | Megapulsera (Piedra activadora de los Mega Meteoritos), megapiedra de cada Pokémon y megas fuera de combate con amistad 200 | Recetas y estructuras de Mega Showdown 1.3.3 y `mega_showdown/config.json` (`outSideMega`, `minBondingRequired`) |
| Movimientos Z, Dinamax y Teracristal (v6) | Pulsera Z (Piedra Brillante del desierto), Cristales Z (observatorios de la jungla), Banda Dinamax (Estrella Deseo de biomas tenebrosos), Nido Dinamax a 32 bloques, Maxisopa, Orbe Teracristal y 50 Teralitos para cambiar el teratipo | Mega Showdown (`powerSpotRange`, `dynamaxAnywhere: false`, `teraShardRequired`) |
| Cómo se consiguen los legendarios (v6) | Pokéradar (Chip Localizador de bastiones, ciudades del End, bóvedas ominosas y Team Galaxia), radar de cada legendario, niveles 40-80 y el Rayquaza variocolor de nivel 100 del End | Recetas y textos de LumyMon, `spawn_pool_world` y la función `spawn_rayquaza` del datapack de Cobbleverse |
| Buscar variocolores (v6) | 1 de cada 2.048, partículas a 48 bloques, brújula de Caricraft, huevos ×8 (Masuda ×2, padre variocolor ×2), fósiles 1/96 y miel 1/1.536 | `config/cobblemon/main.json` y `config/cobbreeding/main.json` |

La misión de mejoras del CariPhone pasa de 13 a 9 en su último escalón (las de serie: CariBox, Centro rápido, Más expediciones y Radar), porque el álbum ya no tiene límite.

![Capítulo Evolución en el libro](img/misiones_evolucion.png)

![Capítulo Granja y pesca](img/misiones_granja.png)

## Guía en cada misión

Desde la versión 3, **todas** las misiones (1.405 en la v6) explican qué hacer y qué dan. Antes solo 204 tenían texto propio (las de inicio de capítulo, las medallas, los hitos…); el resto mostraba solo el título y la tarea. La guía la genera `QuestGuide` al escribir el libro, en español y en inglés:

- **Qué hacer**, solo si la misión no trae ya su propia explicación. Una línea por tarea, sacada de la tarea misma: «Captura 50 Pokémon variocolor», «Llega a 25 en «Misiones del CariPhone» (lo cuenta Caricraft para el dúo)», «Reúne 16 × «Cobre» en el inventario», «Entra en el Nether»… Y cómo se completa: los objetos se marcan solos y no se gastan, las estadísticas se cuentan solas, las casillas se marcan a mano.
- **De qué depende**, cuando la misión anterior está en **otro capítulo** (FTB Quests no dibuja esas líneas): «Se desbloquea al completar «Todas las apps» (Apps y misiones)».
- Si es **opcional**.
- **Recompensa:** los Carins del dúo («una vez por dúo»), si hay objetos o experiencia para el jugador, y que hay que pulsar las recompensas para recogerlas.

![Guía de una misión de escalera](img/misiones_guia.png)

## Aviso de misiones por recoger

Por si a alguien se le olvida abrir el libro: cada **10 minutos** (`quests.reminderMinutes`, de 0 a 240; 0 = nunca), a cada jugador que tenga misiones **completadas con recompensas sin recoger** le sale:

- En el **chat**, un recuadro dorado: «★ ¡Tienes N misiones completadas por recoger!» y un botón **[Abrir el libro]** que abre FTB Quests (`/ftbquests open_book`, que no pide permisos).
- En la **barra de acción**, «★ N misiones completadas en el libro — ¡recógelas! ★».
- Un **sonido** de subida de nivel y un aviso del CariPhone.

El primero llega un minuto después de entrar. Si no tiene nada por recoger, no se le dice nada. Se cuentan las misiones de FTB Quests que están completas y tienen alguna recompensa sin recoger para ese jugador (`TeamData.isCompleted` y `hasUnclaimedRewards`). Sin FTB Quests no hace nada.

![Aviso en el chat](img/misiones_aviso.png)

## Recompensas

- **Carins:** son una recompensa de comando que llama a `/caricraft misiones premio {p} <capitulo.mision> <cantidad>` con permiso 2. El servidor los abona al monedero del dúo **una sola vez por dúo**: si los dos completáis la misma misión, la segunda vez avisa «Tu dúo ya cobró los Carins de esta misión del libro». Se guarda en el grupo (`questRewards`), se une al vincular el dúo y se conserva al separarlo, así que no se puede cobrar dos veces desvinculándose.
- `quests.rewardMultiplier` (por defecto `1.0`, de 0 a 10) escala lo que paga el servidor. El libro sigue mostrando la cifra base.
- Tope de 10.000 Carins por misión. En total el libro reparte unos 210.000 Carins, la mayor parte en las misiones largas y opcionales; si os parece mucho, bajad el multiplicador (por ejemplo, a `0.5`).
- También hay objetos (Poké Balls, caramelos, teselas, Master Balls en hitos) y experiencia. Esos los recibe cada jugador.

![Misión con tarea de estadística y premio en Carins](img/misiones_carins.png)

## Progreso de Caricraft en FTB Quests

Las tareas de los capítulos de Caricraft son de tipo **estadística**. El servidor copia cada 5 segundos (y al entrar) el progreso del grupo a estadísticas propias `caricraft:*` de cada miembro. Son valores absolutos: lo que ya habíais hecho antes de instalar el libro también cuenta. Salen en la pantalla de Estadísticas de Minecraft. `quests.statsMirror` lo desactiva.

| Estadística | Qué cuenta |
|---|---|
| `duo_linked`, `apps_owned`, `upgrades`, `camp_set` | Dúo vinculado, apps compradas, mejoras compradas, campamento montado |
| `carins`, `savings`, `savings_interest` | Carins en el monedero, en la hucha e intereses ganados |
| `missions_claimed`, `market_purchases`, `purchases` | Misiones del CariPhone, compras en el Mercado y en la tienda |
| `elite_owned`, `elite_purchases`, `elite_spent` | Tienda Élite comprada, compras en ella y Carins gastados |
| `photos`, `travels`, `notes`, `biomes` | Fotos, viajes, notas de las crónicas, biomas descubiertos |
| `blocks_mined`, `items_crafted`, `distance_m`, `mobs_defeated` | Bloques picados, objetos fabricados, metros recorridos y monstruos derrotados por el dúo |
| `challenge_nights`, `challenge_kills`, `challenge_level`, `challenge_tier`, `challenge_squads`, `challenge_elites`, `challenge_chests`, `challenge_bosses` | Desafío Dúo (`challenge_tier`: 1 superficie, 2 Infierno, 3 Fin) |
| `streak_best`, `weekly_events`, `medals` | Rutina y Vitrina (tramos de medalla) |
| `mystery_gifts`, `wonder_trades`, `pokemon_sold`, `pokemon_trained`, `pocket_heals`, `expeditions`, `hunts_cleared`, `shiny_caught`, `duo_species`, `duo_legends` | CobbleCentro y Pokédex del dúo |
| `village_founded`, `town_inaugurated`, `villagers`, `best_hearts`, `marriages`, `village_children`, `buildings` (v8) | Compañía: aldea fundada e inaugurada, vecinos adultos, corazones del mejor amigo, bodas, niños nacidos en la aldea y construcciones declaradas (se leen del estado de la aldea) |
| `sieges_won`, `goods_bought`, `buyer_carins`, `black_market` (v8) | Asedios ganados, compras en los puestos, Carins que pagó el comprador y compras en el mercado negro |
| `enchant_infusions`, `disenchants`, `mech_infusions`, `challenge_passes` (v8) | Taller (encantamientos infundidos y separados), Infusor mecánico y pases del desafío usados |
| `banner_pulls`, `banner_featured`, `league_wins`, `league_podiums`, `league_promotions` (v8) | Paneles destacados y Mini Liga (tiradas, destacados, victorias, semanas en el top 4 y ascensos) |
| `gigaconstructor`, `mech_armor_infusions` (v9) | App Gigaconstructor comprada y mecanizaciones de armadura |
| `casino_built`, `bank_built`, `club_trainers`, `club_trainings`, `club_bets_won` (v9) | Casino y banco declarados y en pie, entrenadores del club, entrenamientos y apuestas ganadas |
| `communal_items`, `offline_items` (v9) | Objetos que han entrado en el cofre comunitario y objetos producidos sin chunks cargados |

Los contadores de la v8 empiezan a contar con la versión que los trae (los que salen del estado, como los vecinos o las bodas, cuentan lo que ya había). Los de acciones del CariPhone (Taller, Infusor mecánico, puestos, mercado negro y pases) los sube `core/quests/ActionStats` cuando la acción sale bien.

## Jugar en dúo

FTB Quests guarda el progreso por **equipos de FTB Teams**. Para compartir el libro: `/ftbteams party create` y `/ftbteams party invite <nombre>`. Si cada uno va por su cuenta también funciona: las estadísticas de Caricraft son del dúo y los Carins se cobran igual una sola vez.

## Detalles y límites

- Las medallas, los trofeos y demás objetos cuentan si están **en el inventario**. Una medalla guardada en su caja no cuenta; se puede sacar o pulsar «Entregar» en la tarea.
- Las medallas no exigen un orden: cada una depende de la misión de inicio de su región y el trofeo de las ocho.
- Las misiones que dependen de mods o mecánicas que un servidor puede desactivar (Z, ultraexplosión, legendarios concretos, colecciones completas de la Pokédex…) son **opcionales** y no bloquean nada.
- El libro se puede editar en el editor de FTB Quests (`/ftbquests editing_mode`). A partir de ahí Caricraft deja de actualizarlo solo.

## Código

- `core/quests` (Java puro, con tests): modelo del libro (`QuestBook`, `ChapterDef`, `QuestDef`, `QuestTask`, `PokeGoal`, `QuestReward`), escritor `QuestBookWriter` + `Snbt` con el formato de FTB Quests 2101 (archivo versión 13, traducciones en `lang/es_es.snbt` y `lang/en_us.snbt`), lector `SnbtReader` y huella de contenido `QuestBookFingerprint`, ids estables `QuestIds`, estadísticas `QuestStats` y premios `QuestRewardService`.
- Las tareas de Pokémon son del tipo `cobblemon_tasks:cobblemon_task` (así lo registra Cobblemon Quests Reloaded; el id del mod es `cobblemon_quests-reloaded`). Se escriben todos sus campos, porque uno ausente se leería como 0 (un `time_max` a 0 no dejaría avanzar nunca la tarea).
- `core/quests/content`: el contenido, capítulo a capítulo. **Al cambiarlo, sube `CaricraftQuestBook.VERSION`** y no cambies claves existentes.
- `core/quests/QuestGuide`: la guía de cada misión (tests en `QuestGuideTest`).
- `server/quests`: `QuestBookInstaller`, `QuestStatsMirror`, `QuestReminder` (el aviso) y `QuestCommands`.
- El formato se sacó de archivos guardados por el propio FTB Quests 2101.1.39 y de las clases de FTB Quests y Cobblemon Quests Reloaded 2.0.2 (campos de cada tarea y recompensa). Caricraft no compila contra FTB Quests: el aviso de misiones por recoger lo lee por reflexión (`ServerQuestFile.INSTANCE`, `getTeamData`, `forAllQuests`, `TeamData.isCompleted` y `hasUnclaimedRewards`, comprobados en el JAR de FTB Quests 2101.1.39). Si no los encuentra, el aviso se desactiva y lo dice el registro.
