# Caritech

Energía para Caricraft: cables, baterías y generadores renovables con aspecto de mod técnico clásico (carcasas de metal gris con franjas de color por nivel). Todo es propio: texturas, modelos y código.

![Caritech](img/caritech.png)

## Compatible con los mods de energía
Caritech usa **Team Reborn Energy**, la API de energía común de Fabric que usan Oritech y Tech Reborn. La unidad es la **E**, la misma que usan ellos.
- Sus cables llevan energía a las máquinas de esos mods, y sus generadores y baterías se pueden conectar a ellos.
- Una máquina de otro mod puede meter energía en un cable de Caritech o sacarla de un generador o de la salida de una batería.
- La librería va **dentro del JAR** de Caricraft (MIT): no hay que instalar nada aparte. Si Oritech trae la misma, Fabric carga una sola copia (ver `docs/DEPENDENCIES.md`).

Todo está en la pestaña **Caritech** del modo creativo, se fabrica en la mesa de trabajo y algunas piezas salen a veces en el **Mercado** del CariPhone.

## Cables
| Cable | Lleva (E/t) | Receta (8 cables) |
|---|---|---|
| Cobre | 128 | 3 algas secas, 3 lingotes de cobre, 3 algas secas |
| Hierro | 512 | Igual, con hierro |
| Oro | 2.048 | Igual, con oro |
| Diamante | 8.192 | Igual, con diamantes |

- Se conectan solos a otros cables y a cualquier bloque con energía (también de otros mods).
- Los cables unidos forman una **red**: lo que le entra (de generadores, baterías u otros mods) se **reparte a partes iguales** entre las máquinas que tocan la red. Si una pide menos de su parte, lo que sobra va a las demás. La red mueve como mucho lo que aguanta **su cable más flojo**.
- **Kits de cable** (hierro, oro y diamante): clic derecho sobre un cable de nivel inferior y se mejoran hasta **16 cables unidos** de una vez.
- Clic derecho con la mano vacía en un cable: tamaño de la red, lo que aguanta, cuántas máquinas toca y lo que lleva.

## Baterías
| Batería | Guarda | Entra y sale (E/t) |
|---|---|---|
| Cobre | 100.000 E | 256 |
| Hierro | 1.000.000 E | 1.024 |
| Diamante | 10.000.000 E | 16.384 |

- Entra por cualquier lado **menos el frontal**, la cara con la **luz roja**, que es la salida y empuja a lo que tenga delante.
- Al ponerla, la salida mira hacia ti. La **llave inglesa** la gira.
- Una batería cuya salida da a una red no se carga desde esa misma red, para que no se pasen la energía en bucle.

## Generadores
Todos guardan lo que generan (10.000 o 20.000 E) y lo empujan a los cables y máquinas de alrededor (hasta 4.096 E/t por lado). Clic derecho con la mano vacía dice cuánto generan ahora, lo guardado y las mejoras.

| Generador | Genera | Cómo |
|---|---|---|
| **Panel solar** | Hasta 16 E/t | De día y viendo el cielo: lo máximo a mediodía y nada de noche. Con lluvia un 30 % y con tormenta un 15 %. Es una losa de células azules |
| **Panel solar avanzado** | Hasta 64 E/t | Igual, cuatro veces más (marco dorado) |
| **Aerogenerador canalizado** | ~20 E/t a la altura 110 | Un rotor dentro de un tubo, «como una aspiradora al revés». Más cuanto **más alto** (×0,25 bajo tierra hasta ×2,5 a gran altura) y **más despejado** (aire alrededor). Con lluvia ×1,3 y con tormenta ×1,8. El rotor gira con una textura animada: no gasta FPS |
| **Resonador de sculk** | 30 E por vibración y nivel | Capta las **vibraciones** de alrededor (8 bloques) como un sensor de sculk: pasos, minar, poner bloques, puertas, mobs, Pokémon… Cuanto más fuerte la vibración (frecuencia 1 a 15), más energía. Tope de 600 E por segundo |
| **Generador de rancho** (CobbleCari) | 2 E/t por Pokémon | Cuenta los Pokémon de los **ranchos** (bloques redil de Cobblemon) a 8 bloques o menos; los de **tipo eléctrico, el triple**. Hasta 16 Pokémon: de 32 a 96 E/t. Es pasivo y modesto. Sin Cobblemon no genera |
| **Molino de la aldea** (Compañía) | 16 E/t por molinero | Los compañeros con el oficio de **molinero** van al molino de la aldea y giran la manivela. Cuenta hasta 4 por molino (64 E/t). Con buen ánimo, hasta un 25 % más; con mal ánimo, menos |

### El resonador de sculk
La energía renovable nueva de Caritech, que no está en otros mods: sale de la **vida que hay alrededor**. Un resonador en una granja, un pasillo, una aldea o junto a un rancho recoge energía de lo que pasa. No rompe nada ni necesita combustible. El tope por segundo evita que una granja de pistones lo dispare.

### El molinero
Oficio nuevo de **Caricraft & Compañía**: necesita 10 corazones y un **molino de la aldea** dentro de ella. Cobra como cualquier trabajador (una tarea por cada minuto de manivela) y paga impuestos. Ver `docs/COMPANY.md`.

## Mejoras
| Mejora | Qué hace | Máximo |
|---|---|---|
| **Velocidad** | Los generadores generan un **50 % más** cada una (hasta ×3) | 4 |
| **Capacidad** | Guarda **una vez más su base** cada una (hasta ×5): vale para generadores y baterías | 4 |

Clic derecho con la mejora sobre la máquina. Con **Mayús + clic derecho con la llave inglesa** se desmonta la máquina y vuelven al inventario ella y sus mejoras.

## Llave inglesa
- **Clic derecho:** gira baterías (seis direcciones) y aerogeneradores, y muestra la información.
- **Mayús + clic derecho:** desmonta la máquina o el cable sin perder nada.

## Recetas
| Objeto | Receta |
|---|---|
| Carcasa de máquina (×2) | 8 lingotes de hierro alrededor de una piedra roja |
| Bobina de cobre (×2) | 8 lingotes de cobre alrededor de uno de hierro |
| Circuito (×2) | Piedra roja en las esquinas, cobre en los lados y oro en el centro |
| Llave inglesa | Hierro en V con cobre en el mango |
| Batería de cobre | Cobre, bloques de piedra roja y una carcasa |
| Batería de hierro | Dos baterías de cobre, hierro, bloques de piedra roja y un circuito |
| Batería de diamante | Dos baterías de hierro, diamantes, bloques de piedra roja y un circuito |
| Panel solar | Cristal arriba, lapislázuli y un circuito en medio, hierro y una carcasa abajo |
| Panel solar avanzado | Cuatro paneles solares, dos diamantes, dos lingotes de oro y un circuito |
| Aerogenerador | Hierro y barrotes de hierro alrededor de una bobina, con una carcasa |
| Resonador de sculk | Fragmentos de amatista, un sensor de sculk, sculk, un circuito y una carcasa |
| Generador de rancho | Oro, un fardo de heno, bobinas, una carcasa y un circuito |
| Molino de la aldea | Tablones, palos, una bobina y una carcasa |
| Mejora de velocidad | Piedra roja y oro alrededor de un circuito |
| Mejora de capacidad | Lapislázuli y hierro alrededor de un circuito |
| Kit de cable | Cuatro lingotes del nivel (o diamantes) y un circuito |

## En el Mercado
El Mercado (`docs/MARKET.md`) puede sacar cada día, entre sus 8 ofertas, alguna de Caritech:

| Oferta | Precio |
|---|---|
| Llave inglesa | 60 |
| 16 cables de cobre | 40 |
| 4 circuitos | 70 |
| 2 carcasas | 60 |
| 4 bobinas | 50 |
| Panel solar | 250 |
| Batería de cobre | 220 |
| Mejora de velocidad | 180 |
| Mejora de capacidad | 140 |
| 2 kits de cable de hierro | 90 |

## Configuración (`config/caricraft.json`, bloque `caritech`)
| Clave | Por defecto | Qué hace |
|---|---|---|
| `solarRate` | 16 | E/t del panel solar a mediodía (el avanzado, ×4) |
| `windRate` | 20 | E/t del aerogenerador a la altura 110 con todo despejado |
| `vibrationPerFrequency` / `vibrationMaxPerSecond` | 30 / 600 | Resonador de sculk |
| `ranchPerPokemon` / `ranchMaxPokemon` / `ranchRadius` | 2 / 16 / 8 | Generador de rancho |
| `millPerWorker` | 16 | E/t por molinero |
| `upgradeMax` / `speedUpgradeBonus` | 4 / 0,5 | Mejoras |

## Código
- `core/energy`: `EnergyTier` (niveles) y `EnergyRules` (generación, mejoras y reparto). Java puro con tests (`EnergyRulesTest`).
- `block`: `CableBlock`, `BatteryBlock`, `GeneratorBlock` y sus variantes (`SolarPanelBlock`, `WindTurbineBlock`, `SculkResonatorBlock`) y `ModBlocks`.
- `block/entity`: `MachineEnergy` (energía con capacidad variable, con transacciones de Fabric), `MachineBlockEntity`, `GeneratorBlockEntity` y uno por generador, `BatteryBlockEntity` y `ModBlockEntities` (que registra su energía en `EnergyStorage.SIDED`).
- `server/caritech/CableNetworks`: redes de cables (se calculan al usarlas y se rehacen si cambia una conexión), su depósito y el reparto cada tick.
- `item`: `WrenchItem`, `UpgradeItem`, `CableKitItem` y `CaritechItems` (pestaña del creativo).
- `integration/cobblemon/CobblemonRanch`: cuenta los Pokémon de los rediles para el generador de rancho.
- Texturas generadas por código con estilo de mod técnico clásico: `python3 tools/caritech_textures.py src/main/resources/assets/caricraft/textures` (el panel solar avanzado sale del normal con marco dorado).
