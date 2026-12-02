# Caritech

Energía para Caricraft: cables, baterías y generadores renovables con aspecto de mod técnico clásico (carcasas de metal gris con franjas de color por nivel). Todo es propio: texturas, modelos y código.

![Caritech](img/caritech.png)

## Compatible con los mods de energía
Caritech usa **Team Reborn Energy**, la API de energía común de Fabric que usan Oritech y Tech Reborn. La unidad es la **E**, la misma que usan ellos.
- Sus cables llevan energía a las máquinas de esos mods, y sus generadores y baterías se pueden conectar a ellos.
- Una máquina de otro mod puede meter energía en un cable de Caritech o sacarla de un generador o de la salida de una batería.
- La librería va **dentro del JAR** de Caricraft (MIT): no hay que instalar nada aparte. Si Oritech trae la misma, Fabric carga una sola copia (ver `docs/DEPENDENCIES.md`).

Sin clic: el **HUD de bloques** (arriba en el centro, se apaga en Ajustes del CariPhone) enseña al mirarlos lo que genera un generador, la energía que pasa por una red de cables y la que guarda una batería o una máquina, también de otros mods (ver `docs/HUD.md`).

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

## Máquinas que gastan energía
| App Acuñadoras | Técnico de Caritech junto a su terminal |
|---|---|
| ![Acuñadoras](img/caritech_acunadoras.png) | ![Técnico](img/caritech_tecnico.png) |

Las tres reciben energía por cualquier lado (cables de Caritech o máquinas de otros mods) y admiten mejoras de velocidad y de capacidad. Clic derecho con la mano vacía: recoger lo hecho o ver su información.

### Acuñadora (Carins pasivos)
- Gasta **512 E/t** (`minterRate`, más con mejoras de velocidad) y acuña **1 Carin por cada 250.000 E** (`minterEnergyPerCarin`). Con energía constante son unos **49 Carins por día** de Minecraft.
- Acuña siempre que tenga energía, pero **lo acuñado solo se recoge de noche** (de 13.000 a 23.000 ticks del día). Si no se recoge, se acumula hasta **3 días** de acuñado (`minterMaxDays`); con el tope lleno deja de gastar energía.
- **La luna cuenta:** con luna llena acuña ×1,5 y con luna nueva ×0,5.
- Es del dúo de quien la pone. Cada dúo puede tener **2** (`mintersPerParty`): la tercera no se puede poner y vuelve al inventario.
- Se recoge con clic derecho (de noche) o desde la app **Acuñadoras** de la sección Caritech del CariPhone, que lista las del dúo con lo que llevan dentro. Los Carins van al monedero del dúo y salen en el historial.
- Receta: bloques de oro, circuitos, diamantes y una carcasa.

### Procesador de menas y Técnico de Caritech
- El **procesador de menas** convierte con energía (1.600 E cada una, a 64 E/t) las menas en **concentrados**: una mena entera (toque de seda) da **2** y un mineral en bruto, **1**. Vale cualquier mena de la etiqueta común `c:ores/*` (también las de otros mods) y los minerales `c:raw_materials/*`.
- Concentrados: carbón, cobre, hierro, oro, lapislázuli, redstone, cuarzo, esmeralda, diamante y netherita (de los escombros ancestrales).
- Entra por arriba y por los lados y sale por abajo: funciona con **tolvas y tuberías**. También se mete con clic derecho y se recoge con la mano vacía.
- El **Terminal Caritech** es un puesto de trabajo: un aldeano sin oficio que lo encuentra se hace **Técnico de Caritech** (con su ropa: gafas y delantal turquesa).
  - **Por esmeraldas:** comercio normal de aldeano. Nivel 1 carbón, cobre e hierro; 2 oro, lapislázuli y redstone; 3 cuarzo y esmeralda; 4 diamante; 5 netherita.
  - **Por Carins:** clic derecho en el terminal con concentrados en la mano (o con la mano vacía para venderlos todos), con un técnico a 6 bloques o menos. Se paga **al cambio de la Tienda Élite** (1 esmeralda = 8 Carins) y cuenta en el **mismo tope diario** que el cambio de monedas (600 Carins).

| Concentrado | Por esmeraldas | Carins por unidad |
|---|---|---|
| Carbón | 6 por 1 | 1,3 |
| Cobre | 4 por 1 | 2 |
| Hierro, lapislázuli, cuarzo | 2 por 1 | 4 |
| Redstone | 3 por 1 | 2,7 |
| Oro, esmeralda | 1 por 1 | 8 |
| Diamante | 1 por 4 | 32 |
| Netherita | 1 por 10 | 80 |

### Destilador de pociones
- Hace **pociones arrojadizas** con energía (3.000 E cada una, a 64 E/t), **solo cristal** (el bloque, no frascos: 1 por poción), **agua** y **almas de mob**.
- El agua sale de una **fuente** al lado (no se gasta), de un **caldero con agua** (baja un nivel por poción) o de cualquier **tanque o tubería de fluidos** de la API de Fabric, como los de Oritech (250 mB por poción).
- **3 almas** del mismo tipo dan la poción normal; **6**, la larga; **9**, la de nivel II (si no existe, la mejor que haya).
- Las **almas** las sueltan los mobs de las noches de desafío al morir: un 30 % de las veces (`soulChance`) y siempre los élites y los jefes. Si desaparecen al amanecer, no sueltan nada.

| Alma | Poción |
|---|---|
| Zombi | Fuerza (larga y II) |
| Momia | Resistencia al fuego (larga) |
| Ahogado | Respiración acuática (larga) |
| Esqueleto | Velocidad (larga y II) |
| Esqueleto glacial | Lentitud (larga y II) |
| Araña | Visión nocturna (larga) |
| Araña de cueva | Veneno (larga y II) |
| Bruja | Curación (II) |
| Slime | Salto (larga y II) |
| Enderman | Invisibilidad (larga) |

- Cristal y almas entran por arriba o los lados; las pociones (hasta 4 dentro) salen por abajo.

### Tótem mecanizado
En el Infusor mecánico, un **tótem de inmortalidad** se mecaniza dos veces: **16 orbes** para el nivel I y **32** para el II (`totemOrbs1`, `totemOrbs2`). Sigue funcionando como tótem. El de nivel II es el que **revive a los aldeanos de la Compañía** desde su lápida (ver `docs/COMPANY.md`).

## Infusor mecánico (sección Caritech del CariPhone)
El CariPhone tiene una sección nueva en el inicio, **Caritech**, que sale si `caritech.enabled` está activado (lo está por defecto). Su primera app es el **Infusor mecánico**: mecaniza herramientas y armaduras con **orbes mecánicos**, al estilo de las mejoras de Brotato.

| Estreno con materiales | Las 3 opciones de una infusión | Herramienta mecanizada |
|---|---|---|
| ![Estreno](img/infusor_mecanico_materiales.png) | ![Opciones](img/infusor_mecanico_opciones.png) | ![Detalle](img/infusor_mecanico_detalle.png) |

### Comprarlo (dos pasos)
1. En la Tienda del CariPhone se paga la app: **800 Carins** (para el dúo).
2. Al abrirla pide **3 bloques de diamante y 3 de esmeralda** (`mechDiamondBlocks`, `mechEmeraldBlocks`). Con «Entregar los materiales» el servidor los comprueba y los quita del inventario de quien pulsa. Desde ese momento el dúo entero puede usarla.

### Orbes mecánicos
- Se compran en la propia app: **1 por 20 Carins** o **16 por 280** (`orbPrice`, `orbPackPrice`). Van al inventario (si no caben, caen al suelo).
- Solo existen con Caritech activado. Son un objeto normal: se pueden guardar, dar o tirar.

### Mecanizar
- Valen **espadas, hachas, picos, palas, azadas, arcos, ballestas, tridentes y mazas**, y las **armaduras**: **cascos, petos, grebas y botas**. También valen los de otros mods que se llamen `*_sword`, `*_pickaxe`, `*_chestplate`, `*_boots`… La app ve el inventario, la armadura puesta y la mano izquierda.
- Cada jugador puede tener **una herramienta mecanizada de cada tipo**: una espada, un pico, un arco… Si intentas mecanizar otra del mismo tipo, sale bloqueada hasta que desmontes la anterior (o liberes su hueco si la perdiste; eso no devuelve orbes).
- **Infusión:** pagas los orbes del siguiente nivel y salen **3 estadísticas al azar** del tipo de la herramienta, cada una con su **rareza**. Eliges una y sube un nivel, **hasta el 20**. Lo pagado no se pierde si cierras la app: las opciones se quedan guardadas en la herramienta hasta que elijas.
- **Volver a tirar** cuesta 1 orbe la primera vez y uno más cada vez dentro de la misma infusión.
- **Coste:** `2 + nivel + nivel²/10` orbes: 3 para el nivel 1, 22 para el 10 y 62 para el 20. Del 1 al 10 son 109 orbes (unos 2.200 Carins) y del 1 al 20, unos 530.

| Rareza | Color | Probabilidad en el nivel 1 | En el 10 | En el 20 |
|---|---|---|---|---|
| Común | gris | 83,5 % | 53,6 % | 15 % |
| Rara | azul | 16,5 % | 30 % | 40 % |
| Épica | morado | — | 15 % | 30 % |
| Legendaria | rojo | — | 1,4 % | 15 % |

### Estadísticas
| Estadística | Común / rara / épica / legendaria | Tope | Herramientas |
|---|---|---|---|
| Daño | +0,5 / +1 / +1,5 / +2,5 | +12 | cuerpo a cuerpo |
| Velocidad de ataque | +3 / 5 / 8 / 12 % | +60 % | cuerpo a cuerpo |
| Alcance | +0,1 / 0,2 / 0,3 / 0,5 bloques | +2 | cuerpo a cuerpo |
| Robo de vida | 1 / 2 / 3 / 5 % del daño | 20 % | cuerpo a cuerpo |
| Perforación de armadura | 3 / 5 / 8 / 12 % | 60 % | armas (también arco y ballesta) |
| Golpe crítico (×1,5) | 2 / 4 / 6 / 9 % | 50 % | armas |
| Daño a los mobs del desafío | +4 / 7 / 10 / 15 % | +100 % | armas |
| Daño de flecha | +5 / 8 / 12 / 18 % | +100 % | arco, ballesta y tridente |
| No gastar flecha | 5 / 10 / 15 / 25 % | 75 % | arco, ballesta y tridente |
| Velocidad de minado | +2 / 4 / 6 / 10 | +40 | pico, pala, azada y hacha |
| Alcance con bloques | +0,25 / 0,5 / 0,75 / 1 | +3 | herramientas |
| Experiencia extra en menas | 5 / 8 / 12 / 18 % | 100 % | herramientas |
| Suerte | +0,25 / 0,5 / 1 / 1,5 | +5 | herramientas |
| No gastar durabilidad | 5 / 8 / 12 / 18 % | 75 % | todas (también armaduras) |

**Armaduras** (cuentan mientras se llevan **puestas**; el tope es por pieza):

| Estadística | Común / rara / épica / legendaria | Tope por pieza | Piezas |
|---|---|---|---|
| Armadura | +0,5 / +0,75 / +1 / +1,5 | +3 | todas |
| Dureza | +0,25 / 0,5 / 0,75 / 1 | +2 | todas |
| Vida máxima | +0,5 / 1 / 1,5 / 2 (2 = un corazón) | +4 | todas |
| Resistencia al empuje | 2 / 4 / 6 / 8 % | 25 % | todas |
| Menos daño de los mobs del desafío | 1 / 2 / 3 / 5 % | 15 % (**50 % el conjunto**) | todas |
| Reflejo del daño cuerpo a cuerpo al atacante | 1 / 2 / 3 / 5 % | 15 % (**40 % el conjunto**) | todas |
| Velocidad al andar | +2 / 3 / 5 / 7 % | +30 % | solo botas |

- Cada jugador puede tener **una pieza mecanizada de cada tipo**: un casco, un peto, unas grebas y unas botas.
- Las cuatro piezas suman. La defensa contra el desafío y el reflejo tienen además un **tope para el conjunto** (50 % y 40 %), para que no se pueda llegar a ser inmune.
- El reflejo es como Espinas: solo contra golpes cuerpo a cuerpo y sin reflejar otro reflejo.

![Peto de diamante mecanizado](img/infusor_mecanico_armadura.png)

- Una estadística que ya está en su tope no vuelve a salir.
- Daño, velocidad, alcance, velocidad de minado, alcance con bloques y suerte son **atributos de Minecraft**: se ponen al jugador mientras lleva la herramienta en la mano principal (se ven con `/attribute`). Los de armadura (armadura, dureza, vida máxima, resistencia al empuje y velocidad) se ponen mientras la pieza está puesta; una armadura en la mano no cuenta. El resto lo calcula el servidor al golpear, al disparar, al gastar durabilidad y al romper menas.
- La mecanización va guardada **en la propia herramienta** y se ve en su descripción (nivel y estadísticas con el color de su rareza). Pasar de diamante a netherita en la mesa de herrería **la conserva**.

### Desmontar
- Desde la app, con dos toques: la herramienta queda como nueva, recuperas **la mitad de los orbes gastados** (infusiones y tiradas) y el hueco de su tipo queda libre. Así puedes pasar de una espada de hierro a una de netherita.

### Runas de color
- **150 Carins** (`runePrice`): roja, naranja, dorada, verde, cian, azul, morada, rosa o blanca. El nombre de la herramienta sale de ese color (también con nombre puesto en el yunque) y al golpear suelta partículas de ese color. Quitarla es gratis y la runa se queda aunque desmontes la herramienta.
- El brillo de encantamiento no se tiñe: cambiarlo exige tocar el renderizado del juego.

## Caritech 4: Gigaconstructor, gadgets y portabaterías
Herramientas de construcción a lo grande, al estilo de Building Gadgets 2 pero con **código propio** (Building Gadgets 2 es MIT, pero solo existe para NeoForge y otra versión de Minecraft; aquí no se copia nada suyo). Los gadgets son de **nivel único**: no hay versiones mejores ni peores.

### App Gigaconstructor (sección Caritech, 800 Carins)
- Se abre desde el CariPhone **con una mesa de crafteo a 4 bloques o menos** (`gigaconstructorTableRange`). Es un menú con huecos, no una pantalla del teléfono.
- **Fabricar**: los cuatro gadgets y el portabaterías, con lo que llevas en el inventario. Cada ingrediente sale en verde si lo tienes y en rojo si te falta.
- **Hueco de descargar**: saca la energía de lo que pongas (una batería de Caritech, un objeto de Oritech o de cualquier mod con Team Reborn Energy) y la guarda en el Gigaconstructor.
- **Hueco de cargar**: mete esa energía en lo que pongas (un gadget, por ejemplo).
- La energía guardada es **de cada jugador** (hasta 2.000.000 E) y se conserva al cerrar y entre sesiones. Pasan 16.384 E por tick en cada hueco.

| Receta | Ingredientes |
|---|---|
| Gadget de construcción | 2 circuitos, 1 bobina de cobre, 6 lingotes de hierro, 8 de redstone |
| Gadget de intercambio | 2 circuitos, 1 bobina, 6 lingotes de hierro, 1 diamante |
| Gadget de destrucción | 2 circuitos, 1 bobina, 6 lingotes de hierro, 1 pico de hierro |
| Gadget de copiar y pegar | 3 circuitos, 1 bobina, 4 lingotes de oro, 1 diamante |
| Portabaterías | 2 bobinas, 4 lingotes de hierro, 2 de cuero, 1 cofre |

### Cómo se usan
- **Clic derecho en un bloque**: actuar. Llegan hasta **32 bloques**: actúan sobre el bloque al que miras aunque esté lejos (el rayo lo traza el servidor).
- **Mayús + clic derecho en un bloque**: elegir el material (construcción e intercambio) o marcar la segunda esquina (copiar).
- **Mayús + clic derecho al aire**: pantalla de ajustes con el modo, el alcance, la caja, el giro, **deshacer** y la lista de materiales.
- Al llevar un gadget en la mano se ve una **vista previa** con los recuadros de los bloques que va a tocar (la misma forma que calcula el servidor).
- Guardan 500.000 E y gastan **por bloque**: construir 100, intercambiar 150, destruir 75, copiar 5 y pegar 100. Primero gastan la suya y, si no llega, la de los **portabaterías** del inventario. Si no llega para todo, hacen lo que se pueda pagar. En creativo no gastan nada.
- Los bloques salen **del inventario** (en creativo, no). Una losa doble gasta 2 losas; la mitad de arriba de una puerta o de una planta alta y el cabecero de la cama no gastan nada, pero solo se ponen junto a su otra mitad.
- Las obras grandes se hacen poco a poco (128 bloques por tick, `gadgetBlocksPerTick`) para no dar tirones, con un tope de 1.024 bloques por acción (`gadgetMaxBlocks`).
- **Deshacer** (la última obra de cada jugador, mientras sigas conectado y en la misma dimensión): quita lo puesto y te devuelve los bloques, vuelve a poner lo que se cambió (si aún tienes lo que te devolvió) o lo que se destruyó. Solo deshace los bloques que siguen como se dejaron.

### Los cuatro gadgets
| Gadget | Modos |
|---|---|
| **Construcción** | Hacia mí (columna hasta donde estás), columna vertical, fila horizontal, muro vertical, suelo, escalera, rejilla y superficie |
| **Intercambio** | Superficie, columna vertical, fila horizontal y rejilla. Cambia bloques por el material elegido y **te devuelve lo que quita** (lo mismo que soltaría picado con toque de seda) |
| **Destrucción** | Caja de ancho, alto y fondo configurables (hasta 15 × 15 × 16) hacia dentro desde la cara pulsada. **No suelta nada** (por eso se puede deshacer) |
| **Copiar y pegar** | Copiar: clic derecho marca la primera esquina y Mayús + clic la segunda; al tener las dos se copia (hasta **32 bloques de lado** y 8.192 bloques). Pegar: clic derecho pega la plantilla centrada encima del bloque pulsado, con el **giro** que elijas (0°, 90°, 180° o 270°) |

- **Alcance** de 1 a 15 en construcción e intercambio. **Superficie**: solo donde el bloque de detrás es igual al pulsado (con «difuso», cualquiera) y, con «conectada», solo lo que esté unido al bloque pulsado.
- **La plantilla se queda guardada en el gadget** (el gadget lleva solo su número; los bloques se guardan en el mundo, en `caricraft_templates/`, para que el inventario no pese). Al copiar otra o borrarla, el archivo de la anterior se borra. En la pantalla de ajustes sale la **lista de materiales** con lo que tienes y **lo que te falta** (primero lo que falta). Al pegar, lo que no tengas se queda sin poner y el aviso dice cuántos.
- No copian fluidos ni bloques que no tienen objeto (portales, fuego, cabezas de pistón…): esos no se podrían pegar sin pagar. Los bloques con datos (cofres, hornos, carteles…) se copian como bloque vacío y nunca se quitan ni se cambian.
- Las capas de nieve, velas, pepinos de mar, huevos de tortuga y pétalos gastan uno por unidad.

### Protecciones (lo decide el servidor)
- Nada en modo aventura ni espectador; en las zonas que el jugador no puede tocar (protección del spawn, límites del mundo, trozos sin cargar) no hace nada.
- Para quitar, cambiar **y poner** bloques pasa por el evento de romper bloques de Fabric (`PlayerBlockBreakEvents.BEFORE`), el que usan los mods de proteger terreno: si lo prohíben, ese bloque se salta.
- No toca bloques irrompibles (roca madre, portales…) ni bloques con datos. El intercambiador tampoco toca puertas, camas ni plantas de dos bloques (rompería la otra mitad).
- Para poner hace falta que el sitio esté libre, que el bloque pueda estar ahí y que no haya ninguna criatura en medio.
- Un gadget trabajando no acepta otra orden hasta acabar.

### Portabaterías
- Se lleva en el inventario con **hasta 4 baterías de Caritech** dentro (una por hueco). Clic derecho lo abre; mientras está abierto no se puede mover de su hueco.
- Los gadgets gastan de él cuando se quedan sin energía propia.
- Con **«cargar el inventario»** encendido (Mayús + clic derecho, o el botón del menú) recarga **cada tick** (hasta lo que acepte cada objeto) los objetos con energía que llevas: los gadgets y los de otros mods con Team Reborn Energy, como los de **Oritech**. No carga baterías sueltas ni otros portabaterías.

### Las baterías guardan su energía
Desde Caritech 4, una batería rota con el pico o desmontada con la llave **conserva la energía** que tenía (sale en su descripción y en la barra del objeto) y la recupera al ponerla. Así se pueden llevar a los portabaterías o al Gigaconstructor.

![Gigaconstructor](img/gigaconstructor.png)

## Configuración (`config/caricraft.json`, bloque `caritech`)
| Clave | Por defecto | Qué hace |
|---|---|---|
| `solarRate` | 16 | E/t del panel solar a mediodía (el avanzado, ×4) |
| `windRate` | 20 | E/t del aerogenerador a la altura 110 con todo despejado |
| `vibrationPerFrequency` / `vibrationMaxPerSecond` | 30 / 600 | Resonador de sculk |
| `ranchPerPokemon` / `ranchMaxPokemon` / `ranchRadius` | 2 / 16 / 8 | Generador de rancho |
| `millPerWorker` | 16 | E/t por molinero |
| `upgradeMax` / `speedUpgradeBonus` | 4 / 0,5 | Mejoras |
| `enabled` | `true` | Sección Caritech del CariPhone (Infusor mecánico y orbes). Los bloques existen siempre |
| `mechDiamondBlocks` / `mechEmeraldBlocks` | 3 / 3 | Bloques que se entregan para estrenar el Infusor mecánico |
| `orbPrice` / `orbPackPrice` | 20 / 280 | Carins de 1 orbe y de 16 |
| `runePrice` | 150 | Carins de una runa de color |
| `minterRate` / `minterEnergyPerCarin` / `minterMaxDays` / `mintersPerParty` | 512 / 250.000 / 3 / 2 | Acuñadora |
| `processorEnergy` / `processorRate` | 1.600 / 64 | Procesador de menas |
| `distillerEnergy` / `distillerRate` | 3.000 / 64 | Destilador de pociones |
| `soulChance` | 0,3 | Probabilidad de que un mob del desafío suelte su alma |
| `totemOrbs1` / `totemOrbs2` | 16 / 32 | Orbes del tótem mecanizado |
| `gigaconstructorTableRange` | 4 | Bloques a los que tiene que estar la mesa de crafteo para abrir el Gigaconstructor |
| `gadgetMaxBlocks` / `gadgetBlocksPerTick` | 1.024 / 128 | Bloques por acción de un gadget y bloques que hace por tick |
| `copyMaxSide` / `copyMaxBlocks` | 32 / 8.192 | Tamaño máximo de lo que se copia |

Los precios de las apps salen en `prices` como el resto: `"mech_infuser": 800`, `"gigaconstructor": 800`.

## Código
- `core/energy`: `EnergyTier` (niveles) y `EnergyRules` (generación, mejoras y reparto). Java puro con tests (`EnergyRulesTest`).
- `block`: `CableBlock`, `BatteryBlock`, `GeneratorBlock` y sus variantes (`SolarPanelBlock`, `WindTurbineBlock`, `SculkResonatorBlock`) y `ModBlocks`.
- `block/entity`: `MachineEnergy` (energía con capacidad variable, con transacciones de Fabric), `MachineBlockEntity`, `GeneratorBlockEntity` y uno por generador, `BatteryBlockEntity` y `ModBlockEntities` (que registra su energía en `EnergyStorage.SIDED`).
- `server/caritech/CableNetworks`: redes de cables (se calculan al usarlas y se rehacen si cambia una conexión), su depósito y el reparto cada tick.
- `item`: `WrenchItem`, `UpgradeItem`, `CableKitItem` y `CaritechItems` (pestaña del creativo).
- `integration/cobblemon/CobblemonRanch`: cuenta los Pokémon de los rediles para el generador de rancho.
- `core/mech`: `MechKind` (tipos), `MechStat` (estadísticas, valores y topes), `MechRarity`, `MechRules` (costes, rarezas, tiradas, elegir y devolver), `MechData` (lo guardado en la herramienta) y `MechRunes`. Java puro con tests (`MechRulesTest`).
- `server/caritech/MechInfuser` (la app: estreno, orbes, infusiones, runas y desmontar), `MechItems` (datos en la herramienta) y `MechCombat` (atributos y efectos en partida). Mixins: `LivingEntityMechMixin` (crítico, flechas, desafío y perforación), `EnchantmentHelperMechMixin` (durabilidad y flechas) e `ItemStackRuneMixin` (color del nombre).
- Cliente: `CaritechPages` (Infusor mecánico y Acuñadoras) y `MechTooltip` (descripción de la herramienta y del tótem).
- Máquinas que gastan energía: `WorkerBlock` y `WorkerBlockEntity` (base), `MinterBlockEntity`, `OreProcessorBlockEntity` y `PotionDistillerBlockEntity` (inventario para tolvas con `WorldlyContainer`; agua con `FluidStorage.SIDED`). `server/caritech/Minters` (app Acuñadoras) y `CaritechTrade` (venta por Carins).
- `core/caritech`: `MinterRules`, `Concentrate` y `SoulType`, con tests (`CaritechMachinesTest`).
- `entity/CaritechVillagers`: punto de interés del Terminal Caritech y oficio del Técnico con sus comercios (Fabric `PointOfInterestHelper` y `TradeOfferHelper`).
- Caritech 4: `core/gadget` (Java puro con tests en `GadgetShapesTest`): `GadgetKind`, `GadgetMode`, `GadgetSettings`, `GadgetShapes` (la forma de cada modo, la misma para el servidor y la vista previa), `GadgetRules` (energía, materiales, giro y tamaños), `Template` y `GigaRecipes`. `item`: `GadgetItem`, `GadgetData` (lo guardado en el gadget), `BatteryPackItem` y `BatteryBlockItem` (batería con energía). `menu`: `GigaconstructorMenu`, `BatteryPackMenu` y `ModMenus`. `server/gadget`: `GadgetService` (usar, obras por ticks, deshacer y protecciones), `GadgetEnergy`, `TemplateStore` (plantillas en el mundo), `Gigaconstructor` (abrir) y `BatteryPackCharger`. Cliente `client/caritech`: `GigaconstructorScreen`, `BatteryPackScreen`, `GadgetScreen` y `GadgetPreview`.
- Texturas generadas por código con estilo de mod técnico clásico: `python3 tools/caritech_textures.py src/main/resources/assets/caricraft/textures` (el panel solar avanzado sale del normal con marco dorado).
