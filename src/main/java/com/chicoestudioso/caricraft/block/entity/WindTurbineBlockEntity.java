package com.chicoestudioso.caricraft.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Aerogenerador canalizado: más arriba y más despejado, más viento; con lluvia o tormenta, más aún. Por la altura capta del
 * 25 % (Y 65 o menos) al 250 % (Y 200 o más; 25 bloques menos por cada módulo de eficiencia).
 */
public class WindTurbineBlockEntity extends GeneratorBlockEntity {
    private double openness;

    public WindTurbineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WIND_TURBINE, pos, state, 200_000);
    }

    @Override
    protected long production(ServerLevel level) {
        // Aire en un cubo de 5×5×3 alrededor del rotor (sin contar el propio bloque).
        int air = 0;
        int total = 0;
        for (BlockPos p : BlockPos.betweenClosed(worldPosition.offset(-2, -1, -2), worldPosition.offset(2, 1, 2))) {
            if (p.equals(worldPosition)) {
                continue;
            }
            total++;
            if (level.isLoaded(p) && level.getBlockState(p).isAir()) {
                air++;
            }
        }
        openness = total == 0 ? 0 : air / (double) total;
        return rules().wind(worldPosition.getY(), openness, level.isRaining(), level.isThundering(), efficiencyUpgrades);
    }

    @Override
    public boolean accepts(com.chicoestudioso.caricraft.core.energy.UpgradeKind kind) {
        return kind == com.chicoestudioso.caricraft.core.energy.UpgradeKind.EFFICIENCY || super.accepts(kind);
    }

    @Override
    protected String nameKey() {
        return "block.caricraft.wind_turbine";
    }

    @Override
    protected Component detail() {
        // Altura, viento que le llega por la altura (25 % a 250 %), desde qué Y ya capta el máximo y cuánto aire tiene alrededor.
        int y = worldPosition.getY();
        return Component.translatable("caricraft.caritech.detail.wind", y, Math.round(rules().windHeight(y, efficiencyUpgrades) * 100),
                rules().windTopY(efficiencyUpgrades), Math.round(openness * 100));
    }
}
