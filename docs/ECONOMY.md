# Carins

Moneda interna sin valor real, propia de Caricraft Mod. Independiente de CobbleDollars (ver ADR-004). La pestaña opcional CobbleCari del Mercado usa CobbleDollars, no Carins (ver `COBBLEVERSE.md` y ADR-006). Su regalo misterioso puede dar Carins.

## Modelo
Saldo compartido por grupo (dúo o jugador sin vincular). Ledger con los últimos asientos (por defecto 100) visible en la app Cartera.

## Fuentes
- Recompensas de misiones (al reclamarlas).
- Descubrir un bioma nuevo con la app Exploración comprada (por defecto 5 Carins).
- Desafío Dúo: 2–6 Carins por mob derrotado durante la noche de desafío y 50 al sobrevivirla (`docs/CHALLENGE.md`).
- Racha diaria, eventos semanales y medallas (`docs/ROUTINE.md`), y jefes del desafío.
- Intereses de la **Hucha del dúo** (ver abajo).
- **Cambio de monedas** de la Tienda Élite: vender esmeraldas (8 Carins cada una) o CobbleDollars (8 Carins por ₽1.000), con un tope de 600 Carins por dúo y día para que las granjas no inflen la economía (`docs/ELITE_SHOP.md`).
- **Papelera** (`docs/TRASH.md`): la basura típica tirada en la papelera del inventario, de 0,5 a 1 Carin por 64, cada vez menos cuanto más se tira de lo mismo y con un tope de 150 Carins por dúo hasta la siguiente noche de desafío. Se puede pagar en CobbleDollars o no pagar.
- **Mercader extranjero** (app Cari & Company, `docs/COMPANY.md`): compra minerales y materiales por lotes desde el principio y **paga el precio justo** (`sellPenaltyPercent`, 0 % por defecto). Tope de 2.500 Carins por dúo y día de juego. También vende esos lotes con un 10 % de más hasta que la aldea tiene mercado y comerciante. Trata además **minerales de otros mods** (Oritech y cualquiera con las etiquetas comunes) con precio estimado; ver «Minerales de otros mods» en `docs/COMPANY.md`.
- **Mini Liga** de CobbleCari (`docs/COBBLEVERSE.md`): premio de la primera victoria contra cada entrenador, una bolsa en **cada** combate (gane o pierda) y la **zona de entrenamiento** sin clasificación (hasta 25 combates pagados al día), además de los premios del top 4 semanal.
- **Expediciones** de CobbleCari (`docs/COBBLEVERSE.md`): cada expedición trae siempre Carins al monedero del grupo (de 6 en el Paseo de 1 día de Minecraft a 70 en la Gran expedición de 7 días, ×1,25 con tipo afín), además de CobbleDollars y objetos.
- **Impuestos de la aldea** (app Aldea, `docs/COMPANY.md`): el alcalde pone un impuesto (hasta el 10–30 % según el nivel) sobre los sueldos diarios de los compañeros que trabajan, y el comerciante vende lo que sobra en el cofre de la aldea (30 Carins al día por nivel). Todo va a la tesorería (300 Carins sin banco, 2.000 por nivel con banquero) y el alcalde la recauda al monedero. Una aldea grande deja unas decenas de Carins al día.
- **Préstamos del banco** de la aldea (con banquero): hasta 250 Carins por nivel con un 10 % de comisión; la mitad de los impuestos de cada día los devuelve.
- Comandos de administración (`/carins give|take|set`).

## Sumideros
Apps del grupo, cosméticos personales, contratar compañeros de **Caricraft & Compañía** (150 Carins el primero y 50 más cada uno, `docs/COMPANY.md`) y el **Mercado** (objetos por Carins con stock diario, ver `docs/MARKET.md`).

| Artículo | Tipo | Precio por defecto |
|---|---|---|
| Crónicas | App del grupo | 250 |
| Exploración | App del grupo | 400 |
| Estadísticas | App del grupo | 200 |
| Tema Atardecer / Océano / Bosque | Cosmético personal | 150 |
| CariLens | App del grupo | 300 |
| Ampliación de álbum (×4) | Mejora del grupo | 200 cada una (solo si el servidor limita el álbum; por defecto no tiene límite) |
| TP Dúo | App del grupo | 300 |
| CariCamp | App del grupo | 400 |
| CariBox | App del grupo | 400 |
| Ampliación de CariBox (×3) | Mejora del grupo | 250 cada una |
| Hucha | App del grupo | 300 |
| Tienda Élite | App del grupo | 2.000, con todas las demás apps ya compradas (después, artículos de 100 a 11.000 por niveles del desafío; ver `docs/ELITE_SHOP.md`) |
| Centro rápido (×2) | Mejora del CobbleCentro | 300 cada una |
| Más expediciones (×2) | Mejora del CobbleCentro | 400 cada una |
| Radar variocolor (×2) | Mejora del CobbleCentro | 250 cada una |
| Entrenador personal: EV | Uso (Cobbleverse) | 20 por sesión de +12 EV en una estadística, 12 sesiones al día (límites de Cobblemon: 252 por estadística y 510 en total) |
| Entrenador personal: experiencia | Uso (Cobbleverse) | 10 + nivel del Pokémon por cada nivel, 5 niveles al día, nunca por encima del level cap de RCT |
| Viajes | Uso | 30 (campamento, CariCamp) / 50 (compañero con TP Dúo, con aceptación estilo /tpa) |
| Mercado | Objetos | 20–600 por oferta, stock diario |
| Cambio de monedas (Tienda Élite) | Esmeraldas / CobbleDollars | 15 Carins por esmeralda, 12 Carins por ₽1.000 |

Todos los precios y recompensas se pueden cambiar en `config/caricraft.json`.

## Hucha del dúo
![Hucha](img/hucha.png)

App de pago (300) en la sección Día a día del CariPhone.
- Se meten y se sacan Carins del monedero cuando se quiera (10, 50, 100, 500 o todo).
- Cada día crece un **2 %** (`savings.dailyRate`) de lo que hubo en ella **todo el día**, es decir, de su saldo más bajo ese día. Meter justo antes de medianoche no da nada hasta el día siguiente, y sacar a media tarde baja lo que se gana. Como mucho **40 Carins al día** (`dailyCap`) y hasta **100.000** dentro (`maxBalance`).
- Los intereses se quedan dentro de la hucha (crecen solos) y avisan a los dos. Si nadie se conecta en varios días, se calculan al volver (hasta 30 días).
- Al formar un dúo se juntan las huchas; al separarse, quien se va se lleva la mitad.

## Reglas
Saldo no negativo; transacciones atómicas en el hilo del servidor; ledger; idempotencia de créditos; precios siempre leídos en el servidor; no se cobra una app ya comprada.
