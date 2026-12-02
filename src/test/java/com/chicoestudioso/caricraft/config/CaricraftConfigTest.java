package com.chicoestudioso.caricraft.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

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
}
