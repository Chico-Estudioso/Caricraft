package com.chicoestudioso.caricraft.core.enchanting;

import com.chicoestudioso.caricraft.core.challenge.ChallengeTier;

/**
 * Cuándo se abre el Infusor de encantamientos: al llegar el dúo a una categoría y un nivel del Desafío Dúo (por
 * defecto, nivel 10 en la categoría Infierno). Con el desafío o sus categorías desactivados no se exige la categoría;
 * con el desafío desactivado, tampoco el nivel. El Desencantador no tiene requisito.
 */
public final class InfuserGate {
    private InfuserGate() {
    }

    /**
     * @param challengeOn  el Desafío Dúo está activado
     * @param tiersOn      las categorías del desafío están activadas
     * @param tier         categoría actual del dúo
     * @param level        nivel de desafío actual del dúo
     * @param neededTier   categoría que hace falta
     * @param neededLevel  nivel que hace falta (1 o menos = ninguno)
     * @return el Infusor está abierto
     */
    public static boolean open(boolean challengeOn, boolean tiersOn, ChallengeTier tier, int level, ChallengeTier neededTier, int neededLevel) {
        if (!challengeOn) {
            return true;
        }
        boolean tierOk = !tiersOn || neededTier == null || (tier != null && tier.ordinal() >= neededTier.ordinal());
        return tierOk && level >= neededLevel;
    }

    /** Categoría de la configuración ({@code overworld}, {@code nether} o {@code end}); si no es válida, Infierno. */
    public static ChallengeTier tierOf(String id) {
        for (ChallengeTier tier : ChallengeTier.values()) {
            if (tier.id().equalsIgnoreCase(id == null ? "" : id.strip())) {
                return tier;
            }
        }
        return ChallengeTier.NETHER;
    }
}
