# Entrenadores de la Mini Liga (`trainers.json`)

Guía completa del fichero de entrenadores de la Mini Liga de CobbleCari: dónde está, qué campos lleva cada entrenador y
cada Pokémon, qué es obligatorio, qué valores admite, cómo comprobarlo y cómo pedirle a otra IA que cree más.
Las reglas de la liga (categorías, puntos, premios) están en [`COBBLEVERSE.md`](COBBLEVERSE.md#mini-liga-semanal).

## 1. Dónde está y cómo se carga

| Qué | Ruta |
| --- | --- |
| **Plantilla del mod** (la que se edita para el repositorio) | `src/main/resources/data/caricraft/league/trainers.json` |
| Plantilla propia de un servidor (manda sobre la del mod) | `config/caricraft_league.json` |
| Código que la lee y valida | `src/main/java/com/chicoestudioso/caricraft/server/cobbleverse/LeagueManager.java` (`loadRoster`, `checkTeam`) |
| Código que la pasa a rctapi (especies, sexo, etapas) | `src/main/java/com/chicoestudioso/caricraft/integration/rct/LeagueBattles.java` (`init`, `prepareTeam`, `checkStages`) |
| Comprobador y generador | `tools/league_trainers.py` |
| Test que vigila la plantilla del mod | `src/test/java/com/chicoestudioso/caricraft/core/LeagueServiceTest.java` (`bundledTrainersFollowTheFormat`) |

- Al arrancar el servidor se lee `config/caricraft_league.json` si existe. Si no, se lee la del mod.
- Para probar cambios **sin recompilar**:
  1. Copia `trainers.json` a `config/caricraft_league.json`.
  2. Edítalo.
  3. Ejecuta `/caricraft liga recargar` (permiso de operador).

  El comando dice cuántos entrenadores se cargaron y, uno por línea, por qué se descartó o corrigió cada uno.
- Un entrenador con un fallo se descarta él solo. Los demás se cargan igual.
- Todo lo que se descarta o corrige también queda en `logs/latest.log` (líneas `Mini Liga:`).

## 2. Estructura del fichero

```jsonc
{
  "_guide": { ... },          // documentación dentro del propio fichero; el mod no la lee
  "format": 1,                // versión del formato (no tocar)
  "tiers": {                  // una entrada por categoría: nivel máximo e IA por defecto
    "bronze":   { "maxLevel": 20,  "ai": { ... } },
    "silver":   { "maxLevel": 35,  "ai": { ... } },
    "gold":     { "maxLevel": 50,  "ai": { ... } },
    "platinum": { "maxLevel": 65,  "ai": { ... } },
    "master":   { "maxLevel": 80,  "ai": { ... } },
    "champion": { "maxLevel": 100, "ai": { ... } }
  },
  "trainers": [               // la lista de entrenadores; se añaden más al final
    { "id": "bronze_lia", "tier": "bronze", "character": "lia", "name": "Lía, la de los cielos", "team": [ ... ] },
    ...
  ]
}
```

- **Comentarios:** JSON no admite comentarios. Cualquier clave que empiece por `_` se ignora: `_guide`, `"_nota": "..."`
  dentro de un entrenador o de un Pokémon, etc. Sirven para dejar notas.
- **Comas:** entre un entrenador y el siguiente va una coma, pero no después del último. Una coma que falta o sobra
  rompe todo el fichero. El comprobador y el comando de recarga lo dicen.
- **`maxLevel`** de `tiers` es informativo: el nivel máximo de cada categoría está fijado en el mod (ver §5).

## 3. Campos de cada entrenador

| Campo | ¿Obligatorio? | Tipo | Qué es | Ejemplo |
| --- | --- | --- | --- | --- |
| `id` | **Sí** | texto | Identificador único, en minúsculas y sin espacios. Recomendado: `categoría_personaje`. Si se repite, el segundo se descarta | `"gold_nuria"` |
| `tier` | **Sí** | texto | **Categoría (liga) a la que pertenece**, según la dificultad: `bronze`, `silver`, `gold`, `platinum`, `master` o `champion` | `"gold"` |
| `name` | **Sí** | texto | **Nombre del entrenador**, el que se ve en el combate y en el CariPhone (puede llevar tildes y espacios) | `"Nuria, la jardinera"` |
| `team` | **Sí** | lista | De 1 a 6 Pokémon (§4). El orden es el de salida al combate | `[ {...}, {...} ]` |
| `character` | No | texto | Personaje al que pertenece. Agrupa al mismo personaje en varias categorías, para que aparezca «mejorado» en las ligas altas. Si falta, se usa el `id` | `"nuria"` |
| `ai` | No | objeto | IA solo para este entrenador (§6). Si falta, se usa la de su categoría en `tiers` | `{"type":"rct","data":{...}}` |
| `battleTheme` | No | texto | Música del combate (id de un sonido) | `"cobblemon:battle.pvn.default"` |

## 4. Campos de cada Pokémon

Es el formato de equipo de Radical Cobblemon Trainers API (rctapi 0.16.2), comprobado en su JAR.

| Campo | ¿Obligatorio? | Tipo | Qué es | Ejemplo |
| --- | --- | --- | --- | --- |
| `species` | **Sí** | texto | **Especie**, en minúsculas, en inglés y sin espacios ni signos (`mrmime`, `ironvaliant`, `farfetchd`). Sin `cobblemon:` | `"garchomp"` |
| `moveset` | **Sí** | lista | **De 1 a 4 movimientos**, en minúsculas, en inglés y sin espacios ni guiones (`closecombat`, `uturn`, `willowisp`). Deberían ser movimientos que la especie aprende (el comprobador avisa si no) | `["earthquake","dragonclaw","stoneedge","swordsdance"]` |
| `level` | Recomendado | número | Nivel. **Siempre el nivel máximo de la categoría** (Bronce 20, Plata 35, Oro 50, Platino 65, Maestro 80, Campeones 100). Los rivales combaten siempre a ese nivel: si falta o se pone otro, el mod pone el máximo y avisa | `50` |
| `gender` | Recomendado | texto | **Sexo:** `MALE` (macho), `FEMALE` (hembra) o `GENDERLESS` (sin sexo), en mayúsculas. Tiene que ser posible para la especie: Chansey solo `FEMALE`, Tauros solo `MALE`, Magnemite solo `GENDERLESS`. Si falta o no es posible, el mod elige uno válido (siempre el mismo) | `"FEMALE"` |
| `nature` | Recomendado | texto | **Naturaleza**, en minúsculas y en inglés (tabla en §7). Si falta, sale al azar en cada combate | `"jolly"` |
| `ability` | Recomendado | texto | **Habilidad**, en minúsculas, en inglés y sin espacios. Puede ser la oculta. Tiene que poder tenerla la especie (o su forma) | `"roughskin"` |
| `ivs` | Recomendado | objeto | **IV** de 0 a 31 por estadística (`hp`, `atk`, `def`, `spa`, `spd`, `spe`). Las que falten valen 0 | `{"hp":31,"atk":31,"def":31,"spa":31,"spd":31,"spe":31}` |
| `evs` | Recomendado | objeto | **EV** de 0 a 252 por estadística y **510 como mucho en total**. Las que falten valen 0. `{}` = sin EV | `{"atk":252,"spe":252,"hp":4}` |
| `heldItem` | No | texto o lista | **Objeto equipado.** Un id, o una lista (se usa el primero que exista). Sin prefijo se entiende `cobblemon:`. Los de Minecraft necesitan `minecraft:`. Lista de objetos útiles en §7 | `"life_orb"` |
| `shiny` | No | sí/no | Variocolor (solo estético). Por defecto `false` | `true` |
| `aspects` | No | lista | **Forma**: `alolan`, `galarian`, `hisuian`, `paldean`… (Ninetales de Alola = `species: "ninetales"` + `aspects: ["alolan"]`) | `["alolan"]` |
| `nickname` | No | texto | Mote | `"Brasa"` |

Las estadísticas de `ivs` y `evs` se escriben siempre así:

| Clave | Estadística |
| --- | --- |
| `hp` | PS |
| `atk` | Ataque |
| `def` | Defensa |
| `spa` | Ataque especial |
| `spd` | Defensa especial |
| `spe` | Velocidad |

## 5. Categorías (ligas) y dificultad

La categoría se elige con `tier`. El nivel máximo lo fija el mod. El resto de columnas son **recomendaciones**: es lo
que siguen los 48 entrenadores base, para que la dificultad suba de forma pareja.

| `tier` | Liga | Nivel máximo | Pokémon | IV | EV | Objeto | IA por defecto |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `bronze` | Bronce | 20 | 3 | 12 | ninguno | no | casi al máximo |
| `silver` | Plata | 35 | 4 | 20 | 128 en dos estadísticas | no | casi al máximo |
| `gold` | Oro | 50 | 5 | 31 | 252 / 252 / 4 | sí | al máximo |
| `platinum` | Platino | 65 | 6 | 31 | 252 / 252 / 4 | sí | al máximo |
| `master` | Maestro | 80 | 6 | 31 | 252 / 252 / 4 | sí | al máximo |
| `champion` | Campeones | 100 | 6 | 31 | 252 / 252 / 4 | sí, y un «as» | al máximo |

- El jugador solo puede combatir en una categoría si su level cap de COBBLEVERSE llega a su nivel máximo.
- La liga de **Campeones** se abre además al vencer a los campeones de las 4 regiones.

## 6. Reglas que comprueba el mod

1. `id` único y no vacío, `tier` válido y de 1 a 6 Pokémon. Si no, **el entrenador se descarta**.
2. **Nivel:** los rivales van **siempre al nivel máximo de su categoría**. Si el fichero pone otro nivel (o ninguno),
   se pone el máximo y se avisa.
3. **Etapa:** solo especies que **existan a ese nivel** por su cadena de evolución. Si no, **el entrenador se descarta**.
   Es la misma regla que se aplica a los Pokémon del jugador:
   - Charizard evoluciona al 36: no vale en Bronce (20) ni en Plata (35).
   - Charmeleon evoluciona al 16: vale en Bronce.
   - Las evoluciones sin nivel (piedra, amistad, intercambio) no suben el mínimo: Alakazam vale en Plata. Los
     entrenadores base no las usan antes de Plata.
4. **Especie, movimientos, habilidad, naturaleza y objeto** tienen que existir en Cobblemon. Si no, rctapi lo rechaza y
   **el entrenador se descarta** (el motivo sale en el comando y en el log).
5. **Sexo** imposible para la especie: se corrige solo.
6. **IV** de 0 a 31; **EV** de 0 a 252, 510 en total; como mucho 4 movimientos. Si no, se descarta.
7. **Cada categoría necesita al menos 5 entrenadores:** cada semana salen 5 al azar, los mismos para todos. Con más hay
   más variedad semana a semana.
8. Los objetos de mochila (`bag`) no se usan: en la liga nadie usa objetos durante el combate.
9. Norma de la liga, no obligatoria: **nada de legendarios, míticos ni ultraentes.** El comprobador avisa.

## 7. Valores válidos

**Naturalezas** (`nature`):

| Naturaleza | Sube | Baja |
| --- | --- | --- |
| `hardy`, `docile`, `serious`, `bashful`, `quirky` | — | — |
| `lonely` | atk | def |
| `brave` | atk | spe |
| `adamant` | atk | spa |
| `naughty` | atk | spd |
| `bold` | def | atk |
| `relaxed` | def | spe |
| `impish` | def | spa |
| `lax` | def | spd |
| `timid` | spe | atk |
| `hasty` | spe | def |
| `jolly` | spe | spa |
| `naive` | spe | spd |
| `modest` | spa | atk |
| `mild` | spa | def |
| `quiet` | spa | spe |
| `rash` | spa | spd |
| `calm` | spd | atk |
| `gentle` | spd | def |
| `sassy` | spd | spe |
| `careful` | spd | spa |

**Sexo** (`gender`): `MALE`, `FEMALE`, `GENDERLESS`.

**Objetos equipados útiles** (comprobados en Cobblemon 1.8.4):

| Tipo | Objetos |
| --- | --- |
| Daño | `life_orb`, `choice_band`, `choice_specs`, `expert_belt`, `muscle_band`, `wise_glasses`, `loaded_dice`, `punching_glove` |
| Velocidad | `choice_scarf`, `quick_claw` |
| Supervivencia | `leftovers`, `black_sludge`, `sitrus_berry`, `assault_vest`, `focus_sash`, `rocky_helmet`, `heavy_duty_boots`, `eviolite`, `air_balloon`, `shell_bell` |
| Estado y efectos | `lum_berry`, `white_herb`, `mental_herb`, `power_herb`, `mirror_herb`, `covert_cloak`, `clear_amulet`, `ability_shield`, `weakness_policy`, `throat_spray` |
| Bayas de pellizco | `salac_berry`, `custap_berry` |
| Orbes | `flame_orb`, `toxic_orb` |
| Clima y pantallas | `damp_rock`, `heat_rock`, `smooth_rock`, `icy_rock`, `light_clay` |
| Golpe crítico | `scope_lens`, `razor_claw` |
| Precisión / retroceso | `kings_rock`, `bright_powder` |
| Potenciadores de tipo | `black_belt`, `mystic_water`, `miracle_seed`, `magnet`, `never_melt_ice`, `poison_barb`, `soft_sand`, `sharp_beak`, `twisted_spoon`, `silver_powder`, `hard_stone`, `spell_tag`, `dragon_fang`, `black_glasses`, `metal_coat`, `silk_scarf`, `fairy_feather` |

**Movimientos y habilidades:** usan el id en inglés de Pokémon Showdown, en minúsculas y sin espacios, guiones ni
apóstrofos.

| Nombre en inglés | id |
| --- | --- |
| *Close Combat* | `closecombat` |
| *U-turn* | `uturn` |
| *King's Shield* | `kingsshield` |
| *Will-O-Wisp* | `willowisp` |
| *Swift Swim* | `swiftswim` |

## 8. La IA de RCT

```json
"ai": { "type": "rct", "data": { "moveBias": 1.0, "statusMoveBias": 0.65, "switchBias": 1.0, "maxSelectMargin": 0.0 } }
```

| Parámetro | Rango | Qué hace |
| --- | --- | --- |
| `moveBias` | 0–1 | Lo bien que elige el movimiento (1 = siempre el mejor) |
| `statusMoveBias` | 0–1 | Cuánto recurre a movimientos de estado (dormir, quemar, subir estadísticas) |
| `switchBias` | 0–1 | Lo bien que decide cuándo cambiar de Pokémon |
| `maxSelectMargin` | 0 o más | Margen de error al elegir (0 = ninguno) |

| Ajuste | Categorías | `moveBias` | `statusMoveBias` | `switchBias` | `maxSelectMargin` |
| --- | --- | --- | --- | --- | --- |
| Casi al máximo | Bronce y Plata | 0.95 | 0.6 | 0.95 | 0.05 |
| Al máximo | De Oro a Campeones | 1.0 | 0.65 | 1.0 | 0.0 |

- **Para cambiar la dificultad de toda una categoría:** edita su `ai` en `tiers`.
- **Para un entrenador concreto:** ponle su propio `ai`.

## 9. Ejemplo completo

```json
{
  "id": "gold_nuria",
  "tier": "gold",
  "character": "nuria",
  "name": "Nuria, la jardinera",
  "_nota": "Equipo de sol y nieve; sale de Oro en adelante",
  "team": [
    {
      "species": "venusaur", "level": 50, "gender": "FEMALE", "nature": "modest", "ability": "chlorophyll",
      "moveset": ["gigadrain", "sludgebomb", "sleeppowder", "synthesis"],
      "ivs": {"hp": 31, "atk": 31, "def": 31, "spa": 31, "spd": 31, "spe": 31},
      "evs": {"spa": 252, "spe": 252, "hp": 4},
      "heldItem": "black_sludge"
    },
    {
      "species": "ninetales", "aspects": ["alolan"], "level": 50, "gender": "FEMALE", "nature": "timid",
      "ability": "snowwarning", "moveset": ["blizzard", "moonblast", "auroraveil", "freezedry"],
      "ivs": {"hp": 31, "atk": 31, "def": 31, "spa": 31, "spd": 31, "spe": 31},
      "evs": {"spa": 252, "spe": 252, "hp": 4},
      "heldItem": "light_clay"
    }
  ]
}
```

Este ejemplo también está en la clave `_guide.template` de `trainers.json` y pasa el comprobador sin errores.

## 10. Comprobar el fichero antes de usarlo

Comprobar la plantilla del mod:

```bash
python3 tools/league_trainers.py check
```

Comprobar otro fichero:

```bash
python3 tools/league_trainers.py check config/caricraft_league.json
```

El comprobador usa los datos reales del JAR de Cobblemon. Lo busca solo después de `./gradlew build`; si no, se le pasa
con `--jar ruta/al/cobblemon.jar`.

- **ERROR:** el mod descartaría al entrenador. Por ejemplo, una especie que no existe, una etapa que no existe a ese
  nivel, un movimiento, habilidad, naturaleza u objeto desconocido, un `tier` inválido, un `id` repetido o EV de más.
- **AVISO:** se carga igual, pero conviene corregirlo. Por ejemplo, un movimiento que la especie no aprende, una
  habilidad que no puede tener, un sexo imposible, un nivel por debajo del máximo, un legendario o menos de 5
  entrenadores en una categoría.
- Devuelve 1 si hay errores, así que sirve en scripts.

**En el servidor:** `/caricraft liga recargar` hace las mismas comprobaciones al cargar y las enseña en el chat.

## 11. Pedirle entrenadores a otra IA

Copia este texto, cambia lo que va entre corchetes y pega detrás el bloque `_guide` de `trainers.json` (o este documento):

```text
Necesito [N] entrenadores nuevos para la Mini Liga de mi mod de Minecraft (Cobblemon 1.8.4), en JSON, con
EXACTAMENTE el formato del ejemplo de abajo. Devuélveme solo una lista JSON de entrenadores (sin texto alrededor)
para pegar al final de "trainers" en mi trainers.json.

Reglas obligatorias:
- Campos de cada entrenador: id (único, minúsculas, formato categoría_personaje), tier (bronze, silver, gold,
  platinum, master o champion), character, name (nombre visible en español) y team (de 1 a 6 Pokémon).
- Campos de cada Pokémon: species, level, gender, nature, ability, moveset (1 a 4), ivs, evs y, desde gold,
  heldItem.
- Ids en inglés de Pokémon Showdown, en minúsculas y sin espacios ni guiones: especies (mrmime), movimientos (uturn),
  habilidades (swiftswim), naturalezas (jolly) y objetos (life_orb).
- gender en mayúsculas: MALE, FEMALE o GENDERLESS, y posible para la especie.
- level = SIEMPRE el nivel máximo de la categoría: bronze 20, silver 35, gold 50, platinum 65, master 80,
  champion 100.
- Solo etapas evolutivas que existan a ese nivel. Ejemplo: Charizard evoluciona al 36, así que no vale en bronze
  ni silver; usa Charmeleon.
- Las habilidades y los movimientos tienen que ser legales para esa especie en la generación 9.
- IV de 0 a 31; EV de 0 a 252 por estadística y 510 en total. Claves: hp, atk, def, spa, spd, spe.
- Por categoría: bronze 3 Pokémon, IV 12, sin EV ni objeto; silver 4 Pokémon, IV 20, 128 EV en dos estadísticas,
  sin objeto; gold 5 Pokémon y desde platinum 6, todos con IV 31, EV 252/252/4 y objeto.
- Nada de legendarios, míticos ni ultraentes. No repitas especie dentro de un mismo equipo.
- Cada personaje (character) puede tener una versión por categoría, cada vez más fuerte, con la misma temática.

Temática que quiero: [p. ej. «una entrenadora de tipo hielo y un pescador de tipo agua»]
Categorías: [p. ej. «una versión de cada uno en todas las categorías»]

Formato de ejemplo:
[pega aquí _guide.template de trainers.json]
```

Después:

1. Pega la lista al final de `trainers` (con una coma tras el último entrenador que ya había).
2. Pasa `python3 tools/league_trainers.py check` y arregla los ERRORES (los AVISOS son opcionales).
3. Prueba con `/caricraft liga recargar` en el servidor.

## 12. Mantenimiento

- `trainers.json` es **la fuente de verdad**: se edita a mano o con ayuda de una IA.
- `python3 tools/league_trainers.py generate --force` **vuelve a crear los 48 entrenadores base y borra lo añadido a
  mano**. Solo hace falta para rehacer los personajes base del script. Sin `--force` no hace nada.
- `python3 tools/league_trainers.py guide` actualiza solo el bloque `_guide` sin tocar los entrenadores.
- Al actualizar Cobblemon o rctapi:
  1. Recompila.
  2. Pasa `check`: si cambian especies, movimientos o evoluciones, lo dirá.
  3. Revisa en `LeagueBattles.java` las clases de rctapi que se usan (`RCTApi`, `TrainerModel`, `TrainerNPC`,
     `TrainerPlayer`, `BattleRules`, `Events.BATTLE_ENDED`). Las versiones fijadas están en `gradle.properties` y
     `docs/ENVIRONMENT_AUDIT.md`.
