# Informe de QA (M9)

Fecha: 2026-11-24 (ampliado el 2026-11-25 con las apps nuevas) · Versión: 0.1.0 + Unreleased

> Desde entonces, cada bloque nuevo hasta la **0.9.0** se ha probado en partida real con su propio rol del guion de QA (lista en `docs/TESTING.md`) y los resultados están en la descripción de su PR.

## Resumen
| Área | Resultado |
|---|---|
| Tests automáticos (`./gradlew test`) | 200 tests, 0 fallos |
| Servidor dedicado Fabric + 2 clientes reales (Xvfb) | Guion completo OK |
| Persistencia tras reinicio del servidor | OK |
| Servidor COBBLEVERSE 1.8.0 de producción (251 mods, Java 21) | Arranca; integración con Cobblemon activa; 26 misiones |
| Libro de FTB Quests + Cobblemon Quests (servidor y cliente de producción) | Se instala solo (v3), FTB Quests carga 12 grupos, 69 capítulos y 1.380 misiones con su guía, premio en Carins una vez por dúo, aviso de misiones por recoger, sigue «al día» tras el guardado de FTB |
| Tienda Élite (cliente y servidor de producción) | App de 3.000 Carins, equipo encantado, libro, granel, faro y límite semanal correctos. Bloqueada hasta tener las otras 8 apps. Cambio de esmeraldas y CobbleDollars reales en los dos sentidos, con su tope diario |
| Cliente con el modpack completo | Sin probar (sin GPU) |
| Eventos de Cobblemon con jugador real | Sin probar |

## 1. Tests automáticos
`./gradlew test` ejecuta 52 tests JUnit:
- **Economía:** créditos, débitos, saldo nunca negativo, límite máximo, ledger acotado, idempotencia, transferencias. Concurrencia: 200 débitos y 100 créditos idempotentes en paralelo.
- **Tienda:** compra compartida del dúo, sin doble cobro, saldo insuficiente, "próximamente", artículos de serie, cosméticos personales, precios por configuración.
- **Misiones:**
  - Ciclo completo y reclamación idempotente (doble clic).
  - Abandonar.
  - Progreso individual por miembro.
  - Cooperativas con aporte obligatorio de ambos.
  - Requisitos, tags y marcas (`#minecraft:logs`, `shiny`), hitos automáticos.
  - Diarias y semanales con caducidad y repetición; las completadas siguen reclamables tras el cambio de ciclo.
  - Entregas parciales y multiplicador de recompensa.
- **Dúo:**
  - Grupo individual al entrar.
  - Fusión de saldo, apps, biomas y crónicas.
  - Validación de invitaciones (a uno mismo, duplicadas, dúo lleno), caducidad, rechazar y cancelar.
  - Desvinculación con confirmación de 10 s, reparto al 50 % y enfriamiento.
  - Cambio de nombre.
- **Crónicas y exploración:** notas saneadas (códigos `§`, control, longitud), límite de entradas, bonificación de bioma solo con la app y solo una vez.
- **Persistencia:** ida y vuelta NBT completa a bytes, misiones reclamadas tras recargar, datos vacíos y de esquema futuro.
- **Red:** códecs de acción, aviso y snapshot. Índice de acción desconocido → ignorado. Argumentos demasiado largos → rechazados.
- **Límite de frecuencia** por jugador.

## 2. Partida real: servidor dedicado + 2 clientes
Herramienta: `runServer` + `runQaClientA` + `runQaClientB` (ver `docs/TESTING.md`).

| Paso | Resultado |
|---|---|
| Dev1 entra y recibe el CariPhone | OK (aviso emergente) |
| Inicio en solitario y app bloqueada | OK |
| Aceptar 4 misiones y viajar ~1,2 km con `/tp` de 55 bloques | OK: "Paseo diario" y "Primeros pasos" completadas; biomas detectados |
| Comprar Crónicas, Exploración y Estadísticas | OK: saldo descontado, crónicas registran la compra |
| Nota en Crónicas | OK |
| Dev1 invita a Dev2 → aviso → Dev2 acepta | OK: dúo formado, apps compartidas, saldo fusionado |
| Misión cooperativa "Expedición en dúo" con aportes de ambos | OK: se ven los aportes por jugador |
| Entregar 64 troncos + 16 lingotes ("Provisiones") | OK: se retiran del inventario y se completa |
| Reclamar misiones (incluidas no completadas) | OK: pagan una vez; las incompletas se rechazan |
| Cartera, Dúo, Crónicas, Exploración, Estadísticas | OK con datos reales |
| Comprar y aplicar temas Océano y Atardecer | OK; Bob no recibe el tema de Alice |
| Desvincular → confirmación | OK (aviso de confirmación) |
| Reinicio del servidor | OK: `1 grupos, 2 perfiles` cargados |

Capturas en `docs/img/cariphone.png`.

## 3. Servidor COBBLEVERSE 1.8.0 real
Ver `docs/ENVIRONMENT_AUDIT.md`. Arranca con 251 mods, `Integración con Cobblemon 1.8.4+1.21.1 activa`, 26 misiones y `/caricraft reload` correcto. Hace falta **Java 21**.

## 4. Apps nuevas (2026-11-25)
Tests automáticos: **81** (63 + 18 nuevos: desafío, mercado, campamento, álbum, PNG, mejoras por niveles, red).

**Desafío Dúo** (`runQaChallenge`, servidor dedicado):

| Paso | Resultado |
|---|---|
| `/summon zombie` fuera del desafío | 0 zombis: el filtro bloquea |
| Adelantar desafío → anochecer | Empieza; aparece el indicador en pantalla |
| Invocar zombi, esqueleto, momia y araña | Aparecen equipados (nivel 1: cota de malla y espada de piedra) |
| Derrotar 2 mobs | +2 Carins cada uno, contador actualizado |
| Amanecer | +50 Carins; los mobs desaparecen (0); noche superada y próximo desafío en 3 noches |
| `/summon skeleton` después | 0 esqueletos |

**Mercado, CariCamp y CariLens** (`runQaNewApps` + `runQaNewAppsPartner`, 2 clientes):

| Paso | Resultado |
|---|---|
| Comprar la primera oferta del Mercado | Montura entregada, Carins descontados |
| Comprar CariCamp, CariLens y una ampliación de álbum | OK; el álbum pasa de 12 a 24 |
| Fijar campamento junto a una hoguera encendida | OK |
| Brújula desde 300 bloques | Distancia y dirección correctas hacia campamento y compañero |
| Viajar al campamento | Llega a 1 bloque de la hoguera |
| Viajar junto al compañero | Llega a su posición |
| Foto con pie | PNG de 61 KB subido en 3 trozos; aparece en el álbum, en las Crónicas y **en el álbum del compañero** |
| Viajar durante la noche de desafío | Rechazado con aviso |

**CariPhone ordenado y TP Dúo** (`runQaNewApps` + `runQaNewAppsPartner`, 2 clientes):

| Paso | Resultado |
|---|---|
| Inicio sin apps compradas | Secciones Día a día / Dúo / Aventura / Sistema; las apps sin comprar, atenuadas y con precio |
| Tienda tras comprar 4 apps | Contador 4/7; primero las que se pueden comprar |
| Inicio → CariCamp → TP Dúo → atrás | Vuelve a CariCamp |
| Esc desde CariCamp | Vuelve al inicio; Esc en el inicio cierra |
| Tienda → ficha de Estadísticas → Tienda → botón lateral del ratón ×2 | Ficha de Estadísticas y luego Tienda |
| Tarjeta del compañero | Cara, bioma (Taiga), distancia y punto cardinal; la brújula apunta bien según hacia dónde se mira |
| Petición «Ir» | El compañero ve el aviso en el inicio, un globo «1» en TP Dúo y la tarjeta con barra de tiempo; al aceptar, llega a 0 bloques |
| Petición «Traer» | Cuenta atrás visible en TP Dúo; el compañero llega a 0 bloques |
| Noche de desafío | CariCamp y TP Dúo bloquean el viaje con aviso rojo; aviso «¡Desafío en curso!» en el inicio |

**Cobbleverse** (servidor COBBLEVERSE 1.8.0 real, con `cobbleverse.enabled`, `/caricraft cobbleverse prueba` desde la consola):

| Comprobación | Resultado |
|---|---|
| Carga | «Cobbleverse: 24 ofertas y 16 premios»; Mercado de Carins con 46 ofertas (33 vanilla + 13 de Cobblemon); «CobbleDollars detectado» |
| Pokémon de tienda | `cobblemon:eevee` nv. 15, variocolor, IV 186/186 y Velocidad Extrema (sin avisos de movimientos desconocidos); se vendería por ₽31.240 |
| Quitar y devolver al equipo | 0 → 1 |
| CobbleDollars | 0 → +1000 → −1000 = 0; un cobro sin saldo se rechaza |
| Interfaz (`runQaChallenge -DqaRole=V`, datos de ejemplo) | Pestañas Mercado/Cobbleverse con punto rojo si hay regalo; saldo, regalo, ofertas con distintivos y movimientos, «Agotado hoy», «Faltan ₽…», venta con «¿Seguro?» y «Legendario» |

**Escuadrones con botín** (`runQaChallenge -DqaRole=S`):

| Paso | Resultado |
|---|---|
| Noche de desafío (13700) | Aparece un escuadrón de 3 (capitán «Capitán: Disecado») a 24–40 bloques con un cofre. Llega el aviso «a 25 m al Sur» y se ve la columna de llamas |
| App Desafío | «Botines de esta noche»: brújula, distancia y «Quedan 3 guardias» |
| Abrir el cofre con guardias vivos | No se abre; aviso «quedan 3 guardias» |
| Derrotar al escuadrón | «¡Escuadrón derrotado!», +45 Carins (nivel 1) y el cofre se abre con 8–12 objetos del botín de nivel 1 |
| Amanecer | El cofre abierto se queda |
| Otra noche sin derrotarlo, hasta el amanecer | El cofre desaparece, 0 guardias y 0 botines en el teléfono |

**Avisos, consejos y barra del desafío** (`runQaChallenge -DqaRole=T`):

| Paso | Resultado |
|---|---|
| Entrar | Llega un consejo «[CariPhone] …» por el chat; `/caricraft consejo` muestra otro |
| Adelantar el desafío y poner la hora a 11800 | Barra amarilla «El Desafío Dúo empieza en 1:00» |
| Anochece (13000) | Notificación con sonido «¡Empieza la noche de desafío!» y barra roja «Nivel 1 · Oleada 1/3 · Amanece en 8:20»; la tarjeta queda debajo de la barra |
| Medianoche (18000) | «Nivel 2 · Oleada 2/3 · Amanece en 4:10» |
| Ajustes → Consejos | Pasa a «Desactivados» y se guarda en el servidor |
| Amanece | Notificación «¡Habéis sobrevivido!…» y la barra desaparece |

**CariPhone personal** (`runQaChallenge -DqaRole=P`, supervivencia):

| Paso | Resultado |
|---|---|
| Entrar | 1 CariPhone propio (serie 1), con la descripción «De Dev1 · Personal e intransferible» |
| Tecla de tirar con el teléfono en la mano | No cae; aviso «no se puede tirar»; 0 en el suelo |
| Tirarlo desde el inventario | Vuelve al inventario; 0 en el suelo |
| Cofre: mayúsculas+clic y colocarlo a mano | 0 en el cofre; se queda en el cursor y vuelve al inventario |
| `/give` uno sin dueño y otro de otro jugador | Se retiran los dos; sigue el mismo (serie 1) |
| `/clear` | 0 al momento; a los 3 s, uno nuevo con la serie 2 |
| Morir sin `keepInventory` | La tierra cae y el teléfono no; al reaparecer lo tiene (serie 2) y hay 0 en el suelo |
| Abrir el teléfono después | OK |

**Servidor COBBLEVERSE 1.8.0 real** (251 mods, Java 21):
- Avisa al arrancar de que MobsBeGone bloquea los 10 mobs del desafío.
- `/caricraft desafio preparar` (consola) los quita: la lista pasa de 84 a 74 entradas y se guarda copia `.caricraft.bak`. Tras reiniciar, sin aviso.
- `/summon zombie` fuera del desafío no deja ningún zombi: el filtro convive con el de MobsBeGone.
- 35 misiones y 33 ofertas de Mercado cargadas.
- **CariPhone personal** (exportando las clases con `-Dmixin.debug.export=true`):
  - Los tres mixins se aplican sin conflictos en `ServerPlayer`, `Player` y `Slot`.
  - En esos mismos métodos conviven Lenient Death (conservar objetos al morir), Sophisticated Core (tirar desde la mochila), Interactic (fuerza al tirar) y Accessories/Trinkets (soltar accesorios al morir). Todos usan inyecciones compatibles; ninguno reemplaza los métodos.
  - En un mundo creado con una versión anterior aparece una vez el aviso `Missing data pack caricraft`, porque ya no hay receta. Es inofensivo.

**CobbleCentro e intercambio prodigioso con Cobblemon real** (`tools/cobblemon_qa.py`, rol W; cliente de producción en español con Cobblemon 1.8.4 y CobbleDollars):

| Paso | Resultado |
|---|---|
| Abrir el CobbleCentro desde el Mercado | Se abre; Inicio con los 6 Pokémon del equipo en 3D (los variocolor con el borde dorado) |
| Tienda | Tarjetas horizontales con el objeto en grande o el Pokémon en 3D, precio y «Comprar» |
| Vender | Tarjetas con el modelo, nivel, IV y «Vender · ₽…»; el segundo toque confirma |
| Prodigioso: elegir Pikachu Nv. 24 e intercambiar | Llega un Porygon Nv. 24 (luego un Pansage Nv. 23) de «un entrenador lejano»: en la bolsa solo estaba el Pikachu del propio jugador, que no se puede recibir |
| Animación | Poké Ball agitándose, destello y el Pokémon recibido girando; el aviso de texto no se adelanta a la animación |
| Otro intercambio sin quedar | «Ya has hecho hoy todos los intercambios prodigiosos» |

**Cajas, tragaperras, mejoras y fusiones con Cobblemon real** (`tools/cobblemon_qa.py`, rol L, dos pasadas):

| Paso | Resultado |
|---|---|
| Catálogo | 3 cajas (8, 8 y 6 premios), apuestas ₽1.000/5.000/20.000, retorno 91,5 %, 3 mejoras y 5 fusiones |
| Caja Maestra (₽90.000) | Ruleta y premio: una Master Ball (épico) en la primera pasada y ₽87.432 (común) en la segunda; el saldo baja y sube lo justo |
| Caja Poké (₽8.000) | 7 Poké Balls; 3 caramelos de exp. L |
| 16 tiradas | Pagos según la tabla: pierde, «recuperas ₽500/700» con dos iguales y ₽8.000 con tres Super Balls (×8) |
| Subida de nivel | Eevee Nv. 15 → 20 y Nv. 20 → 25 |
| Entrenamiento de IV | El IV más bajo a 31 (PS; Defensa especial): IV totales 112 → 139 y 139 → 161 |
| Amuleto variocolor (8 %) | Falló las dos veces: se cobran ₽25.000 y el Pokémon sigue igual, con animación de suspense y «No ha habido suerte» |
| Fusión 4 Poké → 2 Super Balls | Inventario 12 → 8 Poké Balls y 0 → 2 Super Balls |
| Fusión 8 Ultra → Master Ball (10 %) | Falló: se gastan 8 Ultra Balls y ₽20.000 |
| Fusión sin ingredientes | Rechazada: «Te faltan 3 × Cápsula habilidad en el inventario» |

**Cofres del desafío, limpieza al amanecer y regalos con Cobblemon real** (`tools/cobblemon_qa.py`, rol G, mundo plano):

| Paso | Resultado |
|---|---|
| `/caricraft desafio cofre emboscada` (nivel 6) | Cofre a 110–129 bloques, aviso con distancia y dirección, columna de luz y tarjeta con brújula en la app |
| Acercarse a menos de 10 bloques | Emboscada: oleada 1/2 con barra morada; mobs con casco y su equipo de nivel (p. ej. esqueleto con espada de diamante) a pleno día sin quemarse |
| Matar las oleadas | Sale la oleada 2/2 tras la pausa; al acabarla, «¡Cofre del desafío conquistado!» (+60 Carins) |
| Abrir el cofre | Peto o casco de hierro **encantado**, diamantes, esmeraldas, oro, manzana de oro, frascos de experiencia y, de Cobblemon, caramelos M y piedras trueno/fuego |
| `/caricraft desafio cofre guardian` | Golbat o Pupitar Nv. 24 que brilla junto al cofre al acercarse a 16 bloques, con barra «Guardián: …»; el cofre dice que hay que vencerlo o capturarlo |
| Matarlo sin combate | Vuelve a salir (no cuenta como vencido) |
| Noche de desafío con 7 mobs; irse a 850 bloques, amanecer y volver | **0 mobs** del desafío: los de la zona descargada se retiran al cargarla, sin kill ni botín |
| Regalo misterioso tres veces | Dos regalos y el tercero «ya abierto»; la tarjeta dice «quedan 0/2» |
| `/caricraft cobbleverse prueba` | Todo OK, también crear un Pokémon guardián salvaje, leer que no combate y que no tiene dueño |

Sin probar en partida: vencer al guardián en un combate de Cobblemon de verdad o capturarlo (no hay forma automática de iniciar el combate; se usa `PokemonEntity.isBattling` y se busca el Pokémon en el equipo y el PC).

**Bloque Cobbleverse del dúo con Cobblemon real** (`tools/cobblemon_qa.py`, rol D, mundo plano, 2026-11-26):

| Paso | Resultado |
|---|---|
| `/caricraft cobbleverse herir` y abrir Inicio | Tarjeta «Centro Pokémon de bolsillo» con «Curar · ₽1.500» |
| Curar | «¡Equipo curado! (₽1.500)»: ₽50.000 → ₽48.500; la tarjeta pasa a «Recargando: 14 min» |
| Curar otra vez | Rechazado: «Tu equipo ya está como nuevo» (sin cobrar) |
| Caza del día | 3 objetivos: 1 × Makuhita, 3 de tipo Eléctrico, 7 cualesquiera |
| Capturar el Makuhita (`/caricraft cobbleverse captura`) | ✔ y ₽1.200 + 15 Carins al momento |
| Completar los otros dos | Caza completa: ₽48.500 → ₽53.000 y 57 Carins (1.200 + 1.000 + 800 + 1.500; 15 + 12 + 10 + 20). Jugando solo, sin bonus de dúo y semanal 1/4 |
| Capturar Gible y Magikarp variocolor, Mewtwo y Dratini | Vitrina variocolor con modelos 3D y quién lo capturó; Mewtwo en Legendarios; capturas raras Mewtwo (ratio 3), Gible y Dratini (45); metas «Vuestro primer variocolor» y «Vuestro primer legendario» cumplidas: ₽53.000 → ₽62.000 |
| Mandar a Geodude Nv. 18 a la Cueva 4 h | Sale del equipo (6 → 5), tarjeta «Vuelve en 3 h 59 min»; «Recoger» antes de tiempo rechazado |
| `/caricraft cobbleverse expediciones` y recoger | Vuelve al equipo con ₽380, 2 carbón, 3 hierro en bruto y 2 fragmentos de amatista (≈ ₽95 por hora: pasivo y pequeño) |
| `/caricraft cobbleverse variocolor gible` | Aviso «¡Gible variocolor salvaje! A 40 bloques al Oeste de Dev1» y brújula «✦ Gible variocolor · 40 m →» en la barra de acción (mirando al sur, el oeste queda a la derecha); tarjeta en Inicio con distancia, flecha y minutos |
| Ir hasta él | «¡Gible variocolor está aquí!» |
| Expedición con los textos nuevos (segunda pasada) | Destinos «Bosque», «Cueva» y «Costa» con los tipos en varias líneas; Geodude vuelve con ₽409 y objetos |
| Que desaparezca | El aviso se quita solo |
| Opción `levelCapSpawns` encendida, con RCT y su datapack de COBBLEVERSE | Level cap 25 al empezar (serie de Kanto). Con un Charizard Nv. 70 en el equipo y un minuto de apariciones: 109 sin cambios, 8 bajadas al cap y 16 canceladas; el CobbleCentro muestra «Level cap 25» |

Por defecto `levelCapSpawns` está desactivado y los niveles de los salvajes son los de Cobbleverse; la regla tiene tests (`LevelCapRuleTest`).

**Bloque normal con cliente y servidor de producción** (`tools/cobblemon_qa.py`, rol R, mundo plano, 2026-11-26):

| Paso | Resultado |
|---|---|
| Inicio del CariPhone sin nada hecho | Tarjeta de racha a 0 («Reclama una misión hoy para empezar la racha: +15 C») y evento de la semana: «Semana artesana», misiones de fabricar ×1,5, meta 600 objetos |
| Reclamar la misión diaria «Paseo» | «Racha del dúo: 1 día (+15 Carins)» además de los 25 de la misión; la tarjeta pasa a «Hoy cumplido» con el primer punto en naranja |
| `/caricraft rutina evento 300` | «Evento «Semana artesana»: ¡a mitad de la meta! +100 Carins» |
| Completar la meta | +300 Carins; medallas «Eventos» y «Artesano» de bronce (+25 cada una); la de «Nivel» (nivel 6 del desafío) ya había salido al entrar |
| Vitrina | 3/48 medallas, cada una con su progreso al siguiente tramo; las de bronce en color bronce |
| Noche de desafío a nivel 6 y `/caricraft desafio jefe` | «¡El Rey Zombi (jefe de nivel 5) ha aparecido a 20 bloques al Suroeste!», barra morada «El Rey Zombi · jefe de nivel 5» bajo la de la noche, tarjeta en la app Desafío |
| Segunda pasada tras los arreglos | Jefe con 144/144 de vida, más grande y brillando; tarjeta del evento sin solapes («✔ mitad: 100 C · ✔ meta: 300 C»), «Racha: 1 día» y los trofeos primero en la Vitrina |
| Derrotarlo (`/damage … by @s`) | «¡El Rey Zombi derrotado (nivel 5)!»: +250 Carins, **Trofeo del desafío** en el inventario, botín en el suelo (diamantes, esmeraldas, manzana de oro y frascos de experiencia), medalla «Jefes» de bronce y el trofeo en la Vitrina |

**Limpieza del suelo con cliente y servidor de producción** (`tools/cobblemon_qa.py`, rol Z, limpieza cada minuto, 2026-11-28):

| Paso | Resultado |
|---|---|
| Tierra, piedra, diamante con nombre, élitros, palos recién tirados, un orbe, una flecha y una vaca; `/caricraft limpieza ahora` | Se van la tierra, la piedra, el orbe y la flecha. Se quedan el diamante con nombre, los élitros, los palos (menos de 20 s) y la vaca |
| Morir en (40, 40) y dejar hierro allí y oro a 28 bloques | Tras limpiar, el hierro junto a la muerte sigue y el oro lejano no |
| Limpieza automática | Aviso del CariPhone y en la barra de acción a 60 y 30 s, cuenta atrás y «Limpieza del suelo: 4 objetos retirados»; en el registro del servidor, el resumen con los protegidos |

**Hucha, Taller y mejoras del CobbleCentro con Cobblemon real** (`tools/cobblemon_qa.py`, rol H, 2026-11-28):

| Paso | Resultado |
|---|---|
| Comprar la Hucha (5.000 C en el monedero) | «¡Comprado!» por 300 |
| Meter 500 y sacar 100 | En la hucha 400 y en el monedero 4.300; «Mañana: +0 C», porque hoy empezó en 0 y no cuenta hasta un día entero |
| Sacar 9.999 | Rechazado: «En la hucha solo hay 400 Carins» |
| Centro rápido ×3, Más expediciones y Radar variocolor | Centro rápido 2/2 (la tercera compra, «ya comprado»), Más expediciones 1/2 y Radar 1/2; monedero 4.300 → 3.050 |
| Taller: entrenar a Pidgey dos veces | Nv. 10 → 11 por 20 C y 11 → 12 por 21 C; quedan 3 de 5 niveles hoy |
| Mandar a Geodude y a Magikarp de expedición | Las dos a la vez («Expediciones hoy 2/4»), dos tarjetas con su cuenta atrás; recoger la segunda deja la primera en marcha |
| Curar con Centro rápido 2/2 | «¡Equipo curado! (₽1.500)» y la siguiente cura en **5 min** (sin la mejora, 15) |

**Libro de misiones de FTB Quests con cliente y servidor de producción** (`tools/cobblemon_qa.py`, rol Q, con FTB Quests 2101.1.39, FTB Library 2101.1.40, FTB Teams 2101.1.12 y Cobblemon Quests Reloaded 2.0.2, 2026-11-28):

| Paso | Resultado |
|---|---|
| Arrancar el servidor sin libro | «Libro de misiones de Caricraft v1 instalado en ./config/ftbquests/quests»; FTB Quests: «Loaded 13 chapter groups, 68 chapters, 1361 quests» (los 12 grupos más el de por defecto) |
| `/caricraft misiones estado` | «68 capítulos, 1361 misiones», «FTB Quests: instalado · Cobblemon Quests: instalado», «instalado y al día» |
| `/ftbquests open_book <id>` en ¡Bienvenidos!, Liga Kanto, Pokémon de Kanto, Iniciales, Piedras evolutivas, Monstruos del desafío, Granja y Muebles (y, en una pasada anterior, Tipos, Evolución, Capturas, Explorador y Legendarios) | Libro en español con sus formas, iconos (las 20 Poké Balls, cultivos, el icono del tipo de cada especie…) y dependencias; las líneas largas quedan ocultas |
| Completar la bienvenida con `/ftbquests change_progress` | Recompensas pendientes de reclamar (marca roja) y la siguiente misión desbloqueada |
| `/caricraft misiones premio Dev1 bienvenida.hola 25` dos veces y `/carins give @s 200` | Saldo 225: el segundo premio no paga («Tu dúo ya cobró…») |
| «Los primeros Carins» | Tarea de estadística `caricraft:carins` con su icono; la recompensa de Carins con pepita de oro |
| `save-all` (FTB reescribe los capítulos con su formato) | Las tareas de Pokémon siguen siendo `cobblemon_tasks:cobblemon_task` y el estado sigue «instalado y al día» |

En el servidor mínimo de QA faltan Mega Showdown, las medallas, Raid Dens, mochilas, muebles y otros mods: sus objetos salen como «?» (FTB los envuelve en `ftbquests:missing_item`). Los 254 objetos de Minecraft y todos los de Cobblemon del libro existen en el registro real (ningún aviso de objeto desconocido de esos espacios de nombres). Los de los demás mods aparecen en recetas, botines o etiquetas de los datos de su mod o de los datapacks de COBBLEVERSE 1.8.0.

**Tienda Élite con cliente y servidor de producción** (`tools/cobblemon_qa.py`, rol X, 2026-11-28):

| Paso | Resultado |
|---|---|
| Comprar en la tienda sin la app (2.500 Carins) | «Necesitas la app Tienda Élite»; la app aparece bloqueada con su descripción y el precio |
| Comprar la app con 2.500 | «Te faltan 500 Carins» |
| Comprar la app con 42.500 | Comprada por 3.000; la tienda muestra los 82 artículos en cuatro pestañas |
| Espada de netherita (4.500) dos veces | La primera llega con Filo V, Botín III, Aspecto ígneo II, Barrido III, Irrompibilidad III y Reparación (comprobado en el inventario del cliente); la segunda, «Ya has comprado todos los de esta semana» |
| Libro de Reparación, 64 diamantes, faro y troncos (dos veces, sin límite) | El libro trae Reparación guardada (`stored_enchantments`); los demás llegan en pilas; los troncos se compran sin límite |
| Saldo final | 21.700, justo lo que suman los precios |
| Pestañas Equipo, Libros, Granel y Raros | Sin textos cortados tras los arreglos; el equipo encantado brilla en la lista |

**Tienda Élite tras todas las apps y cambio de monedas** (`tools/cobblemon_qa.py`, rol X, con CobbleDollars real, 2026-11-29):

| Paso | Resultado |
|---|---|
| Con 60.000 Carins y ninguna app, comprar en la tienda y comprar la app | «Necesitas la app Tienda Élite» y la app no se vende: faltan Crónicas, Exploración, Estadísticas, CariLens, TP Dúo, CariCamp, CariBox y Hucha (estado `LOCKED`) |
| Comprar las 8 apps de una en una | La Élite pasa a `AVAILABLE` sin requisitos; se compra por 3.000 (monedero 54.450) y muestra los 82 artículos |
| Espada de netherita, libro de Reparación y faro | Llegan los tres |
| Comprar 16 esmeraldas | −240 Carins, de 20 a 36 esmeraldas en el inventario |
| Vender 10 esmeraldas | +80 Carins; tope de hoy 80/600 |
| Vender 64 esmeraldas llevando 26 | «No llevas tantas esmeraldas»; nada cambia |
| Comprar 50 paquetes de CobbleDollars | −600 Carins y ₽0 → ₽50.000 en el saldo real de CobbleDollars |
| Vender 1 paquete | +8 Carins, ₽49.000; tope 88/600 |
| Vender 100 paquetes (800 Carins) | «Hoy ya no podéis sacar tantos Carins con el cambio (quedan 512)»; ni Carins ni ₽ cambian |

Tras esta pasada se movió la lista de apps que faltan al principio de la ficha bloqueada (quedaba abajo, tapada por el aviso), el aviso de compra rechazada dice cuántas faltan y el de venta dice qué se ha entregado («+80 Carins por 10 esmeraldas»).

**Libro v3: guía en cada misión y aviso de misiones por recoger** (`tools/cobblemon_qa.py`, rol Q, con FTB Quests 2101.1.39 y Cobblemon Quests Reloaded 2.0.2, 2026-11-29):

| Paso | Resultado |
|---|---|
| Arrancar el servidor | «Libro de misiones de Caricraft v3 instalado»; FTB Quests: «Loaded 13 chapter groups, 69 chapters, 1380 quests» |
| Abrir «Derrota 100 Pokémon» (escalera sin texto propio) | «Qué hacer · Derrota a 100 Pokémon en combate», «El progreso se cuenta solo mientras juegas» y «Recompensa: 45 Carins para el dúo (una vez por dúo)» |
| Abrir «Piedra Agua» | «Ten «Piedra Agua» en el inventario», que no se gasta, y que se desbloquea con «¡Atrapado!» (¡Bienvenidos!), de otro capítulo |
| Abrir «¡Tienda Élite abierta!» | Su texto propio (la última app, no se vuelve a bloquear, el cambio de monedas), «Se desbloquea al completar «Todas las apps» (Apps y misiones)» y la recompensa |
| Esperar un minuto tras entrar, con la bienvenida completada | El aviso sale solo: recuadro dorado «★ ¡Tienes 2 misiones completadas por recoger!» con el botón «[Abrir el libro]» |
| Completar dos misiones más y `/caricraft misiones recordar` | «¡Tienes 4 misiones completadas por recoger!» y, para el administrador, «Dev1: 4 por recoger» |
| `save-all` | El libro sigue «instalado y al día» |

**Categorías del Desafío** (`tools/cobblemon_qa.py`, rol J, 2026-11-29). Vida máxima de un zombi del desafío leída con `/attribute` en el servidor:

| Paso | Resultado |
|---|---|
| Dúo nuevo con nivel 8 y días de gracia | La app: «Superficie», «Días de gracia: quedan 10 de 10. Los mobs no pasan de nivel 2». Zombi de nivel 2 con 24,8 de vida, cota de malla y sin efectos |
| Sin gracia, nivel 8 | 39,2 de vida, diamante con Protección III, Velocidad y Fuerza |
| Entrar en el Nether | Título «Infierno» con subtítulo, recuadro en el chat y sonido; la categoría pasa a Infierno |
| Infierno, nivel 8 | 55,0 de vida (1,6 × 1,07⁸), resistencia al fuego, Resistencia y Protección IV; la app, «vida ×2,7 · daño ×1,9 · Carins ×1,5» |
| Entrar en el End | Título «Fin»; categoría Fin |
| Fin, nivel 8 y nivel 20 | 95,6 y 269,0 de vida; una élite de nivel 23 sale con 348,4, Absorción III y netherita con Espinas III |
| `/caricraft desafio categoria superficie` con nivel 20 | Vuelve a Superficie y el techo deja al zombi en fuerza 15: 56,0 de vida |

**Álbum sin límite e intercambio prodigioso con pool grande** (`tools/cobblemon_qa.py`, rol F, con Cobblemon real, 2026-11-29):

| Paso | Resultado |
|---|---|
| Sacar y subir 14 fotos | «14 fotos · sin límite», capacidad −1; página 1 de 2 con 12 fotos, la primera la más reciente («Foto 14») |
| Pasar a la página 2 | Página 2 de 2 con «Foto 2» y «Foto 1»; ◀ activo y ▶ apagado |
| `/caricraft cobbleverse prueba` | «Pool del intercambio prodigioso: 882 especies de 18 tipos» |
| Intercambiar Magikarp de nivel 10, 18, 28, 40 y 60 | Minior Nv. 7, Applin Nv. 18, Croagunk Nv. 31, Rhydon Nv. 38 y Glaceon Nv. 58: cinco tipos distintos y sin evoluciones finales a nivel bajo |
| Intercambiar el último Pokémon del equipo | Rechazado, como siempre |

**Papelera** (`tools/cobblemon_qa.py`, rol U, con Cobblemon, CobbleDollars y Sophisticated Backpacks reales, tope bajado a 10 Carins, 2026-11-29):

| Paso | Resultado |
|---|---|
| Abrir el inventario recién entrado | Hueco de papelera con su icono, abajo a la izquierda |
| Supr (tecla de verdad) sobre 64 de Netherrack | «A la papelera: 64 × Netherrack.» (medio Carin, aún sin pagar) |
| Clic en la papelera sin nada | «Recuperado de la papelera: 64 × Netherrack»; vuelve todo y la fracción se deshace |
| Mayús + Supr sobre el Netherrack | Las 10 pilas de golpe: «A la papelera: 640 × Netherrack (+5 Carins).» encima del inventario |
| Diamantes cogidos con el ratón y clic en la papelera | Se tiran sin cobrar (no son basura) y se recuperan |
| Supr sobre el CariPhone | «CariPhone no se puede tirar a la papelera» |
| `/caricraft papelera moneda cobbledollars` y 64 de tierra | +₽50; quedan ₽450 de ₽1.000 este periodo |
| 1.024 de piedra con 9 Carins ya cobrados | +4 Carins (lo que quedaba) y aviso de tope; la vista dice 0 de 10 |
| Mochila de Sophisticated Backpacks: 64 de tierra dentro y Supr | La tierra desaparece de la mochila (sin cobrar: tope alcanzado) |
| Ratón sobre la papelera | Tooltip con las teclas, «Clic sin nada: recuperar 64 × Tierra» y «podéis sacar 0 de 10 Carins» |

**Ordenar inventario** (`tools/cobblemon_qa.py`, rol O, 2026-11-30):

| Paso | Resultado |
|---|---|
| Inventario desordenado (tierra en tres montones, piedra en dos, espada, pan, troncos, diamantes, antorchas en la barra rápida) | — |
| Ordenar | Espada de diamante, piedra 64 + 5, tierra 64 + 26, troncos, pan y diamantes desde el primer hueco; las antorchas siguen en la barra rápida |
| Ordenar con diamantes en el ratón | «Suelta lo que llevas en el ratón para ordenar»; nada cambia |
| Cofre con arena 20 + 50, hierro 7 + 60, manzanas y ladrillos repartidos | Arena 64 + 6, ladrillos, manzanas y hierro 64 + 3 en los seis primeros huecos |

**Taller: Infusor y Desencantador** (`tools/cobblemon_qa.py`, rol E, 2026-11-30):

| Paso | Resultado |
|---|---|
| Mesa con anillo de estanterías y afilador puestos con `/fill` | El móvil ve la mesa, el afilador y 15 estanterías (hay 32; se cuentan hasta 15) |
| Afilado V en una espada de diamante con 60 niveles y 64 lapislázulis | «¡Encantado! Afilado V por 11 niveles»; quedan 49 niveles y 59 lapislázulis |
| Eficiencia V en un libro (de 3) | Un libro encantado nuevo con Eficiencia V; quedan 2 libros |
| Quitar las estanterías e intentar Irrompibilidad III en un pico | «Para ese nivel hacen falta más estanterías»; Irrompibilidad I sí (3 niveles) |
| Clic derecho con el CariPhone en el afilador | Se abre el móvil en el Desencantador |
| Pasar la Protección II de un casco (Protección II + Irrompibilidad II) | El casco se queda con Irrompibilidad II y sale un libro de Protección II (3 niveles y un libro) |
| Separar un libro de Afilado III + Reparación | Dos libros: Reparación y Afilado III |
| Infundir a 40 bloques de la mesa | «Tienes que estar a 8 bloques o menos de una mesa de encantamientos» |

**Caricraft & Compañía** (`tools/cobblemon_qa.py`, rol B, 2026-11-30):

| Paso | Resultado |
|---|---|
| «Fundar la aldea aquí» y clic derecho con el CariPhone en un cofre | Aldea «Villa QA» y «Cofre de la aldea elegido»; el cofre no se abre |
| Contratar tres | 150, 200 y 250 Carins; tres compañeros con nombre, sexo y aspecto distintos que aparecen junto al jugador |
| Hablar con el primero y darle oficio | +3 corazones con una frase; «aún no confía en vosotros: hacen falta 10 corazones» |
| Dos diamantes a cada uno (clic derecho) | +6 corazones por regalo (20, 17 y 17) |
| Granjero, recolector y guardia sobre un campo de trigo maduro, con manzanas y huesos tirados | Cada uno con su herramienta y su ropa (sombrero de paja y peto; malla, casco y espada) |
| Un minuto de trabajo | El recolector deja las 5 manzanas y los 3 huesos en el cofre; la granjera lleva 13 de trigo y 19 semillas y va replantando |
| «Sígueme» al guardia y alejarse 30 bloques | Lo sigue a 8 bloques |
| Un zombi de noche junto al guardia | Derrotado |
| Despedir a la recolectora | Desaparece del mundo y de la app |

**Mini Liga de CobbleCari** (`tools/cobblemon_qa.py`, rol LG, 2026-12-02)

Servidor COBBLEVERSE con rctmod 0.19.2 y rctapi 0.16.2, y cliente real. El combate lo juega un piloto automático
(`QaAutoBattle`: usa el movimiento más potente).

| Paso | Resultado |
|---|---|
| Arrancar el servidor y `/caricraft liga recargar` | 48 entrenadores cargados de `trainers.json`, sin avisos |
| Sin rctapi en el servidor | La pestaña Liga no sale; el log dice que la liga queda desactivada y el resto del mod funciona |
| Equipo con Alakazam 40, Gengar 40, Arcanine 40, Gyarados 40, Charmeleon 30 y Charizard 50; level cap de RCT 25 | Bronce abierta. Alakazam, Arcanine, Gyarados y Charmeleon valen (combatirían al 20). Gengar no (su etapa existe desde el 25) y Charizard tampoco (desde el 36) |
| Retar a «Hugo, el karateka» | «¡Empieza el combate!»; Alakazam sale al Nv. 20 contra Machop, Riolu y Mankey, que van al nivel máximo de la categoría |
| Ganar el combate (3 turnos) | +25 Carins y ₽2.000; 7 puntos (3 + 4 Pokémon en pie); Hugo sale como vencido; puesto 1.º |
| Equipo real después del combate | Idéntico: mismos niveles y sin experiencia ganada |
| `/caricraft liga semana` | Sube a Plata. Premios por cobrar: 450 Carins, ₽12.000 y 3 Caramelos Raros (1.º de Bronce + ascenso a Plata) |
| Plata con level cap 25 | «Esta categoría es hasta el nivel 35 y tu level cap de COBBLEVERSE es 25…»; botones «Retar» desactivados |
| Cobrar | «Cobrado: 450 Carins, 12.000 CobbleDollars y 3 objeto(s)» |
| Ver tabla de recompensas | Las seis categorías con victoria, top 4 y ascenso |

![Pestaña Liga](img/liga_pestana.png)
![Combate de liga](img/liga_combate.png)
![Premios y bloqueo por level cap](img/liga_premios_bloqueo.png)
![Tabla de recompensas](img/liga_tabla.png)

**Libro de misiones v8** (`tools/cobblemon_qa.py`, rol Q, 2026-12-02)

Con FTB Quests 2101.1.39 y Cobblemon Quests Reloaded 2.0.2.

| Paso | Resultado |
|---|---|
| Arrancar el servidor sin libro | «Libro de misiones de Caricraft v8 instalado», sin errores de FTB Quests |
| Abrir los capítulos nuevos: Nuestra aldea, Vecinos y familia, Defensa y comercio, Energía, Máquinas, Taller y Paneles y Mini Liga | Se dibujan con sus iconos, líneas y bloqueos |
| Fundar la aldea desde la app Compañía | «¡Fundamos una aldea!» completada sola (estadística `village_founded` copiada por el espejo) con sus premios por recoger |
| Tener un cable de cobre y un panel solar | Las dos misiones de inventario de Energía se completan |
| Libro sin Oritech | No aparece el capítulo de Oritech ni ningún objeto de Oritech (lo comprueba también `QuestBookTest`) |

![Energía](img/misiones_v8_energia.png)

**Infusor mecánico: armaduras** (`tools/cobblemon_qa.py`, rol MA, 2026-12-02)

| Paso | Resultado |
|---|---|
| Peto y botas de diamante puestos | La app los ve en los huecos 38 y 36 (tipos peto y botas). Sin mecanizar: armadura 11, vida 20, velocidad 0,1 |
| 6 infusiones del peto y 4 de las botas | Opciones solo de armadura (armadura, dureza, vida, empuje, defensa contra el desafío, reflejo, durabilidad y, en las botas, velocidad) |
| Atributos con todo puesto | Armadura 13,25 (+1 del peto, +1,25 de las botas), vida 22 (+1,5 y +0,5), velocidad 0,103 (+3 %): coincide con lo elegido |
| Quitar el peto (a la barra) | Sus estadísticas desaparecen (armadura 4,25, vida 20,5); al ponérselo, vuelven |

**Banco de la aldea** (rol RC ampliado, 2026-12-02)

| Paso | Resultado |
|---|---|
| Banco declarado (atril, oro y cofre), sin banquero | Un premio del libro de 100 Carins da +100; la tesorería dice que el banco no está abierto |
| Emma pasa a banquera | «Banco abierto: … +2 % extra» |
| Mismo premio de 100 | +102 (el extra sale aparte en el historial) |

**Recolector del rancho** (`tools/cobblemon_qa.py`, rol RN **sin PastureLoot**, 2026-12-05)

Con PastureLoot no se pudo arrancar: la herramienta de seguridad de la sesión no deja ejecutar JAR descargados de terceros. La prueba se hizo solo con Cobblemon y el resto con tests.

| Paso | Resultado |
|---|---|
| Rancho con 4 Pokémon del PC (atados al abrirlo) y Recolector a 3 bloques | Se vincula solo: «Ranchos: 1/4 · Pokémon: 4», «Lleno al 0 %», «Sin PastureLoot: solo recoge del suelo». El rancho dice «Recolector en 403 -60 400» |
| Rancho a 12 bloques | «Sin Recolector»; con la llave, «Rancho elegido (sin Recolector)» y «vinculado a este Recolector (2/4)» |
| Rancho a 25 bloques con la llave | «Ese rancho está demasiado lejos: la llave vincula hasta a 16 bloques» |
| Desvincular el primero con la llave | «desvinculado: este Recolector ya no lo cogerá solo»; el HUD lo da por suelto y el Recolector se queda con 1 rancho. Se vuelve a vincular (2/4) |
| Llave sin rancho elegido | «Ranchos: 2/4 · Pokémon: 4 · Lleno al 0 %» |
| 3 diamantes en el suelo del rancho | En 3 s están en el Recolector |
| Un minuto a 3.000 bloques y vuelta | El generador de rancho pasa de 6.096 a 16.632 E: recupera el minuto parado (sin recuperar serían unos 6.800) |
| Abrirlo y una tolva debajo | Cofre grande «Recolector del rancho»; la tolva lleva los 3 diamantes a un cofre |

![Recolector del rancho en el HUD](img/recolector_rancho_hud.png)
![Rancho de Cobblemon en el HUD](img/rancho_recolector_hud.png)

**Recolector del rancho: solo lo de los Pokémon** (rol RN sin PastureLoot, 2026-12-05)

| Paso | Resultado |
|---|---|
| Trigo maduro roto y 3 diamantes tirados dentro del rancho vinculado | Tras 20 s siguen en el suelo (1 trigo, 4 semillas, los diamantes) |
| Bayas creadas justo en la posición de cada uno de los 4 Pokémon atados (como hacen Cobblemon y PastureLoot) | Las 8 están en el Recolector |
| El resto del rol (llave, HUD, un minuto fuera) | Igual que antes; el generador de rancho pasa de 8.800 a 19.400 E |

## Errores encontrados y corregidos durante la QA
1. **Teléfono borroso (alto):** en 1.21 `Screen.render` vuelve a pintar el fondo desenfocado encima. Corregido en `PhoneScreen`.
2. **Pestañas de misiones cortadas (bajo):** se quitaron los contadores y se añadió un punto rojo si hay misiones para reclamar.
3. **Nombres de apps cortados (bajo):** las etiquetas se encogen para caber.
4. **Servidor montado a mano sin `athena`/`fusion` (medio):** documentado; el script de prueba los incluye.
5. **Tarjeta del Desafío (bajo):** el título se cortaba y los indicadores de nivel se montaban sobre el texto en negrita. Corregido.
6. **Mercado (bajo):** el texto de stock quedaba tapado por el botón Comprar. Corregido.
7. **CobbleCentro: barra lateral congelada (medio):** los recortes anidados de las tarjetas dejaban activo el recorte de pantalla de un fotograma a otro, y fuera del contenido se veía siempre el primer fotograma (la pestaña activa no cambiaba). Corregido con recortes anidados de `GuiGraphics`.
8. **Cliente de QA en inglés (bajo):** el índice de recursos de Loom se llama `1.21.1-17`; con `17` no se cargaba ningún idioma salvo el inglés del JAR. Corregido en `tools/cobblemon_qa.py`.
9. **Suerte (bajo):** porcentajes como «7,0 %», cantidades sin separador de miles en los avisos («₽1000») y botón «¡Genial!» también al fallar. Corregido («7 %», «₽1.000», «Vale»).
10. **Capas de animación (bajo):** con la animación encima se podía pulsar lo de debajo. Ahora la capa absorbe los clics salvo su botón.
11. **Cofres del desafío en mundo plano (medio):** la comprobación de «por encima del nivel del mar» descartaba todos los sitios en mundos planos. Se quitó (los líquidos ya se comprueban). El servidor registra ahora por qué no encuentra sitio.
12. **Cofres lejanos (medio):** mirar el cofre cada segundo habría cargado su chunk aunque no hubiera nadie cerca. Ahora solo se mira si la zona ya está cargada.
13. **Etiquetas del inicio pegadas (bajo):** con 4 columnas, «Misiones», «Cartera» y «Mercado» se tocaban. Ahora dejan margen y algunas apps usan un nombre corto.
14. **Teléfono sin datos con Cobbleverse (alto):** `PokemonSpecies.getByName("cobblemon:pidgey")` lanza una excepción (espera el nombre sin `cobblemon:`), y eso tumbaba el snapshot entero del CariPhone. Corregido: los nombres se normalizan, y si una parte CobbleCari falla se oculta solo esa parte (o la pestaña), nunca el teléfono.
15. **Textos cortados en el CobbleCentro (bajo):** la descripción de la curación, los objetivos largos de la caza, las etiquetas de la Pokédex del dúo y los tipos de los destinos. Ahora se reparten en dos líneas o se encogen.
16. **Jefe con el doble de vida (medio):** el refuerzo de vida por nivel del equipo del desafío se sumaba a la del jefe (317 en vez de 144 el primero). Ahora la vida final es la de la tabla.
17. **Tarjeta del evento (bajo):** el progreso y los premios se pisaban; «1 días». Corregido, y los trofeos van antes que las medallas en la Vitrina.
18. **Jefe zombi bebé o araña con jinete (bajo):** se crean sin la aparición aleatoria de Minecraft; el equipo lo pone el desafío.
19. **Textos de la pestaña Mejoras pisados (bajo):** al añadir el Taller se reutilizaron dos claves de texto de la pestaña Mejoras (CobbleDollars). Restauradas; el Taller usa las suyas.

20. **Tareas de Pokémon destruidas (alto):** el libro usaba el tipo `cobblemon_quests:cobblemon_task`, pero Cobblemon Quests Reloaded lo registra como `cobblemon_tasks:cobblemon_task`. FTB Quests las convertía en tareas vacías y, al guardar, perdía sus datos. Corregido; además, el libro ya no se instala si falta Cobblemon Quests.
21. **Libro «editado» sin tocarlo (medio):** FTB Quests reescribe el libro con su formato al guardar, así que la huella del texto dejaba de coincidir y no se habría actualizado nunca solo. Ahora se compara el contenido (`QuestBookFingerprint`).
22. **Cobblemon Quests «no instalado» (bajo):** su id de mod es `cobblemon_quests-reloaded`. Corregido.
23. **Objeto inexistente (bajo):** `cobblemon:poke_puff` tiene traducción pero no existe en Cobblemon 1.8.4. Misión quitada.
24. **Misión imposible (bajo):** la llave de desafío sale de los generadores de las cámaras, que en Cobbleverse no sacan mobs. Sustituida por un mapa.
25. **PokeNav inexistente (bajo):** `cobblenav:pokenav_item` solo es una clave de traducción; el objeto fabricable es `cobblenav:pokenav_item_base`. Corregido, y ahora cada objeto de mod se comprueba contra los datos (recetas, botines, etiquetas) y no solo contra las traducciones.
26. **Todas las especies con el mismo icono (bajo):** Cobblemon Quests muestra una Poké Ball en las tareas de especie. Cada misión de especie lleva ahora el icono de su tipo principal.

27. **Tienda Élite: textos cortados (bajo):** la cuenta atrás de la cabecera, las pestañas («Recu…», «Espe…»), los nombres largos y el límite semanal. Pestañas con nombres cortos (Granel, Raros), nombre a todo el ancho y límite en su propia línea.
28. **Papelera invisible al entrar (medio):** el hueco depende de los datos del CariPhone, que no siempre llegaban al entrar en el servidor si no se abría el móvil. Ahora el cliente los pide al entrar y al abrir el inventario.
29. **Recuperar dejaba fracciones (bajo):** tirar 64 de Netherrack (medio Carin) y recuperarlo dejaba el medio Carin pendiente y contando para el tope. Ahora deshacer revierte exactamente la venta.
30. **Aviso de venta tapado (bajo):** en la barra de acción quedaba debajo del inventario. Ahora se dibuja encima del inventario, del cofre o de la mochila durante unos segundos.
31. **Compañeros que no guardaban en el cofre (alto):** Minecraft solo comprueba si una tarea puede empezar en ticks alternos según la entidad; la condición «cada 20 ticks» podía no coincidir nunca. Ahora cada tarea lleva su propio contador. Lo mismo hacía que el «Sígueme» se quedara atrás.
32. **Emojis invisibles (bajo):** los textos de bodas, bebés y CariChat usaban emojis (💍, 👶, 🎉…) que la fuente de Minecraft no tiene y salían como «ő». Cambiados por símbolos que sí tiene (♥, ✿, ★).
33. **Bocadillo encima de las pestañas (bajo):** en la pantalla del compañero, lo que contesta tapaba las pestañas y la tilde del nombre. Ahora sale sobre su cabeza, en su panel.
34. **Textos cortados en la app Aldea (bajo):** «Resu…», «Impu…» y las filas de oficios. Pestañas con nombres cortos (Inicio, Tasas, Banco, Oficios).
35. **Mejoras, llave y kits sin efecto (alto):** con algo en la mano, Minecraft prueba antes la acción del bloque sin objeto; la máquina o el cable mostraban su información y el objeto no llegaba a usarse. Ahora con algo en la mano manda el objeto y la información sale con la mano vacía.
36. **Resonador sin vibraciones en el QA (nota):** `/setblock` no produce vibraciones en Minecraft (sí poner o romper bloques a mano, pasos, puertas…). El guion pone los bloques con la mano.
37. **Mini Liga: combates rechazados (alto):** rctapi no acepta un rival unido a su entidad «dummy» («is not attached to an entity»). Ahora el rival se une a un marcador invisible delante del jugador, que se quita al acabar; los que queden huérfanos se borran al cargarse.
38. **Mini Liga apagada con rctmod (alto):** la IA «cbl» ya estaba registrada por RCT y registrarla otra vez fallaba. Ahora se tolera.
39. **Mini Liga, textos (bajo):** el aviso de bloqueo enseñaba la clave sin traducir, «Cobrado» contaba líneas en vez de objetos y la lista de Pokémon del rival se metía debajo del botón.

## Pendiente (priorizado)
1. **Medio:** probar captura, evolución y combate con un cliente COBBLEVERSE completo.
2. **Medio:** comprobar en COBBLEVERSE si los mobs del desafío dañan a los Pokémon sacados, y que los sacos de dormir de Comforts también quedan bloqueados en la noche de desafío.
3. **Bajo:** el bloqueo de dormir con una cama real no lo cubre el guion automático (lógica cubierta por tests).
4. **Bajo:** bloques colocados por el jugador cuentan al volver a picarlos (afecta a "Leñador" y "Mineros de élite"). Posible mejora: ignorar bloques colocados por jugadores.
5. **Bajo:** fabricar y descomponer (lingotes ↔ bloque) cuenta para "Artesano" (40 Carins, una vez).
6. **Bajo:** fabricar y picar no los cubre el guion automático (sí los tests del núcleo).
7. **Medio:** pasar el rol `RN` con PastureLoot (lo añade solo `tools/cobblemon_qa.py`) para ver el botín de ausencia y el aviso en partida. Las cuentas están cubiertas por `RanchCollectorTest` y la API de PastureLoot comprobada con `javap`.
