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
import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.api.base.LimitingEnergyStorage;

/**
 * Batería de Caritech: guarda energía. Entra por cualquier lado menos el frontal y sale por el frontal (la cara con la
 * luz roja), que empuja a lo que tenga delante. Con la llave inglesa se gira.
 */
public class BatteryBlockEntity extends MachineBlockEntity {
    private final EnergyTier tier;
    private final EnergyStorage input;
    private final EnergyStorage output;

    public BatteryBlockEntity(BlockPos pos, BlockState state) {
        this(pos, state, state.getBlock() instanceof BatteryBlock battery ? battery.tier() : EnergyTier.COPPER);
    }

    private BatteryBlockEntity(BlockPos pos, BlockState state, EnergyTier tier) {
        super(ModBlockEntities.BATTERY, pos, state, capacity(tier), rate(tier), rate(tier));
        this.tier = tier;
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

    private Direction front() {
        BlockState state = getBlockState();
        return state.hasProperty(BatteryBlock.FACING) ? state.getValue(BatteryBlock.FACING) : Direction.NORTH;
    }

    @Override
    public EnergyStorage sideStorage(Direction side) {
        return side == front() ? output : input;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, BatteryBlockEntity be) {
        if (level instanceof ServerLevel server && be.energy.amount > 0) {
            be.pushTo(server, be.front(), be.output, rate(be.tier));
        }
    }

    @Override
    public Component info() {
        return CaritechText.battery("block.caricraft.battery_" + tier.id(), energy.amount, energy.capacity, rate(tier), capacityUpgrades,
                rules().config().upgradeMax);
    }
}
