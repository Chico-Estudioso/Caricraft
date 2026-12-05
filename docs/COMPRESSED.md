# Bloques comprimidos

Bloques propios de Caricraft para guardar montañas de bloques comunes en poco sitio, al estilo de los mods de compresión. Cada bloque tiene **9 niveles**: 9 bloques de un nivel hacen 1 del siguiente.

| Nivel | Guarda | Nivel | Guarda |
|---|---|---|---|
| I | 9 | VI | 531 441 |
| II | 81 | VII | 4 782 969 |
| III | 729 | VIII | 43 046 721 |
| IV | 6 561 | IX | 387 420 489 |
| V | 59 049 | | |

## Qué bloques
22 bloques de Minecraft, con sus 9 niveles (198 en total):

- **Piedras:** roca, piedra, pizarra profunda rocosa, pizarra profunda, andesita, diorita, granito, toba y calcita.
- **Sueltos:** tierra, grava, arena, arena roja, arcilla (el bloque) y nieve (el bloque).
- **Nether:** netherrack, arena de almas, tierra de almas, piedra negra y basalto.
- **End y otros:** piedra del End y obsidiana.

## Cómo se hacen
- **Comprimir:** 9 del bloque (o del nivel anterior) llenando la mesa de trabajo → 1 del nivel siguiente.
- **Descomprimir:** 1 bloque comprimido solo en la mesa → 9 del nivel anterior.
- Las recetas están en `data/caricraft/recipe/compressed/` (comprimir: `<bloque>_<nivel>`; descomprimir: `<bloque>_<nivel>_unpack`). Como son datos, un datapack puede quitarlas o cambiarlas.
- No se desbloquean en el libro de recetas de Minecraft: se ven con JEI/EMI o se hacen directamente.

## Cómo son
- **Aspecto:** la textura del bloque de Minecraft (no se copia: el modelo la usa tal cual), un poco más oscura en cada nivel, con un marco oscuro y tantos **puntos dorados** abajo a la derecha como el nivel.
- **Nombre:** «Roca comprimida III», «Compressed Cobblestone III». La descripción dice cuántos bloques guarda.
- **Se pican igual que el original** y con la misma herramienta (pico o pala; la obsidiana pide pico de diamante). Sueltan el mismo bloque comprimido.
- **Más duros cuanto más nivel:** la dureza del original más un 50 % por nivel (el IX tarda 5,5 veces más) y la resistencia a explosiones por (nivel + 1).
- Conservan el sonido y el color en el mapa del original, y la arena de almas comprimida también frena. No caen (la arena y la grava comprimidas no caen) ni giran.
- Pestaña propia en el modo creativo: **Caricraft: bloques comprimidos**.

## Código
- `core/compress/Compression.java`: la lista de bloques, los niveles, las cuentas (9^nivel), dureza, resistencia y oscurecido. Tests en `CompressionTest`.
- `block/CompressedBlock.java` y `block/CompressedBlocks.java`: los bloques, sus objetos y la pestaña.
- `client/block/CompressedBlocksClient.java`: capa con recorte para el marco y el tinte por nivel.
- Recursos generados por `tools/compressed_blocks.py` (estados, modelos, botín, recetas, etiquetas de herramienta, nombres y las 9 texturas del marco). Para añadir un bloque: ponerlo en la lista de `Compression.BASES` **y** en la del script, y ejecutarlo. `CompressedResourcesTest` comprueba que no falte nada.
- Etiquetas: `caricraft:compressed_blocks` (bloques y objetos), `caricraft:compressed/pickaxe`, `caricraft:compressed/shovel` y `caricraft:compressed/needs_diamond_tool` (enlazadas desde las de Minecraft).
