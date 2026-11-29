# Papelera

Un hueco de papelera en el inventario y dos teclas para tirar cosas sin abrir otro mod. La basura típica (piedra, Netherrack, tierra, grava, carne podrida…) se paga un poco, cada vez menos cuanto más tiras de lo mismo, y con un tope por dúo que se reinicia en cada noche de desafío. Lo último que tiras se puede recuperar.

**Tirar es eliminar y vender a la vez**, como en un trash slot: no hay menú de venta ni confirmación. Lo cobrado aparece al momento encima del inventario, del cofre o de la mochila («A la papelera: 640 × Netherrack (+5 Carins).»): en verde lo cobrado, en dorado los avisos de tope y en rojo lo que no se ha podido tirar. No llena la lista de avisos del CariPhone.

El servidor decide todo: qué hay en cada hueco, qué se puede tirar, cuánto se paga y qué se devuelve. El cliente solo dice «tira el hueco 12 de este menú» o «recupera lo último».

![Inventario con la papelera](img/papelera_inventario.png)

![Venta al tirar](img/papelera_venta.png)

## Cómo se usa
| Acción | Cómo |
|---|---|
| Tirar el montón que señalas | **Supr** con el ratón encima del hueco, en cualquier inventario o cofre |
| Tirar todos los de ese tipo | **Mayús + Supr**: todos los montones iguales (mismo objeto y mismos componentes) del mismo inventario |
| Tirar lo que llevas cogido | Clic en el hueco de la papelera, abajo a la izquierda del inventario |
| Recuperar lo último | Clic en el hueco de la papelera sin nada cogido, o la tecla «Papelera: recuperar lo último» (sin asignar de serie) |

- Las teclas se cambian en Opciones → Controles → Caricraft.
- Mientras escribes en un cuadro de texto (buscador de REI, un cartel…), Supr no tira nada.
- En el modo creativo no hay papelera: ya está la del juego.
- El hueco muestra lo último que tiraste con un velo rojo. Con el ratón encima explica las teclas, lo que se paga y cuánto os queda este periodo.

### Mochilas y otros inventarios
Las teclas funcionan en **cualquier pantalla de inventario**: cofres, barriles, cajas de shulker, el CariBox y las mochilas de **Sophisticated Backpacks**. Una mochila puede tener montones de miles (con mejoras de apilado): Supr tira el montón entero, por grande que sea, y Mayús + Supr todos los iguales de la mochila. Al recuperarlo, lo que no quepa en el inventario cae a tus pies en montones normales.

El hueco visible solo se dibuja en el inventario del jugador, para no tapar la interfaz de otros mods.

![Mochila de Sophisticated Backpacks](img/papelera_mochila.png)

### Qué no se puede tirar
- La lista `protectedItems`: el **CariPhone** y el **Trofeo del desafío**.
- Los huecos de resultado (mesa de trabajo, horno), los huecos «fantasma» de los filtros (mejoras de Sophisticated, por ejemplo) y los que el menú no deja coger.

## Recuperar lo último
Se guarda **lo último que tiró cada jugador** (un lote: un montón o todos los de un tipo) hasta que tire otra cosa o se desconecte. Al recuperarlo:
- Se devuelve **lo que os pagaron** por ello, también las fracciones que dejó pendientes, y vuelve a contar como no vendido: puedes tirarlo otra vez al mismo precio. Tirar y recuperar una y otra vez no da nada.
- Si esa fracción ya se cobró con otra tirada (del compañero, por ejemplo), recuperar cuesta una unidad entera más.
- Si ya os habéis gastado ese dinero, no se puede recuperar («Para recuperarlo hay que devolver 8 Carins y no los tenéis…»), para que no se pueda sacar gratis.
- Vuelve al inventario; lo que no cabe cae a tus pies.

No se guarda al reiniciar el servidor ni se puede recuperar lo de otro jugador.

## Lo que se paga
Solo los objetos de `pricePerStack` se pagan; el resto se tira sin pagar nada. Precio de **64 unidades** a precio completo:

| Precio por 64 | Objetos |
|---|---|
| 0,5 | Piedra, roca, pizarra profunda, Netherrack, tierra (también la estéril), andesita, diorita, granito, toba, piedra negra, basalto, semillas, palos, algas, arbustos secos, hierba marina |
| 0,75 | Grava, arena (también la roja), calcita, arena y tierra de almas, espeleotemas, barro, bolas de arcilla y de nieve, cactus, caña de azúcar, bambú |
| 1 | Piedra del End, roca musgosa, pedernal, plumas, flechas, patata venenosa, carne podrida, huesos, cuerda, ojos de araña, saco de tinta, nenúfar, enredaderas, musgo, telarañas |

Se cuentan las fracciones: 64 piedras valen medio Carin, y dos tiradas de 64 suman uno. Nada se pierde por tirar de poco en poco.

### Cuanto más, menos
Cada objeto lleva su propia cuenta por dúo y periodo:

| Unidades tiradas de ese objeto | Se paga |
|---|---|
| Hasta 1.024 (`fullPriceUnits`) | 100 % |
| Hasta 4.096 (`halfPriceUnits`) | 50 % |
| Hasta 8.192 (`lowPriceUnits`) | 20 % |
| Más | Nada, con aviso: «Ya no os pagan por esto hasta la próxima noche de desafío» |

Ejemplo con Netherrack (0,5 por 64): los primeros 1.024 dan 8 Carins; los siguientes 3.072, 12; los siguientes 4.096, 6,4. En total, como mucho unos **26 Carins por periodo** de un mismo objeto. Se puede seguir tirando: simplemente ya no paga.

### Tope del dúo
Además, el dúo no puede sacar más de **150 Carins** (`maxCarinsPerPeriod`) de la papelera por periodo entre todos los objetos. Al llegar, avisa: «Habéis llegado al tope de la papelera hasta la próxima noche de desafío».

### Periodo
- Se reinicia **al empezar cada noche de desafío**: la cuenta de cada objeto y el tope vuelven a cero.
- Si el Desafío Dúo está desactivado, cada `resetDays` (2) días.

## Moneda
| Moneda | Qué paga |
|---|---|
| `carins` (por defecto) | Carins al monedero del dúo, con su asiento en la Cartera («papelera») |
| `cobbledollars` | CobbleDollars al jugador que tira, a razón de `cobbleDollarsPerCarin` (100) por cada Carin de precio. 1.024 piedras = ₽800, y el tope es ₽15.000. Necesita CobbleDollars |
| `none` | No paga nada: solo es una papelera |

Se cambia en partida con `/caricraft papelera moneda carins|cobbledollars|ninguna` (nivel de permiso 2). Se guarda en `config/caricraft.json` y se avisa a los dos móviles al momento. `/caricraft papelera` dice la moneda y lo que queda este periodo.

## Configuración (`config/caricraft.json`, bloque `trash`)
| Clave | Por defecto | Qué hace |
|---|---|---|
| `enabled` | `true` | Activa la papelera (hueco y teclas) |
| `currency` | `carins` | `carins`, `cobbledollars` o `none` |
| `cobbleDollarsPerCarin` | 100 | ₽ por cada Carin de precio con la moneda `cobbledollars` |
| `pricePerStack` | tabla de arriba | Precio en Carins de 64 unidades, por id de objeto (de 0 a 10.000) |
| `fullPriceUnits` | 1.024 | Unidades de cada objeto a precio completo por periodo |
| `halfPriceUnits` | 4.096 | Hasta aquí, a mitad de precio |
| `lowPriceUnits` | 8.192 | Hasta aquí, al 20 %; después, nada |
| `maxCarinsPerPeriod` | 150 | Tope del dúo por periodo (0 = sin tope) |
| `resetDays` | 2 | Días del periodo si el Desafío Dúo está desactivado |
| `protectedItems` | CariPhone, Trofeo del desafío | Objetos que no se pueden tirar |

## Detalles técnicos
- Acciones de red `TRASH_SLOT` («menú:hueco» y `all`/`one`), `TRASH_CURSOR` y `TRASH_UNDO`. Protocolo de red 17.
- El servidor comprueba que el menú abierto es el de la solicitud y que el hueco se puede coger (`mayPickup`, `allowModification`, no es de resultado ni fantasma). Vacía el hueco con `safeTake`, como si lo cogiera el jugador, para que los inventarios de otros mods (montones de más de 64) se enteren.
- La cuenta por objeto, el tope y las fracciones pendientes se guardan con el dúo (`TrashLedger`, en el estado del mundo). Lo último tirado de cada jugador vive solo en memoria.
- Núcleo en `core/trash/TrashService` (Java puro, con tests en `TrashServiceTest`); servidor en `server/trash/TrashManager`; cliente en `client/ClientTrash`.
