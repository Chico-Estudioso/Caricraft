# Ordenar inventario

Cobbleverse no trae ningún mod para ordenar el inventario, así que Caricraft lo hace. Junta los montones iguales y los ordena; lo decide el servidor.

![Cofre e inventario ordenados](img/ordenar_cofre.png)

## Cómo se usa
| Acción | Cómo |
|---|---|
| Ordenar un inventario | El **botón pequeño** arriba a la derecha de sus huecos (uno en el cofre, otro en tu inventario) |
| Ordenar el inventario que señalas | **Clic central** (rueda) sobre cualquiera de sus huecos |
| Cambiar la tecla | Opciones → Controles → Caricraft → «Ordenar el inventario señalado» (por defecto, el clic central) |

- Funciona en tu inventario y en cofres, cofres dobles, barriles, cajas de shulker, dispensadores, soltadores, tolvas y el CariBox.
- En **tu inventario** solo ordena la mochila de 27 huecos: la **barra rápida**, la armadura y la mano secundaria no se tocan.
- En **creativo** el clic central sigue copiando objetos como siempre: ahí solo funciona el botón.
- Con algo cogido en el ratón no ordena («Suelta lo que llevas en el ratón para ordenar»).
- En las mochilas y cofres de **Sophisticated Backpacks/Storage** no aparece: ya traen su propio botón de ordenar y su clic central.

## Orden
1. Herramientas, armas y armaduras (lo que se desgasta).
2. Bloques.
3. Comida.
4. El resto.

Dentro de cada parte, primero lo de Minecraft y después lo de cada mod, por nombre de objeto. Los objetos iguales con componentes distintos (libros con encantamientos distintos, pociones) se quedan aparte y juntos.

## Seguridad
- Solo toca huecos normales. Si algún hueco del inventario tiene reglas propias (resultado de crafteo, huecos de mods), no ordena nada («Este inventario no se puede ordenar»).
- Comprueba antes de mover nada que cada hueco acepta lo que le toca, y nunca pierde ni crea objetos. Si un mod dejó montones por encima del tope y al separarlos no caben, no toca nada.

## Código
- `core/inventory/InventorySort`: el reparto, en Java puro, con tests (`InventorySortTest`).
- `server/inventory/InventorySorter`: elige los huecos, comprueba que se pueden tocar, ordena y aplica.
- `client/ClientSort`: botones, clic central y tecla. Acción de red `SORT_INVENTORY` («menú:hueco»), protocolo de red 19.
