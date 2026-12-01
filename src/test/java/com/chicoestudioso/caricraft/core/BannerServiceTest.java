package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.cobbleverse.BannerService;
import com.chicoestudioso.caricraft.core.party.PlayerProfile;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Paneles destacados de CobbleCari: rotación cada 3 días, probabilidad con garantizado en la 80 y límites. */
class BannerServiceTest {
    @Test
    void bannerRotatesEveryThreeDays() {
        assertEquals(BannerService.current(30), BannerService.current(32));
        assertNotEquals(BannerService.current(32), BannerService.current(33));
        assertEquals(3, BannerService.daysLeft(30));
        assertEquals(1, BannerService.daysLeft(32));
        assertEquals(BannerService.current(0), BannerService.current(3L * BannerService.BANNERS.size()), "vuelve a empezar");
    }

    @Test
    void featuredChanceRisesAfterSixtyAndIsGuaranteedAtEighty() {
        assertEquals(BannerService.BASE_FEATURED, BannerService.featuredChance(0), 1e-12);
        assertEquals(BannerService.BASE_FEATURED, BannerService.featuredChance(59), 1e-12, "la tirada 60 aún es normal");
        assertEquals(BannerService.BASE_FEATURED + BannerService.SOFT_STEP, BannerService.featuredChance(60), 1e-12);
        assertEquals(1.0, BannerService.featuredChance(79), 1e-12, "la 80 es segura");
        Random random = new Random(1);
        for (int i = 0; i < 200; i++) {
            assertEquals(BannerService.Tier.FEATURED, BannerService.roll(79, random));
        }
        // Sin pity, el destacado es raro y los comunes, lo más habitual.
        int featured = 0;
        int common = 0;
        for (int i = 0; i < 100_000; i++) {
            BannerService.Tier tier = BannerService.roll(0, random);
            featured += tier == BannerService.Tier.FEATURED ? 1 : 0;
            common += tier == BannerService.Tier.COMMON ? 1 : 0;
        }
        assertTrue(featured > 500 && featured < 1100, "≈0,8 %: " + featured);
        assertTrue(common > 65_000, "comunes: " + common);
    }

    @Test
    void pullsAreLimitedAndPityIsPerBanner() {
        TestFixture f = TestFixture.withMissions(List.of());
        f.config.cobbleverse.enabled = true;
        BannerService banners = f.core.banners();
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID(), "Alex");
        assertEquals("caricraft.result.cv_insufficient", banners.canPull(profile, 1, 5, 100).key());
        assertTrue(banners.canPull(profile, 10, 5, 1_000_000).success());
        assertEquals("caricraft.result.invalid_request", banners.canPull(profile, 3, 5, 1_000_000).key());
        for (int i = 0; i < 15; i++) {
            banners.record(profile, "garchomp_extremespeed", false, 5);
        }
        assertEquals(15, BannerService.pity(profile, "garchomp_extremespeed"));
        assertEquals(0, BannerService.pity(profile, "gengar_spore"), "cada panel lleva su cuenta");
        assertEquals("caricraft.result.banner_daily_limit", banners.canPull(profile, 10, 5, 1_000_000).key(), "20 al día");
        assertTrue(banners.canPull(profile, 1, 5, 1_000_000).success());
        assertTrue(banners.canPull(profile, 10, 6, 1_000_000).success(), "al día siguiente, de nuevo");
        banners.record(profile, "garchomp_extremespeed", true, 6);
        assertEquals(0, BannerService.pity(profile, "garchomp_extremespeed"), "el destacado reinicia la cuenta");
        assertEquals(180_000, banners.price(10));
        assertEquals(20_000, banners.price(1));
        f.config.cobbleverse.banners.enabled = false;
        assertFalse(banners.enabled());
    }
}
