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
    /** Lo menos que cuesta trabajar con módulos de eficiencia (un 60 % de ahorro como mucho). */
    public static final double MIN_EFFICIENCY_COST = 0.4;
    /** Bloques a la redonda del resonador de sculk sin módulos y como mucho (Minecraft no avisa de vibraciones más lejanas). */
    public static final int VIBRATION_RADIUS = 8;
    public static final int VIBRATION_MAX_RADIUS = 16;
    /** Lo más lejos que busca ranchos el generador de rancho, con módulos de alcance. */
    public static final int RANCH_MAX_RADIUS = 16;
    /** Aerogenerador: lo que multiplica la altura como poco y como mucho. */
    public static final double WIND_MIN_HEIGHT = 0.25;
    public static final double WIND_MAX_HEIGHT = 2.5;
    /** Panel solar avanzado y de élite: veces lo que da el panel solar normal. */
    public static final int SOLAR_ADVANCED = 4;
    public static final int SOLAR_ELITE = 16;
    /** Panel lunar según la fase de la luna (0 = llena, 4 = nueva), como la devuelve Minecraft. */
    private static final double[] MOON = {1.0, 0.75, 0.5, 0.25, 0.1, 0.25, 0.5, 0.75};
    /** Termoeléctrico: lo menos que hace falta de calor y de frío para el máximo, con módulos de eficiencia. */
    public static final int THERMO_MIN_TARGET = 4;
    /** Dinamo Voltio: lo que multiplica la tormenta. */
    public static final double DYNAMO_STORM = 1.5;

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
        return boosted(base, speedUpgrades, config.speedUpgradeBonus);
    }

    /**
     * Generación con mejoras de velocidad que suman {@code bonus} cada una. La caldera de vapor y el núcleo estelar usan
     * {@code heavySpeedBonus} (+12,5 %, ×1,5 con cuatro) para no desbordar los cables.
     */
    public long boosted(long base, int speedUpgrades, double bonus) {
        int n = Math.max(0, Math.min(config.upgradeMax, speedUpgrades));
        return Math.round(base * (1 + Math.max(0, bonus) * n));
    }

    /** Capacidad con mejoras de capacidad: una vez más la base cada una. */
    public long capacity(long base, int capacityUpgrades) {
        int n = Math.max(0, Math.min(config.upgradeMax, capacityUpgrades));
        return base * (1 + n);
    }

    /**
     * Lo que cuesta trabajar con módulos de eficiencia, en partes de 1: cada uno ahorra {@code efficiencyStep} (15 %) de la
     * energía o el combustible, hasta un 60 % como mucho.
     */
    public double efficiencyCost(int efficiencyUpgrades) {
        int n = Math.max(0, Math.min(config.upgradeMax, efficiencyUpgrades));
        return Math.max(MIN_EFFICIENCY_COST, 1 - config.efficiencyStep * n);
    }

    /** Lo que cuesta un trabajo de {@code energy} E con esos módulos de eficiencia (al menos 1 si costaba algo). */
    public long efficient(long energy, int efficiencyUpgrades) {
        if (energy <= 0) {
            return 0;
        }
        return Math.max(1, Math.round(energy * efficiencyCost(efficiencyUpgrades)));
    }

    // ------------------------------------------------------------------ generadores

    /**
     * Panel solar: lo máximo a mediodía, nada de noche y menos con lluvia o tormenta. Necesita ver el cielo.
     *
     * @param dayTime  hora del día en ticks (0 amanece, 6000 mediodía, 12000 anochece)
     * @param advanced panel avanzado (cuatro veces más)
     */
    public long solar(boolean seesSky, long dayTime, boolean raining, boolean thundering, boolean advanced) {
        return solar(seesSky, dayTime, raining, thundering, advanced, 0);
    }

    /**
     * Panel solar con módulos de eficiencia: cada uno recupera un 10 % de lo que se pierde al amanecer y al anochecer y un
     * 20 % de lo que quita el mal tiempo. De noche sigue sin generar.
     */
    public long solar(boolean seesSky, long dayTime, boolean raining, boolean thundering, boolean advanced, int efficiency) {
        return solar(seesSky, dayTime, raining, thundering, advanced ? SOLAR_ADVANCED : 1, efficiency);
    }

    /**
     * Panel solar de cualquier tamaño: {@code times} veces el normal (1 el normal, {@link #SOLAR_ADVANCED} el avanzado y
     * {@link #SOLAR_ELITE} el de élite).
     */
    public long solar(boolean seesSky, long dayTime, boolean raining, boolean thundering, int times, int efficiency) {
        if (!seesSky) {
            return 0;
        }
        long t = Math.floorMod(dayTime, DAY_TICKS);
        if (t >= 12_000) {
            return 0; // de noche
        }
        int n = Math.max(0, Math.min(config.upgradeMax, efficiency));
        // Curva suave: 0 al amanecer y al anochecer, 1 a mediodía.
        double sun = Math.sin(Math.PI * t / 12_000.0);
        sun = Math.min(1, sun + (1 - sun) * 0.1 * n);
        double weather = thundering ? 0.15 : raining ? 0.3 : 1.0;
        weather = Math.min(1, weather + (1 - weather) * 0.2 * n);
        long peak = config.solarRate * Math.max(1, times);
        return Math.round(peak * sun * weather);
    }

    /**
     * Panel lunar: el complemento del solar. Genera de noche si ve el cielo, lo máximo a medianoche y según la fase de la luna
     * (llena 100 %, nueva 10 %). Con lluvia o tormenta, menos; los módulos de eficiencia recuperan lo mismo que en el solar.
     *
     * @param moonPhase fase de la luna de Minecraft (0 llena … 4 nueva … 7)
     */
    public long lunar(boolean seesSky, long dayTime, int moonPhase, boolean raining, boolean thundering, int efficiency) {
        if (!seesSky) {
            return 0;
        }
        long t = Math.floorMod(dayTime, DAY_TICKS);
        if (t < 12_000) {
            return 0; // de día
        }
        int n = Math.max(0, Math.min(config.upgradeMax, efficiency));
        double moon = Math.sin(Math.PI * (t - 12_000) / 12_000.0);
        moon = Math.min(1, moon + (1 - moon) * 0.1 * n);
        double weather = thundering ? 0.15 : raining ? 0.3 : 1.0;
        weather = Math.min(1, weather + (1 - weather) * 0.2 * n);
        return Math.round(config.lunarRate * moon * moonPhaseFactor(moonPhase) * weather);
    }

    /** Lo que da la fase de la luna al panel lunar: llena 100 %, gibosa 75 %, cuarto 50 %, creciente o menguante 25 %, nueva 10 %. */
    public static double moonPhaseFactor(int moonPhase) {
        return MOON[Math.floorMod(moonPhase, MOON.length)];
    }

    /**
     * Aerogenerador: más cuanto más alto y despejado esté (aire alrededor), y más con lluvia o tormenta.
     *
     * @param openness parte de aire alrededor del rotor, de 0 a 1
     */
    public long wind(int y, double openness, boolean raining, boolean thundering) {
        return wind(y, openness, raining, thundering, 0);
    }

    /** Aerogenerador con módulos de eficiencia (llega a su máximo más abajo: 25 bloques menos por módulo). */
    public long wind(int y, double openness, boolean raining, boolean thundering, int efficiency) {
        double height = windHeight(y, efficiency);
        double open = Math.max(0, Math.min(1, openness));
        double weather = thundering ? 1.8 : raining ? 1.3 : 1.0;
        return Math.round(config.windRate * height * open * weather);
    }

    /** Bloques de altura por cada ×1 de viento: 60 sin módulos, 10 menos por módulo de eficiencia (20 como poco). */
    private int windSpan(int efficiency) {
        int n = Math.max(0, Math.min(config.upgradeMax, efficiency));
        return Math.max(20, 60 - 10 * n);
    }

    /** Lo que multiplica la altura al viento: de ×0,25 (abajo) a ×2,5 (en {@link #windTopY} o más arriba). */
    public double windHeight(int y, int efficiency) {
        return Math.max(WIND_MIN_HEIGHT, Math.min(WIND_MAX_HEIGHT, (y - 50) / (double) windSpan(efficiency)));
    }

    /** Altura desde la que el aerogenerador ya capta el máximo de viento (Y 200 sin módulos; 25 menos por módulo de eficiencia). */
    public int windTopY(int efficiency) {
        return (int) Math.ceil(50 + WIND_MAX_HEIGHT * windSpan(efficiency));
    }

    /** Altura por debajo de la cual el aerogenerador ya solo capta el mínimo (Y 65 sin módulos). */
    public int windBottomY(int efficiency) {
        return (int) Math.floor(50 + WIND_MIN_HEIGHT * windSpan(efficiency));
    }

    /** Resonador de sculk: energía por una vibración de esa frecuencia (1 a 15, como en el sensor de sculk). */
    public long vibration(int frequency) {
        return config.vibrationPerFrequency * Math.max(1, Math.min(15, frequency));
    }

    /** Tope de lo que captan las vibraciones en un segundo (para que una granja de pistones no rompa el equilibrio). */
    public long vibrationCap() {
        return vibrationCap(0);
    }

    /** Tope por segundo con módulos de eficiencia: +50 % cada uno. */
    public long vibrationCap(int efficiency) {
        int n = Math.max(0, Math.min(config.upgradeMax, efficiency));
        return Math.round(config.vibrationMaxPerSecond * (1 + 0.5 * n));
    }

    /** Bloques a la redonda del resonador de sculk: 8, y 2 más por módulo de alcance (16 como mucho). */
    public int vibrationRadius(int range) {
        int n = Math.max(0, Math.min(config.upgradeMax, range));
        return Math.min(VIBRATION_MAX_RADIUS, VIBRATION_RADIUS + 2 * n);
    }

    /** Generador de rancho (CobbleCari): por cada Pokémon en los ranchos de alrededor; los de tipo eléctrico, el triple. */
    public long ranch(int pokemon, int electric) {
        return ranch(pokemon, electric, 0);
    }

    /** Generador de rancho con módulos de eficiencia: cada uno deja contar 4 Pokémon más. */
    public long ranch(int pokemon, int electric, int efficiency) {
        int counted = Math.max(0, Math.min(ranchMaxPokemon(efficiency), pokemon));
        int sparks = Math.max(0, Math.min(counted, electric));
        return config.ranchPerPokemon * (counted - sparks) + config.ranchPerPokemon * 3 * sparks;
    }

    /** Molino de la aldea (Caricraft & Compañía): por cada molinero trabajando, hasta 4; con buen ánimo, algo más. */
    /** Pokémon que cuentan como mucho para un generador de rancho con esos módulos de eficiencia. */
    public int ranchMaxPokemon(int efficiency) {
        int n = Math.max(0, Math.min(config.upgradeMax, efficiency));
        return config.ranchMaxPokemon + 4 * n;
    }

    /** Bloques a la redonda en los que el generador de rancho busca ranchos: 2 más por módulo de alcance (16 como mucho). */
    public int ranchRadius(int range) {
        int n = Math.max(0, Math.min(config.upgradeMax, range));
        return Math.min(Math.max(RANCH_MAX_RADIUS, config.ranchRadius), config.ranchRadius + 2 * n);
    }

    public long mill(int workers, double averageMood) {
        return mill(workers, averageMood, 0);
    }

    /** Molino con módulos de eficiencia: +15 % cada uno. */
    public long mill(int workers, double averageMood, int efficiency) {
        int n = Math.max(0, Math.min(4, workers));
        int e = Math.max(0, Math.min(config.upgradeMax, efficiency));
        double mood = 1 + Math.max(-10, Math.min(10, averageMood)) * 0.025; // ±25 %
        return Math.round(config.millPerWorker * n * mood * (1 + 0.15 * e));
    }

    // ------------------------------------------------------------------ generadores pesados (Caritech 6)

    /**
     * Generador termoeléctrico: genera con la diferencia de calor entre lo que tiene alrededor. Cuenta los puntos de calor y
     * de frío de los 26 bloques que lo rodean ({@link HeatSource}) y rinde según el que menos tenga: con los dos al objetivo
     * ({@code thermoTarget}, 12; dos menos por módulo de eficiencia) da el máximo.
     */
    public long thermo(int heat, int cold, int efficiency) {
        int balanced = Math.max(0, Math.min(heat, cold));
        int target = thermoTarget(efficiency);
        return Math.round(config.thermoRate * Math.min(1.0, balanced / (double) target));
    }

    /** Puntos de calor y de frío que necesita el termoeléctrico para el máximo con esos módulos de eficiencia. */
    public int thermoTarget(int efficiency) {
        int n = Math.max(0, Math.min(config.upgradeMax, efficiency));
        return Math.max(THERMO_MIN_TARGET, config.thermoTarget - 2 * n);
    }

    /** Turbina hidráulica: {@code hydroPerBlock} por cada bloque de cascada seguido encima, hasta {@link #hydroMaxBlocks}. */
    public long hydro(int fallingBlocks, int efficiency) {
        int counted = Math.max(0, Math.min(hydroMaxBlocks(efficiency), fallingBlocks));
        return config.hydroPerBlock * counted;
    }

    /** Bloques de cascada que cuentan para la turbina: 32, y 4 más por módulo de eficiencia. */
    public int hydroMaxBlocks(int efficiency) {
        int n = Math.max(0, Math.min(config.upgradeMax, efficiency));
        return config.hydroMaxBlocks + 4 * n;
    }

    /**
     * Dinamo Voltio (CobbleCari): los Pokémon de tipo eléctrico de los ranchos de alrededor generan según su nivel
     * ({@code dynamoPerLevel} por nivel: 2.000 E/t uno de nivel 100). Cuentan los de más nivel, hasta
     * {@link #dynamoMaxPokemon}. Con tormenta, ×1,5.
     */
    public long dynamo(int[] electricLevels, boolean thundering, int efficiency) {
        if (electricLevels == null || electricLevels.length == 0) {
            return 0;
        }
        int[] levels = electricLevels.clone();
        Arrays.sort(levels);
        int max = dynamoMaxPokemon(efficiency);
        long total = 0;
        for (int i = levels.length - 1, counted = 0; i >= 0 && counted < max; i--, counted++) {
            total += config.dynamoPerLevel * Math.max(0, Math.min(100, levels[i]));
        }
        return Math.round(total * (thundering ? DYNAMO_STORM : 1.0));
    }

    /** Pokémon eléctricos que cuentan como mucho para la Dinamo Voltio: 4, y uno más por módulo de eficiencia. */
    public int dynamoMaxPokemon(int efficiency) {
        int n = Math.max(0, Math.min(config.upgradeMax, efficiency));
        return config.dynamoMaxPokemon + n;
    }

    /** Caldera de vapor: E que saca de un combustible de {@code burnTicks} (más con eficiencia). */
    public long boilerEnergyPerFuel(int burnTicks, int efficiency) {
        return Math.round(config.boilerPerBurnTick * Math.max(0, burnTicks) / efficiencyCost(efficiency));
    }

    /** Núcleo estelar: ticks de trabajo que da una estrella del Nether (más con eficiencia). */
    public long starCoreTicksPerStar(int efficiency) {
        return Math.round(config.starCoreTicksPerStar / efficiencyCost(efficiency));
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
