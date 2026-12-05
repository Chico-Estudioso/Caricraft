package com.chicoestudioso.caricraft.server.hud;

import com.chicoestudioso.caricraft.block.CableBlock;
import com.chicoestudioso.caricraft.block.entity.BatteryBlockEntity;
import com.chicoestudioso.caricraft.block.entity.CaritechFurnaceBlockEntity;
import com.chicoestudioso.caricraft.block.entity.GeneratorBlockEntity;
import com.chicoestudioso.caricraft.block.entity.MachineBlockEntity;
import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.caritech.FurnaceFunction;
import com.chicoestudioso.caricraft.core.hud.ProbeTracker;
import com.chicoestudioso.caricraft.network.HudInfoPayload;
import com.chicoestudioso.caricraft.network.HudProbePayload;
import com.chicoestudioso.caricraft.network.HudStatePayload;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import com.chicoestudioso.caricraft.server.caritech.CableNetworks;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import team.reborn.energy.api.EnergyStorage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.UUID;

/**
 * Servidor del HUD de bloques: responde a lo que mira cada jugador con la energía del bloque (generadores, baterías,
 * máquinas, cables y bloques de otros mods con energía). Solo energía: nunca el contenido de cofres ni nada de entidades.
 * Aparte, el Recolector del rancho cuenta sus ranchos, sus Pokémon y lo lleno que está, y cada rancho de Cobblemon dice a
 * qué Recolector va.
 */
public final class BlockProbe {
    private static final Map<UUID, ProbeTracker> TRACKERS = new HashMap<>();

    private BlockProbe() {
    }

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(HudProbePayload.TYPE, (payload, context) -> probe(context.player(), payload));
    }

    public static void forget(UUID player) {
        TRACKERS.remove(player);
    }

    public static void clear() {
        TRACKERS.clear();
    }

    /** Si este jugador ve el HUD (el servidor lo ofrece y él no lo ha apagado). */
    public static boolean enabled(CaricraftServer mod, ServerPlayer player) {
        return mod.core().config().hud.enabled
                && mod.core().state().profile(player.getUUID()).map(profile -> profile.hudEnabled()).orElse(true);
    }

    /** Le dice al cliente si debe enseñar el HUD (al entrar y al cambiarlo). */
    public static void sendState(CaricraftServer mod, ServerPlayer player) {
        if (ServerPlayNetworking.canSend(player, HudStatePayload.TYPE)) {
            ServerPlayNetworking.send(player, new HudStatePayload(enabled(mod, player)));
        }
    }

    private static void probe(ServerPlayer player, HudProbePayload payload) {
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null || !enabled(mod, player)) {
            return;
        }
        CaricraftConfig.HudConfig config = mod.core().config().hud;
        ServerLevel level = player.serverLevel();
        ProbeTracker tracker = TRACKERS.computeIfAbsent(player.getUUID(), id -> new ProbeTracker());
        if (!tracker.allow(level.getGameTime(), config.minProbeTicks)) {
            return;
        }
        BlockPos pos = payload.pos();
        double max = config.maxDistance;
        if (!level.isLoaded(pos) || player.getEyePosition().distanceToSqr(Vec3.atCenterOf(pos)) > max * max) {
            tracker.reset();
            return;
        }
        HudInfoPayload info = read(level, pos, Direction.from3DDataValue(payload.face()), tracker);
        if (ServerPlayNetworking.canSend(player, HudInfoPayload.TYPE)) {
            ServerPlayNetworking.send(player, info);
        }
    }

    /** El dato extra de una máquina como clave y argumentos (solo textos traducibles; si no, nada). */
    static HudInfoPayload.Detail detail(Component component) {
        if (component == null || !(component.getContents() instanceof TranslatableContents contents)) {
            return HudInfoPayload.Detail.NONE;
        }
        List<String> args = new ArrayList<>();
        for (Object arg : contents.getArgs()) {
            args.add(arg instanceof Component text ? text.getString() : String.valueOf(arg));
        }
        return new HudInfoPayload.Detail(contents.getKey(), args);
    }

    /** La energía del bloque en {@code pos}. */
    static HudInfoPayload read(ServerLevel level, BlockPos pos, Direction face, ProbeTracker tracker) {
        long now = level.getGameTime();
        if (level.getBlockState(pos).getBlock() instanceof CableBlock) {
            CableNetworks.Network network = CableNetworks.network(level, pos);
            tracker.reset();
            return new HudInfoPayload(pos, HudInfoPayload.CABLE, network.buffer().getAmount(), network.buffer().getCapacity(),
                    network.flow(), network.rate(), 0, false, network.size());
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof MachineBlockEntity machine) {
            long amount = machine.energy().getAmount();
            OptionalLong net = tracker.sample(pos.asLong(), amount, now);
            int kind;
            long rate = 0;
            long limit = 0;
            if (machine instanceof GeneratorBlockEntity generator) {
                kind = HudInfoPayload.GENERATOR;
                rate = generator.rate();
            } else if (machine instanceof CaritechFurnaceBlockEntity furnace && furnace.function() == FurnaceFunction.GENERATOR) {
                kind = HudInfoPayload.GENERATOR;
                rate = furnace.lastRate();
            } else if (machine instanceof BatteryBlockEntity battery) {
                kind = HudInfoPayload.BATTERY;
                limit = BatteryBlockEntity.rate(battery.tier());
            } else {
                kind = HudInfoPayload.MACHINE;
            }
            return new HudInfoPayload(pos, kind, amount, machine.energy().getCapacity(), rate, limit, net.orElse(0),
                    net.isPresent(), 0, detail(machine instanceof BatteryBlockEntity battery ? battery.portDetail(face) : machine.hudDetail()));
        }
        if (be == null) {
            tracker.reset();
            return HudInfoPayload.none(pos);
        }
        if (be instanceof com.chicoestudioso.caricraft.block.entity.RanchCollectorBlockEntity collector) {
            tracker.reset();
            return com.chicoestudioso.caricraft.server.ranch.RanchCollectors.collectorHud(collector);
        }
        HudInfoPayload pasture = com.chicoestudioso.caricraft.server.ranch.RanchCollectors.pastureHud(level, be);
        if (pasture != null) {
            tracker.reset();
            return pasture;
        }
        // Bloques de otros mods con energía (Team Reborn Energy): primero por la cara que mira, luego por las demás.
        EnergyStorage storage = EnergyStorage.SIDED.find(level, pos, face);
        for (int i = 0; storage == null && i < Direction.values().length; i++) {
            storage = EnergyStorage.SIDED.find(level, pos, Direction.values()[i]);
        }
        if (storage == null || storage.getCapacity() <= 0) {
            tracker.reset();
            return HudInfoPayload.none(pos);
        }
        long amount = storage.getAmount();
        OptionalLong net = tracker.sample(pos.asLong(), amount, now);
        return new HudInfoPayload(pos, HudInfoPayload.OTHER, amount, storage.getCapacity(), 0, 0, net.orElse(0), net.isPresent(), 0);
    }
}
