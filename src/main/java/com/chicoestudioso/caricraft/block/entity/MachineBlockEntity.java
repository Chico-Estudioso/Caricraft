package com.chicoestudioso.caricraft.block.entity;

import com.chicoestudioso.caricraft.core.energy.EnergyRules;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.api.EnergyStorageUtil;

/**
 * Máquina de Caritech: energía guardada (Team Reborn Energy) y mejoras de velocidad y capacidad. Generadores y baterías
 * empujan su energía a lo que tengan al lado (cables o máquinas de cualquier mod que use la misma API).
 */
public abstract class MachineBlockEntity extends BlockEntity {
    protected final MachineEnergy energy;
    protected int speedUpgrades;
    protected int capacityUpgrades;
    private final long baseCapacity;

    protected MachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, long baseCapacity, long maxInsert, long maxExtract) {
        super(type, pos, state);
        this.baseCapacity = baseCapacity;
        this.energy = new MachineEnergy(baseCapacity, maxInsert, maxExtract, this::setChanged);
    }

    /** Reglas de Caritech (con la configuración del servidor). */
    protected static EnergyRules rules() {
        CaricraftServer mod = CaricraftServer.get();
        return mod == null ? new EnergyRules(new com.chicoestudioso.caricraft.config.CaricraftConfig.CaritechConfig())
                : mod.core().energy();
    }

    public MachineEnergy energy() {
        return energy;
    }

    public int speedUpgrades() {
        return speedUpgrades;
    }

    public int capacityUpgrades() {
        return capacityUpgrades;
    }

    /** Si esta máquina admite mejoras de velocidad (las baterías no generan, solo admiten capacidad). */
    public boolean acceptsSpeed() {
        return true;
    }

    /** Pone una mejora. Devuelve si cabía. */
    public boolean addUpgrade(boolean speed) {
        int max = rules().config().upgradeMax;
        if (speed) {
            if (!acceptsSpeed() || speedUpgrades >= max) {
                return false;
            }
            speedUpgrades++;
        } else {
            if (capacityUpgrades >= max) {
                return false;
            }
            capacityUpgrades++;
            energy.setCapacity(rules().capacity(baseCapacity, capacityUpgrades));
        }
        setChanged();
        return true;
    }

    /** Quita todas las mejoras (al desmontar con la llave): {velocidad, capacidad}. */
    public int[] takeUpgrades() {
        int[] taken = {speedUpgrades, capacityUpgrades};
        speedUpgrades = 0;
        capacityUpgrades = 0;
        energy.setCapacity(baseCapacity);
        setChanged();
        return taken;
    }

    /** Energía que esta máquina ofrece a otros por ese lado ({@code null} si ninguna). */
    public abstract EnergyStorage sideStorage(Direction side);

    /** Texto de información (clic derecho con la mano vacía o con la llave). */
    public abstract Component info();

    /** Vecinos de energía por lado: la caché de Fabric guarda el bloque de al lado y solo vuelve a buscar si cambia. */
    @SuppressWarnings("unchecked")
    private final net.fabricmc.fabric.api.lookup.v1.block.BlockApiCache<EnergyStorage, Direction>[] neighbours =
            new net.fabricmc.fabric.api.lookup.v1.block.BlockApiCache[6];
    private ServerLevel neighboursLevel;

    /** Empuja energía a lo que haya en ese lado, como mucho {@code max}. */
    protected long pushTo(ServerLevel level, Direction side, EnergyStorage from, long max) {
        BlockPos target = worldPosition.relative(side);
        if (!level.isLoaded(target)) {
            return 0;
        }
        if (neighboursLevel != level) {
            java.util.Arrays.fill(neighbours, null);
            neighboursLevel = level;
        }
        var cache = neighbours[side.ordinal()];
        if (cache == null) {
            cache = net.fabricmc.fabric.api.lookup.v1.block.BlockApiCache.create(EnergyStorage.SIDED, level, target);
            neighbours[side.ordinal()] = cache;
        }
        EnergyStorage to = cache.find(side.getOpposite());
        if (to == null || !to.supportsInsertion()) {
            return 0;
        }
        return EnergyStorageUtil.move(from, to, max, null);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong("Energy", energy.amount);
        tag.putInt("SpeedUpgrades", speedUpgrades);
        tag.putInt("CapacityUpgrades", capacityUpgrades);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        speedUpgrades = tag.getInt("SpeedUpgrades");
        capacityUpgrades = tag.getInt("CapacityUpgrades");
        energy.setCapacity(baseCapacity * (1 + Math.max(0, capacityUpgrades)));
        energy.set(tag.getLong("Energy"));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /**
     * Como el de Minecraft pero sin avisar a los comparadores de al lado: ninguna máquina da señal de comparador y esto se
     * llama casi cada tick (al moverse la energía), así que el aviso eran consultas de bloques vecinos para nada.
     */
    @Override
    public void setChanged() {
        if (level != null) {
            level.blockEntityChanged(worldPosition);
        }
    }

    protected static boolean server(Level level) {
        return level instanceof ServerLevel;
    }
}
