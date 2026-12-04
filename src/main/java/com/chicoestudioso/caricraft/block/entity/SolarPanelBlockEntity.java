package com.chicoestudioso.caricraft.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** Panel solar: genera de día si ve el cielo; menos con lluvia. El avanzado, cuatro veces más. */
public class SolarPanelBlockEntity extends GeneratorBlockEntity {
    private final boolean advanced;

    public SolarPanelBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SOLAR_PANEL, pos, state, 10_000);
        this.advanced = state.is(com.chicoestudioso.caricraft.block.ModBlocks.SOLAR_PANEL_ADVANCED);
    }

    @Override
    protected long production(ServerLevel level) {
        boolean sky = level.canSeeSky(worldPosition.above()) && level.dimensionType().hasSkyLight() && !level.dimensionType().hasCeiling();
        return rules().solar(sky, level.getDayTime(), level.isRaining(), level.isThundering(), advanced, efficiencyUpgrades);
    }

    @Override
    public boolean accepts(com.chicoestudioso.caricraft.core.energy.UpgradeKind kind) {
        return kind == com.chicoestudioso.caricraft.core.energy.UpgradeKind.EFFICIENCY || super.accepts(kind);
    }

    @Override
    protected String nameKey() {
        return advanced ? "block.caricraft.solar_panel_advanced" : "block.caricraft.solar_panel";
    }
}
