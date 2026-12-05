package com.chicoestudioso.caricraft.server.caritech;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Cuenta los Pokémon de los ranchos (bloques redil de Cobblemon) cerca de un generador de rancho. La pone el adaptador
 * opcional de Cobblemon; sin Cobblemon es {@code null} y el generador no genera.
 */
public interface RanchProbe {
    /** {Pokémon, de tipo eléctrico} en los ranchos a {@code radius} bloques o menos. */
    int[] count(ServerLevel level, BlockPos center, int radius);

    /** Niveles de los Pokémon de tipo eléctrico de los ranchos a {@code radius} bloques o menos (Dinamo Voltio). */
    default int[] electricLevels(ServerLevel level, BlockPos center, int radius) {
        return new int[0];
    }

    /** Guardería de la Compañía: +amistad y algo de experiencia a los Pokémon de los rediles cercanos. Devuelve cuántos. */
    default int nurse(ServerLevel level, BlockPos center, int radius) {
        return 0;
    }

    static RanchProbe get() {
        return Holder.probe;
    }

    static void set(RanchProbe probe) {
        Holder.probe = probe;
    }

    final class Holder {
        private static RanchProbe probe;

        private Holder() {
        }
    }
}
