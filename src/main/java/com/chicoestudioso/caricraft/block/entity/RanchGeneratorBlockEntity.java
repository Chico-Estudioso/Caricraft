package com.chicoestudioso.caricraft.block.entity;

import com.chicoestudioso.caricraft.server.caritech.RanchProbe;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Generador de rancho (CobbleCari): genera poco a poco con los Pokémon de los ranchos (bloques redil de Cobblemon) de
 * alrededor; los de tipo eléctrico, el triple. Sin Cobblemon no genera nada.
 */
public class RanchGeneratorBlockEntity extends GeneratorBlockEntity {
    private int pokemon;
    private int electric;

    public RanchGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RANCH_GENERATOR, pos, state, 20_000);
    }

    @Override
    protected long production(ServerLevel level) {
        RanchProbe probe = RanchProbe.get();
        if (probe == null) {
            pokemon = 0;
            electric = 0;
            return 0;
        }
        int[] count = probe.count(level, worldPosition, rules().ranchRadius(rangeUpgrades));
        pokemon = count[0];
        electric = count[1];
        return rules().ranch(pokemon, electric, efficiencyUpgrades);
    }

    @Override
    public boolean accepts(com.chicoestudioso.caricraft.core.energy.UpgradeKind kind) {
        return kind == com.chicoestudioso.caricraft.core.energy.UpgradeKind.EFFICIENCY
                || kind == com.chicoestudioso.caricraft.core.energy.UpgradeKind.RANGE || super.accepts(kind);
    }

    @Override
    protected String nameKey() {
        return "block.caricraft.ranch_generator";
    }

    @Override
    protected Component detail() {
        return RanchProbe.get() == null ? Component.translatable("caricraft.caritech.detail.no_cobblemon")
                : Component.translatable("caricraft.caritech.detail.ranch", pokemon, electric, rules().ranchRadius(rangeUpgrades),
                rules().ranchMaxPokemon(efficiencyUpgrades));
    }
}
