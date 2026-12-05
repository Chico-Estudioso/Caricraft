# CariPhone

Ítem `caricraft:cariphone`. Se abre con clic derecho o con la tecla configurable (por defecto `O`, si se lleva el CariPhone propio en el inventario).

**Modelo 3D:** teléfono rojo y morado con la pantalla de apps delante, la estrella detrás y botones en los lados. Lo diseñó el autor del proyecto (`models/item/cariphone.json` y una textura de 128×128).
- En primera persona se sostiene con la pantalla hacia el jugador.
- En el inventario se ve de frente.

![CariPhone en la mano, en tercera persona y en el inventario](img/cariphone_modelo.png)

## Un CariPhone personal, único e indestructible
Con `phone.personal` activado (por defecto), el servidor da a cada jugador **su** CariPhone y se encarga de que tenga uno y solo uno. No se fabrica (no hay receta) ni aparece en las pestañas del modo creativo.

- **Ligado a su dueño:**
  - El ítem guarda el dueño, su nombre y un número de serie (`custom_data.caricraft_phone`).
  - La descripción muestra «De Nombre · Personal e intransferible».
  - Un teléfono sin dueño (de un `/give`, por ejemplo) se vincula a quien lo lleve si no tiene ya el suyo.
- **Único:** cada segundo el servidor revisa el inventario, el objeto del cursor y el contenedor abierto. Retira:
  - Los duplicados.
  - Los teléfonos de otros jugadores.
  - Los de una serie anterior.
- **No se pierde:**
  - **No se puede tirar:** ni con la tecla de tirar, ni arrastrándolo fuera del inventario, ni desde el modo creativo.
  - **No se puede guardar** en cofres, cofres de ender, cajas de shulker, sacos, hornos, mesas, marcos, soportes de armadura, allays, vasijas ni la vitrina de Cobblemon.
  - Si algo de otro mod lo deja en un hueco de su contenedor, vuelve al inventario.
  - **Al morir no cae:** se aparta antes de soltar el inventario y vuelve al reaparecer, con `keepInventory` o sin él.
- **Si desaparece igualmente** (un `/clear`, un objeto de otro mod que se lo quede…):
  - Tras `phone.replaceAfterSeconds` (3 s) sin él, el servidor da uno nuevo con el número de serie siguiente.
  - El anterior **deja de valer**: si alguien lo encuentra, se retira de su inventario.
- **Indestructible:** resiste el fuego y la lava. Si alguna vez acaba en el suelo (inventario lleno al devolverlo):
  - No recibe daño.
  - Solo su dueño puede cogerlo.

Las reglas están en `core/phone/PhonePolicy` (Java puro, con tests) y se aplican en `server/phone/PhoneGuard`, con tres mixins:
- `ServerPlayerPhoneMixin`: tirar.
- `PlayerPhoneDeathMixin`: morir.
- `SlotPhoneMixin`: contenedores.

Con `phone.personal: false` vuelve el comportamiento anterior: un teléfono de regalo al entrar por primera vez (`giveStarterPhone`), que se puede tirar y guardar. En ese caso, los teléfonos extra se dan con `/give`.

## Pantalla
- Marco de teléfono centrado que se adapta a la escala de la GUI.
- Barra de estado con la hora, el dúo conectado y el saldo de Carins.
- Estados: cargando, sin datos, bloqueada (con precio) y error de protocolo.

### Inicio
1. **Tarjeta de bienvenida** con el nombre y el compañero.
2. **Racha diaria y evento semanal** (`docs/ROUTINE.md`).
3. **Avisos:** filas de color con acceso directo a la app donde se resuelven:
   - Petición de TP Dúo recibida.
   - Invitación al dúo.
   - Desafío en curso o esta noche.
   - Misiones por cobrar.
   - Petición de viaje enviada.
4. **Apps por secciones**, en cuadrícula de 4 columnas:

| Sección | Apps |
|---|---|
| Día a día | Misiones, Cartera, Hucha, Banco XP, Mercado, Tienda Élite, Tienda, CobbleCentro |
| Dúo | Dúo, TP Dúo, CariBox, Compañía, Aldea, CariChat, Crónicas, Vitrina |
| Aventura | Desafío Dúo, Exploración, CariCamp, CariLens, Taller, Lápidas |
| Caritech | Infusor mecánico (con `caritech.enabled`, ver `docs/CARITECH.md`) |
| Sistema | Estadísticas, Ajustes |
| Otras | Cualquier app nueva que no esté en la lista |

- Las apps sin comprar se ven atenuadas y con su precio. Al pulsarlas se abre su ficha con el botón de compra.
- Globos rojos: misiones por cobrar, invitaciones, petición de TP Dúo y «!» en Desafío Dúo cuando toca esa noche.
- Algunas apps usan un nombre corto en la cuadrícula: Desafío, Explorar, Récords.

![Inicio por secciones, aviso de viaje y Tienda ordenada](img/cariphone_inicio.png)

### Navegación
- Cada página que se abre se guarda en un **historial** (hasta 16 pasos) con su desplazamiento:
  - Si vas, por ejemplo, de CariCamp a TP Dúo, «atrás» te devuelve a CariCamp en el mismo punto.
  - Si vas de una app bloqueada a la Tienda, «atrás» vuelve a la ficha de esa app.
- Formas de volver atrás:
  - La flecha **◀** de la cabecera.
  - **Esc**: primero deja de escribir, luego vuelve atrás y, en el inicio, cierra.
  - El **botón lateral «atrás» del ratón**.
  - En CariLens, «atrás» primero cierra la foto abierta.
- El **botón de inicio** del marco vuelve al inicio y vacía el historial.
- La tecla del teléfono (`O`) lo cierra desde cualquier página.
- Al volver a abrir el teléfono se recupera la última página, y «atrás» lleva al inicio.

### Notificaciones
- Con el teléfono cerrado, los avisos llegan como una **tarjeta propia** en la esquina superior derecha, con sonido de campana. Por ejemplo:
  - Petición de viaje.
  - Invitación.
  - Misión completada.
  - Empieza o termina el desafío.
  - Foto o compra del compañero.
- La tarjeta se quita sola, con una barra de tiempo, y se coloca debajo de las barras de jefe si las hay.
- No usa los avisos emergentes del juego, que recortan el texto y algunos modpacks ocultan.
- Con el teléfono abierto, el aviso aparece como banner dentro del teléfono.

### Consejos en el chat
- Cada `tips.intervalMinutes` (15) minutos llega un consejo del CariPhone por el chat, con la etiqueta «[CariPhone]». El primero llega a los `tips.firstDelayMinutes` (4) minutos de entrar.
- Hay 22 consejos. Se reparten sin repetirse y solo los que vienen a cuento; por ejemplo, no se anuncia TP Dúo a quien ya lo tiene.
- La tecla del teléfono aparece con la que tenga asignada cada jugador.
- Cada jugador puede desactivarlos en **Ajustes → Consejos en el chat**. La preferencia se guarda en el servidor.

### HUD de bloques
- Panel arriba en el centro al mirar un bloque: nombre, mod, crecimiento de los cultivos y energía de generadores, baterías, máquinas y cables (ver `docs/HUD.md`).
- No enseña el contenido de los cofres ni nada de los Pokémon.
- Se enciende o apaga en **Ajustes → HUD de bloques**; la preferencia se guarda en el servidor.
- `/caricraft consejo` muestra uno al momento.
- `tips.enabled: false` los quita para todo el servidor.

### Tienda
Tres secciones (apps, mejoras y temas), cada una con un contador `compradas/total`. Dentro de cada sección, primero aparece lo que se puede comprar, luego lo que tiene requisitos y al final lo que ya se tiene.

## Apps
| App | Tipo | Función |
|---|---|---|
| Misiones | Gratis | Lista, aceptar, abandonar, entregar y reclamar. |
| Cartera | Gratis | Saldo y últimos movimientos. |
| Dúo | Gratis | Miembros, invitaciones y desvinculación. |
| Tienda | Gratis | Comprar apps y temas. |
| Ajustes | Gratis | Elegir tema del teléfono, consejos en el chat, brújula del variocolor, **HUD de bloques** (`docs/HUD.md`) y **relleno de la mano** (`docs/REFILL.md`). |
| Mercado | Gratis | Ofertas diarias de objetos por Carins (`docs/MARKET.md`). Con Cobbleverse activado tiene una segunda pestaña: regalo misterioso, tienda y venta de Pokémon en CobbleDollars (`docs/COBBLEVERSE.md`). |
| Desafío Dúo | Gratis | Estado de la noche de desafío, nivel, jefes, historial y botón para adelantarla (`docs/CHALLENGE.md`). |
| Hucha | 300 | Carins apartados que crecen un 2 % al día (máx. 40) con lo que hubo todo el día (`docs/ECONOMY.md`). |
| Banco XP | Gratis | Guardar y sacar experiencia del dúo sin perder puntos; botón «Hasta 30» para encantar (`docs/XP_BANK.md`). |
| Lápidas | Gratis | Encender o apagar tus lápidas (al morir, lo que cae va a una lápida) y ver dónde están las que quedan por recoger (`docs/GRAVES.md`). |
| Compañía | Gratis (contratar cuesta Carins) | Caricraft & Compañía: tu familia (pareja, bebés y peticiones), la aldea del dúo, contratar y la ficha de cada compañero (oficio, forma de ser, ánimo, corazones, pareja). Clic derecho sobre un compañero abre su pantalla de interacción (`docs/COMPANY.md`). |
| Aldea | Gratis | Inaugurar la aldea y ser su alcalde: nivel, impuestos sobre los sueldos de los trabajadores, tesorería, comerciante y sucursal del banco con préstamos (`docs/COMPANY.md`). |
| CariChat | Gratis | Mensajes con cada compañero y el grupo de la aldea. Contestan según lo que escribes, lo recuerdan y vienen si les llamas (`docs/COMPANY.md`). |
| Taller | Gratis | Infusor de encantamientos (eliges encantamiento y nivel, junto a una mesa de encantamientos; el nivel máximo solo con 15 librerías) y Desencantador (pasa encantamientos a libros, junto a un afilador). Abierto desde el principio. También con clic derecho del CariPhone sobre la mesa o el afilador (`docs/WORKSHOP.md`). |
| Tienda Élite | Gratis (de serie) | Abierta desde el principio, con todo el catálogo: equipo encantado, libros, recursos a granel, pociones y objetos imposibles en Cobbleverse, con límite semanal en algunos, y cambio de Carins por esmeraldas y CobbleDollars. Con `elite.unlockedFromStart: false` vuelve a ser la última app de pago (`docs/ELITE_SHOP.md`). |
| Vitrina | Gratis | Medallas del dúo (bronce, plata y oro) y trofeos de los jefes del desafío (`docs/ROUTINE.md`). |
| Crónicas | 250 | Diario compartido y notas. |
| Exploración | 400 | Biomas descubiertos + bonificación por bioma nuevo. |
| Estadísticas | 200 | Distancia, capturas, victorias, misiones del dúo. |
| CariBox | 400 | Cofre compartido del dúo desde el teléfono; ampliación por filas (250, hasta 3 veces) (`docs/CARIBOX.md`). |
| TP Dúo | 300 | Dónde está el compañero (cara, bioma, distancia y brújula) y viajes estilo /tpa para ir a su lado o traerlo (`docs/TPDUO.md`). |
| CariCamp | 400 | Campamento del dúo en una hoguera, brújula, viaje de vuelta y GPS de biomas (`docs/CARICAMP.md`). |
| CariLens | 300 | Álbum de fotos compartido, sin límite y por páginas de 12 (`docs/CARILENS.md`). |

La UI no decide precios ni desbloqueos: todo viene del snapshot del servidor.
