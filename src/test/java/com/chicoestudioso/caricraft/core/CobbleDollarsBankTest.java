package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.cobbleverse.CobbleDollarsBank;
import com.chicoestudioso.caricraft.core.cobbleverse.CobbleDollarsBank.Status;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Aviso del banco de CobbleDollars: distinguir el de serie (solo esmeraldas) del del COBBLEVERSE. */
class CobbleDollarsBankTest {
    @Test
    void theStockBankOnlyBuysEmeralds() {
        CobbleDollarsBank.Report report = CobbleDollarsBank.inspect("{\"bank\":[{\"item\":\"minecraft:emerald\",\"price\":750}]}");
        assertEquals(Status.DEFAULT_ONLY, report.status());
        assertEquals(1, report.entries());
        assertTrue(report.warn());
        // Sin espacio de nombres también es la esmeralda.
        assertEquals(Status.DEFAULT_ONLY, CobbleDollarsBank.inspect("{\"bank\":[{\"item\":\"emerald\",\"price\":10}]}").status());
    }

    @Test
    void theModpackBankIsFine() {
        String json = """
                {"bank":[
                  {"item":"minecraft:emerald","price":400},
                  {"item":"minecraft:emerald_block","price":3750},
                  {"item":"cobblemon:relic_coin","price":50}
                ]}""";
        CobbleDollarsBank.Report report = CobbleDollarsBank.inspect(json);
        assertEquals(Status.OK, report.status());
        assertEquals(3, report.entries());
        assertFalse(report.warn());
        // Un banco propio sin esmeraldas tampoco es el de serie.
        assertEquals(Status.OK, CobbleDollarsBank.inspect("{\"bank\":[{\"item\":\"cobblemon:relic_coin\",\"price\":50}]}").status());
    }

    @Test
    void missingEmptyOrBrokenFilesAlsoWarn() {
        assertEquals(Status.MISSING, CobbleDollarsBank.inspect(null).status());
        assertEquals(Status.EMPTY, CobbleDollarsBank.inspect("{\"bank\":[]}").status());
        assertEquals(Status.EMPTY, CobbleDollarsBank.inspect("{\"bank\":[{\"price\":3}, 7]}").status());
        assertEquals(Status.UNREADABLE, CobbleDollarsBank.inspect("{\"bank\": ").status());
        assertEquals(Status.UNREADABLE, CobbleDollarsBank.inspect("[1,2]").status());
        assertEquals(Status.UNREADABLE, CobbleDollarsBank.inspect("{\"shop\":[]}").status());
        assertTrue(CobbleDollarsBank.inspect("").warn());
    }
}
