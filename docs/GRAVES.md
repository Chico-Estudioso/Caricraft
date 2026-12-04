# Lápidas del jugador

Al morir, lo que se te cae se guarda en una **lápida** en vez de quedarse tirado en el suelo. Así no se pierde nada por lava, cactus, el vacío o porque desaparezca con el tiempo.

## Cómo funciona
- La lápida sale **donde mueres**. Si ese sitio está ocupado (has muerto dentro de un bloque, por ejemplo), sale en el **hueco libre más cercano**, en un radio de 6 bloques.
- Prefiere un hueco seco: solo se pone en agua o lava si no hay nada mejor cerca.
- Si caes al **vacío**, sale en el último sitio donde pisaste suelo (el mod lo apunta cada segundo).
- Si no hay sitio en ningún lado, sale junto a tu cama o al punto de aparición del mundo.
- Te llega un mensaje en el chat con cuántos objetos guarda y sus coordenadas.
- **Clic derecho** en la lápida para recuperarlo todo:
  - cada cosa vuelve a su hueco (armadura puesta, escudo en la otra mano, la espada en su sitio de la barra);
  - si ese hueco ya está ocupado, va a cualquier otro;
  - lo que no quepa sale a tus pies.
- La lápida desaparece al recogerla.

## Quién puede abrirla
- Su dueño, siempre.
- Su **compañero de dúo**, si el servidor lo permite (lo permite por defecto). Los objetos van a su inventario, y al dueño le llega un aviso de que su compañero la ha recogido.
- Nadie más. Un administrador en creativo también puede abrirla.

## Seguridad
- **No se puede romper**, ni la mueven pistones, ni le afectan explosiones.
- No es un contenedor: ni tolvas ni otros mods pueden sacar nada de ella.
- Si algo la quita igualmente (un comando o un mod de construcción), suelta lo que guardaba en el sitio, para que no se pierda.
- Si algo falla al ponerla, los objetos se quedan en el suelo como siempre. El mod nunca borra nada.

## App Lápidas
App gratis del CariPhone, en la sección **Aventura**:

- **Encender o apagar** las lápidas para ti. Es personal y vienen encendidas. Apagadas, al morir los objetos caen al suelo como siempre.
- **Lápidas por recoger**, de la más nueva a la más vieja (hasta 20):
  - las tuyas y las de tu compañero, si puedes abrirlas;
  - con las coordenadas, la dimensión, hace cuánto y cuántos objetos guardan;
  - si estás en la misma dimensión, también a cuántos bloques.

## Con otros mods
- **Lenient Death** (en el modpack) sigue funcionando: los objetos que decide conservar (Pokédex, mochilas, la Master Ball…) se quedan en tu inventario, y a la lápida va solo lo que de verdad cae. Su brillo, su vida extra de 15 minutos y su vuelta al vacío ya no hacen falta, porque los objetos están en la lápida.
- El **CariPhone** no cae nunca: vuelve solo al reaparecer.
- Con la regla **keepInventory** no cae nada, así que no sale lápida.
- Lo que cae de los huecos de otros mods (accesorios, por ejemplo) también va a la lápida y vuelve al inventario normal.

## Configuración (`config/caricraft.json`, bloque `graves`)
| Clave | Por defecto | Qué hace |
|---|---|---|
| `enabled` | `true` | El servidor pone lápidas. Con `false`, todo cae al suelo y la app no sale |
| `duoAccess` | `true` | El compañero de dúo también puede abrirlas |
| `searchRadius` | 6 | Bloques alrededor de la muerte en los que se busca hueco (1 a 16) |

## Código
- `core/graves/GraveRules`: cuándo sale, quién la abre, dónde se pone y a qué hueco vuelve cada objeto. Es Java puro, con tests en `GraveRulesTest`.
- `mixin/ServerPlayerGraveMixin`: marca el principio y el final de `ServerPlayer.die`. No cambia cómo se sueltan los objetos, así que no choca con Lenient Death ni con otros mods.
- `server/graves/PlayerGraves`:
  - recoge las entidades de objeto que aparecen durante la muerte (evento `ServerEntityEvents.ENTITY_LOAD`) y busca el sitio;
  - pone la lápida, la abre y prepara la app.
- `server/graves/GraveData`: índice de las lápidas (`data/caricraft_graves.dat`) para la app, sin cargar chunks.
- `block/PlayerGraveBlock` y `PlayerGraveBlockEntity`: el bloque y lo que guarda, con el hueco de origen de cada objeto.
- `client/phone/GravesPages`: la app. Acción `GRAVES_TOGGLE` y `PhoneSnapshot.GravesView` (protocolo de red 39).
- La preferencia de cada jugador se guarda en su perfil (`graves` en el estado del mod).
