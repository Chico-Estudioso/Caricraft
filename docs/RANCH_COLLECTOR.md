# Recolector del rancho

Bloque de CobbleCari, en la pestaña de Caritech. Guarda lo que sueltan los Pokémon de los **ranchos** (bloques redil de Cobblemon), **también lo que habrían soltado mientras no estabais**.

Con Cobblemon solo, los ranchos no sueltan nada. En COBBLEVERSE lo hace **PastureLoot**: cada Pokémon de un rancho suelta objetos de su tabla de botín unas 7,5 veces por hora, más con amistad alta. Pero solo mientras su chunk está cargado y mueve entidades. En cuanto os vais de casa, el rancho se para y ese tiempo se pierde. El Recolector lo recupera al volver.

## Cómo se usa
1. **Ponlo cerca de los ranchos.** Se vincula solo a los que estén a **8 bloques** o menos, hasta **4 ranchos** por Recolector. Si un rancho tiene dos Recolectores cerca, va al **más cercano**.
2. **Con la llave inglesa de Caritech** se vincula a mano:
   - **Clic en un rancho** (cualquiera de sus dos bloques): lo elige. La barra de acción dice si ya va a algún Recolector.
   - **Clic en un Recolector**: lo vincula (hasta a **16 bloques**) o, si ya era suyo, lo **desvincula**. Un rancho desvinculado a mano no se vuelve a vincular solo a ese Recolector.
   - Lo vinculado a mano manda sobre lo automático. Si otro Recolector lo tenía a mano, se lo quita.
   - **Clic en un Recolector sin rancho elegido**: resumen («Ranchos: 3/4 · Pokémon: 14 · Lleno al 40 %»).
3. **Ábrelo con clic derecho**: es un cofre grande de **54 huecos**.
   - Las tolvas y tuberías sacan por cualquier cara; meter no se puede.
   - Da señal a un comparador.
   - Al romperlo suelta lo que tenga dentro, y sus ranchos quedan libres.

## Qué recoge
- **Mientras estáis** (cada segundo): **solo lo que sueltan los Pokémon de sus ranchos**. Así la limpieza del suelo de Caricraft no se lo lleva y PastureLoot no se para por tener 50 objetos en el suelo.
  - Cobblemon y PastureLoot crean cada objeto justo en la posición del Pokémon. En ese momento el servidor ve que ahí hay un Pokémon atado a un rancho y marca el objeto con su rancho (una etiqueta que se guarda con el objeto).
  - El Recolector solo coge los objetos marcados con uno de sus ranchos. Lo que sale de un **cultivo**, una granja, un mob o lo que tira un jugador se queda en el suelo, aunque caiga dentro de la zona del rancho.
  - Lo que ya estaba en el suelo antes de actualizar a esta versión no lleva marca y no se recoge.
- **Al volver**: cuando el chunk de un rancho vuelve a funcionar, cuenta el tiempo que ha estado parado y tira el botín de ese tiempo **como lo haría PastureLoot**:
  - las tiradas por hora de su configuración, más con la amistad de cada Pokémon;
  - la tabla de botín del sitio donde aparece ese Pokémon (si su aparición en ese bioma y dimensión trae una) o la de su forma;
  - el filtro de objetos de PastureLoot (en COBBLEVERSE: sin carne, lana, Pico afilado ni Cola sabrosa).
  - Lo guarda **directamente en el Recolector** y avisa al dúo (o al dueño si no tiene dúo): «El Recolector del rancho ha guardado 37 objetos de 3 h sin vosotros».

### Topes
- Como mucho **24 h** de juego acumuladas por rancho.
- Solo cuenta el tiempo con el **servidor encendido**: es tiempo de juego, no de reloj. Una noche con el servidor apagado no da nada.
- Huecos de menos de **10 s** no cuentan (cargas y descargas normales de chunks).
- Si el Recolector se **llena**, se para y avisa («está lleno: vacíalo para que siga guardando»). Lo que no cabe se pierde; una tolva debajo lo evita.
- Un rancho recién vinculado empieza a contar desde ese momento: lo de antes no se regala.
- Si el rancho vuelve a funcionar pero el Recolector sigue descargado (por ejemplo, en otro chunk), el tiempo queda pendiente hasta que cargue.
- Solo cuenta el tiempo en que el chunk del rancho **de verdad estaba parado**: si un amigo se quedaba cerca, el rancho seguía funcionando y no hay nada que recuperar.

### Sin PastureLoot o sin Cobblemon
- **Sin PastureLoot** no hay botín de ausencia (los ranchos no sueltan nada que recuperar). El Recolector se vincula igual y recoge del suelo; el HUD dice «Sin PastureLoot: solo recoge del suelo».
- **Sin Cobblemon** no hay ranchos: no vincula nada.

## Generador de rancho
Al volver, el **generador de rancho** de Caritech recupera también la energía del tiempo parado (con el mismo tope de 24 h y de 10 s) hasta llenarse. Se apaga con `ranch.generatorCatchUp`.

## HUD
- **Mirando el Recolector**: «Ranchos: 3/4 · Pokémon: 14», la barra «Lleno al 40 %» (en rojo «Lleno: vacíalo para seguir guardando») y «La última vez guardó N objetos sin vosotros».
- **Mirando un rancho**: «Pokémon en el rancho: 4» y «Recolector en x y z» o «Sin Recolector del rancho».
- Nunca enseña qué objetos hay dentro, solo cuántos huecos se usan.

## Receta
| | | |
|---|---|---|
| Lingote de hierro | Tolva | Lingote de hierro |
| Tablones | Cofre | Tablones |
| Tablones | Fardo de heno | Tablones |

Se rompe antes con hacha.

## Configuración (`config/caricraft.json`, bloque `ranch`)
| Clave | Por defecto | Qué hace |
|---|---|---|
| `enabled` | `true` | Con `false`, el Recolector no vincula, no recoge ni calcula nada (el bloque sigue existiendo y guarda lo que tenía) |
| `linkRadius` | 8 | Bloques (1-32) a los que se vincula solo |
| `wrenchRange` | 16 | Bloques (de `linkRadius` a 64) a los que vincula la llave |
| `maxPastures` | 4 | Ranchos por Recolector (1-16) |
| `maxHours` | 24 | Horas de juego (0-720) que se recuperan como mucho; 0 apaga el botín de ausencia |
| `minAwaySeconds` | 10 | Segundos (2-3600) que tiene que estar parado un rancho para contar |
| `awayMultiplier` | 1,0 | Multiplica el botín de ausencia (0-10; 0 lo apaga) |
| `vacuum` | `true` | Recoger del suelo lo que sueltan sus Pokémon mientras estáis |
| `generatorCatchUp` | `true` | El generador de rancho recupera su energía al volver |

## Cómo funciona (servidor con autoridad)
- Cada 2 s, el servidor reparte los ranchos cargados entre los Recolectores que funcionan (`RanchAssignment`): primero los vinculados a mano, después los más cercanos; en un empate gana siempre el mismo.
- Cada segundo, para cada rancho vinculado apunta el último momento en que su chunk movía entidades (`RanchData`, guardado con el mundo en `data/caricraft_ranch.dat` de cada dimensión). Cuando vuelve a funcionar tras un hueco, ese hueco (con tope) es tiempo parado.
- Las tiradas de un tiempo largo se calculan de golpe: parte entera más una con la probabilidad de la parte decimal, así que la media es exacta (`RanchMath`, con tests).
- El cliente solo ve el HUD y la pantalla de cofre; no decide nada.

### Límites conocidos
- Los ajustes por especie de PastureLoot (`pastureloot-overrides.toml`) no se aplican al botín de ausencia: se usa su ritmo general.
- La zona de recogida es la zona por la que se mueven los Pokémon del rancho (más 1 bloque). Lo que sus Pokémon suelten y acabe fuera (por ejemplo, arrastrado por el agua) se queda en el suelo.

## Código
- `core/ranch/RanchMath` (ritmo, tiradas, topes, energía, lleno) y `core/ranch/RanchAssignment` (reparto). Java puro con tests en `RanchCollectorTest`.
- `server/ranch/RanchCollectors`: reparto, cuentas de ausencia, aspirado (marca lo que sueltan los Pokémon al aparecer, con `ServerEntityEvents.ENTITY_LOAD`, y solo recoge eso), llave, avisos y HUD. `RanchData` (datos guardados por dimensión), `RanchPastures` (lo que hace falta saber de un rancho; lo pone el adaptador de Cobblemon) y `PastureLootBridge` (la configuración y el filtro de PastureLoot por reflexión, sin compilar contra él).
- `block/RanchCollectorBlock` y `block/entity/RanchCollectorBlockEntity` (inventario de 54 con `WorldlyContainer`, solo sacar).
- `integration/cobblemon/CobblemonPastures`: ranchos, Pokémon atados, zona, de qué rancho es un objeto recién soltado (`PokemonEntity.getTethering().getPasturePos()` del Pokémon que está en ese punto exacto) y botín (tablas de Cobblemon y de aparición).
- `block/entity/RanchGeneratorBlockEntity`: energía de vuelta del generador de rancho.
- HUD: `HudInfoPayload.RANCH` y `PASTURE`, `server/hud/BlockProbe` y `client/hud/BlockHud`.
- Texturas propias generadas con `tools/ranch_collector_textures.py`.
- Prueba en partida: rol `RN` de `tools/cobblemon_qa.py` (ver `docs/TESTING.md`).
