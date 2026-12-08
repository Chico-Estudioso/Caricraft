package com.chicoestudioso.caricraft.integration.cobblemon;

import com.chicoestudioso.caricraft.CaricraftMod;
import com.chicoestudioso.caricraft.core.cobbleverse.PokemonPricing;
import com.chicoestudioso.caricraft.server.cobbleverse.PokemonBackend;
import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.moves.MoveTemplate;
import com.cobblemon.mod.common.api.moves.Moves;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import com.cobblemon.mod.common.api.storage.party.PlayerPartyStore;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.pokemon.Pokemon;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** {@link PokemonBackend} con la API de Cobblemon 1.8.4 (verificada en el JAR). */
final class CobblemonBackend implements PokemonBackend {
    private static final List<Stats> IV_STATS = List.of(Stats.HP, Stats.ATTACK, Stats.DEFENCE, Stats.SPECIAL_ATTACK,
            Stats.SPECIAL_DEFENCE, Stats.SPEED);

    private static PlayerPartyStore store(ServerPlayer player) {
        return Cobblemon.INSTANCE.getStorage().getParty(player);
    }

    @Override
    public List<PartyMon> party(ServerPlayer player) {
        PlayerPartyStore party = store(player);
        List<PartyMon> result = new ArrayList<>();
        for (int slot = 0; slot < party.size(); slot++) {
            Pokemon pokemon = party.get(slot);
            if (pokemon != null) {
                result.add(describe(pokemon, slot));
            }
        }
        return result;
    }

    private static PartyMon describe(Pokemon pokemon, int slot) {
        int ivTotal = 0;
        for (Stats stat : IV_STATS) {
            Integer iv = pokemon.getIvs().get(stat);
            ivTotal += iv == null ? 0 : iv;
        }
        boolean legendary = pokemon.isLegendary() || pokemon.isMythical() || pokemon.isUltraBeast();
        String species = pokemon.getSpecies().getResourceIdentifier().toString();
        String nickname = pokemon.getNickname() == null ? "" : pokemon.getNickname().getString();
        List<Integer> evs = new ArrayList<>();
        int evTotal = 0;
        for (Stats stat : IV_STATS) {
            int ev = pokemon.getEvs().getOrDefault(stat);
            evs.add(ev);
            evTotal += ev;
        }
        return new PartyMon(slot, pokemon.getUuid(), species, nickname, pokemon.getLevel(), pokemon.isFainted(),
                new PokemonPricing.PokemonInfo(species, pokemon.getLevel(), pokemon.getSpecies().getCatchRate(), ivTotal, evTotal,
                        pokemon.getShiny(), legendary), List.copyOf(pokemon.getAspects()), types(pokemon), List.copyOf(evs),
                pokemon.getTetheringId() != null);
    }

    private static com.cobblemon.mod.common.api.storage.pc.PCStore pc(ServerPlayer player) {
        return Cobblemon.INSTANCE.getStorage().getPC(player);
    }

    @Override
    public int pcBoxCount(ServerPlayer player) {
        return pc(player).getBoxes().size();
    }

    @Override
    public List<PartyMon> pcBox(ServerPlayer player, int box) {
        List<com.cobblemon.mod.common.api.storage.pc.PCBox> boxes = pc(player).getBoxes();
        if (box < 0 || box >= boxes.size()) {
            return List.of();
        }
        List<PartyMon> result = new ArrayList<>();
        for (java.util.Map.Entry<Integer, Pokemon> entry : new java.util.TreeMap<>(boxes.get(box).getNonEmptySlots()).entrySet()) {
            result.add(describe(entry.getValue(), entry.getKey()));
        }
        return result;
    }

    @Override
    public Optional<PartyMon> pcMon(ServerPlayer player, UUID uuid) {
        Pokemon pokemon = pc(player).get(uuid);
        return pokemon == null ? Optional.empty() : Optional.of(describe(pokemon, -1));
    }

    @Override
    public Optional<Object> takeFromPc(ServerPlayer player, UUID uuid) {
        com.cobblemon.mod.common.api.storage.pc.PCStore pc = pc(player);
        Pokemon pokemon = pc.get(uuid);
        if (pokemon == null || pokemon.getTetheringId() != null) {
            return Optional.empty();
        }
        if (pokemon.getEntity() != null) {
            pokemon.getEntity().discard();
        }
        return pc.remove(pokemon) ? Optional.of(pokemon) : Optional.empty();
    }

    @Override
    public void restoreToPc(ServerPlayer player, Object taken) {
        if (taken instanceof Pokemon pokemon) {
            pc(player).add(pokemon);
        }
    }

    /** Tipos en minúsculas ({@code fire}, {@code water}…). */
    static List<String> types(Pokemon pokemon) {
        List<String> types = new ArrayList<>();
        for (com.cobblemon.mod.common.api.types.ElementalType type : pokemon.getTypes()) {
            types.add(type.getName().toLowerCase(java.util.Locale.ROOT));
        }
        return List.copyOf(types);
    }

    @Override
    public boolean partyNeedsHeal(ServerPlayer player) {
        for (Pokemon pokemon : store(player)) {
            if (pokemon.isFainted() || pokemon.getCurrentHealth() < pokemon.getMaxHealth() || pokemon.getStatus() != null) {
                return true;
            }
            for (com.cobblemon.mod.common.api.moves.Move move : pokemon.getMoveSet().getMoves()) {
                if (move.getCurrentPp() < move.getMaxPp()) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void healParty(ServerPlayer player) {
        store(player).heal();
    }

    @Override
    public int trainLevel(ServerPlayer player, UUID uuid) {
        Pokemon pokemon = find(player, uuid);
        if (pokemon == null) {
            return -1;
        }
        int xp = pokemon.getExperienceToNextLevel();
        if (xp > 0) {
            pokemon.addExperienceWithPlayer(player,
                    new com.cobblemon.mod.common.api.pokemon.experience.SidemodExperienceSource(com.chicoestudioso.caricraft.CaricraftConstants.MOD_ID), xp);
        }
        return pokemon.getLevel();
    }

    @Override
    public int trainEv(ServerPlayer player, UUID uuid, int stat, int amount) {
        Pokemon pokemon = find(player, uuid);
        if (pokemon == null || stat < 0 || stat >= IV_STATS.size()) {
            return -1;
        }
        return pokemon.getEvs().add(IV_STATS.get(stat), amount,
                new com.cobblemon.mod.common.api.pokemon.stats.SidemodEvSource(com.chicoestudioso.caricraft.CaricraftConstants.MOD_ID, pokemon));
    }

    @Override
    public void hurtParty(ServerPlayer player) {
        for (Pokemon pokemon : store(player)) {
            pokemon.setCurrentHealth(Math.max(1, pokemon.getMaxHealth() / 2));
        }
    }

    @Override
    public com.chicoestudioso.caricraft.core.cobbleverse.CaptureInfo captureInfo(Object pokemon) {
        return CobblemonHooks.capture((Pokemon) pokemon);
    }

    @Override
    public PartyMon describe(Object pokemon) {
        return describe((Pokemon) pokemon, -1);
    }

    @Override
    public boolean inBattle(ServerPlayer player) {
        return BattleRegistry.getBattleByParticipatingPlayer(player) != null;
    }

    @Override
    public Optional<Object> take(ServerPlayer player, UUID uuid) {
        PlayerPartyStore party = store(player);
        for (int slot = 0; slot < party.size(); slot++) {
            Pokemon pokemon = party.get(slot);
            if (pokemon != null && pokemon.getUuid().equals(uuid)) {
                if (pokemon.getEntity() != null) {
                    pokemon.getEntity().discard();
                }
                return party.remove(pokemon) ? Optional.of(pokemon) : Optional.empty();
            }
        }
        return Optional.empty();
    }

    @Override
    public void restore(ServerPlayer player, Object taken) {
        if (taken instanceof Pokemon pokemon) {
            store(player).add(pokemon);
        }
    }

    @Override
    public Object create(String species, int level, boolean shiny, int perfectIvs, List<String> moves) {
        Pokemon pokemon = PokemonProperties.Companion.parse("species=" + speciesArg(species) + " level=" + level + (shiny ? " shiny=true" : ""))
                .create();
        pokemon.setShiny(shiny);
        List<Stats> stats = new ArrayList<>(IV_STATS);
        Collections.shuffle(stats);
        for (int i = 0; i < Math.min(perfectIvs, stats.size()); i++) {
            pokemon.getIvs().set(stats.get(i), 31);
        }
        for (int i = 0; i < Math.min(4, moves.size()); i++) {
            MoveTemplate template = Moves.getByName(moves.get(i));
            if (template == null) {
                CaricraftMod.LOGGER.warn("Movimiento desconocido en el catálogo de CobbleCari: {}", moves.get(i));
                continue;
            }
            pokemon.getMoveSet().setMove(i, template.create());
        }
        return pokemon;
    }

    @Override
    public String give(ServerPlayer player, String species, int level, boolean shiny, int perfectIvs, List<String> moves) {
        Pokemon pokemon = (Pokemon) create(species, level, shiny, perfectIvs, moves);
        store(player).add(pokemon);
        return pokemon.getSpecies().getResourceIdentifier().toString();
    }

    private static Stats stat(String id) {
        return switch (id) {
            case "hp" -> Stats.HP;
            case "attack" -> Stats.ATTACK;
            case "defence" -> Stats.DEFENCE;
            case "special_attack" -> Stats.SPECIAL_ATTACK;
            case "special_defence" -> Stats.SPECIAL_DEFENCE;
            default -> Stats.SPEED;
        };
    }

    @Override
    public String giveFeatured(ServerPlayer player, String species, String move, String nature, List<String> evs, String third,
                               boolean shiny, int level) {
        Pokemon pokemon;
        try {
            pokemon = PokemonProperties.Companion.parse("species=" + speciesArg(species) + " level=" + level).create();
        } catch (RuntimeException e) {
            CaricraftMod.LOGGER.warn("No se pudo crear el Pokémon destacado {}", species, e);
            return "";
        }
        pokemon.setShiny(shiny);
        for (Stats stat : IV_STATS) {
            pokemon.getIvs().set(stat, 31);
        }
        for (String ev : evs) {
            pokemon.getEvs().set(stat(ev), 252);
        }
        pokemon.getEvs().set(stat(third), 4);
        com.cobblemon.mod.common.pokemon.Nature chosen = com.cobblemon.mod.common.api.pokemon.Natures.getNature(nature);
        if (chosen != null) {
            pokemon.setNature(chosen);
        }
        for (com.cobblemon.mod.common.api.abilities.PotentialAbility potential : pokemon.getForm().getAbilities()) {
            if (potential instanceof com.cobblemon.mod.common.pokemon.abilities.HiddenAbility hidden) {
                pokemon.updateAbility(hidden.getTemplate().create(true, hidden.getPriority()));
                break;
            }
        }
        MoveTemplate template = Moves.getByName(move);
        if (template != null) {
            pokemon.getMoveSet().setMove(0, template.create());
        } else {
            CaricraftMod.LOGGER.warn("Movimiento desconocido para el destacado {}: {}", species, move);
        }
        pokemon.setNickname(net.minecraft.network.chat.Component.literal("★ ").append(pokemon.getSpecies().getTranslatedName())
                .withStyle(net.minecraft.ChatFormatting.GOLD));
        pokemon.getPersistentData().putBoolean("caricraft_featured", true);
        store(player).add(pokemon);
        return pokemon.getSpecies().getResourceIdentifier().toString();
    }

    @Override
    public String givePeculiar(ServerPlayer player, String species, String aspect, int level, java.util.Random random) {
        Pokemon pokemon;
        try {
            pokemon = PokemonProperties.Companion.parse("species=" + speciesArg(species) + " level=" + level + " " + aspect).create();
        } catch (RuntimeException e) {
            CaricraftMod.LOGGER.warn("No se pudo crear el Pokémon peculiar {} {}", species, aspect, e);
            return "";
        }
        List<Stats> stats = new ArrayList<>(IV_STATS);
        Collections.shuffle(stats, random);
        for (int i = 0; i < 3; i++) {
            pokemon.getIvs().set(stats.get(i), 31);
        }
        // Habilidad oculta de su forma, si tiene.
        for (com.cobblemon.mod.common.api.abilities.PotentialAbility potential : pokemon.getForm().getAbilities()) {
            if (potential instanceof com.cobblemon.mod.common.pokemon.abilities.HiddenAbility hidden) {
                pokemon.updateAbility(hidden.getTemplate().create(true, hidden.getPriority()));
                break;
            }
        }
        // Un movimiento huevo en el primer hueco libre (o en el último).
        List<MoveTemplate> eggMoves = pokemon.getForm().getMoves().getEggMoves();
        if (!eggMoves.isEmpty()) {
            MoveTemplate egg = eggMoves.get(random.nextInt(eggMoves.size()));
            int slot = 3;
            for (int i = 0; i < 4; i++) {
                if (pokemon.getMoveSet().get(i) == null) {
                    slot = i;
                    break;
                }
            }
            pokemon.getMoveSet().setMove(slot, egg.create());
        }
        store(player).add(pokemon);
        return pokemon.getSpecies().getResourceIdentifier().toString() + (pokemon.getAspects().contains(aspect) ? " " + aspect : "");
    }

    @Override
    public net.minecraft.nbt.CompoundTag save(Object pokemon, net.minecraft.core.RegistryAccess registries) {
        return ((Pokemon) pokemon).saveToNBT(registries, new net.minecraft.nbt.CompoundTag());
    }

    @Override
    public Object load(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.RegistryAccess registries) {
        return Pokemon.Companion.loadFromNBT(registries, tag);
    }

    @Override
    public String randomSpecies(java.util.Random random) {
        List<com.cobblemon.mod.common.pokemon.Species> pool = PokemonSpecies.getImplemented().stream()
                .filter(s -> java.util.Collections.disjoint(s.getLabels(), java.util.Set.of("legendary", "mythical", "ultra_beast", "paradox")))
                .toList();
        return pool.get(random.nextInt(pool.size())).getResourceIdentifier().getPath();
    }

    @Override
    public List<com.chicoestudioso.caricraft.core.cobbleverse.WonderPool.Candidate> wonderCandidates() {
        List<com.chicoestudioso.caricraft.core.cobbleverse.WonderPool.Candidate> out = new ArrayList<>();
        for (com.cobblemon.mod.common.pokemon.Species species : PokemonSpecies.getImplemented()) {
            if (!Collections.disjoint(species.getLabels(), java.util.Set.of("legendary", "mythical", "ultra_beast", "paradox"))) {
                continue;
            }
            List<String> types = new ArrayList<>();
            types.add(species.getPrimaryType().getName().toLowerCase(java.util.Locale.ROOT));
            if (species.getSecondaryType() != null) {
                types.add(species.getSecondaryType().getName().toLowerCase(java.util.Locale.ROOT));
            }
            // Etapa: cuántas preevoluciones tiene (con tope por si algún dato forma un ciclo).
            int stage = 1;
            com.cobblemon.mod.common.api.pokemon.evolution.PreEvolution pre = species.getPreEvolution();
            while (pre != null && stage < 3) {
                stage++;
                pre = pre.getSpecies().getPreEvolution();
            }
            out.add(new com.chicoestudioso.caricraft.core.cobbleverse.WonderPool.Candidate(
                    species.getResourceIdentifier().getPath(), types, stage));
        }
        return out;
    }

    @Override
    public com.chicoestudioso.caricraft.core.club.ClubMon clubMon(String speciesId, int level) {
        com.cobblemon.mod.common.pokemon.Species species;
        try {
            species = PokemonSpecies.getByName(speciesArg(speciesId));
        } catch (RuntimeException e) {
            return null;
        }
        if (species == null) {
            return null;
        }
        var stats = species.getBaseStats();
        int[] base = {stats.getOrDefault(Stats.HP, 50), stats.getOrDefault(Stats.ATTACK, 50), stats.getOrDefault(Stats.DEFENCE, 50),
                stats.getOrDefault(Stats.SPECIAL_ATTACK, 50), stats.getOrDefault(Stats.SPECIAL_DEFENCE, 50), stats.getOrDefault(Stats.SPEED, 50)};
        List<String> types = new ArrayList<>();
        types.add(species.getPrimaryType().getName().toLowerCase(java.util.Locale.ROOT));
        if (species.getSecondaryType() != null) {
            types.add(species.getSecondaryType().getName().toLowerCase(java.util.Locale.ROOT));
        }
        var status = com.cobblemon.mod.common.api.moves.categories.DamageCategories.INSTANCE.getSTATUS();
        var special = com.cobblemon.mod.common.api.moves.categories.DamageCategories.INSTANCE.getSPECIAL();
        List<com.chicoestudioso.caricraft.core.club.ClubMove> all = new ArrayList<>();
        for (com.cobblemon.mod.common.api.moves.MoveTemplate move : species.getMoves().getLevelUpMovesUpTo(Math.max(1, level))) {
            if (move.getDamageCategory() == status || move.getPower() <= 0) {
                continue;
            }
            int accuracy = move.getAccuracy() <= 0 ? 0 : (int) Math.round(move.getAccuracy());
            all.add(new com.chicoestudioso.caricraft.core.club.ClubMove(move.getName(),
                    move.getElementalType().getName().toLowerCase(java.util.Locale.ROOT), (int) Math.round(move.getPower()),
                    move.getDamageCategory() == special, accuracy));
        }
        // Los cuatro más fuertes, a poder ser de tipos distintos (así el combate tiene variedad).
        all.sort((a, b) -> Integer.compare(b.power(), a.power()));
        List<com.chicoestudioso.caricraft.core.club.ClubMove> moves = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (var m : all) {
            if (moves.size() < 4 && seen.add(m.type())) {
                moves.add(m);
            }
        }
        for (var m : all) {
            if (moves.size() < 4 && !moves.contains(m)) {
                moves.add(m);
            }
        }
        return com.chicoestudioso.caricraft.core.club.ClubMon.of(speciesArg(speciesId), level, types, base, moves);
    }

    private static List<com.chicoestudioso.caricraft.core.cobbleverse.WonderPool.Candidate> clubPool;

    @Override
    public List<String> clubRivals(int level) {
        if (clubPool == null) {
            clubPool = wonderCandidates();
        }
        int maxStage = level < 20 ? 1 : level < 36 ? 2 : 3;
        int minStage = level >= 45 ? 2 : 1;
        List<String> out = new ArrayList<>();
        for (var c : clubPool) {
            if (c.stage() <= maxStage && c.stage() >= Math.min(minStage, maxStage)) {
                out.add(c.species());
            }
        }
        return out;
    }

    private static Pokemon find(ServerPlayer player, UUID uuid) {
        PlayerPartyStore party = store(player);
        for (int slot = 0; slot < party.size(); slot++) {
            Pokemon pokemon = party.get(slot);
            if (pokemon != null && pokemon.getUuid().equals(uuid)) {
                return pokemon;
            }
        }
        return null;
    }

    @Override
    public Optional<int[]> ivs(ServerPlayer player, UUID uuid) {
        Pokemon pokemon = find(player, uuid);
        if (pokemon == null) {
            return Optional.empty();
        }
        int[] ivs = new int[IV_STATS.size()];
        for (int i = 0; i < ivs.length; i++) {
            Integer iv = pokemon.getIvs().get(IV_STATS.get(i));
            ivs[i] = iv == null ? 0 : iv;
        }
        return Optional.of(ivs);
    }

    @Override
    public boolean improve(ServerPlayer player, UUID uuid, String kind, int value) {
        Pokemon pokemon = find(player, uuid);
        if (pokemon == null) {
            return false;
        }
        switch (kind) {
            case "iv" -> pokemon.getIvs().set(IV_STATS.get(value), 31);
            case "level" -> pokemon.setLevel(value);
            case "shiny" -> pokemon.setShiny(true);
            default -> throw new IllegalArgumentException("Mejora desconocida: " + kind);
        }
        return true;
    }

    @Override
    public net.minecraft.world.entity.Entity spawnWild(net.minecraft.server.level.ServerLevel level, String species, int pokemonLevel,
                                                       boolean shiny, double x, double y, double z) {
        com.cobblemon.mod.common.entity.pokemon.PokemonEntity entity = PokemonProperties.Companion
                .parse("species=" + speciesArg(species) + " level=" + pokemonLevel + (shiny ? " shiny=true" : "")).createEntity(level);
        entity.getPokemon().setShiny(shiny);
        entity.moveTo(x, y, z, level.getRandom().nextFloat() * 360f, 0f);
        return level.addFreshEntity(entity) ? entity : null;
    }

    @Override
    public boolean isBattling(net.minecraft.world.entity.Entity entity) {
        return entity instanceof com.cobblemon.mod.common.entity.pokemon.PokemonEntity pokemon && pokemon.isBattling();
    }

    @Override
    public UUID pokemonId(net.minecraft.world.entity.Entity entity) {
        return entity instanceof com.cobblemon.mod.common.entity.pokemon.PokemonEntity pokemon ? pokemon.getPokemon().getUuid() : null;
    }

    @Override
    public boolean owns(ServerPlayer player, UUID pokemonId) {
        return store(player).get(pokemonId) != null || Cobblemon.INSTANCE.getStorage().getPC(player).get(pokemonId) != null;
    }

    @Override
    public boolean speciesExists(String species) {
        try {
            String id = speciesArg(species);
            if (id.indexOf(':') > 0) {
                net.minecraft.resources.ResourceLocation rl = net.minecraft.resources.ResourceLocation.tryParse(id);
                return rl != null && PokemonSpecies.getByIdentifier(rl) != null;
            }
            return PokemonSpecies.getByName(id) != null;
        } catch (RuntimeException e) {
            return false; // nombre con caracteres no válidos
        }
    }

    /**
     * {@code PokemonSpecies.getByName} y la propiedad {@code species=} esperan el nombre sin el espacio de nombres de
     * Cobblemon ({@code getByName("cobblemon:gible")} lanza una excepción); los de otros mods se dejan con el suyo.
     */
    static String speciesArg(String species) {
        String s = species == null ? "" : species.trim().toLowerCase(java.util.Locale.ROOT);
        return s.startsWith("cobblemon:") ? s.substring("cobblemon:".length()) : s;
    }
}
