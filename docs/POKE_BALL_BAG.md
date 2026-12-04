# Mochila de Poké Balls

Una mochila pequeña que guarda **todas las Poké Balls que quieras, sin límite**, y **solo Poké Balls**. La llevas siempre encima y te olvidas de ir dejando montones de bolas en cofres: las metes arrastrando, te la pones en la mano y lanzas directamente desde ella.

## Fabricarla
Mesa de trabajo, sale en la pestaña **Herramientas y utilidades** del modo creativo:

```
 cuerda
cuero  Poké Ball  cuero
cuero  cuero      cuero
```

(5 de cuero, 1 cuerda y 1 Poké Ball). La receta solo existe si está Cobblemon. La mochila resiste el fuego y la lava, como el CariPhone.

## Guardar Poké Balls
- **Suelta las Poké Balls encima de la mochila** en el inventario, con clic izquierdo o derecho: entra el montón entero.
- O al revés: **coge la mochila con el ratón y pásala por encima** de los montones de Poké Balls (clic en cada uno) y se los va tragando.
- **Al recogerlas del suelo** entran solas en la mochila si la llevas encima, también las que lanzas y fallan.
- Admite cualquier tipo de Poké Ball (Poké, Super, Ultra, Master, las de Hisui…), cada tipo por separado. Cualquier otra cosa no entra: con la mochila en el ratón, clic sobre otro objeto los cambia de sitio como siempre.
- No tiene límite real: cada tipo llega a más de 9 trillones.

## Usarlas
- **Con la mochila en la mano, clic derecho lanza una Poké Ball del tipo elegido**, exactamente igual que si la tuvieras en la mano (la lanza el propio Cobblemon). La barra de acción dice cuántas quedan.
- **Mayús + clic derecho** cambia al tipo siguiente. En la barra rápida, el nombre de la mochila dice la bola elegida y cuántas hay (por ejemplo, «Mochila de Poké Balls · Ultra Ball ×37»).
- Si se acaba el tipo elegido, la mochila pasa sola al siguiente y te avisa.
- En creativo no se gasta ninguna.

## Sacarlas
- **Clic derecho sobre la mochila** en el inventario, con el ratón vacío: saca un montón (64, o lo que quede) del tipo elegido.
- Con la mochila en el ratón, **clic derecho en un hueco vacío**: deja allí un montón del tipo elegido.
- **Relleno de la mano**: si llevas Poké Balls en la mano y lanzas la última, y no te quedan en el inventario, el siguiente montón igual sale de la mochila (ver `REFILL.md`; se apaga con el relleno de la mano).

## Lo que guarda
- La descripción de la mochila (pasar el ratón por encima) enseña el total, cada tipo con su cantidad y cuál está elegido (▶).
- Lo guardado va en la propia mochila: si se la das a tu pareja, se lleva las bolas. Al morir, va a tu lápida como cualquier otro objeto.
- Se guarda el id de cada bola, no el objeto: si un día falta Cobblemon, la mochila no se pierde y sus bolas vuelven cuando vuelve el mod.

## Configuración (`config/caricraft.json`, bloque `ballBag`)
| Clave | Por defecto | Qué hace |
|---|---|---|
| `autoPickup` | `true` | Las Poké Balls que se recogen del suelo entran solas en la mochila. Con `false`, van al inventario como siempre |

Qué cuenta como Poké Ball lo decide la etiqueta de objetos `caricraft:ball_bag_accepts`, que incluye `#cobblemon:poke_balls`. Un datapack puede añadir más.

## Código
- `core/ballbag/BallLedger`: cuántas hay de cada tipo, meter, sacar y elegir, sin límite y sin desbordarse. Es Java puro e inmutable, con tests en `BallLedgerTest`.
- `item/BallBagData`: el componente de datos `caricraft:ball_bag` (lo guardado y la bola elegida) y la etiqueta `caricraft:ball_bag_accepts`.
- `item/BallBagItem`: los clics del inventario (como el saco de Minecraft: el servidor decide y el cliente solo lo adelanta), la descripción y el nombre.
- `server/ballbag/BallBags`:
  - lanzar: pone la bola un instante en la mano, la usa y descuenta la gastada;
  - cambiar de tipo, guardar al recoger del suelo y sacar un montón para el relleno de la mano.
- `mixin/ItemEntityBallBagMixin`: al recoger un objeto del suelo, si son Poké Balls y llevas la mochila, van a ella. Minecraft sigue haciendo lo demás (animación, estadísticas y quitar el objeto).
- No usa la API de Cobblemon: solo la etiqueta de objetos y lanzar la bola como objeto normal. Sin Cobblemon, la mochila existe pero no admite nada y no tiene receta.
