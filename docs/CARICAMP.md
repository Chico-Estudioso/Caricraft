# CariCamp

App de pago del dúo (400 Carins, hoguera naranja). Da un campamento propio del dúo, el viaje de vuelta a él y un GPS para encontrar biomas. Los viajes junto al compañero están en la app [TP Dúo](TPDUO.md).

## Funciones
- **Campamento:** junto a una **hoguera encendida** (a 3 bloques como mucho), «Fijar campamento aquí» la guarda como campamento del dúo. Solo hay uno; volver a fijarlo lo mueve.
- **Brújula:** la app muestra una flecha y la distancia (con punto cardinal) al campamento. La flecha tiene en cuenta hacia dónde mira el jugador. Si el campamento está en otra dimensión, se indica.
- **Viaje al campamento:** `camp.campTravelCost` (30 Carins).
  - No necesita aceptación, pero hay una cuenta atrás de `camp.warmupSeconds` (3 s) sin moverse, que se ve en la app.
  - Se cobra al llegar. Después hay `camp.cooldownSeconds` (5 min) de espera, compartida con TP Dúo.
- **Durante la noche de desafío no se puede viajar** (`camp.blockDuringChallenge`).
- **Reglas de la hoguera:** el viaje busca un hueco seguro (suelo firme y dos bloques de aire) junto a ella.
  - Si se ha **apagado**, no se puede viajar hasta volver a encenderla (no se cobra).
  - Si se ha **roto**, el campamento se borra.
- La app tiene un acceso directo a TP Dúo (o a su ficha de compra si aún no se tiene).
- La posición del campamento solo se envía a los miembros del propio dúo.

## GPS de biomas
Dentro de CariCamp, debajo del campamento. Sirve para llegar a un bioma concreto (un bosque de cerezos, una jungla, el bosque distorsionado del Nether…).

- **Elegir bioma** despliega la lista de biomas que pueden salir **en la dimensión donde estás**, ordenados por nombre. También salen los de otros mods (con su mod al lado) y los de cueva. Los que el dúo ya ha descubierto (los de las crónicas) llevan **✓**.
- Al tocar uno, el servidor busca **el más cercano** hasta `camp.biomeGpsRadius` bloques (4.000), como `/locate biome`, pero **en un hilo aparte**: no frena el servidor aunque tarde.
- Si lo encuentra, la tarjeta del GPS muestra una **flecha y la distancia** hasta él (igual que la brújula del campamento) y avisa de a cuántos bloques está. Si no, avisa de que no hay ninguno en ese radio.
- **Mi brújula**: con una brújula normal en la mano, la convierte en una brújula de imán que **apunta al bioma** y se llama «Brújula: <bioma>». Si llevas varias juntas, solo cambia una. No hace falta imán en el sitio: sigue apuntando aunque no haya nada allí.
- **Quitar** borra el destino. Elegir otro bioma lo sustituye.
- Cada jugador tiene su propio destino; se busca **de uno en uno** y hay `camp.biomeGpsCooldownSeconds` (10 s) de espera entre búsquedas.
- Por defecto es **gratis**. Con `camp.biomeGpsCost` mayor que 0, cada búsqueda **que lo encuentra** cuesta eso de la cartera del dúo; si no lo encuentra, no se cobra.
- Los destinos **se olvidan al reiniciar el servidor** (las brújulas que ya apuntan siguen apuntando).

| Opción | Por defecto | Qué hace |
|---|---|---|
| `camp.biomeGps` | `true` | Enciende o apaga el GPS de biomas |
| `camp.biomeGpsRadius` | `4000` | Hasta cuántos bloques busca (256–6.400) |
| `camp.biomeGpsCooldownSeconds` | `10` | Espera entre búsquedas de un mismo jugador (0–3.600) |
| `camp.biomeGpsCost` | `0` | Carins por búsqueda encontrada (0 = gratis) |

Código: reglas en `core/camp/BiomeGps.java` (con tests en `BiomeGpsTest`), búsqueda y brújula en `server/camp/BiomeGpsManager.java`, pantalla en `PhonePages` (CariCamp).

## Comandos
| Comando | Qué hace |
|---|---|
| `/tpduo campamento` | Viaja al campamento |

`/caricraft viaje campamento` funciona igual.

## En qué se diferencia de Waystones
Waystones es una red de piedras fijas repartidas por el mundo, con viaje inmediato y pagado con experiencia. CariCamp da **un único campamento propio del dúo**, que se mueve con la hoguera, se paga con Carins, tiene cuenta atrás y está bloqueado en noche de desafío. Para viajar junto al compañero, ver [TP Dúo](TPDUO.md#en-qué-se-diferencia-de-waystones).
