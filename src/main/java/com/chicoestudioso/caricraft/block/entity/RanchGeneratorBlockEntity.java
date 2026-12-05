package com.chicoestudioso.caricraft.block.entity;

import com.chicoestudioso.caricraft.server.caritech.RanchProbe;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Generador de rancho (CobbleCari): genera poco a poco con los Pokémon de los ranchos (bloques redil de Cobblemon) de
 * alrededor; los de tipo eléctrico, el triple. Sin Cobblemon no genera nada.
 *
 * <p>Al volver a cargarse tras un rato parado (chunk descargado con el servidor encendido), recupera la energía que le
 * tocaba por ese tiempo, con el tope de horas del Recolector del rancho y sin pasar de lo que le cabe.
 */
public class RanchGeneratorBlockEntity extends GeneratorBlockEntity {
    private int pokemon;
    private int electric;
    /** Último tick de juego en que estuvo funcionando (0 si nunca). */
    private long lastSeen;

    public RanchGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RANCH_GENERATOR, pos, state, 400_000);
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
        long production = rules().ranch(pokemon, electric, efficiencyUpgrades);
        catchUp(level, production);
        return production;
    }

    /** Energía del tiempo parado (se mira cada segundo, justo después de calcular lo que genera ahora). */
    private void catchUp(ServerLevel level, long production) {
        long now = level.getGameTime();
        long last = lastSeen;
        lastSeen = now;
        setChanged();
        com.chicoestudioso.caricraft.server.CaricraftServer mod = com.chicoestudioso.caricraft.server.CaricraftServer.get();
        if (last <= 0 || mod == null) {
            return;
        }
        com.chicoestudioso.caricraft.config.CaricraftConfig.RanchConfig config = mod.core().config().ranch;
        long away = com.chicoestudioso.caricraft.core.ranch.RanchMath.away(last, now, config.minAwaySeconds * 20L);
        if (!config.generatorCatchUp || away <= 0 || production <= 0) {
            return;
        }
        long ticks = Math.min(away, com.chicoestudioso.caricraft.core.ranch.RanchMath.maxTicks(config.maxHours));
        long perTick = rules().boosted(production, speedUpgrades);
        long gained = com.chicoestudioso.caricraft.core.ranch.RanchMath.energy(perTick, ticks, energy.getCapacity() - energy.getAmount());
        if (gained > 0) {
            energy.add(gained);
        }
    }

    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong("LastSeen", lastSeen);
    }

    @Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        lastSeen = tag.getLong("LastSeen");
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
