package com.chicoestudioso.caricraft.core.camp;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.Clock;
import com.chicoestudioso.caricraft.core.economy.EconomyService;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.core.shop.AppCatalog;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * GPS de biomas de CariCamp: cada jugador elige un bioma de su dimensión y la brújula de la app (y la suya, si quiere)
 * apunta al más cercano. Java puro: el servidor busca el bioma fuera del hilo principal y aquí solo se aplican las reglas
 * (una búsqueda a la vez por jugador, espera entre búsquedas y cobro solo si lo encuentra).
 *
 * <p>Los destinos viven en memoria: se olvidan al reiniciar el servidor.</p>
 */
public final class BiomeGps {
    /** Bioma encontrado: dónde está y desde dónde se buscó. */
    public record Target(String biome, String dimension, int x, int y, int z) {
    }

    private final CaricraftConfig config;
    private final EconomyService economy;
    private final Clock clock;
    private final Map<UUID, Target> targets = new HashMap<>();
    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private final Set<UUID> searching = new HashSet<>();

    public BiomeGps(CaricraftConfig config, EconomyService economy, Clock clock) {
        this.config = config;
        this.economy = economy;
        this.clock = clock;
    }

    public boolean enabled() {
        return config.camp.biomeGps;
    }

    public long cost() {
        return config.camp.biomeGpsCost;
    }

    public int radius() {
        return config.camp.biomeGpsRadius;
    }

    /**
     * Empieza una búsqueda: comprueba que se puede y la deja en marcha (con su espera). El cobro llega al terminar.
     *
     * @param hasApp    el grupo tiene CariCamp
     * @param available biomas que pueden salir en la dimensión del jugador
     */
    public synchronized ActionResult begin(Party party, UUID player, String biome, Collection<String> available, boolean hasApp) {
        if (!enabled()) {
            return ActionResult.fail("gps_disabled");
        }
        if (!hasApp) {
            return ActionResult.fail("app_locked", AppCatalog.CARICAMP);
        }
        if (biome == null || !available.contains(biome)) {
            return ActionResult.fail("gps_unknown_biome");
        }
        if (searching.contains(player)) {
            return ActionResult.fail("gps_busy");
        }
        long now = clock.now();
        long until = cooldownEndsAt(player);
        if (until > now) {
            return ActionResult.fail("gps_cooldown", Math.max(1, (until - now + 999) / 1000));
        }
        long cost = cost();
        if (cost > 0 && party.wallet().balance() < cost) {
            return ActionResult.fail("insufficient_funds", cost - party.wallet().balance());
        }
        searching.add(player);
        cooldowns.put(player, now + config.camp.biomeGpsCooldownSeconds * 1000L);
        return ActionResult.ok("gps_searching", nameKey(biome), radius());
    }

    /**
     * Termina la búsqueda. Si lo ha encontrado, cobra y lo pone de destino; si no, no cobra y el destino de antes se queda.
     *
     * @param found {@code null} si no hay ninguno en el radio; si no, x, y, z
     * @param fromX dónde estaba el jugador al buscar (para la distancia del aviso)
     */
    public synchronized ActionResult finish(Party party, UUID player, String biome, String dimension, int[] found, int fromX, int fromZ) {
        searching.remove(player);
        if (found == null || found.length < 3) {
            return ActionResult.fail("gps_not_found", nameKey(biome), radius());
        }
        long cost = cost();
        if (cost > 0) {
            EconomyService.Result paid = party == null ? EconomyService.Result.INSUFFICIENT_FUNDS
                    : economy.debit(party.wallet(), cost, "biome_gps", biome);
            if (paid == EconomyService.Result.INSUFFICIENT_FUNDS) {
                return ActionResult.fail("insufficient_funds", party == null ? cost : cost - party.wallet().balance());
            }
            if (paid != EconomyService.Result.OK) {
                return ActionResult.fail("invalid_amount");
            }
        }
        targets.put(player, new Target(biome, dimension, found[0], found[1], found[2]));
        return ActionResult.ok("gps_found", nameKey(biome), distance(fromX, fromZ, found[0], found[2]), cost);
    }

    /** Quita el destino. */
    public synchronized ActionResult clear(UUID player) {
        return targets.remove(player) == null ? ActionResult.fail("gps_no_target") : ActionResult.ok("gps_cleared");
    }

    public synchronized Target target(UUID player) {
        return targets.get(player);
    }

    public synchronized boolean searching(UUID player) {
        return searching.contains(player);
    }

    public synchronized long cooldownEndsAt(UUID player) {
        return cooldowns.getOrDefault(player, 0L);
    }

    /** Al apagar el servidor, nada en marcha. */
    public synchronized void reset() {
        targets.clear();
        cooldowns.clear();
        searching.clear();
    }

    /** Distancia en horizontal, en bloques. */
    public static int distance(int fromX, int fromZ, int x, int z) {
        return (int) Math.round(Math.hypot((double) x - fromX, (double) z - fromZ));
    }

    /** Clave de traducción del nombre del bioma («biome.minecraft.cherry_grove»). */
    public static String nameKey(String biome) {
        return "biome." + (biome == null ? "" : biome.replace(':', '.'));
    }
}
