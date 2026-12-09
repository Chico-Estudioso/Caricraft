# CobbleCari: CobbleCentro y pestaña del Mercado

CobbleCari es la parte de Pokémon de Caricraft (antes se llamaba «parte Cobbleverse»; los ids internos, como `cobbleverse.enabled`, no cambian). COBBLEVERSE sigue siendo el nombre del modpack.

La parte CobbleCari aparece con `cobbleverse.enabled` (desactivado por defecto) y Cobblemon instalado. La tienda y la venta de Pokémon usan **CobbleDollars**, la moneda del modpack, no Carins. Se puede usar de dos formas:
- **CobbleCentro:** app del CariPhone que abre una pantalla grande con los **modelos 3D de los Pokémon**, como en el PC de Cobblemon. Tiene pestañas Inicio, Caza del día, Pokédex dúo, Expediciones, Ranchos, Taller, Tienda, Paneles, Liga, Cajas, Suerte, Prodigioso, Mejoras y Vender.
- **Pestaña CobbleCari del Mercado:** lo mismo en formato teléfono, con un botón para abrir el CobbleCentro.

## CobbleCentro
![CobbleCentro: inicio](img/cobblecentro_inicio.png)

- **Inicio:** avisos de variocolor cercanos, Centro Pokémon de bolsillo, regalo misterioso, tu equipo con sus modelos (y tu level cap de RCT) y accesos a lo de hoy (intercambios y ventas que quedan, cuándo cambia la tienda).
- **Caza del día**, **Pokédex dúo** y **Expediciones:** ver «Para el dúo», más abajo.
- **Ranchos:** tus pastos vinculados, con sus Pokémon y, con Cobbreeding, sus huevos (ver «Ranchos», más abajo).
- **Tienda:** las ofertas del día con el Pokémon en 3D (si es variocolor, con sus colores) o el objeto en grande. Las ofertas de «Pokémon misterioso» van rotando entre las especies posibles.
- **Prodigioso:** intercambio prodigioso diario (ver abajo).
- **Vender:** el equipo o las cajas del **PC** en tarjetas con su modelo, nivel, IV, EV y precio. Se marcan los que quieras y se venden todos juntos (ver «Vender Pokémon por CobbleDollars»).

  ![CobbleCentro: vender](img/cobblecentro_vender.png)
- Los modelos giran al pasar el ratón por encima. Sin Cobblemon en el cliente se ve una Poké Ball en su lugar.
- Capturas tomadas con `tools/cobblemon_qa.py`: cliente de producción con Cobblemon 1.8.4 y CobbleDollars reales.
- La pantalla solo muestra lo que manda el servidor y le pide las acciones, igual que el teléfono. Con la tecla del teléfono se cierra; con ◀, Esc o el botón «atrás» del ratón se vuelve al CariPhone.

## Intercambio prodigioso
![Intercambio prodigioso](img/cobblecentro_prodigioso.png)

- **Uno al día por jugador** (`wonderTradesPerDay`). Eliges un Pokémon de tu equipo y se va para siempre.
- A cambio recibes uno de estos dos sitios:
  - **De otro jugador** (nunca uno tuyo), **solo si `wonderFromPlayers` está activo** (de serie **no**), con un **25 %** de probabilidad (`wonderPlayerChance`) si alguien dejó alguno en la bolsa de intercambios. Llega tal cual lo envió su dueño: especie, nivel, IV, movimientos, mote y variocolor.
  - **De «un entrenador lejano»**, siempre con `wonderFromPlayers` desactivado, y si no el resto de las veces o cuando la bolsa no tiene ninguno de otro jugador. Sale de la **pool grande**: todas las especies implementadas en Cobblemon (sin legendarios, singulares, ultraentes ni paradoja), con un nivel parecido al del Pokémon que envías (±3), 2 IV perfectos y un 2 % de ser variocolor (`wonderShinyChance`).
- La pool grande reparte por **tipos**: primero se elige uno de los 18 tipos al azar y luego una especie de ese tipo, así que salen de todos los tipos por igual. Las formas básicas salen más que las evoluciones (6:3:1). A nivel bajo no salen evoluciones: hasta el nivel 15 solo formas básicas y hasta el 31 como mucho la primera evolución.
- En un servidor de dos, en cuanto tu pareja intercambiaba una vez te tocaba muchas veces su descarte. Por eso, de serie, **nunca sale el Pokémon de otro jugador** (`wonderFromPlayers: false`). Si lo activas, sale una de cada cuatro veces.
- `/caricraft cobbleverse prueba` dice cuántas especies y tipos tiene la pool y pone dos ejemplos.
- Con `wonderFromPlayers` activo, tu Pokémon entra en la bolsa para otro jugador (si no, se va con el entrenador lejano). Cuando alguien lo recibe, te llega un aviso: «Tu Pikachu (Nv. 24) del intercambio prodigioso le ha llegado a Dev2».
- La bolsa guarda como mucho `wonderPoolSize` (100) Pokémon; si se llena, sale el más antiguo. Se guarda en `data/caricraft_wonder.dat` del mundo.
- Animación: la Poké Ball se agita mientras se busca entrenador, destello y aparece el Pokémon recibido girando, con estrellas si es variocolor.
- No se puede intercambiar un legendario (salvo con `sellLegendaries`), el último Pokémon del equipo ni nada en mitad de un combate. El servidor lo vuelve a comprobar todo.
- Si algo falla al entregar, el intercambio se deshace y cada Pokémon vuelve a su sitio.

![Pestaña CobbleCari](img/cobbleverse.png)

*Captura con datos de ejemplo en el entorno de desarrollo (sin Cobblemon, por eso los iconos y los nombres de movimientos salen genéricos; en el juego salen las Poké Balls y los nombres traducidos).*

## Paneles destacados (gacha)
Pestaña **Paneles** del CobbleCentro. Cada **3 días** cambia el panel y su **Pokémon destacado**:

| Destacado | Movimiento que no puede aprender | Naturaleza y EV |
|---|---|---|
| Garchomp | Velocidad Extrema | Alegre · Ataque y Velocidad |
| Gengar | Espora | Miedosa · At. esp. y Velocidad |
| Scizor | Danza Dragón | Firme · PS y Ataque |
| Gyarados | Rompecoraza | Alegre · Ataque y Velocidad |
| Lucario | Danza Aleteo | Miedosa · At. esp. y Velocidad |
| Umbreon | Ovocuración | Osada · PS y Defensa |
| Metagross | Cambio de Marcha | Alegre · Ataque y Velocidad |
| Togekiss | Geocontrol | Miedosa · At. esp. y Velocidad |

- **El destacado:**
  - 6 IV perfectos y 252/252/4 EV con naturaleza a juego;
  - habilidad oculta y ese movimiento en su primer hueco;
  - un **10 %** de que salga variocolor;
  - llega al nivel del tope de RCT del jugador (como mucho 50);
  - con un **mote dorado** («★ Garchomp») y un **aura de chispas doradas** propia cuando está fuera de la Poké Ball. No se cambia la textura del Pokémon.
- **Tiradas:**
  - **₽20.000** una, o **₽180.000** diez;
  - como mucho **20 al día** por jugador.
- **Probabilidades:**
  - destacado, **0,8 %**;
  - desde la tirada **60** sin él sube un 6 % por tirada, y en la **80** sale seguro;
  - la cuenta es de cada panel y cada jugador, y se guarda aunque el panel cambie y vuelva;
  - si no sale el destacado: épico 8 % (caramelos, cápsula habilidad o un Pokémon con 3 IV y 10 % de variocolor), raro 22 % (Ultra Balls, caramelo raro, revivir, un Pokémon con 2 IV) y común el resto (Poké Balls, pociones, bayas, caramelos pequeños).
- Si algo no se puede entregar, se devuelve su parte del precio.
- Admin: `/caricraft panel pity <n>` pone la cuenta del panel actual (79 = la siguiente tirada es el destacado).

| Panel | Destacado con su aura |
|---|---|
| ![Panel](img/cobblecari_panel.png) | ![Aura](img/cobblecari_aura.png) |

## Mini Liga semanal
Pestaña **Liga** del CobbleCentro. Es una liga contra entrenadores del mod, con combates de Radical Cobblemon Trainers
(rctapi, ya incluido en COBBLEVERSE).

### Cómo funciona

**Seis categorías.** Cada una tiene un nivel máximo:

| Categoría | Nivel máximo |
| --- | --- |
| Bronce | 20 |
| Plata | 35 |
| Oro | 50 |
| Platino | 65 |
| Maestro | 80 |
| Campeones | 100 |

Todos empiezan en Bronce.

**Acceso.**
- Hace falta que tu **level cap de COBBLEVERSE** llegue al nivel máximo de la categoría.
- Si asciendes sin tenerlo, no puedes combatir hasta que lo subas avanzando en COBBLEVERSE.
- La liga **no** sube el level cap ni cuenta para la progresión de RCT. Usa su propia instancia de rctapi, separada de
  los entrenadores de COBBLEVERSE.
- La liga de **Campeones** se abre al vencer a los campeones de las 4 regiones de COBBLEVERSE: Kanto, Johto, Hoenn y
  Sinnoh, o completar sus series de RCT.

**Tu equipo.**
- Combates con **copias** de tu equipo **bajadas al nivel máximo** de la categoría y curadas. Tus Pokémon reales no
  ganan experiencia, no suben de nivel y no se debilitan.
- Al acabar el combate, las copias que sigan fuera **se recogen solas**: la que gana el combate no se queda en el campo
  duplicando a tu Pokémon.
- Solo valen las etapas evolutivas que **existen a ese nivel**:
  - Charmeleon (evoluciona al 16) vale en Bronce.
  - Charizard (evoluciona al 36) no vale ni en Bronce ni en Plata.
  - Las evoluciones sin nivel (piedra, amistad, intercambio) no suben el mínimo.
- Hacen falta **3 Pokémon válidos** como mínimo. La pestaña dice cuáles valen y a qué nivel combatiría cada uno.

**Entrenadores.**
- Cada semana salen **5 entrenadores** de tu categoría, los mismos para todos.
- Sus Pokémon van **siempre al nivel máximo de la categoría**: 20 en Bronce, 35 en Plata… hasta 100 en Campeones.
- Son 8 personajes que reaparecen **mejorados** en cada categoría: más Pokémon, etapas más evolucionadas, más IV y EV,
  objetos y un «as» en Campeones.
- La IA de RCT va **casi al máximo** en Bronce y Plata y **al máximo** en el resto.
- Hasta **10 combates al día**.
- Se combate donde estés: el rival no se ve, y sus Pokémon salen delante de ti, en el primer hueco libre a 4, 3 o 2
  bloques (para que no salgan dentro de una pared).
- El rival es un marcador invisible que **nunca se guarda con el mundo**: si el servidor se cierra a mitad de combate,
  no queda nada. Si un combate termina sin que llegue su aviso de fin (un error de rctapi, por ejemplo), el mod lo
  recoge solo a los pocos segundos y puedes volver a intentarlo: ese combate no cuenta.

**Puntos.**
- La primera victoria de la semana contra cada entrenador da **3 puntos + 1 por cada Pokémon que acabe en pie**, más
  el premio de victoria.
- Las revanchas no puntúan.

**Bolsa de cada combate.** Además del premio de la primera victoria, **cada combate paga**, ganes o pierdas (no paga si
el combate se corta a la fuerza). Al ganar, una quinta parte de los Carins y una cuarta de los ₽ de la victoria de tu
categoría; al perder, la décima parte de cada cosa:

| Categoría | Bolsa al ganar | Bolsa al perder |
| --- | --- | --- |
| Bronce | 5 C + ₽500 | 2 C + ₽200 |
| Plata | 8 C + ₽1.000 | 4 C + ₽400 |
| Oro | 12 C + ₽1.625 | 6 C + ₽650 |
| Platino | 17 C + ₽2.250 | 8 C + ₽900 |
| Maestro | 24 C + ₽3.000 | 12 C + ₽1.200 |
| Campeones | 36 C + ₽4.500 | 18 C + ₽1.800 |

Los Carins van al monedero del grupo y los ₽ al jugador (o quedan por cobrar en la liga si no se pueden dar en ese
momento). Se ajusta con `league.battlePurseMultiplier`.

### Zona de entrenamiento
Debajo de los entrenadores de la semana, en la misma pestaña. Es un sitio donde **siempre hay combates contra la gente de
tu categoría**, para practicar y sacar dinero:

- Salen **los 8 entrenadores** de tu categoría (no solo los 5 de la semana) y puedes combatir contra cualquiera cuando
  quieras. **No da puntos** ni cuenta para la clasificación, y **no gasta** los 10 combates de liga del día.
- Las mismas reglas de combate: copias de tu equipo bajadas al nivel máximo, mínimo 3 Pokémon válidos y el mismo acceso
  por level cap (y campeones en la última categoría).
- **Paga cada combate**: al ganar, la décima parte de los Carins y la quinta de los ₽ de la victoria de tu categoría
  (Bronce: 2 C + ₽400; Campeones: 18 C + ₽3.600); al perder, unos pocos ₽ (Bronce: ₽100; Campeones: ₽900).
- Pagan los **25 primeros combates del día** (`league.trainingPaidPerDay`); después puedes seguir entrenando sin cobrar.
  Si el combate se corta a la fuerza, ni paga ni gasta.

**Semana.**
- La **clasificación se reinicia cada semana; la categoría no.**
- Al cerrar la semana, el **top 4** de cada categoría se lleva premios.
- **Solo el 1.º asciende** a la categoría siguiente, con su premio de ascenso.
- Los premios se cobran con **Cobrar** en la pestaña Liga. Los CobbleDollars que no se pudieron dar al momento
  también esperan ahí.

![Pestaña Liga del CobbleCentro](img/liga_pestana.png)
![Combate de liga con el equipo bajado al nivel 20](img/liga_combate.png)

### Tabla de recompensas
| Categoría | Nivel máx. | Victoria nueva | 1.º de la semana | 2.º | 3.º | 4.º | Al ascender aquí |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Bronce | 20 | 25 Carins + ₽2.000 | 300 Carins + ₽10.000 + 3× Caramelo Raro | 180 Carins + ₽6.000 + 2× Caramelo Raro | 100 Carins + ₽4.000 + 1× Caramelo Raro | 60 Carins + ₽2.000 + 2× Caramelo Exp. M | — |
| Plata | 35 | 40 Carins + ₽4.000 | 600 Carins + ₽20.000 + 5× Caramelo Raro | 360 Carins + ₽12.000 + 3× Caramelo Exp. L | 200 Carins + ₽8.000 + 2× Caramelo Exp. L | 120 Carins + ₽4.000 + 1× Caramelo Exp. L | 150 Carins + ₽2.000 |
| Oro | 50 | 60 Carins + ₽6.500 | 900 Carins + ₽32.500 + 1× Cápsula Habilidad, 5× Caramelo Raro | 540 Carins + ₽19.500 + 2× Caramelo Exp. XL | 300 Carins + ₽13.000 + 1× Caramelo Exp. XL | 180 Carins + ₽6.500 + 3× Caramelo Raro | 300 Carins + ₽4.000 |
| Platino | 65 | 85 Carins + ₽9.000 | 1.200 Carins + ₽45.000 + 1× Parche Habilidad, 3× Caramelo Exp. XL | 720 Carins + ₽27.000 + 1× Cápsula Habilidad | 400 Carins + ₽18.000 + 2× Caramelo Exp. XL | 240 Carins + ₽9.000 + 1× Caramelo Exp. XL | 450 Carins + ₽6.000 |
| Maestro | 80 | 120 Carins + ₽12.000 | 1.500 Carins + ₽60.000 + 2× Parche Habilidad, 5× Caramelo Exp. XL | 900 Carins + ₽36.000 + 1× Parche Habilidad | 500 Carins + ₽24.000 + 1× Cápsula Habilidad | 300 Carins + ₽12.000 + 3× Caramelo Exp. XL | 600 Carins + ₽8.000 |
| Campeones | 100 | 180 Carins + ₽18.000 | 1.800 Carins + ₽90.000 + 1× Master Ball, 2× Parche Habilidad | 1.080 Carins + ₽54.000 + 2× Parche Habilidad | 600 Carins + ₽36.000 + 1× Parche Habilidad | 360 Carins + ₽18.000 + 2× Cápsula Habilidad | 750 Carins + ₽10.000 |

- La «victoria nueva» se cobra al momento: los Carins van a la cartera del dúo y los CobbleDollars, a ti.
- El resto se cobra en la pestaña.
- Las cifras salen de `LeagueService` (`winReward`, `podiumReward`, `promotionReward`). La misma tabla se ve en el juego
  con **Ver tabla de recompensas**.

### Entrenadores (JSON ampliable)
- Todos los entrenadores están en **un solo fichero**: `src/main/resources/data/caricraft/league/trainers.json`.
- Un servidor puede usar el suyo en `config/caricraft_league.json` y recargarlo con `/caricraft liga recargar`.
- Cada entrenador lleva su categoría, nombre y equipo completo: especie, nivel, sexo, naturaleza, habilidad,
  movimientos, IV, EV y objeto.
- La guía del formato, las reglas, el comprobador `tools/league_trainers.py check` y un texto listo para pedirle más
  entrenadores a otra IA están en **[`LEAGUE_TRAINERS.md`](LEAGUE_TRAINERS.md)**.

### Comandos de administración (nivel 2)
- `/caricraft liga recargar`: vuelve a leer los entrenadores y enseña los avisos.
- `/caricraft liga categoria <bronze|silver|gold|platinum|master|champion>`: te cambia de categoría.
- `/caricraft liga semana`: cierra ya la semana en curso (premios del top 4 y ascenso), para probar.

### Sin rctapi
- Si falta Radical Cobblemon Trainers API o Cobblemon, la pestaña Liga no sale y nada más cambia.
- rctapi (LGPL-3.0) no se incluye en el JAR: solo se compila contra él (`compileOnly`) y se usa si está instalado.

## Cajas, tragaperras, mejoras y fusiones
Pestañas **Cajas**, **Suerte** y **Mejoras** del CobbleCentro. Todo se paga en CobbleDollars; el servidor cobra antes, decide el resultado y, si la entrega falla, devuelve el dinero. El cliente solo anima lo que le llega.

### Cajas
![Cajas](img/cobblecentro_cajas.png)

| Caja | Precio | Al día | Qué puede salir |
|---|---|---|---|
| Caja Poké | ₽8.000 | 10 | Poké/Super/Ultra Balls, ₽3.000–7.000, caramelos de exp. L, un Pokémon popular (3 % variocolor), caramelos raros y, con un 1 %, un Pokémon **variocolor** |
| Caja Ultra | ₽30.000 | 5 | Ultra Balls, ₽12.000–26.000, caramelos XL, un **pseudolegendario** bebé (Dratini, Larvitar, Gible, Beldum…), Cápsula habilidad, caramelos raros y, con un 2,5 % cada uno, un pseudolegendario variocolor o una **Master Ball** |
| Caja Maestra | ₽90.000 | 2 | ₽40.000–90.000, pseudolegendario con 4 IV perfectos, Parche habilidad, Pokémon variocolor, Master Ball y, con un 4 %, un **pseudolegendario variocolor con 6 IV perfectos** |

- En cada caja se ve el contenido con la **probabilidad** de cada premio y su **rareza** por colores (común, raro, épico, legendario). Al pasar el ratón sale qué es.
- Al abrirla, una **ruleta** horizontal frena hasta dejar el premio bajo la marca; después sale en grande (el Pokémon con su modelo 3D y estrellas si es variocolor).

  ![Premio de una caja](img/cobblecentro_caja_premio.png)

### Tragaperras
![Tragaperras](img/cobblecentro_tragaperras.png)

- Apuestas de ₽1.000, ₽5.000 o ₽20.000; **30 tiradas por jugador y día**.
- Tres rodillos con Poké Ball, Super Ball, Ultra Ball, Baya Aranja, Caramelo raro y Master Ball. Tres iguales pagan de ×4 (Poké Ball) a **×200 (Master Ball)**; dos iguales, de ×0,5 a ×5.
- **A la larga devuelve el 91,5 % de lo apostado** (calculado exactamente en el servidor y mostrado en la pantalla): la banca gana un poco, como debe ser. No es una forma de hacer dinero.
- Un premio gordo (×100 o más) avisa también al compañero del dúo.

### Mejoras de Pokémon
![Mejoras](img/cobblecentro_mejoras.png)

| Mejora | Precio | Efecto |
|---|---|---|
| Entrenamiento de IV | ₽35.000 | Sube a 31 el IV más bajo (dejar uno con 6 IV perfectos sale por más de ₽200.000) |
| Subida de nivel | ₽8.000 | +5 niveles (hasta el 100) |
| Amuleto variocolor | ₽25.000 | **8 %** de hacerlo variocolor; si falla, se pierde el dinero |

- Se elige el Pokémon del equipo (con su modelo) y la mejora. No se puede si ya está al máximo o en mitad de un combate.
- El amuleto tiene suspense: el Pokémon gira mientras se decide y aparece con sus colores nuevos.
- Ninguna mejora sale rentable para vender después (ver precios de venta).

### Fusiones de objetos
| Ingredientes | Precio | Resultado |
|---|---|---|
| 4 Poké Balls | ₽200 | 2 Super Balls |
| 4 Super Balls | ₽600 | 2 Ultra Balls |
| 8 Ultra Balls | ₽20.000 | 1 Master Ball (**10 %**) |
| 3 caramelos de exp. L | ₽1.000 | 1 Caramelo raro |
| 3 Cápsulas habilidad | ₽15.000 | 1 Parche habilidad (**35 %**) |

- Los ingredientes salen del **inventario principal** (no de mochilas ni cofres). Si la fusión tiene probabilidad y falla, se pierden los ingredientes y el dinero.

### Configurarlo
- `crates`, `slots`, `upgrades` y `fusions` en el bloque `cobbleverse` de `config/caricraft.json` activan o quitan cada parte (todas activadas por defecto si `cobbleverse.enabled` lo está).
- Contenido, precios, probabilidades, apuestas, pagos y límites en `config/caricraft_cobbleverse.json` (secciones `crates`, `slots`, `upgrades` y `fusions`). Un archivo anterior que no las tenga recibe las del mod; una lista vacía a propósito se respeta.

## Regalo misterioso
- **Dos al día por jugador** (`giftsPerDay`). Se reinician a las **00:00** de la zona horaria del servidor (`timeZone` en `config/caricraft.json`, por defecto `Europe/Madrid`, con su horario de verano). Se abre con «Abrir el regalo»; la tarjeta dice cuántos quedan hoy.
- Premios al azar con pesos, en `config/caricraft_cobbleverse.json`:
  - **Objetos:**
    - Caramelos raros y de experiencia.
    - Ultra y Super Balls.
    - Piedras evolutivas.
    - Cápsula de habilidad.
    - Muy rara vez, una **Master Ball**.
  - **Pokémon:**
    - Uno de 17 especies populares a nivel 12, o un inicial a nivel 5.
    - Con 3 IV perfectos y un 5 % de probabilidad de ser variocolor.
    - Rara vez, uno **variocolor seguro**.
  - **CobbleDollars** (₽1.500–6.000). Si CobbleDollars no está instalado, sale otro premio.
  - **Carins** para el dúo (40–120).
- Si el equipo está lleno, el Pokémon va al PC.
- En la pestaña sale un punto rojo mientras el regalo esté sin abrir.

## Tienda en CobbleDollars
Cada día salen **6 ofertas** de un catálogo de 24. Son las mismas para todos y se pueden comprar un número de veces al día por jugador. Son caras a propósito, para que valga la pena farmear:

| Tipo | Ejemplos | Precio |
|---|---|---|
| Variocolor | Pokémon misterioso variocolor (25 especies), Eevee variocolor, inicial variocolor | ₽100.000–120.000 |
| Movimientos que no podrían aprender | Eevee, Growlithe o Riolu con Velocidad Extrema; Beldum con Puño Meteoro; Magikarp con Danza Dragón y Cascada; Pikachu con Surf y Vuelo; Dratini con Velocidad Extrema | ₽32.000–62.000 |
| IV perfectos | Larvitar o Gible con 6 IV perfectos | ₽75.000 |
| Ditto perfecto | Ditto con 6 IV perfectos (la llave de la crianza: el Pokémon más caro de la tienda) | ₽200.000 |
| Objetos raros | Master Ball, Parche y Cápsula de habilidad, 5 caramelos raros, 3 caramelos de exp. XL, Huevo Suerte, Lazo Destino, piedras alba y noche, Vidasfera, Cinta Elección | ₽15.000–300.000 |

- Los Pokémon se crean en el servidor con la API de Cobblemon:
  - Especie, nivel y variocolor (`PokemonProperties`).
  - IV a 31 en estadísticas al azar.
  - Movimientos puestos en su lista aunque no estén en su aprendizaje (`Moves.getByName`).
- El comprador queda como entrenador original.
- Se cobra antes de entregar. Si la entrega falla, se devuelve el dinero.

## Vender Pokémon por CobbleDollars
- La pestaña **Vender** del CobbleCentro tiene dos vistas: **Equipo** y **PC**.
  - En **PC** se ven las cajas una a una (◀ Caja 3 de 30 ▶). El servidor solo manda la caja que estás mirando.
  - **Toca un Pokémon para marcarlo** (o desmarcarlo). Se puede marcar en el equipo y en varias cajas a la vez; la barra de arriba dice cuántos hay marcados y cuánto vas a cobrar.
  - **«Vender N · ₽X»** vende todos los marcados de golpe. Hay que tocar **dos veces** para confirmar (los Pokémon se van para siempre). «Quitar marcas» las borra todas.
  - No deja marcar más de los que aún puedes vender hoy.
  - Las marcas se olvidan al desconectarte.
- **Precio:** nivel, IV y EV cuentan **un tercio cada uno**:

  `sellMaxPrice × (nivel/100 + IV/186 + EV/510) / 3 × rareza × variocolor × legendario × sellPriceMultiplier`, redondeado a decenas.
  - `sellMaxPrice` (5.000) es lo que vale un Pokémon común de nivel 100 con 6 IV perfectos y 510 EV.
  - **Los EV solo cuentan si suman más de 200** (`sellEvMinTotal`). Con 200 o menos, esa parte vale 0. Así, uno recién capturado vale por su nivel y sus IV, y los EV que se ganan sin querer al combatir no inflan el precio.
  - Rareza: de ×1 (ratio de captura 255) a ×4 (ratio 3).
  - Variocolor: ×10.
  - Legendario: ×5 (solo si se permite venderlos).
- **Ejemplos** (con la configuración de serie):

| Pokémon | Nivel | IV | EV | Precio |
|---|---|---|---|---|
| Pidgey recién capturado | 10 | 93 (medios) | 0 | ₽1.000 |
| Pidgey | 20 | 93 | 0 | ₽1.170 |
| Pidgey | 100 | 0 | 0 | ₽1.670 (un tercio) |
| Pidgey | 100 | 186 (perfectos) | 0 | ₽3.330 (dos tercios) |
| Pidgey | 100 | 186 | 510 | ₽5.000 (el máximo) |
| Pidgey | 50 | 93 | 200 | ₽1.670 (los EV aún no cuentan) |
| Pidgey | 50 | 93 | 252 | ₽2.490 |
| Gible (ratio 45: ×3,47) | 20 | 93 | 0 | ₽4.050 |
| Gible variocolor | 31 | 93 | 0 | ≈ ₽46.850 |
| Eevee variocolor (ratio 45) con 6 IV perfectos | 15 | 186 | 0 | ≈ ₽66.520 (muy por debajo de su precio en tienda: no hay forma de sacar dinero comprando y vendiendo) |

- **No se puede vender:**
  - Legendarios, singulares ni ultraentes (`sellLegendaries`, desactivado).
  - El último Pokémon del equipo (al vender, primero salen los del PC y siempre queda uno en el equipo).
  - Los que están en un **pasto** (sácalos antes).
  - Nada en mitad de un combate.
  - Más de `maxSalesPerDay` (10) al día, o más con la mejora **Más ventas** (15, 20 y 30; ver «Taller»).
- El servidor vuelve a comprobarlo todo al vender, uno por uno, y calcula el precio con sus propios datos. Si uno ya no está o no se puede vender, se salta y se sigue con los demás. Si no se pudiera pagar, el Pokémon vuelve a donde estaba (equipo o PC).

## Ranchos
Pestaña **Ranchos** del CobbleCentro: sigue la crianza de tus pastos (ranchos) sin ir hasta ellos. Solo se miran y se gestionan los huevos; los Pokémon se meten y se sacan en el propio rancho.

- **Vincular:** mira un pasto (o ponte a menos de 5 bloques) y pulsa «Vincular el rancho que miras». Hasta **8 ranchos** por jugador; se guardan en el mundo. La ✕ de cada tarjeta lo desvincula (dos clics).
- Solo se pueden vincular los ranchos propios, los de un pasto con un Pokémon tuyo, los de tu dúo o grupo, y cualquiera si eres operador.
- **Cada rancho** enseña dónde está y a qué distancia, de quién es, sus Pokémon (especie, sexo, variocolor y nivel) y su estado:
  - **Criando:** «Próximo huevo en 4:12», con la cuenta atrás en directo. Usa el reloj de Cobbreeding, así que coincide con lo que pasa en el pasto.
  - **Lleno:** no caben más huevos hasta que saques alguno.
  - **Parado:** no hay pareja compatible o la cría está apagada.
  - **Descargado:** el chunk está lejos y no avanza. Si el servidor ya vio ese rancho en esta sesión, dice cuánto le faltaba y cuántos huevos tendrá (aprox.) cuando vuelva a cargarse.
  - **Guardado:** tras reiniciar el servidor, los huevos se leen del disco sin cargar el chunk; el reloj empieza otra vez cuando se carga (Cobbreeding no guarda el reloj).
- **Huevos** (con Cobbreeding): los huecos del pasto (`pastureInventorySize`, 3 por defecto) y, al pulsar un huevo, sus datos: especie, forma, variocolor, sexo, naturaleza, habilidad, **IV** (con cuántos son perfectos) y el tiempo que tarda en eclosionar.
  - Si en `config/cobbreeding/main.json` está `"eggEncryptionEnabled": true`, de cada huevo solo se ve la especie. Los datos cifrados no se descifran.
  - **Al inventario:** saca el huevo a tu inventario (hace falta un hueco libre).
  - **Tirar:** lo borra (dos clics). No se puede deshacer.
  - Para sacar o tirar un huevo, el servidor carga el chunk un momento y comprueba que el huevo sigue ahí, así no se duplica.
- Sin Cobbreeding se ven los ranchos y sus Pokémon, pero no hay huevos.
- La pestaña se actualiza cada 2 segundos mientras está abierta. Todo lo decide el servidor: qué ranchos ves, qué hay en ellos y quién puede tocar los huevos.

## Para el dúo
Todo lo decide el servidor: qué captura cuenta, cuánto se paga y cuándo vuelve un Pokémon. Los CobbleDollars (₽) van a **cada miembro** (a quien esté desconectado se le guardan para cuando entre) y los Carins al **monedero del dúo**.

### Aviso de variocolor con brújula
![Brújula de variocolor en la barra de acción](img/variocolor_brujula.png)

- Cuando aparece un **variocolor salvaje** a menos de 160 bloques de alguien del dúo, a los dos les llega un aviso («¡Gible variocolor salvaje! A 120 bloques al Noreste de Alice») con un sonido.
- Mientras siga ahí (como mucho `shinyAlertMinutes`, 5 min), una **brújula en la barra de acción** («✦ Gible variocolor · 84 m ↗») señala hacia dónde está respecto a donde miras. Al llegar a 6 bloques dice «¡Está aquí!» y se calla.
- El aviso desaparece si alguien lo captura, lo debilita o se va.
- Inicio del CobbleCentro muestra los avisos activos con distancia, flecha y tiempo restante, junto al Centro Pokémon de bolsillo.

  ![Aviso de variocolor y Centro Pokémon de bolsillo en Inicio](img/cobblecentro_variocolor.png)
- La brújula se puede apagar en **Ajustes → Brújula de variocolores** (es personal).
- No choca con CobbleNav: CobbleNav es un radar personal con su flecha arriba de la pantalla; la nuestra va en la barra de acción, solo para variocolores y para los dos del dúo. Solo lee la aparición; no toca al Pokémon.

### Centro Pokémon de bolsillo
- Cura vida, estado y PP de todo el equipo desde el CobbleCentro por `pocketHealPrice` (₽1.500).
- Luego hay que esperar `pocketHealCooldownMinutes` (15 min). No funciona en combate ni si el equipo ya está sano (no se cobra).

### Caza del día
![Caza del día](img/cobblecentro_caza.png)

- **Tres objetivos al día** para el dúo, los mismos para los dos y deterministas por día: una especie concreta (1 captura), un tipo (3–5 capturas) y Pokémon cualesquiera (6–10). Cambian a las 00:00 (`timeZone`).
- Cuenta cualquier captura de cualquiera de los dos.
- Premios: especie ₽1.200 + 15 C, tipo ₽1.000 + 12 C, cualesquiera ₽800 + 10 C, caza completa ₽1.500 + 20 C.
- **Bonus de dúo** (₽2.500 + 30 C): solo si al terminar la caza **cada uno** ha aportado al menos `huntDuoMinEach` (3) capturas. Hay que remar los dos.
- **Premio semanal** (₽6.000 + 80 C) al completar `huntWeeklyClears` (4) cazas en la semana (de lunes a domingo). En un dúo solo cuentan las que tienen bonus de dúo.
- Quien juega solo también puede hacerla, pero sin bonus de dúo.

### Pokédex del dúo
![Pokédex del dúo](img/cobblecentro_dex.png)

No sustituye a la Pokédex de Cobblemon. Guarda lo especial de los dos:
- **Vitrina variocolor** (con modelos 3D y quién lo capturó), **legendarios** (también singulares y ultraentes) y **capturas más raras** (ratio de captura 45 o menos).
- Cifras: especies distintas, capturas y variocolores entre los dos.
- **18 metas compartidas** con premio: 25/75/150/300 especies, 100/500 capturas, 1/5/15 variocolores, 1/5 legendarios, los 18 tipos y metas por tipo (Agua, Fuego, Planta, Eléctrico, Fantasma, Dragón). Pagan de ₽2.000 + 50 C a ₽30.000 + 400 C.
- Al formar un dúo se juntan las dos Pokédex del dúo; al separarse, cada uno se queda una copia.

### Expediciones
![Expediciones](img/cobblecentro_expediciones.png)

- Un Pokémon del equipo se va **unos días de Minecraft** al Bosque, la Cueva o la Costa y vuelve **siempre con dinero**: CobbleDollars para quien lo mandó y **Carins para el monedero del grupo**, además de objetos del destino (bayas, Poké Balls, caramelos de experiencia, carbón, hierro, piedras evolutivas, algún diamante…).
- Hay **cuatro niveles**. Cuanto más alto, más días fuera, más nivel mínimo para el Pokémon y más premio:

| Nivel | Días de Minecraft | Pokémon desde | Dinero seguro (nivel 1, sin tipo afín) | Tiradas de botín | Objetos raros |
|---|---|---|---|---|---|
| 1 · Paseo | 1 | nivel 1 | ₽500 + 6 C | 3 | — |
| 2 · Excursión | 2 | nivel 15 | ₽1.400 + 15 C | 5 | — |
| 3 · Travesía | 4 | nivel 30 | ₽3.200 + 35 C | 8 | 1 |
| 4 · Gran expedición | 7 | nivel 45 | ₽6.500 + 70 C | 12 | 3 |

- A lo seguro se suma lo de cada tirada (₽100–300 según el destino) y un objeto. Más nivel del Pokémon (hasta ×1,5 en los ₽) y un **tipo afín** al destino (×1,25 en ₽ y Carins) dan más. Los **objetos raros** salen de una tabla aparte: caramelos L y XL, caramelos raros, Ultra Balls, Revivir máximo, Más PP, vitaminas, Cápsula habilidad, piedras Día/Noche/Alba, saco de monedas, Huevo Suerte, Parche habilidad, diamantes y esmeraldas.
- **Cómo se cuentan los días:** un día son 24.000 ticks (20 minutos si nadie duerme). El reloj de expediciones avanza con la hora del mundo, así que **dormir también cuenta**; si se para el ciclo de día o alguien retrasa la hora con `/time`, sigue avanzando al ritmo normal y nunca va hacia atrás. Con el servidor apagado no avanza (como el mundo). La tarjeta enseña lo que falta en tiempo de Minecraft, una barra de progreso y lo que sería en tiempo real si nadie duerme.
- Las expediciones que estuvieran en marcha antes de esta versión (en horas reales) se conservan: les queda el mismo tiempo real que tenían, ahora contado en ticks.
- Mientras está fuera **no está en tu equipo** (se guarda en `data/caricraft_expeditions.dat`). Una a la vez por jugador (más con la mejora «Más expediciones») y `expeditionsPerDay` (3) al día.
- Al volver llega un aviso. Se recoge en el CobbleCentro y vuelve al equipo (o al PC). «Hacer volver» antes de tiempo lo trae sin botín y la expedición cuenta para el límite del día.
- No se puede mandar al último Pokémon sano, a uno debilitado ni en combate.

### Taller: entrenador personal y mejoras (Carins)
![Taller](img/cobblecentro_taller.png)

- **Entrenador personal:** eliges un Pokémon del equipo y lo entrenas de dos formas (dos pestañas):
  - **EV (lo principal).** Eliges la estadística (vida, ataque, defensa, ataque especial, defensa especial o velocidad) y cada sesión le suma **12 EV** (`trainerEvPerSession`) por **20 Carins** (`trainerEvPrice`).
    - Como mucho **12 sesiones al día** por jugador (`trainerEvSessionsPerDay`).
    - Respeta los topes de Cobblemon: **252 por estadística y 510 en total**. Cada fila enseña la barra de esa estadística, y el botón pasa a «Al máximo» cuando ya no cabe más.
    - Los EV **no suben de nivel**, así que no tocan el level cap ni saltan la progresión de los entrenadores. Se pueden entrenar también en un Pokémon que ya está en el cap.
    - Se suman con la API de Cobblemon, que avisa a los demás mods. Si otro mod lo cancela y no se suma nada, se devuelven los Carins.
  - **Experiencia.** Le das la experiencia justa para subir un nivel, como un caramelo. Aprende sus movimientos y puede evolucionar como siempre.
    - Cuesta `trainerBasePrice` (10) + su nivel en Carins (de nivel 20 a 21: 30 Carins).
    - Como mucho `trainerLevelsPerDay` (5) niveles al día por jugador.
    - **Nunca pasa del level cap de RCT.** Con el cap en 20, un Pokémon de nivel 20 no se puede entrenar en experiencia (ni se cobra): solo en EV. El botón se apaga en el cap y, por si acaso, RCT también bloquea la experiencia; si eso pasara, se devuelven los Carins.
  - No funciona en combate.
- **Mejoras del CobbleCentro**, compradas una vez para todo el dúo (también salen en la Tienda del CariPhone):

| Mejora | Precio | Nivel 1 | Nivel 2 | Nivel 3 |
|---|---|---|---|---|
| Centro rápido | 300 cada nivel | Espera del Centro Pokémon de bolsillo de 10 min | 5 min | — |
| Más expediciones | 400 cada nivel | 2 expediciones a la vez y 4 al día | 3 a la vez y 5 al día | — |
| Radar variocolor | 250 cada nivel | Aviso a 240 bloques y 8 min | 320 bloques y 12 min | — |
| Más ventas | 500 cada nivel | 15 Pokémon vendidos al día | 20 al día | 30 al día |

![Dos expediciones a la vez](img/cobblecentro_dos_expediciones.png)

## Recogebonguris
Herramienta para recoger bonguris de golpe, al estilo de FTB Ultimine pero solo para bonguris.

- **Clic derecho** en un bonguri o en las hojas de un árbol de bonguri: coge **todos los bonguris maduros hasta a 6 bloques** (un cubo de 13 × 13 × 13 alrededor de lo que tocas), del más cercano al más lejano, como mucho 64 por clic.
- **Agachado:** solo el bonguri que tocas.
- Van **directos al inventario**; lo que no cabe cae a tus pies. Sale lo mismo que al cogerlos a mano: el bonguri y, a veces, su semilla.
- Los bonguris vuelven a la edad cero y siguen creciendo; los verdes no se tocan.
- Con la herramienta en la mano y mirando el árbol, se **recuadran en naranja** los que va a coger (agachado, solo ese).
- **512 usos**; cada bonguri gasta uno. Se repara con lingotes de hierro en el yunque y admite Irrompibilidad y Reparación (por libro, en el yunque). Tras una recogida de zona hay medio segundo de espera.
- Receta (solo con Cobblemon): unas tijeras y un lingote de hierro arriba a la derecha, un palo y un lingote en el centro y un palo abajo a la izquierda, en diagonal.

  ```
  · H T
  · P H
  P · ·
  ```
  H = lingote de hierro, T = tijeras, P = palo.
- Cuenta como recogerlos a mano para Cobblemon (lanza su evento de bonguri recogido) y respeta la protección del spawn.
- **¿Está chetado?** No mucho: los bonguris tardan lo mismo en crecer, así que solo ahorra clics y paseos por el árbol, no da más bonguris. El límite de 6 bloques y los usos lo dejan en una herramienta de comodidad.

## Nivel de los salvajes y level cap
- Por defecto **no se cambia nada**: los niveles son los de Cobbleverse. Cobblemon elige el nivel dentro del rango de la especie acercándolo al Pokémon de más nivel de tu equipo (±5). El level cap de los entrenadores (RCT) no frena apariciones ni capturas: frena la experiencia y los combates contra entrenadores.
- Opción **`levelCapSpawns`** (desactivada): con RCT instalado, los salvajes que se pasan del level cap del jugador cercano con el cap más bajo bajan al cap si se pasan como mucho `levelCapMargin` (5) niveles; si se pasan más, esa aparición no ocurre (Cobblemon prueba otra). Los legendarios, singulares y ultraentes no aparecen hasta cap `legendaryMinLevelCap` (60). No afecta a guaridas, Monumentos Legendarios ni Pokémon con dueño.
- El CobbleCentro muestra tu level cap de RCT en el equipo de Inicio.

## Banco de CobbleDollars (aviso al operador)
- Lo que los mercaderes de CobbleDollars compran a los jugadores sale de `config/cobbledollars/bank.json`. CobbleDollars trae de serie uno que **solo compra esmeraldas**; el del COBBLEVERSE compra también monedas reliquia, curas y muchos otros objetos.
- Si el servidor arranca con el de serie (o el archivo falta, está vacío o no se entiende), Caricraft lo dice en la consola y a cada operador (nivel de permiso 2) al entrar. No toca el archivo: es configuración de CobbleDollars.
- Arreglo: copiar el `bank.json` de la carpeta `config/cobbledollars` del modpack a la del servidor y usar `/cobbledollars reload` (o reiniciar).
- Se apaga con `bankWarning: false`. Funciona aunque `enabled` esté desactivado (basta con que CobbleDollars esté instalado).

## Configuración (`config/caricraft.json`, bloque `cobbleverse`)
| Clave | Por defecto | Qué hace |
|---|---|---|
| `enabled` | `false` | Activa la pestaña y los objetos de Cobblemon en el Mercado de Carins |
| `mysteryGift` / `shop` / `sellPokemon` | `true` | Cada parte por separado |
| `bankWarning` | `true` | Avisar si CobbleDollars usa su banco de serie (solo esmeraldas) |
| `maxSalesPerDay` | 10 | Ventas por jugador y día |
| `salesPerDayUpgrades` | `[15, 20, 30]` | Ventas al día con cada nivel de la mejora «Más ventas» (nunca por debajo de `maxSalesPerDay`; tope 100) |
| `sellMaxPrice` | 5000 | Lo que vale un Pokémon común de nivel 100 con 6 IV perfectos y 510 EV |
| `sellEvMinTotal` | 200 | Los EV solo cuentan para el precio si suman más que esto |
| `sellPriceMultiplier` | 1.0 | Multiplica lo que se paga |
| `sellLegendaries` | `false` | Permite vender (e intercambiar) legendarios |
| `giftsPerDay` | 2 | Regalos misteriosos por jugador y día |
| `wonderTrade` | `true` | Intercambio prodigioso |
| `wonderTradesPerDay` | 1 | Intercambios prodigiosos por jugador y día |
| `wonderShinyChance` | 0.02 | Probabilidad de variocolor de los Pokémon de «un entrenador lejano» |
| `wonderFromPlayers` | `false` | Si puede salir el Pokémon que envió otro jugador. Con `false`, siempre uno de la pool grande |
| `wonderPlayerChance` | 0.25 | Probabilidad de recibir el Pokémon de otro jugador (si hay alguno en la bolsa); si no, uno de la pool grande |
| `wonderPoolSize` | 100 | Pokémon que caben en la bolsa de intercambios |
| `crates` / `slots` / `upgrades` / `fusions` | `true` | Cajas, tragaperras, mejoras de Pokémon y fusiones de objetos |
| `banners.enabled` / `singlePrice` / `tenPrice` / `dailyPulls` | `true` / 20.000 / 180.000 / 20 | Paneles destacados (gacha) |
| `league.enabled` | `true` | Mini Liga semanal (necesita rctapi y Cobblemon) |
| `league.championSeries` / `league.championTrainers` | Kanto, Johto, Hoenn y Sinnoh | Series de RCT completadas o campeones vencidos que abren la liga de Campeones |
| `league.battlePurseMultiplier` | 1.0 | Multiplica la bolsa que paga cada combate de la liga, gane o pierda |
| `league.training` | `true` | Zona de entrenamiento: combates sin clasificación contra todos los entrenadores de tu categoría |
| `league.trainingPaidPerDay` / `league.trainingRewardMultiplier` | 25 / 1.0 | Combates de entrenamiento que pagan por jugador y día, y multiplicador de lo que pagan |
| `shinyAlerts` / `shinyAlertMinutes` | `true` / 5 | Aviso de variocolor con brújula y cuánto dura |
| `pocketHeal` / `pocketHealPrice` / `pocketHealCooldownMinutes` | `true` / 1500 / 15 | Centro Pokémon de bolsillo |
| `dailyHunt` | `true` | Caza del día |
| `huntDuoMinEach` / `huntWeeklyClears` | 3 / 4 | Capturas de cada uno para el bonus de dúo; cazas para el premio semanal |
| `huntRewardMultiplier` | 1.0 | Multiplica los premios de la caza |
| `expeditions` / `expeditionsPerDay` | `true` / 3 | Expediciones y cuántas al día |
| `expeditionRewardMultiplier` | 1.0 | Multiplica el dinero (₽ y Carins) de las expediciones |
| `expeditionDays` | `[1, 2, 4, 7]` | Días de Minecraft de cada nivel (Paseo, Excursión, Travesía y Gran expedición), de 1 a 60 |
| `duoDex` | `true` | Pokédex del dúo y sus metas |
| `trainer` | `true` | Entrenador personal |
| `trainerBasePrice` / `trainerLevelsPerDay` | 10 / 5 | Experiencia: precio base por nivel y niveles al día |
| `trainerEvs` | `true` | Entrenamiento de EV |
| `trainerEvPrice` / `trainerEvPerSession` / `trainerEvSessionsPerDay` | 20 / 12 / 12 | EV: Carins por sesión, EV por sesión y sesiones al día |
| `levelCapSpawns` | `false` | Apariciones según el level cap de RCT (ver arriba) |
| `levelCapMargin` / `legendaryMinLevelCap` | 5 / 60 | Ajustes de esa opción |

- Quien ya tenía `market.includeCobblemonItems: true` pasa a tener `cobbleverse.enabled: true` (migración a la versión 3 de la configuración).
- El catálogo (ofertas, precios, premios y pesos) se puede cambiar en `config/caricraft_cobbleverse.json`. Si no existe, se usa el del mod.
- Los objetos y especies que no existen en el servidor se descartan al cargar.

## Comprobación en un servidor
`/caricraft cobbleverse prueba` (nivel 4, también desde la consola) usa un jugador ficticio para comprobar:
- Crear un Pokémon de tienda (variocolor, IV y movimientos especiales).
- Quitarlo y devolverlo al equipo.
- Guardarlo en la bolsa del intercambio prodigioso y recuperarlo idéntico, y elegir una especie al azar para «un entrenador lejano».
- Sumar y restar CobbleDollars.

Al terminar deja todo como estaba. Conviene usarlo al actualizar el modpack.

Otros comandos de administración (nivel 4) para probar:
- `/caricraft cobbleverse variocolor [especie]`: aparece un variocolor salvaje a unos 40 bloques y salta el aviso.
- `/caricraft cobbleverse expediciones`: las expediciones en marcha terminan ya.
- `/caricraft cobbleverse captura <especie> [variocolor]`: como si capturases ese Pokémon (cuenta para la caza y la Pokédex del dúo).
- `/caricraft cobbleverse herir`: deja al equipo a media vida.
- `/caricraft cobbleverse cap`: tu level cap de RCT y cuántas apariciones ha tocado la opción `levelCapSpawns`.

## CobbleDollars
- Licencia «All rights reserved»: **no se compila contra él ni se incluye nada suyo**.
- CobbleDollars añade a cada jugador la interfaz `CobbleDollarsPlayer` (getter y setter de `BigInteger`), y `CobbleDollarsBridge` la usa por reflexión.
- El saldo va en los datos sincronizados del jugador, así que se ve al momento.
- Si la API cambia, la tienda y la venta se desactivan con un aviso en el registro. El resto del mod sigue.
- Decisión en `docs/decisions/ADR-006-COBBLEDOLLARS.md`.
