package com.chicoestudioso.caricraft.block.entity;

import com.chicoestudioso.caricraft.core.energy.HeatSource;
import com.chicoestudioso.caricraft.core.energy.UpgradeKind;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/**
 * Generador termoeléctrico (Caritech 6): genera con la diferencia de calor entre lo que tiene alrededor. Cada segundo suma
 * los puntos de calor (lava, magma, fuego, hogueras) y de frío (agua, nieve, hielo) de los 26 bloques que lo rodean; rinde
 * según el lado que menos tenga. No gasta nada.
 */
public class ThermoGeneratorBlockEntity extends GeneratorBlockEntity {
    private int heat;
    private int cold;

    public ThermoGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.THERMO_GENERATOR, pos, state, 2_000_000, 65_536);
    }

    @Override
    protected long production(ServerLevel level) {
        int h = 0;
        int c = 0;
        for (BlockPos p : BlockPos.betweenClosed(worldPosition.offset(-1, -1, -1), worldPosition.offset(1, 1, 1))) {
            if (p.equals(worldPosition) || !level.isLoaded(p)) {
                continue;
            }
            HeatSource source = source(level.getBlockState(p), level.getFluidState(p));
            if (source != null) {
                h += source.heat();
                c += source.cold();
            }
        }
        heat = h;
        cold = c;
        return rules().thermo(heat, cold, efficiencyUpgrades);
    }

    /** Qué cuenta un bloque para el termoeléctrico, o {@code null} si nada. */
    static HeatSource source(BlockState state, FluidState fluid) {
        if (fluid.is(Fluids.LAVA) || fluid.is(Fluids.FLOWING_LAVA)) {
            return fluid.isSource() ? HeatSource.LAVA_SOURCE : HeatSource.LAVA_FLOWING;
        }
        if (fluid.is(Fluids.WATER) || fluid.is(Fluids.FLOWING_WATER)) {
            return fluid.isSource() ? HeatSource.WATER_SOURCE : HeatSource.WATER_FLOWING;
        }
        if (state.is(Blocks.MAGMA_BLOCK)) {
            return HeatSource.MAGMA_BLOCK;
        }
        if (state.is(Blocks.FIRE)) {
            return HeatSource.FIRE;
        }
        if (state.is(Blocks.SOUL_FIRE)) {
            return HeatSource.SOUL_FIRE;
        }
        if (state.is(Blocks.CAMPFIRE) && state.getValue(CampfireBlock.LIT)) {
            return HeatSource.CAMPFIRE;
        }
        if (state.is(Blocks.SOUL_CAMPFIRE) && state.getValue(CampfireBlock.LIT)) {
            return HeatSource.SOUL_CAMPFIRE;
        }
        if (state.is(Blocks.BLUE_ICE)) {
            return HeatSource.BLUE_ICE;
        }
        if (state.is(Blocks.PACKED_ICE)) {
            return HeatSource.PACKED_ICE;
        }
        if (state.is(Blocks.ICE) || state.is(Blocks.FROSTED_ICE)) {
            return HeatSource.ICE;
        }
        if (state.is(Blocks.POWDER_SNOW)) {
            return HeatSource.POWDER_SNOW;
        }
        if (state.is(Blocks.SNOW_BLOCK)) {
            return HeatSource.SNOW_BLOCK;
        }
        return null;
    }

    @Override
    public boolean accepts(UpgradeKind kind) {
        return kind == UpgradeKind.EFFICIENCY || super.accepts(kind);
    }

    @Override
    protected String nameKey() {
        return "block.caricraft.thermo_generator";
    }

    @Override
    protected Component detail() {
        return Component.translatable("caricraft.caritech.detail.thermo", heat, cold, rules().thermoTarget(efficiencyUpgrades));
    }
}
