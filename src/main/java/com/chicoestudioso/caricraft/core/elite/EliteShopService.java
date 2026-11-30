package com.chicoestudioso.caricraft.core.elite;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.CaricraftState;
import com.chicoestudioso.caricraft.core.Clock;
import com.chicoestudioso.caricraft.core.GameCalendar;
import com.chicoestudioso.caricraft.core.economy.EconomyService;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.core.shop.AppCatalog;
import com.chicoestudioso.caricraft.core.shop.ShopService;

import java.util.UUID;

/**
 * Tienda Élite: una app (2.000 Carins por defecto) con un catálogo fijo para gastar los Carins que sobran.
 * Los artículos van por niveles que siguen la categoría del Desafío Dúo: lo de la superficie (hierro, diamante
 * modesto, lo básico) desde el principio; lo del Infierno al entrar en el Nether; lo más potente (netherita,
 * Reparación, tótems…) solo en el Fin. Algunos tienen un límite de compras por semana y por grupo, que vuelve
 * el lunes a las 00:00 de la zona horaria del servidor. El servidor entrega el objeto.
 */
public final class EliteShopService {
    public static final String STAT_PURCHASES = "elite_purchases";
    public static final String STAT_SPENT = "elite_spent";

    /** Entrega el artículo al jugador. Lo implementa el servidor. */
    @FunctionalInterface
    public interface ItemGiver {
        void give(EliteOffer offer);
    }

    private final CaricraftConfig config;
    private final EconomyService economy;
    private final ShopService shop;
    private final Clock clock;
    private EliteCatalog catalog = EliteCatalog.empty();

    public EliteShopService(CaricraftConfig config, EconomyService economy, ShopService shop, Clock clock) {
        this.config = config;
        this.economy = economy;
        this.shop = shop;
        this.clock = clock;
    }

    public void setCatalog(EliteCatalog catalog) {
        this.catalog = catalog == null ? EliteCatalog.empty() : catalog;
    }

    public EliteCatalog catalog() {
        return catalog;
    }

    public boolean enabled() {
        return config.elite.enabled && !catalog.offers().isEmpty();
    }

    public boolean hasApp(Party party) {
        return shop.hasApp(party, AppCatalog.ELITE);
    }

    public long week() {
        return GameCalendar.of(config.timeZone).week(clock.now());
    }

    /** Momento en que se renuevan los límites semanales. */
    public long nextReset() {
        return GameCalendar.of(config.timeZone).nextWeekAt(clock.now());
    }

    /**
     * Nivel más alto desbloqueado por el grupo (0 superficie, 1 infierno, 2 fin). Si las categorías del desafío o el
     * bloqueo por niveles están desactivados, todo está abierto.
     */
    public int unlockedTier(Party party) {
        if (!config.elite.tierGating || !config.challenge.tiers) {
            return EliteOffer.TIERS.size() - 1;
        }
        return party.challenge().tier().ordinal();
    }

    public boolean unlocked(Party party, EliteOffer offer) {
        return offer.tierIndex() <= unlockedTier(party);
    }

    public long price(EliteOffer offer) {
        return Math.max(1, Math.round(offer.price() * config.elite.priceMultiplier));
    }

    public int bought(Party party, long week, String offerId) {
        return party.elitePurchases().getOrDefault(week + ":" + offerId, 0);
    }

    /** Compras que quedan esta semana, o -1 si el artículo no tiene límite. */
    public int stockLeft(Party party, long week, EliteOffer offer) {
        return offer.limited() ? Math.max(0, offer.weeklyStock() - bought(party, week, offer.id())) : -1;
    }

    public ActionResult buy(CaricraftState state, UUID player, String offerId, ItemGiver giver) {
        Party party = state.partyOf(player);
        if (party == null) {
            return ActionResult.fail("no_profile");
        }
        if (!enabled()) {
            return ActionResult.fail("elite_closed");
        }
        if (!hasApp(party)) {
            return ActionResult.fail("app_locked", AppCatalog.ELITE);
        }
        EliteOffer offer = catalog.get(offerId);
        if (offer == null) {
            return ActionResult.fail("offer_expired");
        }
        if (!unlocked(party, offer)) {
            return ActionResult.fail("elite_tier_locked", "caricraft.challenge.tier." + offer.tier());
        }
        long week = week();
        party.elitePurchases().keySet().removeIf(key -> !key.startsWith(week + ":"));
        if (stockLeft(party, week, offer) == 0) {
            return ActionResult.fail("elite_sold_out");
        }
        long price = price(offer);
        EconomyService.Result result = economy.debit(party.wallet(), price, "elite", offer.id());
        if (result == EconomyService.Result.INSUFFICIENT_FUNDS) {
            return ActionResult.fail("insufficient_funds", price - party.wallet().balance());
        }
        if (result != EconomyService.Result.OK) {
            return ActionResult.fail("invalid_amount");
        }
        try {
            giver.give(offer);
        } catch (RuntimeException e) {
            economy.credit(party.wallet(), price, "elite_refund", offer.id(), null);
            return ActionResult.fail("internal_error");
        }
        if (offer.limited()) {
            party.elitePurchases().merge(week + ":" + offer.id(), 1, Integer::sum);
        }
        party.incrementStat(STAT_PURCHASES, 1);
        party.incrementStat(STAT_SPENT, price);
        return ActionResult.ok("elite_bought", offer.count(), offer.item());
    }
}
