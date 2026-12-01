package com.chicoestudioso.caricraft.core.energy;

/**
 * Niveles de Caritech (cables y baterías): cobre, hierro, oro y diamante. Cada uno mueve cuatro veces más energía que el
 * anterior. La energía es la de Team Reborn Energy (E), la misma que usan Oritech y Tech Reborn.
 */
public enum EnergyTier {
    COPPER("copper", 128),
    IRON("iron", 512),
    GOLD("gold", 2048),
    DIAMOND("diamond", 8192);

    private final String id;
    private final long transfer;

    EnergyTier(String id, long transfer) {
        this.id = id;
        this.transfer = transfer;
    }

    public String id() {
        return id;
    }

    /** E por tick que pasa por un cable de este nivel. */
    public long transfer() {
        return transfer;
    }

    public EnergyTier next() {
        return this == DIAMOND ? null : values()[ordinal() + 1];
    }

    public static EnergyTier of(String id) {
        for (EnergyTier tier : values()) {
            if (tier.id.equals(id)) {
                return tier;
            }
        }
        return null;
    }
}
