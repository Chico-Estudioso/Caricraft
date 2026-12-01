package com.chicoestudioso.caricraft.integration.cobblemon;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Aura propia de los Pokémon destacados de los paneles de CobbleCari (marca {@code caricraft_featured}): chispas doradas
 * alrededor cuando están fuera de la Poké Ball cerca de algún jugador. No toca la textura del Pokémon.
 */
final class FeaturedAura {
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1.0f, 0.82f, 0.25f), 1.1f);
    private static final int EVERY = 10;
    private static int tick;

    private FeaturedAura() {
    }

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++tick % EVERY != 0) {
                return;
            }
            Set<UUID> done = new HashSet<>();
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                ServerLevel level = player.serverLevel();
                for (PokemonEntity entity : level.getEntitiesOfClass(PokemonEntity.class, player.getBoundingBox().inflate(24))) {
                    if (!done.add(entity.getUUID()) || !entity.getPokemon().getPersistentData().getBoolean("caricraft_featured")) {
                        continue;
                    }
                    double w = entity.getBbWidth() * 0.6;
                    double h = entity.getBbHeight();
                    level.sendParticles(GOLD, entity.getX(), entity.getY() + h * 0.5, entity.getZ(), 7, w, h * 0.45, w, 0.0);
                    level.sendParticles(ParticleTypes.END_ROD, entity.getX(), entity.getY() + h * 0.6, entity.getZ(), 2, w, h * 0.35, w, 0.01);
                }
            }
        });
    }
}
