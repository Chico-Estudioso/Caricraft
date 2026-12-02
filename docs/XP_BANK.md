# Banco XP

App de serie del CariPhone (sección Día a día) para **guardar experiencia y sacarla cuando haga falta**, por ejemplo antes de encantar o de usar el Infusor.

## Cómo funciona
- El banco es **del dúo**: lo que guarda uno lo puede sacar el otro.
- Se cuenta en **puntos de experiencia**, no en niveles, así que **no se pierde nada**:
  - en Minecraft, los niveles altos cuestan muchos más puntos que los bajos;
  - guardar 50 niveles y sacarlos empezando desde 0 te devuelve al nivel 50 exacto.
- La tarjeta enseña lo guardado en niveles (contando desde 0) y en puntos.

## Botones
| Guardar | Qué hace |
|---|---|
| 1 nivel | Baja un nivel. Si tienes la barra a medias, guarda lo que llevas de la barra. |
| 10 niveles | Baja diez niveles (igual que el anterior, diez veces). |
| Todo | Guarda toda tu experiencia. |

| Sacar | Qué hace |
|---|---|
| 1 nivel | Te sube al nivel siguiente (si hay puntos de sobra). |
| 10 niveles | Te sube diez niveles. |
| Hasta 30 | Te deja en el nivel 30, lo que pide la mesa de encantamientos para lo mejor. Si ya tienes 30 o más, no hace nada. |
| Todo | Te da todo lo que hay en el banco. |

Si no hay puntos suficientes, saca lo que haya. Debajo de los botones se ve cuántos puntos hacen falta para llegar al 30 y si hay bastantes.

## Dúo
- Al formar un dúo se juntan los dos bancos.
- Al separarse, quien se va se lleva la mitad (hacia abajo).

## Seguridad
El servidor es quien quita y da la experiencia: el teléfono solo pide «guardar 1 nivel» o «sacar hasta 30». Las cuentas usan las mismas fórmulas que el juego (`core/xp/XpMath`) y están probadas en `XpBankTest`.

## Configuración (`config/caricraft.json`, bloque `xpBank`)
```json
"xpBank": {
  "enabled": true,
  "maxPoints": 2000000000
}
```
- `enabled`: quita la app para todo el servidor.
- `maxPoints`: lo más que cabe en el banco de un dúo (por defecto, unos 2.000 millones de puntos).

## Código
- `core/xp/XpMath`: puntos de cada nivel y nivel de unos puntos.
- `core/xp/XpBank`: lo guardado y cuánto guardar o sacar con cada botón.
- `server/xp/XpBankManager`: quita y da la experiencia al jugador.
- `client/phone/XpBankPages`: la app.
