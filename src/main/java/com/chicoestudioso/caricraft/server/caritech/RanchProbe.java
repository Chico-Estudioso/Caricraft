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
