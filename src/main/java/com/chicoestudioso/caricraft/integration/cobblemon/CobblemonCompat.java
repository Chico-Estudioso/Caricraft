package com.chicoestudioso.caricraft.integration.cobblemon;

import com.chicoestudioso.caricraft.CaricraftMod;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Punto de entrada del adaptador opcional. No referencia clases de Cobblemon: solo carga
 * {@link CobblemonHooks} si el mod está presente.
 */
public final class CobblemonCompat {
    private static boolean active;
    private static com.chicoestudioso.caricraft.server.cobbleverse.PokemonBackend backend;

    private CobblemonCompat() {
    }

    public static void init() {
        if (!FabricLoader.getInstance().isModLoaded("cobblemon")) {
            CaricraftMod.LOGGER.info("Cobblemon no está instalado: misiones de Cobblemon desactivadas.");
            return;
        }
        try {
            CobblemonHooks.register();
            PokemonAssist.register();
            FeaturedAura.register();
            backend = new CobblemonBackend();
            // Caritech: el generador de rancho cuenta los Pokémon de los rediles.
            com.chicoestudioso.caricraft.server.caritech.RanchProbe.set(new CobblemonRanch());
            // Recolector del rancho: reconoce los ranchos y tira su botín de ausencia.
            com.chicoestudioso.caricraft.server.ranch.RanchPastures.set(new CobblemonPastures());
            // Recogebonguris: el evento de bonguri recogido de Cobblemon y su sonido.
            com.chicoestudioso.caricraft.server.apricorn.ApricornPicking.set(new CobblemonApricorns());
            // CobbleCentro: ranchos vinculados y sus huevos de Cobbreeding (si está).
            com.chicoestudioso.caricraft.server.ranch.RanchBreeding.set(new CobbreedingRanches());
            active = true;
            String version = FabricLoader.getInstance().getModContainer("cobblemon")
                    .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?");
            CaricraftMod.LOGGER.info("Integración con Cobblemon {} activa.", version);
        } catch (Throwable t) {
            // Una API incompatible no debe tumbar el servidor: el resto del mod sigue funcionando.
            CaricraftMod.LOGGER.error("No se pudo activar la integración con Cobblemon; se desactiva.", t);
        }
    }

    public static boolean active() {
        return active;
    }

    /** Equipo, PC y creación de Pokémon para la tienda Cobbleverse, o {@code null} sin Cobblemon. */
    public static com.chicoestudioso.caricraft.server.cobbleverse.PokemonBackend backend() {
        return backend;
    }

    /** Fin de una noche de desafío para un jugador: amistad para los Pokémon que lucharon si se superó. */
    public static void onChallengeNightEnd(net.minecraft.server.level.ServerPlayer player, boolean survived) {
        if (active) {
            PokemonAssist.onNightEnd(player, survived);
        }
    }

    /** Admin: saca al primer Pokémon sano del equipo. Devuelve su nombre, o "" si no hay ninguno (o falta Cobblemon). */
    public static String sendOutFirst(net.minecraft.server.level.ServerPlayer player) {
        return active ? PokemonAssist.sendOutFirst(player) : "";
    }
}
