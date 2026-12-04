package com.chicoestudioso.caricraft.block.entity;

import com.chicoestudioso.caricraft.core.energy.EnergyRules;
import com.chicoestudioso.caricraft.core.energy.UpgradeKind;
import com.chicoestudioso.caricraft.item.CaritechItems;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.api.EnergyStorageUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * Máquina de Caritech: energía guardada (Team Reborn Energy) y módulos de mejora (velocidad, capacidad, eficiencia y
 * alcance, ver {@link UpgradeKind}). Generadores y baterías empujan su energía a lo que tengan al lado (cables o máquinas
 * de cualquier mod que use la misma API).
 */
public abstract class MachineBlockEntity extends BlockEntity {
    protected final MachineEnergy energy;
    protected int speedUpgrades;
    protected int capacityUpgrades;
    protected int efficiencyUpgrades;
    protected int rangeUpgrades;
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

    public int efficiencyUpgrades() {
        return efficiencyUpgrades;
    }

    public int rangeUpgrades() {
        return rangeUpgrades;
    }

    /** Módulos que caben de cada tipo (configuración del servidor). */
    public int upgradeMax() {
        return rules().config().upgradeMax;
    }

    /** Módulos de ese tipo puestos. */
    public int upgrades(UpgradeKind kind) {
        return switch (kind) {
            case SPEED -> speedUpgrades;
            case CAPACITY -> capacityUpgrades;
            case EFFICIENCY -> efficiencyUpgrades;
            case RANGE -> rangeUpgrades;
        };
    }

    private void setUpgrades(UpgradeKind kind, int value) {
        switch (kind) {
            case SPEED -> speedUpgrades = value;
            case CAPACITY -> capacityUpgrades = value;
            case EFFICIENCY -> efficiencyUpgrades = value;
            case RANGE -> rangeUpgrades = value;
        }
    }

    /** Si esta máquina admite mejoras de velocidad (las baterías no generan, solo admiten capacidad). */
    public boolean acceptsSpeed() {
        return true;
    }

    /** Si admite módulos de ese tipo: velocidad y capacidad casi todas; eficiencia y alcance, las que dicen. */
    public boolean accepts(UpgradeKind kind) {
        return switch (kind) {
            case SPEED -> acceptsSpeed();
            case CAPACITY -> true;
            case EFFICIENCY, RANGE -> false;
        };
    }

    /** Resultado de poner un módulo. */
    public enum UpgradeResult {
        ADDED, WRONG, FULL
    }

    /** Pone un módulo de ese tipo. */
    public UpgradeResult addUpgrade(UpgradeKind kind) {
        if (!accepts(kind)) {
            return UpgradeResult.WRONG;
        }
        int current = upgrades(kind);
        if (current >= rules().config().upgradeMax) {
            return UpgradeResult.FULL;
        }
        setUpgrades(kind, current + 1);
        if (kind == UpgradeKind.CAPACITY) {
            energy.setCapacity(rules().capacity(baseCapacity, capacityUpgrades));
        }
        upgradesChanged();
        setChanged();
        return UpgradeResult.ADDED;
    }

    /** Después de poner o quitar módulos (el resonador cambia su alcance, por ejemplo). */
    protected void upgradesChanged() {
    }

    /** Quita todos los módulos (al desmontar con la llave o desde la pantalla del horno) y los devuelve como objetos. */
    public List<ItemStack> takeUpgrades() {
        List<ItemStack> taken = new ArrayList<>();
        for (UpgradeKind kind : UpgradeKind.values()) {
            int n = upgrades(kind);
            if (n > 0) {
                taken.add(new ItemStack(CaritechItems.upgrade(kind), n));
            }
            setUpgrades(kind, 0);
        }
        energy.setCapacity(baseCapacity);
        upgradesChanged();
        setChanged();
        return taken;
    }

    /** Energía que esta máquina ofrece a otros por ese lado ({@code null} si ninguna). */
    public abstract EnergyStorage sideStorage(Direction side);

    /** Texto de información (clic derecho con la mano vacía o con la llave). */
    public abstract Component info();

    /** Dato extra para el HUD (altura del aerogenerador, líneas del horno…), o {@code null}. */
    public Component hudDetail() {
        return null;
    }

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
        for (UpgradeKind kind : UpgradeKind.values()) {
            int n = upgrades(kind);
            if (n > 0 || kind == UpgradeKind.SPEED || kind == UpgradeKind.CAPACITY) {
                tag.putInt(kind.nbtKey(), n);
            }
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        for (UpgradeKind kind : UpgradeKind.values()) {
            setUpgrades(kind, Math.max(0, tag.getInt(kind.nbtKey())));
        }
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
