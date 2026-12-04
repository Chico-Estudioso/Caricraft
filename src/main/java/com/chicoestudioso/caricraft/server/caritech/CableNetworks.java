package com.chicoestudioso.caricraft.server.caritech;

import com.chicoestudioso.caricraft.block.BatteryBlock;
import com.chicoestudioso.caricraft.block.CableBlock;
import com.chicoestudioso.caricraft.block.ModBlocks;
import com.chicoestudioso.caricraft.block.entity.BatteryBlockEntity;
import com.chicoestudioso.caricraft.block.entity.MachineEnergy;
import com.chicoestudioso.caricraft.core.energy.EnergyRules;
import com.chicoestudioso.caricraft.core.energy.PortMode;
import com.chicoestudioso.caricraft.core.hud.FlowAverage;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.lookup.v1.block.BlockApiCache;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import team.reborn.energy.api.EnergyStorage;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Redes de cables de Caritech. Los cables unidos forman una red con un pequeño depósito: lo que le meten los
 * generadores, las baterías o las máquinas de otros mods (por la API común) se reparte cada tick entre las máquinas que
 * tocan la red, a partes iguales, sin pasar de lo que aguanta el cable más flojo. Las redes se calculan al usarlas y se
 * rehacen cuando cambia algún cable o conexión.
 */
public final class CableNetworks {
    /** Cables como mucho en una red (más allá, se parte). */
    public static final int MAX_CABLES = 4096;
    private static final Map<ServerLevel, Map<BlockPos, Network>> BY_POS = new IdentityHashMap<>();
    private static final Map<ServerLevel, Set<Network>> NETWORKS = new IdentityHashMap<>();

    private CableNetworks() {
    }

    /** Una red: sus cables, lo que aguanta, su depósito y las máquinas que toca. */
    public static final class Network {
        final Set<BlockPos> cables = new HashSet<>();
        final List<Endpoint> endpoints = new ArrayList<>();
        long rate = Long.MAX_VALUE;
        MachineEnergy buffer;
        /** Energía que ha movido por tick (media de los últimos ticks), para el HUD. */
        final FlowAverage flow = new FlowAverage();

        public long rate() {
            return rate;
        }

        /** Energía que pasa ahora por la red, en E/t (media suavizada). */
        public long flow() {
            return flow.get();
        }

        /** Depósito de la red (lo que ya ha entrado y aún no ha salido). */
        public MachineEnergy buffer() {
            return buffer;
        }

        public int size() {
            return cables.size();
        }
    }

    record Endpoint(BlockApiCache<EnergyStorage, Direction> cache, Direction side) {
    }

    /** Algo que no es cable al lado de la red, y la cara por la que la toca. */
    private record Touch(BlockPos pos, Direction side) {
    }

    public static void register() {
        EnergyStorage.SIDED.registerForBlocks((world, pos, state, be, side) -> world instanceof ServerLevel level ? network(level, pos).buffer : null,
                ModBlocks.CABLE_COPPER, ModBlocks.CABLE_IRON, ModBlocks.CABLE_GOLD, ModBlocks.CABLE_DIAMOND);
        ServerTickEvents.END_WORLD_TICK.register(CableNetworks::tick);
        ServerWorldEvents.UNLOAD.register((server, level) -> {
            BY_POS.remove(level);
            NETWORKS.remove(level);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            BY_POS.clear();
            NETWORKS.clear();
        });
    }

    /** Algo ha cambiado en los cables de ese mundo: las redes se rehacen al volver a usarlas. */
    public static void invalidate(ServerLevel level) {
        Map<BlockPos, Network> byPos = BY_POS.get(level);
        if (byPos != null && !byPos.isEmpty()) {
            byPos.clear();
            NETWORKS.getOrDefault(level, Collections.emptySet()).clear();
        }
    }

    /** La red de ese cable (la calcula si hace falta). */
    public static Network network(ServerLevel level, BlockPos pos) {
        Map<BlockPos, Network> byPos = BY_POS.computeIfAbsent(level, l -> new HashMap<>());
        Network existing = byPos.get(pos);
        if (existing != null) {
            return existing;
        }
        Network network = build(level, pos.immutable());
        for (BlockPos cable : network.cables) {
            byPos.put(cable, network);
        }
        NETWORKS.computeIfAbsent(level, l -> Collections.newSetFromMap(new IdentityHashMap<>())).add(network);
        return network;
    }

    private static Network build(ServerLevel level, BlockPos start) {
        Network network = new Network();
        List<Touch> touching = new ArrayList<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        network.cables.add(start);
        while (!queue.isEmpty() && network.cables.size() < MAX_CABLES) {
            BlockPos pos = queue.poll();
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof CableBlock cable)) {
                continue;
            }
            network.rate = Math.min(network.rate, cable.tier().transfer());
            for (Direction side : Direction.values()) {
                BlockPos next = pos.relative(side);
                if (!level.isLoaded(next)) {
                    continue;
                }
                if (level.getBlockState(next).getBlock() instanceof CableBlock) {
                    if (network.cables.add(next)) {
                        queue.add(next);
                    }
                } else {
                    touching.add(new Touch(next, side.getOpposite()));
                }
            }
        }
        // Las máquinas que toca la red, una vez se conocen todos sus cables (para saber si una batería la alimenta).
        for (Touch touch : touching) {
            if (!skip(level, touch.pos(), network)) {
                network.endpoints.add(new Endpoint(BlockApiCache.create(EnergyStorage.SIDED, level, touch.pos()), touch.side()));
            }
        }
        if (network.rate == Long.MAX_VALUE) {
            network.rate = 0;
        }
        // Depósito: lo que entra en un tick, dos veces; desde fuera solo se mete.
        network.buffer = new MachineEnergy(Math.max(1, network.rate * 2), network.rate, 0, () -> {
        });
        return network;
    }

    /**
     * Una batería con alguna salida a esta red no se carga desde ella: si no, se devolvería su propia energía en vez de dársela
     * a las máquinas.
     */
    private static boolean skip(ServerLevel level, BlockPos pos, Network network) {
        if (level.getBlockEntity(pos) instanceof BatteryBlockEntity) {
            BlockState state = level.getBlockState(pos);
            for (Direction side : Direction.values()) {
                if (BatteryBlock.mode(state, side) == PortMode.OUTPUT && network.cables.contains(pos.relative(side))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void tick(ServerLevel level) {
        Set<Network> networks = NETWORKS.get(level);
        if (networks == null || networks.isEmpty()) {
            return;
        }
        for (Network network : List.copyOf(networks)) {
            network.flow.add(network.buffer.getAmount() > 0 ? distribute(network) : 0);
        }
    }

    /** Reparte lo que hay en la red entre las máquinas que aceptan energía. Devuelve lo que ha movido. */
    private static long distribute(Network network) {
        long available = Math.min(network.buffer.getAmount(), network.rate);
        List<EnergyStorage> targets = new ArrayList<>();
        List<Long> demands = new ArrayList<>();
        for (Endpoint endpoint : network.endpoints) {
            EnergyStorage target = endpoint.cache().find(endpoint.side());
            if (target == null || !target.supportsInsertion() || target == network.buffer) {
                continue;
            }
            long demand;
            try (Transaction simulation = Transaction.openOuter()) {
                demand = target.insert(available, simulation);
            }
            if (demand > 0) {
                targets.add(target);
                demands.add(demand);
            }
        }
        if (targets.isEmpty()) {
            return 0;
        }
        long[] given = EnergyRules.distribute(available, demands.stream().mapToLong(Long::longValue).toArray());
        long moved = 0;
        for (int i = 0; i < targets.size(); i++) {
            if (given[i] <= 0) {
                continue;
            }
            try (Transaction transaction = Transaction.openOuter()) {
                long inserted = targets.get(i).insert(given[i], transaction);
                transaction.commit();
                moved += inserted;
            }
        }
        network.buffer.set(network.buffer.getAmount() - moved);
        return moved;
    }

    /** Información de la red de ese cable (clic derecho). */
    public static Component info(ServerLevel level, BlockPos pos) {
        Network network = network(level, pos);
        int machines = 0;
        for (Endpoint endpoint : network.endpoints) {
            if (endpoint.cache().find(endpoint.side()) != null) {
                machines++;
            }
        }
        return CaritechText.cable(level.getBlockState(pos).getBlock().getDescriptionId(), network.size(), network.rate(), machines,
                network.buffer.getAmount());
    }
}
