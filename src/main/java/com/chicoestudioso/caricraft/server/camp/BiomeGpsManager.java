package com.chicoestudioso.caricraft.server.camp;

import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.CaricraftCore;
import com.chicoestudioso.caricraft.core.camp.BiomeGps;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import com.mojang.datafixers.util.Pair;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Parte de servidor del GPS de biomas de CariCamp. Busca el bioma más cercano como {@code /locate biome} (cada 32 bloques
 * en horizontal y 64 en vertical), pero en un hilo aparte para no frenar el servidor: el generador de biomas se puede
 * consultar desde otros hilos (lo hace la generación del mundo). El resultado vuelve al hilo del servidor, que cobra, fija el
 * destino y avisa al jugador.
 */
public final class BiomeGpsManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("Caricraft Mod");
    private static final int HORIZONTAL_STEP = 32;
    private static final int VERTICAL_STEP = 64;
    /** Biomas que pueden salir en cada dimensión (no cambian salvo con /reload de datapacks). */
    private static final Map<ResourceKey<Level>, List<String>> BIOMES = new ConcurrentHashMap<>();

    private BiomeGpsManager() {
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> BIOMES.clear());
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> BIOMES.clear());
    }

    /** Ids de los biomas que pueden salir en la dimensión de ese mundo, en orden. */
    public static List<String> biomes(ServerLevel level) {
        return BIOMES.computeIfAbsent(level.dimension(), key -> level.getChunkSource().getGenerator().getBiomeSource().possibleBiomes()
                .stream()
                .map(holder -> holder.unwrapKey().map(k -> k.location().toString()).orElse(null))
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .toList());
    }

    /** Vista para el móvil. {@code withBiomes}: manda la lista de biomas (solo con CariCamp abierto). */
    public static PhoneSnapshot.BiomeGpsView view(CaricraftServer mod, ServerPlayer player, boolean withBiomes) {
        BiomeGps gps = mod.core().biomeGps();
        if (!gps.enabled()) {
            return new PhoneSnapshot.BiomeGpsView(false, null, false, 0, 0, 0, List.of());
        }
        UUID uuid = player.getUUID();
        BiomeGps.Target target = gps.target(uuid);
        PhoneSnapshot.PositionView position = target == null ? null
                : new PhoneSnapshot.PositionView("", "", target.dimension(), target.biome(), target.x() + 0.5, target.y(), target.z() + 0.5);
        return new PhoneSnapshot.BiomeGpsView(true, position, gps.searching(uuid), gps.cooldownEndsAt(uuid), gps.cost(), gps.radius(),
                withBiomes ? biomes(player.serverLevel()) : List.of());
    }

    /** Busca el bioma más cercano a {@code biomeId} en la dimensión del jugador. */
    public static ActionResult find(CaricraftServer mod, ServerPlayer player, String biomeId) {
        CaricraftCore core = mod.core();
        UUID uuid = player.getUUID();
        Party party = core.partyOf(uuid);
        ServerLevel level = player.serverLevel();
        ActionResult begin = core.biomeGps().begin(party, uuid, biomeId, biomes(level), core.camp().hasApp(party));
        if (!begin.success()) {
            return begin;
        }
        ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, ResourceLocation.parse(biomeId));
        BiomeSource source = level.getChunkSource().getGenerator().getBiomeSource();
        Climate.Sampler sampler = level.getChunkSource().randomState().sampler();
        BlockPos from = player.blockPosition();
        int radius = core.biomeGps().radius();
        String dimension = level.dimension().location().toString();
        CompletableFuture
                .supplyAsync(() -> source.findClosestBiome3d(from, radius, HORIZONTAL_STEP, VERTICAL_STEP, holder -> holder.is(key), sampler, level),
                        Util.backgroundExecutor())
                .whenComplete((found, error) -> mod.server().execute(() -> complete(mod, uuid, biomeId, dimension, from, found, error)));
        return begin;
    }

    private static void complete(CaricraftServer mod, UUID uuid, String biomeId, String dimension, BlockPos from,
                                 Pair<BlockPos, Holder<Biome>> found, Throwable error) {
        if (error != null) {
            LOGGER.warn("[Caricraft] El GPS de biomas no ha podido buscar {}", biomeId, error);
        }
        CaricraftCore core = mod.core();
        int[] pos = error != null || found == null ? null
                : new int[]{found.getFirst().getX(), found.getFirst().getY(), found.getFirst().getZ()};
        ActionResult result = core.biomeGps().finish(core.partyOf(uuid), uuid, biomeId, dimension, pos, from.getX(), from.getZ());
        if (result.success()) {
            mod.markDirty();
        }
        ServerPlayer player = mod.server().getPlayerList().getPlayer(uuid);
        if (player != null) {
            mod.notify(player, result.success(), result.key(), result.args());
            mod.sendSnapshot(player);
        }
    }

    /** Quita el destino del GPS. */
    public static ActionResult clear(CaricraftServer mod, ServerPlayer player) {
        return mod.core().biomeGps().clear(player.getUUID());
    }

    /**
     * Hace que la brújula que lleva en la mano apunte al bioma (como una brújula magnetizada, sin piedra imán). Si lleva
     * varias juntas, apunta una y la deja aparte.
     */
    public static ActionResult pointCompass(CaricraftServer mod, ServerPlayer player) {
        BiomeGps.Target target = mod.core().biomeGps().target(player.getUUID());
        if (target == null) {
            return ActionResult.fail("gps_no_target");
        }
        InteractionHand hand = player.getMainHandItem().is(Items.COMPASS) ? InteractionHand.MAIN_HAND
                : player.getOffhandItem().is(Items.COMPASS) ? InteractionHand.OFF_HAND : null;
        ResourceLocation dimensionId = ResourceLocation.tryParse(target.dimension());
        if (hand == null || dimensionId == null) {
            return ActionResult.fail("gps_no_compass");
        }
        ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, dimensionId);
        ItemStack held = player.getItemInHand(hand);
        ItemStack compass = held.getCount() > 1 ? held.split(1) : held;
        compass.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(
                Optional.of(GlobalPos.of(dimension, new BlockPos(target.x(), target.y(), target.z()))), false));
        compass.set(DataComponents.ITEM_NAME, Component.translatable("caricraft.camp.gps.compass_name",
                Component.translatable(BiomeGps.nameKey(target.biome()))));
        if (compass != held && !player.getInventory().add(compass)) {
            player.drop(compass, false);
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 1.0F, 1.0F);
        player.containerMenu.broadcastChanges();
        return ActionResult.ok("gps_compass", BiomeGps.nameKey(target.biome()));
    }
}
