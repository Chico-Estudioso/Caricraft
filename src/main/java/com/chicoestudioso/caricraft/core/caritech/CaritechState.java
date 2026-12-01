package com.chicoestudioso.caricraft.core.caritech;

/** Lo que el dúo tiene de Caritech fuera de los bloques: si ya estrenó el Infusor mecánico (entregó los materiales). */
public final class CaritechState {
    /** Se entregaron los bloques de diamante y esmeralda del Infusor mecánico. */
    public boolean mechReady;

    public void mergeFrom(CaritechState other) {
        mechReady |= other.mechReady;
    }

    public void copyFrom(CaritechState other) {
        mechReady = other.mechReady;
    }
}
