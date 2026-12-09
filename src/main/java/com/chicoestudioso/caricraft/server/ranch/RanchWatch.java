package com.chicoestudioso.caricraft.server.ranch;

import com.chicoestudioso.caricraft.CaricraftMod;
import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.ranch.BreedingClock;
import com.chicoestudioso.caricraft.network.RanchEggsPayload;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Pestaña Ranchos del CobbleCentro: vincular ranchos de Cobblemon y ver desde el CariPhone su crianza con Cobbreeding
 * (huevos, datos de cada huevo, cuánto falta para el siguiente) y sacar o tirar huevos. No mete ni saca Pokémon.
 * <p>
 * De dónde salen los datos: con el rancho cargado y funcionando, del propio rancho; descargado, de lo que Cobbreeding
 * guarda en memoria (si lo ha visto en esta sesión: su reloj sigue contando y se pone al día al cargarse) o, si no, de los
 * huevos guardados en el chunk, leídos del disco sin cargarlo. Sacar o tirar un huevo carga el chunk un momento para
 * tocar el rancho de verdad (así el huevo no puede volver al cargarse).
 */
public final class RanchWatch {
    /** Distancia a la que vale «el rancho que miras». */
    private static final double REACH = 8;
    /** Si no se mira ninguno, el más cercano a esta distancia. */
    private static final int NEAR = 5;
    /** Cada cuánto se vuelve a leer del disco un rancho descargado (ms). */
    private static final long DISK_TTL = 30_000;

    /** Lo último que se vio de cada rancho cargado (clave del vínculo → datos). */
    private static final Map<String, Seen> SEEN = new ConcurrentHashMap<>();
    /** Huevos leídos del guardado de ranchos descargados. */
    private static final Map<String, Saved> SAVED = new ConcurrentHashMap<>();
    /** Ranchos cuyo guardado se está leyendo ahora mismo. */
    private static final Set<String> READING = ConcurrentHashMap.newKeySet();

    private record Seen(RanchBreeding.Pasture pasture, long at) {
    }

    /** Huevos guardados en el chunk ({@code gone} = ya no hay rancho ahí). */
    private record Saved(List<ItemStack> eggs, boolean gone, long readAt) {
    }

    private RanchWatch() {
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            SEEN.clear();
            SAVED.clear();
            READING.clear();
        });
    }

    /**
     * Una acción de la pestaña: {@code list}, {@code link}, {@code unlink} (arg = clave), {@code take} o {@code trash}
     * (arg = «clave#hueco»). Siempre responde con la lista; {@code list} no avisa de nada.
     */
    public static ActionResult act(CaricraftServer mod, ServerPlayer player, String op, String arg) {
        if (RanchPastures.get() == null || RanchBreeding.get() == null) {
            return "list".equals(op) ? null : ActionResult.fail("ranch_no_cobblemon");
        }
        ActionResult result = switch (op) {
            case "list" -> null;
            case "link" -> link(mod, player);
            case "unlink" -> unlink(mod, player, arg);
            case "take", "trash" -> egg(mod, player, arg, "take".equals(op));
            default -> ActionResult.fail("invalid_request");
        };
        send(mod, player);
        return result;
    }

    // ---------------------------------------------------------------- acciones

    private static ActionResult link(CaricraftServer mod, ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos pasture = lookedAt(level, player);
        if (pasture == null) {
            return ActionResult.fail("ranch_link_none");
        }
        RanchWatchData data = RanchWatchData.get(mod.server());
        String key = new BreedingClock.Link(level.dimension().location().toString(), pasture.getX(), pasture.getY(), pasture.getZ()).key();
        List<String> links = data.links(player.getUUID());
        if (links.contains(key)) {
            return ActionResult.fail("ranch_link_already");
        }
        if (links.size() >= BreedingClock.MAX_LINKS) {
            return ActionResult.fail("ranch_link_full", BreedingClock.MAX_LINKS);
        }
        RanchBreeding.Pasture info = RanchBreeding.get().pasture(level.getBlockEntity(pasture));
        if (info == null) {
            return ActionResult.fail("ranch_link_none");
        }
        if (!canTouch(mod, player, info)) {
            return ActionResult.fail("ranch_link_foreign", info.ownerName());
        }
        SEEN.put(key, new Seen(info, level.getGameTime()));
        data.add(player.getUUID(), key);
        return ActionResult.ok("ranch_linked", pasture.getX(), pasture.getY(), pasture.getZ());
    }

    /** El rancho que mira el jugador (su bloque de abajo) o, si no mira ninguno, el más cercano a {@link #NEAR} bloques. */
    private static BlockPos lookedAt(ServerLevel level, ServerPlayer player) {
        RanchPastures pastures = RanchPastures.get();
        HitResult hit = player.pick(REACH, 1.0f, false);
        if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
            BlockPos base = pastures.pastureAt(level, block.getBlockPos());
            if (base != null) {
                return base;
            }
        }
        BlockPos feet = player.blockPosition();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-NEAR, -2, -NEAR), feet.offset(NEAR, 3, NEAR))) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockEntity be = level.getBlockEntity(pos);
            if (be != null && pastures.isPasture(be)) {
                double distance = pos.distSqr(feet);
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = pos.immutable();
                }
            }
        }
        return best;
    }

    private static ActionResult unlink(CaricraftServer mod, ServerPlayer player, String key) {
        return RanchWatchData.get(mod.server()).remove(player.getUUID(), key)
                ? ActionResult.ok("ranch_unlinked") : ActionResult.fail("ranch_not_linked");
    }

    /** Saca un huevo al inventario o lo tira. Carga el chunk un momento si hace falta para tocar el rancho de verdad. */
    private static ActionResult egg(CaricraftServer mod, ServerPlayer player, String arg, boolean take) {
        RanchBreeding breeding = RanchBreeding.get();
        if (!breeding.available()) {
            return ActionResult.fail("ranch_no_breeding");
        }
        int hash = arg.lastIndexOf('#');
        if (hash <= 0) {
            return ActionResult.fail("invalid_request");
        }
        String key = arg.substring(0, hash);
        int slot;
        try {
            slot = Integer.parseInt(arg.substring(hash + 1));
        } catch (NumberFormatException e) {
            return ActionResult.fail("invalid_request");
        }
        if (!RanchWatchData.get(mod.server()).links(player.getUUID()).contains(key)) {
            return ActionResult.fail("ranch_not_linked");
        }
        BreedingClock.Link link = BreedingClock.Link.parse(key);
        ServerLevel level = link == null ? null : level(mod, link.dimension());
        if (level == null) {
            return ActionResult.fail("ranch_gone");
        }
        BlockPos pos = new BlockPos(link.x(), link.y(), link.z());
        level.getChunk(pos.getX() >> 4, pos.getZ() >> 4); // lo carga si estaba descargado
        BlockEntity be = level.getBlockEntity(pos);
        RanchBreeding.Pasture info = be == null ? null : breeding.pasture(be);
        if (info == null || !(be instanceof Container container)) {
            return ActionResult.fail("ranch_gone");
        }
        SEEN.put(key, new Seen(info, level.getGameTime()));
        SAVED.remove(key);
        if (!canTouch(mod, player, info)) {
            return ActionResult.fail("ranch_foreign", info.ownerName());
        }
        if (slot < 0 || slot >= container.getContainerSize()) {
            return ActionResult.fail("ranch_egg_gone");
        }
        ItemStack stack = container.getItem(slot);
        RanchEggsPayload.Egg egg = breeding.egg(stack, slot);
        if (egg == null) {
            return ActionResult.fail("ranch_egg_gone");
        }
        if (take && player.getInventory().getFreeSlot() < 0) {
            return ActionResult.fail("ranch_inventory_full");
        }
        ItemStack removed = stack.copy();
        container.setItem(slot, ItemStack.EMPTY);
        be.setChanged();
        if (container.isEmpty()) {
            clearEggFlag(level, pos);
        }
        String species = egg.species().isEmpty() ? "?" : egg.species();
        if (take) {
            if (!player.getInventory().add(removed) && !removed.isEmpty()) {
                player.drop(removed, false);
            }
            player.containerMenu.broadcastChanges();
            CaricraftMod.LOGGER.info("{} saca un huevo ({}) del rancho {} desde el CobbleCentro", player.getGameProfile().getName(), species, key);
            return ActionResult.ok("ranch_egg_taken", species);
        }
        CaricraftMod.LOGGER.info("{} tira un huevo ({}) del rancho {} desde el CobbleCentro", player.getGameProfile().getName(), species, key);
        return ActionResult.ok("ranch_egg_trashed", species);
    }

    /** Sin huevos, el redil deja de enseñar el huevo (Cobbreeding lo haría en su siguiente vuelta, si está funcionando). */
    private static void clearEggFlag(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        for (Property<?> property : state.getProperties()) {
            if (property instanceof BooleanProperty bool && property.getName().equals("has_egg") && state.getValue(bool)) {
                level.setBlock(pos, state.setValue(bool, false), 3);
                return;
            }
        }
    }

    /**
     * Si el jugador puede vincular el rancho o tocar sus huevos: es suyo (o no tiene dueño), es de alguien de su dúo, tiene
     * un Pokémon dentro o es administrador.
     */
    private static boolean canTouch(CaricraftServer mod, ServerPlayer player, RanchBreeding.Pasture info) {
        UUID owner = info.owner();
        UUID me = player.getUUID();
        return owner == null || owner.equals(me) || info.trainers().contains(me) || player.hasPermissions(2)
                || mod.core().partyOf(me).members().contains(owner);
    }

    // ---------------------------------------------------------------- lista

    /** Manda al jugador sus ranchos vinculados con lo que se sabe de cada uno. */
    public static void send(CaricraftServer mod, ServerPlayer player) {
        RanchBreeding breeding = RanchBreeding.get();
        if (breeding == null || !ServerPlayNetworking.canSend(player, RanchEggsPayload.TYPE)) {
            return;
        }
        List<RanchEggsPayload.Ranch> ranches = new ArrayList<>();
        for (String key : RanchWatchData.get(mod.server()).links(player.getUUID())) {
            RanchEggsPayload.Ranch ranch = view(mod, player, breeding, key);
            if (ranch != null) {
                ranches.add(ranch);
            }
        }
        ServerPlayNetworking.send(player, new RanchEggsPayload(breeding.available(), breeding.encrypted(), BreedingClock.MAX_LINKS, ranches));
    }

    private static RanchEggsPayload.Ranch view(CaricraftServer mod, ServerPlayer player, RanchBreeding breeding, String key) {
        BreedingClock.Link link = BreedingClock.Link.parse(key);
        if (link == null) {
            return null;
        }
        ServerLevel level = level(mod, link.dimension());
        BlockPos pos = new BlockPos(link.x(), link.y(), link.z());
        int distance = level != null && player.level() == level ? (int) Math.round(Math.sqrt(player.blockPosition().distSqr(pos))) : -1;
        int capacity = breeding.capacity();
        if (level == null) {
            return empty(key, link, distance, RanchEggsPayload.GONE, capacity);
        }
        long now = level.getGameTime();
        RanchBreeding.Pasture info = null;
        boolean ticking = false;
        if (level.isLoaded(pos)) {
            BlockEntity be = level.getBlockEntity(pos);
            info = be == null ? null : breeding.pasture(be);
            if (info == null) {
                SEEN.remove(key);
                return empty(key, link, distance, RanchEggsPayload.GONE, capacity);
            }
            SEEN.put(key, new Seen(info, now));
            SAVED.remove(key);
            ticking = level.shouldTickBlocksAt(pos);
        } else {
            Seen seen = SEEN.get(key);
            info = seen == null ? null : seen.pasture();
        }
        List<RanchEggsPayload.Mon> mons = info == null ? List.of() : info.mons();
        String owner = info == null ? "" : info.ownerName();
        int flags = info == null || canTouch(mod, player, info) ? RanchEggsPayload.EDIT : 0;
        if (!breeding.available()) {
            int source = info == null ? RanchEggsPayload.UNKNOWN : ticking ? RanchEggsPayload.LIVE : RanchEggsPayload.PAUSED;
            return new RanchEggsPayload.Ranch(key, link.dimension(), link.x(), link.y(), link.z(), distance, source, flags, owner, capacity,
                    BreedingClock.STOPPED, 0, mons, List.of());
        }
        RanchBreeding.Breeding data = breeding.breeding(pos);
        if (data != null) {
            List<RanchEggsPayload.Egg> eggs = eggs(breeding, data.eggs());
            boolean breedingOn = info != null ? info.breeding() : data.started() >= 0;
            boolean pair = info != null ? info.pair() : data.started() >= 0;
            flags |= (breedingOn ? RanchEggsPayload.BREEDING : 0) | (pair ? RanchEggsPayload.PAIR : 0);
            // Cobbreeding solo cuenta si está activado y hay pareja; si no, deja el reloj en -1 en su siguiente vuelta.
            long started = breedingOn && pair ? data.started() : -1;
            long next = BreedingClock.nextEgg(started, data.required(), now, eggs.size(), capacity);
            int caughtUp = ticking ? eggs.size()
                    : BreedingClock.caughtUp(eggs.size(), capacity, started, data.required(), now, breeding.averageTicks());
            return new RanchEggsPayload.Ranch(key, link.dimension(), link.x(), link.y(), link.z(), distance,
                    ticking ? RanchEggsPayload.LIVE : RanchEggsPayload.PAUSED, flags, owner, capacity, next, caughtUp, mons, eggs);
        }
        if (info != null) {
            // Cargado pero Cobbreeding aún no le ha dado una vuelta.
            flags |= (info.breeding() ? RanchEggsPayload.BREEDING : 0) | (info.pair() ? RanchEggsPayload.PAIR : 0);
            return new RanchEggsPayload.Ranch(key, link.dimension(), link.x(), link.y(), link.z(), distance,
                    ticking ? RanchEggsPayload.LIVE : RanchEggsPayload.PAUSED, flags, owner, capacity, BreedingClock.STOPPED, 0, mons, List.of());
        }
        // Descargado y sin ver en esta sesión: los huevos que tiene guardados.
        Saved saved = saved(level, key, pos);
        if (saved == null) {
            return empty(key, link, distance, RanchEggsPayload.UNKNOWN, capacity);
        }
        if (saved.gone()) {
            return empty(key, link, distance, RanchEggsPayload.GONE, capacity);
        }
        List<RanchEggsPayload.Egg> eggs = eggs(breeding, saved.eggs());
        return new RanchEggsPayload.Ranch(key, link.dimension(), link.x(), link.y(), link.z(), distance, RanchEggsPayload.SAVED,
                RanchEggsPayload.EDIT, "", capacity, BreedingClock.STOPPED, eggs.size(), List.of(), eggs);
    }

    private static RanchEggsPayload.Ranch empty(String key, BreedingClock.Link link, int distance, int source, int capacity) {
        return new RanchEggsPayload.Ranch(key, link.dimension(), link.x(), link.y(), link.z(), distance, source, RanchEggsPayload.EDIT, "",
                capacity, BreedingClock.STOPPED, 0, List.of(), List.of());
    }

    private static List<RanchEggsPayload.Egg> eggs(RanchBreeding breeding, List<ItemStack> stacks) {
        List<RanchEggsPayload.Egg> eggs = new ArrayList<>();
        for (int slot = 0; slot < stacks.size() && eggs.size() < RanchEggsPayload.MAX_EGGS; slot++) {
            RanchEggsPayload.Egg egg = breeding.egg(stacks.get(slot), slot);
            if (egg != null) {
                eggs.add(egg);
            }
        }
        return eggs;
    }

    /**
     * Huevos guardados en el chunk de un rancho descargado, leídos del disco sin cargarlo. La primera vez (y cada
     * {@link #DISK_TTL}) pide la lectura; mientras llega devuelve lo anterior ({@code null} la primera vez).
     */
    private static Saved saved(ServerLevel level, String key, BlockPos pos) {
        Saved saved = SAVED.get(key);
        if ((saved == null || System.currentTimeMillis() - saved.readAt() >= DISK_TTL) && READING.add(key)) {
            level.getChunkSource().chunkMap.read(new ChunkPos(pos)).whenComplete((tag, error) -> level.getServer().execute(() -> {
                READING.remove(key);
                if (error == null && tag != null) {
                    SAVED.put(key, parse(level, tag, pos));
                }
            }));
        }
        return saved;
    }

    /** Los huevos del rancho en el NBT de su chunk ({@code Items} del bloque, como lo guarda Cobbreeding). */
    private static Saved parse(ServerLevel level, Optional<CompoundTag> chunk, BlockPos pos) {
        long now = System.currentTimeMillis();
        if (chunk.isEmpty()) {
            return new Saved(List.of(), true, now);
        }
        ListTag entities = chunk.get().getList("block_entities", Tag.TAG_COMPOUND);
        for (int i = 0; i < entities.size(); i++) {
            CompoundTag be = entities.getCompound(i);
            if (be.getInt("x") != pos.getX() || be.getInt("y") != pos.getY() || be.getInt("z") != pos.getZ()) {
                continue;
            }
            NonNullList<ItemStack> items = NonNullList.withSize(RanchBreeding.get().capacity(), ItemStack.EMPTY);
            try {
                ContainerHelper.loadAllItems(be, items, level.registryAccess());
            } catch (RuntimeException e) {
                return new Saved(List.of(), false, now);
            }
            return new Saved(List.copyOf(items), false, now);
        }
        return new Saved(List.of(), true, now);
    }

    private static ServerLevel level(CaricraftServer mod, String dimension) {
        ResourceLocation id = ResourceLocation.tryParse(dimension);
        return id == null ? null : mod.server().getLevel(ResourceKey.create(Registries.DIMENSION, id));
    }

    /** Para la QA: lo que se sabe de un rancho vinculado, como lo vería el jugador. */
    public static RanchEggsPayload.Ranch peek(CaricraftServer mod, ServerPlayer player, String key) {
        RanchBreeding breeding = RanchBreeding.get();
        return breeding == null ? null : view(mod, player, breeding, key);
    }
}
