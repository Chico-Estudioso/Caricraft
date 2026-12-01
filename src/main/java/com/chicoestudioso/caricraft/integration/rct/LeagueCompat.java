package com.chicoestudioso.caricraft.integration.rct;

import com.chicoestudioso.caricraft.CaricraftMod;
import com.chicoestudioso.caricraft.server.cobbleverse.LeagueBackend;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Punto de entrada de la Mini Liga. No referencia clases de rctapi: solo carga {@link LeagueBattles} si rctapi y Cobblemon
 * están instalados.
 */
public final class LeagueCompat {
    private static LeagueBackend backend;
    private static boolean tried;

    private LeagueCompat() {
    }

    /** El motor de combates de la liga, o {@code null} sin rctapi o Cobblemon. */
    public static synchronized LeagueBackend backend() {
        if (!tried) {
            tried = true;
            FabricLoader loader = FabricLoader.getInstance();
            if (loader.isModLoaded("rctapi") && loader.isModLoaded("cobblemon")) {
                try {
                    backend = new LeagueBattles();
                } catch (Throwable t) {
                    CaricraftMod.LOGGER.error("No se pudo activar la Mini Liga con rctapi; queda desactivada.", t);
                }
            } else {
                CaricraftMod.LOGGER.info("Sin rctapi o Cobblemon: la Mini Liga de CobbleCari queda desactivada.");
            }
        }
        return backend;
    }
}
