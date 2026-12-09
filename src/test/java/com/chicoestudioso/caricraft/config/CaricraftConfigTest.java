package com.chicoestudioso.caricraft.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CaricraftConfigTest {
    @Test
    void oldFilesMigrateOnlyUntouchedDefaults(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve(CaricraftConfig.FILE_NAME),
                "{\"challenge\": {\"maxLevel\": 5, \"nightsPerLevel\": 2, \"killReward\": 7}}");
        CaricraftConfig config = CaricraftConfig.loadOrCreate(dir);
        assertEquals(30, config.challenge.maxLevel);
        assertEquals(1, config.challenge.nightsPerLevel);
        assertEquals(7, config.challenge.killReward, "lo ajustado a mano se respeta");
        assertTrue(Files.readString(dir.resolve(CaricraftConfig.FILE_NAME))
                .contains("\"configVersion\": " + CaricraftConfig.CURRENT_VERSION));
    }

    @Test
    void version5MakesGeneratorsStrongerKeepingWhatTheAdminChanged(@TempDir Path dir) throws IOException {
        // Un servidor con la v4: los generadores de antes, con el aerogenerador y la acuñadora tocados a mano.
        Files.writeString(dir.resolve(CaricraftConfig.FILE_NAME), "{\"configVersion\": 4, \"caritech\": {\"solarRate\": 16, "
                + "\"windRate\": 35, \"vibrationPerFrequency\": 30, \"vibrationMaxPerSecond\": 600, \"ranchPerPokemon\": 2, "
                + "\"millPerWorker\": 16, \"furnaceGeneratorPerBurnTick\": 4, \"minterRate\": 700}}");
        CaricraftConfig config = CaricraftConfig.loadOrCreate(dir);
        assertEquals(128, config.caritech.solarRate);
        assertEquals(35, config.caritech.windRate, "lo ajustado a mano se respeta");
        assertEquals(240, config.caritech.vibrationPerFrequency);
        assertEquals(4800, config.caritech.vibrationMaxPerSecond);
        assertEquals(16, config.caritech.ranchPerPokemon);
        assertEquals(128, config.caritech.millPerWorker);
        assertEquals(16, config.caritech.furnaceGeneratorPerBurnTick);
        assertEquals(700, config.caritech.minterRate);
        // Lo nuevo llega con su valor por defecto.
        assertEquals(1024, config.caritech.lunarRate);
        assertEquals(131_072, config.caritech.starCoreRate);
        assertEquals(60, config.caritech.minterDailyCap);
        // Ya migrado: no se vuelve a tocar aunque alguien ponga los valores antiguos a mano.
        Files.writeString(dir.resolve(CaricraftConfig.FILE_NAME), "{\"configVersion\": 5, \"caritech\": {\"solarRate\": 16}}");
        assertEquals(16, CaricraftConfig.loadOrCreate(dir).caritech.solarRate);
    }

    @Test
    void version6SoftensTheNightsKeepingWhatTheAdminChanged(@TempDir Path dir) throws IOException {
        // Un servidor con la v5: el Infierno con los valores de antes, el Fin tocado a mano y los Pokémon con su daño de antes
        // salvo el tope de armadura, que el administrador cambió.
        Files.writeString(dir.resolve(CaricraftConfig.FILE_NAME), "{\"configVersion\": 5, \"challenge\": {"
                + "\"nether\": {\"healthBase\": 1.6, \"healthGrowth\": 1.07, \"damage\": 1.15, \"gearBonus\": 3, \"effectBonus\": 4, "
                + "\"absorptionEvery\": 10, \"eliteBonus\": 0.05, \"hordeBonus\": 0.10, \"rewardMultiplier\": 1.5, \"bossHealth\": 1.6, "
                + "\"maxHealthFactor\": 20},"
                + "\"end\": {\"healthBase\": 3.0, \"healthGrowth\": 1.09, \"damage\": 1.3, \"gearBonus\": 6, \"effectBonus\": 8, "
                + "\"absorptionEvery\": 6, \"eliteBonus\": 0.10, \"hordeBonus\": 0.20, \"rewardMultiplier\": 2.0, \"bossHealth\": 2.5, "
                + "\"maxHealthFactor\": 20},"
                + "\"pokemon\": {\"damageMultiplier\": 1.0, \"scaleShare\": 0.7, \"armorPierce\": 0.6}}}");
        CaricraftConfig config = CaricraftConfig.loadOrCreate(dir);
        // Pasa por la v6 y la v7: acaba con los valores de ahora.
        assertEquals(1.2, config.challenge.nether.healthBase);
        assertEquals(1.03, config.challenge.nether.healthGrowth);
        assertEquals(4, config.challenge.nether.maxHealthFactor);
        assertEquals(0.4, config.challenge.nether.maxReduction);
        assertEquals(3.0, config.challenge.end.healthBase, "lo ajustado a mano se respeta");
        assertEquals(0.5, config.challenge.end.maxReduction, "el tope nuevo llega aunque el bloque esté tocado");
        assertEquals(20, config.challenge.end.maxHealthFactor, "el bloque tocado se deja entero");
        assertEquals(0.4, config.challenge.pokemon.damageMultiplier);
        assertEquals(0.5, config.challenge.pokemon.scaleShare);
        assertEquals(0.6, config.challenge.pokemon.armorPierce, "lo ajustado a mano se respeta");
        // Lo nuevo llega con su valor por defecto.
        assertEquals(0.2, config.challenge.pokemon.maxHitShare);
        assertEquals(0.04, config.challenge.overworldHealthPerLevel);
    }

    @Test
    void version7MakesNetherAndEndMobsKillableKeepingWhatTheAdminChanged(@TempDir Path dir) throws IOException {
        // Un servidor con la v6: el Infierno con sus valores por defecto y el Fin tocado a mano.
        Files.writeString(dir.resolve(CaricraftConfig.FILE_NAME), "{\"configVersion\": 6, \"challenge\": {"
                + "\"nether\": {\"healthBase\": 1.3, \"healthGrowth\": 1.045, \"damage\": 1.1, \"gearBonus\": 2, \"effectBonus\": 2, "
                + "\"absorptionEvery\": 12, \"eliteBonus\": 0.05, \"hordeBonus\": 0.10, \"rewardMultiplier\": 1.5, \"bossHealth\": 1.6, "
                + "\"maxHealthFactor\": 6},"
                + "\"end\": {\"healthBase\": 1.6, \"healthGrowth\": 1.05, \"damage\": 1.2, \"gearBonus\": 4, \"effectBonus\": 4, "
                + "\"absorptionEvery\": 8, \"eliteBonus\": 0.08, \"hordeBonus\": 0.15, \"rewardMultiplier\": 2.0, \"bossHealth\": 2.0, "
                + "\"maxHealthFactor\": 10}}}");
        CaricraftConfig config = CaricraftConfig.loadOrCreate(dir);
        assertEquals(CaricraftConfig.CURRENT_VERSION, config.configVersion);
        assertEquals(1.2, config.challenge.nether.healthBase);
        assertEquals(1.03, config.challenge.nether.healthGrowth);
        assertEquals(4, config.challenge.nether.maxHealthFactor);
        assertEquals(0.4, config.challenge.nether.maxReduction);
        assertEquals(1.6, config.challenge.end.healthBase, "lo ajustado a mano se respeta");
        assertEquals(10, config.challenge.end.maxHealthFactor, "lo ajustado a mano se respeta");
        assertEquals(0.5, config.challenge.end.maxReduction, "el tope es nuevo: llega con el del Fin");
        assertEquals(0.4, config.challenge.overworldMaxReduction);
        // Una vez en la v7, el tope que ponga el administrador se respeta (1 = sin tope).
        config.challenge.end.maxReduction = 1;
        config.save(dir);
        assertEquals(1, CaricraftConfig.loadOrCreate(dir).challenge.end.maxReduction);
    }

    @Test
    void version4OpensTheEliteShopAndTheInfuserKeepingWhatTheAdminChanged(@TempDir Path dir) throws IOException {
        // Un servidor con la v3: Élite con bloqueos, Infusor en el Infierno nivel 10, y un precio y una recompensa cambiados.
        Files.writeString(dir.resolve(CaricraftConfig.FILE_NAME), "{\"configVersion\": 3, \"elite\": {\"tierGating\": true, "
                + "\"priceMultiplier\": 0.8}, \"workshop\": {\"infuserTier\": \"nether\", \"infuserLevel\": 10}, "
                + "\"challenge\": {\"killReward\": 9}}");
        CaricraftConfig config = CaricraftConfig.loadOrCreate(dir);
        assertFalse(config.elite.tierGating);
        assertTrue(config.elite.unlockedFromStart);
        assertEquals(0.8, config.elite.priceMultiplier, 1e-9, "lo ajustado a mano se respeta");
        assertEquals("overworld", config.workshop.infuserTier);
        assertEquals(1, config.workshop.infuserLevel);
        assertEquals(9, config.challenge.killReward);
        assertTrue(config.challenge.nightRatings, "lo nuevo llega con su valor por defecto");
        // Si el administrador había puesto otro requisito al Infusor, se queda.
        Files.writeString(dir.resolve(CaricraftConfig.FILE_NAME), "{\"configVersion\": 3, \"workshop\": {\"infuserTier\": \"end\", \"infuserLevel\": 5}}");
        CaricraftConfig custom = CaricraftConfig.loadOrCreate(dir);
        assertEquals("end", custom.workshop.infuserTier);
        assertEquals(5, custom.workshop.infuserLevel);
    }

    @Test
    void cobblemonItemsOptionTurnsOnCobbleverseWhenMigrating(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve(CaricraftConfig.FILE_NAME),
                "{\"configVersion\": 2, \"market\": {\"includeCobblemonItems\": true}}");
        assertTrue(CaricraftConfig.loadOrCreate(dir).cobbleverse.enabled, "quien ya lo había activado sigue con Cobbleverse");

        Files.writeString(dir.resolve(CaricraftConfig.FILE_NAME),
                "{\"configVersion\": 3, \"market\": {\"includeCobblemonItems\": true}, \"cobbleverse\": {\"enabled\": false}}");
        CaricraftConfig current = CaricraftConfig.loadOrCreate(dir);
        assertFalse(current.cobbleverse.enabled, "con la versión actual se respeta lo que diga el bloque");
        assertTrue(current.cobbleverse.mysteryGift);
        assertEquals(10, current.cobbleverse.maxSalesPerDay);
    }

    @Test
    void customValuesInOldFilesAreKept(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve(CaricraftConfig.FILE_NAME), "{\"challenge\": {\"maxLevel\": 8, \"nightsPerLevel\": 3}}");
        CaricraftConfig config = CaricraftConfig.loadOrCreate(dir);
        assertEquals(8, config.challenge.maxLevel);
        assertEquals(3, config.challenge.nightsPerLevel);
    }

    @Test
    void currentFilesAreNotTouched(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve(CaricraftConfig.FILE_NAME),
                "{\"configVersion\": 2, \"challenge\": {\"maxLevel\": 5, \"nightsPerLevel\": 2}}");
        CaricraftConfig config = CaricraftConfig.loadOrCreate(dir);
        assertEquals(5, config.challenge.maxLevel, "con la versión actual, 5 es una elección del admin");
    }

    @Test
    void outOfRangeValuesAreClamped(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve(CaricraftConfig.FILE_NAME),
                "{\"configVersion\": 2, \"maxPartySize\": 9, \"challenge\": {\"intervalNights\": 0, \"maxLevel\": 500}}");
        CaricraftConfig config = CaricraftConfig.loadOrCreate(dir);
        assertEquals(2, config.maxPartySize);
        assertEquals(1, config.challenge.intervalNights);
        assertEquals(100, config.challenge.maxLevel);
    }

    @Test
    void salesUpgradesNeverGoBelowTheBaseOrEachOther() {
        CaricraftConfig.CobbleverseConfig cv = new CaricraftConfig.CobbleverseConfig();
        cv.maxSalesPerDay = 12;
        cv.salesPerDayUpgrades = new int[]{5, 40, 30};
        cv.sellMaxPrice = -3;
        cv.sellEvMinTotal = 900;
        cv.validate();
        assertArrayEquals(new int[]{12, 40, 40}, cv.salesPerDayUpgrades);
        assertEquals(0, cv.sellMaxPrice);
        assertEquals(510, cv.sellEvMinTotal);
        cv.salesPerDayUpgrades = new int[]{20};
        cv.validate();
        assertArrayEquals(new int[]{15, 20, 30}, cv.salesPerDayUpgrades, "con otro número de niveles vuelve a lo de serie");
    }
}
