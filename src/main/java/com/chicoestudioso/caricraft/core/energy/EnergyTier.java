package com.chicoestudioso.caricraft.core.energy;

/**
 * Niveles de Caritech (cables y baterías): cobre, hierro, oro, diamante, netherita y estelar. Cada uno mueve cuatro veces más
 * energía que el anterior. La energía es la de Team Reborn Energy (E), la misma que usan Oritech y Tech Reborn.
 *
 * <p>Caritech 6 multiplicó por cuatro los de antes (el de cobre pasó de 128 a 512 E/t) y añadió netherita y estelar para
 * mover lo que dan los generadores pesados.</p>
 */
public enum EnergyTier {
    COPPER("copper", 512),
    IRON("iron", 2_048),
    GOLD("gold", 8_192),
    DIAMOND("diamond", 32_768),
    NETHERITE("netherite", 131_072),
    STELLAR("stellar", 524_288);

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
        return ordinal() == values().length - 1 ? null : values()[ordinal() + 1];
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
