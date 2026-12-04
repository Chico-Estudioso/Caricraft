package com.chicoestudioso.caricraft.server.graves;

import com.chicoestudioso.caricraft.CaricraftMod;
import com.chicoestudioso.caricraft.block.ModBlocks;
import com.chicoestudioso.caricraft.block.PlayerGraveBlock;
import com.chicoestudioso.caricraft.block.entity.PlayerGraveBlockEntity;
import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.graves.GraveRules;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.core.party.PlayerProfile;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Lápidas del jugador. Al morir, lo que de verdad cae al suelo (después de que otros mods como Lenient Death se queden lo
 * que quieran conservar, y sin el CariPhone, que vuelve solo) se guarda en una lápida en vez de quedarse tirado. Funciona
 * mirando las entidades de objeto que aparecen durante la muerte, sin tocar cómo se sueltan, así que convive con cualquier
 * mod que cambie qué se queda en el inventario.
 *
 * <p>Si no hay sitio para la lápida, los objetos se quedan en el suelo como siempre: nunca se borra nada.
 */
public final class PlayerGraves {
    /** Ticks entre dos repasos de la última posición en el suelo de cada jugador (para las muertes en el vacío). */
    private static final int GROUND_EVERY = 20;
    /** Lápidas como mucho en la app. */
    private static final int MAX_VIEW = 20;
    /** Última posición con los pies en el suelo de cada jugador conectado. */
    private static final Map<UUID, GlobalPos> LAST_GROUND = new HashMap<>();

    /** Muerte que se está guardando ahora mismo (en el hilo del servidor; una muerte no se cruza con otra). */
    private static Capture capture;

    private record SlotCopy(int slot, ItemStack copy) {
    }

    private static final class Capture {
        final ServerPlayer player;
        final int tick;
        final IdentityHashMap<ItemStack, Integer> slots = new IdentityHashMap<>();
        final List<SlotCopy> copies = new ArrayList<>();
        final List<ItemEntity> drops = new ArrayList<>();

        Capture(ServerPlayer player, int tick) {
            this.player = player;
            this.tick = tick;
        }
    }

    private PlayerGraves() {
    }

    public static void register() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            Capture c = capture;
            if (c != null && entity instanceof ItemEntity item && level == c.player.serverLevel()
                    && level.getServer().getTickCount() == c.tick && item.distanceToSqr(c.player) < 64 * 64) {
                c.drops.add(item);
            }
        });
    }

    public static void forget(UUID player) {
        LAST_GROUND.remove(player);
    }

    public static void clear() {
        LAST_GROUND.clear();
        capture = null;
    }

    /** Cada tick: apunta dónde pisa suelo cada jugador (cada segundo) y suelta una captura que se quedara colgada. */
    public static void tick(MinecraftServer server) {
        if (capture != null && capture.tick != server.getTickCount()) {
            capture = null;
        }
        if (server.getTickCount() % GROUND_EVERY != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.onGround() && !player.isSpectator() && !player.isPassenger() && player.isAlive()) {
                LAST_GROUND.put(player.getUUID(), GlobalPos.of(player.level().dimension(), player.blockPosition()));
            }
        }
    }

    // ---------------------------------------------------------------- muerte

    /** Desde el mixin, al empezar {@code ServerPlayer.die}: si toca lápida, apunta de qué hueco sale cada objeto. */
    public static void beginDeath(ServerPlayer player) {
        capture = null;
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null || player.isSpectator()) {
            return;
        }
        boolean personal = mod.core().state().profile(player.getUUID()).map(PlayerProfile::gravesEnabled).orElse(true);
        boolean keep = player.serverLevel().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY);
        if (!GraveRules.shouldPlace(mod.core().config().graves.enabled, personal, keep)) {
            return;
        }
        Capture c = new Capture(player, player.server.getTickCount());
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty()) {
                c.slots.put(stack, i);
                c.copies.add(new SlotCopy(i, stack.copy()));
            }
        }
        capture = c;
    }

    /** Desde el mixin, al terminar {@code ServerPlayer.die}: mete lo que ha caído en una lápida. */
    public static void endDeath(ServerPlayer player) {
        Capture c = capture;
        capture = null;
        if (c == null || c.player != player) {
            return;
        }
        try {
            place(c);
        } catch (RuntimeException e) {
            // Si algo falla, los objetos siguen en el suelo: no se pierde nada.
            CaricraftMod.LOGGER.error("No se pudo poner la lápida de {}", player.getGameProfile().getName(), e);
        }
    }

    private static void place(Capture c) {
        ServerPlayer player = c.player;
        List<ItemEntity> drops = c.drops.stream().filter(e -> !e.isRemoved() && !e.getItem().isEmpty()).toList();
        if (drops.isEmpty()) {
            return;
        }
        CaricraftServer mod = CaricraftServer.get();
        CaricraftConfig.GravesConfig config = mod.core().config().graves;
        ServerLevel level = player.serverLevel();
        BlockPos spot = spotNear(level, start(level, player), config.searchRadius);
        if (spot == null) {
            // Sin sitio donde murió (o en el vacío sin suelo conocido): junto al punto de reaparición.
            ServerLevel respawn = player.server.getLevel(player.getRespawnDimension());
            BlockPos bed = player.getRespawnPosition();
            if (respawn == null || bed == null) {
                respawn = player.server.overworld();
                bed = respawn.getSharedSpawnPos();
            }
            level = respawn;
            spot = spotNear(level, bed, config.searchRadius);
        }
        if (spot == null) {
            player.sendSystemMessage(Component.translatable("caricraft.graves.no_room").withStyle(ChatFormatting.RED));
            return;
        }
        BlockState state = ModBlocks.PLAYER_GRAVE.defaultBlockState().setValue(PlayerGraveBlock.FACING, player.getDirection().getOpposite());
        if (!level.setBlock(spot, state, 3) || !(level.getBlockEntity(spot) instanceof PlayerGraveBlockEntity grave)) {
            return;
        }
        List<PlayerGraveBlockEntity.Entry> entries = new ArrayList<>();
        boolean[] used = new boolean[c.copies.size()];
        for (ItemEntity drop : drops) {
            ItemStack stack = drop.getItem();
            Integer slot = c.slots.get(stack);
            entries.add(new PlayerGraveBlockEntity.Entry(slot != null ? slot : slotOf(c.copies, used, stack), stack.copy()));
            drop.discard();
        }
        long now = System.currentTimeMillis();
        grave.fill(player.getUUID(), player.getGameProfile().getName(), now, entries);
        String dimension = level.dimension().location().toString();
        GraveData.get(player.server).add(new GraveData.Grave(player.getUUID(), player.getGameProfile().getName(), dimension, spot, now,
                entries.size()));
        level.playSound(null, spot, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 1.0f, 0.8f);
        player.sendSystemMessage(Component.translatable("caricraft.graves.placed", entries.size(), spot.getX(), spot.getY(), spot.getZ(),
                dimensionName(dimension)).withStyle(ChatFormatting.GOLD));
        mod.sendPartySnapshots(player.getUUID());
    }

    /** De dónde se empieza a buscar sitio: donde murió, o, si cayó al vacío, el último suelo que pisó (o la superficie). */
    private static BlockPos start(ServerLevel level, ServerPlayer player) {
        BlockPos pos = player.blockPosition();
        if (pos.getY() >= level.getMinBuildHeight()) {
            return pos;
        }
        GlobalPos last = LAST_GROUND.get(player.getUUID());
        if (last != null && last.dimension().equals(level.dimension())) {
            return last.pos();
        }
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
        return top > level.getMinBuildHeight() ? new BlockPos(pos.getX(), top, pos.getZ()) : null;
    }

    private static BlockPos spotNear(ServerLevel level, BlockPos origin, int radius) {
        if (origin == null) {
            return null;
        }
        GraveRules.Spot spot = GraveRules.find(origin.getX(), origin.getY(), origin.getZ(), level.getMinBuildHeight(),
                level.getMaxBuildHeight() - 1, radius, (x, y, z) -> kind(level, new BlockPos(x, y, z)));
        return spot == null ? null : new BlockPos(spot.x(), spot.y(), spot.z());
    }

    /** Si cabe una lápida en esa posición: hueco libre, con líquido, o nada (sólido, con datos, fuera del borde). */
    private static int kind(ServerLevel level, BlockPos pos) {
        if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)) {
            return GraveRules.BLOCKED;
        }
        BlockState state = level.getBlockState(pos);
        if (state.hasBlockEntity()) {
            return GraveRules.BLOCKED;
        }
        if (state.isAir()) {
            return GraveRules.GOOD;
        }
        if (!state.canBeReplaced()) {
            return GraveRules.BLOCKED;
        }
        return state.getFluidState().isEmpty() ? GraveRules.GOOD : GraveRules.FLUID;
    }

    /** Hueco de un objeto que otro mod copió al soltarlo: el primero igual que aún no se ha usado, o -1. */
    private static int slotOf(List<SlotCopy> copies, boolean[] used, ItemStack stack) {
        for (int i = 0; i < copies.size(); i++) {
            if (!used[i] && ItemStack.matches(copies.get(i).copy(), stack)) {
                used[i] = true;
                return copies.get(i).slot();
            }
        }
        return -1;
    }

    // ---------------------------------------------------------------- recoger

    /** Clic derecho en la lápida: su dueño (o su compañero de dúo) se lleva lo que guarda y la lápida desaparece. */
    public static void open(ServerPlayer player, BlockPos pos, PlayerGraveBlockEntity grave) {
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null) {
            return;
        }
        UUID owner = grave.owner();
        Party ownerParty = owner == null ? null : mod.core().partyOf(owner);
        Party openerParty = mod.core().partyOf(player.getUUID());
        boolean admin = player.isCreative() && player.hasPermissions(2);
        if (!admin && !GraveRules.canOpen(owner, player.getUUID(), ownerParty == null ? null : ownerParty.id(),
                openerParty == null ? null : openerParty.id(), mod.core().config().graves.duoAccess)) {
            player.displayClientMessage(Component.translatable("caricraft.graves.not_yours", grave.ownerName()), true);
            return;
        }
        List<PlayerGraveBlockEntity.Entry> entries = grave.take();
        boolean own = player.getUUID().equals(owner);
        Inventory inventory = player.getInventory();
        int[] wanted = new int[entries.size()];
        for (int i = 0; i < wanted.length; i++) {
            wanted[i] = own ? entries.get(i).slot() : -1;
        }
        boolean[] occupied = new boolean[inventory.getContainerSize()];
        for (int i = 0; i < occupied.length; i++) {
            occupied[i] = !inventory.getItem(i).isEmpty();
        }
        int[] plan = GraveRules.restoreSlots(wanted, occupied);
        int dropped = 0;
        for (int i = 0; i < entries.size(); i++) {
            ItemStack stack = entries.get(i).stack().copy();
            if (plan[i] >= 0) {
                inventory.setItem(plan[i], stack);
                continue;
            }
            inventory.add(stack);
            if (!stack.isEmpty()) {
                // Inventario lleno: lo que no cabe, a los pies (sin esperar para cogerlo).
                ItemEntity item = new ItemEntity(player.level(), player.getX(), player.getY() + 0.2, player.getZ(), stack);
                item.setNoPickUpDelay();
                player.level().addFreshEntity(item);
                dropped++;
            }
        }
        inventory.setChanged();
        player.containerMenu.broadcastChanges();
        player.level().removeBlock(pos, false);
        player.level().playSound(null, pos, SoundEvents.ARMOR_EQUIP_GENERIC.value(), SoundSource.PLAYERS, 1.0f, 1.0f);
        player.displayClientMessage(Component.translatable(dropped > 0 ? "caricraft.graves.recovered_full" : "caricraft.graves.recovered",
                entries.size(), dropped), true);
        if (!own && owner != null) {
            ServerPlayer ownerOnline = player.server.getPlayerList().getPlayer(owner);
            if (ownerOnline != null) {
                mod.notify(ownerOnline, true, "caricraft.notify.grave_partner_recovered", List.of(player.getGameProfile().getName()));
            }
        }
        mod.sendPartySnapshots(player.getUUID());
        if (owner != null && !own) {
            mod.sendPartySnapshots(owner);
        }
    }

    /** La lápida de esa posición ya no está (recogida o quitada): fuera de la app. */
    public static void forget(ServerLevel level, BlockPos pos) {
        GraveData.get(level.getServer()).remove(level.dimension().location().toString(), pos);
    }

    // ---------------------------------------------------------------- app

    /** Encender o apagar las lápidas de este jugador (app Lápidas). */
    public static ActionResult toggle(CaricraftServer mod, ServerPlayer player) {
        if (!mod.core().config().graves.enabled) {
            return ActionResult.fail("graves_disabled");
        }
        PlayerProfile profile = mod.core().state().profile(player.getUUID()).orElse(null);
        if (profile == null) {
            return ActionResult.fail("no_profile");
        }
        profile.setGravesEnabled(!profile.gravesEnabled());
        mod.markDirty();
        return ActionResult.ok(profile.gravesEnabled() ? "graves_on" : "graves_off");
    }

    public static PhoneSnapshot.GravesView view(CaricraftServer mod, ServerPlayer player, Party party) {
        CaricraftConfig.GravesConfig config = mod.core().config().graves;
        boolean on = mod.core().state().profile(player.getUUID()).map(PlayerProfile::gravesEnabled).orElse(true);
        UUID viewer = player.getUUID();
        List<PhoneSnapshot.GraveEntryView> graves = GraveData.get(player.server).all().stream()
                .filter(g -> g.owner().equals(viewer) || config.duoAccess && party != null && party.members().contains(g.owner()))
                .sorted(Comparator.comparingLong(GraveData.Grave::time).reversed())
                .limit(MAX_VIEW)
                .map(g -> new PhoneSnapshot.GraveEntryView(g.ownerName(), g.owner().equals(viewer), g.dimension(), g.pos().getX(),
                        g.pos().getY(), g.pos().getZ(), g.time(), g.items()))
                .toList();
        return new PhoneSnapshot.GravesView(config.enabled, on, config.duoAccess, graves);
    }

    private static Component dimensionName(String dimension) {
        return Component.translatableWithFallback("caricraft.dimension." + dimension.replace(':', '.'), dimension);
    }
}
