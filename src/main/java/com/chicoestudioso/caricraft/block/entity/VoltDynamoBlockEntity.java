package com.chicoestudioso.caricraft.block.entity;

import com.chicoestudioso.caricraft.core.energy.UpgradeKind;
import com.chicoestudioso.caricraft.server.caritech.RanchProbe;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Dinamo Voltio (CobbleCari, Caritech 6): el hermano mayor del generador de rancho. Solo cuentan los Pokémon de tipo
 * eléctrico de los ranchos de alrededor, y cada uno genera según su nivel; con tormenta, más. Sin Cobblemon no genera.
 */
public class VoltDynamoBlockEntity extends GeneratorBlockEntity {
    private int electric;
    private int best;

    public VoltDynamoBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.VOLT_DYNAMO, pos, state, 4_000_000, 131_072);
    }

    @Override
    protected long production(ServerLevel level) {
        RanchProbe probe = RanchProbe.get();
        if (probe == null) {
            electric = 0;
            best = 0;
            return 0;
        }
        int[] levels = probe.electricLevels(level, worldPosition, rules().ranchRadius(rangeUpgrades));
        electric = levels.length;
        int top = 0;
        for (int lvl : levels) {
            top = Math.max(top, lvl);
        }
        best = top;
        return rules().dynamo(levels, level.isThundering(), efficiencyUpgrades);
    }

    @Override
    public boolean accepts(UpgradeKind kind) {
        return kind == UpgradeKind.EFFICIENCY || kind == UpgradeKind.RANGE || super.accepts(kind);
    }

    @Override
    protected String nameKey() {
        return "block.caricraft.volt_dynamo";
    }

    @Override
    protected Component detail() {
        if (RanchProbe.get() == null) {
            return Component.translatable("caricraft.caritech.detail.no_cobblemon");
        }
        return Component.translatable("caricraft.caritech.detail.dynamo", electric, Math.min(electric, rules().dynamoMaxPokemon(efficiencyUpgrades)),
                best, rules().ranchRadius(rangeUpgrades));
    }
}
