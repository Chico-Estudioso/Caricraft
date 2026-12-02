# Roadmap

Versión actual: **0.9.0** (2026-12-02). Todo lo planeado para el servidor Caricraft 2 está hecho y probado en partidas automáticas con COBBLEVERSE real. Falta lo que solo da el juego de verdad: una temporada de dos jugadores para ajustar el equilibrio y confirmar que nada se pierde ni se rompe con el tiempo. Eso es lo que separa la 0.9 de la 1.0.

## Hecho

### Base (0.1.0)
| Hito | Estado |
|---|---|
| M0 Investigación del modpack, APIs, licencias y riesgos (`docs/ENVIRONMENT_AUDIT.md`, `RISK_REGISTER.md`) | ✅ |
| M1 Base Fabric: Gradle/Loom, registros, red, configuración e ítem CariPhone | ✅ |
| M2 CariPhone: interfaz, navegación, temas y snapshots del servidor | ✅ |
| M3 Carins: monedero, historial, persistencia y anti-duplicados | ✅ |
| M4 Tienda: apps, mejoras y cosméticos | ✅ |
| M5 Misiones individuales y cooperativas, ampliables por JSON | ✅ |
| M6 Dúo y crónicas compartidas | ✅ |
| M7 Apps de contenido: exploración, estadísticas, CariLens, CariCamp, Mercado y Desafío Dúo | ✅ |
| M8 Adaptador opcional de Cobblemon 1.8.4 | ✅ |
| M9 QA y equilibrio inicial (`docs/QA_REPORT.md`, `docs/BALANCE_REPORT.md`) | ✅ |
| M10 Versión instalable 0.1.0 | ✅ |

### Hasta la 0.9.0
| Bloque | Qué trae | Documentación |
|---|---|---|
| CariPhone 2 | Secciones, avisos, consejos, historial de navegación, teléfono personal e indestructible | `PHONE_AND_APPS.md` |
| Rutina y comodidades | Racha diaria, eventos semanales, medallas, ordenar inventario, papelera y limpieza del suelo | `ROUTINE.md`, `SORT.md`, `TRASH.md`, `CLEANER.md` |
| Economía 2 | Hucha, Tienda Élite y cambio de monedas | `ECONOMY.md`, `ELITE_SHOP.md` |
| Viajes y dúo | TP Dúo, CariBox y álbum sin límite | `TPDUO.md`, `CARIBOX.md`, `CARILENS.md` |
| Desafío Dúo 2 | Niveles, categorías por dimensión, escuadrones, cofres, jefes, Pokémon aliados y pases | `CHALLENGE.md` |
| CobbleCari | CobbleCentro con modelos 3D, regalos, intercambio prodigioso, tienda en ₽, caza, expediciones, Pokédex del dúo, suerte, paneles destacados y Mini Liga semanal | `COBBLEVERSE.md`, `LEAGUE_TRAINERS.md` |
| Caricraft & Compañía | Vecinos con personalidad, CariChat, familia, aldea con alcalde, oficios, construcciones, defensa, comercio, banco (+2 %) y **casino con club de entrenadores** | `COMPANY.md`, `CLUB.md` |
| Caritech | Energía común (Team Reborn Energy), generadores, máquinas, Infusor mecánico (herramientas y armaduras) y **Caritech 4**: Gigaconstructor, gadgets y portabaterías | `CARITECH.md` |
| Taller | Infusor de encantamientos y Desencantador | `WORKSHOP.md` |
| Libro de misiones v8 | 77 capítulos y 1.493 misiones para FTB Quests (78 con Oritech) | `QUESTS.md` |

## Hacia la 1.0.0
Lo que falta para llamarla 1.0, por orden:
1. **Temporada real en dúo** (2-3 semanas en el servidor Caricraft 2) con dos jugadores de verdad: anotar lo que se rompe, lo que aburre y lo que da demasiados Carins.
2. **Equilibrio de la economía** con esos datos. Hoy hay muchas fuentes de Carins: misiones, desafío, liga, acuñadoras, club, banco, comprador de la aldea… Hace falta ver cuánto entra y cuánto sale de verdad. Una herramienta de administrador que resuma el historial del dúo por motivo lo haría fácil, sin telemetría.
3. **Libro de misiones v9** con lo último: Gigaconstructor y gadgets, casino y club, armaduras mecanizadas y banco.
4. **Copias de seguridad del guardado**: rotar varias copias del estado de Caricraft al guardar el mundo y añadir una prueba de carga de mundos antiguos de cada versión.
5. **QA con dos clientes** de lo nuevo (casino y gadgets con dos jugadores a la vez, protecciones con un mod de terreno instalado).
6. **Congelar la compatibilidad** a partir de la 1.0: protocolo y formato de guardado solo cambian con migración y nota en el changelog.

## Ideas para después de la 1.0
- **Snapshot por partes**: el CariPhone manda ahora todo el estado en cada acción; mandar solo la app abierta ahorraría red con muchas apps.
- **Club 2**: torneos semanales entre clubes, rachas y trofeos del club, y que los entrenadores usen objetos y habilidades en los combates.
- **Gadgets 2**: plantillas compartidas entre el dúo (una «biblioteca de planos» en la app) y deshacer varias obras atrás.
- **Buscador en las listas largas** del CariPhone (especies del club, mercado, Pokédex).
- **Más idiomas** además de español e inglés.
- **Release pública** (Modrinth o CurseForge), si algún día se quiere compartir fuera del servidor privado.
