package com.chicoestudioso.caricraft.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.api.base.LimitingEnergyStorage;

/**
 * Máquina de Caritech que gasta energía (acuñadora, procesador de menas, destilador). La energía entra por cualquier lado
 * (cables o máquinas de otros mods) y no sale. Cada tick hace su trabajo con lo que tenga.
 */
public abstract class WorkerBlockEntity extends MachineBlockEntity {
    private final EnergyStorage input;

    protected WorkerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, long capacity, long maxInsert) {
        super(type, pos, state, capacity, maxInsert, 0);
        this.input = new LimitingEnergyStorage(energy, maxInsert, 0);
    }

    @Override
    public EnergyStorage sideStorage(Direction side) {
        return input;
    }

    /** Trabajo de un tick (solo en el servidor). */
    protected abstract void work(ServerLevel level);

    public static void tick(Level level, BlockPos pos, BlockState state, WorkerBlockEntity be) {
        if (level instanceof ServerLevel server) {
            be.work(server);
        }
    }

    /** Gasta hasta {@code max} de energía y devuelve lo gastado. */
    protected long draw(long max) {
        long use = Math.max(0, Math.min(max, energy.amount));
        if (use > 0) {
            energy.set(energy.amount - use);
            setChanged();
        }
        return use;
    }

    /** Clic derecho con algo en la mano: si la máquina lo acepta, lo mete y devuelve {@code true}. */
    public boolean useHeld(ServerPlayer player, ItemStack stack) {
        return false;
    }

    /**
     * En el cliente: si la máquina aceptaría este objeto (para no poner el bloque que se lleva en la mano, como el
     * cristal, al meterlo en la máquina).
     */
    public boolean acceptsOnClient(ItemStack stack) {
        return false;
    }

    /** Clic derecho con la mano vacía: por defecto, la información en la barra de acción. */
    public void useEmpty(ServerPlayer player) {
        player.displayClientMessage(info(), true);
    }

    /** Al ponerla. Devuelve {@code false} si no se puede (y entonces se quita y se devuelve). */
    public boolean onPlaced(ServerPlayer player) {
        return true;
    }

    /** Al quitarla (romperla, desmontarla o por una explosión). */
    public void onRemoved(ServerLevel level) {
    }
}
