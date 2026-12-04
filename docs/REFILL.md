# Relleno de la mano

Cuando gastas lo último que tenías en la mano, el mod te pone en esa mano el siguiente montón igual que lleves en el inventario. Por ejemplo, construyes con piedra, pones la última de la mano y tienes otro montón de piedra en la mochila: ese montón pasa solo a la mano y sigues construyendo sin abrir el inventario.

## Cuándo se rellena
- Al **poner el último bloque** o usar sobre un bloque lo último de la mano: semillas, antorchas, harina de hueso…
- Al **usar en el aire** lo último de la mano: bolas de nieve, perlas de Ender, cohetes de fuegos artificiales…
- Con la **mano principal** y con la **secundaria**.
- No se rellena:
  - en creativo, porque ahí no se gasta nada;
  - si en la mano queda algo, como el cubo vacío al vaciar uno de agua.

## De dónde sale
- Solo de un montón **exactamente igual**: el mismo objeto con los mismos datos. Una piedra con nombre no se rellena con piedra normal, ni un libro encantado con otro distinto.
- Primero de la **mochila** (los 27 huecos de arriba), para no deshacer la barra rápida. Si en la mochila no hay, de **otro hueco de la barra rápida**.
- **Poké Balls**: si no quedan en el inventario, el montón sale de la **mochila de Poké Balls** (ver `POKE_BALL_BAG.md`).
- El montón se mueve entero a la mano: no se crea ni se pierde nada.

## Encender y apagar
- Viene encendido. Cada jugador puede apagarlo para sí en **Ajustes → Relleno de la mano** del CariPhone; la preferencia se guarda en el servidor.
- El servidor puede apagarlo para todos en `config/caricraft.json`:

| Clave | Por defecto | Qué hace |
|---|---|---|
| `refill.enabled` | `true` | El servidor rellena la mano. Con `false` no lo hace a nadie y la opción no sale en Ajustes |

## Código
- `core/inventory/HandRefill`: cuándo toca rellenar y de qué hueco sale. Es Java puro, con tests en `HandRefillTest`.
- `mixin/ServerPlayerGameModeRefillMixin`: apunta lo que hay en la mano al empezar `useItemOn` y `useItem` en el servidor y lo comprueba al acabar. No cambia lo que hace cada objeto.
- `server/inventory/HandRefiller`: mueve el montón en el servidor, que es quien decide; el cliente lo recibe con la sincronización normal del inventario.
- Acción `TOGGLE_REFILL` y campo `refillEnabled` de `PhoneSnapshot` (protocolo de red 39). La preferencia de cada jugador va en su perfil (`refill`).
