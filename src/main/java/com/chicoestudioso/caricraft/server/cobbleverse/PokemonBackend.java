package com.chicoestudioso.caricraft.server.cobbleverse;

import com.chicoestudioso.caricraft.core.cobbleverse.PokemonPricing;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Lo que la tienda Cobbleverse necesita de Cobblemon, sin tipos de Cobblemon (la implementación está en
 * {@code integration.cobblemon} y solo se carga si el mod está instalado).
 */
public interface PokemonBackend {
    /**
     * Un Pokémon del equipo o del PC. {@code species} es el id ({@code cobblemon:pikachu}); {@code nickname} puede ir vacío.
     * {@code evs} en el orden de {@code CobbleverseService.EV_STATS} (vida, ataque, defensa, ataque especial, defensa especial y
     * velocidad). {@code slot} es el hueco del equipo o de la caja del PC. {@code pastured}: está fuera en un rancho de Cobblemon.
     */
    record PartyMon(int slot, UUID uuid, String species, String nickname, int level, boolean fainted,
                    PokemonPricing.PokemonInfo info, List<String> aspects, List<String> types, List<Integer> evs, boolean pastured) {
    }

    List<PartyMon> party(ServerPlayer player);

    boolean inBattle(ServerPlayer player);

    /** Quita el Pokémon del equipo. Devuelve un objeto con el que deshacerlo, o vacío si ya no está. */
    Optional<Object> take(ServerPlayer player, UUID pokemon);

    /** Devuelve al equipo (o al PC) un Pokémon quitado con {@link #take}. */
    void restore(ServerPlayer player, Object taken);

    /** Cajas del PC del jugador. */
    default int pcBoxCount(ServerPlayer player) {
        return 0;
    }

    /** Pokémon de una caja del PC ({@code slot} = hueco de la caja), en orden. Vacío si la caja no existe. */
    default List<PartyMon> pcBox(ServerPlayer player, int box) {
        return List.of();
    }

    /** Un Pokémon del PC del jugador, o vacío si no está ahí. */
    default Optional<PartyMon> pcMon(ServerPlayer player, UUID pokemon) {
        return Optional.empty();
    }

    /** Quita un Pokémon del PC (no si está en un rancho). Devuelve un objeto con el que deshacerlo, o vacío. */
    default Optional<Object> takeFromPc(ServerPlayer player, UUID pokemon) {
        return Optional.empty();
    }

    /** Devuelve al PC un Pokémon quitado con {@link #takeFromPc}. */
    default void restoreToPc(ServerPlayer player, Object taken) {
    }

    /**
     * Crea un Pokémon y se lo da al jugador (al PC si el equipo está lleno).
     *
     * @param moves movimientos que se le enseñan aunque no pueda aprenderlos
     * @return id de la especie entregada
     */
    String give(ServerPlayer player, String species, int level, boolean shiny, int perfectIvs, List<String> moves);

    boolean speciesExists(String species);

    /**
     * Pokémon «peculiar» del mercado negro: forma regional ({@code aspect}, p. ej. {@code alolan}), habilidad oculta, un
     * movimiento huevo y 3 IV perfectos. Se le da al jugador (o al PC).
     *
     * @return especie entregada (con su forma), o vacío si no se pudo crear
     */
    default String givePeculiar(ServerPlayer player, String species, String aspect, int level, java.util.Random random) {
        return "";
    }

    /**
     * Pokémon destacado de un panel de CobbleCari: 6 IV perfectos, 252 EV en {@code evs} y 4 en {@code third}, naturaleza,
     * habilidad oculta, {@code move} (aunque no pueda aprenderlo) en el primer hueco, mote dorado y la marca
     * {@code caricraft_featured} (para su aura de partículas).
     *
     * @return especie entregada, o vacío si no se pudo crear
     */
    default String giveFeatured(ServerPlayer player, String species, String move, String nature, List<String> evs, String third,
                                boolean shiny, int level) {
        return "";
    }

    /** Crea un Pokémon sin dárselo a nadie (se entrega con {@link #restore}). */
    Object create(String species, int level, boolean shiny, int perfectIvs, List<String> moves);

    /** Datos de un Pokémon quitado, creado o cargado. */
    PartyMon describe(Object pokemon);

    /** Guarda un Pokémon con el formato NBT de Cobblemon. */
    net.minecraft.nbt.CompoundTag save(Object pokemon, net.minecraft.core.RegistryAccess registries);

    /** Carga un Pokémon guardado con {@link #save}. */
    Object load(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.RegistryAccess registries);

    /** Especie al azar entre las implementadas que no son legendarias, singulares, ultraentes ni paradoja. */
    String randomSpecies(java.util.Random random);

    /**
     * Especies que puede dar el intercambio prodigioso: las implementadas que no son legendarias, singulares,
     * ultraentes ni paradoja, con sus tipos y su etapa evolutiva.
     */
    List<com.chicoestudioso.caricraft.core.cobbleverse.WonderPool.Candidate> wonderCandidates();

    /** IV de un Pokémon del equipo en el orden PS, Ataque, Defensa, At. esp., Def. esp., Velocidad; vacío si ya no está. */
    Optional<int[]> ivs(ServerPlayer player, UUID uuid);

    /**
     * Mejora un Pokémon del equipo: {@code iv} pone a 31 la estadística {@code value} (índice como en {@link #ivs}),
     * {@code level} lo sube al nivel {@code value} y {@code shiny} lo hace variocolor.
     *
     * @return {@code false} si el Pokémon ya no está en el equipo
     */
    boolean improve(ServerPlayer player, UUID uuid, String kind, int value);

    /**
     * Crea un Pokémon salvaje en el mundo (p. ej. el guardián de un cofre del desafío).
     *
     * @return la entidad ya añadida al mundo, o {@code null} si no se pudo
     */
    net.minecraft.world.entity.Entity spawnWild(net.minecraft.server.level.ServerLevel level, String species, int pokemonLevel,
                                                boolean shiny, double x, double y, double z);

    /** ¿Está esa entidad (un Pokémon) en mitad de un combate? */
    boolean isBattling(net.minecraft.world.entity.Entity entity);

    /** Identificador del Pokémon (no de la entidad), o {@code null} si no es un Pokémon. */
    UUID pokemonId(net.minecraft.world.entity.Entity entity);

    /** ¿Tiene el jugador ese Pokémon en su equipo o en su PC? (p. ej. porque lo acaba de capturar) */
    boolean owns(ServerPlayer player, UUID pokemonId);

    /** ¿Algún Pokémon del equipo está herido, debilitado, con un estado alterado o sin todos sus PP? */
    boolean partyNeedsHeal(ServerPlayer player);

    /** Cura el equipo entero (vida, estado y PP), como un Centro Pokémon. */
    void healParty(ServerPlayer player);

    /**
     * Da la experiencia justa para subir un nivel (como un caramelo: aprende movimientos y puede evolucionar). Cobblemon
     * avisa a los mods (RCT la bloquea en el level cap).
     *
     * @return nivel tras entrenar, o -1 si el Pokémon ya no está
     */
    int trainLevel(ServerPlayer player, UUID pokemon);

    /**
     * Suma EV a una estadística (en el orden de {@code CobbleverseService.EV_STATS}). Cobblemon aplica sus topes (252 y 510) y avisa
     * a los mods.
     *
     * @return EV sumados de verdad, o -1 si el Pokémon ya no está
     */
    int trainEv(ServerPlayer player, UUID pokemon, int stat, int amount);

    /** Administración/QA: deja a todo el equipo a media vida. */
    void hurtParty(ServerPlayer player);

    /** La captura de un Pokémon (creado, cargado o quitado) en términos del núcleo. */
    com.chicoestudioso.caricraft.core.cobbleverse.CaptureInfo captureInfo(Object pokemon);

    /**
     * Club del casino: ese Pokémon a ese nivel (tipos, estadísticas base y hasta cuatro movimientos que hacen daño de los que
     * aprende subiendo de nivel), o {@code null} si la especie no existe.
     */
    default com.chicoestudioso.caricraft.core.club.ClubMon clubMon(String species, int level) {
        return null;
    }

    /** Club del casino: especies para los rivales a ese nivel (sin legendarios y de una etapa que encaje con el nivel). */
    default List<String> clubRivals(int level) {
        return List.of();
    }
}
