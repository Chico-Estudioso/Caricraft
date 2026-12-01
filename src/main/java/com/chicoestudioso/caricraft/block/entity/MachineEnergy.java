package com.chicoestudioso.caricraft.block.entity;

import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import team.reborn.energy.api.EnergyStorage;

/**
 * Energía guardada en una máquina de Caritech. Como {@code SimpleEnergyStorage} de Team Reborn Energy, pero la capacidad
 * puede cambiar (con las mejoras de capacidad). Participa en las transacciones de Fabric.
 */
public class MachineEnergy extends SnapshotParticipant<Long> implements EnergyStorage {
    long amount;
    long capacity;
    long maxInsert;
    long maxExtract;
    private final Runnable onChange;

    public MachineEnergy(long capacity, long maxInsert, long maxExtract, Runnable onChange) {
        this.capacity = capacity;
        this.maxInsert = maxInsert;
        this.maxExtract = maxExtract;
        this.onChange = onChange;
    }

    @Override
    protected Long createSnapshot() {
        return amount;
    }

    @Override
    protected void readSnapshot(Long snapshot) {
        amount = snapshot;
    }

    @Override
    protected void onFinalCommit() {
        onChange.run();
    }

    @Override
    public boolean supportsInsertion() {
        return maxInsert > 0;
    }

    @Override
    public long insert(long max, TransactionContext transaction) {
        long inserted = Math.min(Math.min(maxInsert, max), capacity - amount);
        if (inserted > 0) {
            updateSnapshots(transaction);
            amount += inserted;
            return inserted;
        }
        return 0;
    }

    @Override
    public boolean supportsExtraction() {
        return maxExtract > 0;
    }

    @Override
    public long extract(long max, TransactionContext transaction) {
        long extracted = Math.min(Math.min(maxExtract, max), amount);
        if (extracted > 0) {
            updateSnapshots(transaction);
            amount -= extracted;
            return extracted;
        }
        return 0;
    }

    @Override
    public long getAmount() {
        return amount;
    }

    @Override
    public long getCapacity() {
        return capacity;
    }

    /** Fuera de transacciones (lo que genera cada tick, al cargar…). */
    public void set(long value) {
        amount = Math.max(0, Math.min(capacity, value));
    }

    public void add(long value) {
        set(amount + value);
    }

    public void setCapacity(long value) {
        capacity = Math.max(1, value);
        amount = Math.min(amount, capacity);
    }

    public void setRates(long insert, long extract) {
        maxInsert = insert;
        maxExtract = extract;
    }
}
