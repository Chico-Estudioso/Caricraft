# Caricraft & Compañía

Compañeros propios para la aldea del dúo, al estilo de Minecraft Comes Alive pero **sin tocar a ningún aldeano**: ni los de Minecraft ni los de Cobblemon o Cobbleverse se sustituyen. Son una entidad nueva (`caricraft:companion`) con nombre, aspecto, oficio y confianza, y se manejan desde la app **Compañía** del CariPhone (gratuita, sección «Dúo»).

El código es nuestro (no se ha copiado nada de MCA, que es GPL-3.0) y las skins también: se pintan en el cliente a partir de la semilla de cada compañero, sin imágenes de terceros.

![App Compañía](img/compania_app.png)

## Cómo empezar
1. **Fundar la aldea**: en la app, «Fundar la aldea aquí». El centro es donde estás y el radio, 48 bloques (`company.villageRadius`). «Mover la aldea aquí» la cambia de sitio (y hay que volver a elegir el cofre).
2. **Elegir el cofre**: clic derecho con el CariPhone en un cofre o barril de la aldea. Ahí dejarán los compañeros lo que consigan.
3. **Contratar**: «Contratar compañero». El primero cuesta 150 Carins y cada uno 50 más que el anterior (`hireCost`, `hireCostStep`); como mucho 8 por dúo (`maxCompanions`). Aparece a tu lado con un nombre y un aspecto al azar.

## Confianza (corazones)
Cada compañero tiene corazones con el dúo, de -50 a 100:

| Corazones | Trato |
|---|---|
| Menos de 0 | Enfadado |
| 0-9 | Desconocido (llega con 5) |
| 10-29 | Conocido |
| 30-59 | Amigo |
| 60 o más | Gran amigo |

- **Hablar** (botón de la app): +3 corazones la primera vez al día de cada jugador. Contesta con una frase según la confianza.
- **Regalar**: clic derecho sobre él con el objeto en la mano. Gemas (diamante, esmeralda, amatista) dan más; luego tarta, oro, flores y comida según lo que alimenta. Hasta 6 corazones por regalo y 3 regalos que cuenten por jugador y día.
- **Caer herido** quita 5 corazones.
- Clic derecho con la mano vacía (o con el CariPhone) abre su ficha en el móvil.

## Oficios

![Granjera con sombrero de paja junto al trigo y guardia con malla y espada](img/compania_trabajando.png)
Hacen falta **10 corazones** (`jobHearts`) para darle un oficio. Trabajan dentro de la aldea y llevan lo que consiguen al cofre:

| Oficio | Qué hace |
|---|---|
| Granjero | Cosecha los cultivos maduros (trigo, zanahorias, patatas, remolachas…), los vuelve a plantar y guarda la cosecha |
| Leñador | Tala **árboles de verdad** (troncos sobre tierra con hojas naturales; nunca una casa de madera), replanta un brote y guarda la madera |
| Recolector | Recoge los objetos tirados por la aldea (por ejemplo, lo que sueltan los Pokémon de los ranchos) y los guarda |
| Pescador | Pesca en el agua de la aldea con la tabla de pesca de Minecraft |
| Guardia | Ataca a los monstruos que entren en la aldea (también en las noches de desafío). Lleva espada y casco de hierro |

- Llevan su herramienta en la mano según el oficio; no se suelta ni se gasta.
- Si no hay cofre o está lleno, se quedan con lo que llevan (9 huecos).
- **Sígueme / Quédate**: te acompañan a donde vayas (si te alejas mucho, aparecen a tu lado) y luego vuelven a la aldea.

## Seguridad y reglas
- Los jugadores no les pueden hacer daño. Los monstruos sí: si caen, sueltan lo que llevaban, pierden corazones y **vuelven a la aldea a los 10 minutos** (`recoverMinutes`) cuando hay alguien cerca.
- No desaparecen solos ni se van de la aldea por su cuenta.
- Despedir a un compañero (botón «Despedir» dos veces) lo quita del mundo; lo que llevaba cae al suelo.
- Todo lo decide el servidor: la aldea, el cofre, los corazones y los oficios están en el estado del dúo (se guardan con el mundo).

## Configuración (`config/caricraft.json`, bloque `company`)
| Clave | Por defecto | Qué hace |
|---|---|---|
| `enabled` | `true` | Activa la app y los compañeros |
| `hireCost` / `hireCostStep` | 150 / 50 | Precio del primer compañero y lo que sube cada uno |
| `maxCompanions` | 8 | Compañeros por dúo |
| `villageRadius` | 48 | Radio de la aldea |
| `startHearts` / `jobHearts` | 5 / 10 | Corazones al llegar y para tener oficio |
| `talkHearts` | 3 | Corazones por hablar (una vez al día por jugador) |
| `giftMaxHearts` / `giftsPerDay` | 6 / 3 | Regalos |
| `injuryHearts` / `recoverMinutes` | 5 / 10 | Al caer herido |

## Código
- `core/company`: `CompanyService` (reglas), `CompanyState`, `Companion`, `Village`, `Profession` y `Look` (aspecto a partir de la semilla). Java puro con tests (`CompanyServiceTest`).
- `entity/CompanionEntity` y `CompanionGoals`: la entidad y su IA (seguir, trabajar, guardar en el cofre, volver a la aldea, defender).
- `server/company/CompanyManager`: une entidades y fichas (al cargar, cada 5 s), contratar, despedir, regalos, heridas y la vista de la app.
- `client/company`: `CompanionSkins` (pinta la skin de 64×64 por capas: piel, pelo, cara, ropa de oficio, sombreros) y `CompanionRenderer` (modelo de jugador, fino para las compañeras, con armadura).
- `client/phone/CompanyPages`: la app. Acciones `COMPANY_*` y `PhoneSnapshot.CompanyView` (protocolo de red 21).
