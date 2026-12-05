# Caritech

Energía para Caricraft: cables, baterías, generadores renovables, generadores pesados, máquinas y hornos por niveles con aspecto de mod técnico clásico (carcasas de metal gris con franjas de color por nivel). Todo es propio: texturas, modelos y código.

**Caritech 6** subió toda la energía: los generadores de antes generan unas **8 veces más**, los cables y las baterías aguantan **4 veces más** y hay dos niveles nuevos (**netherita** y **estelar**), paneles de élite y lunar, tres generadores nuevos (termoeléctrico, turbina hidráulica y dinamo Voltio) y dos **generadores pesados** de multibloque (caldera de vapor y núcleo estelar). Las configuraciones que no se habían tocado se actualizan solas a los números nuevos; lo que el administrador hubiera cambiado se respeta.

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
| Cobre | 512 | 3 algas secas, 3 lingotes de cobre, 3 algas secas |
| Hierro | 2.048 | Igual, con hierro |
| Oro | 8.192 | Igual, con oro |
| Diamante | 32.768 | Igual, con diamantes |
| **Netherita** (nuevo) | 131.072 | 3 algas secas, chatarra de netherita, un circuito avanzado, chatarra de netherita, 3 algas secas. No se quema en la lava |
| **Estelar** (nuevo) | 524.288 | 3 coros reventados, un cristal del End, un circuito avanzado, un cristal del End, 3 coros reventados. Brilla un poco |

- Se conectan solos a otros cables y a cualquier bloque con energía (también de otros mods).
- Los cables unidos forman una **red**: lo que le entra (de generadores u otros mods, y lo que le dan las baterías) se **reparte a partes iguales** entre las máquinas que tocan la red. Si una pide menos de su parte, lo que sobra va a las demás. La red mueve como mucho lo que aguanta **su cable más flojo**.
- **Kits de cable** (hierro, oro, diamante, netherita y estelar): clic derecho sobre un cable de nivel inferior y se mejoran hasta **16 cables unidos** de una vez.
- Clic derecho con la mano vacía en un cable: tamaño de la red, lo que aguanta, cuántas máquinas toca y lo que lleva.

## Baterías
| Batería | Guarda | Entra y sale (E/t) |
|---|---|---|
| Cobre | 400.000 E | 1.024 |
| Hierro | 4.000.000 E | 4.096 |
| Diamante | 40.000.000 E | 65.536 |
| **Netherita** (nuevo) | 400.000.000 E | 262.144 |
| **Estelar** (nuevo) | 4.000.000.000 E | 1.048.576 |

Entran y salen el doble de lo que lleva un cable de su nivel. Las de netherita y estelar necesitan pico de diamante.

Cada una de sus **seis caras** se configura por separado, y se ve en el bloque por el marco de la cara:

| Cara | Marco | Qué hace |
|---|---|---|
| **Entrada** | Azul | Recibe energía de cables, generadores, máquinas y otros mods |
| **Salida** | Naranja | Empuja su energía a lo que tenga al lado: un cable, una máquina, otra batería o un bloque de otro mod |
| **Entrada y salida** | Verde | En una red de cables, **guarda lo que sobra** de los generadores y **da lo que falta** a las máquinas (ver abajo). Fuera de los cables, recibe y empuja a la vez |
| **Nada** | Sin marco | Ni entra ni sale |

- Al ponerla, la cara que mira hacia ti es la salida y las otras cinco son entradas.
- **Clic derecho con la llave inglesa en una cara** la cambia: entrada → salida → entrada y salida → nada → entrada. La barra de acción dice cómo ha quedado.
- Puede tener **varias salidas** a la vez: reparten entre todas el máximo de la tabla (por ejemplo, la de diamante da 65.536 E/t en total, no por cara).
- El **HUD de bloques** dice qué es la cara que miras y cuántas salidas y entradas tiene.
- Las baterías que ya estaban puestas antes de esta versión salen por la cara que antes era su frente y entran por las demás; no hay que hacer nada.

### Baterías en una red de cables
A los cables de Caritech las baterías no les empujan: cada tick la red mira qué papel tiene cada batería según las caras que la tocan y reparte así:

| Caras que tocan la red | Papel | Qué hace |
|---|---|---|
| Solo entradas | **Se carga** | Pide energía como una máquina más |
| Solo salidas | **Da** | Pone lo que les falte a las máquinas y a las baterías que se cargan |
| Entrada y salida (cara verde, o una entrada y una salida en la misma red) | **Depósito** | Guarda lo que sobra de los generadores y da lo que falta |

1. Lo que meten los generadores (y las máquinas de otros mods) va primero a las **máquinas** y a las baterías que **se cargan**.
2. Si no llega, **lo que falta** sale de las baterías que dan y de las de depósito.
3. Si sobra, se lo guardan las baterías de **depósito**.

Una batería de depósito **solo se carga con lo que sobra de los generadores**, nunca con energía de otra batería: no se devuelve su propia energía ni se la pasa a otra batería de depósito. Así puedes poner paneles solares, una batería con una cara verde y las máquinas en la misma red: de día las máquinas van con el sol y la batería guarda lo sobrante; de noche la batería da lo que falta. Todo sin pasar de lo que aguanta el cable más flojo, y cada batería sin pasar de su máximo por tick (por un lado lo que da y por otro lo que guarda).

- Una batería que solo da sí carga a otra que solo se carga (para pasar energía de una red a otra).
- Con cables de **otros mods** la red no es de Caritech y no sabe de papeles: para esos, mejor una cara de entrada y otra de salida por separado, porque una cara verde que da a un cable que le devuelve la energía la movería de ida y vuelta.

## Generadores
Todos guardan lo que generan y lo empujan a los cables y máquinas de alrededor (los normales, hasta 16.384 E/t por lado; los pesados, más). Clic derecho con la mano vacía dice cuánto generan ahora, lo guardado y las mejoras; el **HUD de bloques** lo enseña solo con mirarlos.

| Generador | Genera | Guarda | Cómo |
|---|---|---|---|
| **Panel solar** | Hasta 128 E/t | 50.000 E | De día y viendo el cielo: lo máximo a mediodía y nada de noche. Con lluvia un 30 % y con tormenta un 15 %. Es una losa de células azules |
| **Panel solar avanzado** | Hasta 512 E/t | 200.000 E | Igual, cuatro veces más (marco dorado) |
| **Panel solar de élite** (nuevo) | Hasta 2.048 E/t | 800.000 E | Igual, dieciséis veces más (marco morado de netherita) |
| **Panel lunar** (nuevo) | Hasta 1.024 E/t | 400.000 E | **De noche** y viendo el cielo: lo máximo a medianoche. Según la **fase de la luna**: llena 100 %, gibosa 75 %, cuarto 50 %, creciente o menguante 25 % y nueva 10 %. La lluvia le quita lo mismo que al solar. Su información dice la fase y lo que rinde con ella. Junto con los solares, da energía de día y de noche |
| **Aerogenerador canalizado** | ~160 E/t a la altura 110 (400 desde Y 200) | 200.000 E | Un rotor dentro de un tubo, «como una aspiradora al revés». Más cuanto **más alto** (×0,25 hasta Y 65 y el **máximo, ×2,5, desde Y 200**; con módulos de eficiencia el máximo llega 25 bloques más abajo por módulo) y **más despejado** (aire alrededor). Con lluvia ×1,3 y con tormenta ×1,8. Su información y el HUD dicen la altura, el viento que le llega y desde qué Y capta el máximo. El rotor gira con una textura animada: no gasta FPS |
| **Resonador de sculk** | 240 E por vibración y nivel | 100.000 E | Capta las **vibraciones** de alrededor (8 bloques; hasta 16 con módulos de alcance) como un sensor de sculk: pasos, minar, poner bloques, puertas, mobs, Pokémon… Cuanto más fuerte la vibración (frecuencia 1 a 15), más energía. Tope de 4.800 E por segundo (+50 % por módulo de eficiencia) |
| **Generador de rancho** (CobbleCari) | 16 E/t por Pokémon | 400.000 E | Cuenta los Pokémon de los **ranchos** (bloques redil de Cobblemon) a 8 bloques o menos (hasta 16 con módulos de alcance); los de **tipo eléctrico, el triple**. Hasta 16 Pokémon (4 más por módulo de eficiencia): de 256 a 768 E/t. Sin Cobblemon no genera. **Al volver a casa recupera la energía del tiempo que ha estado parado** (hasta 24 h, ver `docs/RANCH_COLLECTOR.md`) |
| **Molino de la aldea** (Compañía) | 128 E/t por molinero | 200.000 E | Los compañeros con el oficio de **molinero** van al molino de la aldea y giran la manivela. Cuenta hasta 4 por molino (512 E/t). Con buen ánimo, hasta un 25 % más; con mal ánimo, menos |
| **Generador termoeléctrico** (nuevo) | Hasta 4.096 E/t | 2.000.000 E | Genera con la **diferencia de temperatura** de los 26 bloques que lo rodean (también en diagonal). Calor: fuente de lava 4, magma 2, fuego de almas 2, hoguera de almas encendida 2, lava que fluye 1, fuego 1, hoguera encendida 1. Frío: hielo azul 6, hielo compacto 3, fuente de agua 2, nieve en polvo 2, agua que fluye 1, hielo 1, bloque de nieve 1. Rinde según **el que menos tenga** de los dos: con **12 de calor y 12 de frío** (por ejemplo, 3 fuentes de lava y 2 hielos azules) da el máximo; con la mitad de calor, la mitad. No gasta nada. Su información dice el calor, el frío y cuánto hace falta |
| **Turbina hidráulica** (nuevo) | 256 E/t por bloque de cascada | 4.000.000 E | Va **debajo de una cascada**: cuenta los bloques de **agua cayendo** seguidos que tiene encima (la fuente de arriba no cuenta), hasta 32: una cascada de 32 bloques da **8.192 E/t**. No gasta el agua. Su información dice cuántos bloques cuenta |
| **Dinamo Voltio** (nuevo, CobbleCari) | 20 E/t por nivel | 4.000.000 E | Los **Pokémon eléctricos** de los ranchos cercanos (8 bloques; hasta 16 con alcance) generan **según su nivel**: cuentan los **4 de más nivel**, así que cuatro Pokémon de nivel 100 dan **8.000 E/t**. Con **tormenta**, ×1,5. Es el generador para el que cría eléctricos fuertes; el de rancho, para el que tiene muchos Pokémon. Sin Cobblemon no genera |

### Generadores pesados: caldera de vapor y núcleo estelar
Los dos son **multibloques**: un **cubo de 3×3×3** con el **controlador en el centro de una de sus caras** y las otras **26 posiciones** (el centro también) de su **carcasa**. El controlador mira hacia quien lo pone y se ilumina mientras genera; vale cualquier cara del cubo (arriba, abajo o un lado). Hasta que el cubo está completo, su información y el HUD dicen **cuántas carcasas faltan**. Si se rompe una carcasa, se para.

| Generador | Genera | Guarda | Sale por lado | Combustible |
|---|---|---|---|---|
| **Caldera de vapor** | **32.768 E/t** | 16.000.000 E | 262.144 E/t | Cualquier combustible de horno: **256 E por tick de combustible** (un carbón da 409.600 E, unos 12 s de caldera; un bloque de carbón, 4.096.000 E; un cubo de lava, 5.120.000 E). Y **agua**: una **fuente de agua pegada a una cara del cubo** (gratis) o **100 mB por segundo** de un tanque o tubería al lado del controlador (de cualquier mod con fluidos de Fabric) |
| **Núcleo estelar** | **131.072 E/t** | 64.000.000 E | 1.048.576 E/t | **Estrellas del Nether**: cada una da **un día de Minecraft generando** (24.000 ticks, unos 3.145 millones de E). Solo gasta tiempo de la estrella mientras genera: con la batería llena, espera |

- **Combustible:** clic derecho en el controlador con el combustible en la mano lo mete en su hueco (cabe un stack). También entra con **tolvas o tuberías por arriba y por los lados**. Lo que sobra (los **cubos vacíos** de la lava) sale por **abajo** con una tolva o con **clic derecho con la mano vacía**. Al romper el controlador suelta lo que tenga.
- La caldera **solo quema lo que necesita**: con la energía llena no gasta combustible.
- **Módulos:** velocidad (cada uno suma un **12,5 %**, hasta ×1,5), capacidad y eficiencia (la caldera saca un 15 % más de cada combustible por módulo y el núcleo hace durar más cada estrella). La velocidad está recortada para que un núcleo estelar al máximo (196.608 E/t) quepa en un cable estelar.
- **Carcasas** (×4 por receta): las de caldera, de cobre, roca comprimida y una carcasa de máquina; las estelares, de obsidiana y piedra del End comprimidas con chatarra de netherita (necesitan pico de diamante).

### Circuito avanzado
La pieza de lo nuevo: **cuarzo, dos circuitos, dos diamantes y un bloque de piedra roja** (salen 2). Va en los cables, kits y baterías de netherita y estelares, en los paneles de élite y lunar y en los generadores nuevos.

### Qué generador para cada momento
| Etapa | Energía | Ejemplo |
|---|---|---|
| Al empezar | 100–800 E/t | Unos paneles solares, un aerogenerador alto o un molino con molineros |
| Media | 2.000–8.000 E/t | Panel de élite + panel lunar, un termoeléctrico junto a la lava, una turbina bajo una cascada o un dinamo Voltio con eléctricos de nivel alto |
| Avanzada | 32.768 E/t | Una caldera de vapor con una granja de carbón, lava o madera |
| Final | 131.072 E/t | Un núcleo estelar alimentado con estrellas del Nether (Wither) |

### El resonador de sculk
La energía renovable nueva de Caritech, que no está en otros mods: sale de la **vida que hay alrededor**. Un resonador en una granja, un pasillo, una aldea o junto a un rancho recoge energía de lo que pasa. No rompe nada ni necesita combustible. El tope por segundo evita que una granja de pistones lo dispare.

### El molinero
Oficio nuevo de **Caricraft & Compañía**: necesita 10 corazones y un **molino de la aldea** dentro de ella. Cobra como cualquier trabajador (una tarea por cada minuto de manivela) y paga impuestos. Ver `docs/COMPANY.md`.

## Módulos
Los módulos se ponen con **clic derecho** sobre la máquina (hasta 4 de cada tipo) y se recuperan con **Mayús + clic derecho con la llave inglesa** (se desmonta la máquina y vuelve al inventario con sus módulos) o, en los hornos, con el botón **Sacar módulos** de su pantalla. Si la máquina no usa ese módulo, lo dice y no lo gasta.

| Módulo | Generadores | Máquinas y hornos |
|---|---|---|
| **Velocidad** | Captan un **50 % más** cada uno (hasta ×3); los pesados, un 12,5 % (hasta ×1,5) | Trabajan un 50 % más rápido cada uno |
| **Capacidad** | Guardan **una vez más su base** cada uno (hasta ×5); también las baterías | Igual |
| **Eficiencia** (nuevo) | Aprovechan mejor lo que tienen (abajo, uno por uno) | Gastan un **15 % menos** de energía o combustible cada uno (60 % como mucho) |
| **Alcance** (nuevo) | Resonador de sculk, generador de rancho y dinamo Voltio: **2 bloques más** cada uno (16 como mucho) | — |

Lo que hace la eficiencia en cada generador:

| Generador | Con cada módulo de eficiencia |
|---|---|
| Paneles solares | Recupera un 10 % de lo que se pierde al amanecer y al anochecer y un 20 % de lo que quita el mal tiempo. De noche sigue sin generar |
| Panel lunar | Lo mismo de noche (la fase de la luna no cambia) |
| Aerogenerador | Llega al máximo **25 bloques más abajo** (Y 200 → 175 → 150 → 125 → 100) |
| Resonador de sculk | +50 % de tope por segundo |
| Generador de rancho | Cuentan 4 Pokémon más |
| Molino de la aldea | +15 % |
| Termoeléctrico | Llega al máximo con **2 menos** de calor y de frío (12 → 10 → 8 → 6 → 4) |
| Turbina hidráulica | Cuentan **4 bloques más** de cascada (hasta 48: 12.288 E/t) |
| Dinamo Voltio | Cuenta **un Pokémon eléctrico más** (hasta 8) |
| Caldera de vapor | Un 15 % menos de combustible por la misma energía |
| Núcleo estelar | Gasta un 15 % menos de estrella: con 4 módulos, cada una dura 2,5 días |

Quién admite qué: los generadores, velocidad, capacidad y eficiencia (y alcance el resonador, el rancho y el dinamo Voltio); las baterías, solo capacidad; el procesador de menas, el destilador y los hornos, velocidad, capacidad y eficiencia; el terminal del club, capacidad y eficiencia (gasta menos); la acuñadora, velocidad y capacidad (la eficiencia no, para no tocar la economía de Carins).

## Llave inglesa
- **Clic derecho:** en una batería cambia la cara que tocas (entrada, salida o nada); en un aerogenerador lo gira; en lo demás muestra la información.
- **Mayús + clic derecho:** desmonta la máquina o el cable sin perder nada (vuelve con sus módulos; lo que haya dentro de un horno o un procesador cae al suelo).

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
| Módulo de velocidad | Piedra roja y oro alrededor de un circuito |
| Módulo de capacidad | Lapislázuli y hierro alrededor de un circuito |
| Módulo de eficiencia | Piedra roja y lapislázuli alrededor de un circuito |
| Módulo de alcance | Piedra roja y fragmentos de amatista alrededor de un circuito |
| Módulo de fábrica | Hierro, un circuito, dos hornos, una carcasa y una bobina |
| Módulo generador | Hierro, un bloque de piedra roja, dos bobinas, una carcasa y un circuito |
| Kit de horno de cobre / hierro / oro | 8 lingotes del metal alrededor de un circuito |
| Kit de horno de diamante / esmeralda | 4 diamantes o esmeraldas en cruz alrededor de una carcasa |
| Kit de horno de obsidiana | 8 bloques de obsidiana alrededor de una carcasa |
| Kit de horno de netherita | Un lingote de netherita entre dos circuitos, sobre una carcasa |
| Horno Caritech de un nivel | El horno del nivel anterior (o uno normal, para el de cobre) y su kit, sin forma |
| Kit de cable | Cuatro lingotes del nivel (o diamantes) y un circuito |
| Circuito avanzado (×2) | Cuarzo en las esquinas, dos circuitos, dos diamantes y un bloque de piedra roja en el centro |
| Cable de netherita (×8) / estelar (×8) | Ver la tabla de cables |
| Kit de cable de netherita / estelar | Cuatro chatarras de netherita (o cristales del End) en las esquinas y un circuito avanzado en el centro |
| Batería de netherita | Dos baterías de diamante, chatarra de netherita, bloques de piedra roja y un circuito avanzado |
| Batería estelar | Dos baterías de netherita, cristales del End, bloques de piedra roja y una estrella del Nether |
| Panel solar de élite | Cuatro paneles avanzados, dos circuitos avanzados, dos bloques de lapislázuli y una chatarra de netherita |
| Panel lunar | Cristal tintado arriba, bloques de cuarzo y un circuito avanzado en medio, dos paneles avanzados y una carcasa abajo |
| Generador termoeléctrico | Un bloque de magma, un circuito avanzado y hielo compacto arriba, bobinas y una carcasa en medio, hierro abajo |
| Turbina hidráulica | Prismarina y barrotes de hierro arriba, bobinas y un circuito avanzado en medio, bloques de hierro y una carcasa abajo |
| Dinamo Voltio | Oro, un pararrayos, bobinas, un circuito avanzado y un generador de rancho |
| Carcasa de caldera (×4) | Bloques de cobre, roca comprimida y una carcasa de máquina |
| Caldera de vapor | Carcasas de caldera, un alto horno, dos circuitos avanzados, una carcasa de máquina y un caldero |
| Carcasa estelar (×4) | Obsidiana comprimida, piedra del End comprimida y una chatarra de netherita |
| Núcleo estelar | Carcasas estelares, un circuito avanzado, dos cristales del End, una estrella del Nether y una batería de netherita |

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
| Módulo de velocidad | 180 |
| Módulo de capacidad | 140 |
| 2 kits de cable de hierro | 90 |

## Máquinas que gastan energía
| App Acuñadoras | Técnico de Caritech junto a su terminal |
|---|---|
| ![Acuñadoras](img/caritech_acunadoras.png) | ![Técnico](img/caritech_tecnico.png) |

Las tres reciben energía por cualquier lado (cables de Caritech o máquinas de otros mods) y admiten mejoras de velocidad y de capacidad. Clic derecho con la mano vacía: recoger lo hecho o ver su información.

### Acuñadora (Carins pasivos)
- Gasta **512 E/t** (`minterRate`, más con mejoras de velocidad) y acuña **1 Carin por cada 250.000 E** (`minterEnergyPerCarin`). Con energía constante son unos **49 Carins por día** de Minecraft.
- **Tope diario:** cada acuñadora acuña como mucho **60 Carins por día** de Minecraft (`minterDailyCap`, 0 = sin tope). Con módulos de velocidad y los generadores de Caritech 6 sobra energía para acuñar mucho más, y el tope evita que la energía barata rompa la economía de Carins. Al llegar al tope deja de gastar energía hasta el día siguiente; su información dice cuánto lleva hoy.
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

## Caritech 5: hornos por niveles
Hornos al estilo de **Iron Furnaces** (la idea; el arte, los números y el código son propios): se mejoran **sin quitarlos** con kits hechos con una pieza de Caritech y el material del nivel, funden más rápido cada nivel y, con el **módulo de fábrica**, funden **muchas cosas a la vez con energía**.

| Nivel | Ticks por objeto (normal: 200) | Líneas con fábrica | Kit |
|---|---|---|---|
| Cobre | 160 | 3 | 8 lingotes de cobre + circuito (sobre un **horno normal**) |
| Hierro | 120 | 4 | 8 lingotes de hierro + circuito |
| Oro | 80 | 5 | 8 lingotes de oro + circuito |
| Diamante | 50 | 6 | 4 diamantes + carcasa |
| Esmeralda | 35 | 7 | 4 esmeraldas + carcasa |
| Obsidiana | 25 | 7 | 8 **bloques** de obsidiana + carcasa (aguanta explosiones) |
| Netherita | 10 | 8 | lingote de netherita, 2 circuitos y una carcasa (no se quema en la lava) |

### Mejorar un horno
- **Clic derecho con el kit** sobre el horno del nivel anterior (el de cobre, sobre un horno normal de Minecraft). Se cambia en el sitio, mirando hacia el mismo lado y **con todo lo que tenga dentro**: objetos, módulos, energía, progreso y experiencia. Del horno normal se lleva la entrada, el combustible y lo fundido (y te da la experiencia que tenía guardada).
- También en la **mesa de crafteo**: el horno del nivel anterior y su kit, sin forma.
- Si el kit no va con ese horno, lo dice («este kit va sobre un horno de…») y no se gasta.

### Los tres modos (módulo de función)
Solo cabe **un** módulo de función; se pone con clic derecho y se saca con el botón **Sacar módulos** de la pantalla.

| Modo | Cómo funde | Energía |
|---|---|---|
| **Con combustible** (sin módulo) | Un objeto cada vez, como un horno normal pero más rápido. El combustible se gasta al mismo ritmo: **un carbón sigue fundiendo 8 objetos** (20 con 4 módulos de eficiencia) | No usa |
| **Fábrica** | En **varias líneas a la vez** (de 3 a 8 según el nivel). **Reparte sola** la entrada entre las líneas vacías. No usa combustible | **1.000 E por objeto** (5 E por tick de horno normal; 15 % menos por módulo de eficiencia). Le entra hasta 8.192 E/t por cualquier lado |
| **Generador** | No funde: **quema el combustible y da energía** a los cables y máquinas de al lado | **16 E por tick de combustible**: un carbón da **25.600 E** (64.000 con 4 módulos de eficiencia). El nivel y la velocidad lo hacen ir más rápido (cobre 20 E/t … netherita 320 E/t, ×3 con 4 de velocidad) |

Ejemplo: un horno de netherita con fábrica y 4 módulos de velocidad funde **8 objetos cada ~3 ticks** y gasta unos 2.400 E/t (un cable de hierro lleva 2.048 y uno de oro, 8.192).

### Pantalla, tolvas y HUD
- **Clic derecho** (con la mano vacía o con lo que vayas a fundir) abre su pantalla: combustible y llama a la izquierda, las líneas con su flecha de progreso, la energía a la derecha y debajo el modo, la velocidad o la energía y los módulos. Las líneas que no funden ahora se ven oscurecidas: se puede sacar lo que tengan, pero no meter.
- **Tolvas y tuberías:** arriba entran los objetos a fundir; por los lados, el combustible (en modo fábrica, también objetos a fundir); por abajo sale lo fundido (y los cubos vacíos del combustible).
- La **experiencia** se guarda dentro y te la da al sacar lo fundido desde la pantalla (o cae al romperlo).
- El **HUD** dice su energía y su modo («fábrica: 5 de 8 líneas fundiendo», «generador: 80 E/t»). Se enciende (luz y llamas) mientras funde o genera.

## Configuración (`config/caricraft.json`, bloque `caritech`)
| Clave | Por defecto | Qué hace |
|---|---|---|
| `solarRate` | 128 | E/t del panel solar a mediodía (el avanzado, ×4; el de élite, ×16) |
| `lunarRate` | 1.024 | E/t del panel lunar a medianoche con luna llena |
| `windRate` | 160 | E/t del aerogenerador a la altura 110 con todo despejado |
| `vibrationPerFrequency` / `vibrationMaxPerSecond` | 240 / 4.800 | Resonador de sculk |
| `ranchPerPokemon` / `ranchMaxPokemon` / `ranchRadius` | 16 / 16 / 8 | Generador de rancho (el radio también vale para el dinamo Voltio) |
| `millPerWorker` | 128 | E/t por molinero |
| `thermoRate` / `thermoTarget` | 4.096 / 12 | Termoeléctrico: E/t al máximo y calor y frío que hacen falta |
| `hydroPerBlock` / `hydroMaxBlocks` | 256 / 32 | Turbina hidráulica: E/t por bloque de cascada y bloques que cuenta |
| `dynamoPerLevel` / `dynamoMaxPokemon` | 20 / 4 | Dinamo Voltio: E/t por nivel y Pokémon eléctricos que cuentan |
| `boilerRate` / `boilerPerBurnTick` / `boilerWaterPerSecond` | 32.768 / 256 / 100 | Caldera de vapor: E/t, E por tick de combustible y mB de agua por segundo de un tanque (0 = no necesita agua) |
| `starCoreRate` / `starCoreTicksPerStar` | 131.072 / 24.000 | Núcleo estelar: E/t y ticks que da cada estrella del Nether |
| `heavySpeedBonus` | 0,125 | Lo que suma cada módulo de velocidad en la caldera y el núcleo estelar |
| `upgradeMax` / `speedUpgradeBonus` | 4 / 0,5 | Módulos de cada tipo y lo que suma cada módulo de velocidad |
| `efficiencyStep` | 0,15 | Lo que ahorra cada módulo de eficiencia en máquinas y hornos (60 % como mucho) |
| `furnaceEnergyPerItem` | 1.000 | Hornos con fábrica: E por objeto (receta normal de 200 ticks) |
| `furnaceGeneratorPerBurnTick` | 16 | Hornos con módulo generador: E por tick de combustible |
| `enabled` | `true` | Sección Caritech del CariPhone (Infusor mecánico y orbes). Los bloques existen siempre |
| `mechDiamondBlocks` / `mechEmeraldBlocks` | 3 / 3 | Bloques que se entregan para estrenar el Infusor mecánico |
| `orbPrice` / `orbPackPrice` | 20 / 280 | Carins de 1 orbe y de 16 |
| `runePrice` | 150 | Carins de una runa de color |
| `minterRate` / `minterEnergyPerCarin` / `minterMaxDays` / `mintersPerParty` / `minterDailyCap` | 512 / 250.000 / 3 / 2 / 60 | Acuñadora (`minterDailyCap`: Carins por día como mucho, 0 = sin tope) |
| `processorEnergy` / `processorRate` | 1.600 / 64 | Procesador de menas |
| `distillerEnergy` / `distillerRate` | 3.000 / 64 | Destilador de pociones |
| `soulChance` | 0,3 | Probabilidad de que un mob del desafío suelte su alma |
| `totemOrbs1` / `totemOrbs2` | 16 / 32 | Orbes del tótem mecanizado |
| `gigaconstructorTableRange` | 4 | Bloques a los que tiene que estar la mesa de crafteo para abrir el Gigaconstructor |
| `gadgetMaxBlocks` / `gadgetBlocksPerTick` | 1.024 / 128 | Bloques por acción de un gadget y bloques que hace por tick |
| `copyMaxSide` / `copyMaxBlocks` | 32 / 8.192 | Tamaño máximo de lo que se copia |

Los precios de las apps salen en `prices` como el resto: `"mech_infuser": 800`, `"gigaconstructor": 800`.

## Código
- `core/energy`: `EnergyTier` (niveles), `UpgradeKind` (módulos) y `EnergyRules` (generación, módulos, altura del aerogenerador, alcance y reparto). Java puro con tests (`EnergyRulesTest`, `CaritechModulesTest`).
- Caritech 5: `core/caritech` `FurnaceTier`, `FurnaceFunction` y `FurnaceRules` (velocidad, combustible, energía por objeto, generador y reparto entre líneas; tests en `CaritechModulesTest`). `block/CaritechFurnaceBlock`, `block/entity/CaritechFurnaceBlockEntity` (los tres modos, tolvas con `WorldlyContainer`, experiencia), `item/FurnaceKitItem` (mejorar en el sitio), `item/FurnaceModuleItem`, `menu/CaritechFurnaceMenu` y, en el cliente, `client/caritech/CaritechFurnaceScreen`.
- Caras de las baterías: `core/energy/PortMode` (entrada, salida, entrada y salida o nada; Java puro con tests en `PortModeTest`), `block/BatteryPort` (una propiedad del bloque por cara, que pinta el marco con un `multipart`; las texturas verdes salen de `tools/battery_port_textures.py`) y `BatteryBlockEntity` (empuja por cada cara que da con el máximo repartido, salvo a los cables de Caritech; lleva la cuenta de lo que da y guarda por tick y pasa las baterías de antes a las caras nuevas, marca `Ports` en sus datos).
- Reparto con baterías: `core/energy/BatteryFlow` (papel de cada batería en una red y el plan de cada tick; Java puro con tests en `BatteryFlowTest`).
- `block`: `CableBlock`, `BatteryBlock`, `GeneratorBlock` y sus variantes (`SolarPanelBlock`, `WindTurbineBlock`, `SculkResonatorBlock`) y `ModBlocks`.
- `block/entity`: `MachineEnergy` (energía con capacidad variable, con transacciones de Fabric), `MachineBlockEntity`, `GeneratorBlockEntity` y uno por generador, `BatteryBlockEntity` y `ModBlockEntities` (que registra su energía en `EnergyStorage.SIDED`).
- `server/caritech/CableNetworks`: redes de cables (se calculan al usarlas y se rehacen si cambia una conexión), su depósito, las baterías que tocan cada red con su papel y el reparto cada tick con `BatteryFlow`.
- `item`: `WrenchItem`, `UpgradeItem` (un módulo de cualquier tipo), `CableKitItem` y `CaritechItems` (pestaña del creativo).
- `integration/cobblemon/CobblemonRanch`: cuenta los Pokémon de los rediles para el generador de rancho.
- Recolector del rancho (en la pestaña de Caritech, vínculo con la llave inglesa): ver `docs/RANCH_COLLECTOR.md`.
- `core/mech`: `MechKind` (tipos), `MechStat` (estadísticas, valores y topes), `MechRarity`, `MechRules` (costes, rarezas, tiradas, elegir y devolver), `MechData` (lo guardado en la herramienta) y `MechRunes`. Java puro con tests (`MechRulesTest`).
- `server/caritech/MechInfuser` (la app: estreno, orbes, infusiones, runas y desmontar), `MechItems` (datos en la herramienta) y `MechCombat` (atributos y efectos en partida). Mixins: `LivingEntityMechMixin` (crítico, flechas, desafío y perforación), `EnchantmentHelperMechMixin` (durabilidad y flechas) e `ItemStackRuneMixin` (color del nombre).
- Cliente: `CaritechPages` (Infusor mecánico y Acuñadoras) y `MechTooltip` (descripción de la herramienta y del tótem).
- Máquinas que gastan energía: `WorkerBlock` y `WorkerBlockEntity` (base), `MinterBlockEntity`, `OreProcessorBlockEntity` y `PotionDistillerBlockEntity` (inventario para tolvas con `WorldlyContainer`; agua con `FluidStorage.SIDED`). `server/caritech/Minters` (app Acuñadoras) y `CaritechTrade` (venta por Carins).
- `core/caritech`: `MinterRules`, `Concentrate` y `SoulType`, con tests (`CaritechMachinesTest`).
- `entity/CaritechVillagers`: punto de interés del Terminal Caritech y oficio del Técnico con sus comercios (Fabric `PointOfInterestHelper` y `TradeOfferHelper`).
- Caritech 4: `core/gadget` (Java puro con tests en `GadgetShapesTest`): `GadgetKind`, `GadgetMode`, `GadgetSettings`, `GadgetShapes` (la forma de cada modo, la misma para el servidor y la vista previa), `GadgetRules` (energía, materiales, giro y tamaños), `Template` y `GigaRecipes`. `item`: `GadgetItem`, `GadgetData` (lo guardado en el gadget), `BatteryPackItem` y `BatteryBlockItem` (batería con energía). `menu`: `GigaconstructorMenu`, `BatteryPackMenu` y `ModMenus`. `server/gadget`: `GadgetService` (usar, obras por ticks, deshacer y protecciones), `GadgetEnergy`, `TemplateStore` (plantillas en el mundo), `Gigaconstructor` (abrir) y `BatteryPackCharger`. Cliente `client/caritech`: `GigaconstructorScreen`, `BatteryPackScreen`, `GadgetScreen` y `GadgetPreview`.
- Texturas generadas por código con estilo de mod técnico clásico: `python3 tools/caritech_textures.py src/main/resources/assets/caricraft/textures` (el panel solar avanzado sale del normal con marco dorado).
- Caritech 6: `core/energy` `EnergyTier` (niveles de netherita y estelar), `EnergyRules` (panel lunar y fases de la luna, termoeléctrico, turbina, dinamo, caldera, núcleo estelar y velocidad de los pesados), `HeatSource` (calor y frío de cada bloque) y `CubeStructure` (el cubo de 3×3×3, Java puro), con tests en `EnergyRulesTest`. `core/caritech/MinterRules` (tope diario, tests en `CaritechMachinesTest`). `block/entity`: `SolarPanelBlockEntity` (solar, avanzado, de élite y lunar), `ThermoGeneratorBlockEntity`, `HydroTurbineBlockEntity`, `VoltDynamoBlockEntity`, `StructureGeneratorBlockEntity` (base de los multibloques: cubo, hueco de combustible con `WorldlyContainer`, luz), `SteamBoilerBlockEntity` (agua de una fuente o de `FluidStorage.SIDED`) y `StellarCoreBlockEntity`; `block/StructureGeneratorBlock` y `block/CasingBlock`. `server/caritech/RanchProbe.electricLevels` y `integration/cobblemon/CobblemonRanch` (niveles de los eléctricos de los rediles). La configuración pasa a la versión 5 (`CaricraftConfig.migrateCaritech6`: sube los números que seguían por defecto). Texturas: `python3 tools/caritech6_textures.py src/main/resources/assets/caricraft/textures`.
