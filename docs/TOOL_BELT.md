# Cinturón de herramientas

Un cinturón que lleva de **2 a 9 herramientas** fuera del inventario y un **menú radial** para cambiar la herramienta de la
mano por una del cinturón sin abrir nada. Funciona como el conocido mod *Tool Belt*, pero es código y arte propios de Caricraft
(no se copia nada de aquel mod) y no necesita Trinkets ni Accessories.

## Fabricación

| Objeto | Receta (mesa de trabajo) |
|---|---|
| **Cinturón de herramientas** (2 huecos) | `·H·` / `C·C` / `CLC` — H = hilo, C = cuero, L = lingote de hierro |
| **Bolsa para el cinturón** | `·H·` / `C·C` / `·C·` — H = hilo, C = cuero |
| **Mejora** | Cinturón + bolsa, en cualquier posición (también en la cuadrícula 2×2 del inventario): el mismo cinturón con **un hueco más** y todo lo que llevaba dentro. Hasta **9 huecos** (7 bolsas). |

Los dos objetos salen en la pestaña *Herramientas y utilidades* del modo creativo.

## Cómo se usa

- **Menú radial — mantén `G`** (se cambia en *Controles → Caricraft Mod*). Aparecen los huecos en círculo, el 1 arriba y los
  demás en el sentido de las agujas del reloj, con lo que llevas en la mano en el centro. Señala un hueco con el ratón y
  **suelta la tecla**: lo de la mano y lo del hueco se intercambian. También vale **hacer clic** en el hueco o pulsar su
  **número** (1-9).
  - Si solo **tocas** la tecla (menos de un cuarto de segundo), el menú se queda abierto hasta que eliges, pulsas `Esc` o
    vuelves a pulsar la tecla.
  - Con la mano vacía, la herramienta pasa a la mano; con el hueco vacío, lo de la mano se guarda en él.
  - Si lo de la mano **no cabe** en el cinturón (por ejemplo, bloques), se **aparta a un hueco libre del inventario** y la
    herramienta pasa a la mano. Si el hueco elegido está vacío, o no hay sitio en el inventario, no pasa nada y un aviso
    explica por qué.
- **Hueco del cinturón puesto**: a la izquierda del inventario (encima del de la papelera) hay un hueco para llevar el cinturón
  puesto, fuera del inventario. Clic con un cinturón en el ratón para ponértelo (si ya llevabas otro, se cambian), clic con el
  ratón vacío para quitártelo y **clic derecho** para abrir sus huecos.
- **Mayús + clic derecho** con un cinturón en la mano también te lo pone.
- **Clic derecho** con el cinturón en la mano abre sus huecos para meter y sacar herramientas (Mayús + clic las mueve de un lado
  a otro). Mientras está abierto, ese cinturón no se puede mover de su hueco.
- Tecla opcional **«Cinturón de herramientas: abrir el cinturón puesto»** (sin asignar de serie).

El cinturón que usa el menú radial es **el puesto**; si no llevas ninguno puesto, el **primero del inventario** (barra rápida,
resto del inventario y mano izquierda). Un cinturón que tienes en la mano derecha no se usa (no puede cambiarse por sí mismo):
póntelo o guárdalo.

### Qué cabe

- Todo lo que **no se apila**: herramientas, armas, arcos, cubos, cañas, tijeras, mecheros, armaduras sueltas, objetos de otros
  mods que no se apilan…
- **Nunca**: otro cinturón, cajas de shulker, saquitos, la mochila de Poké Balls, el CariPhone, ni nada que lleve objetos dentro.
- Etiquetas para servidores (datapack):
  - `caricraft:tool_belt_allowed` — objetos que caben **aunque se apilen** (vacía de serie; por ejemplo, antorchas).
  - `caricraft:tool_belt_denied` — objetos que **nunca** caben aunque no se apilen.

## Se ve en el jugador

El cinturón puesto se dibuja en la cintura (por encima de los pantalones o del peto si los llevas) con las **dos primeras
herramientas** colgando a los lados. Lo ven todos los jugadores.

## Al morir

- Sin `keepInventory`, el cinturón puesto **cae al suelo con todo lo que lleva**, como el resto del inventario; si las lápidas
  están activas, va a la lápida.
- Con `keepInventory`, sigue puesto al reaparecer.
- Un cinturón guardado en el inventario se comporta como cualquier otro objeto.

## Para desarrolladores

- `core/belt/BeltRules` (Java puro, con tests en `ToolBeltRulesTest`): huecos (2-9), qué cabe, qué pasa al elegir un hueco
  (`NOTHING`, `STORE`, `TAKE`, `SWAP`, `STASH_AND_TAKE`, `REFUSE_*`) y qué hueco del menú radial señala el ratón.
- `item/ToolBeltData`: componente `caricraft:tool_belt_slots` (huecos), lo guardado en el componente de contenedor de
  Minecraft (`minecraft:container`), las etiquetas, el dato adjunto al jugador `caricraft:worn_tool_belt` (el cinturón puesto:
  se guarda con el jugador, pasa a la reaparición y se sincroniza con todos los clientes para dibujarlo) y la receta especial
  `caricraft:tool_belt_upgrade`.
- `menu/ToolBeltMenu` (menú `caricraft:tool_belt`): la ventana; el cliente recibe qué cinturón es y cuántos huecos tiene.
- `server/belt/ToolBelts`: lo que hace el servidor con el paquete `caricraft:tool_belt` (cambiar con la mano, hueco del
  cinturón puesto, abrir el puesto) y la caída al morir (`mixin/PlayerToolBeltDeathMixin`, dentro de la muerte para que las
  lápidas lo recojan). El cliente nunca mueve objetos: solo pide; el servidor comprueba hueco, cinturón, ventana y objeto.
- Cliente (`client/belt`): `ToolBeltClient` (teclas, hueco junto al inventario), `ToolBeltRadialScreen`, `ToolBeltScreen` y
  `ToolBeltLayer` (dibujo en el jugador).
- Texturas generadas por `tools/tool_belt_textures.py` (arte propio).
- QA en partida: rol `TB` de `tools/cobblemon_qa.py`.
