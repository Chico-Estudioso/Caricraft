# Arquitectura

Estado: aprobada para el MVP (M1). Versiones en `docs/ENVIRONMENT_AUDIT.md`.

## Módulos (paquete `com.chicoestudioso.caricraft`)

| Paquete | Lado | Responsabilidad |
|---|---|---|
| `core` | común, **Java puro** | Modelo y reglas: grupos, Carins/ledger, catálogo de apps, tienda, misiones, crónicas, exploración, Desafío, CobbleCari (liga, paneles, suerte), Compañía, Caritech, Taller y el libro de misiones (`core/quests`). Sin clases de Minecraft → tests JUnit rápidos. |
| `config` | común | `config/caricraft.json` (precios, recompensas, límites). |
| `item` | común | Registro del ítem CariPhone y su vínculo con el dueño (`PhoneBinding`). |
| `network` | común | Payloads tipados y DTO del snapshot. |
| `server` | servidor | `SavedData`, códec NBT, manejador de acciones, constructor de snapshots, seguimiento de progreso, comandos `/carins` y `/caricraft`. `server/gadget`: lo que hacen los gadgets de Caritech 4 (obras repartidas en ticks, deshacer, protecciones y plantillas en el mundo). |
| `mixin` | común (efecto en servidor) | `ItemStack.onCraftedBy` (objetivo de fabricar), filtro de mobs del desafío y CariPhone personal (no tirar, no guardar en contenedores, no perder al morir). |
| `integration.cobblemon` | servidor | Adaptador opcional; se carga solo si Cobblemon está presente. |
| `integration.rct` | servidor | Radical Cobblemon Trainers: level cap y campeones por reflexión (`RctBridge`) y combates de la Mini Liga con rctapi (`LeagueBattles`, solo si rctapi y Cobblemon están). El servidor solo ve la interfaz `LeagueBackend`. |
| `integration.cobbledollars` | servidor | CobbleDollars por reflexión (`CobbleDollarsBridge`): saldo en ₽ para la tienda, la venta y los premios. `CobbleDollarsBankCheck` avisa si su `bank.json` es el de serie (solo esmeraldas). |
| `block`, `entity` | común | Bloques y entidades propios: Caritech (cables, baterías, generadores, máquinas), lápidas, bloques comprimidos (`CompressedBlocks`, 22 bloques × 9 niveles; las cuentas en `core/compress`, ver `docs/COMPRESSED.md`) y los compañeros de Caricraft & Compañía. |
| `core/ranch`, `server/ranch` | común / servidor | Recolector del rancho: reparto de ranchos y cuentas de ausencia (Java puro, con tests), datos por dimensión, llave inglesa, aspirado y PastureLoot por reflexión (`PastureLootBridge`). Los ranchos los aporta el adaptador de Cobblemon (`CobblemonPastures`) por la interfaz `RanchPastures` (`docs/RANCH_COLLECTOR.md`). |
| `core/club`, `server/club` | común / servidor | Casino de la aldea: club de entrenadores con combates simulados (Java puro, con tests), cartelera, cuotas y apuestas en Carins (`docs/CLUB.md`). |
| `menu` | común | Menús con huecos que no son el CariPhone: Gigaconstructor y portabaterías (Caritech 4), hornos de Caritech y la mochila de Poké Balls (`BallBagMenu`, una ventana de cofre cuyos huecos de arriba resuelve el servidor). El servidor manda; el cliente solo pinta y pulsa botones. |
| `client` (source set `client`) | cliente | Pantalla del CariPhone, temas, caché del snapshot, tecla. |

## Flujo

```
Cliente (CariPhone)                       Servidor
  abrir teléfono ──REQUEST_SNAPSHOT(app)▶ PhoneActionHandler ─▶ SnapshotBuilder (al final del tick, por partes)
  pulsar "Comprar" ─BUY_APP(id)──────▶  valida (rate limit, longitud, estado)
                                         └▶ CaricraftCore.shop.buy(...)
                                             └▶ EconomyService.debit(...) + ledger
  ◀── phone_notify("Compra realizada") ─┤
  ◀── phone_snapshot(JSON) ─────────────┘ (también al otro miembro conectado)
```

## Núcleo (`core`)

- `CaricraftState`: raíz persistente: grupos (`Party`), perfiles (`PlayerProfile`), índice jugador→grupo, `schemaVersion` (2: TP Dúo separado de CariCamp).
- `Party`: id, miembros, saldo, ledger acotado, claves de idempotencia, apps compradas, estados de misión, crónicas, biomas descubiertos, estadísticas.
- `PartyService`: invitar, aceptar, rechazar, cancelar, desvincular (con confirmación y enfriamiento). Fusión y reparto según ADR-004.
- `EconomyService`: `credit/debit` atómicos, saldo no negativo, idempotencia, ledger.
- `AppCatalog` + `ShopService`: definición de apps/cosméticos con precio, propiedad y requisitos; compra validada.
- `MissionCatalog` + `MissionService`: definiciones declarativas (JSON) y máquina de estados.
- `ProgressEvent`: evento neutral (tipo, objetivo, cantidad, jugador) que alimentan Minecraft y Cobblemon.
- `Clock`: abstracción de tiempo para tests y caducidad diaria/semanal.
- `quests`: libro de misiones para FTB Quests (ver `QUESTS.md`). Modelo del libro, escritor SNBT, ids estables, estadísticas del grupo (`QuestStats`) y premios en Carins una vez por grupo (`QuestRewardService`). El contenido vive en `quests/content`. En el servidor, `server/quests` lo instala en `config/ftbquests/quests`, copia las estadísticas `caricraft:*` y registra `/caricraft misiones`; no hay dependencia de FTB Quests.
- `PhonePolicy`: reglas del CariPhone personal. Hay uno válido por jugador según su número de serie; se retiran duplicados, ajenos y viejos, se vinculan los que no tienen dueño y se repone si falta. Lo aplica `server/phone/PhoneGuard`.

## Concurrencia

Todas las mutaciones ocurren en el hilo del servidor (Fabric lo garantiza para los payloads). Los servicios no usan hilos propios.

## Seguridad

Enum de acciones, argumentos con longitud máxima, comprobación de pertenencia al grupo, límite de 20 acciones por segundo y jugador, y comandos de administración con nivel de permiso 2.

## Rendimiento

Bioma y distancia se muestrean cada 40 ticks por jugador. Sin escaneos de chunks. Snapshots solo bajo demanda o tras acciones.

**Snapshot por partes** (protocolo 33):
- El cliente dice qué tiene abierto con `REQUEST_SNAPSHOT(arg1)`. Puede ser el id de la app, `home`, `cobblecentro` o `closed`.
- El servidor solo construye las partes pesadas de lo abierto: mercado, CobbleCari, CariLens, Élite, Taller, Compañía, Infusor mecánico, acuñadoras y club (`SnapshotBuilder.PARTS`).
- Las que no van se nombran en `PhoneSnapshot.partial`, y el cliente se queda con las que ya tenía (`PhoneSnapshot.withPrevious`).
- El primer snapshot de cada conexión va siempre entero.
- Los snapshots pedidos en un mismo tick se juntan en uno, que se construye al final del tick (`CaricraftServer.flushSnapshots`).
- En el cliente, el JSON se lee en otro hilo y solo el cambio de estado va al hilo del juego.

**Máquinas de Caritech**:
- Guardan sus vecinos de energía en la caché de bloques de Fabric (`BlockApiCache`).
- Marcan el chunk como modificado sin avisar a los comparadores vecinos: ninguna máquina da señal de comparador.

**Vista previa de los gadgets**: la forma se recalcula solo si cambia lo que se apunta o cada 5 ticks, no en cada fotograma.

**Copias de seguridad** del guardado: ver `BACKUPS.md`.
