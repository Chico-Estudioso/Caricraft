# Casino de la aldea: club de entrenadores Pokémon

El casino junta las tres partes grandes de Caricraft: **CobbleCari** (los Pokémon), **Cari & Company** (la aldea y sus vecinos) y **Caritech** (la energía). No hay tragaperras: es un **club de entrenadores**. Tus vecinos se apuntan, les recomiendas Pokémon, los entrenas y pelean cada día contra entrenadores de otros clubes. Tú apuestas Carins en esos combates y los ves en un visor animado.

Todo lo decide el servidor: el combate se simula con una semilla que el cliente no ve, y el saldo, las cuotas y los premios solo los toca el servidor.

![Casino](img/casino.png)

## Qué hace falta
1. **Las tres partes activas** en el servidor: `cobbleverse.enabled`, `company.enabled`, `caritech.enabled` y `club.enabled`, con Cobblemon instalado. Si falta alguna, el casino no aparece.
2. **Aldea inaugurada y de nivel 3** («Villa»: 6 vecinos y 6 camas; `club.minTownLevel`).
3. **La construcción «Casino»** declarada en Gestión. Pide, a 7 bloques: 1 **terminal del club**, 4 luces y 1 cartel.
4. **Un crupier**: el oficio nuevo de la Compañía. Solo uno por aldea, y trabaja en el casino.
5. **Energía constante**: el **terminal del club** (bloque de Caritech) gasta **32 E/t sin parar** (`club.terminalEnergy`) y apenas guarda reserva (unos 2 s). Si se queda sin energía, el casino cierra a los pocos segundos y vuelve a abrir en cuanto la recupera. Basta un par de paneles solares con batería, un aerogenerador o un molino con molineros.

Receta del terminal: 2 circuitos, 4 lingotes de oro, 2 esmeraldas y una carcasa de máquina (`G C G / E M E / G C G`).

## App Club (CariPhone, sección Dúo)
Gratis. Mientras el casino está cerrado, la app explica qué falta. Abierto tiene tres pestañas.

### Apuntar
- Cualquier vecino **adulto** puede apuntarse al club, hasta **6** (`club.maxTrainers`).
- Empieza con sus Pokémon a **nivel 10** (`club.startLevel`).

### Entrenadores
- **Recomendar**: cada entrenador lleva hasta **3 Pokémon**. Solo se recomiendan especies que el dúo **ya ha capturado** (la Pokédex del dúo), sin repetir en el mismo equipo.
- **Entrenar**: una vez al día por entrenador sube **2 niveles** (`club.trainLevels`). Cuesta 100 Carins más 8 por nivel (`trainBaseCost` y `trainCostPerLevel`).
- **Ganar** combates también sube a veces un nivel (50 %, `club.winLevelChance`). El tope es el nivel 100.
- Se ve el historial de victorias y derrotas de cada uno.

### Cartelera
- Cada día hay **un combate por entrenador con equipo** (hasta 5, `club.matchesPerDay`). El rival es de otro club (Club Relámpago, Club Marea…), tiene el mismo número de Pokémon y un nivel parecido (±3). Sus Pokémon son de una etapa que encaja con el nivel.
- Si le das su primer Pokémon a un entrenador el mismo día, se le añade un combate en ese momento.
- **Cuotas**: las pone la casa al crear la cartelera, con una cuenta sencilla: nivel × estadísticas base de cada equipo, **sin mirar los tipos**. La casa se queda un 5 % (`club.houseEdge`). Las cuotas van de ×1,05 a ×10.
- **El combate de verdad sí mira los tipos y los movimientos.** Quien recomienda bien y estudia al rival antes de apostar encuentra apuestas que le salen a cuenta. Eso es lo que convierte el club en una forma de sacar Carins con cabeza.
- **Apostar**: al del club o al rival, de **10 a 500 Carins**. El máximo sube 250 con cada ampliación del casino (`minBet`, `maxBet`, `maxBetPerSize`). Si aciertas, cobras la apuesta por la cuota. En el historial sale aparte lo apostado que vuelve (`club_bet_refund`) y la ganancia (`club_win`): solo la ganancia lleva el +2 % del banco.
- **Solo ver**: se puede ver el combate sin apostar (el entrenador gana experiencia igual).
- Cada combate se juega una vez. Si antes de jugarlo le recomiendas otro Pokémon o lo entrenas, el combate pasa a usar su equipo de ahora y **las cuotas se recalculan**. El rival es el mismo y lleva tantos Pokémon como tu entrenador: si le das uno más, el rival saca otro (siempre el mismo para ese combate). La apuesta lleva la cuota que estabas viendo: si ha cambiado, no se apuesta y se avisa. Así nadie aprovecha una cuota alta calculada con un equipo flojo. Un entrenador que se queda sin equipo sale de la cartelera de ese día.

## El visor del combate
Al apostar (o al pulsar «Solo ver») se abre el visor:
- los dos Pokémon en el campo **con sus modelos 3D** (si Cobblemon está), su nivel, sus tipos con color y una **barra de vida** que baja poco a poco;
- las Poké Balls de cada equipo: llenas las que siguen en pie;
- la **crónica** con colores: «Squirtle usa Pistola Agua (-31). ¡Es muy eficaz!», golpes críticos, fallos, debilitados…;
- sonidos en cada golpe;
- velocidad ×1, ×2 o ×4 y botón para **saltar** al final;
- al terminar, quién gana y cuánto has ganado o perdido. El último combate se puede volver a ver desde la cartelera.

## Cómo pelean
- Hasta tres Pokémon por lado, que salen uno tras otro.
- Estadísticas de los juegos a su nivel (valores individuales fijos, sin esfuerzo ni naturaleza).
- Hasta 4 movimientos de daño que aprende subiendo de nivel. Se prefieren los más fuertes y de tipos distintos; sin ninguno, «Forcejeo».
- El más rápido ataca antes. Cada uno suele usar su mejor golpe contra el rival y, a veces, otro (para que haya variedad).
- Daño con la fórmula de los juegos: mismo tipo ×1,5, tabla de tipos completa (18 tipos, con inmunidades), crítico 1/16 ×1,5 y un poco de azar. También cuenta la precisión de cada movimiento.
- Tope de 60 turnos: si se llega, gana quien conserve más vida en proporción.

## Configuración (`config/caricraft.json`, bloque `club`)
| Clave | Por defecto | Qué hace |
|---|---|---|
| `enabled` | `true` | Activa el casino (además hacen falta CobbleCari, Compañía y Caritech) |
| `minTownLevel` | 3 | Nivel de la aldea para construir y abrir el casino |
| `terminalEnergy` | 32 | E/t que gasta el terminal del club |
| `maxTrainers` | 6 | Vecinos en el club |
| `matchesPerDay` | 5 | Combates de la cartelera de cada día |
| `minBet` / `maxBet` / `maxBetPerSize` | 10 / 500 / 250 | Límites de la apuesta (el máximo sube con cada ampliación del casino) |
| `houseEdge` | 0,05 | Margen de la casa en las cuotas |
| `startLevel` / `maxLevel` | 10 / 100 | Nivel inicial y máximo de los entrenadores |
| `trainBaseCost` / `trainCostPerLevel` / `trainLevels` | 100 / 8 / 2 | Precio y niveles de cada entrenamiento |
| `winLevelChance` | 0,5 | Probabilidad de subir un nivel al ganar |

## Código
- `core/club` (Java puro, con tests en `ClubServiceTest`):
  - `TypeChart` (tabla de tipos) y `ClubBattle` (el combate, siempre igual con la misma semilla);
  - `ClubMon`/`ClubMove` (estadísticas y movimientos);
  - `ClubService` (apuntarse, recomendar, entrenar, cartelera, cuotas y apuestas);
  - `ClubState`, `ClubTrainer`, `ClubMatch` y `ClubReplay`.
- `server/club/ClubManager`: si el casino está abierto, los datos de especies con Cobblemon (`PokemonBackend.clubMon` y `clubRivals`), la vista del CariPhone y las acciones.
- `block/entity/ClubTerminalBlockEntity`: el terminal que gasta energía. Anota cuándo tuvo energía por última vez y así el servidor sabe al momento si el casino puede abrir.
- Cliente: `client/phone/ClubPages` (la app) y `client/club/ClubBattleScreen` y `ClubText` (el visor y los textos con color).
- Guardado: el club va en la Compañía (`StateCodec`: `company.club`), con la semilla de cada combate.
