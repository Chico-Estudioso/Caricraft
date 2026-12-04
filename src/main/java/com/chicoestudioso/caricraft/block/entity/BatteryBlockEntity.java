package com.chicoestudioso.caricraft.block.entity;

import com.chicoestudioso.caricraft.block.BatteryBlock;
import com.chicoestudioso.caricraft.core.energy.EnergyTier;
import com.chicoestudioso.caricraft.server.caritech.CaritechText;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import com.chicoestudioso.caricraft.core.energy.PortMode;
import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.api.base.LimitingEnergyStorage;

/**
 * Batería de Caritech: guarda energía. Cada cara es entrada, salida o nada (propiedades del bloque, la llave inglesa las
 * cambia). Por las de entrada acepta energía; por las de salida la empuja a lo que tenga al lado y deja sacarla; las de nada
 * no se conectan. Entre todas las salidas no pasa de {@link #rate} por tick.
 */
public class BatteryBlockEntity extends MachineBlockEntity {
    private final EnergyTier tier;
    private final EnergyStorage input;
    private final EnergyStorage output;
    /**
     * Si las caras del bloque ya están puestas. Las baterías de antes de las caras configurables no lo traen guardado: en su
     * primer tick se ponen como eran (salida por la cara de la luz roja y entrada por las demás).
     */
    private boolean portsReady;

    public BatteryBlockEntity(BlockPos pos, BlockState state) {
        this(pos, state, state.getBlock() instanceof BatteryBlock battery ? battery.tier() : EnergyTier.COPPER);
    }

    private BatteryBlockEntity(BlockPos pos, BlockState state, EnergyTier tier) {
        super(ModBlockEntities.BATTERY, pos, state, capacity(tier), rate(tier), rate(tier));
        this.tier = tier;
        this.portsReady = !BatteryBlock.looksLegacy(state);
        this.input = new LimitingEnergyStorage(energy, rate(tier), 0);
        this.output = new LimitingEnergyStorage(energy, 0, rate(tier));
    }

    public EnergyTier tier() {
        return tier;
    }

    /** Al recogerla (botín), la batería se lleva su energía en el objeto. */
    @Override
    protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (energy.amount > 0) {
            components.set(EnergyStorage.ENERGY_COMPONENT, energy.amount);
        }
    }

    /** Al ponerla, recupera la energía que traía el objeto. */
    @Override
    protected void applyImplicitComponents(DataComponentInput components) {
        super.applyImplicitComponents(components);
        Long stored = components.get(EnergyStorage.ENERGY_COMPONENT);
        if (stored != null) {
            energy.set(stored);
        }
    }

    /** Capacidad base: cobre 100.000, hierro 1.000.000 y diamante 10.000.000. */
    public static long capacity(EnergyTier tier) {
        return switch (tier) {
            case COPPER -> 100_000;
            case IRON, GOLD -> 1_000_000;
            case DIAMOND -> 10_000_000;
        };
    }

    /** Entrada y salida por tick: el doble de lo que pasa por un cable de su nivel. */
    public static long rate(EnergyTier tier) {
        return tier.transfer() * 2;
    }

    @Override
    public boolean acceptsSpeed() {
        return false;
    }

    @Override
    public EnergyStorage sideStorage(Direction side) {
        return switch (BatteryBlock.mode(getBlockState(), side)) {
            case INPUT -> input;
            case OUTPUT -> output;
            case NONE -> null;
        };
    }

    public static void tick(Level level, BlockPos pos, BlockState state, BatteryBlockEntity be) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        if (!be.portsReady) {
            be.portsReady = true;
            be.setChanged();
            if (state.hasProperty(BatteryBlock.FACING)) {
                level.setBlock(pos, BatteryBlock.withOutput(state, state.getValue(BatteryBlock.FACING)), net.minecraft.world.level.block.Block.UPDATE_ALL);
                com.chicoestudioso.caricraft.server.caritech.CableNetworks.invalidate(server);
            }
            return;
        }
        if (be.energy.amount <= 0) {
            return;
        }
        // Empuja por cada cara de salida, empezando cada tick por una distinta, sin pasar del límite entre todas.
        long budget = rate(be.tier);
        int start = (int) Math.floorMod(level.getGameTime(), 6L);
        for (int k = 0; k < 6 && budget > 0 && be.energy.amount > 0; k++) {
            Direction side = Direction.from3DDataValue((start + k) % 6);
            if (BatteryBlock.mode(state, side) == PortMode.OUTPUT) {
                budget -= be.pushTo(server, side, be.output, budget);
            }
        }
    }

    /** Línea del HUD para la cara que se mira: entrada, salida o nada, y cuántas salidas tiene. */
    public Component portDetail(Direction face) {
        int outputs = 0;
        int inputs = 0;
        for (Direction side : Direction.values()) {
            PortMode mode = BatteryBlock.mode(getBlockState(), side);
            outputs += mode == PortMode.OUTPUT ? 1 : 0;
            inputs += mode == PortMode.INPUT ? 1 : 0;
        }
        String mode = face == null ? "none" : BatteryBlock.mode(getBlockState(), face).name().toLowerCase(java.util.Locale.ROOT);
        return Component.translatable("caricraft.blockhud.battery_face." + mode, outputs, inputs);
    }

    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("Ports", portsReady);
    }

    @Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        portsReady = tag.getBoolean("Ports");
    }

    @Override
    public Component info() {
        return CaritechText.battery("block.caricraft.battery_" + tier.id(), energy.amount, energy.capacity, rate(tier), capacityUpgrades,
                rules().config().upgradeMax);
    }
}
