package com.chicoestudioso.caricraft.integration.cobblemon;

import com.chicoestudioso.caricraft.CaricraftMod;
import com.chicoestudioso.caricraft.core.ranch.BreedingClock;
import com.chicoestudioso.caricraft.network.RanchEggsPayload;
import com.chicoestudioso.caricraft.server.ranch.RanchBreeding;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import com.cobblemon.mod.common.block.entity.PokemonPastureBlockEntity;
import com.cobblemon.mod.common.pokemon.Gender;
import com.cobblemon.mod.common.pokemon.IVs;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.pokemon.Species;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Ranchos de Cobblemon y su crianza con Cobbreeding para la pestaña Ranchos del CobbleCentro. Cobbreeding es opcional y
 * se lee por reflexión (no hace falta para compilar): si no está, o su versión no encaja, solo se ven los Pokémon.
 * <p>
 * Cobbreeding guarda en {@code PastureBreedingData.registry} (rancho → datos) cuándo empezó a contar el huevo siguiente,
 * cuántos ticks pide y la lista de huevos, que es la misma que guarda el bloque en el mundo. Los datos de cada huevo van
 * en componentes del objeto: {@code cobbreeding:pokemon_properties} en texto si no se cifran y {@code cobbreeding:egg_info}
 * si se cifran (ese no se descifra: con el cifrado activado solo se enseña la especie, que ya dice el propio huevo).
 */
final class CobbreedingRanches implements RanchBreeding {
    private static final Stats[] IV_ORDER = {Stats.HP, Stats.ATTACK, Stats.DEFENCE, Stats.SPECIAL_ATTACK, Stats.SPECIAL_DEFENCE, Stats.SPEED};
    /** Lo que trae Cobbreeding de serie, por si su configuración aún no se ha cargado. */
    private static final int DEFAULT_SIZE = 3;
    private static final int DEFAULT_MIN = 8400;
    private static final int DEFAULT_MAX = 18000;

    private final Hooks hooks;

    CobbreedingRanches() {
        Hooks found = null;
        if (FabricLoader.getInstance().isModLoaded("cobbreeding")) {
            try {
                found = new Hooks();
                CaricraftMod.LOGGER.info("Cobbreeding encontrado: el CobbleCentro enseña los huevos de los ranchos vinculados.");
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                CaricraftMod.LOGGER.warn("Cobbreeding no encaja con lo que espera el CobbleCentro; los ranchos se ven sin huevos.", e);
            }
        }
        hooks = found;
    }

    @Override
    public boolean available() {
        return hooks != null;
    }

    @Override
    public boolean encrypted() {
        Object config = config();
        return config == null || hooks.flag(hooks.encrypted, config, true);
    }

    @Override
    public int capacity() {
        Object config = config();
        return config == null ? DEFAULT_SIZE : Math.max(1, Math.min(RanchEggsPayload.MAX_EGGS, hooks.number(hooks.size, config, DEFAULT_SIZE)));
    }

    @Override
    public int averageTicks() {
        Object config = config();
        if (config == null) {
            return BreedingClock.average(DEFAULT_MIN, DEFAULT_MAX);
        }
        return BreedingClock.average(hooks.number(hooks.min, config, DEFAULT_MIN), hooks.number(hooks.max, config, DEFAULT_MAX));
    }

    private Object config() {
        if (hooks == null) {
            return null;
        }
        try {
            return hooks.config.get(null);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    @Override
    public Breeding breeding(BlockPos pasture) {
        if (hooks == null) {
            return null;
        }
        try {
            Object data = hooks.registry.get(pasture);
            if (data == null) {
                return null;
            }
            long started = ((Number) hooks.time.invoke(data)).longValue();
            int required = ((Number) hooks.required.invoke(data)).intValue();
            List<ItemStack> eggs = new ArrayList<>();
            if (hooks.eggs.invoke(data) instanceof List<?> list) {
                for (Object each : list) {
                    eggs.add(each instanceof ItemStack stack ? stack.copy() : ItemStack.EMPTY);
                }
            }
            return new Breeding(started, required, eggs);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    @Override
    public Pasture pasture(BlockEntity be) {
        if (!(be instanceof PokemonPastureBlockEntity pasture)) {
            return null;
        }
        List<RanchEggsPayload.Mon> mons = new ArrayList<>();
        Set<UUID> trainers = new HashSet<>();
        List<PokemonPastureBlockEntity.Tethering> tethered = List.copyOf(pasture.getTetheredPokemon());
        for (PokemonPastureBlockEntity.Tethering tethering : tethered) {
            if (tethering.getPlayerId() != null) {
                trainers.add(tethering.getPlayerId());
            }
            Pokemon pokemon;
            try {
                pokemon = tethering.getPokemon();
            } catch (RuntimeException e) {
                continue;
            }
            if (pokemon == null || mons.size() >= RanchEggsPayload.MAX_MONS) {
                continue;
            }
            mons.add(new RanchEggsPayload.Mon(pokemon.getSpecies().getResourceIdentifier().toString(), pokemon.getShiny(),
                    gender(pokemon.getGender()), pokemon.getLevel()));
        }
        boolean breeding = flag(be.getBlockState(), "breeding_activated");
        return new Pasture(pasture.getOwnerId(), pasture.getOwnerName() == null ? "" : pasture.getOwnerName(), mons, trainers, breeding,
                hooks != null && hooks.pair(tethered));
    }

    @Override
    public RanchEggsPayload.Egg egg(ItemStack stack, int slot) {
        if (stack.isEmpty()) {
            return null;
        }
        Object properties = component(stack, "pokemon_properties");
        Object name = component(stack, "name");
        if (properties == null && name == null && component(stack, "egg_info") == null) {
            return null; // no es un huevo de Cobbreeding
        }
        String item = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        int hatch = component(stack, "timer") instanceof Integer timer ? timer : -1;
        if (properties instanceof String text && !text.isBlank()) {
            try {
                PokemonProperties props = PokemonProperties.Companion.parse(text);
                int[] ivs = new int[6];
                Arrays.fill(ivs, -1);
                IVs known = props.getIvs();
                if (known != null) {
                    for (int i = 0; i < IV_ORDER.length; i++) {
                        Integer value = known.get(IV_ORDER[i]);
                        ivs[i] = value == null ? -1 : value;
                    }
                }
                String species = speciesId(props.getSpecies());
                if (species.isEmpty() && name instanceof String n) {
                    species = speciesId(firstWord(n));
                }
                return new RanchEggsPayload.Egg(slot, item, species, form(props), Boolean.TRUE.equals(props.getShiny()), gender(props.getGender()),
                        namespaced(props.getNature()), path(props.getAbility()), ivs, hatch, false);
            } catch (RuntimeException e) {
                // Texto raro: se enseña como cifrado, solo con la especie.
            }
        }
        int[] unknown = {-1, -1, -1, -1, -1, -1};
        return new RanchEggsPayload.Egg(slot, item, name instanceof String n ? speciesId(firstWord(n)) : "", "", false, "", "", "", unknown,
                hatch, true);
    }

    private static Object component(ItemStack stack, String path) {
        DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(ResourceLocation.fromNamespaceAndPath("cobbreeding", path));
        return type == null ? null : stack.get(type);
    }

    private static String firstWord(String text) {
        String trimmed = text.trim();
        int space = trimmed.indexOf(' ');
        return space < 0 ? trimmed : trimmed.substring(0, space);
    }

    /** Id de la especie a partir de su nombre o su id («bulbasaur», «cobblemon:bulbasaur»), o "" si no hay. */
    private static String speciesId(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String name = raw.trim().toLowerCase(Locale.ROOT);
        Species species = null;
        try {
            ResourceLocation id = name.contains(":") ? ResourceLocation.tryParse(name) : null;
            species = id != null ? PokemonSpecies.getByIdentifier(id) : PokemonSpecies.getByName(name);
        } catch (RuntimeException ignored) {
            // especie desconocida: se queda con el nombre
        }
        if (species != null) {
            return species.getResourceIdentifier().toString();
        }
        return name.contains(":") ? name : "cobblemon:" + name;
    }

    private static String form(PokemonProperties props) {
        if (props.getForm() != null && !props.getForm().isBlank() && !"normal".equalsIgnoreCase(props.getForm())) {
            return props.getForm().toLowerCase(Locale.ROOT);
        }
        Set<String> aspects = props.getAspects();
        if (aspects != null) {
            for (String aspect : aspects) {
                if (!aspect.equals("shiny") && !aspect.equals("male") && !aspect.equals("female")) {
                    return aspect.toLowerCase(Locale.ROOT);
                }
            }
        }
        return "";
    }

    private static String gender(Gender gender) {
        return gender == null ? "" : gender.name().toLowerCase(Locale.ROOT);
    }

    private static String namespaced(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String id = raw.trim().toLowerCase(Locale.ROOT);
        return id.contains(":") ? id : "cobblemon:" + id;
    }

    private static String path(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String id = raw.trim().toLowerCase(Locale.ROOT);
        int colon = id.indexOf(':');
        return colon < 0 ? id : id.substring(colon + 1);
    }

    private static boolean flag(BlockState state, String name) {
        for (Property<?> property : state.getProperties()) {
            if (property instanceof BooleanProperty bool && property.getName().equals(name)) {
                return state.getValue(bool);
            }
        }
        return false;
    }

    /** Lo de Cobbreeding que se usa, buscado una vez. */
    private static final class Hooks {
        final Map<?, ?> registry;
        final Method time;
        final Method required;
        final Method eggs;
        final Field config;
        final Method encrypted;
        final Method size;
        final Method min;
        final Method max;
        final Method pokemonOf;
        final Method possibleEggs;

        Hooks() throws ReflectiveOperationException {
            ClassLoader loader = CobbreedingRanches.class.getClassLoader();
            Class<?> data = Class.forName("ludichat.cobbreeding.PastureBreedingData", true, loader);
            registry = (Map<?, ?>) data.getField("registry").get(null);
            time = data.getMethod("getTime");
            required = data.getMethod("getRequiredTicks");
            eggs = data.getMethod("getEggs");
            Class<?> mod = Class.forName("ludichat.cobbreeding.Cobbreeding", true, loader);
            config = mod.getField("config");
            Class<?> settings = Class.forName("ludichat.cobbreeding.Config", true, loader);
            encrypted = settings.getMethod("getEggEncryptionEnabled");
            size = settings.getMethod("getPastureInventorySize");
            min = settings.getMethod("getMinBreedingTimeInTicks");
            max = settings.getMethod("getMaxBreedingTimeInTicks");
            Class<?> utilities = Class.forName("ludichat.cobbreeding.BreedingUtilities", true, loader);
            pokemonOf = utilities.getMethod("getPokemon", List.class);
            possibleEggs = utilities.getMethod("getPossibleEggs", List.class);
            if (registry == null) {
                throw new NoSuchFieldException("PastureBreedingData.registry es null");
            }
        }

        boolean flag(Method getter, Object config, boolean fallback) {
            try {
                return getter.invoke(config) instanceof Boolean value ? value : fallback;
            } catch (ReflectiveOperationException | RuntimeException e) {
                return fallback;
            }
        }

        int number(Method getter, Object config, int fallback) {
            try {
                return getter.invoke(config) instanceof Number value ? value.intValue() : fallback;
            } catch (ReflectiveOperationException | RuntimeException e) {
                return fallback;
            }
        }

        /** Si entre los Pokémon atados hay al menos una pareja que puede criar (lo mismo que mira Cobbreeding). */
        boolean pair(List<PokemonPastureBlockEntity.Tethering> tethered) {
            if (tethered.size() < 2) {
                return false;
            }
            try {
                Object pokemon = pokemonOf.invoke(null, tethered);
                return possibleEggs.invoke(null, pokemon) instanceof Collection<?> possible && !possible.isEmpty();
            } catch (ReflectiveOperationException | RuntimeException e) {
                return false;
            }
        }
    }
}
