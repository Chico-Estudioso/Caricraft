package com.chicoestudioso.caricraft.integration.cobblemon;

import com.chicoestudioso.caricraft.server.caritech.RanchProbe;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.block.entity.PokemonPastureBlockEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Generador de rancho de Caritech con Cobblemon: cuenta los Pokémon atados a los bloques redil cercanos (y cuántos son
 * de tipo eléctrico). Solo se carga si Cobblemon está instalado.
 */
final class CobblemonRanch implements RanchProbe {
    @Override
    public int[] count(ServerLevel level, BlockPos center, int radius) {
        int pokemon = 0;
        int electric = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius / 2, -radius), center.offset(radius, radius / 2, radius))) {
            if (!level.isLoaded(pos) || !(level.getBlockEntity(pos) instanceof PokemonPastureBlockEntity pasture)) {
                continue;
            }
            for (PokemonPastureBlockEntity.Tethering tethering : pasture.getTetheredPokemon()) {
                Pokemon mon = tethering.getPokemon();
                if (mon == null) {
                    continue;
                }
                pokemon++;
                if (electric(mon)) {
                    electric++;
                }
            }
        }
        return new int[]{pokemon, electric};
    }

    @Override
    public int[] electricLevels(ServerLevel level, BlockPos center, int radius) {
        java.util.List<Integer> levels = new java.util.ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius / 2, -radius), center.offset(radius, radius / 2, radius))) {
            if (!level.isLoaded(pos) || !(level.getBlockEntity(pos) instanceof PokemonPastureBlockEntity pasture)) {
                continue;
            }
            for (PokemonPastureBlockEntity.Tethering tethering : pasture.getTetheredPokemon()) {
                Pokemon mon = tethering.getPokemon();
                if (mon != null && electric(mon)) {
                    levels.add(mon.getLevel());
                }
            }
        }
        return levels.stream().mapToInt(Integer::intValue).toArray();
    }

    /** Si es de tipo eléctrico. Cobblemon llama al tipo «Electric», con mayúscula. */
    private static boolean electric(Pokemon mon) {
        for (ElementalType type : mon.getTypes()) {
            if ("electric".equalsIgnoreCase(type.getName())) {
                return true;
            }
        }
        return false;
    }

    private static final com.cobblemon.mod.common.api.pokemon.experience.SidemodExperienceSource NURSERY =
            new com.cobblemon.mod.common.api.pokemon.experience.SidemodExperienceSource("caricraft");

    @Override
    public int nurse(ServerLevel level, BlockPos center, int radius) {
        int cared = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius / 2, -radius), center.offset(radius, radius / 2, radius))) {
            if (!level.isLoaded(pos) || !(level.getBlockEntity(pos) instanceof PokemonPastureBlockEntity pasture)) {
                continue;
            }
            for (PokemonPastureBlockEntity.Tethering tethering : pasture.getTetheredPokemon()) {
                Pokemon mon = tethering.getPokemon();
                if (mon == null) {
                    continue;
                }
                mon.incrementFriendship(2, true);
                mon.addExperience(NURSERY, 20);
                cared++;
            }
        }
        return cared;
    }
}
