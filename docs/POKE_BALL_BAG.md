# Mochila de Poké Balls

Un **cofre portátil solo para Poké Balls** que guarda **todas las que quieras, sin límite**. La llevas siempre encima y te olvidas de ir dejando montones de bolas en cofres: con clic derecho se abre su ventana, que es la de un cofre grande, y de ahí sacas montones de 64 cuando los necesitas. Lo demás se queda guardado dentro.

## Fabricarla
Mesa de trabajo, sale en la pestaña **Herramientas y utilidades** del modo creativo:

```
 cuerda
cuero  Poké Ball  cuero
cuero  cuero      cuero
```

(5 de cuero, 1 cuerda y 1 Poké Ball). La receta solo existe si está Cobblemon. La mochila resiste el fuego y la lava, como el CariPhone.

## Abrirla
- **Clic derecho con la mochila en la mano** (en cualquiera de las dos manos).
- O **clic derecho sobre la mochila en el inventario** (la ventana de la tecla E), con el ratón vacío.

Se abre una ventana de cofre grande: arriba, **un hueco por cada tipo de bola** con cuántas hay encima (abreviado: `1,2k` son 1.200; la cantidad exacta sale al pasar el ratón); abajo, tu inventario. Si llegas a tener más de 54 tipos distintos, salen los botones `<` y `>` para pasar de página. Sin páginas, arriba a la derecha sale el total de bolas.

Mientras está abierta, la mochila no se puede mover de su hueco.

## Sacar Poké Balls
| En un tipo de arriba | Qué sale |
|---|---|
| **Mayús + clic** | Un montón de 64 (o lo que quede) a tu inventario. Repite para sacar más |
| Clic izquierdo | Un montón de 64 (o lo que quede) al ratón |
| Clic derecho | Medio montón (32) al ratón |
| Tecla numérica (1-9) o la de la otra mano | Un montón a ese hueco de la barra rápida. Si ahí había Poké Balls, se guardan antes |
| Q / Ctrl + Q | Tira una / un montón al suelo |

Lo que no cabe en el inventario se queda en la mochila. Cuando un tipo se acaba, desaparece y los de detrás avanzan un hueco.

## Guardar Poké Balls
- En la ventana de la mochila:
  - **Mayús + clic** en las Poké Balls de tu inventario.
  - Clic en cualquier hueco de arriba con Poké Balls en el ratón (clic derecho guarda solo una).
  - Botón **Guardar todas**: guarda todas las Poké Balls de tu inventario y de la otra mano.
- Sin abrirla: **suelta las Poké Balls encima de la mochila** en el inventario.
- **Al recogerlas del suelo** entran solas en la mochila si la llevas encima, también las que lanzas y fallan.
- Admite cualquier tipo de Poké Ball (Poké, Super, Ultra, Master, las de Hisui…), cada tipo por separado; dos bolas con datos distintos (por ejemplo, con otro nombre) son tipos distintos. Cualquier otra cosa no entra.
- No tiene límite real: cada tipo llega a más de 9 trillones.

## Relleno de la mano
Si llevas Poké Balls en la mano, lanzas la última y no te quedan en el inventario, el siguiente montón igual sale solo de la mochila (ver `REFILL.md`; se apaga con el relleno de la mano). Así puedes ir lanzando sin abrirla.

## Lo que guarda
- La descripción de la mochila (pasar el ratón por encima) enseña el total y los primeros tipos con su cantidad.
- Lo guardado va en la propia mochila: si se la das a tu pareja, se lleva las bolas. Al morir, va a tu lápida como cualquier otro objeto.
- Se guarda el id de cada bola, no el objeto: si un día falta Cobblemon, la mochila no se pierde y sus bolas vuelven cuando vuelve el mod.
- Las mochilas de la versión anterior (la que lanzaba desde la mano) se abren igual, con todo lo que tenían.

## Configuración (`config/caricraft.json`, bloque `ballBag`)
| Clave | Por defecto | Qué hace |
|---|---|---|
| `autoPickup` | `true` | Las Poké Balls que se recogen del suelo entran solas en la mochila. Con `false`, van al inventario como siempre |

Qué cuenta como Poké Ball lo decide la etiqueta de objetos `caricraft:ball_bag_accepts`, que incluye `#cobblemon:poke_balls`. Un datapack puede añadir más.

## Código
- `core/ballbag/BallLedger`: cuántas hay de cada tipo, meter y sacar, sin límite y sin desbordarse. Java puro e inmutable, con tests en `BallLedgerTest`.
- `core/ballbag/BallBagRules`: cuántas salen con cada clic, las páginas y la cantidad abreviada. Tests en `BallBagRulesTest`.
- `item/BallBagData`: el componente de datos `caricraft:ball_bag` (lo guardado) y la etiqueta `caricraft:ball_bag_accepts`.
- `item/BallBagItem`: abrir con clic derecho, soltar Poké Balls encima y la descripción.
- `menu/BallBagMenu` (menú `caricraft:ball_bag`): la ventana. Los huecos de arriba solo enseñan: todos sus clics los resuelve el servidor contra lo que guarda la mochila, así que no se puede sacar más de lo que hay ni duplicar nada. El hueco de la mochila y la página llegan al cliente como datos del menú.
- `client/ballbag/BallBagScreen`: la ventana en el cliente, con la textura del cofre grande del propio Minecraft (no se copia), la cantidad encima de cada tipo y los botones.
- `server/ballbag/BallBags`: abrir la mochila, guardar al recoger del suelo y sacar un montón para el relleno de la mano.
- `mixin/ItemEntityBallBagMixin`: al recoger un objeto del suelo, si son Poké Balls y llevas la mochila, van a ella. Minecraft sigue haciendo lo demás (animación, estadísticas y quitar el objeto).
- No usa la API de Cobblemon: solo la etiqueta de objetos. Sin Cobblemon, la mochila existe pero no admite nada y no tiene receta.
