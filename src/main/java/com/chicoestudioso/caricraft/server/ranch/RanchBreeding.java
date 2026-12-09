package com.chicoestudioso.caricraft.server.ranch;

import com.chicoestudioso.caricraft.network.RanchEggsPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Lo que la pestaña Ranchos del CobbleCentro necesita de un rancho de Cobblemon y de su crianza con Cobbreeding. Lo pone el
 * adaptador opcional de Cobblemon (sin Cobblemon es {@code null}); sin Cobbreeding solo se ven los Pokémon.
 */
public interface RanchBreeding {
    /** Si Cobbreeding está instalado y se ha podido leer. */
    boolean available();

    /** Si Cobbreeding cifra los datos de los huevos (entonces solo se enseña la especie). */
    boolean encrypted();

    /** Huecos para huevos de cada rancho. */
    int capacity();

    /** Media de los tiempos de crianza al azar, en ticks. */
    int averageTicks();

    /**
     * Lo que Cobbreeding guarda en memoria de ese rancho (sigue ahí aunque se descargue), o {@code null} si no lo ha visto
     * desde que arrancó el servidor. Los huevos son copias.
     */
    Breeding breeding(BlockPos pasture);

    /** Lo que se ve de un rancho cargado (su bloque de abajo), o {@code null} si no es un rancho. */
    Pasture pasture(BlockEntity be);

    /** Los datos de un huevo de Cobbreeding (respetando el cifrado), o {@code null} si no lo es. */
    RanchEggsPayload.Egg egg(ItemStack stack, int slot);

    /**
     * Crianza de un rancho según Cobbreeding.
     *
     * @param started  tick de juego en que empezó a contar el huevo siguiente, o -1 si no cría
     * @param required ticks que pide ese huevo
     */
    record Breeding(long started, int required, List<ItemStack> eggs) {
    }

    /**
     * Un rancho cargado.
     *
     * @param owner    quien lo puso, o {@code null}
     * @param trainers dueños de los Pokémon que tiene dentro
     * @param breeding si la crianza está activada en el redil
     * @param pair     si hay al menos una pareja que puede criar
     */
    record Pasture(UUID owner, String ownerName, List<RanchEggsPayload.Mon> mons, Set<UUID> trainers, boolean breeding, boolean pair) {
    }

    static RanchBreeding get() {
        return Instance.breeding;
    }

    static void set(RanchBreeding breeding) {
        Instance.breeding = breeding;
    }

    final class Instance {
        private static RanchBreeding breeding;

        private Instance() {
        }
    }
}
