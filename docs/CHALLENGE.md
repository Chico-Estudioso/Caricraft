# Desafío Dúo

Noches de desafío con mobs vanilla equipados. Es una app de serie del CariPhone (calavera roja).

![Desafío Dúo](img/desafio.png)

## Reglas
- Cada `intervalNights` noches (por defecto **3**) hay un **desafío obligatorio**.
- El dúo puede **adelantarlo** a la noche actual desde la app. Cuenta como el obligatorio y reinicia la cuenta.
- Durante la noche de desafío:
  - **No se puede dormir** (evento `ALLOW_SLEEPING` de Fabric). Cubre las camas; los sacos de Comforts también, si usan el sueño vanilla (sin probar).
  - Aparecen los mobs de `challenge.mobs` (por defecto zombi, momia, ahogado, esqueleto, esqueleto glacial, araña, araña de cueva, bruja, slime y enderman) **equipados y reforzados**.
  - Cada mob derrotado da `killReward + nivel - 1` Carins (por defecto 2–6).
  - Los viajes de CariCamp y TP Dúo están bloqueados.
- **Al amanecer**:
  - Si el dúo sigue conectado, gana `nightReward` (por defecto 50) y la noche cuenta como superada.
  - **Desaparecen todos los mobs del desafío**, estén donde estén: también los que se quedaron lejos o en zonas sin cargar (se retiran en cuanto esa zona se carga). Se van con una nube de humo: **no cuentan como kill**, no dan Carins ni experiencia y no sueltan nada.
  - Además, cada 10 s se retiran los que sobren (de día, o lejos de cualquier dúo en desafío). Así no ocupan el límite de entidades que comparten con los Pokémon de Cobblemon.
- **Las kills de tus Pokémon cuentan como tuyas:** si un Pokémon sacado (o cualquier mascota con dueño, como un lobo) da el golpe final, la kill, los Carins y la experiencia son para su entrenador.
- Fuera del desafío **no aparecen** esos mobs: el mundo queda como siempre en COBBLEVERSE.

## Cofres del desafío por el mundo
Para que el equipo bueno (armaduras y espadas encantadas) tenga sentido también fuera de la noche de desafío.

| Emboscada | Pokémon guardián |
|---|---|
| ![Emboscada](img/desafio_cofre_emboscada.png) | ![Guardián](img/desafio_cofre_guardian.png) |

![Tarjeta del cofre en la app](img/desafio_cofre_app.png)

- **Cuándo:** cada `chestIntervalMinutes` (20) minutos, con probabilidad `chestChance` (75 %), aparece un cofre cerca de un miembro del dúo conectado. El primero tras entrar, a los 5 minutos. Sale de día o de noche, pero no durante la noche de desafío (ahí ya están los escuadrones). Uno a la vez por dúo.
- **Dónde:** en la superficie, a 60–140 bloques del jugador, en un sitio que **no estorba**:
  - Sin ninguna estructura a menos de 32 bloques (aldeas, templos, estructuras de Cobbleverse…).
  - Sin bloques con datos de jugador cerca (cofres, hornos, carteles, camas…: huele a construcción). Las colmenas naturales no cuentan.
  - A cielo abierto, sobre suelo firme, sin agua ni lava y lejos de otros cofres del desafío.
- **Aviso:** notificación con distancia y dirección, una **columna de luz morada** sobre el cofre y una tarjeta con brújula en la app Desafío (con el tiempo que le queda).
- **Cómo se gana:**
  - **Emboscada:** al acercarte a 10 bloques salen oleadas de mobs alrededor del cofre: 2 oleadas (niveles 1–9), 3 (10–19) o 4 (20 o más), de 3 mobs más uno cada 4 niveles (máx. 8). La última trae un **capitán** élite. A partir del nivel 8 también hay vindicadores, saqueadores y brujas. Llevan el equipo de su nivel, **casco y resistencia al fuego** (de día el sol no los quema). Barra morada con la oleada y los que quedan.
  - **Pokémon guardián** (con Cobblemon, `chestGuardianChance` = 40 %): un Pokémon salvaje fuerte que brilla junto al cofre. Nivel `12 + 2 × nivel de desafío` (máx. 80); especie según el nivel (Machoke, Haunter, Pupitar… → Machamp, Gengar, Lucario… → Tyranitar, Garchomp, Metagross…). Hay que **derrotarlo en combate o capturarlo** (y te lo quedas). Si desaparece sin combate, vuelve a salir.
  - Si el dúo se aleja más de 40 bloques durante 20 s, los atacantes (o el guardián) se retiran y se puede volver a intentar.
- **Premio:**
  - Botín de las tablas `data/caricraft/loot_table/challenge/world_chest_1..3.json` (cambiables con datapack), siempre con una pieza de **equipo encantado**: hierro (encantamiento de nivel 10–20), diamante (20–30) o diamante y netherita (30–39), además de diamantes, esmeraldas, manzanas de oro, tótems, libros (con Reparación en la tabla 3), chatarra o lingote de netherita…
  - Con Cobblemon, 2–3 objetos de Cobblemon más (Super/Ultra Balls, caramelos, piedras evolutivas, vitaminas, Cápsula o Parche habilidad, Huevo Suerte y, rara vez, una Master Ball).
  - En las emboscadas, a veces (10/20/30 % según la tabla) **un Pokémon** para quien lo conquista.
  - `chestReward + 5 × nivel` Carins (por defecto 30 + 5 por nivel), `xpPerChest` (40) de experiencia de desafío y una crónica.

  ![Botín de un cofre de nivel 6](img/desafio_cofre_botin.png)
- **Si nadie lo gana** en `chestLifetimeMinutes` (30) minutos, se desvanece. Cerrado no se abre ni se rompe; al parar el servidor no queda ninguno.
- Admin: `/caricraft desafio cofre [emboscada|guardian]` saca uno ya cerca del jugador (nivel 2).

## Escuadrones con botín
Además de los mobs normales del desafío, de vez en cuando aparece cerca del dúo un **escuadrón protegiendo un cofre de botín** (`challenge.squads`).
- **Cuántos:** 1 por noche, y uno más cada 8 niveles, hasta `maxSquadsPerNight` (3). Se reparten a lo largo de la noche.
- **Dónde:** en la superficie, a 24–40 bloques de un miembro del dúo que esté en el mundo normal.
  - Se avisa con una notificación que dice la distancia y la dirección: «¡Un escuadrón de 3 guarda un botín a 25 m al Sur!».
  - Sobre el cofre sale una columna de llamas de alma visible de lejos.
  - La app Desafío Dúo lo muestra en «Botines de esta noche», con brújula, distancia y guardias que quedan.
- **El escuadrón:**
  - Tiene 3 mobs, y uno más cada 5 niveles (máx. 7): zombis, momias, esqueletos, esqueletos glaciales y arañas, si están en `challenge.mobs`.
  - Llevan un nivel más de equipo y no se alejan del cofre.
  - El **capitán** brilla, lleva el nombre «Capitán: …» y +3 niveles.
- **Cofre bloqueado:** no se abre ni se rompe mientras quede algún guardia. Al intentarlo se avisa de cuántos quedan.
- **Al derrotarlo:**
  - El cofre se abre y da `squadReward + 5 × nivel` Carins (por defecto 40 + 5 por nivel).
  - Además, una entrada en las Crónicas y la estadística «Escuadrones derrotados».
- **Botín:** tablas de botín propias por nivel (`data/caricraft/loot_table/challenge/squad_cache_1..3.json`). Se pueden cambiar con un datapack.
  - Nivel 1–9: hierro, oro, esmeraldas, comida, flechas, frascos de experiencia, libros encantados y, a veces, un diamante.
  - Nivel 10–19: además diamantes, perlas, manzanas de oro, chatarra de netherita y espadas de diamante encantadas.
  - Nivel 20 o más: más diamantes y esmeraldas, bloques de oro, armadura y pico de diamante encantados, tótems y, rara vez, una manzana de oro encantada.
- **Al amanecer** (o con `/caricraft desafio terminar`) los cofres que no se han ganado desaparecen con sus guardias. Los ya abiertos se quedan.
- Los escuadrones viven en memoria: al parar el servidor se quitan los cofres que seguían bloqueados.

## Valorar la noche: la dificultad se adapta
Al amanecer de cada noche de desafío (superada o no), el chat pregunta **«¿Qué tal la noche de desafío?»** con cinco botones. La app Desafío muestra los mismos botones hasta que alguien conteste. Vale una valoración por noche: la del primero del dúo que conteste, y llega un aviso a los dos.

| Valoración | Ajuste |
|---|---|
| Muy fácil | +2 |
| Fácil | +1 |
| Normal | 0 |
| Difícil | −1 |
| Muy difícil | −2 |

El ajuste se acumula noche a noche, entre −8 y +4:
- **Se suma al nivel con el que salen los mobs**, nunca por debajo de 1. Cambia la vida, el daño, el equipo, los efectos, las élites, las hordas, los escuadrones, los cofres con emboscada, los asedios de la aldea y el equipo de los jefes.
- **En negativo, además, aparecen menos mobs**: un 8 % menos por punto, hasta la mitad.
- En positivo no aparecen más: solo son más fuertes.
- El nivel del dúo (el de la experiencia) no cambia: lo que cambia es con qué fuerza salen los mobs.
- La app Desafío dice el ajuste actual y la última valoración.
- Se valora también con `/caricraft desafio valorar <muy_facil|facil|normal|dificil|muy_dificil>`.
- Al actualizar, la última noche jugada se puede valorar enseguida.
- `nightRatings: false` lo apaga.

## Barra de la noche
Barra de jefe del dúo (`challenge.bossBar`, activada). La ven los miembros conectados en el mundo normal.
- **Amarilla, en los 75 s antes de anochecer** si esa noche toca desafío: «El Desafío Dúo empieza en 1:00: ¡prepárate!».
- **Roja durante la noche:** «Desafío Dúo · Nivel 2 · Oleada 2/3 · 5 bajas · Amanece en 4:10».
  - Se vacía a medida que se acerca el amanecer.
  - El nivel incluye el extra de la oleada.
  - Sustituye al indicador que antes había arriba en pantalla.

## Niveles: cada vez más fuertes

![Nivel 1 frente a nivel 20](img/desafio_niveles.png)

- **El nivel sube con la experiencia**, hasta `maxLevel` (por defecto **30**, configurable hasta 100). Suman experiencia:
  - Cada mob derrotado: `xpPerKill` (3) + nivel del mob / 5; el triple si es élite. **Cuantas más kills en una noche, antes se sube.**
  - Cada escuadrón: `xpPerSquad` (25). Cada cofre del desafío: `xpPerChest` (40), y sus atacantes cuentan como kills.
  - Cada noche superada: `xpPerNight` (60).
  - Para pasar del nivel 1 al 2 hacen falta `xpPerLevel` (150) y cada nivel pide un `xpGrowth` (10 %) más: 150, 165, 180… Una noche con unas 30 kills da para subir un nivel al principio; más adelante hacen falta más.
  - La app Desafío muestra la barra de experiencia hasta el siguiente nivel, y al subir llega un aviso.
  - Los dúos que ya jugaban conservan su nivel (se les da la experiencia de ese nivel).
- **Oleadas:** dentro de cada noche, la segunda oleada (desde medianoche) suma +1 nivel y la tercera (de madrugada) +2 (`waves`).
- **Élites:** probabilidad del 4 % + 1 % por nivel (máx. 25 %). Tienen +3 niveles de equipo, brillan, llevan el nombre "Élite: …" y dan el triple de Carins (`elites`).
- **Hordas:** con probabilidad del 3 % por nivel (máx. 50 %), un mob aparece acompañado de otro igual (`hordes`).
- **Por cada nivel:** +4 % de vida, +4 % de daño, algo de resistencia al empuje (máx. 30 % en la Superficie y 50 % en el Infierno y el Fin) y más alcance de detección. Los zombis también llaman algún refuerzo más (máx. 15 % en la Superficie).
- **El daño extra es sobre el daño propio del mob**, no sobre el arma ni la Fuerza. Antes se multiplicaba todo junto y un zombi con hacha de hierro llegaba a quitar más de 30 de un golpe; ahora un zombi de la Superficie al tope pega 4,8 a mano y unos 11 con espada de hierro y Filo I (en Normal).
- **Solo espadas:** los mobs ya no llevan hachas, que eran las que mataban de un golpe.
- **Velocidad:** los mobs del desafío **no se hacen más rápidos** con el nivel ni con efectos. Antes ganaban hasta +25 % y Velocidad II, y desequilibraba mucho las noches.
- **En la Superficie, mobs de verdad suaves** (`overworldIronCap`):
  - Cada pieza de armadura sale como mucho el **60 %** de las veces (unas 2–3 piezas): cota de malla hasta el nivel 2 y hierro desde el 3, con **Protección I** desde el 6. Nada de diamante ni netherita.
  - **Espada de piedra** hasta el nivel 4 y **de hierro** desde el 5, con **Filo I** desde el 8; arco con **Poder I** desde el 4. Sin Aspecto ígneo, Retroceso ni Fuego.
  - **Sin Fuerza, Resistencia ni Regeneración** (solo Resistencia al fuego desde el 12).
  - Con una espada de diamante con Filo V, un zombi del nivel máximo de la Superficie (32 de vida) cae en unos **4–7 golpes, 5 de media** (antes 15–17).
- La tabla de abajo es la del Infierno y el Fin:

| Nivel | Armadura | Armas | Efectos |
|---|---|---|---|
| 1–2 | Cota de malla | Espada de piedra; arco sin encantar | — |
| 3–5 | Hierro, Protección I (5+) | Espada de hierro, Filo I (5+); Poder I (4+) | — |
| 6–9 | Hierro y diamante, Protección I–II | Espada de hierro, Filo I–II; Poder I–II, Retroceso (8+) | — |
| 10–14 | Diamante, Protección II–III | Espada de diamante, Filo II–III, Aspecto ígneo I; Poder III, Fuego (12+) | Fuerza I (12+), Resistencia al fuego (12+) |
| 15–19 | Diamante y netherita, Protección III, Espinas I (16+) | Espada de diamante, Filo III | Resistencia I (16+) |
| 20+ | Netherita completa, Protección III, Espinas I | Espada de netherita, Filo III, Aspecto ígneo I | Regeneración I (22+) |

Los efectos son siempre de nivel I. Las arañas no llevan equipo y reciben los efectos 2 niveles antes. El equipo solo cae al morir un 4 % de las veces.

**Recompensa por mob:** `killReward + nivel / 2` (2 Carins a nivel 1, 12 a nivel 20), el triple si es élite.

**Servidores que ya tenían `config/caricraft.json`:** se migran solos a la versión 2. Si seguían con los valores antiguos (máx. 5 y un nivel cada 2 noches) pasan a 30 y 1; si el administrador los había cambiado, se respetan.

## Categorías: Superficie, Infierno y Fin

![Superficie con días de gracia, Infierno y Fin en la app Desafío](img/desafio_categorias.png)

El desafío tiene tres categorías. **Sube para siempre** la primera vez que alguien del dúo entra en el **Nether** (Infierno) o en el **End** (Fin), y nunca baja. Al subir sale un título en pantalla, un recuadro en el chat, un sonido (el del Wither o el del dragón) y un aviso del CariPhone, y queda en las crónicas. La app Desafío muestra la categoría, qué cambia y cuánto se refuerzan ahora los mobs.

| | Superficie | Infierno | Fin |
|---|---|---|---|
| Vida de los mobs | +4 % por nivel (en línea recta) | **1,2 × 1,03^nivel** (tope ×4) | **1,4 × 1,035^nivel** (tope ×5) |
| Daño propio | +4 % por nivel | (1 + 5 % por nivel) × 1,1 | (1 + 5 % por nivel) × 1,2 |
| Techo de fuerza | nivel 15 (el nivel sigue subiendo, pero los mobs no) | sin techo | sin techo |
| Equipo y efectos | los de su nivel, como mucho hierro | 2 niveles por delante | 4 niveles por delante |
| Extra | — | Resistencia al fuego; Absorción cada 12 niveles | Resistencia al fuego; Absorción cada 8 niveles |
| Lo que su armadura, Protección y Resistencia quitan, como mucho, a tu golpe | 40 % | 40 % | 50 % |
| Élites / hordas | normal | +5 % / +10 % | +8 % / +15 % |
| Carins | ×1 | ×1,5 | ×2 |
| Vida de los jefes | ×1 | ×1,6 | ×2 (máx. 1.024) |

Ejemplos con un zombi (20 de vida); entre paréntesis, lo que tenía con la configuración v6:

| Nivel | Superficie | Infierno | Fin |
|---|---|---|---|
| 5 | 24 | 28 (32) | 33 (41) |
| 10 | 28 | 32 (40) | 39 (52) |
| 15 | 32, techo | 37 (50) | 47 (67) |
| 20 | 32, techo | 43 (63) | 56 (85) |
| 30 | 32, techo | 58 (97) | 79 (138) |

Espadazos para tumbar a ese zombi (con su Absorción), sin críticos; entre paréntesis, los de la configuración v6:

| Nivel | Infierno, espada de diamante con Filo III | Fin, espada de netherita con Filo V |
|---|---|---|
| 5 | 6 (7) | 7 (9) |
| 10 | 6 (30) | 8 (32) |
| 15 | 8 (51) | 10 (50) |
| 20 | 9 (66) | 12 (71) |
| 30 | 13 (104) | 17 (115) |

**Tope a la armadura (configuración v7).** En el Infierno, un mob con diamante, Protección III y Resistencia I quitaba el **85 %** de cada espadazo: un zombi de nivel 10 pedía 30 golpes y las noches eran casi imposibles. Ahora la armadura, la Protección y la Resistencia de los mobs del desafío **juntas** no pueden quitar más del **40 %** del golpe de un jugador en la Superficie y el Infierno, ni más del **50 %** en el Fin (`overworldMaxReduction` y `maxReduction` de cada categoría; 1 = sin tope, como en Minecraft). Cuenta para espadas, flechas y Espinas del jugador, no para los Pokémon (tienen sus propias reglas, más abajo). Además, la vida del Infierno y del Fin crece más despacio y con un tope más bajo. Los servidores que seguían con los valores por defecto de la v6 se actualizan solos; lo que el administrador hubiera cambiado se respeta.

**Reajuste de las noches (configuración v6).** Los mobs aguantaban demasiado (15 espadazos con Filo V en la Superficie) y los de hacha mataban de un golpe: la vida, la armadura y la Resistencia se sumaban, y el daño extra multiplicaba también el arma. Ahora todo es mucho más suave y los Pokémon ayudan sin hacer el trabajo del jugador (ver más abajo). Los servidores que seguían con los valores por defecto antiguos se actualizan solos; lo que el administrador hubiera cambiado se respeta.

**Días de gracia.** Los dúos nuevos tienen **10 días** (`graceDays`) para equiparse en la superficie. Esos días los mobs no pasan de **nivel 2** (días 1–4), **3** (días 5–7) y **4** (días 8–10), aunque el nivel del dúo suba, y no hay hordas. Entrar en el Nether termina la gracia. Los dúos que ya habían jugado alguna noche no la tienen, para no rebajarles el desafío de golpe. La app muestra los días que quedan.

Si dos dúos en desafío están cerca, los mobs salen con la categoría más alta. Al vincular un dúo se queda la categoría más alta de los dos, y al separarlo cada uno conserva la suya.

Configuración en `challenge`: `tiers` (activar), `graceDays`, `overworldCap`, `overworldHealthPerLevel` y `overworldDamagePerLevel` (0,04 y 0,04: vida y daño extra por nivel en la Superficie), `overworldMaxReduction` (0,4) y los bloques `nether` y `end` (`healthBase`, `healthGrowth`, `damage`, `gearBonus`, `effectBonus`, `absorptionEvery`, `eliteBonus`, `hordeBonus`, `rewardMultiplier`, `bossHealth`, `maxHealthFactor`, `maxReduction`). Comandos: `/caricraft desafio categoria superficie|infierno|fin` y `/caricraft desafio gracia <días pasados>` (nivel 2).

## Jefes del desafío
![El Rey Zombi con su barra de jefe](img/desafio_jefe.png)

- **Cada 5 niveles** (`bossEvery`) hay un jefe: al llegar al nivel 5, en la siguiente noche de desafío aparece cerca del dúo (a unos 20–30 bloques, unos 100 s después de anochecer). Avisa con distancia y dirección, sonido y barra de jefe morada para quien esté a menos de 64 bloques.
- Son **versiones gigantes y reforzadas de los mobs del desafío**, así que funcionan con MobsBeGone en COBBLEVERSE igual que el resto (los vindicadores, devastadores o esqueletos wither los bloquea el modpack):

| Nivel | Jefe | Vida | Tamaño |
|---|---|---|---|
| 5 | El Rey Zombi | 144 | ×1,8 |
| 10 | La Reina Araña | 210 | ×2,2 |
| 15 | El Capitán Esqueleto | 272 | ×1,6 |
| 20 | La Gran Bruja | 360 | ×1,6 |
| 25 | El Coloso del Fin | 480 | ×1,5 |
| 30 | El Ahogado Abisal (con tridente) | 616 | ×1,8 |

  La vida y el daño crecen con el nivel (+4 % por nivel sobre su base) y, a partir del nivel 35, empieza otra vuelta un 50 % más fuerte. Su daño extra es de +3 a +6 según el jefe (antes de +4 a +10). Llevan el equipo del desafío de su nivel + 5 (en la Superficie, el suave), brillan y no se dejan empujar fácilmente.
- **Al derrotarlo** (el golpe final de alguien del dúo o de su Pokémon):
  - Cada miembro conectado recibe un **Trofeo del desafío** con el nombre del jefe, el nivel, el dúo y la fecha. Es decorativo y queda también en la **Vitrina** (`docs/ROUTINE.md`).
  - `bossReward` (150) + 20 Carins por nivel, `xpPerBoss` (150) de experiencia y botín en el suelo: diamantes, esmeraldas, manzanas de oro, frascos de experiencia y, desde el nivel 15, restos de netherita (desde el 25, una manzana de oro encantada).
  - Queda en las Crónicas.
  ![Jefe derrotado: aviso y trofeo en la barra](img/desafio_jefe_trofeo.png)
- Si sale el sol antes de derrotarlo, se retira con el resto del desafío y **vuelve en la siguiente noche de desafío**. Cada jefe solo se puede derrotar una vez.
- La app Desafío muestra el jefe pendiente o el próximo, la vida del que está en combate y cuántos trofeos lleváis.
- `/caricraft desafio jefe` (nivel 2, con la noche de desafío en marcha) lo saca ya para probar.

## Tus Pokémon también luchan (CobbleCari)
Con Cobblemon instalado, los Pokémon que tengas **sacados** te ayudan en las noches de desafío. Se ajusta en `challenge.pokemon` (y se apaga con `enabled: false`).

- **Quién lucha:** hasta **2 Pokémon por jugador** (`maxPerPlayer`), los más cercanos. No luchan si están en un combate Pokémon o debilitados.
- **A quién atacan:** al mob del desafío más cercano a menos de **12 bloques** de su entrenador (`range`).
- **Con sus movimientos de verdad:** cada golpe es uno de los movimientos que sabe el Pokémon.
  - Elige el mejor contra ese mob (potencia × mismo tipo × eficacia) o uno parecido, al azar, para no repetir siempre.
  - Se ve como en un combate de Cobblemon: la **animación** del Pokémon, las **partículas** del movimiento y su **sonido**. Salen del efecto de acción del propio movimiento (`data/cobblemon/action_effects/moves`); los que no tienen uno propio usan el genérico de su tipo.
  - El golpe llega cuando lo marca el movimiento.
  - Los movimientos **físicos** hacen que el Pokémon se acerque al mob; los **especiales** atacan desde donde está.
  - Sin movimientos de daño, ataca con su tipo como antes.
- **Ayudan, pero el protagonista eres tú.** Desde el reajuste de la v6 pegan mucho menos (`damageMultiplier`, 0,4; antes 1) y **un golpe nunca quita más del 20 % de la vida máxima del mob** (`maxHitShare`), así que hacen falta al menos 5 golpes de Pokémon por mob, por fuerte que sea. A los jefes, como mucho un 4 % por golpe (`bossHitShare`).
- **Daño por golpe:** `(2 + nivel × 0,15) × (Ataque o At. Esp., según el movimiento / 100)^0,6 × (potencia / 70)^0,5 × mismo tipo (×1,2) × escala × eficacia del tipo del movimiento × 0,4`, con el tope de arriba.
  - La **escala** acompaña al refuerzo de los mobs: `1 + 0,5 × (vida del mob − 1)` (`scaleShare`). Así un Pokémon fuerte sigue sirviendo en el desafío alto y uno flojo no arrasa al principio.
  - Ejemplos: un Garchomp de nivel 50 hace unos **6–7** por golpe a un zombi de nivel 10 de la Superficie (28 de vida), con el tope en 5,6; un inicial de nivel 15, más o menos **1** a un zombi de nivel 3. Antes eran 24 y 2–3.
  - Ignoran **una cuarta parte de la armadura** del mob y de lo que quitan sus encantamientos de protección y la Resistencia (`armorPierce`, 0,25; antes la mitad). A los **jefes** les hacen la mitad (`bossFactor`).
- **Cadencia:** un golpe cada `2 − Velocidad / 200` segundos, como mucho cada 0,8 s.
- **Ventaja de tipo** (×1,5, o ×0,5 si no les hace casi nada; si pasan las dos cosas, ×1):

| Mob | Tipos fuertes | Tipos flojos |
|---|---|---|
| Zombi, esqueleto, esqueleto glacial | Fuego, Lucha | Veneno |
| Momia | Fuego, Lucha, Agua | Veneno |
| Ahogado | Fuego, Lucha, Eléctrico, Planta | Veneno |
| Araña, araña de cueva | Fuego, Volador | — |
| Bruja | Psíquico, Siniestro | — |
| Slime | Hielo, Fuego | — |
| Enderman | Fantasma, Siniestro | — |

- **Los mobs también les pegan:** los mobs a los que ataca un Pokémon van a por él. Cobblemon pasa a PS el daño que recibe el Pokémon; con los mobs del desafío, Caricraft lo cambia por `daño del mob × 100 / (100 + mejor defensa)` PS (`takenMultiplier`, 1), así que la defensa del Pokémon cuenta. A 0 PS se **debilita** y vuelve a su Poké Ball; se cura como siempre (Centro Pokémon, pociones…).
- **Premios:** las kills cuentan como tuyas (Carins, experiencia de desafío y misiones). El Pokémon gana **4 + nivel del mob** de experiencia por cada mob que derrota (`xpPerKill`) y, si la noche se supera, **+1 de amistad** cada uno de los que lucharon.
- Admin: `/caricraft desafio pokemon` saca al primer Pokémon sano del equipo (para probarlo).

## Incrementos de poder
En la app Desafío, la tabla **Poder de los mobs** (incrementos de poder) enseña cómo salen ahora los mobs (al empezar la noche) y qué añade el **siguiente nivel**, con lo que cambia en rojo:
- vida y daño de los mobs (multiplicadores);
- nivel del equipo (armadura, armas y encantamientos) y de los efectos de poción;
- Absorción (en el Infierno y el Fin);
- probabilidad de élite y de horda;
- escuadrones por noche × mobs por escuadrón;
- **escala del daño de tus Pokémon** (CobbleCari): acompaña el 70 % de la vida extra de los mobs.

Cada oleada de la noche suma un nivel a esos valores; con los días de gracia se aplica su tope. Se pliega y despliega tocando el título.

## Pases para saltar noches
- Se gana **1 pase cada 3 noches de desafío superadas** (`skipEveryNights`), y se guardan **como mucho 2** (`maxSkipPasses`).
- Usarlo cuesta además **50 + 10 × nivel** Carins (`skipBaseCost`, `skipCostPerLevel`).
- **Salta la próxima noche obligatoria:**
  - esa noche no hay desafío ni premio;
  - el siguiente obligatorio llega `intervalNights` noches después;
  - avisa al compañero del dúo.
- **No se puede saltar:**
  - con el desafío en marcha;
  - una noche que el dúo ha adelantado;
  - un **asedio a la aldea**: si la próxima noche de desafío es un asedio, la app lo dice y el botón no funciona.
- Admin: `/caricraft desafio pases <n>` (nivel 2) pone los pases del dúo.

| Incrementos de poder | Pases |
|---|---|
| ![Poder](img/desafio_poder.png) | ![Pases](img/desafio_pases.png) |

## Misiones de caza
`first_challenge`, `night_hunter`, `duo_survivors`, `duo_trophies`, `elite_hunters`, `daily_hunt`, `weekly_hunt`, `milestone_hunter` y `milestone_nights` (ver `default_missions.json`). Usan:
- `KILL_ENTITY` con el objetivo `challenge` (solo cuentan los mobs del desafío).
- `CHALLENGE_NIGHT` (sobrevivir hasta el amanecer).

Si `challenge.enabled` es `false`, la app y estas misiones desaparecen.

## Preparar un servidor COBBLEVERSE
COBBLEVERSE bloquea estos mobs con **MobsBeGone**, que los borra al entrar al mundo (`config/mobsbegone-blacklist.json`). Hay que sacarlos de esa lista **una vez**:

1. En el servidor, como operador (nivel 3) o desde la consola: `/caricraft desafio preparar`. Quita de la lista los mobs de `challenge.mobs` y guarda una copia en `mobsbegone-blacklist.json.caricraft.bak`.
2. Reiniciar el servidor.
3. Comprobar con `/caricraft desafio estado`. Si algo sigue bloqueado, el log y la app lo avisan.

Para hacerlo a mano, basta con borrar esas entradas del JSON.

## Cómo funciona por dentro
- `ChallengeService` (núcleo, con tests) lleva la cuenta de noches.
  - El índice de día cambia **al amanecer** (tick 23000), así que cada noche pertenece al día de la tarde anterior.
  - El estado solo avanza mientras algún miembro está conectado.
- El mixin `ServerLevelChallengeMixin` se engancha en `ServerLevel.addFreshEntity`, el mismo punto que usa MobsBeGone.
  - Si no hay un dúo en desafío a menos de `radius` bloques, impide la aparición. Esto cubre aparición natural, spawners, conversiones y comandos.
  - Si lo hay, etiqueta el mob (`caricraft_challenge`) y lo equipa.
- Al cargar chunks se retiran los mobs etiquetados que quedaron de noches pasadas, y cada 10 s se barren los que sobran en todas las dimensiones (`ChallengeManager.sweep`). Los atacantes de los cofres (`caricraft_ambush`) se retiran igual si su cofre ya no existe.
- `ChallengeChests` lleva los cofres del desafío (en memoria). El Pokémon guardián usa la API de Cobblemon (`PokemonProperties.createEntity`, `PokemonEntity.isBattling`, equipo y PC del jugador) a través de `PokemonBackend`.
- `ChallengeService.scaling` (núcleo, con tests en `ChallengeTierTest`) calcula el refuerzo de cada categoría; `ChallengeGear` lo aplica. `ChallengeTiers` sube la categoría con el evento `ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD` de Fabric API (y al entrar en el servidor).
- Comandos de administración: `/caricraft desafio iniciar|terminar|nivel <n>|cofre [emboscada|guardian]|categoria <categoría>|gracia <días>|pases <n>` (nivel 2).
