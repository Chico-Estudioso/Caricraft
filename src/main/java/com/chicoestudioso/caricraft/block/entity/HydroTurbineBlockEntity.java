package com.chicoestudioso.caricraft.block.entity;

import com.chicoestudioso.caricraft.core.energy.UpgradeKind;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.tags.FluidTags;

/**
 * Turbina hidráulica (Caritech 6): va debajo de una cascada. Cada segundo cuenta los bloques de agua cayendo seguidos que
 * tiene justo encima (agua que baja, no fuentes quietas) y genera por cada uno. Día y noche, sin combustible.
 */
public class HydroTurbineBlockEntity extends GeneratorBlockEntity {
    private int falling;

    public HydroTurbineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HYDRO_TURBINE, pos, state, 4_000_000, 131_072);
    }

    @Override
    protected long production(ServerLevel level) {
        int max = rules().hydroMaxBlocks(efficiencyUpgrades);
        int count = 0;
        BlockPos.MutableBlockPos p = worldPosition.mutable();
        for (int i = 0; i < max; i++) {
            p.move(0, 1, 0);
            if (!level.isLoaded(p) || !isFalling(level.getFluidState(p))) {
                break;
            }
            count++;
        }
        falling = count;
        return rules().hydro(falling, efficiencyUpgrades);
    }

    /** Agua que cae: fluye (no es una fuente) y viene de arriba. */
    static boolean isFalling(FluidState fluid) {
        return fluid.is(FluidTags.WATER) && !fluid.isSource() && fluid.hasProperty(FlowingFluid.FALLING) && fluid.getValue(FlowingFluid.FALLING);
    }

    @Override
    public boolean accepts(UpgradeKind kind) {
        return kind == UpgradeKind.EFFICIENCY || super.accepts(kind);
    }

    @Override
    protected String nameKey() {
        return "block.caricraft.hydro_turbine";
    }

    @Override
    protected Component detail() {
        return Component.translatable("caricraft.caritech.detail.hydro", falling, rules().hydroMaxBlocks(efficiencyUpgrades));
    }
}
