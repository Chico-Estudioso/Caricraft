# Copias de seguridad del guardado

Caricraft guarda su estado en la carpeta `data` del mundo:

| Archivo | Qué guarda |
|---|---|
| `caricraft.dat` | Dúos, Carins e historial, apps, misiones, crónicas, Desafío, CobbleCari, Compañía y aldea, club, Caritech y el contenido de los CariBox |
| `caricraft_wonder.dat` | Bolsa del intercambio prodigioso |
| `caricraft_expeditions.dat` | Pokémon que están de expedición |

El mod hace **copias automáticas** de esos tres archivos en `<mundo>/caricraft_backups/<fecha>/`:
- una cada 30 minutos;
- otra al cerrar el servidor.

Se conservan las **24 más recientes** y las más antiguas se borran solas. Cada copia tiene el mismo formato que los archivos originales.

La copia no da tirones: el estado se copia en memoria en el hilo del servidor (un momento) y se escribe en disco en otro hilo. Cada archivo se escribe primero como `.tmp`, así que una copia cortada a medias no se confunde con una buena.

## Comandos (operador, nivel 3)
| Comando | Qué hace |
|---|---|
| `/caricraft copia` | Hace una copia ahora y dice en qué carpeta. |
| `/caricraft copia lista` | Lista las copias, la más reciente primero. |

## Volver a una copia
Restaurar no se hace con el servidor encendido: el estado en memoria pisaría la copia al guardar.

1. Para el servidor.
2. Guarda aparte los `.dat` actuales de `<mundo>/data` por si acaso.
3. Copia los `.dat` de la carpeta elegida (`<mundo>/caricraft_backups/<fecha>/`) a `<mundo>/data`, sustituyendo los que haya.
4. Arranca el servidor.

Lo que se recupera es solo el estado de Caricraft. Los bloques, cofres e inventarios del mundo no cambian: un objeto comprado después de la copia no desaparece, pero los Carins vuelven al saldo de la copia.

## Configuración (`config/caricraft.json`)
```json
"backups": {
  "enabled": true,
  "intervalMinutes": 30,
  "keep": 24
}
```
- `intervalMinutes`: entre 5 y 1440.
- `keep`: entre 1 y 500.

Cada copia ocupa lo mismo que los tres archivos de `data` juntos: mira su tamaño para saber cuánto ocuparán las 24. En el mundo de pruebas (un jugador, aldea recién fundada) son unos 7 KB por copia. Con meses de partida crecen sobre todo el historial, las crónicas y los CariBox.
