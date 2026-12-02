package com.chicoestudioso.caricraft.core.backup;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BackupRotationTest {
    @Test
    void namesAreSortableAndUnique() {
        LocalDateTime when = LocalDateTime.of(2026, 12, 2, 15, 30, 5);
        assertEquals("20261202-153005", BackupRotation.name(when, List.of()));
        assertEquals("20261202-153005_1", BackupRotation.name(when, List.of("20261202-153005")));
        assertEquals("20261202-153005_2", BackupRotation.name(when, List.of("20261202-153005", "20261202-153005_1")));
        assertTrue(BackupRotation.isBackup("20261202-153005_2"));
        assertFalse(BackupRotation.isBackup("notas.txt"));
    }

    @Test
    void keepsTheNewest() {
        List<String> names = List.of("20261202-120000", "20261201-090000", "leeme.txt", "20261202-120000_1", "20261130-235959");
        assertEquals(List.of("20261130-235959", "20261201-090000"), BackupRotation.toDelete(names, 2));
        assertEquals(List.of(), BackupRotation.toDelete(names, 4));
        // Nunca se borran todas.
        assertEquals(3, BackupRotation.toDelete(names, 0).size());
        assertEquals(List.of("20261202-120000_1", "20261202-120000", "20261201-090000", "20261130-235959"),
                BackupRotation.newestFirst(names));
    }

    @Test
    void sameSecondSortsBySuffixNumber() {
        List<String> names = List.of("20261202-120000_10", "20261202-120000_2", "20261202-120000");
        assertEquals(List.of("20261202-120000", "20261202-120000_2"), BackupRotation.toDelete(names, 1));
    }
}
