# Taller: Infusor de encantamientos y Desencantador

App gratuita del CariPhone (sección Aventura) con dos herramientas que usan bloques de Minecraft cercanos:

- **Infusor**, junto a una **mesa de encantamientos**: eliges el objeto, el encantamiento y su **nivel exacto**, y pagas experiencia y lapislázuli. Sin azar.
- **Desencantador**, junto a un **afilador**: pasas un encantamiento de un objeto a un libro (y separas libros con varios encantamientos).

![Infusor con una espada de diamante](img/taller_infusor.png)

## Cómo se abre
- **Clic derecho con el CariPhone en la mano** sobre la mesa de encantamientos (abre el Infusor) o sobre el afilador (abre el Desencantador). Con cualquier otra cosa en la mano, la mesa y el afilador funcionan como siempre.
- O desde la app **Taller** del móvil, estando a **8 bloques o menos** (`workshop.range`) de la mesa o del afilador.

## Infusor
- **Abierto desde el principio**, con todos los encantamientos y a cualquier nivel del desafío (configuración v4: `infuserTier: overworld`, `infuserLevel: 1`). Los servidores que seguían con el requisito antiguo (Infierno, nivel 10) se migran solos; si el administrador había puesto otro, se respeta. Con un requisito, la pestaña sale con un candado y dice qué falta. El **Desencantador** no tiene requisito.

  ![Infusor con candado](img/taller_infusor_bloqueado.png)
- Lista lo que llevas encima que se puede encantar: herramientas, armas, armaduras, libros… (y la mano secundaria).
- Al elegir un objeto salen los encantamientos que admite y que no chocan con los que ya tiene (Afilado y Castigo no van juntos, Protección y sus variantes tampoco…). Los de la mesa de Minecraft y, además, los **especiales** (★): de serie, **Reparación** (ver abajo). Los demás de tesoro (Paso helado, Velocidad del alma…) no salen salvo que el servidor los añada, y las maldiciones nunca.
- Cada nivel es un botón con lo que cuesta: «IV · 9 niv.». Sube un encantamiento que ya tiene (Afilado III → V) o añade uno nuevo.
- Un **libro** normal se convierte en un libro encantado (de uno en uno).

### Estanterías
Como en la mesa de Minecraft, las estanterías alrededor (a dos bloques, con aire entre medias) suben el nivel máximo. **El nivel máximo de cada encantamiento solo sale con las 15 estanterías** (la mesa a nivel 30). Con menos, la parte proporcional y nunca el máximo: con 14, hasta Afilado IV; con 8, hasta Afilado III; sin ninguna, solo nivel I. El botón de un nivel sin estanterías suficientes dice «· estanterías».

### Especiales: Reparación
- **Reparación** sale en el Infusor como encantamiento **especial** (★, en dorado y arriba de la lista), tanto en un objeto que la admita como en un **libro** (un libro normal se convierte en un libro de Reparación).
- Pide la mesa con **las 15 estanterías** (`workshop.specialShelves`). Sin ellas, el botón dice «I · 15 estanterías».
- Cuesta **4 veces lo normal** (`workshop.specialCostMultiplier`): en un objeto limpio, **18 niveles y 4 lapislázuli**; con un encantamiento ya puesto, 26; con tres o más, el tope de 30. El botón lo dice: «I · 18 niv. · 4 lapis».
- No choca con nada salvo con Infinito (en los arcos), como en Minecraft.
- El servidor puede añadir otros de tesoro a `workshop.specialEnchantments` (por ejemplo `"minecraft:frost_walker"` o `"minecraft:swift_sneak"`) o dejar la lista vacía para que el Infusor vuelva a dar solo los de la mesa. Las maldiciones no salen aunque se pongan.

### Coste
| | Fórmula |
|---|---|
| Niveles de experiencia | nivel × (2 + rareza) × 0,75, más 2 por cada encantamiento que ya tenga el objeto; entre 1 y 30 |
| Lapislázuli | 1 por nivel (`workshop.lapis`) |

La rareza es el coste de yunque de Minecraft (1 común, 2 poco común, 4 raro, 8 muy raro). Con un objeto limpio:

| Encantamiento | Niveles |
|---|---|
| Afilado V, Eficiencia V, Poder V | 11 |
| Protección IV | 9 |
| Irrompibilidad III | 9 |
| Fortuna III, Botín III | 14 |
| Toque de seda | 8 |
| Espinas III | 23 |

Más barato que la mesa normal (30 niveles por un resultado al azar), pero acumular encantamientos encarece cada uno (+2 niveles por cada uno que ya tenga).

## Desencantador

![Desencantador abierto con clic derecho en el afilador](img/taller_desencantador.png)
- Lista lo que llevas con encantamientos. Al elegir uno, cada encantamiento tiene su botón «A un libro · N niv.».
- Gasta **un libro** normal del inventario y la **mitad** de niveles de lo que costaría infundirlo (Afilado V: 6). El objeto se queda con el resto de encantamientos.
- Un libro encantado con varios encantamientos se puede separar; uno con un solo encantamiento, no.
- Las **maldiciones** no se pueden pasar a un libro.

## Encantamientos por encima del máximo (yunque)
Ni Cobbleverse ni ningún otro mod del modpack sube los encantamientos por encima de su máximo normal. Solo hay alguno suelto del mercado negro con +1. Por eso Caricraft añade la subida al estilo Apotheosis, **solo con el yunque**:

- Junta dos encantamientos **iguales del mismo nivel**, a partir del máximo normal, y el nivel sube uno. Valen dos libros, el objeto y un libro, o dos objetos iguales.
- El Infusor y la mesa de encantamientos siguen llegando solo al máximo normal. Para conseguir Fortuna IV, se hacen dos libros de Fortuna III en el Infusor y se juntan en el yunque.
- Coste **fijo**: 30 niveles para pasar del máximo al siguiente nivel (Fortuna III → IV) y 5 más por cada nivel después (IV → V: 35; V → VI: 40; VI → VII: 45). Nunca sale «¡Demasiado caro!».
- Si el yunque pone también otros encantamientos, se suma su coste normal, por ejemplo al echar Irrompibilidad III en un pico de Fortuna V. Lo mismo pasa con la reparación y el nombre.
- Lo que ya está por encima del máximo **no baja**: un pico de Fortuna V más un libro de Fortuna III se queda en Fortuna V. Minecraft lo habría recortado a III.
- Dos niveles por debajo del máximo, como Fortuna II + II, funcionan igual que siempre.

| Máximo normal | Tope | Ejemplos |
|---|---|---|
| I | I (no sube) | Reparación, Toque de seda, Infinidad |
| II | IV | Golpe, Retroceso |
| III | VII | Fortuna, Irrompibilidad, Saqueo, Botín, Espinas |
| IV | VIII | Protección, Caída de pluma |
| V | X | Eficiencia, Afilado, Poder |

Con `overMaxLevels` se cambia el tope de un encantamiento concreto. Por defecto, Atracción llega a V y Carga rápida a IV, porque con más niveles se rompen. El tope nunca baja del máximo normal ni pasa de X.

## Seguridad
Todo lo comprueba el servidor: la categoría y el nivel del desafío, la distancia a la mesa o al afilador, las estanterías, que el objeto sigue en su hueco, que el encantamiento se puede poner, la experiencia, el lapislázuli y el libro. En creativo no cuesta nada.

## Configuración (`config/caricraft.json`, bloque `workshop`)
| Clave | Por defecto | Qué hace |
|---|---|---|
| `enabled` | `true` | Activa el Taller (app y clic derecho) |
| `range` | 8 | Bloques hasta la mesa o el afilador (2 a 16) |
| `costMultiplier` | 1,0 | Multiplica los niveles que cuesta todo (0,1 a 5) |
| `lapis` | `true` | El Infusor gasta lapislázuli |
| `disenchant` | `true` | Activa el Desencantador |
| `infuserTier` | `overworld` | Categoría del Desafío Dúo que abre el Infusor (`overworld`, `nether` o `end`) |
| `infuserLevel` | 1 | Nivel del Desafío Dúo que abre el Infusor (1 = sin requisito) |
| `specialEnchantments` | `["minecraft:mending"]` | Encantamientos especiales (de tesoro) que también salen en el Infusor; nunca maldiciones |
| `specialCostMultiplier` | 4,0 | Multiplica la experiencia y el lapislázuli de los especiales |
| `specialShelves` | 15 | Estanterías que pide la mesa para un especial (0 a 15) |
| `overMaxEnchantments` | `true` | Deja subir encantamientos por encima del máximo con el yunque |
| `overMaxBaseCost` | 30 | Niveles para pasar del máximo normal al siguiente |
| `overMaxCostStep` | 5 | Niveles de más por cada nivel después |
| `overMaxLevels` | Atracción 5, Carga rápida 4 | Tope por encantamiento (`"minecraft:lure": 5`) |

## Código
- `core/enchanting/EnchantingRules`: costes y límite por estanterías (también de los especiales: `specialCost`, `specialLapis`, `specialMaxLevelFor`), en Java puro con tests (`EnchantingRulesTest`).
- `server/workshop/Workshop`: busca la mesa y el afilador, cuenta estanterías (`EnchantingTableBlock.BOOKSHELF_OFFSETS`), prepara la vista del móvil (los especiales de `specialEnchantments` que existen, no son de la mesa ni maldiciones, con `WorkshopOption.special`) e infunde o desencanta.
- `server/workshop/WorkshopInteraction`: el clic derecho con el CariPhone (`UseBlockCallback`).
- `core/enchanting/OverMaxRules` (tope, coste y fusión, con `OverMaxRulesTest`), `server/workshop/OverMaxAnvil` y los mixins `AnvilMenuOverMaxMixin` (servidor, resultado y coste) y `AnvilScreenOverMaxMixin` (cliente, quita «¡Demasiado caro!» cuando hay resultado).
- `client/phone/WorkshopPages`: la app. Acciones `WORKSHOP_INFUSE` y `WORKSHOP_DISENCHANT`, `PhoneSnapshot.WorkshopView` (protocolo de red 20).
