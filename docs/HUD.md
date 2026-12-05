# HUD de bloques

Panel propio de Caricraft, al estilo de Jade o WAILA, que sale **arriba en el centro** al mirar un bloque. No hace falta ningún otro mod.

## Qué enseña
- **El bloque**: icono, nombre y, debajo y en azul, **el mod del que viene**. Si hay barras de jefe, el panel baja para no taparlas.
- **Cultivos** (trigo, zanahorias, patatas, remolacha, tallos de calabaza y sandía, verrugas del Nether, cacao, bayas dulces, planta jarra y los cultivos de otros mods que funcionan igual):
  - lo que llevan crecido, en porcentaje;
  - «Listo para cosechar» cuando están maduros;
  - la caña, el cactus, el bambú o las algas no salen, porque su «edad» no dice cuánto les falta.
- **Energía** (Team Reborn Energy):

| Bloque | Qué sale |
|---|---|
| Generadores de Caritech | Lo que **generan ahora** (E/t) y la energía guardada (barra dorada). |
| Baterías | Energía guardada (barra turquesa), si **se están cargando o descargando** (E/t) y su entrada y salida máxima. |
| Cables | **La energía que pasa por la red ahora** (media de los últimos ticks), sobre lo que aguanta el cable más flojo, y cuántos cables tiene la red. |
| Máquinas de Caritech | Energía guardada (barra azul) y si se están cargando o gastando (E/t). |
| Hornos de Caritech | Como las máquinas; en modo generador, como un generador. Debajo, una línea con lo que hacen (con combustible, fábrica con sus carriles o generador). |
| Máquinas de otros mods con energía (Oritech, Tech Reborn…) | Energía guardada (barra roja) y si se cargan o gastan. |
| Recolector del rancho | Ranchos vinculados y sus Pokémon, lo lleno que está (barra; en rojo si está lleno) y lo que guardó la última vez sin vosotros. No dice qué objetos tiene. |
| Ranchos de Cobblemon | Sus Pokémon y a qué Recolector del rancho van. |

Lo que entra o sale por tick se calcula comparando dos lecturas, así que aparece **un momento después** de empezar a mirar el bloque.

**Detalle de la máquina** (en azul claro, debajo de la energía): lo que el servidor sabe y ayuda a colocarla bien.
- Aerogenerador: su altura, el rendimiento por altura, **la altura a partir de la cual ya no rinde más** (Y 200, menos con módulos de eficiencia) y lo despejado que está.
- Resonador de sculk: vibraciones recogidas y su radio (más con módulos de alcance).
- Rancho de CobbleCari: Pokémon cerca (y cuántos eléctricos), el radio y cuántos cuentan como mucho.
- Molino de la Compañía: molineros trabajando.
- Hornos de Caritech: modo y carriles en uso.

## Qué no enseña (a propósito)
- **El contenido de cofres, barriles u otros inventarios**: solo su nombre.
- **Nada de entidades**: ni Pokémon (ni sus IVs ni sus datos) ni mobs ni compañeros.
- No sale con el CariPhone ni otra pantalla abierta, con la interfaz oculta (F1) ni con la pantalla de depuración (F3).

## Encender y apagar
- **CariPhone → Ajustes → HUD de bloques**: botón Encendido/Apagado.
- Es personal: cada jugador decide, y se guarda en el servidor (se mantiene al reconectar).
- Viene encendido.

## Cómo funciona (servidor con autoridad)
- El nombre, el mod y los cultivos los saca el cliente de lo que ya ve.
- La energía la cuenta el servidor:
  - el cliente pregunta por el bloque que mira cada 5 ticks, y solo si es una máquina o un cable;
  - el servidor comprueba que el jugador tenga el HUD encendido, que el bloque esté a menos de `maxDistance` bloques y cargado, y que no pregunte más de una vez cada `minProbeTicks` ticks;
  - responde solo con números de energía; nunca con objetos.
- Los cables guardan la media de lo que mueve su red cada tick (se suaviza para que no baile y vuelve a 0 en cuanto deja de pasar energía).

## Configuración (`config/caricraft.json`, bloque `hud`)
```json
"hud": {
  "enabled": true,
  "maxDistance": 12,
  "minProbeTicks": 2
}
```

| Clave | Por defecto | Qué hace |
|---|---|---|
| `enabled` | `true` | Con `false`, el HUD no sale a nadie y desaparece de Ajustes. |
| `maxDistance` | `12` | Distancia máxima (2-64 bloques) a la que el servidor cuenta la energía. |
| `minProbeTicks` | `2` | Ticks mínimos (1-40) entre dos preguntas de un mismo jugador. |

## Red
- Protocolo 38.
- C2S `caricraft:hud_probe`: posición y cara que se mira.
- S2C `caricraft:hud_info`: tipo (generador, batería, máquina, cable u otro), energía guardada y capacidad, lo que genera o pasa por tick, el máximo, lo que entra o sale por tick, los cables de la red y el detalle de la máquina (una clave de traducción y hasta 8 valores, nunca objetos).
- S2C `caricraft:hud_state`: si el HUD está encendido (al entrar y al cambiarlo).
