package com.chicoestudioso.caricraft.block.entity;

import com.chicoestudioso.caricraft.server.caritech.CaritechText;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.api.base.LimitingEnergyStorage;

/**
 * Generador de Caritech: cada segundo mira cuánto puede generar ({@link #production}), lo suma cada tick con las mejoras
 * de velocidad y empuja lo guardado a los cables o máquinas de alrededor. Por cualquier lado se le puede sacar energía
 * (para las máquinas de otros mods que la piden).
 */
public abstract class GeneratorBlockEntity extends MachineBlockEntity {
    /** Lo que empuja como mucho por tick a cada lado. */
    public static final long OUTPUT = 4096;
    private final EnergyStorage output = new LimitingEnergyStorage(energy, 0, OUTPUT);
    /** E por tick ahora (ya con las mejoras). */
    protected long rate;
    private final int offset;

    protected GeneratorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, long baseCapacity) {
        super(type, pos, state, baseCapacity, 0, OUTPUT);
        this.offset = Math.floorMod(pos.hashCode(), 20);
    }

    /** E por tick sin mejoras, según lo que hay alrededor (se mira cada segundo). */
    protected abstract long production(ServerLevel level);

    /** Clave del nombre para la información. */
    protected abstract String nameKey();

    /** Dato extra de la información (Pokémon, molineros, altura…), o {@code null}. */
    protected Component detail() {
        return null;
    }

    public long rate() {
        return rate;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, GeneratorBlockEntity be) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        if (server.getGameTime() % 20 == be.offset) {
            be.rate = rules().boosted(be.production(server), be.speedUpgrades);
        }
        if (be.rate > 0 && be.energy.amount < be.energy.capacity) {
            be.energy.add(be.rate);
            be.setChanged();
        }
        if (be.energy.amount > 0) {
            for (Direction side : Direction.values()) {
                if (be.energy.amount <= 0) {
                    break;
                }
                be.pushTo(server, side, be.output, OUTPUT);
            }
        }
    }

    @Override
    public EnergyStorage sideStorage(Direction side) {
        return output;
    }

    @Override
    public Component info() {
        return CaritechText.generator(nameKey(), rate, energy.amount, energy.capacity, speedUpgrades, capacityUpgrades,
                rules().config().upgradeMax, detail());
    }
}
