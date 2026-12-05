package com.chicoestudioso.caricraft.block.entity;

import com.chicoestudioso.caricraft.block.ModBlocks;
import com.chicoestudioso.caricraft.core.energy.UpgradeKind;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/**
 * Caldera de vapor (Caritech 6): multibloque de 3×3×3 con carcasa de caldera. Quema combustible normal (carbón, madera,
 * varas de blaze, cubos de lava…) y necesita agua: una fuente pegada al cubo (no se gasta) o un tanque o tubería al lado del
 * controlador (gasta {@code boilerWaterPerSecond} mB por segundo). Saca muchísima más energía por combustible que el horno
 * generador y solo quema lo que hace falta: con la energía llena, para.
 */
public class SteamBoilerBlockEntity extends StructureGeneratorBlockEntity {
    /** Energía que aún queda del combustible que está quemando. */
    private long fuelEnergy;
    private boolean water;
    private boolean fromTank;

    public SteamBoilerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STEAM_BOILER, pos, state, 16_000_000, 262_144);
    }

    @Override
    protected Block casing() {
        return ModBlocks.BOILER_CASING;
    }

    @Override
    public boolean isFuel(ItemStack stack) {
        return CaritechFurnaceBlockEntity.burnTime(stack) > 0;
    }

    @Override
    protected long production(ServerLevel level) {
        boolean running = false;
        if (checkStructure(level) && energy.getAmount() < energy.getCapacity() && (fuelEnergy > 0 || isFuel(items.get(FUEL)))) {
            water = drawWater(level);
            running = water;
        } else if (!formed) {
            water = false;
        }
        setLit(level, running);
        return running ? rules().config().boilerRate : 0;
    }

    @Override
    protected long generate(ServerLevel level, long rate) {
        long want = Math.min(rate, energy.getCapacity() - energy.getAmount());
        while (fuelEnergy < want) {
            ItemStack used = consumeFuel();
            if (used.isEmpty()) {
                break;
            }
            fuelEnergy += rules().boilerEnergyPerFuel(CaritechFurnaceBlockEntity.burnTime(used), efficiencyUpgrades);
        }
        long made = Math.min(want, fuelEnergy);
        if (made > 0) {
            fuelEnergy -= made;
            energy.add(made);
        }
        return made;
    }

    /** Agua para un segundo: una fuente pegada al cubo (gratis) o de un tanque al lado del controlador. */
    private boolean drawWater(ServerLevel level) {
        fromTank = false;
        if (center != null) {
            for (BlockPos p : BlockPos.betweenClosed(center.offset(-2, -2, -2), center.offset(2, 2, 2))) {
                int dx = Math.abs(p.getX() - center.getX());
                int dy = Math.abs(p.getY() - center.getY());
                int dz = Math.abs(p.getZ() - center.getZ());
                // Solo la capa de fuera del cubo y pegada a una cara (no las esquinas ni las aristas de fuera).
                int outside = (dx == 2 ? 1 : 0) + (dy == 2 ? 1 : 0) + (dz == 2 ? 1 : 0);
                if (outside != 1 || !level.isLoaded(p)) {
                    continue;
                }
                FluidState fluid = level.getFluidState(p);
                if (fluid.is(Fluids.WATER) && fluid.isSource()) {
                    return true;
                }
            }
        }
        long amount = rules().config().boilerWaterPerSecond * FluidConstants.BUCKET / 1000;
        if (amount <= 0) {
            return true;
        }
        for (Direction side : Direction.values()) {
            BlockPos at = worldPosition.relative(side);
            if (!level.isLoaded(at)) {
                continue;
            }
            Storage<FluidVariant> storage = FluidStorage.SIDED.find(level, at, side.getOpposite());
            if (storage != null && storage.supportsExtraction()) {
                try (Transaction transaction = Transaction.openOuter()) {
                    if (storage.extract(FluidVariant.of(Fluids.WATER), amount, transaction) == amount) {
                        transaction.commit();
                        fromTank = true;
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Override
    public boolean accepts(UpgradeKind kind) {
        return kind == UpgradeKind.EFFICIENCY || super.accepts(kind);
    }

    @Override
    protected String nameKey() {
        return "block.caricraft.steam_boiler";
    }

    @Override
    protected Component detail() {
        if (!formed) {
            return Component.translatable("caricraft.caritech.detail.structure_missing", missing);
        }
        ItemStack fuel = items.get(FUEL);
        Component fuelText = fuel.isEmpty() ? Component.translatable("caricraft.caritech.detail.no_fuel")
                : Component.translatable("caricraft.caritech.detail.fuel", fuel.getCount(), fuel.getHoverName());
        Component waterText = Component.translatable(!water ? "caricraft.caritech.detail.water_no"
                : fromTank ? "caricraft.caritech.detail.water_tank" : "caricraft.caritech.detail.water_source");
        return Component.translatable("caricraft.caritech.detail.boiler", fuelText, waterText);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong("FuelEnergy", fuelEnergy);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        fuelEnergy = tag.getLong("FuelEnergy");
    }
}
