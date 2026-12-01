package com.chicoestudioso.caricraft.core.energy;

import com.chicoestudioso.caricraft.config.CaricraftConfig;

import java.util.Arrays;

/**
 * Reglas de Caritech: cuánto genera cada generador según el mundo (sol, viento, vibraciones, Pokémon del rancho,
 * molineros de la aldea), lo que suman las mejoras y cómo se reparte la energía de un cable entre las máquinas. Java puro:
 * el servidor le pasa lo que ve en el mundo. Ver docs/CARITECH.md.
 */
public final class EnergyRules {
    /** Ticks de un día de Minecraft. */
    public static final long DAY_TICKS = 24_000;

    private final CaricraftConfig.CaritechConfig config;

    public EnergyRules(CaricraftConfig.CaritechConfig config) {
        this.config = config;
    }

    public CaricraftConfig.CaritechConfig config() {
        return config;
    }

    // ------------------------------------------------------------------ mejoras

    /** Generación con mejoras de velocidad: +50 % cada una (por defecto). */
    public long boosted(long base, int speedUpgrades) {
        int n = Math.max(0, Math.min(config.upgradeMax, speedUpgrades));
        return Math.round(base * (1 + config.speedUpgradeBonus * n));
    }

    /** Capacidad con mejoras de capacidad: una vez más la base cada una. */
    public long capacity(long base, int capacityUpgrades) {
        int n = Math.max(0, Math.min(config.upgradeMax, capacityUpgrades));
        return base * (1 + n);
    }

    // ------------------------------------------------------------------ generadores

    /**
     * Panel solar: lo máximo a mediodía, nada de noche y menos con lluvia o tormenta. Necesita ver el cielo.
     *
     * @param dayTime  hora del día en ticks (0 amanece, 6000 mediodía, 12000 anochece)
     * @param advanced panel avanzado (cuatro veces más)
     */
    public long solar(boolean seesSky, long dayTime, boolean raining, boolean thundering, boolean advanced) {
        if (!seesSky) {
            return 0;
        }
        long t = Math.floorMod(dayTime, DAY_TICKS);
        if (t >= 12_000) {
            return 0; // de noche
        }
        // Curva suave: 0 al amanecer y al anochecer, 1 a mediodía.
        double sun = Math.sin(Math.PI * t / 12_000.0);
        double weather = thundering ? 0.15 : raining ? 0.3 : 1.0;
        long peak = advanced ? config.solarRate * 4 : config.solarRate;
        return Math.round(peak * sun * weather);
    }

    /**
     * Aerogenerador: más cuanto más alto y despejado esté (aire alrededor), y más con lluvia o tormenta.
     *
     * @param openness parte de aire alrededor del rotor, de 0 a 1
     */
    public long wind(int y, double openness, boolean raining, boolean thundering) {
        double height = Math.max(0.25, Math.min(2.5, (y - 50) / 60.0));
        double open = Math.max(0, Math.min(1, openness));
        double weather = thundering ? 1.8 : raining ? 1.3 : 1.0;
        return Math.round(config.windRate * height * open * weather);
    }

    /** Resonador de sculk: energía por una vibración de esa frecuencia (1 a 15, como en el sensor de sculk). */
    public long vibration(int frequency) {
        return config.vibrationPerFrequency * Math.max(1, Math.min(15, frequency));
    }

    /** Tope de lo que captan las vibraciones en un segundo (para que una granja de pistones no rompa el equilibrio). */
    public long vibrationCap() {
        return config.vibrationMaxPerSecond;
    }

    /** Generador de rancho (CobbleCari): por cada Pokémon en los ranchos de alrededor; los de tipo eléctrico, el triple. */
    public long ranch(int pokemon, int electric) {
        int counted = Math.max(0, Math.min(config.ranchMaxPokemon, pokemon));
        int sparks = Math.max(0, Math.min(counted, electric));
        return config.ranchPerPokemon * (counted - sparks) + config.ranchPerPokemon * 3 * sparks;
    }

    /** Molino de la aldea (Caricraft & Compañía): por cada molinero trabajando, hasta 4; con buen ánimo, algo más. */
    public long mill(int workers, double averageMood) {
        int n = Math.max(0, Math.min(4, workers));
        double mood = 1 + Math.max(-10, Math.min(10, averageMood)) * 0.025; // ±25 %
        return Math.round(config.millPerWorker * n * mood);
    }

    // ------------------------------------------------------------------ reparto

    /**
     * Reparte {@code available} entre las máquinas, cada una con lo que acepta ({@code demand}), a partes iguales: si
     * una pide menos de su parte, lo que sobra va a las demás. Devuelve lo que recibe cada una.
     */
    public static long[] distribute(long available, long[] demand) {
        int n = demand.length;
        long[] given = new long[n];
        if (n == 0 || available <= 0) {
            return given;
        }
        Integer[] order = new Integer[n];
        for (int i = 0; i < n; i++) {
            order[i] = i;
        }
        Arrays.sort(order, (a, b) -> Long.compare(demand[a], demand[b]));
        long left = available;
        for (int k = 0; k < n; k++) {
            int i = order[k];
            long share = left / (n - k);
            long give = Math.max(0, Math.min(demand[i], share));
            if (k == n - 1) {
                give = Math.max(0, Math.min(demand[i], left));
            }
            given[i] = give;
            left -= give;
        }
        return given;
    }
}
