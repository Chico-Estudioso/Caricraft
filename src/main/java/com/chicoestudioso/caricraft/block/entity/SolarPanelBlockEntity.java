package com.chicoestudioso.caricraft.block.entity;

import com.chicoestudioso.caricraft.block.ModBlocks;
import com.chicoestudioso.caricraft.core.energy.EnergyRules;
import com.chicoestudioso.caricraft.core.energy.UpgradeKind;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Paneles de Caritech: el solar (normal, avanzado ×4 y de élite ×16) genera de día si ve el cielo; el lunar, de noche y
 * según la fase de la luna. Con lluvia o tormenta, menos.
 */
public class SolarPanelBlockEntity extends GeneratorBlockEntity {
    /** Tipo de panel según el bloque. */
    public enum Kind {
        BASIC("block.caricraft.solar_panel", 1, 50_000),
        ADVANCED("block.caricraft.solar_panel_advanced", EnergyRules.SOLAR_ADVANCED, 200_000),
        ELITE("block.caricraft.solar_panel_elite", EnergyRules.SOLAR_ELITE, 800_000),
        LUNAR("block.caricraft.lunar_panel", 0, 400_000);

        private final String key;
        private final int times;
        private final long capacity;

        Kind(String key, int times, long capacity) {
            this.key = key;
            this.times = times;
            this.capacity = capacity;
        }

        static Kind of(BlockState state) {
            if (state.is(ModBlocks.SOLAR_PANEL_ADVANCED)) {
                return ADVANCED;
            }
            if (state.is(ModBlocks.SOLAR_PANEL_ELITE)) {
                return ELITE;
            }
            if (state.is(ModBlocks.LUNAR_PANEL)) {
                return LUNAR;
            }
            return BASIC;
        }
    }

    private final Kind kind;

    public SolarPanelBlockEntity(BlockPos pos, BlockState state) {
        this(pos, state, Kind.of(state));
    }

    private SolarPanelBlockEntity(BlockPos pos, BlockState state, Kind kind) {
        super(ModBlockEntities.SOLAR_PANEL, pos, state, kind.capacity);
        this.kind = kind;
    }

    @Override
    protected long production(ServerLevel level) {
        boolean sky = level.canSeeSky(worldPosition.above()) && level.dimensionType().hasSkyLight() && !level.dimensionType().hasCeiling();
        if (kind == Kind.LUNAR) {
            return rules().lunar(sky, level.getDayTime(), level.getMoonPhase(), level.isRaining(), level.isThundering(), efficiencyUpgrades);
        }
        return rules().solar(sky, level.getDayTime(), level.isRaining(), level.isThundering(), kind.times, efficiencyUpgrades);
    }

    @Override
    public boolean accepts(UpgradeKind kind) {
        return kind == UpgradeKind.EFFICIENCY || super.accepts(kind);
    }

    @Override
    protected String nameKey() {
        return kind.key;
    }

    @Override
    protected Component detail() {
        if (kind != Kind.LUNAR || level == null) {
            return null;
        }
        // Fase de la luna y lo que rinde con ella.
        int phase = level.getMoonPhase();
        return Component.translatable("caricraft.caritech.detail.lunar", Component.translatable("caricraft.caritech.moon." + Math.floorMod(phase, 8)),
                Math.round(EnergyRules.moonPhaseFactor(phase) * 100));
    }
}
