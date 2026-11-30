# Taller: Infusor de encantamientos y Desencantador

App gratuita del CariPhone (sección Aventura) con dos herramientas que usan bloques de Minecraft cercanos:

- **Infusor**, junto a una **mesa de encantamientos**: eliges el objeto, el encantamiento y su **nivel exacto**, y pagas experiencia y lapislázuli. Sin azar.
- **Desencantador**, junto a un **afilador**: pasas un encantamiento de un objeto a un libro (y separas libros con varios encantamientos).

![Infusor con una espada de diamante](img/taller_infusor.png)

## Cómo se abre
- **Clic derecho con el CariPhone en la mano** sobre la mesa de encantamientos (abre el Infusor) o sobre el afilador (abre el Desencantador). Con cualquier otra cosa en la mano, la mesa y el afilador funcionan como siempre.
- O desde la app **Taller** del móvil, estando a **8 bloques o menos** (`workshop.range`) de la mesa o del afilador.

## Infusor
- **Se abre a mitad de camino del Infierno:** cuando el dúo está en la **categoría Infierno** del Desafío Dúo (alguien ha entrado en el Nether) y llega al **nivel 10** de desafío (`workshop.infuserTier` y `workshop.infuserLevel`). Antes, la pestaña sale con un candado y dice qué falta («Ahora: Superficie, nivel 4»); el servidor lo rechaza aunque se intente. En la categoría Fin está abierto. Si las categorías del desafío están desactivadas solo cuenta el nivel, y sin Desafío Dúo no hay requisito. El **Desencantador** no tiene requisito.

  ![Infusor con candado](img/taller_infusor_bloqueado.png)
- Lista lo que llevas encima que se puede encantar: herramientas, armas, armaduras, libros… (y la mano secundaria).
- Al elegir un objeto salen los encantamientos que admite y que no chocan con los que ya tiene (Afilado y Castigo no van juntos, Protección y sus variantes tampoco…). Solo los de la mesa de Minecraft: **Reparación y los encantamientos de tesoro no salen** (se consiguen en cofres, comerciando o en la Tienda Élite).
- Cada nivel es un botón con lo que cuesta: «IV · 9 niv.». Sube un encantamiento que ya tiene (Afilado III → V) o añade uno nuevo.
- Un **libro** normal se convierte en un libro encantado (de uno en uno).

### Estanterías
Como en la mesa de Minecraft, las estanterías alrededor (a dos bloques, con aire entre medias) suben el nivel máximo. Con **15**, cualquier nivel; con menos, la parte proporcional: con 8 estanterías, hasta Afilado III; sin ninguna, solo nivel I. El botón de un nivel sin estanterías suficientes dice «· estanterías».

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
| `infuserTier` | `nether` | Categoría del Desafío Dúo que abre el Infusor (`overworld`, `nether` o `end`) |
| `infuserLevel` | 10 | Nivel del Desafío Dúo que abre el Infusor (1 = sin requisito) |

## Código
- `core/enchanting/EnchantingRules`: costes y límite por estanterías, en Java puro con tests (`EnchantingRulesTest`).
- `server/workshop/Workshop`: busca la mesa y el afilador, cuenta estanterías (`EnchantingTableBlock.BOOKSHELF_OFFSETS`), prepara la vista del móvil e infunde o desencanta.
- `server/workshop/WorkshopInteraction`: el clic derecho con el CariPhone (`UseBlockCallback`).
- `client/phone/WorkshopPages`: la app. Acciones `WORKSHOP_INFUSE` y `WORKSHOP_DISENCHANT`, `PhoneSnapshot.WorkshopView` (protocolo de red 20).
