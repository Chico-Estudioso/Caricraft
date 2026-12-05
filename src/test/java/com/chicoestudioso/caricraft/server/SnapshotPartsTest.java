package com.chicoestudioso.caricraft.server;

import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SnapshotPartsTest {
    @Test
    void partsAreSnapshotComponents() {
        // El cliente rellena las partes que faltan por el nombre del componente: tienen que coincidir.
        Set<String> components = Arrays.stream(PhoneSnapshot.class.getRecordComponents())
                .map(java.lang.reflect.RecordComponent::getName).collect(Collectors.toSet());
        for (String part : SnapshotBuilder.PARTS.keySet()) {
            assertTrue(components.contains(part), part);
        }
    }

    @Test
    void focusSelectsParts() {
        assertTrue(SnapshotBuilder.wants("all", "club"));
        assertTrue(SnapshotBuilder.wants(null, "club"));
        assertTrue(SnapshotBuilder.wants("club", "club"));
        assertFalse(SnapshotBuilder.wants("closed", "club"));
        assertFalse(SnapshotBuilder.wants("home", "company"));
        assertTrue(SnapshotBuilder.wants("carichat", "company"));
        assertTrue(SnapshotBuilder.wants("settings", "cobbleverse"));
        assertTrue(SnapshotBuilder.wants("market", "cobbleverse"));
        // Lo que no es pesado va siempre.
        assertTrue(SnapshotBuilder.wants("closed", "challenge"));
        // La lista de biomas del GPS, solo con CariCamp abierta.
        assertTrue(SnapshotBuilder.wantsBiomeList("caricamp"));
        assertTrue(SnapshotBuilder.wantsBiomeList("all"));
        assertFalse(SnapshotBuilder.wantsBiomeList("home"));
        assertFalse(SnapshotBuilder.wantsBiomeList("closed"));
    }
}
