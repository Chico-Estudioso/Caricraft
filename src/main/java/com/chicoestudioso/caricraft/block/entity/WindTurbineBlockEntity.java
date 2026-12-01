package com.chicoestudioso.caricraft.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** Aerogenerador canalizado: más arriba y más despejado, más viento; con lluvia o tormenta, más aún. */
public class WindTurbineBlockEntity extends GeneratorBlockEntity {
    private double openness;

    public WindTurbineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WIND_TURBINE, pos, state, 20_000);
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
        return rules().wind(worldPosition.getY(), openness, level.isRaining(), level.isThundering());
    }

    @Override
    protected String nameKey() {
        return "block.caricraft.wind_turbine";
    }

    @Override
    protected Component detail() {
        return Component.translatable("caricraft.caritech.detail.wind", worldPosition.getY(), Math.round(openness * 100));
    }
}
