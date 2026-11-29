# Tienda Élite

App de pago del CariPhone para **gastar los Carins que sobran** en objetos de Minecraft potentes: equipo encantado al máximo, libros encantados, recursos a montones y objetos que en Cobbleverse no se pueden conseguir de otra forma.

![Tienda Élite en el CariPhone](img/tienda_elite.png)

## Cómo funciona

- Se desbloquea comprando la app **Tienda Élite** en la tienda del CariPhone por **3.000 Carins** (una vez para todo el dúo). Sale en el inicio, en «Día a día».
- Es **la última app**: la tienda solo la vende cuando el dúo ya tiene **todas las demás apps de pago** (hoy Crónicas, Exploración, Estadísticas, CariLens, TP Dúo, CariCamp, CariBox y Hucha). Mientras falte alguna, la ficha de la app y la tienda dicen cuáles faltan.
- La lista no está escrita a mano: se calcula con el catálogo de apps. Si en el futuro se añade una app nueva, los dúos que aún no tengan la Élite también la necesitarán, pero **a quien ya la compró no se le vuelve a bloquear** (la propiedad se comprueba antes que los requisitos). Las apps desactivadas en la configuración, las gratuitas, las «próximamente» y las mejoras no cuentan.
- Tiene un **catálogo fijo** de 82 artículos en cuatro pestañas: Equipo, Libros, Granel y Raros (especiales). A diferencia del Mercado, no rota cada día.
- Algunos artículos tienen un **límite de compras por semana** para cada dúo. Se renueva el lunes a las 00:00 de la zona horaria del servidor (`timeZone`). Los materiales básicos no tienen límite.
- El **servidor** decide todo: comprueba la app, el límite y el saldo, cobra, crea el objeto con sus encantamientos y lo entrega. Si no cabe en el inventario, lo deja en el suelo. Si algo falla al entregarlo, devuelve los Carins.
- Los encantamientos son los de Minecraft 1.21.1, siempre compatibles entre sí y a su nivel máximo normal (Afilado V, Protección IV, Reparación…).
- Cada compra suma a las estadísticas del dúo `elite_purchases` y `elite_spent`, que usa el capítulo «Tienda Élite» del libro de misiones.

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
| `prices.elite` | `3000` | Precio de la app (igual que el resto de apps). |
| `elite.exchange.enabled` | `true` | Activa el cambio de monedas. |
| `elite.exchange.emeraldBuy` / `emeraldSell` | `15` / `8` | Carins por esmeralda al comprar y al vender. |
| `elite.exchange.cobbleDollarsPack` | `1000` | CobbleDollars de cada paquete. |
| `elite.exchange.cobbleDollarsBuy` / `cobbleDollarsSell` | `12` / `8` | Carins por paquete al comprar y al vender. |
| `elite.exchange.dailyCarinsCap` | `600` | Carins que un dúo puede sacar vendiendo cada día (0 = sin tope). |

El catálogo se puede sustituir con `config/caricraft_elite.json`, con el mismo formato que `caricraft/default_elite.json` del JAR:

```json
{"offers": [
  {"id": "espada_netherita", "category": "equipo", "item": "minecraft:netherite_sword", "count": 1, "price": 4500,
    "weeklyStock": 1, "enchantments": {"minecraft:sharpness": 5, "minecraft:mending": 1}}
]}
```

- `category` es `equipo`, `libros`, `recursos` o `especiales`.
- `weeklyStock: 0` significa sin límite.
- En un libro (`minecraft:enchanted_book`), los encantamientos van guardados en el libro.
- Los artículos con un objeto o encantamiento que no exista se descartan al arrancar, y el registro del servidor dice cuáles.

## Catálogo por defecto

### Equipo

| Artículo | Unidades | Precio | Límite semanal | Encantamientos |
|---|---|---|---|---|
| `netherite_sword` | 1 | 4.500 | 1 | sharpness 5, looting 3, fire_aspect 2, sweeping_edge 3, unbreaking 3, mending 1 |
| `netherite_axe` | 1 | 4.000 | 1 | sharpness 5, efficiency 5, unbreaking 3, mending 1 |
| `netherite_pickaxe` | 1 | 4.500 | 1 | efficiency 5, fortune 3, unbreaking 3, mending 1 |
| `diamond_pickaxe` | 1 | 2.000 | 1 | efficiency 5, silk_touch 1, unbreaking 3, mending 1 |
| `diamond_shovel` | 1 | 1.200 | 2 | efficiency 5, unbreaking 3, mending 1 |
| `netherite_hoe` | 1 | 1.500 | 1 | efficiency 5, fortune 3, unbreaking 3, mending 1 |
| `diamond_sword` | 1 | 1.800 | 2 | sharpness 5, looting 3, unbreaking 3, mending 1 |
| `bow` | 1 | 1.800 | 1 | power 5, punch 2, flame 1, infinity 1, unbreaking 3 |
| `crossbow` | 1 | 1.500 | 1 | quick_charge 3, multishot 1, unbreaking 3, mending 1 |
| `trident` | 1 | 3.500 | 1 | loyalty 3, impaling 5, unbreaking 3, mending 1 |
| `diamond_helmet` | 1 | 1.800 | 1 | protection 4, respiration 3, aqua_affinity 1, unbreaking 3, mending 1 |
| `diamond_chestplate` | 1 | 2.200 | 1 | protection 4, unbreaking 3, mending 1 |
| `diamond_leggings` | 1 | 2.000 | 1 | protection 4, swift_sneak 3, unbreaking 3, mending 1 |
| `diamond_boots` | 1 | 1.800 | 1 | protection 4, feather_falling 4, depth_strider 3, unbreaking 3, mending 1 |
| `netherite_helmet` | 1 | 4.500 | 1 | protection 4, respiration 3, aqua_affinity 1, unbreaking 3, mending 1 |
| `netherite_chestplate` | 1 | 5.000 | 1 | protection 4, unbreaking 3, mending 1 |
| `netherite_leggings` | 1 | 4.800 | 1 | protection 4, swift_sneak 3, unbreaking 3, mending 1 |
| `netherite_boots` | 1 | 4.500 | 1 | protection 4, feather_falling 4, depth_strider 3, unbreaking 3, mending 1 |
| `elytra` | 1 | 6.000 | 1 | unbreaking 3, mending 1 |
| `fishing_rod` | 1 | 800 | 1 | luck_of_the_sea 3, lure 3, unbreaking 3, mending 1 |
| `shield` | 1 | 700 | 1 | unbreaking 3, mending 1 |

### Libros encantados

| Artículo | Unidades | Precio | Límite semanal | Encantamientos |
|---|---|---|---|---|
| `enchanted_book` | 1 | 1.500 | 2 | mending 1 |
| `enchanted_book` | 1 | 600 | 3 | unbreaking 3 |
| `enchanted_book` | 1 | 600 | 3 | protection 4 |
| `enchanted_book` | 1 | 600 | 3 | efficiency 5 |
| `enchanted_book` | 1 | 1.000 | 2 | fortune 3 |
| `enchanted_book` | 1 | 1.000 | 2 | looting 3 |
| `enchanted_book` | 1 | 700 | 3 | sharpness 5 |
| `enchanted_book` | 1 | 800 | 2 | silk_touch 1 |
| `enchanted_book` | 1 | 500 | 2 | feather_falling 4 |
| `enchanted_book` | 1 | 600 | 2 | power 5 |
| `enchanted_book` | 1 | 700 | 2 | infinity 1 |
| `enchanted_book` | 1 | 500 | 2 | depth_strider 3 |
| `enchanted_book` | 1 | 500 | 2 | frost_walker 2 |
| `enchanted_book` | 1 | 1.200 | 1 | swift_sneak 3 |
| `enchanted_book` | 1 | 900 | 1 | soul_speed 3 |
| `enchanted_book` | 1 | 600 | 2 | thorns 3 |
| `enchanted_book` | 1 | 400 | 2 | respiration 3 |
| `enchanted_book` | 1 | 500 | 2 | loyalty 3 |

### Recursos a granel

| Artículo | Unidades | Precio | Límite semanal | Encantamientos |
|---|---|---|---|---|
| `iron_ingot` | 64 | 500 | 3 |  |
| `gold_ingot` | 64 | 600 | 3 |  |
| `copper_ingot` | 64 | 250 | 3 |  |
| `redstone` | 64 | 300 | 3 |  |
| `lapis_lazuli` | 64 | 350 | 3 |  |
| `diamond` | 64 | 4.500 | 2 |  |
| `emerald` | 32 | 1.200 | 2 |  |
| `netherite_ingot` | 4 | 5.000 | 1 |  |
| `obsidian` | 64 | 400 | 3 |  |
| `quartz` | 64 | 400 | 3 |  |
| `glowstone_dust` | 64 | 350 | 3 |  |
| `ender_pearl` | 16 | 400 | 3 |  |
| `experience_bottle` | 64 | 1.200 | 2 |  |
| `oak_log` | 64 | 150 | sin límite |  |
| `glass` | 64 | 150 | sin límite |  |
| `stone_bricks` | 64 | 120 | sin límite |  |
| `leather` | 32 | 300 | 3 |  |
| `white_wool` | 64 | 300 | 3 |  |
| `gunpowder` | 32 | 400 | 3 |  |
| `slime_ball` | 32 | 300 | 3 |  |
| `firework_rocket` | 64 | 400 | 3 |  |

### Especiales

| Artículo | Unidades | Precio | Límite semanal | Encantamientos |
|---|---|---|---|---|
| `totem_of_undying` | 1 | 1.500 | 2 |  |
| `shulker_box` | 1 | 1.500 | 2 |  |
| `shulker_shell` | 2 | 1.200 | 2 |  |
| `nether_star` | 1 | 6.000 | 1 |  |
| `beacon` | 1 | 7.000 | 1 |  |
| `enchanted_golden_apple` | 1 | 1.500 | 2 |  |
| `golden_apple` | 16 | 1.200 | 2 |  |
| `blaze_rod` | 16 | 800 | 3 |  |
| `ghast_tear` | 4 | 600 | 2 |  |
| `heart_of_the_sea` | 1 | 1.500 | 1 |  |
| `conduit` | 1 | 2.500 | 1 |  |
| `dragon_breath` | 8 | 800 | 2 |  |
| `netherite_upgrade_smithing_template` | 1 | 1.500 | 2 |  |
| `sponge` | 8 | 800 | 2 |  |
| `turtle_helmet` | 1 | 1.500 | 1 |  |
| `honey_bottle` | 8 | 400 | 3 |  |
| `egg` | 16 | 200 | 3 |  |
| `milk_bucket` | 3 | 300 | 3 |  |
| `cake` | 1 | 250 | 3 |  |
| `music_disc_pigstep` | 1 | 800 | 1 |  |
| `echo_shard` | 8 | 2.000 | 1 |  |
| `dragon_head` | 1 | 3.000 | 1 |  |

## Código

- `core/elite`: `EliteOffer`, `EliteCatalog` (lee y valida el JSON) y `EliteShopService` (app, límite semanal, cobro, reembolso, estadísticas). Java puro con tests (`EliteShopTest`).
- `server/elite/EliteGiver`: carga el catálogo con los registros del servidor y crea los objetos encantados con `EnchantmentHelper.updateEnchantments`.
- `core/elite/ExchangeService`: el cambio de monedas (precios, tope diario por dúo, devoluciones) con un monedero abstracto (`Purse`). Tests en `ExchangeServiceTest`.
- `server/elite/ServerPurse`: el monedero real, con el inventario del jugador y `CobbleDollarsBridge`.
- `ShopService.missingRequirements` calcula qué apps faltan para la Élite. Tests en `EliteShopTest`.
- `PhoneAction.ELITE_BUY`, `PhoneAction.ELITE_EXCHANGE` y `PhoneSnapshot.EliteView`/`ExchangeView` (protocolo de red 14). La página del teléfono es `ElitePages`.
