package com.chicoestudioso.caricraft.server.ranch;

import com.chicoestudioso.caricraft.block.RanchCollectorBlock;
import com.chicoestudioso.caricraft.block.entity.RanchCollectorBlockEntity;
import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.ranch.RanchAssignment;
import com.chicoestudioso.caricraft.core.ranch.RanchMath;
import com.chicoestudioso.caricraft.item.WrenchItem;
import com.chicoestudioso.caricraft.network.HudInfoPayload;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Servidor del Recolector del rancho.
 * <ul>
 *   <li><b>Reparto</b> (cada 2 s): qué rancho va a qué Recolector, con {@link RanchAssignment}.</li>
 *   <li><b>Ausencia</b> (cada segundo): para cada rancho vinculado apunta el último momento en que su chunk funcionaba
 *   ({@link RanchData}). Cuando vuelve a funcionar tras un hueco, ese hueco (con tope) es tiempo parado; si su Recolector
 *   está funcionando, mete ahí el botín de ese tiempo y avisa al dúo. Si el Recolector sigue descargado, lo deja pendiente
 *   para cuando cargue. Así solo cuenta el tiempo en que el rancho de verdad no soltaba nada.</li>
 *   <li><b>Aspirado</b> (cada segundo, desde el propio Recolector): recoge lo que sueltan los Pokémon en la zona de sus
 *   ranchos.</li>
 *   <li><b>Llave</b>: clic en un rancho para elegirlo y clic en un Recolector para vincularlo o desvincularlo.</li>
 * </ul>
 */
public final class RanchCollectors {
    /** Recolectores funcionando en cada dimensión (posiciones empaquetadas), según los ha visto su propio tick. */
    private static final Map<ResourceKey<Level>, Set<Long>> RUNNING = new HashMap<>();
    private static final String TAG_PASTURE = "caricraft_ranch_pasture";
    private static final String TAG_DIM = "caricraft_ranch_dim";
    private static final ResourceLocation PASTURE_BLOCK = ResourceLocation.fromNamespaceAndPath("cobblemon", "pasture");
    /** Marca (etiqueta de entidad, se guarda con el objeto) de lo que ha soltado un Pokémon de un rancho, con el rancho. */
    private static final String DROP_TAG = "caricraft_ranch_drop:";

    private RanchCollectors() {
    }

    public static void register() {
        ServerTickEvents.END_WORLD_TICK.register(RanchCollectors::worldTick);
        ServerEntityEvents.ENTITY_LOAD.register(RanchCollectors::onEntityLoad);
        UseBlockCallback.EVENT.register(RanchCollectors::onUseBlock);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> RUNNING.clear());
    }

    static CaricraftConfig.RanchConfig config() {
        CaricraftServer mod = CaricraftServer.get();
        return mod == null ? new CaricraftConfig.RanchConfig() : mod.core().config().ranch;
    }

    // ================================================================ tick del Recolector (aspirado)

    /** Lo llama cada Recolector una vez por segundo. */
    public static void tickCollector(ServerLevel level, RanchCollectorBlockEntity collector) {
        RUNNING.computeIfAbsent(level.dimension(), key -> new HashSet<>()).add(collector.getBlockPos().asLong());
        CaricraftConfig.RanchConfig config = config();
        RanchPastures pastures = RanchPastures.get();
        if (!config.enabled || !config.vacuum || pastures == null || collector.linked().isEmpty() || collector.isFull()) {
            return;
        }
        for (BlockPos pos : collector.linked()) {
            BlockEntity pasture = level.isLoaded(pos) ? level.getBlockEntity(pos) : null;
            if (pasture == null || !pastures.isPasture(pasture)) {
                continue;
            }
            // Solo lo que han soltado los Pokémon de este rancho: lo de los cultivos, granjas o mobs de al lado se queda.
            String tag = DROP_TAG + pos.asLong();
            AABB area = pastures.area(pasture);
            for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, area, e -> e.isAlive() && e.getTags().contains(tag))) {
                ItemStack rest = collector.insert(item.getItem());
                if (rest.isEmpty()) {
                    item.discard();
                } else {
                    item.setItem(rest);
                }
                if (collector.isFull()) {
                    return;
                }
            }
        }
    }

    /**
     * Marca lo que acaba de soltar un Pokémon de un rancho, con su rancho, para que el Recolector solo coja eso. Solo mira
     * objetos recién creados, sin dueño, en una dimensión con algún Recolector funcionando.
     */
    private static void onEntityLoad(Entity entity, ServerLevel level) {
        if (!(entity instanceof ItemEntity item) || item.getAge() != 0 || item.getOwner() != null) {
            return;
        }
        Set<Long> running = RUNNING.get(level.dimension());
        RanchPastures pastures = RanchPastures.get();
        if (running == null || running.isEmpty() || pastures == null) {
            return;
        }
        CaricraftConfig.RanchConfig config = config();
        if (!config.enabled || !config.vacuum) {
            return;
        }
        BlockPos pasture = pastures.droppedBy(level, item);
        if (pasture != null) {
            item.addTag(DROP_TAG + pasture.asLong());
        }
    }

    /** Se ha roto un Recolector: sus ranchos quedan libres. */
    public static void onBroken(ServerLevel level, BlockPos pos) {
        Set<Long> running = RUNNING.get(level.dimension());
        if (running != null) {
            running.remove(pos.asLong());
        }
        RanchData.get(level).removeCollector(pos.asLong());
    }

    // ================================================================ tick de la dimensión

    private static void worldTick(ServerLevel level) {
        long now = level.getGameTime();
        if (now % 20 != 7) {
            return;
        }
        Set<Long> running = RUNNING.get(level.dimension());
        List<RanchCollectorBlockEntity> collectors = running == null ? List.of() : collectors(level, running);
        CaricraftConfig.RanchConfig config = config();
        if (!collectors.isEmpty() && now % 40 == 7) {
            assign(level, collectors, config, now);
        }
        account(level, config, now);
    }

    /** Los Recolectores que siguen funcionando (y quita los que ya no). */
    private static List<RanchCollectorBlockEntity> collectors(ServerLevel level, Set<Long> running) {
        List<RanchCollectorBlockEntity> found = new ArrayList<>();
        running.removeIf(packed -> {
            BlockPos pos = BlockPos.of(packed);
            if (level.shouldTickBlocksAt(pos) && level.getBlockEntity(pos) instanceof RanchCollectorBlockEntity collector) {
                found.add(collector);
                return false;
            }
            return true;
        });
        return found;
    }

    /** Recalcula a qué Recolector va cada rancho cargado y lo apunta. */
    static void assign(ServerLevel level, List<RanchCollectorBlockEntity> collectors, CaricraftConfig.RanchConfig config, long now) {
        RanchPastures pastures = RanchPastures.get();
        if (!config.enabled || pastures == null) {
            collectors.forEach(c -> c.setLinked(List.of(), 0));
            return;
        }
        int reach = Math.max(config.linkRadius, config.wrenchRange);
        Map<Long, BlockEntity> found = new LinkedHashMap<>();
        Set<Long> scanned = new HashSet<>();
        for (RanchCollectorBlockEntity collector : collectors) {
            BlockPos c = collector.getBlockPos();
            for (int cx = (c.getX() - reach) >> 4; cx <= (c.getX() + reach) >> 4; cx++) {
                for (int cz = (c.getZ() - reach) >> 4; cz <= (c.getZ() + reach) >> 4; cz++) {
                    if (!scanned.add(net.minecraft.world.level.ChunkPos.asLong(cx, cz))) {
                        continue;
                    }
                    LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                    if (chunk == null) {
                        continue;
                    }
                    for (BlockEntity be : chunk.getBlockEntities().values()) {
                        if (pastures.isPasture(be)) {
                            found.put(be.getBlockPos().asLong(), be);
                        }
                    }
                }
            }
        }
        List<RanchAssignment.Collector> inputs = new ArrayList<>();
        Map<Long, RanchCollectorBlockEntity> byPos = new HashMap<>();
        for (RanchCollectorBlockEntity collector : collectors) {
            BlockPos c = collector.getBlockPos();
            byPos.put(c.asLong(), collector);
            inputs.add(new RanchAssignment.Collector(new RanchAssignment.Spot(c.asLong(), c.getX(), c.getY(), c.getZ()),
                    collector.manual(), collector.excluded()));
        }
        List<RanchAssignment.Spot> spots = new ArrayList<>();
        found.forEach((packed, be) -> {
            BlockPos p = be.getBlockPos();
            spots.add(new RanchAssignment.Spot(packed, p.getX(), p.getY(), p.getZ()));
        });
        Map<Long, Long> result = RanchAssignment.assign(inputs, spots, config.linkRadius, config.wrenchRange, config.maxPastures);

        Map<Long, List<BlockPos>> linked = new HashMap<>();
        Map<Long, Integer> pokemon = new HashMap<>();
        RanchData data = RanchData.get(level);
        result.forEach((pasture, collector) -> {
            linked.computeIfAbsent(collector, k -> new ArrayList<>()).add(BlockPos.of(pasture));
            pokemon.merge(collector, pastures.pokemon(found.get(pasture)), Integer::sum);
            RanchData.Link link = data.get(pasture);
            if (link == null) {
                // Recién vinculado: empieza a contar desde ahora (lo de antes no se regala).
                data.put(pasture, new RanchData.Link(collector, now, 0));
            } else if (link.collector() != collector) {
                data.put(pasture, new RanchData.Link(collector, link.lastSeen(), link.pending()));
            }
        });
        // Los ranchos que estos Recolectores ya no tienen (y que se han podido mirar) quedan libres.
        for (Map.Entry<Long, RanchData.Link> entry : new ArrayList<>(data.links().entrySet())) {
            long pasture = entry.getKey();
            if (byPos.containsKey(entry.getValue().collector()) && !result.containsKey(pasture)
                    && (found.containsKey(pasture) || level.isLoaded(BlockPos.of(pasture)))) {
                data.remove(pasture);
            }
        }
        for (RanchCollectorBlockEntity collector : collectors) {
            long key = collector.getBlockPos().asLong();
            List<BlockPos> mine = linked.getOrDefault(key, List.of());
            collector.setLinked(mine, pokemon.getOrDefault(key, 0));
        }
    }

    /** Cuentas de ausencia de los ranchos vinculados de esta dimensión. */
    static void account(ServerLevel level, CaricraftConfig.RanchConfig config, long now) {
        RanchData data = RanchData.get(level);
        if (data.links().isEmpty()) {
            return;
        }
        RanchPastures pastures = RanchPastures.get();
        long minGap = config.minAwaySeconds * 20L;
        long max = RanchMath.maxTicks(config.maxHours);
        PastureLootBridge.Settings loot = null;
        boolean lootRead = false;
        Map<RanchCollectorBlockEntity, int[]> collected = new LinkedHashMap<>();
        for (Map.Entry<Long, RanchData.Link> entry : new ArrayList<>(data.links().entrySet())) {
            long packed = entry.getKey();
            RanchData.Link link = entry.getValue();
            BlockPos pasturePos = BlockPos.of(packed);
            if (!level.isPositionEntityTicking(pasturePos)) {
                // Sigue parado (sus Pokémon solo sueltan cosas si el chunk mueve entidades): el tiempo se cuenta con lastSeen.
                continue;
            }
            BlockPos collectorPos = BlockPos.of(link.collector());
            BlockEntity collectorBe = level.isLoaded(collectorPos) ? level.getBlockEntity(collectorPos) : null;
            if (level.isLoaded(collectorPos) && !(collectorBe instanceof RanchCollectorBlockEntity)) {
                data.remove(packed); // el Recolector ya no está
                continue;
            }
            BlockEntity pasture = level.getBlockEntity(pasturePos);
            if (pastures == null || !pastures.isPasture(pasture)) {
                data.remove(packed); // el rancho ya no está
                continue;
            }
            long away = RanchMath.away(link.lastSeen(), now, minGap);
            long pending = away > 0 ? RanchMath.addPending(link.pending(), away, max) : link.pending();
            RanchCollectorBlockEntity collector = collectorBe instanceof RanchCollectorBlockEntity c && level.shouldTickBlocksAt(collectorPos) ? c : null;
            if (pending > 0 && collector != null) {
                if (config.enabled) {
                    if (!lootRead) {
                        loot = PastureLootBridge.settings();
                        lootRead = true;
                    }
                    if (loot != null && !collector.isFull()) {
                        int n = pastures.catchUp(level, pasture, pending, loot, config.awayMultiplier, level.random,
                                stack -> stack.getCount() - collector.insert(stack).getCount());
                        int[] sum = collected.computeIfAbsent(collector, k -> new int[2]);
                        sum[0] += n;
                        sum[1] = (int) Math.max(sum[1], pending / 20);
                    }
                }
                pending = 0;
            }
            data.put(packed, new RanchData.Link(link.collector(), now, pending));
        }
        collected.forEach((collector, sum) -> {
            if (sum[0] > 0) {
                collector.recordAway(sum[0], now);
                announce(level, collector, sum[0], sum[1]);
            }
        });
    }

    /** Aviso al dúo del dueño: cuánto ha guardado y de cuánto tiempo parado. */
    private static void announce(ServerLevel level, RanchCollectorBlockEntity collector, int items, int seconds) {
        CaricraftServer mod = CaricraftServer.get();
        UUID owner = collector.owner();
        if (mod == null || owner == null) {
            return;
        }
        List<String> args = seconds >= 3600
                ? List.of(String.valueOf(items), String.valueOf(seconds / 3600))
                : List.of(String.valueOf(items), String.valueOf(Math.max(1, seconds / 60)));
        String key = seconds >= 3600 ? "caricraft.notify.ranch_away_hours" : "caricraft.notify.ranch_away_minutes";
        notifyOwner(mod, level, owner, key, args);
        if (collector.isFull()) {
            notifyOwner(mod, level, owner, "caricraft.notify.ranch_full", List.of());
        }
    }

    private static void notifyOwner(CaricraftServer mod, ServerLevel level, UUID owner, String key, List<String> args) {
        if (mod.core().partyOf(owner) != null) {
            mod.notifyParty(owner, key, args);
            return;
        }
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(owner);
        if (player != null) {
            mod.notify(player, true, key, args);
        }
    }

    // ================================================================ llave inglesa

    private static boolean isPastureBlock(BlockState state) {
        return PASTURE_BLOCK.equals(BuiltInRegistries.BLOCK.getKey(state.getBlock()));
    }

    private static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || !(stack.getItem() instanceof WrenchItem) || player.isSpectator()) {
            return InteractionResult.PASS;
        }
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        boolean collector = state.getBlock() instanceof RanchCollectorBlock;
        if (!collector && !isPastureBlock(state)) {
            return InteractionResult.PASS;
        }
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }
        if (!config().enabled) {
            serverPlayer.displayClientMessage(Component.translatable("caricraft.ranch.disabled"), true);
            return InteractionResult.SUCCESS;
        }
        if (collector) {
            if (server.getBlockEntity(pos) instanceof RanchCollectorBlockEntity be) {
                clickCollector(server, serverPlayer, stack, be);
            }
        } else {
            clickPasture(server, serverPlayer, stack, pos);
        }
        return InteractionResult.SUCCESS;
    }

    private static void clickPasture(ServerLevel level, ServerPlayer player, ItemStack wrench, BlockPos clicked) {
        RanchPastures pastures = RanchPastures.get();
        BlockPos base = pastures == null ? null : pastures.pastureAt(level, clicked);
        if (base == null) {
            player.displayClientMessage(Component.translatable("caricraft.ranch.no_cobblemon"), true);
            return;
        }
        CustomData.update(DataComponents.CUSTOM_DATA, wrench, tag -> {
            tag.putLong(TAG_PASTURE, base.asLong());
            tag.putString(TAG_DIM, level.dimension().location().toString());
        });
        RanchData.Link link = RanchData.get(level).get(base.asLong());
        Component current = link == null ? Component.translatable("caricraft.ranch.selected_free")
                : Component.translatable("caricraft.ranch.selected_linked", coords(BlockPos.of(link.collector())));
        player.displayClientMessage(Component.translatable("caricraft.ranch.selected", current), true);
        level.playSound(null, clicked, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.4F, 1.4F);
    }

    private static void clickCollector(ServerLevel level, ServerPlayer player, ItemStack wrench, RanchCollectorBlockEntity collector) {
        CompoundTag tag = wrench.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CaricraftConfig.RanchConfig config = config();
        if (!tag.contains(TAG_PASTURE) || !level.dimension().location().toString().equals(tag.getString(TAG_DIM))) {
            player.displayClientMessage(summary(collector, config), true);
            return;
        }
        long pasture = tag.getLong(TAG_PASTURE);
        clearSelection(wrench);
        BlockPos pasturePos = BlockPos.of(pasture);
        BlockPos at = collector.getBlockPos();
        long collectorKey = at.asLong();
        RanchData data = RanchData.get(level);
        RanchData.Link link = data.get(pasture);
        boolean mine = (link != null && link.collector() == collectorKey) || collector.linked().contains(pasturePos);
        if (mine) {
            collector.unlinkManually(pasture);
            data.remove(pasture);
            reassign(level, config);
            player.displayClientMessage(Component.translatable("caricraft.ranch.unlinked", coords(pasturePos)), true);
            level.playSound(null, at, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.5F, 1.2F);
            return;
        }
        if (pasturePos.distSqr(at) > (double) config.wrenchRange * config.wrenchRange) {
            player.displayClientMessage(Component.translatable("caricraft.ranch.too_far", config.wrenchRange), true);
            return;
        }
        // El último vínculo a mano manda: se lo quita a los demás Recolectores cargados.
        for (RanchCollectorBlockEntity other : collectors(level, RUNNING.getOrDefault(level.dimension(), new HashSet<>()))) {
            if (other != collector && other.manual().remove(pasture)) {
                other.setChanged();
            }
        }
        collector.linkManually(pasture);
        reassign(level, config);
        if (collector.linked().contains(pasturePos)) {
            player.displayClientMessage(Component.translatable("caricraft.ranch.linked", coords(pasturePos),
                    collector.linked().size(), config.maxPastures), true);
            level.playSound(null, at, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.5F, 1.6F);
        } else {
            collector.manual().remove(pasture);
            collector.setChanged();
            player.displayClientMessage(Component.translatable("caricraft.ranch.no_room", config.maxPastures), true);
        }
    }

    private static void reassign(ServerLevel level, CaricraftConfig.RanchConfig config) {
        Set<Long> running = RUNNING.get(level.dimension());
        if (running != null) {
            assign(level, collectors(level, running), config, level.getGameTime());
        }
    }

    private static void clearSelection(ItemStack wrench) {
        CustomData.update(DataComponents.CUSTOM_DATA, wrench, tag -> {
            tag.remove(TAG_PASTURE);
            tag.remove(TAG_DIM);
        });
        if (wrench.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).isEmpty()) {
            wrench.remove(DataComponents.CUSTOM_DATA);
        }
    }

    /** Si la llave tiene un rancho elegido (para la descripción). */
    public static boolean hasSelection(ItemStack wrench) {
        return wrench.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).contains(TAG_PASTURE);
    }

    private static Component summary(RanchCollectorBlockEntity collector, CaricraftConfig.RanchConfig config) {
        return Component.translatable("caricraft.ranch.summary", collector.linked().size(), config.maxPastures,
                collector.pokemon(), collector.fillPercent());
    }

    private static Component coords(BlockPos pos) {
        return Component.literal(pos.getX() + " " + pos.getY() + " " + pos.getZ());
    }

    // ================================================================ HUD

    /** Lo que enseña el HUD al mirar un Recolector. */
    public static HudInfoPayload collectorHud(RanchCollectorBlockEntity collector) {
        CaricraftConfig.RanchConfig config = config();
        String key = "";
        List<String> args = List.of();
        if (!config.enabled) {
            key = "caricraft.ranch.hud.disabled";
        } else if (RanchPastures.get() == null) {
            key = "caricraft.ranch.hud.no_cobblemon";
        } else if (!PastureLootBridge.installed()) {
            key = "caricraft.ranch.hud.no_pastureloot";
        } else if (collector.lastAway() > 0) {
            key = "caricraft.ranch.hud.last_away";
            args = List.of(String.valueOf(collector.lastAway()));
        }
        return new HudInfoPayload(collector.getBlockPos(), HudInfoPayload.RANCH, collector.usedSlots(), RanchCollectorBlockEntity.SIZE,
                collector.linked().size(), config.maxPastures, collector.isFull() ? 1 : 0, false, collector.pokemon(),
                new HudInfoPayload.Detail(key, args));
    }

    /** Lo que enseña el HUD al mirar un rancho de Cobblemon (a qué Recolector va), o {@code null} si no es un rancho. */
    public static HudInfoPayload pastureHud(ServerLevel level, BlockEntity be) {
        RanchPastures pastures = RanchPastures.get();
        if (pastures == null || !pastures.isPasture(be)) {
            return null;
        }
        BlockPos pos = be.getBlockPos();
        RanchData.Link link = config().enabled ? RanchData.get(level).get(pos.asLong()) : null;
        HudInfoPayload.Detail detail;
        if (link == null) {
            detail = new HudInfoPayload.Detail("caricraft.ranch.hud.pasture_free", List.of());
        } else {
            BlockPos c = BlockPos.of(link.collector());
            detail = new HudInfoPayload.Detail("caricraft.ranch.hud.pasture_linked",
                    List.of(String.valueOf(c.getX()), String.valueOf(c.getY()), String.valueOf(c.getZ())));
        }
        return new HudInfoPayload(pos, HudInfoPayload.PASTURE, 0, 0, 0, 0, link == null ? 0 : 1, false, pastures.pokemon(be), detail);
    }
}
