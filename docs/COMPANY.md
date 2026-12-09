# Caricraft & Compañía

Compañeros propios para la aldea del dúo, al estilo de Minecraft Comes Alive pero **sin tocar a ningún aldeano**: ni los de Minecraft ni los de Cobblemon o Cobbleverse se sustituyen. Son una entidad nueva (`caricraft:companion`) con nombre, aspecto, forma de ser, oficio y confianza.

Se manejan desde tres apps gratuitas del CariPhone (sección «Dúo») y en persona:

| Dónde | Para qué |
|---|---|
| **Pantalla del compañero** (clic derecho sobre él) | Charlar, bromear, abrazar, coquetear… Órdenes, oficio, pedir matrimonio, tener hijos y su ficha |
| App **Compañía** | Tu familia, la aldea y la ficha de cada uno |
| App **Cari & Company** | Gestión: oficios, puestos, camas, convocar, construcciones y el tablón «Buscan aldea» |
| App **Aldea** | Inaugurarla y ser alcalde: nivel, comercio, banco y oficios |
| App **CariChat** | Mensajes con cada compañero y el grupo de la aldea |

El código es nuestro (no se ha copiado nada de MCA, que es GPL-3.0) y las skins también: se pintan en el cliente a partir de la semilla de cada compañero, sin imágenes de terceros. No hay IA ni servicios externos: lo que dicen sale de frases escritas a mano.

![App Compañía](img/compania_app.png)

## Cómo empezar
1. **Fundar la aldea**: en la app Compañía, «Fundar la aldea aquí» (o inaugurarla directamente en la app Aldea). El centro es donde estás y el radio, 48 bloques (`company.villageRadius`). «Mover la aldea aquí» la cambia de sitio (y hay que volver a elegir el cofre).
2. **Elegir el cofre**: clic derecho con el CariPhone en un cofre o barril de la aldea. Ahí dejarán los compañeros lo que consigan.
3. **Convencer a vecinos nuevos**: los aldeanos no aparecen solos. En **Cari & Company → Tablón** hay gente que busca aldea; se le escribe por CariChat y, si se le convence, llega la noche siguiente (ver «Reclutamiento»). Como mucho 8 vecinos por dúo (`maxCompanions`); los hijos no cuentan.

## Pantalla del compañero
![Pantalla de interacción](img/compania_pantalla.png)

**Clic derecho con la mano vacía** (o con el CariPhone o un anillo de boda) sobre un compañero. A la izquierda, el compañero en grande con su oficio, su **forma de ser**, los corazones, el **ánimo**, la confianza y su pareja o sus padres. A la derecha, cinco pestañas:

| Pestaña | Qué hay |
|---|---|
| Interactuar | Charlar, saludar, bromear, halagar, abrazar, coquetear y besar |
| Órdenes | Sígueme / Quédate, escribirle por CariChat y ver su ficha en el móvil |
| Trabajo | Darle o quitarle un oficio, con lo que ha trabajado hoy y su último sueldo |
| Familia | Pedirle matrimonio; si es tu pareja, tener un bebé o divorciarte |
| Información | Su forma de ser y qué le gusta, oficio, tareas de hoy y dónde está |

Lo que contesta sale en un bocadillo encima de la pantalla. Hay que estar a **8 bloques o menos** (`interactRange`).

### Interacciones
Cada una sale bien o mal. La probabilidad depende de los corazones, el ánimo, su forma de ser y cuántas veces le has dado la lata hoy:

| Interacción | Pide (corazones) | Bien | Mal |
|---|---|---|---|
| Charlar | — | +2 | -1 |
| Saludar | — | +1 | -1 |
| Bromear | 0 | +3 | -3 |
| Halagar | 0 | +3 | -2 |
| Abrazar | 30 | +4 | -3 |
| Coquetear | 20 | +5 | -4 |
| Besar | 60 | +7 | -6 |

- Por debajo de lo que pide casi siempre sale mal (5 %).
- Con tu pareja, coquetear y besar salen mucho mejor.
- Como mucho **15 corazones al día** por jugador y compañero (`interactHeartsPerDay`); a partir de la sexta interacción del día cuesta más que salga bien.
- Coquetear con quien está casado con otra persona siempre sale mal (-8). Si tu pareja es un compañero y te ve coquetear con otro, se pone **celosa**: pierde corazones y te lo recuerda.
- Con los niños no se coquetea ni se besa.

### Forma de ser y ánimo
Cada compañero tiene una forma de ser fija:

| Forma de ser | Le gusta | Le cuesta |
|---|---|---|
| Amable | Charlar, abrazos | — |
| Bromista | Chistes | Halagos |
| Tímido | Saludar, halagos | Abrazos, coquetear |
| Gruñón | — | Chistes (mucho), charlar, abrazos |
| Coqueto | Coquetear, besos | — |
| Seguro de sí | Halagos | — |

El **ánimo** va de -10 a 10 y vuelve solo a 0 (un punto cada media hora). Suben el ánimo lo que sale bien, los regalos, la boda y los bebés. Lo bajan lo que sale mal, caer herido, los insultos, los divorcios y los impuestos altos. Cuanto mejor ánimo, mejor salen las interacciones.

### Recuerdos
Se acuerdan de lo que pasa (los 16 últimos recuerdos) y lo dicen al charlar o saludar en persona:
- Lo que les prometiste por CariChat («¿Y la tarta que me prometiste?»). Si cumples con un regalo, dan **3 corazones más**.
- Un insulto por el chat: hasta que no les vuelvas a caer bien, te lo recuerdan y todo sale peor.
- Un «te quiero» de su pareja, un regalo de ayer, un halago, si les llamaste y vinieron, o si te vieron coquetear con otra persona.

## Familia
### Boda con un compañero
1. Fabrica un **anillo de boda**: un diamante encima de tres lingotes de oro en forma de aro.
2. Gánate su confianza hasta **80 corazones** (`marryHearts`).
3. En su pantalla, pestaña Familia, «Pedir matrimonio» con el anillo en el inventario.

El anillo queda grabado con su nombre y la fecha. Ninguno de los dos puede estar casado. Un compañero casado no se puede despedir.

### Boda con otro jugador (/marry)
- **Clic derecho con el anillo sobre otro jugador**, o `/marry <jugador>`. Le sale en el chat la petición con **[Aceptar]** y **[Rechazar]** (también en la app Compañía). Tiene un minuto.
- Al aceptar, el anillo de quien lo pidió queda grabado y quien acepta recibe el suyo. Fuegos artificiales y aviso para todo el servidor.
- `/marry aceptar|rechazar|divorcio|bebe` (o `accept|deny|divorce|baby`).

### Bebés
| Con quién | Cómo |
|---|---|
| Pareja compañero | En persona: su pantalla, Familia, «Tener un bebé» |
| Pareja jugador | `/marry bebe` o «Pedir un bebé» en la app Compañía; la pareja acepta |

- El **bebé** va al inventario. No cabe en sacos ni cajas, no se tira a la papelera y, si cae al suelo, no desaparece.
- Clic derecho al aire lo acuna. A los **20 minutos** (`babyGrowMinutes`) ya puede ir al suelo: clic derecho en un bloque y se convierte en un **niño** de la aldea.
- El niño se parece a su padre o madre compañero (piel, pelo y ojos). Es más pequeño, no trabaja y solo sigue a sus padres.
- A las **2 horas** (`childGrowMinutes`) **se hace mayor**: puede tener oficio como cualquier otro.
- Hasta **6 hijos** por dúo (`maxChildren`, contando bebés, niños y mayores) y una hora entre bebés de la misma pareja (`babyCooldownMinutes`).
- Los hijos son de la familia: no se pueden despedir y no cuentan para el máximo de contratados.
- Un bebé copiado o ya usado no vale: el servidor guarda cada bebé por su id.

### Divorcio
Desde la pantalla de la pareja, la app Compañía o `/marry divorcio`. El compañero pierde **40 corazones** (`divorceHearts`) y lo recuerda.

## Oficios

![Granjera con sombrero de paja junto al trigo y guardia con malla y espada](img/compania_trabajando.png)

Hacen falta **10 corazones** (`jobHearts`) para darle un oficio. Trabajan dentro de la aldea y llevan lo que consiguen al cofre:

| Oficio | Qué hace | Ropa y herramienta |
|---|---|---|
| Granjero | Cosecha los cultivos maduros, los vuelve a plantar y guarda la cosecha | Peto vaquero, sombrero de paja, azada |
| Leñador | Tala **árboles de verdad** (troncos sobre tierra con hojas naturales), replanta y guarda la madera | Cuadros rojos, hacha |
| Recolector | Recoge los objetos tirados por la aldea (lo de los ranchos, por ejemplo) | Chaleco verde |
| Pescador | Pesca en el agua de la aldea | Chubasquero, gorro, caña |
| Guardia | Ataca a los monstruos que entren en la aldea | Malla, tabardo, espada y casco |
| **Minero** | Pica en la piedra al descubierto de la aldea (una cantera o la pared de una cueva) **sin romperla**: cada 20 s saca piedra y, a veces, carbón, cobre, hierro, oro o, muy rara vez, un diamante | Casco con lámpara, tirantes, pico |
| **Comerciante** | Cada minuto vende lo que sobra en el cofre de la aldea (deja 64 de cada cosa) y el dinero va a la tesorería | Túnica morada con oro, esmeralda |
| **Banquero** | Atiende la sucursal del banco junto al centro de la aldea | Traje oscuro con corbata, libro |
| **Molinero** | Gira la manivela del **molino de la aldea** (Caritech) y genera energía: 16 E/t por molinero, hasta 4 por molino (`docs/CARITECH.md`) | Delantal enharinado, gorra, palanca |
| **Cantero** | Pica en la cantera **sin romperla**: piedra, andesita, diorita, granito, grava, toba y pedernal | Pico |
| **Cuidador** (CobbleCari) | Cuida los Pokémon del **redil** de la guardería: +2 de amistad y 20 de experiencia a cada uno de vez en cuando | — |
| **Cazador** (CobbleCari) | Sale de caza desde su puesto y trae materiales que en COBBLEVERSE dan los Pokémon: plumas, cuero, cuerda, huesos, piel de conejo, tinta y, rara vez, slime o perla de ender | Arma |
| **Bongurero** (CobbleCari) | Coge los **bonguris maduros** de los árboles de la bonguriera (vuelven a crecer) y los guarda | — |
| **Crupier** (casino) | Lleva el **casino** y su club de entrenadores Pokémon (`docs/CLUB.md`). Sin crupier, el casino no abre | Chaleco granate, papel |

Comerciante, banquero y crupier necesitan la aldea **inaugurada**, y solo puede haber un banquero y un crupier. Los oficios de CobbleCari solo salen con Cobblemon instalado.

## Cofre comunitario
![Cofre comunitario con trigo y semillas](img/cofre_comunitario.png)

Los trabajadores dejan **2/5 (40 %) de lo que producen** en el cofre comunitario de la aldea, y el resto en el cofre de la aldea, como siempre. Cuenta para granjero, leñador, pescador, minero, cantero, bongurero, cazador y lo que recoge el recolector. El 40 % es de media: en una cosecha de 3, a veces van 2 y a veces 1.

- **Bloque «Cofre comunitario»**:
  - se fabrica con 4 troncos, 2 barriles, 1 cofre, 1 lingote de oro y 1 esmeralda;
  - se pone **dentro de la aldea**.
- **Solo lo abren los dueños de la aldea**, los jugadores del dúo. Los trabajadores solo depositan.
- **No guarda nada dentro**: es la ventanilla del almacén comunitario, que vive en el servidor.
  - Romperlo no suelta nada.
  - Varios cofres comunitarios en la aldea abren el mismo almacén.
  - Un cofre comunitario fuera de la aldea no abre nada.
- **Cabe muchísimo**: hasta 1.000 cosas distintas (`communalMaxTypes`) y hasta mil millones de cada una. Guarda también los objetos con datos, como un libro encantado pescado.
- **Pantalla**: cuadrícula con buscador y la cantidad de cada cosa.
  - Clic saca un montón.
  - Clic derecho saca medio montón.
  - **Mayús + clic** saca todo lo que quepa en el inventario.
  - Hay que estar a 8 bloques del cofre abierto.
- **Unirse a otro dúo**: lo del cofre comunitario de quien se une pasa al del dúo.
- La app **Aldea** (resumen) dice cuánto hay y lo último que produjeron fuera de carga.

## Trabajo sin chunks cargados
Cuando la aldea no está cargada (no hay nadie cerca), los trabajadores **siguen produciendo, calculado**. No hace falta cargar los chunks para que trabajen, que es lo que da lag.

- **Mientras están cargados**, el servidor apunta cuánto tiempo trabajan y qué producen: sus últimas 2 h de trabajo. Ese es su ritmo, y depende de lo grande que sea su granja, cantera o muelle.
- **Fuera de carga** producen lo mismo a ese ritmo:
  - con un tope de 1.200 objetos por hora y trabajador (`offlineMaxPerHour`);
  - solo con el servidor encendido.
- **Al cerrar el día** (a las 00:00) se reparte lo producido:
  - **2/5 al cofre comunitario**;
  - **el resto al cofre de la aldea**, de donde vende el comerciante, en cuanto ese cofre esté cargado y tenga sitio. Entra de 27 montones en 27 montones.
  - Lo que espera en esa cola tiene un tope de 20.000 objetos (`pendingMarketMax`); lo que pasa va al comunitario.
  - Llega un aviso con lo que han hecho.
- Primero **hay que verles trabajar unos 20 minutos** cargados (`offlineMinObservedMinutes`). Con menos tiempo, la primera cosecha de un campo ya maduro daría un ritmo inflado. Si cambian de oficio, el ritmo empieza de cero.
- No producen fuera de carga:
  - si estaban siguiendo a alguien, heridos o sin herramienta o puesto cuando se les vio por última vez;
  - el recolector (recoge lo que hay en el suelo, no produce);
  - los oficios sin objetos: guardia, comerciante, banquero, molinero, cuidador y crupier.
- Fuera de carga la herramienta no se gasta.
- Las unidades de trabajo calculadas cuentan para el sueldo del día si los sueldos están activados.

**Rendimiento con muchos vecinos**:
- Cada trabajador busca trabajo solo en la zona de su puesto.
- Guarda una lista con los 32 sitios más cercanos y la va gastando antes de volver a buscar.
- Entre todos los vecinos hay **como mucho 4 búsquedas por tick**; los demás esperan unos ticks.
- Antes, cada trabajador recorría unos 4.000 bloques cada 2 ticks justo después de trabajar.

## Construcciones, puestos y herramientas
**Todos los oficios necesitan su puesto**: una construcción de su tipo declarada en la aldea. Sin ella no se le puede dar el oficio, y si se queda en ruinas, deja de trabajar hasta que se arregle. Trabajan **dentro de la zona** de su puesto (el radio de la construcción), no por toda la aldea.

| Construcción | Puesto de | Pide alrededor (radio) | Capacidad: cuanto más, más trabajo |
|---|---|---|---|
| Casa | — (camas) | 1 cama, 1 puerta y 1 luz (5) | Camas |
| Cementerio | — (revivir) | 9 de tierra al aire, 4 vallas y 1 luz (6) | Tierra |
| Granja | Granjero | 9 de cultivo, 1 de agua y 1 cofre (6) | Tierra de cultivo (máx. 80 por tamaño) |
| Aserradero | Leñador | 1 mesa de trabajo, 1 cofre y 4 troncos (8) | Troncos |
| Muelle | Pescador | 12 de agua y 1 cofre (6) | Agua |
| Mina | Minero | 30 de piedra natural, 1 luz y 1 cofre (6) | Piedra |
| Cantera | Cantero | 25 de piedra natural y 1 cofre (7) | Piedra |
| Cuartel | Guardia | 2 camas y 1 campana (5) | Camas |
| Mercado | Comerciante | 2 barriles y 1 cartel (5) | Barriles |
| **Banco** | Banquero | 1 atril, 1 bloque de oro y 1 cofre (5) | Oro |
| Molino | Molinero | 1 molino de Caritech (5) | Molinos |
| Almacén | Recolector | 2 cofres y 1 barril (5) | Cofres |
| Guardería (CobbleCari) | Cuidador | 1 redil de Cobblemon y 4 vallas (7) | Rediles (máx. 2 por tamaño) |
| Puesto de caza (CobbleCari) | Cazador | 1 mesa de flechas y 1 cofre (5) | Mesas de flechas |
| Bonguriera (CobbleCari) | Bongurero | 4 bonguris en sus árboles y 1 cofre (7) | Árboles de bonguri (máx. 8 por tamaño) |
| **Casino** (CobbleCari + Caritech, aldea nivel 3) | Crupier | 1 terminal del club (con energía siempre), 4 luces y 1 cartel (7) | Luces |

- **Declarar:** con el **planificador** (abajo), en la app **Aldea → Obras** o **Cari & Company → Edificios** (son la misma pantalla).
- **Ampliar:** cada construcción se puede ampliar hasta el **tamaño 4**; cada tamaño suma **2 bloques de radio** y cuesta **150 Carins por tamaño** (150, 300 y 450). Más zona es más trabajo: una bonguriera ampliada con más árboles da más bonguris; una granja más grande, más cosecha.
- **Máximo de capacidad:** la granja cuenta hasta **80 de tierra de cultivo** por tamaño (un campo de 9×9 con su agua cabe en el tamaño 1), la bonguriera **8 árboles de bonguri** por tamaño y la guardería **2 rediles** por tamaño. Lo que pasa del máximo no cuenta y el vecino trabaja solo en lo más cercano al centro (por anillos: se queda con los anillos alrededor del centro que caben enteros; al bongurero se le suman 2 bloques porque los bonguris cuelgan alrededor del tronco). Ampliar sube el máximo. Las demás no tienen máximo: su radio es el límite.
- Cada día se vuelven a comprobar (si su zona está cargada) y se recalcula la capacidad. Si ya no cumplen, quedan **en ruinas**.

### Planificador
En **Aldea → Obras** (también antes de inaugurarla) o **Cari & Company → Edificios**:
- **Planificar una construcción:** pulsa su tipo. Se abre su tarjeta con cada requisito (✔/✘, lo que hay y lo que pide) y **dónde está lo más cercano** de cada uno visto desde donde estás («a 5 m al NE ↑2»), la capacidad con su máximo y si se puede declarar o qué lo impide (fuera de la aldea, zona sin cargar…).
- **En el mundo:** el contorno de la zona (verde si cumple, amarillo si falta algo), el centro en blanco y los bloques que cuentan con el color de su requisito, **a través de las paredes**. Lo que sobra del máximo sale en **naranja**, con otro contorno hasta donde cuenta. De los grupos de muchos bloques (piedra, agua, tierra, troncos) solo se marcan mientras faltan.
- **HUD:** con el CariPhone cerrado, la lista corta arriba a la izquierda (se actualiza cada medio segundo).
- **Centro:** va contigo hasta que pulsas **Fijar centro**; con el centro fijado puedes alejarte y **Declarar** desde cualquier sitio mientras esa zona esté cargada. **Que me siga** lo suelta otra vez. Si ya hay una del mismo tipo con el centro en la zona, avisa de que la sustituye (vuelve al tamaño 1).
- **Declaradas:** **Ver** abre su zona y su lista; **Comprobar** la vuelve a mirar ya (si cumple, deja de estar en ruinas sin esperar al día siguiente) y **Ampliar** como siempre.
- **Cerrar** quita el plan; también se cierra al salir del servidor. El servidor mira la zona y decide todo: el cliente solo enseña lo que le llega.
- Si hay varias del mismo tipo, cada vecino trabaja en la más cercana.

### Herramientas
- Los oficios que la usan necesitan su **herramienta** en el equipo del vecino (botón **Equipo**, hueco 6): **azada** el granjero, **hacha** el leñador, **pico** el minero y el cantero, **caña** el pescador y **arma** (hueco 5) el guardia y el cazador.
- **Se gasta con el trabajo.** Cuando se rompe, llega un aviso y el vecino deja de trabajar hasta que le des otra.
- Los vecinos que ya trabajaban antes de esta versión reciben **una herramienta de regalo** la primera vez. Con `freeTools` activado no hace falta ninguna (como antes).

### Casas y camas
- Una **casa** declarada ofrece sus camas. En **Cari & Company → Vecinos** se elige la cama de cada uno; no se puede dar una cama que ya es de otro.
- De noche, si no está defendiendo, cada vecino **vuelve a su cama**. Sin cama, duerme donde puede.

## App Cari & Company
La app de gestión de la aldea (sección Dúo del CariPhone):
- **Vecinos:** cada uno con su oficio, su puesto (o lo que le falta), el estado de su herramienta y su casa. Al tocar uno se abre su ficha:
  - **Oficio:** los que tienen su construcción declarada; los grises aún no la tienen.
  - **Casa:** las camas de las casas declaradas (libre, suya o de otro).
  - **Convocar:** lo trae a tu lado (si está en la misma dimensión, cargado y sano).
  - **Equipo:** abre su cofre de equipo (armadura, arma, herramienta y flechas).
- **Edificios:** el planificador (ver «Planificador»): las declaradas con su tamaño, radio, capacidad (con su máximo) y cuántos trabajan en ellas, **Ver** y **Ampliar**, y la lista de tipos para **planificar**.

| Vecinos | Edificios |
|---|---|
| ![Vecinos](img/gestion_vecinos.png) | ![Edificios](img/gestion_construcciones.png) |

## Mercader extranjero
Pestaña **Mercader** de la app Cari & Company. Está **desde el principio**, aunque aún no hayáis fundado la aldea (entonces es lo único que enseña la app). Sirve para sacar Carins con lo que se mina y se caza.

- Compra y vende **por lotes** minerales y materiales: carbón, cobre, hierro y oro (en bruto y en lingote), redstone, lapislázuli, diamante, esmeralda, cuarzo, amatista, polvo de piedra luminosa, obsidiana, escombros ancestrales, fragmentos de netherita, perlas de ender, varas de blaze, bolas de slime, pólvora, cuerda, cuero, plumas, huesos y troncos (roble, abeto y abedul).
- **Al venderle te paga el precio justo**; lo que le compras cuesta **un 10 % más** (redondeando a su favor).
- **Con el mercado de la aldea declarado y un comerciante trabajando**, también os vende a precio justo.
- Lo que paga va al **monedero del dúo**, con un **tope de 2.500 Carins por día de juego** (la barra de la tarjeta enseña lo que aún paga hoy).
- Se le vende desde el **inventario** (no desde los cofres) y solo lo que no está encantado ni renombrado. Botones **×1** (un lote) y **Todo**; el número sobre cada icono es lo que llevas.
- Se le compra de 1 en 1 o de 4 en 4 lotes. Lo que no cabe en el inventario cae a tus pies.
- Lo que paga **no suma el extra del banquero** (+2 %): así no hay bucle de comprar y vender con ganancia.
- Nunca deja ganar comprando y volviendo a vender: su precio de compra es siempre mayor o igual que el de venta.

Ejemplos sin aldea:

| Lote | Precio justo | Le compras por | Te paga |
|---|---|---|---|
| 16 carbón | 16 | 18 | 16 |
| 8 hierro en bruto | 18 | 20 | 18 |
| 8 lingotes de hierro | 24 | 27 | 24 |
| 8 lingotes de oro | 28 | 31 | 28 |
| 1 diamante | 45 | 50 | 45 |
| 4 esmeraldas | 26 | 29 | 26 |
| 1 fragmento de netherita | 220 | 242 | 220 |

La tabla, el margen y el tope se cambian en `company.foreign` de `config/caricraft.json`.

## Minerales de otros mods
Los mercaderes no solo tratan lo de Minecraft: también **los minerales de otros mods** (el platino, el níquel o el uranio de Oritech, y los de cualquier mod que use las etiquetas comunes), con un **precio estimado**.

**Cuáles.** Al arrancar el servidor (y con cada `/reload`) Caricraft mira las etiquetas comunes de objetos `c:` y apunta lo que sale en ellas con su forma y su material:

| Etiqueta | Forma | Vale (respecto a un lingote) |
|---|---|---|
| `c:ingots/<material>` | Lingote | 1 |
| `c:gems/<material>` | Gema | 1 |
| `c:ores/<material>` | Mena | 1 |
| `c:raw_materials/<material>` | En bruto | 0,75 |
| `c:dusts/<material>` | Polvo | 0,7 |
| `c:nuggets/<material>` | Pepita | 1/9 |
| `c:storage_blocks/<material>` | Bloque | 9 (6,75 si es `raw_*`, en bruto; 6,3 si es `*_dust`, de polvo) |

Los objetos de Minecraft y de Caricraft no cuentan (ya tienen sus precios).

**Cuánto.** Un lingote o gema de cada material vale lo de una tabla (en Carins, con las mismas referencias que el mercader extranjero: hierro 3, oro 3,5, diamante 45):

| Material | Lingote o gema |
|---|---|
| Sal, azufre, salitre, apatita, cuarzo negro, cinabrio | 0,3–1,5 |
| Estaño, zinc, aluminio, bronce, latón, plomo, constantán, níquel | 1,2–1,8 |
| Magnesio, fluorita, cuarzo certus, osmio, invar, litio, plata, ámbar, circón, fluix, electro | 2–3,2 |
| Acero, jade, ónice, fragmento dimensional | 4 |
| Cobalto, cromo, torio, **uranio**, peridoto, topacio, ópalo | 5 |
| **Platino**, paladio, titanio, wolframio, rubí, zafiro, fluxita, señalio, lumio | 6 |
| Energita, bioacero, mitril | 8 |
| Adamant, enderio, obsidiana refinada | 10 |
| Iridio, plutonio, duratio | 12 |
| Prometeo | 15 |

Un material que no está en la tabla vale **2 Carins** (`unknownValue`), el doble si el objeto es poco común, ×4 si es raro y ×8 si es épico. Pero **solo cuenta si se extrae de la tierra** (tiene mena o material en bruto): así el serrín, la harina, el plástico o la biomasa no pasan por minerales. Si un objeto tiene dos materiales (el bioacero de Oritech también es acero), vale el menor.

**Quién los trata.**
- **Mercader extranjero:** se los compra todos, en lotes redondos (1, 2, 4… 64 unidades) que valen unos 30 Carins: 4 lingotes de platino por 24, 8 de uranio en bruto por 30. **Solo vende lingotes y gemas**: menas, polvos, pepitas y bloques no, para que no se gane comprando una forma y vendiendo otra. Al venderle salen solo los minerales de otros mods que **llevas encima** (hay muchos), con «≈» delante del precio (estimado); al comprarle, los lingotes y gemas.
- **Comerciante de la aldea** (vende el sobrante del cofre de la aldea) y **comprador de mercancías**: los compran como lo de su tabla, a lo que vale el material por cada 64 entre 9 (64 lingotes de platino: 42,7 al comerciante y el cuádruple, con su extra, al comprador). Si un objeto está en `merchantPrices`, manda la tabla.
- **Minero:** además de lo suyo, cada día pone en su puesto **hasta 2 lingotes o gemas de otros mods** (`minerStall`), al doble de su precio justo antes del descuento. Ni con el descuento máximo es más barato que el mercader extranjero.

Con muchos mods de minerales puede que algún precio no encaje: se cambia en `company.modMaterials.values` (por material: `"platinum": 8`) y lo que no se quiera tratar va a `exclude` (por id de objeto o por material).

## Reclutamiento: el tablón «Buscan aldea»
Los aldeanos **no aparecen solos** en el mundo: hay que convencerlos.

- **Tablón:** en Cari & Company → Tablón salen hasta **3 personas** que buscan aldea. Cada una tiene su nombre, aspecto, forma de ser y el oficio que le gustaría.
  - Cada día llega gente nueva si cabe más gente en la aldea.
  - Quien lleva **3 días** sin que nadie le convenza se va. Mientras su interés sube, se queda.
  - Al llegar, se presenta en su conversación de CariChat.
- **Convencer por CariChat** (palabras clave, sin IA). A cada uno le importan **dos temas** y le disgusta otro:

| Tema | Palabras (ejemplos) | La aldea lo respalda si… |
|---|---|---|
| Casa propia | casa, cama, hogar, alojamiento, habitación, vivir | hay una cama libre en una casa declarada (si las casas están lejos y sin cargar, vale la última cuenta de camas de la aldea) |
| Trabajo | trabajo, trabajar, empleo, oficio, granja, mina | está declarada la construcción del oficio que busca |
| Seguridad | seguro, protegido, guardias, cuartel, murallas | hay guardias, un cuartel o se ganó un asedio |
| Prosperidad | dinero, banco, negocio, prospera, futuro | la aldea es pueblo o más, o tiene banco |
| Vecinos | vecinos, amigos, comunidad | viven 3 adultos o más |
| Naturaleza | campo, río, árboles, cultivos, agua | hay granja, muelle, aserradero o bonguriera |
| Pokémon (CobbleCari) | pokemon, guardería, bonguri | hay guardería, puesto de caza o bonguriera |

- Las palabras valen **en singular y en plural** («casas», «habitaciones») y algunas por su raíz («trabajar», «trabajos», «alojarte», «protegida»…). Sin tildes ni mayúsculas también vale.
- **Cómo responde:**
  - si no le hablas de nada, saluda y luego da **pistas** de lo que le importa (salen en el tablón). **Un saludo suma +5 una vez por día de Minecraft**, aunque no sea el primer mensaje;
  - lo que le importa **y la aldea respalda** sube mucho su interés (+45);
  - lo que le importa pero la aldea no tiene, lo dice («no veo ninguna cama libre…») y no suma: arréglalo y vuelve a contárselo;
  - otros temas suman algo (+8) y te dice qué es lo que de verdad le importa; lo que le disgusta resta (−15);
  - **repetir no vuelve a sumar lo mismo**, pero nunca se queda atascado: te dice lo que le importa y aún no le has contado, o qué otro tema puede sumar. Y **recordarle algo que le importa y la aldea respalda suma +10 una vez por día de Minecraft**, así que, aunque ya se lo hayas contado todo, termina viniendo;
  - contesta **6 mensajes por día de Minecraft**: el contador se reinicia con cada amanecer del mundo (también al dormir), no con el día real. Lo que sí va en días reales es cuánto sigue en el tablón;
  - un **insulto** le echa: se va a buscar otra aldea.
  - Los amables se convencen antes; los gruñones, después.
- **Llegada:** con el interés a 100 se muda y llega a la **siguiente puesta de sol** al centro de la aldea (si está cargada; si no, cuando alguien se acerque). Llega **sin cama** hasta que se le asigne una en Cari & Company, sin oficio y con 5 corazones de más.
- **Anuncio:** «Poner anuncio» (150 Carins y 50 más por vecino, `hireCost` y `hireCostStep`) cambia a quien aún no ha hablado contigo por gente nueva.
- Con `recruitment` desactivado se vuelve a contratar pagando desde la app Compañía.

| Tablón «Buscan aldea» | Convencer por CariChat |
|---|---|
| ![Tablón](img/reclutar_tablon.png) | ![CariChat](img/reclutar_chat.png) |

## Comercio de la aldea
En la app Aldea → **Comercio**:

- **Tesorería:** el alcalde saca al monedero hasta **50 Carins por nivel de la aldea al día** (`withdrawPerLevel`), el doble con banquero.
- **Comprador de mercancías:**
  - viene **día sí, día no** (los días pares);
  - compra lo de la tabla del comerciante (cosechas, madera, pescado, piedra, minerales…) y los **minerales de otros mods** (ver «Minerales de otros mods») al **cuádruple** de lo que paga el comerciante (`buyerMultiplier`): 64 de trigo, 12 Carins; 64 troncos, 16; 64 de hierro en bruto, 64. Desde tu inventario o del cofre de la aldea, con un botón o cosa a cosa;
  - paga en la **tesorería**: +10 % con el mercado declarado y +10 % si hay comerciante;
  - como mucho **150 Carins por nivel** en cada visita (`buyerCapPerLevel`), y sin pasar el tope de la tesorería.
- **Puestos de los vecinos:** cada vecino con oficio vende de **2 a 4 cosas de lo suyo**, que cambian cada día:
  - el granjero, pan y zanahorias doradas;
  - el pescador, tesoros de pesca;
  - el cazador, plumas y cuero;
  - el bongurero, bonguris y Poké Balls…
  - **Descuento:** 5 % por nivel de la aldea y hasta un 20 % por sus corazones, como mucho un **35 %**.
  - **2 de cada cosa al día.** Lo que pagas se gasta: no va a la tesorería.
- **Mercado negro:** al ganar un **asedio**, un mercader encapuchado abre un día de juego con 6 rarezas, una de cada:
  - tótem de inmortalidad;
  - libro de nivel superior al normal (Filo VI, Eficiencia VI, Protección V…);
  - chatarra de netherita;
  - 12 orbes mecánicos baratos y 6 almas (con Caritech);
  - un **Pokémon peculiar** (con CobbleCari): forma regional, habilidad oculta, un movimiento huevo y 3 IV perfectos.
  - **−15 %** si el asedio se ganó sin perder a nadie.

| Comercio | Mercado negro |
|---|---|
| ![Comercio](img/aldea_comercio.png) | ![Mercado negro](img/aldea_mercado_negro.png) |

## App Aldea: alcalde, impuestos y banco
![App Aldea](img/aldea_impuestos.png)

### Inaugurar
Escribe el nombre y pulsa **Inaugurar**: quien lo hace es el **alcalde**. Si no había aldea, se funda donde estás. Hay fuegos artificiales, campanas y el grupo de la aldea lo celebra. El alcalde puede **ceder la alcaldía** al otro miembro del dúo.

### Nivel
| Nivel | Necesita | Impuesto máximo | Banco (tesorería / préstamo) | Ventas del comerciante al día |
|---|---|---|---|---|
| Aldea | — | 10 % | 2.000 / 250 | 30 |
| Pueblo | 3 vecinos y 3 camas | 15 % | 4.000 / 500 | 60 |
| Villa | 6 vecinos y 6 camas | 20 % | 6.000 / 750 | 90 |
| Ciudad | 10 vecinos, 10 camas y banquero | 30 % | 8.000 / 1.000 | 120 |

Los vecinos son todos los compañeros (también los niños). Las **casas se cuentan por camas** dentro del radio de la aldea.

### Sueldos e impuestos (opcionales)
**Desactivados por defecto** (`wages`): la aldea gana dinero con el **comprador de mercancías** (ver «Comercio de la aldea») y la pestaña Tasas no sale. Si se activan, solo cuentan desde el **nivel 3** (villa, `wagesMinLevel`) y funcionan así.

Cada día a las **00:00** (la hora del servidor, `timeZone`) se cierra el día:
- Cada trabajador cobra un **sueldo** según lo que ha trabajado ese día: **3 Carins y uno más por cada 6 tareas**. El guardia cobra 8 y 2 más por monstruo; el comerciante y el banquero, 10 fijos. Como mucho 20 al día (`wageCap`). Sin oficio, de niño o sin haber trabajado, nada.
- El **impuesto** (lo pone el alcalde, de 5 en 5 hasta el máximo del nivel) va a la **tesorería**.
- Sin banco, la tesorería admite **300 Carins** (`treasuryCap`); con banco, 2.000 por nivel (`bankTreasuryPerLevel`). Lo que pasa del tope se pierde.
- El alcalde **saca** de la tesorería al monedero del dúo, con un tope al día (ver «Comercio de la aldea»).
- Sin impuestos los trabajadores están más contentos. Por encima del 10 % se quejan (ánimo) y por encima del 20 % además pierden un corazón al día. Subir el impuesto les enfada y lo comentan en el grupo.
- El resumen de los últimos 7 días sale en la pestaña Impuestos.

Ejemplo: 8 trabajadores que cobran 20 y un 20 % de impuesto dejan 32 Carins al día, más lo que venda el comerciante.

### Comerciante
Vende lo que sobra del cofre de la aldea de 64 en 64 y deja siempre 64 de cada cosa. Precios por 64 (`merchantPrices`): cosechas 3, troncos 4, pescado 6–8, piedra 1, carbón 8, cobre 6, hierro 16 y oro 24 (en bruto), huevos 2, cuero 6… También vende los **minerales de otros mods** a precio estimado. Como mucho **30 Carins al día por nivel** (`merchantCapPerLevel`). Todo va a la tesorería.

### Banco
**Extra del banco:** con la construcción del **banco** en pie (declarada y con sus bloques) y un **banquero** trabajando en ella, **todas las ganancias de Carins del dúo llevan un +2 %** (`bankerIncomeBonus`).
- Cuenta todo lo que se gana: misiones, libro de misiones, Desafío, ventas, Mini Liga, acuñadoras, asedios, impuestos…
- **No** cuentan los movimientos internos ni las compras de Carins: sacar de la Hucha, préstamos de la tesorería, el cambio de monedas, devoluciones, el saldo inicial ni lo que da un administrador. Así no se puede ganar dinero metiendo y sacando.
- El extra sale aparte en el historial del monedero («Banco de la aldea (+2 %)»).
- La pestaña Comercio de la app Aldea dice si el banco está abierto.

![Banco abierto](img/banco_abierto.png)

Con un **banquero**, la sucursal abre:
- La tesorería crece mucho (ver la tabla).
- **Préstamos** de 100 a 2.000 Carins, hasta **250 por nivel** (`loanPerLevel`), con un **10 % de comisión** (`loanFee`). El dinero va al monedero del dúo.
- Mientras se debe, la **mitad de los impuestos** de cada día va a pagar la deuda. También se puede pagar desde el monedero. Hasta devolverlo, no hay otro préstamo.

## Defensa de la aldea
### Doble trabajo: equipar a los aldeanos
- En la pantalla del compañero, el botón **Equipo** (pestaña Órdenes) abre un cofre de una fila:
  - huecos 1 a 4: casco, peto, grebas y botas;
  - hueco 5: arma (espada, hacha, arco, ballesta, tridente o maza);
  - hueco 6: herramienta del oficio (azada, hacha, pico, pala o caña);
  - huecos 7 a 9: flechas.
- Al cerrarlo se le pone lo que vale. Lo que no encaja vuelve al jugador, por ejemplo un bloque en el hueco del casco.
- Mientras está abierto, el equipo sale del compañero (no se puede duplicar) y solo lo puede mirar una persona a la vez.
- Con **al menos una pieza de armadura y un arma** (y flechas, si es arco o ballesta), en las **noches de desafío** deja su oficio y **defiende la aldea**:
  - saca el arma;
  - ataca a los monstruos dentro de la aldea o a 16 bloques de su borde;
  - con arco o ballesta, dispara una flecha cada 1,5 s mientras le queden.
- Por la mañana vuelve a su herramienta y a su trabajo. La armadura la lleva siempre.
- El guardia sigue llevando un casco de hierro de la aldea si no tiene uno propio. Ese casco no cuenta como armadura suya.
- Al morir suelta su equipo.

### Salud
- **Con 1 corazón huye** a su casa (o al centro de la aldea) y no vuelve a pelear hasta tener la mitad de la vida.
- **Se cura solo:** medio corazón cada 10 s si nadie le ha pegado en ese tiempo.
- **App Aldea → Defensa → Curar a todos:** cura a todos los aldeanos cargados.
  - Cuesta 2 Carins por corazón que falte (mínimo 10).
  - Durante un asedio cuesta el doble.

### Asedios
- Con la aldea inaugurada, **cada 2 noches de desafío la siguiente es un asedio**.
- Se avisa al acabar la segunda noche (notificación) y en la pestaña Defensa de la app Aldea. Al empezar, suena el cuerno y sale un aviso.
- Si alguien del dúo está a menos de 96 bloques de la aldea, llegan **hasta 5 oleadas** (una cada 30 s) desde el borde de la aldea.
  - Cada oleada trae 3 mobs del desafío, y uno más cada 4 niveles (máx. 8).
  - Van hacia el centro, reforzados como los del resto de la noche.
- **Victoria** si al amanecer sigue en pie al menos el **60 %** de los aldeanos que había al empezar.
  - Premio: 100 Carins y 10 más por nivel de desafío.
  - Si no cae nadie, el aviso lo dice.
- **Derrota** si caen más. Si nadie del dúo se acerca, la aldea aguanta sola: no muere nadie, pero no hay premio.

### Lápidas, cementerio y revivir
- Con `tombstones` activado (por defecto), un aldeano que muere **no vuelve solo**: deja una **lápida** donde murió.
- La lápida se puede romper y recoger. Sale con su nombre («Lápida de Lucía») y guarda quién es. Aguanta explosiones.
- **Cementerio:** en la app Aldea → Defensa, «Declarar un cementerio aquí», dentro de la aldea. En un radio de 6 bloques pide:
  - 9 bloques de tierra o hierba al aire;
  - 4 vallas o muros;
  - 1 luz.
  - Cada día se vuelve a comprobar: si ya no cumple, queda «en ruinas» hasta que se arregle.
- Con la lápida dentro de un cementerio, **clic derecho con un tótem mecanizado II** (se hace en el Infusor mecánico de Caritech):
  - el aldeano vuelve con todos sus corazones, recuerdos, familia y oficio, al 50 % de vida;
  - el tótem se gasta.
- Sin `tombstones`, se vuelve al sistema de antes: cae herido y vuelve a los `recoverMinutes` minutos.

### Órdenes rápidas
- Bajo el modelo del compañero salen siempre **Sígueme / No me sigas** y **Quédate aquí**.
- En la pestaña Órdenes también está **Vuelve a la aldea**.
- **Quédate aquí** lo deja quieto en ese sitio (sigue defendiéndose) hasta que le digas que te siga o que vuelva a la aldea.

| Equipo de un aldeano | Lápida junto al cementerio | Pestaña Defensa de la app Aldea |
|---|---|---|
| ![Equipo](img/aldea_equipo.png) | ![Lápida](img/aldea_lapida.png) | ![Defensa](img/aldea_defensa.png) |

## CariChat
![CariChat](img/carichat.png)

Mensajería con cada compañero y con el **grupo de la aldea**. Se escribe con el teclado, como en cualquier app de mensajes, y contestan al poco («escribiendo…»).

**Sin IA:** entienden de qué va el mensaje por palabras clave en español y en inglés, y responden con frases propias según su confianza, su ánimo y su forma de ser:

| Si escribes… | Pasa |
|---|---|
| «hola», «buenas», «¿qué tal?», «gracias», «adiós» | Contestan según lo que te aprecien; un corazón al día si va bien |
| «te quiero», «cariño» | Tu pareja se derrite y lo recuerda; el resto, según la confianza |
| «guapo», «crack», «eres el mejor» | Les sube el ánimo y lo recuerdan |
| «tonto», «inútil», «te odio»… | Pierden 3 corazones y lo recuerdan |
| «te traigo una tarta», «te regalo…» | Lo recuerdan y te lo piden en persona; cumplir da 3 corazones más |
| «¡ven!», «ayuda», «sígueme» | Con 10 corazones o más, **vienen** a donde estés |
| «vuelve», «a casa», «quédate» | Vuelven a la aldea |
| «¿cómo va el trabajo?» | Te cuentan cuántas tareas llevan hoy |
| «¿dónde estás?» | Te dicen a cuántos bloques están |
| «jajaja», «un chiste» | Se ríen (o no, si son gruñones) |

En el **grupo de la aldea** contestan tu pareja y alguien más, y los compañeros avisan solos de lo que pasa: quien llega nuevo, bodas, nacimientos, cuando un niño se hace mayor, el cierre del día con los impuestos, subidas de impuestos… Además **charlan entre ellos** de vez en cuando.

También te escriben por privado: los **buenos días** del que más te aprecia (o tu pareja) al conectarte cada día, cuando caen heridos y cuando vuelven. Llega un aviso «X te ha escrito en CariChat».

Se guardan los 60 últimos mensajes de cada conversación. El servidor decide todo; el cliente solo envía el texto (hasta 120 caracteres, sin formato).

## Seguridad y reglas
- Los jugadores no les pueden hacer daño. Los monstruos sí: si caen, sueltan lo que llevaban, pierden corazones y **vuelven a la aldea a los 10 minutos** (`recoverMinutes`) cuando hay alguien cerca.
- Solo el dúo dueño puede regalarles; en persona hay que estar cerca.
- No desaparecen solos ni se van de la aldea por su cuenta.
- Al juntarse dos dúos se suman las aldeas (se queda la primera), compañeros, bebés, cuentas y chats.
- Todo lo decide el servidor: aldea, cofre, corazones, oficios, bodas, bebés, impuestos, préstamos y mensajes se guardan con el mundo.

## Comandos
| Comando | Permiso | Qué hace |
|---|---|---|
| `/marry <jugador>` | Todos | Pedir matrimonio (hace falta un anillo sin grabar) |
| `/marry aceptar` · `rechazar` · `divorcio` · `bebe` | Todos | Contestar, divorciarse o pedir un bebé a tu pareja |
| `/caricraft compania corazones <n>` | 2 | Pone esos corazones a todos tus compañeros |
| `/caricraft compania asedio` | 2 | La próxima noche de desafío será un asedio (para probarlo) |
| `/caricraft compania crecer` | 2 | Bebés listos para el suelo y niños mayores ya |
| `/caricraft compania cerrar_dia` | 2 | Cierra el día de la aldea ya: reparte lo producido fuera de carga y paga sueldos e impuestos |
| `/caricraft compania fuera <minutos>` | 2 | Hace como si tus trabajadores llevaran esos minutos sin cargar, a su ritmo (sin esperar los 20 min observados); se reparte al cerrar el día |
| `/caricraft compania contratar` | 2 | Contrata ya un vecino pagando (sin tablón, para probar o administrar) |
| `/caricraft compania convencer` | 2 | El primero del tablón se deja convencer (llega esta noche) |
| `/caricraft compania llegar` | 2 | Los convencidos llegan ya |
| `/caricraft compania comprador` | 2 | El comprador de mercancías viene hoy |
| `/caricraft compania mercado_negro` | 2 | Abre el mercado negro (como tras un asedio ganado) |

## Configuración (`config/caricraft.json`, bloque `company`)
| Clave | Por defecto | Qué hace |
|---|---|---|
| `enabled` | `true` | Activa las apps y los compañeros |
| `hireCost` / `hireCostStep` | 150 / 50 | Precio del anuncio en el tablón (o de contratar sin reclutamiento) y lo que sube por vecino |
| `maxCompanions` | 8 | Contratados por dúo (sin contar hijos) |
| `villageRadius` | 48 | Radio de la aldea |
| `startHearts` / `jobHearts` | 5 / 10 | Corazones al llegar y para tener oficio |
| `talkHearts` | 3 | Corazones por «Hablar» (botón antiguo, una vez al día) |
| `giftMaxHearts` / `giftsPerDay` | 6 / 3 | Regalos |
| `injuryHearts` / `recoverMinutes` | 5 / 10 | Al caer herido (sin lápidas) |
| `tombstones` | `true` | Los aldeanos que mueren dejan una lápida y hay que revivirlos en el cementerio |
| `interactHeartsPerDay` / `interactRange` | 15 / 8 | Interacciones en persona |
| `marryHearts` / `divorceHearts` | 80 / 40 | Boda y divorcio |
| `maxChildren` / `babyCooldownMinutes` | 6 / 60 | Hijos por dúo y espera entre bebés |
| `babyGrowMinutes` / `childGrowMinutes` | 20 / 120 | Hasta dejarlo en el suelo y hasta hacerse mayor |
| `maxTaxRate` / `wageCap` | 30 / 20 | Impuesto máximo (ciudad) y sueldo máximo |
| `treasuryCap` / `bankTreasuryPerLevel` | 300 / 2.000 | Tesorería sin banco y con banco (por nivel) |
| `loanPerLevel` / `loanFee` | 250 / 0,1 | Préstamo por nivel y comisión |
| `merchantCapPerLevel` / `merchantPrices` | 30 / tabla | Ventas del comerciante |
| `freeTools` | `false` | Si es `true`, los oficios trabajan sin herramienta (como antes de Aldea 3) |
| `recruitment` | `true` | Vecinos nuevos desde el tablón «Buscan aldea» (si es `false`, se contrata pagando) |
| `wages` / `wagesMinLevel` | `false` / 3 | Sueldos e impuestos, y nivel de la aldea desde el que cuentan |
| `buyerCapPerLevel` / `buyerMultiplier` | 150 / 4,0 | Lo más que paga el comprador de mercancías en cada visita (por nivel) y cuánto más que el comerciante |
| `withdrawPerLevel` | 50 | Lo que el alcalde puede sacar al día de la tesorería, por nivel (el doble con banquero) |
| `bankerIncomeBonus` | 0.02 | Extra sobre las ganancias de Carins del dúo con el banco construido y un banquero (0 = nada) |
| `communalPercent` | 40 | Parte de lo producido que va al cofre comunitario (2/5) |
| `communalMaxTypes` | 1000 | Cosas distintas que caben en el cofre comunitario |
| `offlineWork` | `true` | Los trabajadores siguen produciendo, calculado, sin chunks cargados |
| `offlineMinObservedMinutes` | 20 | Minutos que hay que verles trabajar antes de producir fuera de carga |
| `offlineMaxPerHour` | 1200 | Tope de objetos por hora y trabajador fuera de carga |
| `pendingMarketMax` | 20000 | Objetos que pueden esperar a entrar en el cofre de la aldea |
| `foreign.enabled` | `true` | Mercader extranjero en la app Cari & Company |
| `foreign.penaltyPercent` | 10 | Lo que cobra de más cuando le compras, en % |
| `foreign.sellPenaltyPercent` | 0 | Lo que paga de menos cuando le vendes, en % (antes era el mismo 10 %) |
| `foreign.villageMerchantRemovesPenalty` | `true` | Con mercado y comerciante en la aldea, precio justo |
| `foreign.dailySellCap` | 2500 | Carins como mucho que paga al dúo por día de juego |
| `foreign.lots` | tabla | Por objeto: `count` (unidades del lote) y `price` (precio justo del lote) |
| `modMaterials.enabled` | `true` | Los mercaderes tratan minerales de otros mods |
| `modMaterials.values` | vacío | Precio de un lingote o gema por material (`"platinum": 8`), por encima de la tabla del mod |
| `modMaterials.exclude` | vacío | Ids de objeto (`oritech:raw_uranium`) o materiales (`uranium`) que no se tratan |
| `modMaterials.unknownValue` | 2,0 | Lingote o gema de un material que no está en la tabla (×2 poco común, ×4 raro, ×8 épico) |
| `modMaterials.minerStall` | `true` | El minero pone en su puesto hasta 2 lingotes o gemas de otros mods al día |

## Código
- `core/company`:
  - `CompanyService`: contratar, oficios, regalos e interacciones en persona.
  - `FamilyService`: bodas (con compañeros y entre jugadores), divorcios, bebés, niños.
  - `TownService`: inaugurar, nivel, sueldos, impuestos, comerciante y banco.
  - `ChatService` y `ChatIntent`: respuestas de CariChat por intención.
  - Datos: `CompanyState`, `Companion` (ánimo, recuerdos, pareja, familia, trabajo del día), `Town`, `Baby`, `ChatLog`, `Memory`, `Personality`, `Interaction`, `Profession`, `Look`, `Village`.
  - `RecruitService`, `Candidate` y `RecruitTopic`: el tablón «Buscan aldea», la persuasión por palabras clave y la llegada.
  - `CommerceService` y `TownMarket`: puestos con descuento, comprador de mercancías, retirada del alcalde y mercado negro.
  - `ModMaterials`: minerales de otros mods (forma y material por etiqueta, tabla de valores, lotes del mercader extranjero, precio por 64 de la aldea y lo del minero). Tests en `ModMaterialsTest`, también de que no se gana cambiando de forma.
  - Java puro con tests (`CompanyServiceTest`, `CompanyLifeTest`, `RecruitCommerceTest`).
- `server/company/ModMaterialScan`: busca los minerales en las etiquetas `c:` al arrancar y con cada `/reload`.
- `entity/CompanionEntity` y `CompanionGoals`: la entidad (niños más pequeños con `isBaby`) y su IA: seguir, trabajar, minar, vender, atender el banco, guardar en el cofre, volver a la aldea y defender.
- Defensa y construcciones: `core/company/DefenseRules`, `TownDefense`, `Building` (tamaño, capacidad, alcance y coste de ampliar), `BuildingType` (requisitos, radio, capacidad con su máximo y oficio de cada construcción) y `BuildingPlan` (lista de requisitos, anillos del máximo y rumbo), con `VillageDefenseTest` y `BuildingPlanTest`; `server/company/BuildingSurvey` (lo que hay en la zona) y `BuildingPlanner` (el planificador, `TownPlanPayload`); `client/company/TownPlanClient` (zona, bloques y HUD) y `client/phone/PlanPages`; `entity/CompanionDefense` (huir, disparar, quedarse) y `CompanionEquipment` (el cofre del equipo); `block/TombstoneBlock` y su entidad; `server/company/VillageDefense` (oleadas, lápidas, revivir, construcciones y curar).
- `item/WeddingRingItem` y `BabyItem`: anillo (grabado tras la boda) y bebés.
- `server/company/CompanyManager`: une entidades y fichas, acciones del móvil, `/marry`, cierre diario, charlas del grupo, respuestas con retraso y la vista de las apps.
- `client/company`: `CompanionScreen` (pantalla de interacción), `CompanionSkins` (skins por capas, también de los oficios nuevos e hijos que se parecen a su padre o madre) y `CompanionRenderer`.
- `server/company/Recruitment` (tablón diario, respuestas y llegadas) y `VillageCommerce` (puestos, comprador y mercado negro).
- `client/phone`: `CompanyPages`, `VillagePages`, `CommercePages` (pestaña Comercio), `ManagePages` (app Cari & Company) y `ChatPages`. Acciones `COMPANY_*`, `FAMILY_*`, `TOWN_*` y `CHAT_*`, y `PhoneSnapshot.CompanyView` con `TownView`, `FamilyView` y `ChatView` (protocolo de red 27).
