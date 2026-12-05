package com.chicoestudioso.caricraft.server.ranch;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;

import java.util.function.ToIntFunction;

/**
 * Lo que el Recolector del rancho necesita saber de los ranchos (bloques redil de Cobblemon). Lo pone el adaptador
 * opcional de Cobblemon; sin Cobblemon es {@code null} y el Recolector no vincula nada.
 */
public interface RanchPastures {
    /** Si ese bloque con datos es un rancho. */
    boolean isPasture(BlockEntity be);

    /** El bloque de abajo del rancho (el que guarda los datos) si se ha tocado cualquiera de sus dos partes; si no, {@code null}. */
    BlockPos pastureAt(ServerLevel level, BlockPos clicked);

    /** Pokémon atados al rancho. */
    int pokemon(BlockEntity pasture);

    /** Zona por la que se mueven sus Pokémon (donde caen sus objetos). */
    AABB area(BlockEntity pasture);

    /**
     * Botín de {@code ticks} de ausencia: por cada Pokémon sano, las tiradas que le tocan al ritmo de {@code loot} y con su
     * amistad, de su tabla de botín (la del sitio donde aparece, si tiene una propia). Cada objeto que sale se ofrece a
     * {@code sink}, que devuelve cuántos ha guardado; en cuanto no cabe entero (Recolector lleno), se para. Devuelve
     * cuántos objetos se han guardado en total.
     */
    int catchUp(ServerLevel level, BlockEntity pasture, long ticks, PastureLootBridge.Settings loot, double multiplier,
                RandomSource random, ToIntFunction<ItemStack> sink);

    static RanchPastures get() {
        return Instance.pastures;
    }

    static void set(RanchPastures pastures) {
        Instance.pastures = pastures;
    }

    final class Instance {
        private static RanchPastures pastures;

        private Instance() {
        }
    }
}
