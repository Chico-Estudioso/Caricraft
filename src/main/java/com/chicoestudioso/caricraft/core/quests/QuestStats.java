package com.chicoestudioso.caricraft.core.quests;

import com.chicoestudioso.caricraft.core.party.Party;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import java.util.function.ToLongFunction;

/**
 * Progreso del grupo que el servidor copia a estadísticas personalizadas {@code caricraft:<clave>} de
 * cada miembro. Las tareas {@code stat} del libro de FTB Quests las leen sin depender de su API. Son
 * valores absolutos (no sumas), así que copiarlos una y otra vez no duplica nada y el progreso de antes
 * de instalar el libro también cuenta.
 */
public final class QuestStats {
    public static final String NAMESPACE = "caricraft";
    /** La Tienda Élite viene de serie en este servidor (la pone {@code CaricraftCore} con la configuración). */
    public static volatile boolean eliteBuiltin;

    /** Una estadística: clave, nombre en los dos idiomas y cómo se calcula. */
    public record Stat(String key, String es, String en, ToLongFunction<Party> source) {
        public String id() {
            return NAMESPACE + ":" + key;
        }
    }

    private QuestStats() {
    }

    private static Stat of(String key, String es, String en, ToLongFunction<Party> source) {
        return new Stat(key, es, en, source);
    }

    private static Stat counter(String key, String es, String en) {
        return of(key, es, en, party -> party.stat(key));
    }

    /** Todas, salvo el nivel del desafío (que depende de la configuración y se calcula aparte). */
    public static final List<Stat> STATS = List.of(
            of("duo_linked", "Dúo vinculado", "Duo linked", party -> party.isDuo() ? 1 : 0),
            of("apps_owned", "Apps del CariPhone", "CariPhone apps", party -> party.ownedApps().size()),
            of("carins", "Carins en el monedero", "Carins in the wallet", party -> party.wallet().balance()),
            of("savings", "Carins en la hucha", "Carins in the piggy bank", party -> party.savings().balance()),
            of("savings_interest", "Intereses de la hucha", "Piggy bank interest", party -> party.savings().totalInterest()),
            of("upgrades", "Mejoras compradas", "Upgrades bought",
                    party -> party.upgradeLevels().values().stream().mapToLong(Integer::longValue).sum()),
            of("camp_set", "Campamento montado", "Camp set up", party -> party.camp() == null ? 0 : 1),
            of("biomes", "Biomas descubiertos", "Biomes discovered", party -> party.discoveredBiomes().size()),
            counter("blocks_mined", "Bloques picados", "Blocks mined"),
            counter("items_crafted", "Objetos fabricados", "Items crafted"),
            counter("distance_m", "Metros recorridos", "Metres travelled"),
            counter("mobs_defeated", "Monstruos derrotados", "Mobs defeated"),
            counter("missions_claimed", "Misiones del CariPhone", "CariPhone missions"),
            counter("photos", "Fotos de CariLens", "CariLens photos"),
            counter("travels", "Viajes del dúo", "Duo trips"),
            counter("notes", "Notas en las crónicas", "Chronicle notes"),
            counter("purchases", "Compras en la tienda", "Shop purchases"),
            counter("market_purchases", "Compras en el Mercado", "Market purchases"),
            of("elite_owned", "Tienda Élite comprada", "Elite Shop bought", party -> eliteBuiltin || party.ownedApps().contains("elite") ? 1 : 0),
            of("challenge_tier", "Categoría del desafío", "Challenge tier", party -> party.challenge().tier().ordinal() + 1),
            counter("elite_purchases", "Compras en la Tienda Élite", "Elite Shop purchases"),
            counter("elite_spent", "Carins gastados en la Tienda Élite", "Carins spent at the Elite Shop"),
            counter("challenge_nights", "Noches de desafío superadas", "Challenge nights survived"),
            counter("challenge_kills", "Mobs del desafío", "Challenge mobs defeated"),
            counter("challenge_bosses", "Jefes del desafío", "Challenge bosses defeated"),
            counter("challenge_squads", "Escuadrones derrotados", "Squads defeated"),
            counter("challenge_elites", "Élites derrotados", "Elites defeated"),
            counter("challenge_chests", "Cofres del desafío", "Challenge chests"),
            of("streak_best", "Mejor racha diaria", "Best daily streak", party -> party.routine().streakBest()),
            counter("weekly_events", "Eventos semanales", "Weekly events"),
            of("medals", "Tramos de medalla", "Medal tiers",
                    party -> party.routine().medals().values().stream().mapToLong(Integer::longValue).sum()),
            counter("mystery_gifts", "Regalos misteriosos", "Mystery gifts"),
            counter("wonder_trades", "Intercambios prodigiosos", "Wonder trades"),
            counter("pokemon_sold", "Pokémon vendidos", "Pokémon sold"),
            counter("pokemon_trained", "Niveles con el entrenador", "Trainer levels"),
            counter("pocket_heals", "Curas del Centro de bolsillo", "Pocket Center heals"),
            counter("expeditions", "Expediciones", "Expeditions"),
            counter("shiny_caught", "Variocolores del dúo", "Duo shinies"),
            counter("hunts_cleared", "Cazas del día completadas", "Daily hunts cleared"),
            of("duo_species", "Especies en la Pokédex del dúo", "Duo Pokédex species", party -> party.pokemon().species().size()),
            of("duo_legends", "Legendarios del dúo", "Duo legendaries", party -> party.pokemon().legends().size()),
            // v8: Compañía y aldea
            of("village_founded", "Aldea fundada", "Village founded", party -> party.company().village() == null ? 0 : 1),
            of("town_inaugurated", "Aldea inaugurada", "Village inaugurated", party -> party.company().town().inaugurated() ? 1 : 0),
            of("villagers", "Vecinos adultos", "Adult villagers",
                    party -> party.company().companions().stream().filter(c -> !c.child()).count()),
            of("best_hearts", "Corazones del mejor amigo", "Best friend's hearts",
                    party -> party.company().companions().stream().mapToLong(c -> c.hearts()).max().orElse(0)),
            of("marriages", "Bodas en la aldea", "Village weddings",
                    party -> party.company().companions().stream().filter(c -> c.married()).count()),
            of("village_children", "Niños nacidos en la aldea", "Children born in the village",
                    party -> party.company().companions().stream().filter(c -> c.born()).count() + party.company().babies().size()),
            of("buildings", "Construcciones de la aldea", "Village buildings", party -> party.company().town().defense.buildings.size()),
            counter("sieges_won", "Asedios ganados", "Sieges won"),
            counter("goods_bought", "Compras en los puestos", "Stall purchases"),
            counter("buyer_carins", "Carins del comprador", "Carins from the buyer"),
            counter("black_market", "Compras en el mercado negro", "Black market purchases"),
            // v8: Taller, Caritech, Desafío y CobbleCari
            counter("enchant_infusions", "Encantamientos infundidos", "Enchantments infused"),
            counter("disenchants", "Encantamientos separados", "Enchantments removed"),
            counter("mech_infusions", "Mecanizaciones", "Mechanizations"),
            counter("challenge_passes", "Pases del desafío usados", "Challenge passes used"),
            counter("banner_pulls", "Tiradas en los paneles", "Banner pulls"),
            counter("banner_featured", "Destacados conseguidos", "Featured Pokémon obtained"),
            counter("league_wins", "Victorias en la Mini Liga", "Mini League wins"),
            counter("league_podiums", "Semanas en el top 4 de la liga", "Weeks in the league top 4"),
            counter("league_promotions", "Ascensos en la liga", "League promotions"),
            // v9: Caritech 4, armaduras, casino, banco y cofre comunitario
            of("gigaconstructor", "Gigaconstructor comprado", "Gigaconstructor bought",
                    party -> party.ownedApps().contains("gigaconstructor") ? 1 : 0),
            counter("mech_armor_infusions", "Mecanizaciones de armadura", "Armour mechanizations"),
            of("bank_built", "Banco construido", "Bank built", party -> building(party, "bank")),
            of("casino_built", "Casino construido", "Casino built", party -> building(party, "casino")),
            of("club_trainers", "Entrenadores en el club", "Club trainers", party -> party.company().club().trainers().size()),
            counter("club_trainings", "Entrenamientos del club", "Club trainings"),
            counter("club_bets_won", "Apuestas ganadas en el casino", "Casino bets won"),
            counter("communal_items", "Objetos en el cofre comunitario", "Items in the communal chest"),
            counter("offline_items", "Producción sin cargar", "Unloaded production"));

    /** 1 si la aldea tiene declarada (y en pie) una construcción de ese tipo. */
    private static long building(com.chicoestudioso.caricraft.core.party.Party party, String type) {
        return party.company().town().defense.buildings.stream().anyMatch(b -> b.type().equals(type) && b.ok()) ? 1 : 0;
    }

    /** Estadística del nivel del desafío. */
    public static final Stat CHALLENGE_LEVEL = of("challenge_level", "Nivel del desafío", "Challenge level", party -> 0);

    public static List<Stat> all() {
        List<Stat> all = new java.util.ArrayList<>(STATS);
        all.add(CHALLENGE_LEVEL);
        return all;
    }

    /** Valores actuales del grupo, limitados al rango de una estadística de Minecraft. */
    public static Map<String, Integer> values(Party party, ToIntFunction<Party> challengeLevel) {
        Map<String, Integer> values = new LinkedHashMap<>();
        for (Stat stat : STATS) {
            values.put(stat.id(), clamp(stat.source().applyAsLong(party)));
        }
        values.put(CHALLENGE_LEVEL.id(), clamp(challengeLevel.applyAsInt(party)));
        return values;
    }

    static int clamp(long value) {
        return (int) Math.max(0, Math.min(Integer.MAX_VALUE, value));
    }

    /** Id de la estadística para una tarea del libro. */
    public static String id(String key) {
        return NAMESPACE + ":" + key;
    }
}
