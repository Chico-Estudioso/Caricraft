# Changelog

## Unreleased
**Protocolo 44**: hay que actualizar el servidor y todos los clientes a la vez.

**Ranchos en el CobbleCentro** (ver «Ranchos» en `docs/COBBLEVERSE.md`)
- Nueva pestaña **Ranchos**: vincula hasta 8 pastos mirándolos y sigue desde el CariPhone sus Pokémon y su estado (criando, lleno, parado, descargado).
- Con **Cobbreeding**: cuántos huevos hay, **cuánto falta para el siguiente** (cuenta atrás en directo) y, con los huevos sin cifrar, sus datos (naturaleza, habilidad, IV, variocolor, eclosión).
- Sacar un huevo al inventario o tirarlo desde el teléfono. Los Pokémon del rancho no se tocan.
- Los ranchos lejanos se ven igual: los de esta sesión con su reloj aproximado y, tras reiniciar, sus huevos leídos del disco.

**Recogebonguris** (ver «Recogebonguris» en `docs/COBBLEVERSE.md`)
- Herramienta nueva: clic derecho en un bonguri o en las hojas de su árbol y coge al inventario **todos los bonguris maduros hasta a 6 bloques** (máx. 64 por clic); agachado, solo ese.
- Recuadra antes en naranja los que va a coger. 512 usos (uno por bonguri), se repara con hierro y admite Irrompibilidad y Reparación.
- Receta con tijeras, 2 lingotes de hierro y 2 palos (solo con Cobblemon).

**Planificador de construcciones de la aldea** (ver «Planificador» en `docs/COMPANY.md`)
- Nueva pestaña **Obras** en la app Aldea (la misma que **Edificios** en Cari & Company; también antes de inaugurarla): eliges el tipo y ves **lo que pide, cuánto hay de cada cosa y dónde está lo más cercano** («a 5 m al NE ↑2»), en vivo.
- En el mundo se ve **la zona** y **los bloques que cuentan**, cada requisito con su color y **a través de las paredes**; con el CariPhone cerrado, una lista corta arriba a la izquierda.
- El centro va contigo hasta que lo **fijas**; con el centro fijado se **declara desde cualquier sitio** mientras la zona esté cargada. Avisa si sustituiría a otra del mismo tipo.
- **Ver** una construcción declarada enseña su zona y su lista; **Comprobar** la vuelve a mirar al momento (para arreglar las que están en ruinas sin esperar al día siguiente).
- **Máximo de capacidad por tamaño**: granja 80 de cultivo, bonguriera 8 árboles de bonguri y guardería 2 rediles por tamaño. Lo que sobra sale en naranja y no cuenta: el vecino trabaja solo en lo más cercano al centro hasta que la amplíes. La bonguriera mide ahora su capacidad en **árboles** (antes en bonguris).

**Ascensor** (ver `docs/ELEVATOR.md`)
- **Salta** encima para subir al siguiente ascensor del mismo color que haya arriba (manteniendo el salto sigue subiendo); **agáchate** para bajar al de abajo. Puede haber suelos en medio; el destino necesita dos bloques libres encima.
- Hasta **32 bloques** entre ascensores (`elevator.range` en la configuración).
- **16 colores**: clic derecho con un tinte para cambiarlo; solo conecta con los de su color. Conserva el color al romperlo.
- Receta: 8 de lana alrededor de una perla de ender.

**Cinturón de herramientas** (ver `docs/TOOL_BELT.md`)
- **Cinturón de 2 a 9 huecos** para herramientas y todo lo que no se apila, fuera del inventario. Cada **bolsa** combinada con él en la mesa de trabajo le añade un hueco sin perder lo que lleva.
- **Menú radial (mantén `G`)**: señala un hueco y suelta la tecla para cambiar lo de la mano por esa herramienta; también con clic o con su número. Lo que no cabe en el cinturón se aparta a un hueco libre del inventario.
- **Hueco del cinturón puesto** a la izquierda del inventario (o Mayús + clic derecho con él en la mano); clic derecho en el hueco abre sus huecos.
- Se **ve en el jugador**: el cinturón en la cintura con las dos primeras herramientas colgando.
- Al morir sin `keepInventory`, el cinturón puesto cae con todo lo que lleva (las lápidas lo recogen).
- Etiquetas `caricraft:tool_belt_allowed` y `caricraft:tool_belt_denied` para que los servidores decidan qué cabe.

**Noches de desafío del Infierno y del Fin que se pueden ganar** (ver «Categorías» en `docs/CHALLENGE.md`)
- **Tope a la armadura de los mobs:** su armadura, la Protección y la Resistencia juntas ya no quitan más del **40 %** del golpe de un jugador (Superficie e Infierno) ni del **50 %** (Fin). Antes, con diamante, Protección III y Resistencia, quitaban el 85 %: un zombi del Infierno de nivel 10 pedía **30 espadazos** de diamante con Filo III; ahora, **6**. A nivel 20, 9 (antes 66).
- **Menos vida en el Infierno y el Fin:** Infierno 1,2 × 1,03^nivel con tope ×4 (antes 1,3 × 1,045^nivel y ×6); Fin 1,4 × 1,035^nivel con tope ×5 (antes 1,6 × 1,05^nivel y ×8). El equipo, los efectos, el daño y los Carins no cambian.
- El tope cuenta para espadas, flechas y Espinas del jugador; los Pokémon siguen con sus reglas.
- La configuración pasa a la **versión 7**: el Infierno y el Fin que seguían con los valores por defecto se actualizan solos; lo que el administrador hubiera cambiado se respeta. Claves nuevas: `challenge.overworldMaxReduction` y `maxReduction` en `nether` y `end` (1 = sin tope).

**Arreglo del reclutamiento: los candidatos ya no se quedan atascados** (ver «Cómo responde» en `docs/COMPANY.md`)
- **«Alojamiento» no contaba como casa.** Tampoco los plurales («casas», «camas», «trabajos») ni «trabajar», «habitaciones»… Así, «tengo trabajo y alojamiento» solo sumaba el trabajo y el interés se quedaba en 50. Ahora las palabras valen en singular y en plural, hay muchas más («alojamiento», «vivir», «empleo», «protegido», «prospera», «cultivos», «agua»…) y cuentan las que usan ellos mismos en sus pistas.
- **Repetir ya no es un callejón sin salida.** Antes contestaba «Eso ya me lo contaste. ¿Algo más?» sin decir nada más. Ahora te dice lo que le importa y aún no le has contado (y lo apunta en el tablón), o qué otro tema puede sumar. Cuando le hablas de algo que no le importa tanto, también te dice qué es lo que de verdad le importa.
- **Recordárselo suma:** una vez por día de Minecraft, recordarle algo que le importa y la aldea respalda suma +10. Así se puede convencer a cualquiera con lo que la aldea tenga, aunque ya se lo hayas contado todo.
- El **saludo** (+5) vale una vez por día de Minecraft aunque no sea el primer mensaje.
- **Camas desde lejos:** si escribías desde el Nether o de viaje, las casas estaban sin cargar y decía «no veo ninguna cama libre» aunque la hubiera. Ahora, con las casas sin cargar, vale la última cuenta de camas de la aldea.
- Los candidatos que ya estaban en el tablón conservan su interés; desde ahora suben con las reglas nuevas. Las frases nuevas solo salen en los clientes actualizados.

**CobbleCentro: vender desde el PC y precio por nivel, IV y EV** (ver «Vender Pokémon por CobbleDollars» en `docs/COBBLEVERSE.md`)
- La pestaña **Vender** tiene dos vistas, **Equipo** y **PC**, con las cajas del PC una a una. Se tocan los Pokémon para **marcarlos** (en el equipo y en varias cajas) y se venden todos juntos con «Vender N · ₽X» (dos toques para confirmar). Arriba se ve cuántos hay marcados y cuánto se cobra.
- **Precio nuevo:** nivel, IV y EV cuentan un tercio cada uno sobre `sellMaxPrice` (₽5.000 por un común de nivel 100 con todo al máximo), por la rareza de la especie y por variocolor. Un nivel 100 sin IV ni EV vale un tercio (₽1.670). **Los EV solo cuentan si suman más de 200**, así que uno recién capturado se vende por su nivel y sus IV.
- Las tarjetas enseñan nivel, IV y EV.
- No se pueden vender los Pokémon que están en un pasto. Al vender, primero salen los del PC y siempre queda uno en el equipo.
- **Mejora nueva «Más ventas»** (Taller del CobbleCentro y Tienda, 500 Carins por nivel): 15, 20 y **30** Pokémon vendidos al día.
- Claves nuevas en `cobbleverse`: `salesPerDayUpgrades`, `sellMaxPrice` y `sellEvMinTotal`. Las demás no cambian.

**Compañía: los candidatos contestan por día de Minecraft** (ver «Cómo responde» en `docs/COMPANY.md`)
- El límite de **6 mensajes** por candidato del tablón «Buscan aldea» se reinicia con **cada amanecer del mundo** (también al dormir), no con el día real. Así se puede subir el interés hasta 100 y que se mude en una misma partida.
- El tiempo que sigue en el tablón no cambia (días reales).
- El tablón dice «mensajes hasta que amanezca». Ese texto solo cambia en los clientes actualizados; la regla va en el servidor.

**Noches de desafío mucho más suaves** (ver `docs/CHALLENGE.md`)
- **Vida y armadura:** en la Superficie los mobs ganan un 4 % de vida y un 4 % de daño por nivel (antes 12 % y 8 %), llevan menos armadura y menos Protección. Un zombi del nivel máximo de la Superficie tiene 32 de vida y cae en unos 5 golpes de espada de diamante con Filo V (antes 15–17).
- **Se acabaron los golpes de una vez:** el daño extra del desafío se suma solo sobre el daño base del mob, ya no multiplica también el del arma ni el de Fuerza. Los mobs del desafío **ya no llevan hachas**, solo espadas (y arcos), con menos Filo, Aspecto ígneo y Retroceso. En la Superficie no tienen Fuerza, Resistencia ni Regeneración.
- **Nether y End** más bajos en todo: vida (con tope de ×6 en el Infierno y ×8 en el Fin, antes ×20), daño, equipo, efectos y Absorción y los **jefes** pegan menos.
- **Los Pokémon pegan mucho menos a los mobs del desafío** para que el protagonista seas tú: su daño baja a ×0,4 y **ningún golpe quita más del 20 % de la vida del mob** (4 % a un jefe). Un Garchomp fuerte hace unos 6–7 de daño por movimiento; un inicial, ~1.
- La configuración pasa a la **versión 6**: los números del desafío que seguían por defecto se actualizan solos; lo que el administrador hubiera cambiado se respeta. Claves nuevas: `challenge.overworldHealthPerLevel`, `challenge.overworldDamagePerLevel`, `challenge.pokemon.maxHitShare` y `challenge.pokemon.bossHitShare`.

**Tienda de CobbleCari más cara** (ver `docs/COBBLEVERSE.md`)
- El **Ditto con 6 IV perfectos** pasa a **₽200.000** (antes 60.000) y el **Entrenamiento de IV** a ₽35.000 (antes 15.000), para que dejar un Ditto perfecto por otro camino tampoco salga barato.
- El resto de ofertas, un 20–25 % más caras: variocolores ₽100.000–120.000, movimientos especiales ₽32.000–62.000, Larvitar y Gible perfectos ₽75.000 y objetos raros ₽15.000–300.000.
- Si el servidor tiene su propio `config/caricraft_cobbleverse.json`, se siguen usando sus precios.

**Arreglo de la Mini Liga: el Pokémon duplicado**
- Al ganar un combate de la liga (o de la zona de entrenamiento), el último Pokémon que combatió se quedaba fuera: era la **copia de combate**, no el tuyo, así que la R sacaba al de verdad y la copia se quedaba siguiéndote sin poder recogerla ni pegarle. Ahora las copias se recogen solas al acabar el combate (con su animación; si no, a los pocos segundos). Solo cambia el servidor.

**Caritech 6: generadores pesados y toda la energía más fuerte** (ver `docs/CARITECH.md`)
- **Todo genera unas 8 veces más:** panel solar 128 E/t (avanzado 512), aerogenerador ~160 E/t a la altura 110 (400 arriba del todo), resonador de sculk 240 E por vibración (tope 4.800 por segundo), generador de rancho 16 E/t por Pokémon, molino 128 E/t por molinero y hornos con módulo generador 16 E por tick de combustible. Guardan bastante más (de 50.000 a 400.000 E) y empujan hasta 16.384 E/t por lado.
- **Cables y baterías ×4** y dos niveles nuevos: cables de cobre 512, hierro 2.048, oro 8.192, diamante 32.768, **netherita 131.072** y **estelar 524.288** E/t (con sus kits). Baterías de 400.000 E a 40 millones, **de netherita (400 millones)** y **estelar (4.000 millones)**.
- **Panel solar de élite** (hasta 2.048 E/t) y **panel lunar** (de noche, hasta 1.024 E/t con luna llena y según la fase de la luna).
- **Generador termoeléctrico** (hasta 4.096 E/t): calor (lava, magma, fuego, hogueras) y frío (agua, nieve, hielo) a su alrededor, equilibrados. No gasta nada.
- **Turbina hidráulica** (256 E/t por bloque de agua cayendo encima, hasta 8.192 E/t con una cascada de 32).
- **Dinamo Voltio** (CobbleCari): los Pokémon eléctricos de los ranchos cercanos generan según su nivel; cuatro de nivel 100 dan 8.000 E/t y con tormenta, ×1,5.
- **Generadores pesados de multibloque** (un cubo de 3×3×3 de su carcasa con el controlador en el centro de una cara): la **caldera de vapor** (32.768 E/t con cualquier combustible y agua de una fuente o de un tanque) y el **núcleo estelar** (131.072 E/t; cada estrella del Nether da un día de Minecraft generando). Combustible con clic derecho, tolvas o tuberías; dicen cuántas carcasas faltan.
- **Circuito avanzado**, la pieza nueva de todo lo anterior. Recetas equilibradas por etapa: netherita y estrellas del Nether para lo último.
- Módulos: la eficiencia también sirve en los nuevos; la velocidad en los pesados suma un 12,5 % (hasta ×1,5).
- Arreglo: el **generador de rancho** no reconocía a los Pokémon eléctricos (Cobblemon escribe el tipo con mayúscula) y nunca daba el triple por ellos; ahora sí.
- **Acuñadora con tope diario**: 60 Carins por día de Minecraft cada una (`caritech.minterDailyCap`, 0 = sin tope), para que la energía barata no rompa la economía.
- La configuración pasa a la **versión 5**: los números de Caritech que seguían por defecto se actualizan solos; lo que el administrador hubiera cambiado se respeta. Claves nuevas: `lunarRate`, `thermoRate`, `thermoTarget`, `hydroPerBlock`, `hydroMaxBlocks`, `dynamoPerLevel`, `dynamoMaxPokemon`, `boilerRate`, `boilerPerBurnTick`, `boilerWaterPerSecond`, `starCoreRate`, `starCoreTicksPerStar`, `heavySpeedBonus` y `minterDailyCap`.

**Recolector del rancho: solo lo de los Pokémon** (ver «Qué recoge» en `docs/RANCH_COLLECTOR.md`)
- El Recolector ya no recoge lo que cae de los cultivos, granjas o mobs que estén dentro de la zona del rancho: solo lo que sueltan los Pokémon de sus ranchos.
- Cada objeto que aparece justo donde está un Pokémon atado (así lo crean Cobblemon y PastureLoot) queda marcado con su rancho, y el Recolector solo coge los marcados con uno de los suyos.
- Lo que ya estaba en el suelo antes de actualizar no se recoge.

**Recolector del rancho** (ver `docs/RANCH_COLLECTOR.md`)
- Bloque nuevo de CobbleCari (pestaña de Caritech): guarda lo que sueltan los Pokémon de los ranchos de Cobblemon con PastureLoot, **también lo que habrían soltado mientras no estabais**. Al volver, cuenta el tiempo que el rancho ha estado parado (hasta 24 h de juego, solo con el servidor encendido) y lo guarda dentro con el mismo ritmo, amistad, tablas de botín y filtro de PastureLoot. Aviso al dúo: «El Recolector del rancho ha guardado 37 objetos de 3 h sin vosotros».
- Se vincula solo a los ranchos a 8 bloques (hasta 4; si hay dos Recolectores, al más cercano). Con la **llave inglesa**: clic en un rancho y luego en el Recolector para vincularlo (hasta 16 bloques) o desvincularlo.
- Cofre grande de 54 huecos: las tolvas sacan por cualquier cara, da señal al comparador y se para cuando se llena. Mientras estáis, recoge del suelo lo que sueltan sus ranchos (la limpieza del suelo ya no se lo lleva).
- HUD: en el Recolector, ranchos, Pokémon y lo lleno que está; en un rancho, sus Pokémon y a qué Recolector va.
- El **generador de rancho** recupera también la energía del tiempo parado, hasta llenarse.
- Sin PastureLoot solo recoge del suelo; sin Cobblemon no vincula nada. Se configura en el bloque `ranch` (`linkRadius`, `wrenchRange`, `maxPastures`, `maxHours`, `minAwaySeconds`, `awayMultiplier`, `vacuum`, `generatorCatchUp`).

**Bloques comprimidos** (ver `docs/COMPRESSED.md`)
- 198 bloques nuevos: **22 bloques comunes** (roca, piedra, pizarras, andesita, diorita, granito, toba, calcita, tierra, grava, arenas, arcilla, nieve, netherrack, arena y tierra de almas, piedra negra, basalto, piedra del End y obsidiana) en **9 niveles**. 9 de un nivel hacen 1 del siguiente en la mesa de trabajo, y uno solo se deshace en 9. El IX guarda 387 420 489 bloques.
- Usan la textura del bloque de Minecraft, más oscura en cada nivel, con un marco y tantos puntos dorados como el nivel. Se pican con la misma herramienta que el original y son más duros cuanto más nivel.
- Pestaña propia en el modo creativo. Las recetas son datos (`data/caricraft/recipe/compressed/`).

**GPS de biomas en CariCamp** (ver «GPS de biomas» en `docs/CARICAMP.md`)
- CariCamp tiene ahora un **GPS de biomas**: eliges un bioma de la dimensión donde estás (también los de otros mods y los de cueva; ✓ = ya descubierto) y busca el más cercano hasta 4.000 bloques.
- La búsqueda va en un hilo aparte, como `/locate biome` pero sin frenar el servidor. Al encontrarlo, la app muestra flecha y distancia.
- **Mi brújula** convierte la brújula que llevas en la mano en una que apunta al bioma («Brújula: Jungla»).
- Gratis por defecto; se configura en `camp.biomeGps`, `camp.biomeGpsRadius`, `camp.biomeGpsCooldownSeconds` y `camp.biomeGpsCost` (solo cobra si lo encuentra).

**Reparación en el Infusor** (ver `docs/WORKSHOP.md`)
- El Infusor de encantamientos da **Reparación** como encantamiento **especial** (★): en un objeto que la admita o en un libro, que pasa a ser un libro de Reparación.
- Pide la mesa con las 15 estanterías y cuesta 4 veces lo normal: 18 niveles y 4 lapislázuli en un objeto limpio (hasta el tope de 30 si ya tiene encantamientos).
- Configurable: `workshop.specialEnchantments` (se pueden añadir otros de tesoro o dejarla vacía), `workshop.specialCostMultiplier` y `workshop.specialShelves`. Las maldiciones nunca salen.

**Minerales de otros mods en los mercaderes** (ver «Minerales de otros mods» en `docs/COMPANY.md`)
- El mercader extranjero, el comerciante y el comprador de la aldea y el minero tratan ahora minerales de otros mods: el platino, el níquel o el uranio de Oritech y los de cualquier mod con las etiquetas comunes `c:` (lingotes, gemas, menas, en bruto, polvos, pepitas y bloques).
- Precio estimado: una tabla de unos 70 materiales (platino 6 Carins el lingote, uranio 5, níquel 1,8…) por lo que vale cada forma. Los materiales desconocidos valen 2, más si son raros, y solo cuentan si se extraen (tienen mena o material en bruto).
- El mercader extranjero los compra todos en lotes de unos 30 Carins y solo vende lingotes y gemas, para que no se gane cambiando de forma. En el CariPhone, al venderle salen los que llevas encima.
- El minero pone en su puesto hasta 2 lingotes o gemas de otros mods al día.
- Se configura en `company.modMaterials`: precios por material, exclusiones, valor de lo desconocido y el puesto del minero.

**Mochila de Poké Balls** (ver `docs/POKE_BALL_BAG.md`)
- Objeto nuevo: un **cofre portátil solo para Poké Balls**, que guarda **todas las que quieras, sin límite**. Se fabrica con 5 de cuero, una cuerda y una Poké Ball (receta solo con Cobblemon) y resiste el fuego.
- **Clic derecho** (en la mano, o sobre ella en el inventario) abre una ventana de cofre grande con un hueco por tipo de bola y cuántas hay. Si hay más de 54 tipos, tiene páginas.
- **Mayús + clic** en un tipo saca un montón de 64 (o lo que quede) al inventario; clic lo saca al ratón y clic derecho, medio. Las teclas numéricas lo dejan en la barra rápida.
- **Guardar**: Mayús + clic en las Poké Balls del inventario, botón **Guardar todas**, o soltarlas encima de la mochila sin abrirla. Las que se recogen del suelo (también las que fallas al lanzar) entran solas (`ballBag.autoPickup`).
- Si lanzas la última Poké Ball de la mano y no te quedan en el inventario, el relleno de la mano trae el siguiente montón de la mochila.

**Aviso del banco de CobbleDollars** (ver `docs/COBBLEVERSE.md`)
- Si CobbleDollars arranca con su banco de serie (solo compra esmeraldas) en vez del del COBBLEVERSE, los mercaderes no compran monedas reliquia y parece un fallo. Ahora Caricraft lo dice en la consola al arrancar y a los operadores al entrar, con el arreglo: copiar `config/cobbledollars/bank.json` del modpack y `/cobbledollars reload`.
- No toca el archivo. Se apaga con `cobbleverse.bankWarning`.

**Relleno de la mano** (ver `docs/REFILL.md`)
- Al poner el último bloque de la mano (o gastar la última semilla, antorcha, bola de nieve, cohete…), el siguiente montón igual del inventario pasa solo a esa mano. Sale primero de la mochila y después de la barra rápida, y solo de montones exactamente iguales.
- Funciona con las dos manos. Lo hace el servidor y viene encendido: cada jugador puede apagarlo en **Ajustes → Relleno de la mano**, y el servidor para todos con `refill.enabled`.

**Baterías: entrada y salida en la misma red** (ver `docs/CARITECH.md`)
- Arreglo: una batería con una entrada y una salida en la misma red de cables no se cargaba nunca (para no devolverse su propia energía, la red no la cargaba), así que parecía que la salida se llevaba lo mismo que recogía la entrada.
- Modo de cara nuevo, **entrada y salida** (marco verde). La llave inglesa va entrada → salida → entrada y salida → nada.
- En una red de cables, la red reparte según el papel de cada batería: lo de los generadores va primero a las máquinas y a las baterías que se cargan, lo que falta sale de las baterías que dan y lo que sobra lo guardan las baterías con entrada y salida en la red. Una batería así solo se carga con lo que sobra de los generadores, nunca con energía de otra batería.
- Las baterías ya no empujan a los cables de Caritech (la red les pide lo que falta). Con cables y máquinas de otros mods siguen empujando por sus salidas.

**Baterías con entrada y salida configurables** (ver `docs/CARITECH.md`)
- Arreglo: las baterías parecían solo de entrada. La salida era solo la cara que miraba hacia quien la puso, la llave inglesa la giraba sin decir hacia dónde, y una batería cuyo cable volvía a ella podía cargarse con su propia energía.
- Ahora cada cara es **entrada** (marco azul), **salida** (marco naranja) o **nada**. Clic derecho con la llave inglesa en una cara la cambia, y la barra de acción dice cómo queda.
- Varias salidas a la vez, que se reparten el máximo de la batería. El HUD dice qué es la cara que miras.
- Las baterías ya puestas siguen saliendo por su frente de antes.

**Lápidas del jugador** (ver `docs/GRAVES.md`)
- Al morir, lo que se te cae se guarda en una **lápida** donde mueres, o en el hueco libre más cercano. Prefiere un sitio seco; si caes al vacío, sale en el último suelo que pisaste.
- **Clic derecho** para recuperarlo todo: cada cosa vuelve a su hueco (armadura puesta, escudo en la otra mano…) y lo que no quepa sale a tus pies.
- Solo la abren su dueño y su compañero de dúo (`graves.duoAccess`). No se rompe, ni la mueven pistones ni explosiones, y no es un contenedor.
- **App Lápidas** (gratis, en Aventura): encenderlas o apagarlas para ti (vienen encendidas) y ver dónde están las que quedan por recoger, con coordenadas, hace cuánto, cuántos objetos y a cuántos bloques.
- Convive con **Lenient Death**: lo que ese mod conserva se queda en el inventario, y a la lápida va solo lo que de verdad cae. Configuración `graves` en `caricraft.json`.

**Encantamientos por encima del máximo con el yunque** (ver `docs/WORKSHOP.md`)
- Hasta ahora no los había ni en el mod ni en el modpack. Ahora, al estilo de Apotheosis, al juntar en el yunque dos iguales del mismo nivel a partir del máximo, el nivel sube uno: Fortuna III + III → IV, IV + IV → V…
- Topes: los de máximo III llegan a VII (Fortuna, Irrompibilidad), los de IV a VIII (Protección), los de V a X (Eficiencia, Afilado) y los de II a IV. Atracción se queda en V y Carga rápida en IV.
- Coste fijo, sin «¡Demasiado caro!»: 30 niveles para pasar del máximo al siguiente nivel y 5 más por cada nivel después (35, 40, 45…).
- El Infusor y la mesa siguen llegando solo al máximo normal. Lo que ya está por encima del máximo no baja al juntarlo con un libro menor.

**CobbleCari** (ver `docs/COBBLEVERSE.md`)
- **Entrenador personal: EV o experiencia.**
  - EV: 12 por sesión, 20 Carins, hasta 12 sesiones al día, con los topes de Cobblemon. No suben de nivel, así que valen aunque el Pokémon esté en el level cap.
  - Experiencia: nunca pasa del level cap de RCT y no se cobra en el cap.
- **Intercambio prodigioso**: nueva opción `wonderFromPlayers`. De serie está en `false`, así que nunca te toca el Pokémon que envió otro jugador, sino uno de la pool grande.
- **Expediciones en días de Minecraft**:
  - cuatro niveles: Paseo 1 día, Excursión 2, Travesía 4 y Gran expedición 7, con nivel mínimo del Pokémon;
  - todas traen ₽ para quien lo mandó y Carins para el monedero, con tiradas de botín mejores y objetos raros en las largas;
  - dormir cuenta y el reloj nunca va hacia atrás;
  - las expediciones en marcha se conservan.
- **Mini Liga**:
  - **cada combate paga una bolsa**, ganes o pierdas;
  - **zona de entrenamiento**: combates sin clasificación contra los 8 entrenadores de tu categoría para practicar y farmear dinero. Pagan los 25 primeros del día y no gastan los 10 combates de liga.

**Mercader extranjero**: ahora paga el precio justo al venderle (`sellPenaltyPercent: 0`). Antes pagaba un 10 % menos. Al comprarle sigue cobrando un 10 % más hasta tener el mercado de la aldea.

**Caritech 5: hornos por niveles** (ver `docs/CARITECH.md`)
- Siete hornos al estilo de Iron Furnaces, con arte y números propios: **cobre, hierro, oro, diamante, esmeralda, obsidiana y netherita** (de 160 a 10 ticks por objeto; uno normal tarda 200).
- **Kits de mejora** con una pieza de Caritech (circuito o carcasa) y el material del nivel (lingotes, gemas, bloques de obsidiana o un lingote de netherita):
  - clic derecho sobre el horno del nivel anterior (el de cobre, sobre un horno normal) y se cambia en el sitio con todo lo que tenga dentro;
  - o en la mesa de crafteo: horno anterior + kit.
- **Módulo de fábrica**: con energía (1.000 E por objeto), funde en **varias líneas a la vez** (de 3 con el de cobre a 8 con el de netherita) y reparte sola la entrada.
- **Módulo generador**: el horno quema el combustible y da energía a los cables y máquinas de al lado (un carbón, 6.400 E).
- Pantalla propia con las líneas, la llama, la energía, el modo y el botón **Sacar módulos**; tolvas por arriba, los lados y abajo; guarda la experiencia.

**Módulos de Caritech** (antes «mejoras»)
- Nuevos: **eficiencia** (gasta un 15 % menos por módulo; en los generadores, aprovecha mejor lo que tienen) y **alcance** (resonador de sculk y generador de rancho: 2 bloques más por módulo, hasta 16).
- Cada máquina dice qué módulos admite y cuántos lleva; si uno no le sirve, lo dice y no se gasta. La acuñadora no admite eficiencia, para no tocar la economía de Carins.
- **Aerogenerador**: su información, el HUD y la descripción dicen **la altura a partir de la cual rinde al máximo** (Y 200; 25 bloques menos por módulo de eficiencia) y cómo va a su altura actual.
- El **HUD** enseña además una línea de detalle de la máquina: viento y altura, vibraciones y radio, Pokémon del rancho, molineros o el modo del horno.

**HUD de bloques** (ver `docs/HUD.md`)
- Panel propio al estilo de Jade arriba en el centro: icono, nombre y mod del bloque que miras.
- Cultivos: porcentaje de crecimiento o «Listo para cosechar».
- Energía:
  - generadores: lo que generan ahora y lo guardado;
  - baterías: lo guardado y si se cargan o descargan;
  - cables: la energía que pasa por la red sobre lo que aguanta, y cuántos cables tiene;
  - máquinas de Caritech y de otros mods: lo guardado y si se cargan o gastan.
- Nunca enseña el contenido de cofres ni nada de los Pokémon.
- Se enciende o apaga en **CariPhone → Ajustes → HUD de bloques** (personal; viene encendido). Configuración `hud` en `caricraft.json`.

**Carins desde el principio**
- **Mercader extranjero** en la app Cari & Company (ver `docs/COMPANY.md`):
  - compra y vende por lotes minerales y materiales (carbón, hierro, oro, diamante, esmeralda, netherita, perlas, varas de blaze, troncos…);
  - siempre un 10 % en contra (cobra más y paga menos) hasta tener el mercado de la aldea y un comerciante;
  - está aunque no tengáis aldea, con un tope de 2.500 Carins por día de juego.
- **Tienda Élite de serie** (ver `docs/ELITE_SHOP.md`): ya no hay que comprarla ni subir de categoría del Desafío; todos sus artículos, libros incluidos, están desde el principio.
- **Precios de la Élite reajustados**:
  - más baratos los libros útiles (Reparación 1.200, Fortuna III 900, Irrompibilidad III 450…) y las herramientas que ya los llevan;
  - más caros los élitros (16.000), lo de final de partida y los objetos de CobbleCari que rompen el juego (Master Ball, parche y cápsula de habilidad, caramelos raros…).
- **Infusor de encantamientos abierto desde el principio** (ver `docs/WORKSHOP.md`), sin nivel mínimo; el nivel máximo de cada encantamiento solo se ofrece con la mesa al máximo de librerías (15, nivel 30).
- **Banco XP** (ver `docs/XP_BANK.md`): app de serie para guardar experiencia del dúo y sacarla cuando haga falta (1 nivel, 10, hasta el 30 o todo). Se cuenta en puntos, así que no se pierde nada.
- **Tu configuración se respeta**: al actualizar, solo cambian los valores que seguían con el valor por defecto antiguo.

**Desafío Dúo más justo** (ver `docs/CHALLENGE.md`)
- **Valorar la noche**: al amanecer, botones en el chat y en la app (muy fácil, fácil, normal, difícil, muy difícil).
  - El ajuste se acumula (de −8 a +4) y cambia el nivel con el que salen los mobs.
  - En negativo, además, aparecen menos mobs (hasta la mitad).
- **Sin velocidad extra**: los mobs del desafío ya no se hacen más rápidos (ni atributo ni efecto de Velocidad).
- **Superficie: como mucho hierro encantado** en el equipo de los mobs (ni diamante ni netherita, encantamientos moderados).
- **Pokémon aliados con sus movimientos de verdad**: animación, partículas y sonido de Cobblemon; el daño depende del movimiento (físico o especial, potencia, mismo tipo).
- **Corazones de colores**: con más de 20 de vida o de absorción, una sola fila que cambia de color cada 20 (rojo, naranja, amarillo, verde, cian, azul, morado, rosa, blanco); la absorción va encima.

**Aldea** (ver `docs/COMPANY.md`)
- **Cofre comunitario**:
  - los trabajadores dejan 2/5 de lo que producen en el almacén comunitario de la aldea;
  - caben hasta 1.000 cosas distintas, y de cada una casi sin límite;
  - solo lo abren los dueños, desde el bloque nuevo «Cofre comunitario» dentro de la aldea;
  - pantalla con buscador: clic saca un montón, clic derecho medio y Mayús + clic todo.
- **Trabajo sin chunks cargados**:
  - con la aldea descargada, los trabajadores siguen produciendo, calculado a su ritmo observado (tope de 1.200 objetos por hora);
  - al cerrar el día, 2/5 van al cofre comunitario y el resto al cofre de la aldea en cuanto esté cargado;
  - comando `/caricraft compania fuera <minutos>`;
  - resumen en la app Aldea.
- **Menos lag con muchos vecinos**:
  - la búsqueda de trabajo se hace solo en la zona del puesto;
  - cada vecino guarda una lista de sitios;
  - entre todos hay como mucho 4 búsquedas por tick (antes, unos 4.000 bloques por trabajador cada 2 ticks tras trabajar).

**Libro de misiones v9** (ver `docs/QUESTS.md`): 80 capítulos y 1.521 misiones (81 y 1.536 con Oritech).
- Capítulos nuevos:
  - **Gigaconstructor y gadgets**, con las armaduras mecanizadas;
  - **Casino y club**;
  - **Banco y cofre comunitario**, con el trabajo sin cargar.
- Estadísticas nuevas: `gigaconstructor`, `mech_armor_infusions`, `casino_built`, `bank_built`, `club_trainers`, `club_trainings`, `club_bets_won`, `communal_items` y `offline_items`.
- Un libro v8 sin tocar se actualiza solo, con el progreso intacto.

**Rendimiento y estabilidad**
- **CariPhone por partes** (protocolo 33):
  - el servidor solo prepara los datos pesados de la app que tienes abierta (mercado, CobbleCari, CariLens, Élite, Taller, Compañía, Infusor mecánico, acuñadoras y club);
  - con el teléfono cerrado no prepara ninguno;
  - el resto se conserva en el cliente;
  - varias peticiones en el mismo tick se juntan en un solo envío;
  - el cliente lee los datos en otro hilo para no dar tirones.
- **Copias de seguridad del guardado de Caricraft** (ver `docs/BACKUPS.md`):
  - cada 30 minutos y al cerrar el servidor, en `<mundo>/caricraft_backups`;
  - se conservan las 24 últimas;
  - comandos `/caricraft copia` y `/caricraft copia lista`;
  - se configura en `backups` de `config/caricraft.json`.
- **Mini Liga más estable**:
  - el rival invisible ya no se guarda con el mundo (antes, un cierre a mitad de combate dejaba un soporte de armadura);
  - sus Pokémon salen en el primer hueco libre delante de ti;
  - los combates que terminan sin aviso se recogen solos.
- **Caritech**: las máquinas guardan sus vecinos de energía y no avisan a comparadores en cada tick.
- **Gadgets**: la vista previa ya no recalcula la forma en cada fotograma.
- **Compañeros**: su textura se busca sin crear texto en cada fotograma.

## 0.9.0 (2026-12-02)
Primera versión completa para el servidor **Caricraft 2** (COBBLEVERSE 1.8.0). Desde la 0.1.0 se han añadido todos los bloques grandes del mod:
- **CariPhone**: secciones, avisos, consejos y teléfono personal e indestructible.
- **Apps y comodidades**: Mercado, Tienda Élite, Hucha, Rutina, CariCamp, TP Dúo, CariLens y CariBox; además, ordenar el inventario, papelera y limpieza del suelo.
- **Desafío Dúo**: noches por niveles y categorías, escuadrones, cofres, jefes, Pokémon aliados y pases.
- **CobbleCari**:
  - el CobbleCentro con modelos 3D: regalos, intercambio prodigioso, tienda en ₽, caza del día, expediciones y Pokédex del dúo;
  - suerte y paneles destacados;
  - **Mini Liga semanal**.
- **Caricraft & Compañía**:
  - vecinos con personalidad, CariChat y familia;
  - aldea con alcalde, oficios, construcciones, defensa, comercio y banco;
  - **casino con club de entrenadores**.
- **Caritech**:
  - energía compatible con Oritech y Tech Reborn;
  - generadores, máquinas e Infusor mecánico (herramientas y armaduras);
  - **Gigaconstructor, gadgets de construcción y portabaterías**.
- **Taller**: encantar a la carta y desencantar.
- **Libro de misiones** de FTB Quests: 77 capítulos y 1.493 misiones (78 con Oritech).

**Al actualizar desde la 0.1.0**:
- Instala el mismo JAR en el **servidor y en todos los clientes**: el protocolo de red es el 32 y un cliente de otra versión no se conecta.
- Los mundos y `config/caricraft.json` se actualizan solos: lo nuevo se crea con sus valores por defecto.
- El libro de misiones se reescribe solo si no se ha tocado a mano (ver `docs/UPDATING.md`).

Detalle de cada parte, de lo más nuevo a lo más antiguo:
- **Casino de la aldea: club de entrenadores Pokémon** (ver `docs/CLUB.md`). Necesita CobbleCari, Cari & Company y Caritech activos.
  - **Construcción «Casino»** con la aldea a nivel 3. Pide el **terminal del club** (bloque de Caritech que gasta 32 E/t sin parar: sin energía, el casino cierra), 4 luces y un cartel.
  - Oficio nuevo: **crupier**.
  - **App Club**:
    - apunta vecinos al club;
    - recomiéndales Pokémon de los que ha capturado el dúo (hasta 3 por equipo);
    - entrénalos una vez al día;
    - **apuesta Carins** en la cartelera diaria contra entrenadores de otros clubes, o mira el combate sin apostar.
  - **Combates simulados** con la fórmula de daño de los juegos, tabla de tipos completa, movimientos de verdad de Cobblemon, críticos y fallos. El resultado sale de una semilla que solo conoce el servidor.
  - **Cuotas** de la casa (5 % de margen) calculadas sin mirar los tipos: estudiar al rival y recomendar bien da ventaja. Si cambias el equipo antes de jugar, las cuotas se recalculan, y la apuesta se rechaza si la cuota que viste ya no vale.
  - **Visor del combate** con modelos 3D, barras de vida animadas, crónica de colores, sonidos, velocidad ×1/×2/×4 y resultado de la apuesta.
  - Protocolo de red 32.
- **Caritech 4: Gigaconstructor, gadgets de construcción y portabaterías** (ver `docs/CARITECH.md`):
  - App **Gigaconstructor** (sección Caritech, 800 Carins): se abre con una mesa de crafteo a 4 bloques o menos. Fabrica los gadgets y el portabaterías con lo que llevas, y tiene un hueco para **descargar** y otro para **cargar** objetos con energía (de Caritech, Oritech o cualquier mod con Team Reborn Energy). La energía guardada es de cada jugador.
  - Cuatro gadgets de **nivel único** con código propio:
    - **Construcción**: hacia mí, columna vertical, fila horizontal, muro vertical, suelo, escalera, rejilla y superficie.
    - **Intercambio**: superficie, columnas y rejilla; devuelve lo que quita.
    - **Destrucción**: caja configurable sin soltar nada.
    - **Copiar y pegar**: copia hasta 32 bloques de lado, **guarda la plantilla** en el gadget, la pega girada y enseña **qué materiales te faltan** en el inventario.
  - Todos tienen **deshacer**, **vista previa** de lo que van a tocar y **alcance de 32 bloques**; gastan energía por bloque y sacan los bloques del inventario.
  - Protecciones en el servidor: modo de juego, protección del spawn, evento de romper bloques de Fabric (mods de terreno), sin tocar bloques con datos ni irrompibles, topes de tamaño y obras repartidas en ticks.
  - **Portabaterías**: hasta 4 baterías dentro; los gadgets gastan de él y, con la carga encendida, recarga los objetos con energía del inventario (también los de Oritech).
  - Las **baterías conservan su energía** al romperlas o desmontarlas.
  - Protocolo de red sin cambios (las acciones nuevas van al final de la lista).
- **Banco de la aldea: +2 % en las ganancias** (ver `docs/COMPANY.md`). Con la construcción del banco en pie y un banquero trabajando, todas las ganancias de Carins del dúo llevan un +2 % (`company.bankerIncomeBonus`).
  - Quedan fuera la Hucha, los préstamos, el cambio de monedas y las devoluciones, para que no se pueda ganar dinero metiendo y sacando.
  - Sale aparte en el historial y la pestaña Comercio dice si el banco está abierto.
  - Protocolo de red 31.
- **Infusor mecánico: armaduras** (ver `docs/CARITECH.md`):
  - Cascos, petos, grebas y botas se mecanizan como las herramientas, una pieza de cada tipo por jugador.
  - Tienen estadísticas propias que cuentan mientras se llevan puestas: armadura, dureza, vida máxima, resistencia al empuje, menos daño de los mobs del desafío, reflejo del daño cuerpo a cuerpo y, en las botas, velocidad al andar.
  - La defensa contra el desafío y el reflejo tienen un tope para el conjunto (50 % y 40 %).
  - La app ve también la armadura puesta.
- **Libro de misiones v8** (ver `docs/QUESTS.md`): **77 capítulos y 1.493 misiones en 15 grupos** (78 y 1.508 con Oritech). Lo nuevo da sobre todo objetos útiles y pocos Carins.
  - Grupo nuevo **Caricraft · Compañía y aldea**:
    - Nuestra aldea: fundar, vecinos, inaugurar y construcciones.
    - Vecinos y familia: corazones, CariChat, boda e hijos.
    - Defensa y comercio: equipo, asedios, puestos, comprador y mercado negro.
  - Grupo nuevo **Caritech**:
    - Energía: cables, paneles, aerogenerador, baterías, mejoras, resonador, rancho y molino.
    - Máquinas: acuñadora, procesador de menas, Terminal, destilador e Infusor mecánico.
    - **Oritech**, solo si Oritech está instalado. Si se instala o se quita después, el libro sin tocar se reescribe solo con o sin ese capítulo, y el progreso de las demás misiones se conserva.
  - Capítulos nuevos **Taller** (CariPhone) y **Paneles y Mini Liga** (CobbleCentro): tiradas, destacados, victorias, top 4 y ascensos de Bronce a Campeones.
  - Misiones de **pases** en Noches de desafío.
  - 20 estadísticas nuevas del dúo (`caricraft:*`). Las de acciones del CariPhone las cuenta `ActionStats` cuando la acción sale bien.
- **Documentación:**
  - README nuevo con el mapa de todas las partes.
  - **Guía de actualización** `docs/UPDATING.md`: dónde está cada versión, qué número interno subir (protocolo, datos guardados, configuración, libro), qué código toca cada dependencia, cómo comprobarlo y cómo añadir contenido sin romper mundos ni progreso.
  - Módulos al día en `docs/ARCHITECTURE.md`.
- **Mini Liga semanal de CobbleCari** (pestaña Liga del CobbleCentro; ver `docs/COBBLEVERSE.md`):
  - **Seis categorías** con nivel máximo: Bronce 20, Plata 35, Oro 50, Platino 65, Maestro 80 y **Campeones 100**.
    Campeones se abre al vencer a los campeones de las 4 regiones de COBBLEVERSE.
  - **Acceso:** hace falta tener el level cap de COBBLEVERSE en el máximo de la categoría. La liga no sube el level cap
    ni cuenta para RCT.
  - **Equipo:** se combate con **copias del equipo bajadas al nivel máximo**, y solo valen las etapas que existen a ese
    nivel (Charmeleon sí en Bronce; Charizard no). Los Pokémon reales no cambian. Mínimo 3 Pokémon válidos.
  - **Entrenadores:** 5 por semana de entre 8 personajes que reaparecen mejorados en cada categoría (48 entrenadores),
    con la IA de RCT casi al máximo en Bronce y Plata y al máximo en el resto. Hasta 10 combates al día.
  - **Puntos:** 3 por victoria y +1 por Pokémon en pie.
  - **Semana:** la clasificación se reinicia cada semana. **Premios para el top 4** de cada categoría, que crecen con
    ella. **Solo el 1.º asciende.** La tabla de recompensas está en la app y en la documentación.
  - **Entrenadores en un único JSON ampliable** (`data/caricraft/league/trainers.json`), con su guía dentro (`_guide`)
    y en `docs/LEAGUE_TRAINERS.md`, que incluye un texto para pedirle más a otra IA.
    - `config/caricraft_league.json` lo sustituye en un servidor.
    - `/caricraft liga recargar` lo valida y dice por qué descarta cada entrenador.
    - `tools/league_trainers.py check` lo revisa con los datos reales de Cobblemon.
  - Comandos `/caricraft liga recargar | categoria <id> | semana`.
  - Nueva dependencia opcional de compilación: rctapi 0.16.2-beta (LGPL-3.0, `compileOnly`, no va dentro del JAR).
  - Protocolo de red 30.
- **Paneles destacados de CobbleCari** (gacha, ver `docs/COBBLEVERSE.md`): pestaña Paneles en el CobbleCentro. Cada 3 días cambia el destacado (Garchomp con Velocidad Extrema, Gengar con Espora…). Llega con 6 IV, EV y naturaleza a juego, habilidad oculta, un movimiento que no puede aprender, 10 % de variocolor, mote dorado y aura de chispas propia. Las tiradas cuestan ₽20.000 una o ₽180.000 diez, hasta 20 al día. El destacado sale con un 0,8 %, la probabilidad sube desde la tirada 60 y es seguro en la 80, con la cuenta por panel y jugador. El resto son premios épicos, raros y comunes. Comando `/caricraft panel pity <n>`. Protocolo de red 29.
- **App Desafío** (ver `docs/CHALLENGE.md`):
  - **Incrementos de poder:** tabla con cómo salen ahora los mobs y qué añade el siguiente nivel (vida, daño, equipo, efectos, absorción, élites, hordas y escuadrones) y la escala del daño de tus Pokémon.
  - **Pases para saltar noches:** uno cada 3 noches superadas, como mucho 2. Usarlo cuesta 50 + 10 × nivel Carins y salta la próxima noche obligatoria (sin premio). Los asedios a la aldea no se pueden saltar.
  - Comando `/caricraft desafio pases <n>`. Protocolo de red 28.
- **Aldea 3 (parte 2): reclutamiento y comercio** (ver `docs/COMPANY.md`):
  - **Los aldeanos ya no aparecen solos ni se contratan pagando.** Tablón «Buscan aldea» en Cari & Company con gente que busca dónde vivir. Se les convence **por CariChat** (palabras clave, sin IA) hablándoles de lo que les importa y la aldea tiene de verdad: casa con cama libre, su puesto de trabajo, seguridad, prosperidad, vecinos, naturaleza o Pokémon. Dan pistas, dicen lo que falta y un insulto les echa. Convencidos, llegan a la **siguiente puesta de sol**, sin cama hasta que se les asigne. «Poner anuncio» trae gente nueva por Carins.
  - **Comercio** (app Aldea → Comercio): **puestos** de cada vecino con 2–4 cosas de su oficio que cambian cada día (descuento por nivel y corazones, hasta −35 %); **comprador de mercancías** día sí, día no, que paga en la tesorería (+10 % con mercado, +10 % con comerciante); el alcalde saca un **tope al día** (50 por nivel, el doble con banquero).
  - **Mercado negro** tras un asedio ganado: tótem, libro por encima del máximo, chatarra de netherita, orbes y almas, y un **Pokémon peculiar** (forma regional, habilidad oculta, movimiento huevo y 3 IV). −15 % si no cayó nadie.
  - **Sueldos e impuestos opcionales**, desactivados por defecto (`company.wages`); si se activan, desde el nivel 3. Sin ellos, la pestaña Tasas no sale.
  - Comandos de administración: `contratar`, `convencer`, `llegar`, `comprador` y `mercado_negro`. Protocolo de red 27.
- **Aldea 3: construcciones, puestos y la app Cari & Company** (ver `docs/COMPANY.md`):
  - **Todos los oficios necesitan su puesto**: 13 construcciones nuevas que se declaran en la aldea (casa, granja, aserradero, muelle, mina, cantera, cuartel, mercado, **banco**, molino, almacén y, con Cobblemon, guardería, puesto de caza y bonguriera). Cada una pide sus bloques, se comprueba cada día y trabajan dentro de su zona.
  - **Ampliables** hasta el tamaño 4 (+2 bloques de radio cada vez, 150 Carins por tamaño): más zona, más capacidad y más trabajo.
  - **Herramientas**: azada, hacha, pico, caña o arma en el equipo del vecino (hueco nuevo). Se gastan con el trabajo y avisan al romperse. Los vecinos de antes reciben una de regalo; `company.freeTools` para jugar sin ellas.
  - Oficios nuevos: **cantero** y, en CobbleCari, **cuidador** (amistad y experiencia a los Pokémon del redil), **cazador** (materiales de Pokémon) y **bongurero** (bonguris maduros).
  - **Casas con cama** asignada a cada vecino; de noche vuelven a dormir a ella.
  - App nueva **Cari & Company** (sección Dúo): vecinos con su oficio, puesto, herramienta y casa; asignar oficio y cama, **convocar** a tu lado y abrir su equipo; construcciones con tamaño, capacidad y trabajadores, **ampliar** y **declarar aquí**.
  - **Arreglo:** el aviso de lo que falta para una construcción podía mostrar las cantidades en otro orden.
  - Protocolo de red 26.
- **Defensa de la aldea** (ver `docs/COMPANY.md`):
  - **Doble trabajo:** botón Equipo en la pantalla del compañero (cofre de una fila con armadura, arma y flechas). Equipados, defienden la aldea en las noches de desafío, también con arco o ballesta.
  - **Asedios:** cada 2 noches de desafío, la siguiente es un asedio con oleadas desde el borde de la aldea. Se avisa antes; se gana con el 60 % de la aldea en pie (100 Carins + 10 por nivel).
  - Con 1 corazón **huyen a casa**, se **curan solos** y la app Aldea tiene **Curar a todos** (2 Carins por corazón, el doble en un asedio).
  - Al morir dejan una **lápida**; en un **cementerio** declarado se revive con un **tótem mecanizado II**. Pestaña nueva **Defensa** en la app Aldea.
  - Órdenes rápidas **Sígueme / Quédate aquí** siempre a la vista y **Vuelve a la aldea**.
  - Comando `/caricraft compania asedio`. Protocolo de red 25.
- **Pokémon en las noches de desafío** (CobbleCari, ver `docs/CHALLENGE.md`): hasta 2 Pokémon sacados por jugador atacan a distancia a los mobs del desafío, con daño según su nivel y su mejor ataque que acompaña al refuerzo del desafío (70 %), ventaja de tipo, la mitad de la armadura y de la protección ignoradas y la mitad a los jefes. Los mobs a los que atacan van a por ellos y les quitan PS reales según su defensa; a 0 se debilitan. Ganan experiencia por kill y amistad al superar la noche. Configurable en `challenge.pokemon`. Comando `/caricraft desafio pokemon` para probarlo.
- **Arreglo:** la perforación de armadura del Infusor mecánico no hacía nada (Minecraft reescribe el daño dentro del método); ahora se calcula con el daño de antes de la armadura.
- **Caritech 3: máquinas** (ver `docs/CARITECH.md`):
  - **Acuñadora**: gasta mucha energía (512 E/t) y acuña Carins poco a poco (unos 49 al día). Solo se recoge de noche y se acumula hasta 3 días; la luna llena da ×1,5 y la nueva ×0,5. Dos por dúo. App nueva **Acuñadoras** en la sección Caritech para verlas y recogerlas desde el móvil.
  - **Procesador de menas**: menas (2) y minerales en bruto (1) a **concentrados** (10 tipos), con tolvas.
  - **Técnico de Caritech**: oficio de aldeano nuevo con el **Terminal Caritech** como puesto. Compra concentrados por esmeraldas y, junto al terminal, por Carins al cambio de la Tienda Élite (con el mismo tope diario).
  - **Destilador de pociones**: pociones arrojadizas con cristal, agua (fuente, caldero o tanques de cualquier mod) y **almas** de los mobs del desafío (10 tipos; 3, 6 o 9 almas para normal, larga o II).
  - **Tótem mecanizado** I y II en el Infusor mecánico (el II revivirá aldeanos de la Compañía).
  - Texturas propias de las máquinas, concentrados, almas y la ropa del técnico. Protocolo de red 24.
- **Caritech 2: Infusor mecánico** (ver `docs/CARITECH.md`). Sección nueva **Caritech** en el inicio del CariPhone.
  - App **Infusor mecánico**: se paga en la Tienda (800 Carins) y se estrena entregando 3 bloques de diamante y 3 de esmeralda dentro de la app.
  - **Orbes mecánicos** (objeto nuevo) a la venta en la app (20 Carins o 16 por 280) y a veces en el Mercado; solo con Caritech activado.
  - **Mecanizar al estilo Brotato**: una herramienta de cada tipo por jugador (espada, hacha, pico, pala, azada, arco, ballesta, tridente y maza; sin armaduras). Cada infusión cuesta orbes, sube un nivel hasta el 20 y ofrece 3 estadísticas al azar con rareza (común, rara, épica y legendaria); se elige una y se puede volver a tirar. 14 estadísticas: daño, velocidad de ataque, perforación de armadura, crítico, robo de vida, alcance, daño al desafío, velocidad de minado, alcance con bloques, durabilidad, experiencia, suerte, daño de flecha y ahorro de flechas.
  - **Desmontar** devuelve la mitad de los orbes y libera el hueco; subir de diamante a netherita conserva la mecanización.
  - **Runas de color** (150 Carins): nombre de la herramienta y partículas al golpear de ese color.
  - Protocolo de red 23.
- **Caritech** (ver `docs/CARITECH.md`): energía para Caricraft con la API común de Fabric (**Team Reborn Energy 4.1.0**, la de Oritech y Tech Reborn, MIT, dentro del JAR). Unidad: E.
  - **Cables** de cobre, hierro, oro y diamante (128 a 8.192 E/t) que forman redes y reparten a partes iguales entre las máquinas, también de otros mods. **Kits** para mejorar hasta 16 cables de golpe.
  - **Baterías** de cobre, hierro y diamante (100.000 a 10.000.000 E) con salida por la cara roja.
  - Generadores renovables: **panel solar** y **panel solar avanzado**, **aerogenerador canalizado** (rotor en un tubo con textura animada, más arriba y despejado más energía, más con tormenta) y **resonador de sculk**, una energía nueva que capta las vibraciones de alrededor.
  - **Generador de rancho** (CobbleCari): energía por cada Pokémon en los ranchos cercanos, los eléctricos el triple.
  - **Molino de la aldea** con el oficio nuevo de **molinero** de Caricraft & Compañía (hasta 4 por molino).
  - **Mejoras** de velocidad y de capacidad (hasta 4 de cada una), **llave inglesa** (girar, información y desmontar sin perder nada), circuitos, bobinas y carcasas. Todo con receta, pestaña propia en el creativo y algunas piezas a la venta en el Mercado.
  - Texturas y modelos propios con estilo de mod técnico clásico.
- **Caricraft & Compañía 2** (ver `docs/COMPANY.md`):
  - **Pantalla de interacción** al estilo de Minecraft Comes Alive (código y diseño propios): clic derecho sobre un compañero muestra su modelo en grande, corazones, ánimo, forma de ser y familia, con pestañas para interactuar (charlar, saludar, bromear, halagar, abrazar, coquetear, besar), órdenes, trabajo, familia e información. Lo que contesta sale en un bocadillo.
  - **Forma de ser** (amable, bromista, tímido, gruñón, coqueto, seguro de sí), **ánimo** y **recuerdos**: lo que pasa por CariChat o en persona sale después en lo que dicen.
  - **Bodas** con un compañero (80 corazones y un anillo de boda) o con otro jugador (clic derecho con el anillo o `/marry`, con aceptar y rechazar), divorcio, **bebés** que se llevan en el inventario y se dejan en el suelo, y **niños** que se hacen mayores y pueden trabajar. Los hijos se parecen a su padre o madre compañero.
  - App **Aldea**: inaugurarla y ser **alcalde**, nivel (aldea, pueblo, villa, ciudad) por vecinos y camas, **sueldos e impuestos en Carins**, tesorería, oficios nuevos de **comerciante** (vende lo que sobra en el cofre), **banquero** (sucursal con préstamos) y **minero** (pica la piedra de la aldea sin romperla).
  - App **CariChat**: mensajes con cada compañero y el grupo de la aldea. Contestan por intención (palabras clave, sin IA), recuerdan promesas e insultos, vienen si les llamas y avisan de bodas, nacimientos e impuestos; también charlan entre ellos.
  - Comandos de administración `/caricraft compania corazones|crecer|cerrar_dia`. Protocolo de red 22.
- **El Infusor de encantamientos se abre con nivel 10 en la categoría Infierno** del Desafío Dúo (configurable con `workshop.infuserTier` y `workshop.infuserLevel`). Antes sale con candado y dice qué falta; el Desencantador sigue libre. Ver `docs/WORKSHOP.md`.
- **CobbleCari:** la parte de Pokémon del mod (CobbleCentro, tienda en CobbleDollars, pestaña del Mercado, avisos) pasa a llamarse CobbleCari en todo lo que se ve. Los ids internos y la configuración no cambian. COBBLEVERSE sigue siendo el nombre del modpack.
- **Caricraft & Compañía** (app gratuita Compañía, ver `docs/COMPANY.md`): compañeros propios al estilo de Minecraft Comes Alive, **sin sustituir a ningún aldeano**.
  - Fundas la aldea del dúo con el CariPhone, eliges su cofre (clic derecho con el móvil) y contratas compañeros (150 Carins el primero, hasta 8) con nombre y aspecto propios: las skins se pintan por capas en el cliente, sin imágenes de terceros.
  - Confianza: hablar cada día y regalar (clic derecho con el objeto) da corazones; con 10 aceptan un oficio: **granjero** (cosecha y replanta), **leñador** (solo árboles naturales, replanta), **recolector** (recoge lo tirado, como lo de los ranchos), **pescador** y **guardia** (defiende la aldea, también en las noches de desafío). Llevan lo conseguido al cofre.
  - «Sígueme / Quédate», ficha con su cara, corazones y dónde está, y despedir. Los jugadores no les hacen daño; si caen heridos vuelven a la aldea a los 10 minutos.
  - Configurable en el bloque `company`. Protocolo de red 21.
- **Taller: Infusor de encantamientos y Desencantador** (app gratuita, ver `docs/WORKSHOP.md`):
  - **Clic derecho con el CariPhone** sobre una mesa de encantamientos o un afilador, o la app Taller a 8 bloques o menos.
  - **Infusor:** eliges el encantamiento y su **nivel exacto**; cuesta experiencia según nivel y rareza (Afilado V 11 niveles, Fortuna III 14) y un lapislázuli por nivel. Las estanterías limitan el nivel como en Minecraft. Sin Reparación ni tesoros.
  - **Desencantador:** pasa un encantamiento a un libro por la mitad de niveles y un libro; separa libros con varios encantamientos. Las maldiciones no se pasan.
  - Configurable en el bloque `workshop`. Protocolo de red 20.
- **Ordenar inventario** (ver `docs/SORT.md`): botón pequeño sobre cada inventario ordenable (el tuyo y el del cofre, barril, caja de shulker…), **clic central** sobre un hueco o una tecla configurable. Junta los montones y ordena: herramientas y armaduras, bloques, comida y el resto. No toca la barra rápida ni la armadura, respeta el creativo y deja a Sophisticated con su propio orden. Lo hace el servidor. Protocolo de red 19.
- **Tienda Élite por niveles del Desafío Dúo** (ver `docs/ELITE_SHOP.md`):
  - La app baja a **2.000 Carins**.
  - El catálogo (135 artículos) va en tres niveles: **Superficie** desde el principio (hierro y diamante sencillos, libros de nivel bajo, lo básico), **Infierno** al entrar en el Nether (diamante bien encantado, protección contra el fuego, **pociones**, varas de blaze…) y **Fin** al entrar en el End (netherita con Reparación, élitros, tótems, faro…).
  - Lo chetado cuesta más (espada de netherita 6.500, élitros 9.000, faro 11.000). Lo bloqueado se ve apagado, con qué falta para abrirlo.
  - Configurable con `elite.tierGating`; el catálogo admite `tier` y `potion`. Protocolo de red 18.
- **Libro de misiones v7: grupo «Iniciación»**, el primero del libro, con la Guía de Cobbleverse en un solo capítulo, abierta desde el principio y ordenada en filas por tema. Las misiones conservan su progreso. La misión de ahorro para la Élite pide ahora 2.000 Carins.
- **Libro de misiones v6: la Guía de Cobbleverse crece** con una rama de entrenador (10 misiones, ver `docs/QUESTS.md`):
  - cómo capturar bien (vida, estados, combate y nivel, con los multiplicadores de la fórmula de Cobblemon) y qué Poké Ball usar;
  - las formas de evolucionar (nivel, piedras, intercambio entre el dúo, amistad) y cómo subir la amistad;
  - megaevolución, movimientos Z, Dinamax y Teracristal, con dónde sale cada material;
  - cómo se consiguen los legendarios (Pokéradar y radares de LumyMon, niveles, el Rayquaza variocolor del End);
  - buscar variocolores (probabilidades de Cobbleverse, huevos, fósiles y la brújula de Caricraft).
- **Libro de misiones v5: capítulo «Guía de Cobbleverse»** (grupo Primeros pasos, ver `docs/QUESTS.md`) para quien no conoce el modpack: qué es Cobbleverse, los ranchos (bloque redil, vallar, límite de densidad, **por qué taparlos con bloques opacos** para que Entity Culling quite el lag), los recursos que sueltan (PastureLoot) y dónde consultarlos (Pokédex, wiki, PokeNav, REI), los huevos (Cobbreeding), la tabla de tipos en corto y en combate, la Liga y el level cap, cómo encontrar gimnasios (Guías Cartógrafos y mesas regionales), el Mercader, el PC a distancia (P) y las incursiones. 13 misiones; datos comprobados en la configuración y los JAR de COBBLEVERSE 1.8.0. La escalera de mejoras termina en 9 (el álbum ya no tiene límite).
- **Papelera integrada** (ver `docs/TRASH.md`): hueco de papelera en el inventario y teclas en cualquier inventario, también en cofres y en las mochilas de Sophisticated Backpacks (con montones de miles).
  - Tirar es **eliminar y vender a la vez**, sin menú ni confirmación; lo cobrado sale encima del inventario, del cofre o de la mochila.
  - **Supr** tira el montón que señalas, **Mayús + Supr** todos los de ese tipo, y un clic en el hueco tira lo que llevas cogido. Un clic sin nada (o una tecla configurable) **recupera lo último** y devuelve lo que se cobró.
  - La basura típica (piedra, Netherrack, tierra, grava, carne podrida…) se paga poco: de 0,5 a 1 Carin por 64. Se paga **cada vez menos** (100 % hasta 1.024 de un objeto, 50 % hasta 4.096, 20 % hasta 8.192 y después nada, con aviso), y el dúo tiene un **tope de 150 Carins**. Todo se reinicia en **cada noche de desafío** (o cada 2 días sin desafío).
  - La moneda se elige: Carins, CobbleDollars (₽100 por Carin) o nada, con `/caricraft papelera moneda carins|cobbledollars|ninguna`. El CariPhone y el Trofeo del desafío no se pueden tirar. Configurable en el bloque `trash`. Protocolo de red 17.
- **Intercambio prodigioso con pool grande** (ver `docs/COBBLEVERSE.md`):
  - El Pokémon de otro jugador sale solo un 25 % de las veces (`wonderPlayerChance`). Antes, en un servidor de dos, os tocaba siempre el descarte del otro.
  - El resto sale de una pool con todas las especies de Cobblemon (sin legendarios), repartida por los 18 tipos por igual.
  - Más formas básicas que evoluciones, y nada de evoluciones finales a nivel bajo.
- **Álbum de CariLens sin límite** (ver `docs/CARILENS.md`): por páginas de 12; el móvil solo recibe y descarga la página que se está viendo. La ampliación de álbum solo se vende si el servidor pone un límite. Protocolo de red 16.
- **Dependencias declaradas** (ver `docs/DEPENDENCIES.md`): `fabric.mod.json` marca como opcionales (`suggests`) Cobblemon, CobbleDollars, Radical Cobblemon Trainers, MobsBeGone, FTB Quests y Cobblemon Quests Reloaded. El documento explica qué activa cada una e incluye las dependencias de Oritech y Refined Storage 2 (obligatorias y opcionales) para el servidor.
- **Categorías del Desafío Dúo** (ver `docs/CHALLENGE.md`): Superficie, **Infierno** y **Fin**. Sube para siempre la primera vez que alguien del dúo entra en el Nether o en el End, con título en pantalla, sonido, aviso y crónica. En el Infierno y el Fin la vida de los mobs crece de forma **exponencial** con el nivel (1,6 × 1,07^nivel y 2,4 × 1,09^nivel, tope ×20). También tienen más daño, equipo y efectos varios niveles por delante, Absorción, resistencia al fuego y más élites y hordas, y dan ×1,5 y ×2 Carins. Los jefes también suben.
  - **Superficie suave:** los mobs no pasan de fuerza 15 aunque el nivel siga, y los dúos nuevos tienen **10 días de gracia** (mobs de nivel 2, 3 y 4, sin hordas) para equiparse.
  - La app Desafío muestra la categoría, los días de gracia y cuánto se refuerzan los mobs. Libro v4: misiones «Desafío del Infierno» y «Desafío del Fin», y avisos en las misiones de entrar al Nether y al End.
  - Configurable en `challenge.tiers`, `graceDays`, `overworldCap`, `nether` y `end`. Comandos `/caricraft desafio categoria` y `gracia`. Protocolo de red 15.
- **Tienda Élite, la última app:** solo se puede comprar cuando el dúo tiene **todas las demás apps de pago**. La ficha de la app y la tienda dicen cuáles faltan. La lista se calcula con el catálogo: si salen apps nuevas, a quien ya la tiene **no se le vuelve a bloquear**.
- **Cambio de monedas** en la Tienda Élite (ver `docs/ELITE_SHOP.md`): Carins ↔ esmeraldas (15 / 8 Carins) y Carins ↔ CobbleDollars (12 / 8 Carins por ₽1.000), en los dos sentidos. Comprar siempre cuesta más que vender, y lo que entra en Carins vendiendo tiene un tope de 600 por dúo y día. Todo configurable en `elite.exchange`. Protocolo de red 14.
- **Aviso de misiones por recoger** (ver `docs/QUESTS.md`): cada 10 minutos (`quests.reminderMinutes`, 0 = nunca), quien tenga misiones del libro completadas sin recoger ve un recuadro dorado en el chat con el botón **[Abrir el libro]**, un aviso en la barra de acción, un sonido y un aviso del CariPhone. `/caricraft misiones recordar` lo lanza a mano.
- **Libro de misiones v3: guía en las 1.380 misiones.** Cada una explica qué hacer (si no traía ya su texto), de qué misión de otro capítulo depende, si es opcional y qué recompensa da (Carins del dúo, objetos, experiencia). Antes solo 204 tenían descripción. «Todas las apps» pide ahora las 8 de antes de la Élite, y «¡Tienda Élite abierta!» depende de ella. Se actualiza solo en los libros sin editar.
- **Tienda Élite** (ver `docs/ELITE_SHOP.md`): app de 3.000 Carins para gastar lo que sobra. Catálogo fijo de 82 artículos en cuatro pestañas:
  - **Equipo** encantado al máximo, con Reparación: netherita, diamante, élitros, tridente, arco…
  - **Libros encantados** al nivel máximo.
  - **Recursos a granel:** 64 diamantes, hierro, esmeraldas, frascos de experiencia, netherita…
  - **Especiales** que en Cobbleverse no se consiguen de otra forma: tótems, cajas de shulker, estrella del Nether, faro, varas de blaze, esponjas, miel, huevos, leche…
  - Algunos con límite semanal por dúo. Precios configurables (`elite.priceMultiplier`) y catálogo sustituible (`config/caricraft_elite.json`). Protocolo de red 13.
- Libro de misiones v2: capítulo **Tienda Élite** (ahorrar, abrirla, compras, Carins gastados y objetivos como el faro o el soporte para pociones). Se actualiza solo en los libros sin editar.
- **Libro de misiones para FTB Quests + Cobblemon Quests** (ver `docs/QUESTS.md`): **68 capítulos y 1.361 misiones en 12 grupos**: Primeros pasos; Cobbleverse · Liga Pokémon (Kanto, Johto, Hoenn y Sinnoh con sus medallas y trofeos, entrenadores); Cobbleverse · Coleccionista (capturas, Pokédex, tipos, variocolores, legendarios, iniciales, los Pokémon de cada región, formas regionales, bebés); Cobbleverse · Combate y evolución; Cobbleverse · Vida Pokémon (crianza, fósiles, bayas, cocina, MT, muebles); Desafío Dúo (noches, monstruos, escuadrones, cofres, jefes); Caricraft · CariPhone, · Vida en dúo y · CobbleCentro; Aventura; Vida en el mundo (granja, herrería, redstone, transporte, colores, música, comercio) y Hogar y utilidades. En español, con el inglés de respaldo.
  - Se instala solo en `config/ftbquests/quests` si FTB Quests está presente, y se actualiza solo si nadie lo ha editado (con copia de seguridad). Nunca pisa un libro ajeno. `/caricraft misiones [estado|instalar]`.
  - Los Carins de las misiones van al monedero del dúo y se cobran **una sola vez por dúo** (`/caricraft misiones premio`). Multiplicador `quests.rewardMultiplier`.
  - Estadísticas nuevas `caricraft:*` con el progreso del dúo (también en la pantalla de Estadísticas), que leen las tareas del libro.
  - FTB Quests, FTB Library, FTB Teams y Cobblemon Quests Reloaded son opcionales y se instalan aparte: COBBLEVERSE 1.8.0 no trae sistema de misiones.
- **Hucha del dúo** (app de 300 Carins, ver `docs/ECONOMY.md`): se meten y sacan Carins cuando se quiera, y cada día crecen un 2 % de lo que hubo todo el día (como mucho 40). Protocolo de red 12.
- **Taller del CobbleCentro** (ver `docs/COBBLEVERSE.md`):
  - **Entrenador personal:** sube un nivel a un Pokémon con experiencia de verdad por 10 + su nivel en Carins, hasta 5 al día y nunca por encima del level cap de RCT.
  - **Mejoras del CobbleCentro** con Carins: Centro rápido (espera de 10 y 5 min), Más expediciones (2 y 3 a la vez) y Radar variocolor (240 y 320 bloques).
- **Limpieza del suelo contra el lag** (ver `docs/CLEANER.md`): cada 15 minutos (configurable: 10, 20…) se retiran los objetos tirados, los orbes de experiencia y las flechas sueltas de las zonas cargadas. Avisa un minuto antes, a los 30 s y con cuenta atrás en la barra de acción.
  - No toca lo que suelta un jugador al morir (Lenient Death lo guarda 15 minutos), lo recién tirado, los objetos con nombre ni la lista protegida (CariPhone, trofeos, élitros, netherita, cajas de shulker…).
  - Comandos `/caricraft limpieza [ahora]`.
- **Racha diaria, eventos semanales y Vitrina** (ver `docs/ROUTINE.md`). Protocolo de red 11.
  - **Racha diaria:** cada día en que el dúo reclama una misión. Paga más cada día de la semana de racha (15 → 100 Carins el séptimo). Bonus de dúo del 50 % si los dos jugáis ese día, y un protector que perdona un día perdido por semana.
  - **Eventos semanales en rotación:** minera, desafío, exploradora, Pokémon, cazadora y artesana. Cada uno da una ventaja (×1,5 en ciertas misiones, experiencia del desafío o caza del día) y tiene una meta del dúo con premio a la mitad y al completarla.
  - **Vitrina** (app gratuita): 16 medallas con bronce, plata y oro que pagan Carins (cuenta lo que ya habíais hecho) y los trofeos de los jefes.
  - Tarjetas de racha y de evento en el Inicio del CariPhone.
- **Jefes del desafío** (ver `docs/CHALLENGE.md`): cada 5 niveles, un mob gigante y reforzado aparece en la siguiente noche de desafío, con barra de jefe. Al derrotarlo da el ítem nuevo **Trofeo del desafío** (con el nombre del jefe y del dúo), Carins, experiencia y botín. Si amanece, vuelve otra noche. Son mobs del desafío, así que conviven con MobsBeGone.
- Comandos: `/caricraft desafio jefe` y `/caricraft rutina [evento|racha]`.
- **Bloque Cobbleverse del dúo** (ver `docs/COBBLEVERSE.md`, «Para el dúo»). Pestañas nuevas del CobbleCentro: Caza del día, Pokédex dúo y Expediciones. Protocolo de red 10.
  - **Aviso de variocolor con brújula:** si aparece un variocolor salvaje cerca de uno de los dos, ambos reciben un aviso y una flecha en la barra de acción que lleva hasta él (no choca con CobbleNav). Se apaga en Ajustes.
  - **Centro Pokémon de bolsillo:** cura todo el equipo por ₽1.500, cada 15 minutos.
  - **Caza del día:** tres objetivos de captura al día para el dúo. El **bonus de dúo** solo llega si cada uno aporta al menos 3 capturas, y hay **premio semanal** por 4 cazas en dúo. ₽ para cada uno y Carins al monedero.
  - **Pokédex del dúo:** vitrina variocolor con modelos 3D, legendarios, capturas más raras y 18 metas compartidas con premio. No sustituye a la Pokédex de Cobblemon.
  - **Expediciones:** un Pokémon se va 1, 4 u 8 horas reales y vuelve con algo de ₽ y objetos. Ingreso pasivo pequeño a propósito y 3 al día.
  - Opción `levelCapSpawns` (**desactivada**: por defecto los niveles de los salvajes quedan como en Cobbleverse). Si se activa, las apariciones respetan el level cap de RCT y los legendarios esperan a cap 60. El CobbleCentro muestra tu level cap.
  - Comandos de administración para probarlo: `/caricraft cobbleverse variocolor|expediciones|captura|herir|cap`.
- **Cofres del desafío por el mundo** (ver `docs/CHALLENGE.md`): de vez en cuando, de día o de noche, aparece cerca del dúo un cofre en un sitio que no pisa estructuras ni construcciones (columna de luz morada, aviso y brújula en la app). Se gana con una **emboscada** de mobs por oleadas según el nivel, o, con Cobblemon, venciendo o capturando a un **Pokémon guardián**. Botín con **equipo encantado**, objetos de Cobblemon, a veces un Pokémon, Carins y experiencia. Si nadie lo gana, se desvanece. `/caricraft desafio cofre [emboscada|guardian]`.
- **Nivel del desafío por experiencia:** las kills (más las élite), los escuadrones, los cofres y las noches superadas dan experiencia; cuantas más kills en una noche, antes sube. Barra de experiencia en la app y aviso al subir. Los dúos existentes conservan su nivel.
- **Limpieza total al amanecer:** al acabar la noche desaparecen todos los mobs del desafío (también los lejanos o en zonas sin cargar), sin contar como kill ni soltar nada, y cada 10 s se retiran los que sobren. Ya no ocupan el límite de entidades de Cobblemon.
- Las kills de tus **Pokémon sacados** (y otras mascotas) cuentan como tuyas.
- **Regalo misterioso: 2 al día**, que vuelven a las **00:00 de la zona horaria del servidor** (`timeZone`, por defecto Europe/Madrid). Esa misma medianoche rige ahora las ofertas del Mercado y de Cobbleverse y las misiones diarias y semanales. Protocolo de red 9.
- **Suerte en el CobbleCentro** (ver `docs/COBBLEVERSE.md`), todo en CobbleDollars y decidido en el servidor:
  - **Cajas** Poké, Ultra y Maestra con premios por rareza (objetos, dinero, Pokémon, variocolor, pseudolegendarios, Master Ball), probabilidades a la vista y ruleta animada.
  - **Tragaperras** con 3 apuestas, 30 tiradas al día y premio gordo ×200. Devuelve el 91,5 % a la larga y lo dice en pantalla.
  - **Mejoras de Pokémon:** IV más bajo a 31, +5 niveles y amuleto variocolor (8 %).
  - **Fusiones de objetos:** Poké → Super → Ultra Balls, Master Ball (10 %), caramelo raro y Parche habilidad (35 %).
  - Configurables por partes (`crates`, `slots`, `upgrades`, `fusions`) y en el catálogo. Los catálogos de servidor anteriores reciben las secciones nuevas. Protocolo de red 8.
- **CobbleCentro** (con `cobbleverse.enabled`; ver `docs/COBBLEVERSE.md`):
  - App nueva del CariPhone que abre una pantalla grande con los **modelos 3D de los Pokémon**, como el PC de Cobblemon: inicio con el equipo, tienda, intercambio prodigioso y venta.
  - Los modelos giran al pasar el ratón. Sin Cobblemon en el cliente se ve una Poké Ball.
  - Botón para abrirlo desde la pestaña Cobbleverse del Mercado.
- **Intercambio prodigioso diario:** envías un Pokémon del equipo y recibes uno al azar de los que han enviado otros jugadores, o de «un entrenador lejano» si no hay. Animación de la Poké Ball y aviso al dueño cuando su Pokémon llega a otro jugador. Configurable (`wonderTrade`, `wonderTradesPerDay`, `wonderShinyChance`, `wonderPoolSize`). Protocolo de red 7.
- 2 consejos nuevos sobre el CobbleCentro y el intercambio prodigioso.
- `tools/cobblemon_qa.py`: QA con un cliente y un servidor de producción con Cobblemon y CobbleDollars reales.
- **Nuevo modelo 3D del CariPhone** con el diseño del autor (rojo y morado, pantalla de apps, botones laterales y textura de 128×128). Ajustado para verse bien en la mano, en tercera persona y en el inventario.
- **Cobbleverse en el Mercado** (`cobbleverse.enabled`, desactivado por defecto; ver `docs/COBBLEVERSE.md`):
  - Pestaña nueva con el saldo de CobbleDollars.
  - **Regalo misterioso diario**: objetos, Pokémon (a veces variocolor), CobbleDollars o Carins.
  - **Tienda en CobbleDollars**: 6 ofertas al día de un catálogo de 24. Hay Pokémon variocolor, con movimientos que no podrían aprender o con 6 IV perfectos, y objetos raros como la Master Ball o el Parche de habilidad.
  - **Venta de Pokémon del equipo** por CobbleDollars, con confirmación doble y límite diario. Precio según nivel, rareza, IV y variocolor; los legendarios no se venden.
  - Integración con CobbleDollars por reflexión, sin redistribuir nada (ADR-006). Catálogo configurable en `config/caricraft_cobbleverse.json`.
  - `/caricraft cobbleverse prueba` comprueba la integración en el servidor. Configuración versión 3 y protocolo de red 6.
- **Escuadrones con botín en el Desafío Dúo:**
  - De 1 a 3 escuadrones por noche según el nivel. Cada uno tiene de 3 a 7 mobs con un capitán y protege un cofre que no se abre ni se rompe hasta derrotarlos.
  - Al derrotarlo: botín por niveles (tablas de botín propias, cambiables con datapack), 40 + 5 × nivel Carins y una crónica.
  - Aviso con distancia y dirección, columna de llamas sobre el cofre y «Botines de esta noche» con brújula en la app Desafío.
  - Al amanecer desaparecen los botines no ganados.
  - Protocolo de red 5.
- **Avisos, consejos y barra del desafío:**
  - Notificaciones propias con el teléfono cerrado: tarjeta con sonido arriba a la derecha, debajo de las barras de jefe. Sustituye a los avisos emergentes del juego.
  - Consejos del CariPhone por el chat cada 15 min: 22 consejos que no se repiten y solo los que vienen a cuento. Se desactivan en Ajustes; `/caricraft consejo` muestra uno.
  - Barra de jefe del Desafío Dúo: aviso amarillo antes de anochecer y barra roja con nivel, oleada, bajas y tiempo hasta el amanecer. Sustituye al indicador anterior.
  - Protocolo de red 4.
- **CariPhone personal, único e indestructible** (`phone.personal`, activado por defecto):
  - Cada jugador tiene su CariPhone, ligado a él con número de serie. La descripción muestra el dueño.
  - No se puede tirar ni guardar en contenedores, marcos, soportes, allays ni vasijas.
  - No cae al morir: vuelve al reaparecer.
  - Duplicados, teléfonos ajenos y de series anteriores se retiran solos.
  - Si falta, el servidor da otro a los 3 s y el anterior deja de valer.
  - Resiste fuego y lava.
  - Sin receta ni pestaña de creativo.
- **CariPhone ordenado:**
  - Inicio por secciones (Día a día, Dúo, Aventura, Sistema) en 4 columnas.
  - Fila de avisos con acceso directo: petición de viaje, invitación, desafío y misiones por cobrar. Globo «!» en Desafío Dúo.
  - Navegación con historial: la flecha, Esc y el botón lateral del ratón vuelven a la página anterior con su desplazamiento; el botón de inicio vacía el historial.
  - Tienda ordenada: primero lo que se puede comprar, al final lo que ya tienes, con contador por sección.
- **TP Dúo (nueva app, 300 Carins):**
  - Los viajes con el compañero salen de CariCamp y pasan a una app propia.
  - Tarjeta del compañero con su cara, bioma, dimensión, distancia y brújula; botones Ir/Traer; peticiones con barra de tiempo; cuenta atrás y pasos de cómo funciona.
  - CariCamp baja a 400 Carins y queda para el campamento. La espera entre viajes es compartida.
  - Migración de guardado (esquema 2): quien ya tenía CariCamp recibe TP Dúo.
  - Protocolo de red 3.
- **CariBox:**
  - Cofre compartido del dúo que se abre desde el teléfono en cualquier lugar.
  - 27 huecos ampliables hasta 54.
  - Se guarda con el estado del mundo; fusión al vincularse y cierre seguro al ampliar.
- **Viajes estilo /tpa en CariCamp:**
  - «Ir» hasta el compañero o «Traer» al compañero, siempre con su aceptación (teléfono, botones clicables en el chat o `/tpduo aceptar`).
  - Petición que caduca a los 60 s y cuenta atrás de 3 s sin moverse; se cobra al llegar.
  - El viaje al campamento también tiene cuenta atrás.
  - Comandos `/tpduo` y `/caricraft viaje`.
- **Desafío escalado:**
  - Un nivel por noche superada (hasta 30) y 3 oleadas por noche.
  - Equipo hasta netherita con encantamientos crecientes y efectos (velocidad, fuerza, resistencia, regeneración).
  - Élites que brillan, con nombre y triple recompensa, y hordas.
  - `/caricraft desafio nivel <n>`.
  - Migración automática de `config/caricraft.json` (versión 2).
- **CariLens:**
  - Álbum de fotos compartido del dúo: captura sin interfaz, vista previa con pie de foto, subida troceada y validada, y archivos en el mundo del servidor.
  - Ampliaciones de álbum (mejoras compradas por niveles en la Tienda).
- **CariCamp:**
  - Campamento del dúo en una hoguera encendida y brújula hacia el campamento y el compañero.
  - Viajes de pago (30/50 Carins) con espera de 5 min, bloqueados en noche de desafío.
- **Mercado:**
  - 8 ofertas diarias de 33 objetos vanilla con stock diario por dúo.
  - Opción `market.includeCobblemonItems` (desactivada) para 13 objetos de Cobblemon.
  - Lista personalizable en `config/caricraft_market.json`.
- **Desafío Dúo:**
  - Una noche de desafío obligatoria cada 3, que se puede adelantar desde la app; no se puede dormir.
  - Mobs vanilla equipados y reforzados por niveles (1–5), indicador en pantalla, Carins por mob y por sobrevivir, y 9 misiones de caza.
  - Preparación automática de MobsBeGone (`/caricraft desafio preparar`). Protocolo de red 2.

## 0.1.0 (2026-11-24)
- Kit inicial adaptado: el proyecto pasa a llamarse **Caricraft Mod**, la moneda **Carins** y el objetivo es COBBLEVERSE 1.8.0.
- M0: auditoría de COBBLEVERSE 1.8.0, de funcionalidades del modpack y de la API de Cobblemon 1.8.4; registro de riesgos.
- M1: arquitectura aprobada y ADR 001–005 (plataforma, autoridad del servidor, propiedad, modelo económico, persistencia y red).
- M1 base Fabric: proyecto Gradle 8.14.3 + Loom 1.11.8 con versiones fijadas, ítem CariPhone (receta y textura propias), tecla para abrir el teléfono, configuración `config/caricraft.json`, payloads de red tipados y CI de GitHub Actions.
- M3–M6 núcleo: dominio en Java puro con 46 tests. Incluye Carins con ledger e idempotencia, tienda (apps del grupo y temas personales), 26 misiones por defecto (individuales, cooperativas, diarias, semanales e hitos), vínculo de dúo con fusión y reparto, crónicas con notas, exploración de biomas y persistencia NBT versionada.
- M2/M4 servidor y CariPhone:
  - Persistencia en `data/caricraft.dat` y acciones del teléfono validadas con límite de frecuencia.
  - Seguimiento de distancia, biomas, bloques picados, fabricación y criaturas derrotadas.
  - Teléfono inicial al entrar y avisos emergentes.
  - Comandos `/carins` y `/caricraft`.
  - Interfaz completa del CariPhone: inicio, misiones, cartera, dúo, tienda, ajustes con 4 temas, crónicas, exploración, estadísticas y pantalla de app bloqueada.
  - Herramienta de QA visual solo para desarrollo.
- M8 Cobblemon:
  - Adaptador opcional para capturas, evoluciones y victorias (no cuenta PvP), con crónicas de primera captura, variocolor y legendarios.
  - Probado en un servidor COBBLEVERSE 1.8.0 real: 251 mods, Java 21.
  - Script `tools/cobbleverse_server_test.py`.
- M9 QA y balance:
  - 52 tests.
  - Partida real automatizada con dos clientes.
  - Informes `docs/QA_REPORT.md` y `docs/BALANCE_REPORT.md`.
  - Capturas en `docs/img/cariphone.png`.
