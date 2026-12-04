package com.chicoestudioso.caricraft.core.caritech;

import com.chicoestudioso.caricraft.core.energy.EnergyRules;

import java.util.ArrayList;
import java.util.List;

/**
 * Reglas de los hornos de Caritech (Java puro). El trabajo se cuenta en «ticks de horno normal»: una receta normal son 200 y
 * cada tick el horno avanza {@link #speed} de ellos (más con el nivel y los módulos de velocidad). El combustible se gasta al
 * mismo ritmo, así que un carbón funde los mismos 8 objetos que en un horno normal (más con eficiencia). Ver
 * docs/CARITECH.md.
 */
public final class FurnaceRules {
    private final EnergyRules energy;

    public FurnaceRules(EnergyRules energy) {
        this.energy = energy;
    }

    /** Ticks de horno normal que avanza por tick con ese nivel y esos módulos de velocidad. */
    public double speed(FurnaceTier tier, int speedUpgrades) {
        int n = Math.max(0, Math.min(energy.config().upgradeMax, speedUpgrades));
        return tier.speed() * (1 + energy.config().speedUpgradeBonus * n);
    }

    /** Ticks de combustible que gasta por tick mientras funde (o genera): los de {@link #speed}, menos con eficiencia. */
    public double fuelPerTick(FurnaceTier tier, int speedUpgrades, int efficiencyUpgrades) {
        return speed(tier, speedUpgrades) * energy.efficiencyCost(efficiencyUpgrades);
    }

    /** E por cada tick de horno normal con el módulo de fábrica (5 E por defecto), menos con eficiencia. */
    public double energyPerCookTick(int efficiencyUpgrades) {
        return energy.config().furnaceEnergyPerItem / (double) FurnaceTier.VANILLA_TICKS * energy.efficiencyCost(efficiencyUpgrades);
    }

    /** E que cuesta fundir un objeto de una receta de {@code cookTime} ticks con el módulo de fábrica. */
    public long energyPerItem(int cookTime, int efficiencyUpgrades) {
        return Math.round(energyPerCookTick(efficiencyUpgrades) * Math.max(1, cookTime));
    }

    /** E que cuesta avanzar {@code step} ticks de horno normal en una línea (al menos 1 si avanza algo). */
    public long energyForStep(double step, int efficiencyUpgrades) {
        if (step <= 0) {
            return 0;
        }
        return Math.max(1, (long) Math.ceil(energyPerCookTick(efficiencyUpgrades) * step));
    }

    /** Módulo generador: E por tick mientras quema (más con el nivel y la velocidad; el combustible dura menos igual). */
    public long generatorRate(FurnaceTier tier, int speedUpgrades) {
        return Math.round(energy.config().furnaceGeneratorPerBurnTick * speed(tier, speedUpgrades));
    }

    /** Módulo generador: E que saca de un combustible de {@code burnTicks} (más con eficiencia). */
    public long generatorEnergyPerFuel(int burnTicks, int efficiencyUpgrades) {
        return Math.round(energy.config().furnaceGeneratorPerBurnTick * Math.max(0, burnTicks) / energy.efficiencyCost(efficiencyUpgrades));
    }

    /** Objetos que funde un combustible de {@code burnTicks} con una receta normal (8 un carbón sin módulos). */
    public double itemsPerFuel(int burnTicks, int efficiencyUpgrades) {
        return Math.max(0, burnTicks) / (FurnaceTier.VANILLA_TICKS * energy.efficiencyCost(efficiencyUpgrades));
    }

    /** Líneas que funden a la vez: las del nivel con fábrica, una con combustible y ninguna como generador. */
    public static int lanes(FurnaceTier tier, FurnaceFunction function) {
        return switch (function) {
            case FACTORY -> tier.lanes();
            case FUEL -> 1;
            case GENERATOR -> 0;
        };
    }

    /** Lo que tarda (en ticks reales, redondeado hacia arriba) una receta de {@code cookTime} con ese nivel y módulos. */
    public int realTicks(FurnaceTier tier, int speedUpgrades, int cookTime) {
        return (int) Math.ceil(Math.max(1, cookTime) / speed(tier, speedUpgrades) - 1e-9);
    }

    /** Un movimiento de objetos entre líneas: {@code amount} de la entrada {@code from} a la {@code to}. */
    public record Move(int from, int to, int amount) {
    }

    /**
     * Reparte las entradas entre las líneas para que funda en todas a la vez: cada línea vacía se queda con la mitad de la
     * línea que más tiene (si tiene más de uno). {@code items} es lo que hay en cada línea (cualquier clave que distinga
     * objetos; {@code null} si está vacía) y {@code counts}, cuántos.
     */
    public static List<Move> balance(Object[] items, int[] counts) {
        Object[] kind = items.clone();
        int[] count = counts.clone();
        List<Move> moves = new ArrayList<>();
        for (int empty = 0; empty < count.length; empty++) {
            if (count[empty] > 0 && kind[empty] != null) {
                continue;
            }
            int best = -1;
            for (int i = 0; i < count.length; i++) {
                if (i != empty && kind[i] != null && count[i] > 1 && (best < 0 || count[i] > count[best])) {
                    best = i;
                }
            }
            if (best < 0) {
                break;
            }
            int amount = count[best] / 2;
            moves.add(new Move(best, empty, amount));
            count[best] -= amount;
            count[empty] = amount;
            kind[empty] = kind[best];
        }
        return moves;
    }
}
