# Compatibilidad y licencias

## Matriz de compatibilidad
| Entorno | Estado |
|---|---|
| Minecraft 1.21.1 + Fabric Loader 0.19.5 + Fabric API 0.116.18 (servidor dedicado + 2 clientes) | **Probado** |
| COBBLEVERSE 1.8.0 servidor (251 mods, Java 21) | **Probado** (arranque, integración Cobblemon activa, comandos, Desafío Dúo con MobsBeGone) |
| COBBLEVERSE 1.8.0 cliente completo | Sin probar |
| Eventos de Cobblemon con jugador real (captura, evolución, combate) | Sin probar |
| Sin Cobblemon | **Probado** (13 misiones; las de Cobblemon se ocultan) |
| Java 25 | No soportado por COBBLEVERSE (Cobblemon exige 21) |
| FTB Quests 2101.1.39 + Cobblemon Quests Reloaded 2.0.2 (libro de misiones) | **Probado** (instalación automática, carga del libro, capítulos, premio en Carins; ver `QA_REPORT.md`) |

Solo se declara "probado" lo que aparece en `docs/QA_REPORT.md`.

## Licencias
- Cobblemon: MPL-2.0. Se compila contra su API publicada; no se incluye en el JAR.
- Fabric API: Apache-2.0.
- Team Reborn Energy 4.1.0 (Caritech): MIT. **Es lo único que va dentro del JAR de Caricraft** (jar-in-jar), con su propia licencia y metadatos; la MIT lo permite. Es la API común de energía de Fabric (Oritech, Tech Reborn).
- Radical Cobblemon Trainers (RCT, gimnasios de COBBLEVERSE): LGPL-3.0.
  - Del mod (`rctmod`) solo se leen por reflexión (`RctBridge`) el level cap y las series o campeones vencidos.
  - La Mini Liga **se compila contra su API** (`rctapi` 0.16.2-beta, `compileOnly`) y la usa si está instalada.
  - No se incluye ni se copia nada de RCT. Usar una biblioteca LGPL como dependencia externa sin modificarla es
    compatible con la licencia de Caricraft.
  - Sin RCT, el level cap no se aplica y la pestaña Liga no sale.
- PastureLoot (ranchos de COBBLEVERSE): AGPL-3.0-or-later. Opcional: el Recolector del rancho lee por reflexión (`PastureLootBridge`) su configuración y su filtro de objetos por su API pública. No se compila contra él, no se incluye ni se copia nada suyo; las tablas de botín son las de Cobblemon.
- FTB Quests, FTB Library y FTB Teams: todos los derechos reservados. Cobblemon Quests Reloaded: CC-BY-NC-4.0. Son opcionales: no se incluyen, no se compila contra ellos y no se redistribuye nada suyo. El libro de misiones (`docs/QUESTS.md`) es contenido propio que el mod escribe en `config/ftbquests/quests`.
- COBBLEVERSE: todos los derechos reservados. No se copia ni redistribuye nada del modpack.
- Caricraft Mod: privado, todos los derechos reservados salvo que el autor decida otra licencia.
- Iconos de apps: se dibujan con ítems vanilla renderizados por el propio juego; textura del CariPhone propia.
