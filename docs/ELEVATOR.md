# Ascensor

Bloque para subir y bajar entre pisos sin escaleras, como el ascensor clásico de *OpenBlocks*, con código y arte propios de
Caricraft.

## Cómo se usa
- **Salta** encima de un ascensor: subes al **siguiente ascensor del mismo color** que haya justo encima, en la misma
  columna. Si mantienes el salto, sigues subiendo piso a piso.
- **Agáchate** encima: bajas al siguiente del mismo color que haya debajo. Cada pulsación baja un piso.
- Entre los dos ascensores puede haber suelos, techos o lo que sea: no hace falta un hueco.
- El de destino necesita **dos bloques libres encima** (donde quepas). Si no los tiene, se salta y se busca el siguiente.
- Alcance: **32 bloques** como mucho entre dos ascensores (se cambia en la configuración).
- No funciona montado (en un caballo, un Pokémon…), volando en creativo ni en modo espectador.
- Conserva la dirección a la que miras y no hace daño de caída.

## Colores
- **Clic derecho con un tinte** para cambiarle el color (gasta el tinte, salvo en creativo).
- Un ascensor solo conecta con los de **su mismo color**: en una misma columna puedes tener dos líneas (por ejemplo, rojo para
  la mina y azul para la torre) que no se mezclan.
- Al romperlo y al cogerlo con la rueda del ratón **conserva el color**.

## Receta
8 de lana alrededor de una **perla de ender** → 1 ascensor del color de la lana (16 recetas, una por color).

| | | |
|---|---|---|
| Lana | Lana | Lana |
| Lana | Perla de ender | Lana |
| Lana | Lana | Lana |

Sale en la pestaña *Bloques funcionales* del modo creativo, en los 16 colores.

## Configuración (`config/caricraft.json`, bloque `elevator`)
| Clave | Por defecto | Qué hace |
|---|---|---|
| `enabled` | `true` | Con `false`, los ascensores son bloques normales |
| `range` | 32 | Bloques (2-256) que se buscan hacia arriba o hacia abajo |

## Cómo funciona (servidor con autoridad)
- El cliente solo avisa de que el jugador **ha saltado** o **se ha agachado** estando encima de un ascensor (paquete
  `caricraft:elevator`).
- El servidor comprueba que de verdad está encima de uno, busca el destino (`core/elevator/ElevatorRules`, con tests en
  `ElevatorRulesTest`) y lo mueve. Entre dos viajes del mismo jugador pasan al menos 5 ticks.
- El color es una propiedad del bloque (`color`). El objeto lo guarda en `minecraft:block_state` y la tabla de botín lo copia
  con `minecraft:copy_state`.

## Código
- `block/ElevatorBlock` (bloque, tinte y objeto con color) e `item/ElevatorBlockItem` (nombre con el color y descripción).
- `server/elevator/Elevators` (servidor) y `client/elevator/ElevatorClient` (salto y agacharse, y color del modelo).
- Texturas en gris (el juego las tiñe) generadas con `tools/elevator_textures.py`.
- Prueba en partida: rol `EL` de `tools/cobblemon_qa.py`.
