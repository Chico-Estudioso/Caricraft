package com.chicoestudioso.caricraft.integration.cobblemon;

import com.chicoestudioso.caricraft.CaricraftMod;
import com.chicoestudioso.caricraft.core.ranch.RanchMath;
import com.chicoestudioso.caricraft.server.ranch.PastureLootBridge;
import com.chicoestudioso.caricraft.server.ranch.RanchPastures;
import com.cobblemon.mod.common.api.conditional.RegistryLikeCondition;
import com.cobblemon.mod.common.api.drop.DropEntry;
import com.cobblemon.mod.common.api.drop.DropTable;
import com.cobblemon.mod.common.api.drop.ItemDropEntry;
import com.cobblemon.mod.common.api.spawning.CobblemonSpawnPools;
import com.cobblemon.mod.common.api.spawning.condition.SpawningCondition;
import com.cobblemon.mod.common.api.spawning.detail.PokemonSpawnDetail;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.block.PastureBlock;
import com.cobblemon.mod.common.block.entity.PokemonPastureBlockEntity;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import kotlin.ranges.IntRange;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Set;
import java.util.function.ToIntFunction;

/**
 * Ranchos de Cobblemon para el Recolector del rancho: los reconoce, cuenta sus Pokémon, da su zona y tira su botín de
 * ausencia. La tabla de cada Pokémon es la misma que usa PastureLoot: la del sitio donde aparece (si su aparición en ese
 * bioma y dimensión trae una propia) o la de su forma. Solo se carga si Cobblemon está instalado.
 */
final class CobblemonPastures implements RanchPastures {
    /** Distancia (en bloques) a la que tiene que estar el Pokémon del objeto que acaba de aparecer: el mismo punto. */
    private static final double EXACT = 0.001;

    @Override
    public boolean isPasture(BlockEntity be) {
        return be instanceof PokemonPastureBlockEntity;
    }

    @Override
    public BlockPos pastureAt(ServerLevel level, BlockPos clicked) {
        BlockState state = level.getBlockState(clicked);
        if (!(state.getBlock() instanceof PastureBlock pasture)) {
            return null;
        }
        BlockPos base = pasture.getBasePosition(state, clicked);
        return level.getBlockEntity(base) instanceof PokemonPastureBlockEntity ? base.immutable() : null;
    }

    @Override
    public int pokemon(BlockEntity pasture) {
        return pasture instanceof PokemonPastureBlockEntity be ? be.getTetheredPokemon().size() : 0;
    }

    @Override
    public AABB area(BlockEntity pasture) {
        if (pasture instanceof PokemonPastureBlockEntity be && be.getMinRoamPos() != null && be.getMaxRoamPos() != null) {
            return AABB.encapsulatingFullBlocks(be.getMinRoamPos(), be.getMaxRoamPos()).inflate(1);
        }
        return new AABB(pasture.getBlockPos()).inflate(8);
    }

    @Override
    public BlockPos droppedBy(ServerLevel level, ItemEntity item) {
        Vec3 at = item.position();
        for (PokemonEntity pokemon : level.getEntitiesOfClass(PokemonEntity.class, new AABB(at, at).inflate(EXACT),
                p -> p.getTethering() != null && p.position().distanceToSqr(at) <= EXACT * EXACT)) {
            PokemonPastureBlockEntity.Tethering tethering = pokemon.getTethering();
            if (tethering != null && tethering.getPasturePos() != null) {
                return tethering.getPasturePos().immutable();
            }
        }
        return null;
    }

    @Override
    public int catchUp(ServerLevel level, BlockEntity pasture, long ticks, PastureLootBridge.Settings loot, double multiplier,
                       RandomSource random, ToIntFunction<ItemStack> sink) {
        if (!(pasture instanceof PokemonPastureBlockEntity be) || ticks <= 0) {
            return 0;
        }
        BlockPos pos = be.getBlockPos();
        Holder<Biome> biome = level.getBiome(pos);
        ResourceLocation dimension = level.dimension().location();
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
        int stored = 0;
        for (PokemonPastureBlockEntity.Tethering tethering : List.copyOf(be.getTetheredPokemon())) {
            Pokemon pokemon;
            try {
                pokemon = tethering.getPokemon();
            } catch (RuntimeException e) {
                continue;
            }
            if (pokemon == null || pokemon.isFainted()) {
                continue;
            }
            double perHour = RanchMath.ratePerHour(loot.dropsPerHour(), pokemon.getFriendship(), loot.friendshipMaxBonus(), multiplier);
            int rolls = RanchMath.rolls(perHour, ticks, random.nextDouble());
            if (rolls <= 0) {
                continue;
            }
            DropTable table;
            try {
                table = spawnTable(pokemon, biome, dimension);
                if (table == null) {
                    table = pokemon.getForm().getDrops();
                }
            } catch (RuntimeException e) {
                CaricraftMod.LOGGER.debug("Recolector del rancho: sin tabla de botín para {}", pokemon.getSpecies().getName(), e);
                continue;
            }
            for (int i = 0; i < rolls; i++) {
                List<DropEntry> drops;
                try {
                    drops = table.getDrops(table.getAmount(), pokemon);
                } catch (RuntimeException e) {
                    break;
                }
                for (DropEntry entry : drops) {
                    if (!(entry instanceof ItemDropEntry itemEntry)) {
                        continue;
                    }
                    ItemStack stack = stack(itemEntry, ops, random);
                    if (stack.isEmpty() || !loot.allows(stack.getItem())) {
                        continue;
                    }
                    int count = stack.getCount();
                    int accepted = sink.applyAsInt(stack);
                    stored += accepted;
                    if (accepted < count) {
                        return stored; // lleno
                    }
                }
            }
        }
        return stored;
    }

    /** El objeto de una entrada de botín (cantidad fija o al azar en su rango, y sus componentes si los trae). */
    private static ItemStack stack(ItemDropEntry entry, RegistryOps<JsonElement> ops, RandomSource random) {
        ResourceLocation id = entry.getItem();
        Item item = id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
        if (item == Items.AIR) {
            return ItemStack.EMPTY;
        }
        IntRange range = entry.getQuantityRange();
        int count = range != null && range.getLast() >= range.getFirst()
                ? range.getFirst() + random.nextInt(range.getLast() - range.getFirst() + 1)
                : entry.getQuantity();
        if (count <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(item, count);
        JsonElement components = entry.getComponents();
        if (components != null) {
            DataComponentPatch.CODEC.parse(ops, components).result().ifPresent(stack::applyComponents);
        }
        return stack;
    }

    /** La tabla de botín propia de la aparición de ese Pokémon en este bioma y dimensión, si la hay. */
    private static DropTable spawnTable(Pokemon pokemon, Holder<Biome> biome, ResourceLocation dimension) {
        if (CobblemonSpawnPools.WORLD_SPAWN_POOL == null) {
            return null;
        }
        for (SpawnDetail detail : CobblemonSpawnPools.WORLD_SPAWN_POOL) {
            if (detail instanceof PokemonSpawnDetail spawn && spawn.getDrops() != null && spawn.getPokemon().matches(pokemon)
                    && fits(spawn, biome, dimension)) {
                return spawn.getDrops();
            }
        }
        return null;
    }

    /** Vale si alguna condición encaja con el sitio (las que no hablan de sitio valen) y ninguna anticondición lo excluye. */
    private static boolean fits(SpawnDetail detail, Holder<Biome> biome, ResourceLocation dimension) {
        boolean any = false;
        for (SpawningCondition<?> condition : detail.getConditions()) {
            if (place(condition, biome, dimension, true)) {
                any = true;
                break;
            }
        }
        if (!any) {
            return false;
        }
        for (SpawningCondition<?> condition : detail.getAnticonditions()) {
            if (place(condition, biome, dimension, false)) {
                return false;
            }
        }
        return true;
    }

    private static boolean place(SpawningCondition<?> condition, Holder<Biome> biome, ResourceLocation dimension, boolean whenNoPlace) {
        Set<RegistryLikeCondition<Biome>> biomes = condition.getBiomes();
        List<ResourceLocation> dimensions = condition.getDimensions();
        boolean hasBiomes = biomes != null && !biomes.isEmpty();
        boolean hasDimensions = dimensions != null && !dimensions.isEmpty();
        if (!hasBiomes && !hasDimensions) {
            return whenNoPlace;
        }
        boolean biomeOk = !hasBiomes;
        if (hasBiomes) {
            for (RegistryLikeCondition<Biome> b : biomes) {
                if (b.fits(biome)) {
                    biomeOk = true;
                    break;
                }
            }
        }
        return biomeOk && (!hasDimensions || dimensions.contains(dimension));
    }
}
