# Testing

## Automáticas (`./gradlew test`)
- Economía: saldo, débito insuficiente, idempotencia, ledger acotado.
- Tienda: compra, requisitos, app ya comprada, cosmético personal, artículos "próximamente".
- Misiones: ciclo de estados, contribución de ambos, reclamación idempotente, caducidad diaria/semanal, entregas.
- Grupos: invitación, caducidad, aceptación, fusión, desvinculación con confirmación, reparto y enfriamiento.
- Persistencia: ida y vuelta NBT del estado completo y migración de esquema.
- Red: validación de acciones (longitudes, acciones desconocidas).

## Integración
Carga Fabric en servidor dedicado (con y sin Cobblemon), persistencia tras reinicio, dos clientes, desconexión durante transacción, paquetes repetidos.

## Manual
GUI scale, jugador sin dúo, cambios de configuración, ausencia de Cobblemon y logs.

## QA visual automatizada (solo desarrollo)
El source set `devtools` contiene `QaAutomation`, un mod de desarrollo que **no se incluye en el JAR**. Juega un guion completo contra un servidor dedicado y guarda capturas del CariPhone en `run-qa-a/screenshots` y `run-qa-b/screenshots`.

1. Preparar `run/` con `eula=true`, `online-mode=false` y `ops.json` para `Dev1` y `Dev2` (UUID offline).
2. `./gradlew runServer`
3. En otra terminal: `./gradlew runQaClientA`. En una tercera: `./gradlew runQaClientB`.

En una máquina sin pantalla se ejecutan con `xvfb-run` y `LIBGL_ALWAYS_SOFTWARE=1`.

Guion A: inicio en solitario, app bloqueada, aceptar misiones, viajar con `/tp` en saltos de 55 bloques (cuenta distancia y biomas), comprar apps, escribir una nota, invitar a Dev2, misiones de dúo, entregar ítems, reclamar, recorrer todas las apps, comprar y aplicar temas, y pedir la desvinculación.
Guion B: recibir y aceptar la invitación y viajar.

### Guiones adicionales
- `./gradlew runQaChallenge`: Desafío Dúo. Comprueba que los mobs no aparecen fuera del desafío, que salen equipados durante él, las recompensas y que desaparecen al amanecer.
- `./gradlew runQaChallenge -DqaRole=I`: cómo se ve el ítem del CariPhone en primera y tercera persona y en el inventario.
- `./gradlew runQaChallenge -DqaRole=V`: aspecto de la pestaña CobbleCari con datos de ejemplo. En desarrollo no hay Cobblemon.
- En un servidor COBBLEVERSE real: `/caricraft cobbleverse prueba` (desde la consola) comprueba Cobblemon y CobbleDollars con un jugador ficticio.
- **Con Cobblemon real** (modelos 3D, compras, ventas e intercambio prodigioso): `./gradlew build remapQaJar` y después `python3 tools/cobblemon_qa.py <servidor_cobbleverse> <carpeta_de_trabajo> W`.
  - `<servidor_cobbleverse>` es el que prepara `tools/cobbleverse_server_test.py`; de ahí se copian Cobblemon, CobbleDollars, Fabric API, Kotlin y Architectury.
  - Monta un servidor mínimo (mundo plano, puerto 25566) y un cliente de producción en español con el JAR de QA (`remapQaJar`, nunca se publica), y juega el rol W: pestaña CobbleCari del Mercado, regalo, compra, venta, las cuatro pestañas del CobbleCentro y un intercambio prodigioso.
  - Imprime el registro `[QA]` y deja las capturas en `<carpeta_de_trabajo>/client/screenshots`. Sin pantalla usa `xvfb-run`.
  - Otros roles con el mismo comando:
    - `L`: cajas, tragaperras, mejoras de Pokémon y fusiones del CobbleCentro.
    - `G`: cofres del desafío (emboscada por oleadas, conquista y botín; Pokémon guardián que reaparece y se retira si te vas), limpieza de los mobs del desafío al amanecer (también en zonas descargadas), barra de experiencia y los dos regalos diarios.
    - `H`: Hucha (comprar, meter, sacar y sacar de más), mejoras del CobbleCentro (dos niveles de Centro rápido y el tercero rechazado, Más expediciones, Radar), entrenador personal (dos niveles) y dos expediciones a la vez.
    - `Z`: limpieza del suelo (con la limpieza cada minuto). Qué se borra y qué se protege (objetos con nombre, élitros, recién tirados, mobs) y la zona de una muerte, más los avisos y la limpieza automática.
    - `R`: bloque normal. Racha diaria (misión reclamada), evento semanal (mitad y meta con `/caricraft rutina evento`), medallas y Vitrina, y un jefe del desafío (aparece, barra, se derrota con `/damage … by @s`, trofeo y botín).
    - `Q`: libro de FTB Quests. Necesita los JAR de FTB Quests, FTB Library, FTB Teams y Cobblemon Quests Reloaded en una carpeta indicada con `CARICRAFT_QA_EXTRA_JARS` (no se descargan solos). Comprueba la instalación automática y `/caricraft misiones estado`, abre varios capítulos con `/ftbquests open_book <id>`, completa la bienvenida con `/ftbquests change_progress`, cobra su premio dos veces (la segunda no paga) y, tras `save-all` (FTB reescribe el libro), que el estado sigue «al día». Abre también la guía generada de tres misiones y lanza el aviso de misiones por recoger (`/caricraft misiones recordar`) tras completar dos más, con captura del chat y de la barra de acción.
    - `X`: Tienda Élite. Con 60.000 Carins, la app sigue bloqueada y dice qué apps faltan; compra las otras 8 de una en una y entonces la Élite. Espada de netherita encantada, libro de Reparación y faro. Cambio de monedas: compra y vende esmeraldas (y vender más de las que lleva), compra y vende CobbleDollars, y comprueba el tope diario. Registra el monedero, las esmeraldas y los ₽ tras cada paso y saca capturas.
    - `J`: categorías del Desafío. Mide con `/attribute` la vida de un zombi del desafío con días de gracia, en Superficie, tras entrar en el Nether (título y anuncio), tras entrar en el End, a nivel 20 y de vuelta en Superficie (techo 15), y saca la tarjeta de categoría de la app.
    - `F`: álbum e intercambio prodigioso. Saca y sube 14 fotos (el rol quita la espera entre fotos), comprueba las dos páginas del álbum, hace intercambios prodigiosos con Magikarp de varios niveles (el rol permite 10 al día) y ejecuta `/caricraft cobbleverse prueba`.
    - `B`: Caricraft & Compañía. Funda la aldea, elige el cofre con clic derecho del CariPhone, contrata tres compañeros, habla y les regala diamantes (clic derecho), comprueba que sin confianza no aceptan oficio y luego los hace granjero, recolector y guardia sobre un campo de trigo maduro con objetos tirados. Tras un minuto mira el cofre (`data get block`), luego el guardia sigue al jugador y se enfrenta a un zombi, y despide a uno. Capturas de la aldea, la app y el trabajo.
    - `CT`: Caritech. A mediodía monta paneles solares (normal y avanzado), una línea de cables de cobre hasta una batería de cobre (salida a una de hierro), un resonador de sculk, un generador de rancho, un aerogenerador en una torre y un molino con un molinero de la aldea. Lee la energía de cada uno con `data get block`. Pone y quita bloques junto al resonador (12 vibraciones), pone un módulo de velocidad, gira la batería con la llave, mejora los cables con un kit de hierro y desmonta el generador de rancho con Mayús + llave. Capturas del conjunto y de la información.
    - `Y`: Caricraft & Compañía 2. Inaugura la aldea «Villa QA» (funda y es alcalde), elige el cofre (con trigo y troncos de sobra), contrata cuatro compañeros, les pone 85 corazones (`/caricraft compania corazones`) y los hace granjero, comerciante, banquero y minero junto a una pared de piedra. Abre la pantalla de interacción con clic derecho, bromea y abraza (bocadillo), recorre las pestañas, pide matrimonio con el anillo y tiene un bebé; lo hace crecer (`/caricraft compania crecer`), lo deja en el suelo y el niño se hace mayor. Después mira lo vendido por el comerciante, cierra el día (`/caricraft compania cerrar_dia`), pide un préstamo, recauda y prueba CariChat («¡Hola, cariño!», el trabajo, una promesa y «ven aquí»). Capturas de la pantalla del compañero, la familia, las cuatro pestañas de la app Aldea, CariChat (conversación, grupo y lista) y la app Compañía.
    - `E`: Taller. Monta una mesa con estanterías y un afilador con `/fill`, infunde Afilado V en una espada (comprueba niveles y lapislázuli), encanta un libro, quita las estanterías y comprueba que solo deja nivel I, abre el Desencantador con clic derecho del CariPhone en el afilador, pasa la Protección de un casco a un libro, separa un libro de dos encantamientos y comprueba que lejos de la mesa no deja.
    - `O`: ordenar inventario. Desordena el inventario con `/item replace`, lo ordena (tierra 10 + 50 + 30 → 64 + 26, espada primero, la barra rápida intacta), comprueba que con algo en el ratón no ordena, y ordena un cofre puesto con `/setblock` (arena 20 + 50 → 64 + 6, hierro 7 + 60 → 64 + 3). Capturas con el tooltip del botón.
    - `U`: papelera. Copia también Sophisticated Backpacks, Sophisticated Core y Forge Config API Port del servidor, y baja el tope a 10 Carins. Pulsa Supr (de verdad, con el hueco «bajo el ratón») sobre el Netherrack, recupera, tira todos los de un tipo, tira diamantes desde el ratón (no se pagan) y los recupera, intenta tirar el CariPhone, cambia la moneda a CobbleDollars y vuelta, llega al tope con 1.024 piedras, y tira tierra desde dentro de una mochila de Sophisticated. Capturas del inventario, la mochila y el tooltip de la papelera.
    - `D`: bloque del dúo. Centro Pokémon de bolsillo (cobro, espera), caza del día (capturas simuladas con `/caricraft cobbleverse captura`), Pokédex del dúo (vitrina variocolor, legendario, metas), expedición (salida, recogida antes de tiempo rechazada, vuelta y botín), aviso de variocolor con brújula en la barra de acción y, copiando también RCT del servidor, la opción `levelCapSpawns` (que solo este rol enciende).
    - `LG`: Mini Liga de CobbleCari. Copia también rctmod y rctapi del servidor. Prepara un equipo con etapas válidas y no válidas para Bronce, reta a un entrenador de la semana y juega el combate solo (`QaAutoBattle`: el movimiento más potente en cada turno). Después comprueba que el equipo real no cambia, cierra la semana (`/caricraft liga semana`), cobra los premios y abre la tabla de recompensas.
    - `MA`: Infusor mecánico con armaduras. Mecaniza un peto y unas botas de diamante puestos, comprueba en el cliente la armadura, la vida máxima y la velocidad, y que desaparecen al quitarse la pieza.
    - `GG`: Caritech 4 en supervivencia. Compra la app, fabrica los cinco objetos en el Gigaconstructor, descarga una batería y carga los gadgets, mete baterías en el portabaterías y enciende la carga del inventario. Construye una columna y un suelo (bloques del inventario), deshace, intercambia hierba por tablones (devuelve la hierba), destruye y deshace, copia una caseta con puerta y antorcha (lista de materiales), pega a 10 bloques mirando lejos y deshace (la puerta vuelve), y comprueba que en aventura no construye. Capturas `gg01`…`gg06`.
    - `CB`: casino y club. Funda e inaugura la aldea, contrata 6 vecinos, pone 6 camas y declara la casa; monta el terminal del club con una batería de diamante, luces y cartel y declara el casino (con la aldea a nivel 3); da el oficio de crupier, apunta 3 vecinos, les recomienda Pokémon capturados con `/caricraft cobbleverse captura`, entrena, apuesta al del club, al rival y solo mira, comprueba el historial y los combates repetidos, y quita la batería para ver el casino cerrado. Capturas `cb01`…`cb05`.
    - `CO`: cofre comunitario y trabajo fuera de carga. Funda la aldea, pone una granja de trigo con el cofre de la aldea, da azada a un granjero y le deja trabajar; pone un cofre comunitario dentro de la aldea y lo abre (captura `co01`), saca medio montón, comprueba que lejos no deja sacar y que un cofre fuera de la aldea no abre; simula 60 min fuera de carga, cierra el día y mira el reparto y la entrega al cofre de la aldea (capturas `co02` y `co03`).
    - `OP`: snapshot por partes y copias de seguridad. Es el único rol que no fuerza el snapshot entero: los demás lo piden siempre completo porque leen datos de apps que no están abiertas (`-Dcaricraft.qa.partial=true` lo desactiva). Abre el teléfono en el inicio, el Mercado y la Compañía y registra qué partes no han venido; con el teléfono cerrado contrata un vecino y comprueba que la Compañía no se actualiza hasta abrirla; lanza 8 peticiones seguidas (deben salir 1 o 2 snapshots), y hace dos copias con `/caricraft copia` y las lista. Al cerrar el servidor se crea otra copia en `server/world/caricraft_backups`.
    - `EC`: Carins desde el principio. Sin aldea, abre la pestaña Mercader de Cari & Company (capturas `ec01` y `ec01b`), vende 1 lote y todo el hierro en bruto, los diamantes, comprueba que no vende un lote incompleto de carbón y compra un lote de lingotes (captura `ec02`). Después, con nivel 50, guarda 1, 10 y todo en el Banco XP, saca hasta el 30 y todo, y comprueba que vuelve al nivel 50 exacto (capturas `ec03` y `ec04`).
    - `HU`: HUD de bloques. Monta paneles solares, cables, una batería y un procesador de menas, trigo a medias, zanahorias maduras y un cofre con diamantes; mira cada bloque y comprueba lo que cuenta el servidor (capturas `hu01` a `hu07`; en el cofre solo el nombre). Apaga el HUD desde Ajustes (capturas `hu08` y `hu09`) y lo vuelve a encender (`hu10`).
    - `HF`: hornos de Caritech y módulos. Mejora un horno normal con kits (primero uno equivocado, después cobre y hierro) y comprueba que conserva lo que tenía; monta un horno de netherita en modo fábrica con una batería, dos módulos de velocidad y uno de eficiencia, y otro de cobre en modo generador con carbón; saca los módulos con el botón de la pantalla. Pone dos módulos de alcance a un resonador de sculk, prueba un módulo de eficiencia en una batería (debe rechazarlo) y mira un aerogenerador a Y 150 con y sin dos módulos de eficiencia (límite de altura en el HUD). Capturas `hf01` a `hf08`.
    - `AV`: yunque por encima del máximo. Junta Fortuna III + III (30 niveles, sale IV), IV + IV (35, sale V) y Eficiencia IX + IX (50, sale X) sin «¡Demasiado caro!»; echa un libro de Fortuna III e Irrompibilidad III a un pico de Fortuna V (no baja) y comprueba que Fortuna II + II sigue como en Minecraft. Capturas `av01` a `av05`.
    - `GR`: lápidas del jugador. Muere con espada, peto, escudo, piedra y manzanas, mira la lápida y la app, la recoge (cada cosa a su hueco), las apaga en la app y muere otra vez (todo al suelo), y muere dentro de un bloque de piedra (la lápida sale en el hueco libre más cercano). Capturas `gr01` a `gr03`.
    - `BT`: baterías con caras configurables. Una de diamante llena alimenta a otra por un cable, la llave inglesa pone una segunda salida (las dos reciben), da la vuelta a una cara (entrada, salida, nada), dos baterías de antes salen por su frente, una batería cuyo cable vuelve a su entrada no se alimenta a sí misma, y el HUD dice qué es cada cara. Capturas `bt01` y `bt02`.
    - `RF`: relleno de la mano. Al poner la última piedra de la mano llega el montón de la mochila (no el de la barra rápida), una piedra con nombre no se rellena con piedra normal, apagado en Ajustes no rellena, y la mano secundaria con antorchas y una bola de nieve lanzada también se rellenan. Captura `rf01_ajustes`.
    - `CD`: diagnóstico del banco de CobbleDollars. Copia la carpeta `config/cobbledollars` del servidor del modpack a la copia de prueba, vende monedas reliquia a un mercader y apunta lo que cuenta su banco (con el `bank.json` del Cobbleverse, 2 monedas = 100; con el de serie de CobbleDollars, 0). Capturas `cd01` y `cd02`.
- `./gradlew runQaChallenge -DqaRole=S` (con `runServer`): escuadrón con botín. Comprueba la aparición, el aviso y la app, el cofre bloqueado, la derrota (Carins y botín) y que al amanecer el cofre abierto se queda y el no ganado desaparece.
- `./gradlew runQaChallenge -DqaRole=T` (con `runServer`): consejo en el chat, notificación con el teléfono cerrado, barra amarilla antes de la noche y roja durante el desafío, interruptor de consejos y aviso al amanecer.
- `./gradlew runQaChallenge -DqaRole=P` (con `runServer`): CariPhone personal. Comprueba que:
  - Hay uno vinculado al entrar.
  - La tecla de tirar y tirarlo desde el inventario no lo sueltan.
  - No entra en un cofre.
  - Un `/give` extra y uno ajeno se retiran.
  - Tras `/clear` vuelve con la serie siguiente.
  - Al morir no cae y vuelve al reaparecer.
- `./gradlew runQaNewApps` + `./gradlew runQaNewAppsPartner`: inicio por secciones, navegación con historial, Mercado, CariCamp, TP Dúo, CariLens y CariBox con dos jugadores. Cubre:
  - Compra y entrega.
  - Fijar campamento, brújula y viaje al campamento.
  - Ir/Traer con TP Dúo y avisos en el inicio.
  - Foto y álbum del compañero.
  - Viajes bloqueados en noche de desafío.

Para que el guion de apps sea rápido, en `run/config/caricraft.json` conviene poner `camp.cooldownSeconds = 5` y `lens.uploadCooldownSeconds = 0`.
