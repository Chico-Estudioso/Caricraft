# Tienda Élite

App de pago del CariPhone para **gastar los Carins que sobran** en objetos de Minecraft: equipo encantado, libros encantados, recursos a montones y objetos que en Cobbleverse no se pueden conseguir de otra forma. Va **por niveles**, al ritmo del Desafío Dúo: lo básico para sobrevivir desde el principio y lo más potente solo al llegar al End.

![Tienda Élite en el CariPhone](img/tienda_elite.png)

## Cómo funciona

- **Viene de serie** desde la configuración v4 (`elite.unlockedFromStart`): no hay que comprarla ni tener las demás apps. Sale en el inicio, en «Día a día». Con `unlockedFromStart: false` vuelve a ser una app de **2.000 Carins** que pide todas las demás.
- Es **la última app**: la tienda solo la vende cuando el dúo ya tiene **todas las demás apps de pago** (hoy Crónicas, Exploración, Estadísticas, CariLens, TP Dúo, CariCamp, CariBox y Hucha). Mientras falte alguna, la ficha de la app y la tienda dicen cuáles faltan.
- La lista no está escrita a mano: se calcula con el catálogo de apps. Si en el futuro se añade una app nueva, los dúos que aún no tengan la Élite también la necesitarán, pero **a quien ya la compró no se le vuelve a bloquear** (la propiedad se comprueba antes que los requisitos). Las apps desactivadas en la configuración, las gratuitas, las «próximamente» y las mejoras no cuentan.
- Tiene un **catálogo fijo** de 135 artículos en cuatro pestañas: Equipo, Libros, Granel y Raros (especiales). A diferencia del Mercado, no rota cada día.
- Algunos artículos tienen un **límite de compras por semana** para cada dúo. Se renueva el lunes a las 00:00 de la zona horaria del servidor (`timeZone`). Los materiales básicos no tienen límite.
- El **servidor** decide todo: comprueba la app, el límite y el saldo, cobra, crea el objeto con sus encantamientos y lo entrega. Si no cabe en el inventario, lo deja en el suelo. Si algo falla al entregarlo, devuelve los Carins.
- Los encantamientos son los de Minecraft 1.21.1, siempre compatibles entre sí y nunca por encima de su nivel máximo normal.
- Cada compra suma a las estadísticas del dúo `elite_purchases` y `elite_spent`, que usa el capítulo «Tienda Élite» del libro de misiones.

## Niveles

Cada artículo pertenece a un nivel que sigue la **categoría del Desafío Dúo** (ver `docs/CHALLENGE.md`): sube la primera vez que alguien del dúo entra en el Nether o en el End, y nunca baja.

| Nivel | Se abre | Qué hay |
|---|---|---|
| **Superficie** | Desde el principio | Herramientas, armas y armadura de **hierro** con encantamientos suaves (Protección II, Afilado II, Eficiencia II), un pico y una espada de diamante sencillos, escudo, arco y caña; libros de nivel bajo (Protección II, Eficiencia III…); materiales básicos (hierro, carbón, cobre, redstone, troncos, cristal, antorchas…); manzanas doradas, etiquetas, montura, huevos, leche, miel y tarta. |
| **Infierno** | Al entrar en el Nether | **Diamante** bien encantado (Afilado IV, Protección III, Fortuna II, Toque de seda), peto con Protección contra el fuego IV, arco, ballesta y tridente; libros de nivel alto sin Reparación; oro, diamantes (16), obsidiana, cuarzo, perlas, frascos de experiencia; **pociones** (resistencia al fuego, curación, regeneración, fuerza, visión nocturna), varas de blaze, lágrimas de ghast, esponjas, corazón del mar y caparazón de tortuga. |
| **Fin** | Al entrar en el End | **Netherita** al máximo con **Reparación**, élitros, arco Infinidad, tridente y ballesta maestros; libros de Reparación, Fortuna III, Botín III, Afilado V, Sigilo rápido…; diamantes (64), lingotes de netherita, cohetes; **tótems**, manzana encantada, cajas y caparazones de shulker, plantilla de netherita, estrella del Nether, faro, conducto, fragmentos de eco, poción de caída lenta y cabeza de dragón. |

![Pociones del Infierno en la Tienda Élite](img/tienda_elite_pociones.png)

- Lo del nivel siguiente se ve en la tienda, apagado y con el botón «Bloqueado». La cabecera dice qué falta («se abre cuando alguien del dúo entre en el End»).
- Comprarlo antes de tiempo lo rechaza el servidor sin cobrar nada («Eso se desbloquea en la categoría Fin del Desafío Dúo»).
- Lo más potente cuesta más que antes (espada de netherita 6.500, peto 7.000, élitros 9.000, tótem 3.000, faro 11.000), y lo de la superficie es barato (de 100 a 900 Carins), para que la tienda ayude desde el principio sin regalar el final.
- **Por defecto todo está a la venta desde el principio** (`elite.tierGating: false`, desde la configuración v4; los servidores que tenían `true` se migran a `false`). Con `true`, lo del Infierno y el Fin se desbloquea con la categoría del desafío.
- **Precios v4**:
  - bajan los libros, sobre todo los clave: Reparación 1.200, Fortuna III 900, Botín III 900, Irrompibilidad III 450, Protección IV 550, Afilado V 900, Eficiencia V 900;
  - las herramientas y armaduras que los llevan, un poco (un 5-10 %);
  - suben los de final de partida: élitros 16.000, 4 lingotes de netherita 9.500, 64 diamantes 7.500, 64 frascos de experiencia 2.600, 64 cohetes 900 y 16 manzanas doradas 2.000;
  - en la tienda en ₽ del CobbleCentro suben los objetos de Cobblemon más fuertes: Master Ball 250.000, Parche de habilidad 75.000, Cápsula de habilidad 25.000, 5 caramelos raros 20.000 y 3 caramelos XL 22.000;
  - en el Mercado: caramelo raro 350, cápsula de habilidad 1.200 y 2 caramelos M 120 Carins.

## Cambio de monedas

![Cambio de monedas](img/tienda_elite_cambio.png)

Botón «Cambio de monedas» dentro de la Tienda Élite. Cambia Carins por **esmeraldas** y por **CobbleDollars** (la moneda de las tiendas de Cobbleverse), y al revés:

| Cambio | Por defecto |
|---|---|
| Comprar 1 esmeralda | 15 Carins |
| Vender 1 esmeralda | 8 Carins |
| Comprar ₽1.000 | 12 Carins |
| Vender ₽1.000 | 8 Carins |

- Botones de 1, 16 y 64 esmeraldas, y de ₽1k, ₽10k y ₽100k (1, 10 y 100 paquetes de ₽1.000). Los que no se pueden usar (sin saldo, sin esmeraldas o por encima del tope) salen apagados.
- **Comprar siempre sale más caro que vender**, así que ir y volver nunca da beneficio. La configuración no deja poner un precio de venta mayor que el de compra.
- **Tope diario de lo que entra en Carins** al vender: 600 Carins por dúo y día (cabe una pila de 64 esmeraldas). Se renueva a las 00:00 de `timeZone`. Comprar no gasta tope. Así las granjas de esmeraldas o el dinero de Cobbleverse no inflan la economía de Carins.
- Las esmeraldas se cogen y se dan en el inventario del jugador (si no caben, se dejan en el suelo). Los CobbleDollars se leen y se cambian en el saldo de CobbleDollars del jugador. Sin CobbleDollars instalado, solo se ven las esmeraldas.
- El servidor decide todo. Si algo falla al entregar, devuelve los Carins. Si falla al abonar, devuelve las esmeraldas o los CobbleDollars.

## Por qué hay «especiales»

En COBBLEVERSE no hay evocadores, shulkers, blazes, ghasts, guardianes, tortugas, abejas, vacas ni gallinas, y el Wither no puede aparecer. Esta tienda es la única forma de conseguir tótems, cajas de shulker, estrellas del Nether (y faros), varas de blaze (y por tanto pociones), lágrimas de ghast, esponjas, caparazones de tortuga, miel, huevos o leche. Por eso esos artículos son caros y tienen límite semanal.

## Configuración

En `config/caricraft.json`:

| Opción | Por defecto | Qué hace |
|---|---|---|
| `elite.enabled` | `true` | Activa la app y la tienda. |
| `elite.priceMultiplier` | `1.0` | Multiplica todos los precios de la tienda (de 0,1 a 10). |
| `elite.tierGating` | `false` | Si es `true`, lo del Infierno y del Fin solo se vende al llegar a esa categoría del desafío. |
| `elite.unlockedFromStart` | `true` | La tienda viene de serie; con `false`, es una app de 2.000 Carins que pide las demás. |
| `prices.elite` | `2000` | Precio de la app (igual que el resto de apps). |
| `elite.exchange.enabled` | `true` | Activa el cambio de monedas. |
| `elite.exchange.emeraldBuy` / `emeraldSell` | `15` / `8` | Carins por esmeralda al comprar y al vender. |
| `elite.exchange.cobbleDollarsPack` | `1000` | CobbleDollars de cada paquete. |
| `elite.exchange.cobbleDollarsBuy` / `cobbleDollarsSell` | `12` / `8` | Carins por paquete al comprar y al vender. |
| `elite.exchange.dailyCarinsCap` | `600` | Carins que un dúo puede sacar vendiendo cada día (0 = sin tope). |

El catálogo se puede sustituir con `config/caricraft_elite.json`, con el mismo formato que `caricraft/default_elite.json` del JAR:

```json
{"offers": [
  {"id": "espada_netherita", "category": "equipo", "tier": "end", "item": "minecraft:netherite_sword", "count": 1, "price": 6000,
    "weeklyStock": 1, "enchantments": {"minecraft:sharpness": 5, "minecraft:mending": 1}},
  {"id": "pocion_resistencia_fuego", "category": "especiales", "tier": "nether", "item": "minecraft:potion", "count": 3,
    "price": 600, "weeklyStock": 3, "potion": "minecraft:long_fire_resistance"}
]}
```

- `category` es `equipo`, `libros`, `recursos` o `especiales`.
- `tier` es `overworld` (por defecto), `nether` o `end`.
- `potion` (opcional) es la poción que lleva el objeto (`minecraft:potion`, `splash_potion`, `lingering_potion` o `tipped_arrow`), con el id de Minecraft (`minecraft:long_fire_resistance`, `minecraft:strong_healing`…).
- `weeklyStock: 0` significa sin límite.
- En un libro (`minecraft:enchanted_book`), los encantamientos van guardados en el libro.
- Los artículos con un objeto, encantamiento, nivel o poción que no exista se descartan al arrancar, y el registro del servidor dice cuáles.

## Catálogo por defecto

135 artículos. «Límite» es por dúo y semana (— = sin límite).

### Equipo

| Nivel | Artículo | Objeto | Cantidad | Precio | Límite | Encantamientos |
|---|---|---|---|---|---|---|
| Superficie | `espada_hierro` | `iron_sword` | 1 | 250 | 2 | Afilado II, Irrompibilidad II |
| Superficie | `hacha_hierro` | `iron_axe` | 1 | 220 | 2 | Eficiencia II, Irrompibilidad II |
| Superficie | `pico_hierro` | `iron_pickaxe` | 1 | 220 | 2 | Eficiencia II, Irrompibilidad II |
| Superficie | `pala_hierro` | `iron_shovel` | 1 | 120 | 2 | Eficiencia II, Irrompibilidad I |
| Superficie | `casco_hierro` | `iron_helmet` | 1 | 220 | 1 | Protección II, Irrompibilidad I |
| Superficie | `peto_hierro` | `iron_chestplate` | 1 | 320 | 1 | Protección II, Irrompibilidad I |
| Superficie | `grebas_hierro` | `iron_leggings` | 1 | 280 | 1 | Protección II, Irrompibilidad I |
| Superficie | `botas_hierro` | `iron_boots` | 1 | 240 | 1 | Protección II, Caída de pluma II |
| Superficie | `escudo` | `shield` | 1 | 180 | 2 | Irrompibilidad II |
| Superficie | `arco` | `bow` | 1 | 260 | 1 | Poder II, Irrompibilidad I |
| Superficie | `cana` | `fishing_rod` | 1 | 250 | 1 | Suerte marina II, Atracción II, Irrompibilidad II |
| Superficie | `espada_diamante_basica` | `diamond_sword` | 1 | 900 | 1 | Afilado II, Irrompibilidad II |
| Superficie | `pico_diamante_basico` | `diamond_pickaxe` | 1 | 900 | 1 | Eficiencia III, Irrompibilidad II |
| Infierno | `espada_diamante` | `diamond_sword` | 1 | 1.650 | 1 | Afilado IV, Botín II, Irrompibilidad III |
| Infierno | `hacha_diamante` | `diamond_axe` | 1 | 1.400 | 1 | Afilado III, Eficiencia IV, Irrompibilidad III |
| Infierno | `pico_diamante` | `diamond_pickaxe` | 1 | 1.650 | 1 | Eficiencia IV, Fortuna II, Irrompibilidad III |
| Infierno | `pico_seda` | `diamond_pickaxe` | 1 | 1.550 | 1 | Eficiencia IV, Toque de seda, Irrompibilidad III |
| Infierno | `pala_diamante` | `diamond_shovel` | 1 | 900 | 1 | Eficiencia IV, Irrompibilidad III |
| Infierno | `casco_diamante` | `diamond_helmet` | 1 | 1.400 | 1 | Protección III, Respiración II, Irrompibilidad II |
| Infierno | `peto_diamante` | `diamond_chestplate` | 1 | 1.900 | 1 | Protección III, Irrompibilidad III |
| Infierno | `peto_diamante_fuego` | `diamond_chestplate` | 1 | 1.700 | 1 | Protección contra el fuego IV, Irrompibilidad III |
| Infierno | `grebas_diamante` | `diamond_leggings` | 1 | 1.700 | 1 | Protección III, Irrompibilidad III |
| Infierno | `botas_diamante` | `diamond_boots` | 1 | 1.500 | 1 | Protección III, Caída de pluma III, Irrompibilidad II |
| Infierno | `arco_poder` | `bow` | 1 | 1.300 | 1 | Poder IV, Retroceso I, Fuego, Irrompibilidad III |
| Infierno | `ballesta` | `crossbow` | 1 | 1.100 | 1 | Carga rápida II, Perforación III, Irrompibilidad III |
| Infierno | `tridente` | `trident` | 1 | 2.600 | 1 | Lealtad III, Empalamiento III, Irrompibilidad III |
| Fin | `espada_netherita` | `netherite_sword` | 1 | 6.000 | 1 | Afilado V, Botín III, Aspecto ígneo II, Filo arrasador III, Irrompibilidad III, Reparación |
| Fin | `hacha_netherita` | `netherite_axe` | 1 | 5.000 | 1 | Afilado V, Eficiencia V, Irrompibilidad III, Reparación |
| Fin | `pico_netherita` | `netherite_pickaxe` | 1 | 5.800 | 1 | Eficiencia V, Fortuna III, Irrompibilidad III, Reparación |
| Fin | `pico_netherita_seda` | `netherite_pickaxe` | 1 | 5.500 | 1 | Eficiencia V, Toque de seda, Irrompibilidad III, Reparación |
| Fin | `pala_netherita` | `netherite_shovel` | 1 | 2.700 | 1 | Eficiencia V, Irrompibilidad III, Reparación |
| Fin | `azada_netherita` | `netherite_hoe` | 1 | 2.000 | 1 | Eficiencia V, Fortuna III, Irrompibilidad III, Reparación |
| Fin | `casco_netherita` | `netherite_helmet` | 1 | 5.600 | 1 | Protección IV, Respiración III, Afinidad acuática, Irrompibilidad III, Reparación |
| Fin | `peto_netherita` | `netherite_chestplate` | 1 | 6.500 | 1 | Protección IV, Irrompibilidad III, Reparación |
| Fin | `grebas_netherita` | `netherite_leggings` | 1 | 6.000 | 1 | Protección IV, Sigilo rápido III, Irrompibilidad III, Reparación |
| Fin | `botas_netherita` | `netherite_boots` | 1 | 5.600 | 1 | Protección IV, Caída de pluma IV, Agilidad acuática III, Irrompibilidad III, Reparación |
| Fin | `arco_infinito` | `bow` | 1 | 2.900 | 1 | Poder V, Retroceso II, Fuego, Infinidad, Irrompibilidad III |
| Fin | `ballesta_maestra` | `crossbow` | 1 | 2.600 | 1 | Carga rápida III, Multidisparo, Irrompibilidad III, Reparación |
| Fin | `tridente_maestro` | `trident` | 1 | 4.700 | 1 | Lealtad III, Empalamiento V, Irrompibilidad III, Reparación |
| Fin | `elitros` | `elytra` | 1 | 16.000 | 1 | Irrompibilidad III, Reparación |
| Fin | `cana_maestra` | `fishing_rod` | 1 | 1.300 | 1 | Suerte marina III, Atracción III, Irrompibilidad III, Reparación |
| Fin | `escudo_maestro` | `shield` | 1 | 1.000 | 1 | Irrompibilidad III, Reparación |

### Libros encantados

| Nivel | Artículo | Objeto | Cantidad | Precio | Límite | Encantamientos |
|---|---|---|---|---|---|---|
| Superficie | `libro_proteccion_2` | `enchanted_book` | 1 | 200 | 3 | Protección II |
| Superficie | `libro_afilado_2` | `enchanted_book` | 1 | 200 | 3 | Afilado II |
| Superficie | `libro_eficiencia_3` | `enchanted_book` | 1 | 240 | 3 | Eficiencia III |
| Superficie | `libro_irrompibilidad_2` | `enchanted_book` | 1 | 220 | 3 | Irrompibilidad II |
| Superficie | `libro_caida_pluma_2` | `enchanted_book` | 1 | 160 | 3 | Caída de pluma II |
| Superficie | `libro_poder_2` | `enchanted_book` | 1 | 160 | 3 | Poder II |
| Superficie | `libro_respiracion_2` | `enchanted_book` | 1 | 160 | 2 | Respiración II |
| Superficie | `libro_afinidad_acuatica` | `enchanted_book` | 1 | 120 | 2 | Afinidad acuática |
| Superficie | `libro_atraccion_2` | `enchanted_book` | 1 | 120 | 2 | Atracción II |
| Infierno | `libro_proteccion` | `enchanted_book` | 1 | 550 | 3 | Protección IV |
| Infierno | `libro_proteccion_fuego` | `enchanted_book` | 1 | 420 | 3 | Protección contra el fuego IV |
| Infierno | `libro_afilado` | `enchanted_book` | 1 | 500 | 3 | Afilado IV |
| Infierno | `libro_eficiencia` | `enchanted_book` | 1 | 500 | 3 | Eficiencia IV |
| Infierno | `libro_irrompibilidad` | `enchanted_book` | 1 | 450 | 3 | Irrompibilidad III |
| Infierno | `libro_fortuna_2` | `enchanted_book` | 1 | 500 | 2 | Fortuna II |
| Infierno | `libro_botin_2` | `enchanted_book` | 1 | 500 | 2 | Botín II |
| Infierno | `libro_toque_seda` | `enchanted_book` | 1 | 600 | 2 | Toque de seda |
| Infierno | `libro_caida_pluma` | `enchanted_book` | 1 | 450 | 2 | Caída de pluma IV |
| Infierno | `libro_agilidad_acuatica` | `enchanted_book` | 1 | 480 | 2 | Agilidad acuática III |
| Infierno | `libro_poder` | `enchanted_book` | 1 | 500 | 2 | Poder IV |
| Infierno | `libro_respiracion` | `enchanted_book` | 1 | 350 | 2 | Respiración III |
| Infierno | `libro_lealtad` | `enchanted_book` | 1 | 420 | 2 | Lealtad III |
| Infierno | `libro_espinas_2` | `enchanted_book` | 1 | 420 | 2 | Espinas II |
| Infierno | `libro_aspecto_igneo` | `enchanted_book` | 1 | 480 | 2 | Aspecto ígneo II |
| Infierno | `libro_carga_rapida` | `enchanted_book` | 1 | 420 | 2 | Carga rápida III |
| Fin | `libro_reparacion` | `enchanted_book` | 1 | 1.200 | 2 | Reparación |
| Fin | `libro_fortuna` | `enchanted_book` | 1 | 900 | 2 | Fortuna III |
| Fin | `libro_botin` | `enchanted_book` | 1 | 900 | 2 | Botín III |
| Fin | `libro_afilado_5` | `enchanted_book` | 1 | 900 | 2 | Afilado V |
| Fin | `libro_eficiencia_5` | `enchanted_book` | 1 | 900 | 2 | Eficiencia V |
| Fin | `libro_poder_5` | `enchanted_book` | 1 | 850 | 2 | Poder V |
| Fin | `libro_infinidad` | `enchanted_book` | 1 | 900 | 1 | Infinidad |
| Fin | `libro_sigilo_rapido` | `enchanted_book` | 1 | 1.300 | 1 | Sigilo rápido III |
| Fin | `libro_velocidad_almas` | `enchanted_book` | 1 | 900 | 1 | Velocidad de almas III |
| Fin | `libro_paso_helado` | `enchanted_book` | 1 | 700 | 1 | Paso helado II |
| Fin | `libro_empalamiento` | `enchanted_book` | 1 | 800 | 1 | Empalamiento V |
| Fin | `libro_espinas` | `enchanted_book` | 1 | 700 | 1 | Espinas III |

### Recursos a granel

| Nivel | Artículo | Objeto | Cantidad | Precio | Límite | Encantamientos |
|---|---|---|---|---|---|---|
| Superficie | `granel_hierro` | `iron_ingot` | 32 | 300 | 3 |  |
| Superficie | `granel_carbon` | `coal` | 64 | 150 | 3 |  |
| Superficie | `granel_cobre` | `copper_ingot` | 64 | 200 | 3 |  |
| Superficie | `granel_redstone` | `redstone` | 64 | 250 | 3 |  |
| Superficie | `granel_lapislazuli` | `lapis_lazuli` | 32 | 250 | 3 |  |
| Superficie | `granel_troncos` | `oak_log` | 64 | 120 | — |  |
| Superficie | `granel_cristal` | `glass` | 64 | 120 | — |  |
| Superficie | `granel_ladrillos_piedra` | `stone_bricks` | 64 | 100 | — |  |
| Superficie | `granel_antorchas` | `torch` | 64 | 100 | — |  |
| Superficie | `granel_lana` | `white_wool` | 32 | 200 | 3 |  |
| Superficie | `granel_cuero` | `leather` | 16 | 200 | 3 |  |
| Infierno | `granel_oro` | `gold_ingot` | 64 | 600 | 3 |  |
| Infierno | `granel_diamantes_16` | `diamond` | 16 | 1.600 | 2 |  |
| Infierno | `granel_obsidiana` | `obsidian` | 32 | 400 | 3 |  |
| Infierno | `granel_cuarzo` | `quartz` | 64 | 400 | 3 |  |
| Infierno | `granel_piedra_luminosa` | `glowstone_dust` | 64 | 350 | 3 |  |
| Infierno | `granel_perlas` | `ender_pearl` | 16 | 500 | 3 |  |
| Infierno | `granel_polvora` | `gunpowder` | 32 | 400 | 3 |  |
| Infierno | `granel_bolas_slime` | `slime_ball` | 32 | 300 | 3 |  |
| Infierno | `granel_esmeraldas` | `emerald` | 32 | 1.400 | 2 |  |
| Infierno | `granel_experiencia_32` | `experience_bottle` | 32 | 800 | 2 |  |
| Fin | `granel_diamantes` | `diamond` | 64 | 7.500 | 1 |  |
| Fin | `granel_netherita` | `netherite_ingot` | 4 | 9.500 | 1 |  |
| Fin | `granel_experiencia` | `experience_bottle` | 64 | 2.600 | 1 |  |
| Fin | `granel_cohetes` | `firework_rocket` | 64 | 900 | 3 |  |

### Especiales

| Nivel | Artículo | Objeto | Cantidad | Precio | Límite | Encantamientos |
|---|---|---|---|---|---|---|
| Superficie | `especial_manzanas_doradas_4` | `golden_apple` | 4 | 500 | 2 |  |
| Superficie | `especial_etiquetas` | `name_tag` | 2 | 300 | 2 |  |
| Superficie | `especial_montura` | `saddle` | 1 | 200 | 2 |  |
| Superficie | `especial_huevos` | `egg` | 16 | 200 | 3 |  |
| Superficie | `especial_leche` | `milk_bucket` | 3 | 300 | 3 |  |
| Superficie | `especial_miel` | `honey_bottle` | 8 | 400 | 3 |  |
| Superficie | `especial_tarta` | `cake` | 1 | 250 | 3 |  |
| Infierno | `pocion_resistencia_fuego` | `potion` | 3 | 600 | 3 | poción long_fire_resistance |
| Infierno | `pocion_curacion` | `potion` | 3 | 600 | 3 | poción strong_healing |
| Infierno | `pocion_regeneracion` | `potion` | 3 | 600 | 3 | poción long_regeneration |
| Infierno | `pocion_fuerza` | `potion` | 3 | 700 | 3 | poción long_strength |
| Infierno | `pocion_vision_nocturna` | `potion` | 3 | 400 | 3 | poción long_night_vision |
| Infierno | `especial_manzanas_doradas` | `golden_apple` | 16 | 2.000 | 2 |  |
| Infierno | `especial_varas_blaze` | `blaze_rod` | 16 | 1.000 | 3 |  |
| Infierno | `especial_lagrimas_ghast` | `ghast_tear` | 4 | 800 | 2 |  |
| Infierno | `especial_esponjas` | `sponge` | 8 | 900 | 2 |  |
| Infierno | `especial_corazon_mar` | `heart_of_the_sea` | 1 | 1.800 | 1 |  |
| Infierno | `especial_caparazon_tortuga` | `turtle_helmet` | 1 | 1.800 | 1 |  |
| Infierno | `especial_disco_pigstep` | `music_disc_pigstep` | 1 | 900 | 1 |  |
| Fin | `pocion_caida_lenta` | `potion` | 3 | 800 | 3 | poción long_slow_falling |
| Fin | `especial_totem` | `totem_of_undying` | 1 | 3.000 | 2 |  |
| Fin | `especial_manzana_encantada` | `enchanted_golden_apple` | 1 | 3.500 | 1 |  |
| Fin | `especial_caja_shulker` | `shulker_box` | 1 | 2.500 | 2 |  |
| Fin | `especial_caparazon_shulker` | `shulker_shell` | 2 | 2.000 | 2 |  |
| Fin | `especial_plantilla_netherita` | `netherite_upgrade_smithing_template` | 1 | 2.500 | 2 |  |
| Fin | `especial_aliento_dragon` | `dragon_breath` | 8 | 1.200 | 2 |  |
| Fin | `especial_fragmentos_eco` | `echo_shard` | 8 | 3.000 | 1 |  |
| Fin | `especial_conducto` | `conduit` | 1 | 4.000 | 1 |  |
| Fin | `especial_estrella_nether` | `nether_star` | 1 | 9.000 | 1 |  |
| Fin | `especial_faro` | `beacon` | 1 | 11.000 | 1 |  |
| Fin | `especial_cabeza_dragon` | `dragon_head` | 1 | 4.000 | 1 |  |

## Código

- `core/elite`: `EliteOffer`, `EliteCatalog` (lee y valida el JSON) y `EliteShopService` (app, niveles, límite semanal, cobro, reembolso, estadísticas). Java puro con tests (`EliteShopTest`: niveles según la categoría, catálogo equilibrado por niveles).
- `server/elite/EliteGiver`: carga el catálogo con los registros del servidor y crea los objetos encantados con `EnchantmentHelper.updateEnchantments` (y las pociones con `PotionContents`).
- `core/elite/ExchangeService`: el cambio de monedas (precios, tope diario por dúo, devoluciones) con un monedero abstracto (`Purse`). Tests en `ExchangeServiceTest`.
- `server/elite/ServerPurse`: el monedero real, con el inventario del jugador y `CobbleDollarsBridge`.
- `ShopService.missingRequirements` calcula qué apps faltan para la Élite. Tests en `EliteShopTest`.
- `PhoneAction.ELITE_BUY`, `PhoneAction.ELITE_EXCHANGE` y `PhoneSnapshot.EliteView`/`ExchangeView` (protocolo de red 18: nivel abierto y nivel, bloqueo y poción de cada artículo). La página del teléfono es `ElitePages`.
