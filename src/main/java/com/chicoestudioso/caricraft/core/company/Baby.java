package com.chicoestudioso.caricraft.core.company;

import java.util.UUID;

/**
 * Bebé del dúo: lo lleva un jugador en el inventario hasta que puede dejarlo en el suelo y se convierte en un niño de la
 * aldea. El objeto solo guarda el id; los datos viven aquí para que no se pueda duplicar.
 *
 * @param parentB    {@code null} si solo hay un padre conocido
 * @param parentSeed semilla del padre o madre compañero (para parecerse), o 0
 */
public record Baby(UUID id, String name, boolean female, long seed, UUID parentA, String parentAName, UUID parentB, String parentBName,
                   long parentSeed, long bornAt) {
    /** Momento en que ya se puede dejar en el suelo. */
    public long readyAt(long growMillis) {
        return bornAt + growMillis;
    }
}
