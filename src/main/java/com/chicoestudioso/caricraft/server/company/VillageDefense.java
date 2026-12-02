package com.chicoestudioso.caricraft.server.company;

import com.chicoestudioso.caricraft.block.ModBlocks;
import com.chicoestudioso.caricraft.block.TombstoneBlock;
import com.chicoestudioso.caricraft.block.entity.TombstoneBlockEntity;
import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.company.Building;
import com.chicoestudioso.caricraft.core.company.BuildingType;
import com.chicoestudioso.caricraft.core.company.Companion;
import com.chicoestudioso.caricraft.core.company.DefenseRules;
import com.chicoestudioso.caricraft.core.company.TownDefense;
import com.chicoestudioso.caricraft.core.company.Village;
import com.chicoestudioso.caricraft.core.economy.EconomyService;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.entity.CompanionEntity;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import com.chicoestudioso.caricraft.server.caritech.MechItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Defensa de la aldea de la Compañía: asedios cada 2 noches de desafío (oleadas de mobs desde el borde de la aldea), lápidas
 * de los aldeanos que mueren, el cementerio para revivirlos con un tótem mecanizado II, construcciones declaradas y «curar a
 * todos». Ver docs/COMPANY.md.
 */
public final class VillageDefense {
    private static final Random RANDOM = new Random();
    /** Bloques alrededor de la aldea en los que tiene que haber alguien del dúo para que el asedio llegue. */
    private static final int ENGAGE_RANGE = 96;
    private static final int MAX_WAVES = 5;
    private static final long FIRST_WAVE = 200;
    private static final long WAVE_EVERY = 600;
    public static final String RAID_TAG = "caricraft_raid";
    private static final Map<UUID, Long> NEXT_WAVE = new HashMap<>();

    private VillageDefense() {
    }

    private static int villagers(Party party, long now) {
        return (int) party.company().companions().stream().filter(c -> !c.child() && !c.injured(now)).count();
    }

    // ------------------------------------------------------------------ noches de desafío

    /** Empieza una noche de desafío del dúo: puede ser un asedio. */
    public static void onNightStart(CaricraftServer mod, Party party, long day, List<ServerPlayer> online) {
        TownDefense d = party.company().town().defense;
        boolean raid = DefenseRules.nightStarted(d, day, party.company().town().inaugurated(), villagers(party, mod.core().clock().now()));
        if (raid) {
            NEXT_WAVE.put(party.id(), -1L);
            for (ServerPlayer player : online) {
                mod.notify(player, false, "caricraft.notify.raid_started", List.of(villageName(party)));
                player.displayClientMessage(Component.translatable("caricraft.company.raid_actionbar", villageName(party))
                        .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD), true);
                player.playNotifySound(SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 1.0F, 0.8F);
            }
        }
        mod.markDirty();
    }

    /** Acaba la noche: resultado del asedio o aviso de que la siguiente lo será. */
    public static void onNightEnd(CaricraftServer mod, Party party, long day, List<ServerPlayer> online) {
        TownDefense d = party.company().town().defense;
        DefenseRules.Outcome outcome = DefenseRules.nightEnded(d, day, party.company().town().inaugurated());
        NEXT_WAVE.remove(party.id());
        String village = villageName(party);
        switch (outcome) {
            case WON -> {
                long reward = DefenseRules.raidReward(mod.core().challenge().level(party));
                party.incrementStat("sieges_won", 1);
                mod.core().economy().credit(party.wallet(), reward, "village_raid", village, null);
                for (ServerPlayer player : online) {
                    mod.notify(player, true, d.lastRaidFlawless ? "caricraft.notify.raid_won_flawless" : "caricraft.notify.raid_won",
                            List.of(village, String.valueOf(reward), String.valueOf(d.raidDeaths)));
                }
                VillageCommerce.openBlackMarket(mod, party, d.lastRaidFlawless);
            }
            case LOST -> online.forEach(p -> mod.notify(p, false, "caricraft.notify.raid_lost", List.of(village, String.valueOf(d.raidDeaths))));
            case ALONE -> online.forEach(p -> mod.notify(p, true, "caricraft.notify.raid_alone", List.of(village)));
            case ANNOUNCE -> online.forEach(p -> mod.notify(p, false, "caricraft.notify.raid_next", List.of(village)));
            case NONE -> {
            }
        }
        mod.markDirty();
    }

    private static String villageName(Party party) {
        Village v = party.company().village();
        return v == null ? "" : v.name();
    }

    /** Cada segundo: oleadas del asedio cuando alguien del dúo está cerca de la aldea. */
    public static void tick(CaricraftServer mod, Map<UUID, Party> parties, long day, boolean night) {
        if (!night) {
            return;
        }
        for (Party party : parties.values()) {
            TownDefense d = party.company().town().defense;
            Village v = party.company().village();
            if (!d.raidTonight(day) || v == null || d.raidWaves >= MAX_WAVES) {
                continue;
            }
            ServerLevel level = CompanyManager.levelOf(mod.server(), v.dimension());
            BlockPos center = new BlockPos(v.x(), v.y(), v.z());
            if (level == null || !level.isLoaded(center)) {
                continue;
            }
            boolean near = party.members().stream().map(id -> mod.server().getPlayerList().getPlayer(id))
                    .anyMatch(p -> p != null && p.level() == level && p.distanceToSqr(center.getX(), p.getY(), center.getZ()) <= ENGAGE_RANGE * ENGAGE_RANGE);
            if (!near) {
                continue;
            }
            if (!d.raidEngaged) {
                d.raidEngaged = true;
                mod.markDirty();
            }
            long now = level.getGameTime();
            long next = NEXT_WAVE.getOrDefault(party.id(), -1L);
            if (next < 0) {
                NEXT_WAVE.put(party.id(), now + FIRST_WAVE);
                continue;
            }
            if (now < next) {
                continue;
            }
            NEXT_WAVE.put(party.id(), now + WAVE_EVERY);
            spawnWave(mod, party, level, center, v.radius());
            d.raidWaves++;
            mod.markDirty();
        }
    }

    private static void spawnWave(CaricraftServer mod, Party party, ServerLevel level, BlockPos center, int radius) {
        List<String> types = mod.core().config().challenge.mobs;
        if (types.isEmpty()) {
            return;
        }
        int count = DefenseRules.waveSize(mod.core().challenge().difficultyLevel(party));
        double angle = RANDOM.nextDouble() * Math.PI * 2;
        for (int i = 0; i < count; i++) {
            double a = angle + (RANDOM.nextDouble() - 0.5) * 0.8;
            double distance = radius + 6 + RANDOM.nextInt(6);
            int x = center.getX() + (int) Math.round(Math.cos(a) * distance);
            int z = center.getZ() + (int) Math.round(Math.sin(a) * distance);
            if (!level.isLoaded(new BlockPos(x, center.getY(), z))) {
                continue;
            }
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.tryParse(types.get(RANDOM.nextInt(types.size()))))
                    .orElse(null);
            if (type == null || !(type.create(level) instanceof Mob mob)) {
                continue;
            }
            mob.moveTo(x + 0.5, y, z + 0.5, RANDOM.nextFloat() * 360F, 0);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.EVENT, null);
            mob.addTag(RAID_TAG);
            mob.setPersistenceRequired();
            if (level.addFreshEntity(mob)) {
                mob.getNavigation().moveTo(center.getX() + 0.5, center.getY(), center.getZ() + 0.5, 1.0);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, mob.getX(), mob.getY() + 1, mob.getZ(), 8, 0.3, 0.5, 0.3, 0.02);
            }
        }
        level.playSound(null, center, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 4.0F, 1.0F);
    }

    // ------------------------------------------------------------------ muerte y lápida

    /** Un aldeano muere: queda caído, sale su lápida donde murió y, si hay asedio, cuenta como baja. */
    public static void onDeath(CaricraftServer mod, ServerLevel level, CompanionEntity entity, Party party, Companion c) {
        BlockPos pos = entity.blockPosition();
        c.fall(level.dimension().location().toString(), pos.getX(), pos.getY(), pos.getZ());
        TownDefense d = party.company().town().defense;
        if (d.raidActive()) {
            d.raidDeaths++;
        }
        BlockPos at = graveSpot(level, pos);
        if (at != null) {
            level.setBlockAndUpdate(at, ModBlocks.TOMBSTONE.defaultBlockState());
            if (level.getBlockEntity(at) instanceof TombstoneBlockEntity grave) {
                grave.set(party.id(), c.id(), c.name());
            }
        } else {
            level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    TombstoneBlock.item(party.id(), c.id(), c.name())));
        }
        mod.markDirty();
        party.members().stream().findFirst().ifPresent(mod::sendPartySnapshots);
    }

    /** Sitio libre para la lápida: donde murió o un poco más arriba. */
    private static BlockPos graveSpot(ServerLevel level, BlockPos pos) {
        for (int dy = 0; dy <= 3; dy++) {
            BlockPos at = pos.above(dy);
            BlockState state = level.getBlockState(at);
            if (level.isInWorldBounds(at) && (state.isAir() || state.canBeReplaced()) && level.getFluidState(at).isEmpty()) {
                return at;
            }
        }
        return null;
    }

    /** Clic derecho con un tótem en una lápida: si es un tótem mecanizado II y está en el cementerio, revive al aldeano. */
    public static void revive(ServerPlayer player, BlockPos pos, TombstoneBlockEntity grave, ItemStack totem) {
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null) {
            return;
        }
        if (MechItems.totemLevel(totem) < 2) {
            player.displayClientMessage(Component.translatable("caricraft.company.revive_need_totem").withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        Party party = mod.core().partyOf(player.getUUID());
        if (party == null || grave.party() == null || !party.id().equals(grave.party())) {
            player.displayClientMessage(Component.translatable("caricraft.company.revive_not_yours").withStyle(ChatFormatting.RED), true);
            return;
        }
        Companion c = grave.companion() == null ? null : party.company().get(grave.companion());
        if (c == null || !c.fallen()) {
            player.displayClientMessage(Component.translatable("caricraft.company.revive_nobody").withStyle(ChatFormatting.RED), true);
            return;
        }
        ServerLevel level = player.serverLevel();
        String dimension = level.dimension().location().toString();
        boolean inYard = party.company().town().defense.buildings.stream()
                .anyMatch(b -> BuildingType.GRAVEYARD.id().equals(b.type()) && b.ok() && b.contains(dimension, pos.getX(), pos.getY(), pos.getZ()));
        if (!inYard) {
            player.displayClientMessage(Component.translatable("caricraft.company.revive_no_graveyard").withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        if (!player.isCreative()) {
            totem.shrink(1);
        }
        c.revive();
        level.removeBlock(pos, false);
        CompanionEntity entity = CompanyManager.spawnAt(level, party, c, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        if (entity != null) {
            entity.setHealth(entity.getMaxHealth() / 2);
        }
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 60, 0.5, 1.0, 0.5, 0.4);
        level.playSound(null, pos, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
        for (UUID member : party.members()) {
            ServerPlayer online = mod.server().getPlayerList().getPlayer(member);
            if (online != null) {
                mod.notify(online, true, "caricraft.notify.company_revived", List.of(c.name(), player.getGameProfile().getName()));
            }
        }
        mod.markDirty();
        mod.sendPartySnapshots(player.getUUID());
    }

    // ------------------------------------------------------------------ construcciones

    /** Cuenta los grupos de bloques que piden las construcciones alrededor de un punto. */
    static Map<String, Integer> scan(ServerLevel level, BlockPos center, int radius) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius / 2; dy <= radius / 2; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    pos.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (!level.isLoaded(pos)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir()) {
                        continue;
                    }
                    if (state.is(BlockTags.DIRT) && !level.getBlockState(pos.above()).isSolid()) {
                        counts.merge("soil", 1, Integer::sum);
                    }
                    if (state.is(BlockTags.FENCES) || state.is(BlockTags.WALLS) || state.is(BlockTags.FENCE_GATES)) {
                        counts.merge("fence", 1, Integer::sum);
                    }
                    if (state.getLightEmission() > 0) {
                        counts.merge("light", 1, Integer::sum);
                    }
                    if (state.is(BlockTags.BEDS) && state.hasProperty(net.minecraft.world.level.block.BedBlock.PART)
                            && state.getValue(net.minecraft.world.level.block.BedBlock.PART) == net.minecraft.world.level.block.state.properties.BedPart.HEAD) {
                        counts.merge("bed", 1, Integer::sum);
                    }
                    if (state.is(BlockTags.DOORS)) {
                        counts.merge("door", 1, Integer::sum);
                    }
                    if (state.is(net.minecraft.world.level.block.Blocks.FARMLAND)) {
                        counts.merge("farmland", 1, Integer::sum);
                    }
                    if (level.getFluidState(pos).is(net.minecraft.world.level.material.Fluids.WATER)) {
                        counts.merge("water", 1, Integer::sum);
                    }
                    if (state.is(BlockTags.LOGS)) {
                        counts.merge("log", 1, Integer::sum);
                    }
                    if (state.is(BlockTags.BASE_STONE_OVERWORLD)) {
                        counts.merge("stone", 1, Integer::sum);
                    }
                    if (state.is(net.minecraft.world.level.block.Blocks.CHEST) || state.is(net.minecraft.world.level.block.Blocks.TRAPPED_CHEST)) {
                        counts.merge("chest", 1, Integer::sum);
                    }
                    if (state.is(net.minecraft.world.level.block.Blocks.BARREL)) {
                        counts.merge("barrel", 1, Integer::sum);
                    }
                    if (state.is(BlockTags.ALL_SIGNS)) {
                        counts.merge("sign", 1, Integer::sum);
                    }
                    if (state.is(net.minecraft.world.level.block.Blocks.LECTERN)) {
                        counts.merge("lectern", 1, Integer::sum);
                    }
                    if (state.is(net.minecraft.world.level.block.Blocks.GOLD_BLOCK)) {
                        counts.merge("gold", 1, Integer::sum);
                    }
                    if (state.is(net.minecraft.world.level.block.Blocks.BELL)) {
                        counts.merge("bell", 1, Integer::sum);
                    }
                    if (state.is(net.minecraft.world.level.block.Blocks.CRAFTING_TABLE)) {
                        counts.merge("crafting", 1, Integer::sum);
                    }
                    if (state.is(net.minecraft.world.level.block.Blocks.FLETCHING_TABLE)) {
                        counts.merge("fletching", 1, Integer::sum);
                    }
                    if (state.is(ModBlocks.VILLAGE_MILL)) {
                        counts.merge("mill", 1, Integer::sum);
                    }
                    if (state.is(ModBlocks.CLUB_TERMINAL)) {
                        counts.merge("club", 1, Integer::sum);
                    }
                    ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
                    if ("cobblemon".equals(id.getNamespace())) {
                        if ("pasture".equals(id.getPath())) {
                            counts.merge("pasture", 1, Integer::sum);
                        } else if (id.getPath().endsWith("_apricorn")) {
                            counts.merge("apricorn", 1, Integer::sum);
                        }
                    }
                }
            }
        }
        return counts;
    }

    /** Declara una construcción donde está el jugador (dentro de la aldea), si cumple lo mínimo. */
    public static ActionResult declare(CaricraftServer mod, ServerPlayer player, String typeId) {
        Party party = mod.core().partyOf(player.getUUID());
        BuildingType type = BuildingType.byId(typeId);
        Village v = party == null ? null : party.company().village();
        if (type == null) {
            return ActionResult.fail("invalid_request");
        }
        if (type.cobblemon() && !net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("cobblemon")) {
            return ActionResult.fail("town_build_cobblemon");
        }
        if (v == null) {
            return ActionResult.fail("company_no_village");
        }
        if (type == BuildingType.CASINO) {
            CompanyManager.recountBeds(mod.server(), party.company());
            ActionResult club = com.chicoestudioso.caricraft.server.club.ClubManager.canBuild(mod, party);
            if (club != null) {
                return club;
            }
        }
        String dimension = player.level().dimension().location().toString();
        BlockPos pos = player.blockPosition();
        double dx = pos.getX() - v.x();
        double dz = pos.getZ() - v.z();
        if (!dimension.equals(v.dimension()) || dx * dx + dz * dz > (double) v.radius() * v.radius()) {
            return ActionResult.fail("town_build_outside");
        }
        Map<String, Integer> counts = scan(player.serverLevel(), pos, type.radius());
        if (!type.missing(counts).isEmpty()) {
            // Mensaje propio de cada tipo con lo que hay ahora de cada cosa que pide (en su orden).
            Object[] have = type.needs().keySet().stream().map(group -> counts.getOrDefault(group, 0)).toArray();
            return ActionResult.fail("town_build_missing_" + type.id(), have);
        }
        TownDefense d = party.company().town().defense;
        d.buildings.removeIf(b -> b.type().equals(type.id()) && b.dimension().equals(dimension)
                && Math.abs(b.x() - pos.getX()) <= type.radius() && Math.abs(b.z() - pos.getZ()) <= type.radius());
        d.buildings.add(new Building(type.id(), dimension, pos.getX(), pos.getY(), pos.getZ(), true, 1,
                counts.getOrDefault(type.capacityGroup(), 0)));
        CompanyManager.refreshAll(mod.server(), party);
        CompanyManager.recountBeds(mod.server(), party.company());
        player.serverLevel().sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 20, 2, 1, 2, 0.02);
        mod.markDirty();
        return ActionResult.ok("town_build_ok", "caricraft.building." + type.id());
    }

    /** Cada día: vuelve a mirar las construcciones (si su zona está cargada) y marca en ruinas las que ya no cumplen. */
    public static void recheck(CaricraftServer mod, Party party) {
        TownDefense d = party.company().town().defense;
        for (int i = 0; i < d.buildings.size(); i++) {
            Building b = d.buildings.get(i);
            BuildingType type = BuildingType.byId(b.type());
            ServerLevel level = CompanyManager.levelOf(mod.server(), b.dimension());
            BlockPos pos = new BlockPos(b.x(), b.y(), b.z());
            if (type == null || level == null || !level.isLoaded(pos)) {
                continue;
            }
            Map<String, Integer> counts = scan(level, pos, b.radius());
            d.buildings.set(i, b.withState(type.missing(counts).isEmpty(), counts.getOrDefault(type.capacityGroup(), 0)));
        }
    }

    /** Amplía una construcción (+2 bloques de radio, hasta el tamaño 4): más zona y más trabajo. Cuesta 150 Carins por tamaño. */
    public static ActionResult expand(CaricraftServer mod, ServerPlayer player, String key) {
        Party party = mod.core().partyOf(player.getUUID());
        if (party == null) {
            return ActionResult.fail("company_no_village");
        }
        TownDefense d = party.company().town().defense;
        for (int i = 0; i < d.buildings.size(); i++) {
            Building b = d.buildings.get(i);
            if (!b.key().equals(key)) {
                continue;
            }
            long cost = b.expandCost();
            if (cost <= 0) {
                return ActionResult.fail("town_expand_max");
            }
            EconomyService.Result paid = mod.core().economy().debit(party.wallet(), cost, "village_expand", b.type());
            if (paid == EconomyService.Result.INSUFFICIENT_FUNDS) {
                return ActionResult.fail("insufficient_funds", cost - party.wallet().balance());
            }
            if (paid != EconomyService.Result.OK) {
                return ActionResult.fail("invalid_amount");
            }
            Building bigger = b.withSize(b.size() + 1);
            ServerLevel level = CompanyManager.levelOf(mod.server(), b.dimension());
            BuildingType type = b.kind();
            BlockPos pos = new BlockPos(b.x(), b.y(), b.z());
            if (level != null && type != null && level.isLoaded(pos)) {
                Map<String, Integer> counts = scan(level, pos, bigger.radius());
                bigger = bigger.withState(type.missing(counts).isEmpty(), counts.getOrDefault(type.capacityGroup(), 0));
            }
            d.buildings.set(i, bigger);
            CompanyManager.refreshAll(mod.server(), party);
            mod.markDirty();
            return ActionResult.ok("town_expanded", "caricraft.building." + b.type(), bigger.size(), bigger.radius(), cost);
        }
        return ActionResult.fail("invalid_request");
    }

    /** Construcción en buen estado del tipo pedido más cercana a un punto (para el puesto de un oficio), o {@code null}. */
    public static Building nearest(Party party, BuildingType type, String dimension, int x, int z) {
        Building best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Building b : party.company().town().defense.buildings) {
            if (!b.ok() || !b.type().equals(type.id()) || !b.dimension().equals(dimension)) {
                continue;
            }
            double distance = Math.pow(b.x() - x, 2) + Math.pow(b.z() - z, 2);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = b;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ curar

    /** Cura a todos los aldeanos cargados: 2 Carins por corazón que falte (el doble en un asedio). */
    public static ActionResult healAll(CaricraftServer mod, ServerPlayer player) {
        Party party = mod.core().partyOf(player.getUUID());
        if (party == null || party.company().village() == null) {
            return ActionResult.fail("company_no_village");
        }
        double missing = 0;
        List<CompanionEntity> hurt = new java.util.ArrayList<>();
        for (Companion c : party.company().companions()) {
            CompanionEntity entity = CompanyManager.entity(mod.server(), c.id());
            if (entity != null && entity.isAlive() && entity.getHealth() < entity.getMaxHealth()) {
                missing += entity.getMaxHealth() - entity.getHealth();
                hurt.add(entity);
            }
        }
        if (hurt.isEmpty()) {
            return ActionResult.fail("town_heal_none");
        }
        long cost = DefenseRules.healCost(missing, party.company().town().defense.raidActive());
        EconomyService.Result paid = mod.core().economy().debit(party.wallet(), cost, "village_heal", "");
        if (paid == EconomyService.Result.INSUFFICIENT_FUNDS) {
            return ActionResult.fail("insufficient_funds", cost - party.wallet().balance());
        }
        if (paid != EconomyService.Result.OK) {
            return ActionResult.fail("invalid_amount");
        }
        for (CompanionEntity entity : hurt) {
            entity.setHealth(entity.getMaxHealth());
            ((ServerLevel) entity.level()).sendParticles(ParticleTypes.HEART, entity.getX(), entity.getY() + 2, entity.getZ(), 4, 0.3, 0.2, 0.3, 0.02);
        }
        return ActionResult.ok("town_healed", hurt.size(), cost);
    }

    /** Coste ahora de curar a todos (0 si nadie está herido). */
    public static long healCost(CaricraftServer mod, Party party) {
        double missing = 0;
        for (Companion c : party.company().companions()) {
            CompanionEntity entity = CompanyManager.entity(mod.server(), c.id());
            if (entity != null && entity.isAlive()) {
                missing += entity.getMaxHealth() - entity.getHealth();
            }
        }
        return DefenseRules.healCost(missing, party.company().town().defense.raidActive());
    }
}
