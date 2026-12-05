package com.chicoestudioso.caricraft.server.caritech;

import com.chicoestudioso.caricraft.block.BatteryBlock;
import com.chicoestudioso.caricraft.block.CableBlock;
import com.chicoestudioso.caricraft.block.ModBlocks;
import com.chicoestudioso.caricraft.block.entity.BatteryBlockEntity;
import com.chicoestudioso.caricraft.block.entity.MachineEnergy;
import com.chicoestudioso.caricraft.core.energy.BatteryFlow;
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
 * generadores o las máquinas de otros mods (por la API común) se reparte cada tick entre las máquinas que tocan la red, a
 * partes iguales, sin pasar de lo que aguanta el cable más flojo. Las baterías de Caritech no meten nada en el depósito: la
 * red les pide lo que falta y les da lo que sobra según sus caras ({@link BatteryFlow}). Las redes se calculan al usarlas y
 * se rehacen cuando cambia algún cable o conexión.
 */
public final class CableNetworks {
    /** Cables como mucho en una red (más allá, se parte). */
    public static final int MAX_CABLES = 4096;
    private static final Map<ServerLevel, Map<BlockPos, Network>> BY_POS = new IdentityHashMap<>();
    private static final Map<ServerLevel, Set<Network>> NETWORKS = new IdentityHashMap<>();

    private CableNetworks() {
    }

    /** Una red: sus cables, lo que aguanta, su depósito, las máquinas y las baterías que toca. */
    public static final class Network {
        final Set<BlockPos> cables = new HashSet<>();
        final List<Endpoint> endpoints = new ArrayList<>();
        final List<BatteryLink> batteries = new ArrayList<>();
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

    /** Una batería de Caritech que toca la red y su papel en ella. */
    record BatteryLink(BlockPos pos, BatteryFlow.Role role) {
    }

    /** Algo que no es cable al lado de la red, y la cara por la que la toca. */
    private record Touch(BlockPos pos, Direction side) {
    }

    public static void register() {
        EnergyStorage.SIDED.registerForBlocks((world, pos, state, be, side) -> world instanceof ServerLevel level ? network(level, pos).buffer : null,
                ModBlocks.CABLE_COPPER, ModBlocks.CABLE_IRON, ModBlocks.CABLE_GOLD, ModBlocks.CABLE_DIAMOND, ModBlocks.CABLE_NETHERITE,
                ModBlocks.CABLE_STELLAR);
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
        // Las máquinas que toca la red; las baterías de Caritech aparte, con su papel según las caras que dan a la red.
        Map<BlockPos, List<PortMode>> batteryFaces = new java.util.LinkedHashMap<>();
        for (Touch touch : touching) {
            BlockState state = level.getBlockState(touch.pos());
            if (state.getBlock() instanceof BatteryBlock && level.getBlockEntity(touch.pos()) instanceof BatteryBlockEntity) {
                batteryFaces.computeIfAbsent(touch.pos(), p -> new ArrayList<>()).add(BatteryBlock.mode(state, touch.side()));
            } else {
                network.endpoints.add(new Endpoint(BlockApiCache.create(EnergyStorage.SIDED, level, touch.pos()), touch.side()));
            }
        }
        batteryFaces.forEach((pos, faces) -> {
            BatteryFlow.Role role = BatteryFlow.role(faces);
            if (role != null) {
                network.batteries.add(new BatteryLink(pos, role));
            }
        });
        if (network.rate == Long.MAX_VALUE) {
            network.rate = 0;
        }
        // Depósito: lo que entra en un tick, dos veces; desde fuera solo se mete.
        network.buffer = new MachineEnergy(Math.max(1, network.rate * 2), network.rate, 0, () -> {
        });
        return network;
    }

    private static void tick(ServerLevel level) {
        Set<Network> networks = NETWORKS.get(level);
        if (networks == null || networks.isEmpty()) {
            return;
        }
        long gameTime = level.getGameTime();
        for (Network network : List.copyOf(networks)) {
            network.flow.add(network.buffer.getAmount() > 0 || !network.batteries.isEmpty() ? distribute(level, network, gameTime) : 0);
        }
    }

    /**
     * Reparte un tick: lo del depósito (generadores y otros mods) va primero a las máquinas y a las baterías que solo se
     * cargan; lo que falte sale de las baterías que dan; lo que sobre lo guardan las baterías con entrada y salida en la red.
     * Devuelve lo que ha movido.
     */
    private static long distribute(ServerLevel level, Network network, long gameTime) {
        long available = Math.min(network.buffer.getAmount(), network.rate);
        // Quién pide: máquinas (lo que aceptan, simulado) y baterías que solo se cargan.
        List<EnergyStorage> machines = new ArrayList<>();
        List<Long> demands = new ArrayList<>();
        long limit = network.rate;
        for (Endpoint endpoint : network.endpoints) {
            EnergyStorage target = endpoint.cache().find(endpoint.side());
            if (target == null || !target.supportsInsertion() || target == network.buffer) {
                continue;
            }
            long demand;
            try (Transaction simulation = Transaction.openOuter()) {
                demand = target.insert(limit, simulation);
            }
            if (demand > 0) {
                machines.add(target);
                demands.add(demand);
            }
        }
        List<BatteryBlockEntity> sinks = new ArrayList<>();
        List<BatteryBlockEntity> sources = new ArrayList<>();
        List<Long> supply = new ArrayList<>();
        List<BatteryBlockEntity> buffers = new ArrayList<>();
        List<Long> room = new ArrayList<>();
        for (BatteryLink link : network.batteries) {
            if (!level.isLoaded(link.pos()) || !(level.getBlockEntity(link.pos()) instanceof BatteryBlockEntity battery)) {
                continue;
            }
            if (link.role() == BatteryFlow.Role.SINK) {
                long want = battery.chargeRoom(gameTime);
                if (want > 0) {
                    sinks.add(battery);
                    demands.add(want);
                }
                continue;
            }
            long give = battery.supplyRoom(gameTime);
            if (give > 0) {
                sources.add(battery);
                supply.add(give);
            }
            if (link.role().storesSurplus()) {
                long space = battery.chargeRoom(gameTime);
                if (space > 0) {
                    buffers.add(battery);
                    room.add(space);
                }
            }
        }
        if (demands.isEmpty() && buffers.isEmpty()) {
            return 0;
        }
        BatteryFlow.Plan plan = BatteryFlow.plan(network.rate, available, toArray(demands), toArray(supply), toArray(room));
        // Lo que falta, de las baterías que dan.
        long[] pulled = new long[sources.size()];
        long pool = 0;
        for (int i = 0; i < sources.size(); i++) {
            pulled[i] = sources.get(i).supply(plan.fromSources()[i], gameTime);
            pool += pulled[i];
        }
        // A las máquinas y a las baterías que se cargan, sin dar más de lo que hay de verdad (depósito y lo sacado).
        long delivered = 0;
        long budget = plan.fromNetwork() - sum(plan.toBuffers()) + pool;
        long[] given = plan.toConsumers();
        for (int i = 0; i < given.length && delivered < budget; i++) {
            long amount = Math.min(given[i], budget - delivered);
            if (amount <= 0) {
                continue;
            }
            if (i < machines.size()) {
                try (Transaction transaction = Transaction.openOuter()) {
                    long inserted = machines.get(i).insert(amount, transaction);
                    transaction.commit();
                    delivered += inserted;
                }
            } else {
                delivered += sinks.get(i - machines.size()).charge(amount, gameTime);
            }
        }
        // Primero cuenta como gastado lo del depósito; si de lo pedido a las baterías ha sobrado algo, vuelve a ellas.
        long fromStore = Math.min(delivered, plan.fromNetwork() - sum(plan.toBuffers()));
        long unused = pool - (delivered - fromStore);
        for (int i = sources.size() - 1; i >= 0 && unused > 0; i--) {
            long back = Math.min(unused, pulled[i]);
            sources.get(i).refund(back, gameTime);
            unused -= back;
        }
        // Lo que sobra de los generadores, a las baterías-depósito.
        long stored = 0;
        for (int i = 0; i < buffers.size(); i++) {
            stored += buffers.get(i).charge(plan.toBuffers()[i], gameTime);
        }
        network.buffer.set(network.buffer.getAmount() - fromStore - stored);
        return delivered + stored;
    }

    private static long[] toArray(List<Long> values) {
        long[] out = new long[values.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = values.get(i);
        }
        return out;
    }

    private static long sum(long[] values) {
        long total = 0;
        for (long v : values) {
            total += v;
        }
        return total;
    }

    /** Información de la red de ese cable (clic derecho). */
    public static Component info(ServerLevel level, BlockPos pos) {
        Network network = network(level, pos);
        int machines = network.batteries.size();
        for (Endpoint endpoint : network.endpoints) {
            if (endpoint.cache().find(endpoint.side()) != null) {
                machines++;
            }
        }
        return CaritechText.cable(level.getBlockState(pos).getBlock().getDescriptionId(), network.size(), network.rate(), machines,
                network.buffer.getAmount());
    }
}
