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
- `quests.autoInstall` (por defecto `true`) en `config/caricraft.json` lo desactiva.

### Comandos

| Comando | Permiso | Qué hace |
|---|---|---|
| `/caricraft misiones` o `… estado` | 2 | Versión del libro, capítulos y misiones, si están FTB Quests y Cobblemon Quests, y estado de la carpeta (sin libro, al día, versión anterior, editado o ajeno). |
| `/caricraft misiones instalar` | 3 | Hace copia de seguridad del libro actual, escribe el de Caricraft y ejecuta `/ftbquests reload`. Exige FTB Quests y Cobblemon Quests. |
| `/caricraft misiones premio <jugador> <clave> <carins>` | 2 | Lo usa el propio libro para pagar los Carins (ver abajo). |

## Contenido (versión 1)

**30 capítulos y 615 misiones** (124 opcionales), en cinco grupos:

| Grupo | Capítulos |
|---|---|
| Primeros pasos | ¡Bienvenidos! (CariPhone, dúo, primera captura, Centro Pokémon y PC) |
| Cobbleverse · Liga Pokémon | Liga Kanto, Johto, Hoenn y Sinnoh (8 medallas de `cobbleversebadges` y el trofeo de campeón cada una, en cadena), Entrenadores (RCT y duelos contra tu dúo) |
| Cobbleverse · Pokémon | Capturas (20 Poké Balls, noche/día, niveles, dimensiones), Pokédex (hasta 800 especies y cada generación), Los 18 tipos (premio: teselas teracristal), Evolución (Eevee, intercambio, iniciales, pseudolegendarios), Combate, Variocolores, Legendarios, Crianza (Cobbreeding), Fósiles y pesca, Megas/tera/dinamax/Z (Mega Showdown), Incursiones (Raid Dens), Entrenamiento, Bonguris y bayas |
| Caricraft | CariPhone, Vida en dúo, Desafío Dúo, Rutina y medallas, CobbleCentro |
| Aventura | Supervivencia, El Nether, El End, Explorador, Cazador, Utilidades del pack |

Los capítulos de aventura están adaptados a Cobbleverse: MobsBeGone quita todos los monstruos vanilla, el datapack «No Ender Dragon» mata al dragón al aparecer (el End y sus ciudades siguen abiertos) y no hay hambre. Por eso no hay misiones de varas de blaze, pociones, tótems ni cajas de shulker. El polvo de blaze y las perlas de Ender salen de Pokémon (Charmander, Ponyta, Kirlia…), y el libro lo explica. El capítulo **Cazador** cuelga del Desafío Dúo, porque sus diez monstruos solo salen en las noches de desafío y en las emboscadas.

Las especies y etiquetas se comprobaron en Cobblemon 1.8.4 y en el datapack de Cobbleverse: Cobbleverse implementa casi todos los legendarios, salvo el trío del lago y Shaymin, que no salen en el libro. Los objetos se comprobaron en los JAR de los mods del modpack.

![Capítulo Evolución en el libro](img/misiones_evolucion.png)

## Recompensas

- **Carins:** son una recompensa de comando que llama a `/caricraft misiones premio {p} <capitulo.mision> <cantidad>` con permiso 2. El servidor los abona al monedero del dúo **una sola vez por dúo**: si los dos completáis la misma misión, la segunda vez avisa «Tu dúo ya cobró los Carins de esta misión del libro». Se guarda en el grupo (`questRewards`), se une al vincular el dúo y se conserva al separarlo, así que no se puede cobrar dos veces desvinculándose.
- `quests.rewardMultiplier` (por defecto `1.0`, de 0 a 10) escala lo que paga el servidor. El libro sigue mostrando la cifra base.
- Tope de 10.000 Carins por misión. En total el libro reparte unos 146.500 Carins, la mayor parte en las misiones largas y opcionales.
- También hay objetos (Poké Balls, caramelos, teselas, Master Balls en hitos) y experiencia. Esos los recibe cada jugador.

![Misión con tarea de estadística y premio en Carins](img/misiones_carins.png)

## Progreso de Caricraft en FTB Quests

Las tareas de los capítulos de Caricraft son de tipo **estadística**. El servidor copia cada 5 segundos (y al entrar) el progreso del grupo a estadísticas propias `caricraft:*` de cada miembro. Son valores absolutos: lo que ya habíais hecho antes de instalar el libro también cuenta. Salen en la pantalla de Estadísticas de Minecraft. `quests.statsMirror` lo desactiva.

| Estadística | Qué cuenta |
|---|---|
| `duo_linked`, `apps_owned`, `upgrades`, `camp_set` | Dúo vinculado, apps compradas, mejoras compradas, campamento montado |
| `carins`, `savings`, `savings_interest` | Carins en el monedero, en la hucha e intereses ganados |
| `missions_claimed`, `market_purchases`, `purchases` | Misiones del CariPhone, compras en el Mercado y en la tienda |
| `photos`, `travels`, `notes`, `biomes` | Fotos, viajes, notas de las crónicas, biomas descubiertos |
| `challenge_nights`, `challenge_kills`, `challenge_level`, `challenge_squads`, `challenge_elites`, `challenge_chests`, `challenge_bosses` | Desafío Dúo |
| `streak_best`, `weekly_events`, `medals` | Rutina y Vitrina (tramos de medalla) |
| `mystery_gifts`, `wonder_trades`, `pokemon_sold`, `pokemon_trained`, `pocket_heals`, `expeditions`, `hunts_cleared`, `shiny_caught`, `duo_species`, `duo_legends` | CobbleCentro y Pokédex del dúo |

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
- `server/quests`: `QuestBookInstaller`, `QuestStatsMirror` y `QuestCommands`.
- El formato se sacó de archivos guardados por el propio FTB Quests 2101.1.39 y de las clases de FTB Quests y Cobblemon Quests Reloaded 2.0.2 (campos de cada tarea y recompensa). Ninguna API de FTB se usa en el código.
