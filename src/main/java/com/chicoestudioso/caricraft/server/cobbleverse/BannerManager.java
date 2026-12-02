package com.chicoestudioso.caricraft.server.cobbleverse;

import com.chicoestudioso.caricraft.CaricraftMod;
import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.cobbleverse.BannerService;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.core.party.PlayerProfile;
import com.chicoestudioso.caricraft.integration.cobblemon.CobblemonCompat;
import com.chicoestudioso.caricraft.integration.cobbledollars.CobbleDollarsBridge;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import com.chicoestudioso.caricraft.server.PhoneActionHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.Random;
import java.util.UUID;

/**
 * Servidor de los paneles destacados de CobbleCari: cobra en CobbleDollars, tira (1 o 10), entrega los premios y el
 * Pokémon destacado y guarda la cuenta del panel. Las reglas están en {@link BannerService}.
 */
public final class BannerManager {
    private static final Random RANDOM = new Random();
    /** Últimas tiradas de cada jugador (solo para la animación). */
    private static final Map<UUID, PhoneSnapshot.BannerPullsView> LAST = new HashMap<>();

    private BannerManager() {
    }

    public static void forget(UUID player) {
        LAST.remove(player);
    }

    static PhoneSnapshot.BannerView view(CaricraftServer mod, ServerPlayer player, PlayerProfile profile, long day) {
        BannerService banners = mod.core().banners();
        if (!banners.enabled()) {
            return null;
        }
        BannerService.Featured f = BannerService.current(day);
        int pity = BannerService.pity(profile, f.id());
        List<PhoneSnapshot.BannerPrizeView> prizes = BannerService.PRIZES.stream()
                .map(p -> new PhoneSnapshot.BannerPrizeView(p.id(), p.tier().name().toLowerCase(java.util.Locale.ROOT), p.item(), p.count(),
                        p.species(), p.level(), p.perfectIvs())).toList();
        return new PhoneSnapshot.BannerView(f.id(), f.species(), f.move(), f.nature(), f.evs(), BannerService.daysLeft(day), pity,
                BannerService.featuredChance(pity), BannerService.SOFT_PITY, BannerService.HARD_PITY,
                Math.max(0, banners.dailyPulls() - banners.pullsToday(profile, day)), banners.dailyPulls(), banners.price(1), banners.price(10),
                BannerService.FEATURED_SHINY, prizes, LAST.get(player.getUUID()));
    }

    private static int featuredLevel(ServerPlayer player) {
        int cap = com.chicoestudioso.caricraft.integration.rct.RctBridge.levelCap(player).orElse(0);
        return cap > 0 ? Math.min(50, cap) : 50;
    }

    /** Tira {@code pulls} veces (1 o 10) en el panel de hoy. */
    public static ActionResult pull(CaricraftServer mod, ServerPlayer player, String pullsArg) {
        BannerService banners = mod.core().banners();
        OptionalLong[] balance = new OptionalLong[1];
        ActionResult pre = LuckManager.precheck(mod, player, banners.enabled(), balance);
        if (pre != null) {
            return pre;
        }
        int pulls;
        try {
            pulls = Integer.parseInt(pullsArg);
        } catch (NumberFormatException e) {
            return ActionResult.fail("invalid_request");
        }
        PlayerProfile profile = mod.core().state().profiles().get(player.getUUID());
        long day = mod.core().cobbleverse().day();
        ActionResult check = banners.canPull(profile, pulls, day, balance[0].getAsLong());
        if (!check.success()) {
            return check;
        }
        long cost = banners.price(pulls);
        if (!CobbleDollarsBridge.remove(player, cost)) {
            return ActionResult.fail("cv_insufficient", cost);
        }
        BannerService.Featured f = BannerService.current(day);
        List<PhoneSnapshot.BannerResultView> results = new ArrayList<>();
        int featured = 0;
        int failed = 0;
        for (int i = 0; i < pulls; i++) {
            int pity = BannerService.pity(profile, f.id());
            BannerService.Tier tier = BannerService.roll(pity, RANDOM);
            try {
                if (tier == BannerService.Tier.FEATURED) {
                    boolean shiny = RANDOM.nextDouble() < BannerService.FEATURED_SHINY;
                    String species = CobblemonCompat.backend().giveFeatured(player, f.species(), f.move(), f.nature(), f.evs(), f.third(),
                            shiny, featuredLevel(player));
                    if (species.isEmpty()) {
                        throw new IllegalStateException("Cobblemon no creó el destacado");
                    }
                    results.add(new PhoneSnapshot.BannerResultView("featured", "", 1, species, shiny));
                    featured++;
                    Party party = mod.core().partyOf(player.getUUID());
                    if (party != null) {
                        party.incrementStat("banner_featured", 1);
                    }
                } else {
                    BannerService.Prize prize = BannerService.prize(tier, RANDOM);
                    String tierId = tier.name().toLowerCase(java.util.Locale.ROOT);
                    if (prize.pokemon()) {
                        boolean shiny = RANDOM.nextDouble() < prize.shinyChance();
                        String species = CobblemonCompat.backend().give(player, CobblemonCompat.backend().randomSpecies(RANDOM), prize.level(),
                                shiny, prize.perfectIvs(), List.of());
                        results.add(new PhoneSnapshot.BannerResultView(tierId, "", prize.level(), species, shiny));
                    } else {
                        PhoneActionHandler.giveItemTo(player, prize.item(), prize.count());
                        results.add(new PhoneSnapshot.BannerResultView(tierId, prize.item(), prize.count(), "", false));
                    }
                }
                banners.record(profile, f.id(), tier == BannerService.Tier.FEATURED, day);
            } catch (RuntimeException e) {
                failed++;
                CaricraftMod.LOGGER.error("No se pudo entregar una tirada del panel {} a {}.", f.id(), player.getGameProfile().getName(), e);
            }
        }
        if (failed > 0) {
            // Lo que no se pudo entregar se devuelve (y no cuenta para el límite ni la cuenta del panel).
            CobbleDollarsBridge.add(player, cost * failed / pulls);
        }
        LAST.put(player.getUUID(), new PhoneSnapshot.BannerPullsView(System.currentTimeMillis(), f.id(), results));
        Party pullParty = mod.core().partyOf(player.getUUID());
        if (pullParty != null && pulls - failed > 0) {
            pullParty.incrementStat("banner_pulls", pulls - failed);
        }
        player.playNotifySound(featured > 0 ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 0.9f, 1.0f);
        mod.markDirty();
        if (featured > 0) {
            return ActionResult.ok("banner_featured", "cobblemon:" + f.species(), pulls);
        }
        return ActionResult.ok("banner_pulled", results.size(), BannerService.pity(profile, f.id()));
    }
}
