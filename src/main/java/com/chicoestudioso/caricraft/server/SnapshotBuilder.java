package com.chicoestudioso.caricraft.server;

import com.chicoestudioso.caricraft.CaricraftConstants;
import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.challenge.ChallengeService;
import com.chicoestudioso.caricraft.core.challenge.ChallengeState;
import com.chicoestudioso.caricraft.server.camp.TravelManager;
import com.chicoestudioso.caricraft.server.challenge.ChallengeManager;
import com.chicoestudioso.caricraft.core.camp.CampService;
import com.chicoestudioso.caricraft.core.CaricraftCore;
import com.chicoestudioso.caricraft.core.CaricraftState;
import com.chicoestudioso.caricraft.core.chronicle.ChronicleEntry;
import com.chicoestudioso.caricraft.core.economy.LedgerEntry;
import com.chicoestudioso.caricraft.core.mission.MissionDefinition;
import com.chicoestudioso.caricraft.core.mission.MissionScope;
import com.chicoestudioso.caricraft.core.mission.MissionState;
import com.chicoestudioso.caricraft.core.mission.MissionStatus;
import com.chicoestudioso.caricraft.core.mission.Objective;
import com.chicoestudioso.caricraft.core.party.Invite;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.core.party.PlayerProfile;
import com.chicoestudioso.caricraft.core.shop.AppCatalog;
import com.chicoestudioso.caricraft.core.shop.ShopItem;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import com.chicoestudioso.caricraft.network.PhoneSnapshot.AppView;
import com.chicoestudioso.caricraft.network.PhoneSnapshot.ChallengeView;
import com.chicoestudioso.caricraft.network.PhoneSnapshot.ChronicleView;
import com.chicoestudioso.caricraft.network.PhoneSnapshot.ExplorationView;
import com.chicoestudioso.caricraft.network.PhoneSnapshot.InviteView;
import com.chicoestudioso.caricraft.network.PhoneSnapshot.LedgerView;
import com.chicoestudioso.caricraft.network.PhoneSnapshot.MemberView;
import com.chicoestudioso.caricraft.network.PhoneSnapshot.MissionView;
import com.chicoestudioso.caricraft.network.PhoneSnapshot.ObjectiveView;
import com.chicoestudioso.caricraft.network.PhoneSnapshot.PartyView;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Construye el {@link PhoneSnapshot} que ve un jugador concreto. */
public final class SnapshotBuilder {
    static final int MAX_LEDGER = 30;
    static final int MAX_CHRONICLE = 60;

    private SnapshotBuilder() {
    }

    public static PhoneSnapshot build(CaricraftServer mod, ServerPlayer player) {
        return build(mod, player, "all");
    }

    /**
     * @param focus app (o pantalla) abierta en el cliente: las partes pesadas de las demás apps no se construyen y van en
     *              {@link PhoneSnapshot#partial()}; {@code all} lo manda todo
     */
    public static PhoneSnapshot build(CaricraftServer mod, ServerPlayer player, String focus) {
        CaricraftCore core = mod.core();
        CaricraftState state = core.state();
        UUID viewer = player.getUUID();
        PlayerProfile profile = core.onPlayerJoin(viewer, player.getGameProfile().getName());
        Party party = core.partyOf(viewer);
        long now = core.clock().now();

        List<MemberView> members = new ArrayList<>();
        for (UUID member : party.members()) {
            members.add(new MemberView(member.toString(), state.nameOf(member),
                    mod.server().getPlayerList().getPlayer(member) != null, member.equals(viewer)));
        }
        PartyView partyView = new PartyView(party.id().toString(), party.isDuo(), core.config().maxPartySize, members,
                profile.linkCooldownUntil() > now ? profile.linkCooldownUntil() : 0);

        List<AppView> apps = new ArrayList<>();
        for (ShopItem item : core.shop().catalog().all()) {
            String appState = appState(core, party, profile, item);
            // Si está bloqueada, se envían solo las apps que faltan (la Tienda Élite pide todas las demás).
            List<String> requires = "LOCKED".equals(appState) ? core.shop().missingRequirements(party, item) : item.requires();
            apps.add(new AppView(item.id(), item.kind().name(), item.ownership().name(), item.price(),
                    appState, requires, item.icon(), item.color(),
                    item.isUpgrade() ? party.upgradeLevel(item.id()) : 0, item.maxLevel()));
        }

        List<MissionView> missions = new ArrayList<>();
        for (MissionDefinition def : core.missions().catalog().all()) {
            missions.add(missionView(core, state, party, viewer, def, now));
        }

        List<LedgerView> ledger = party.wallet().ledger().stream().limit(MAX_LEDGER)
                .map(SnapshotBuilder::ledgerView).toList();

        boolean chronicles = core.shop().hasApp(party, AppCatalog.CHRONICLES);
        List<ChronicleView> chronicle = chronicles
                ? party.chronicle().stream().limit(MAX_CHRONICLE).map(SnapshotBuilder::chronicleView).toList()
                : List.of();

        boolean explorer = core.shop().hasApp(party, AppCatalog.EXPLORER);
        int totalBiomes = mod.server().registryAccess().registryOrThrow(Registries.BIOME).keySet().size();
        ExplorationView exploration = new ExplorationView(party.discoveredBiomes().size(), totalBiomes,
                explorer ? party.discoveredBiomes().stream().sorted().toList() : List.of());

        Map<String, Long> stats = core.shop().hasApp(party, AppCatalog.STATS)
                ? new LinkedHashMap<>(party.stats()) : Map.of();

        List<InviteView> incoming = core.parties().incomingInvites(state, viewer).stream()
                .map(invite -> inviteView(state, invite.from(), invite)).toList();
        List<InviteView> outgoing = core.parties().outgoingInvites(state, viewer).stream()
                .map(invite -> inviteView(state, invite.to(), invite)).toList();

        List<String> partial = new ArrayList<>();
        return new PhoneSnapshot(CaricraftConstants.PROTOCOL_VERSION, now, viewer.toString(),
                party.wallet().balance(), profile.theme(), List.copyOf(profile.ownedCosmetics()), partyView, apps,
                missions, ledger, chronicle, exploration, stats, incoming, outgoing,
                core.parties().leavePending(state, viewer), FabricLoader.getInstance().isModLoaded("cobblemon"),
                profile.tipsEnabled(),
                core.config().hud.enabled ? profile.hudEnabled() : null,
                core.config().refill.enabled ? profile.refillEnabled() : null,
                challengeView(mod, party),
                part(focus, "market", partial, () -> marketView(core, party)),
                part(focus, "cobbleverse", partial, () -> cobbleverseView(mod, player, focus == null || "all".equals(focus) || "cobblecentro".equals(focus))),
                campView(mod, party, player, wantsBiomeList(focus)),
                duoTravelView(mod, party, player),
                part(focus, "lens", partial, () -> lensView(core, party, viewer)),
                new PhoneSnapshot.BoxView(core.box().hasApp(party), core.box().rows(party),
                        com.chicoestudioso.caricraft.server.box.CariBoxManager.usedSlots(mod, party)),
                com.chicoestudioso.caricraft.server.routine.RoutineManager.view(mod, party, viewer),
                com.chicoestudioso.caricraft.server.savings.SavingsManager.view(mod, party),
                part(focus, "elite", partial, () -> eliteView(core, party, player)),
                com.chicoestudioso.caricraft.server.trash.TrashManager.view(mod, player, party),
                part(focus, "workshop", partial, () -> com.chicoestudioso.caricraft.server.workshop.Workshop.view(player, core.config(),
                        com.chicoestudioso.caricraft.server.workshop.Workshop.infuserLock(core, party))),
                part(focus, "company", partial, () -> com.chicoestudioso.caricraft.server.company.CompanyManager.view(mod, player, party)),
                part(focus, "mech", partial, () -> com.chicoestudioso.caricraft.server.caritech.MechInfuser.view(mod, player, party)),
                part(focus, "caritech", partial, () -> com.chicoestudioso.caricraft.server.caritech.Minters.view(mod, player, party)),
                part(focus, "club", partial, () -> com.chicoestudioso.caricraft.server.club.ClubManager.view(mod, player, party)),
                part(focus, "communal", partial, () -> com.chicoestudioso.caricraft.server.company.CommunalChests.view(mod, player, party)),
                part(focus, "foreign", partial, () -> com.chicoestudioso.caricraft.server.company.ForeignTrade.view(mod, party)),
                com.chicoestudioso.caricraft.server.xp.XpBankManager.view(mod, player, party),
                com.chicoestudioso.caricraft.server.graves.PlayerGraves.view(mod, player, party),
                partial);
    }

    /**
     * Partes pesadas del snapshot y las apps (o pantallas) que las enseñan. Las demás partes son ligeras y van siempre. Con el
     * foco {@code all} (al entrar al servidor) va todo.
     */
    static final Map<String, java.util.Set<String>> PARTS = Map.ofEntries(
            Map.entry("market", java.util.Set.of("market")),
            Map.entry("cobbleverse", java.util.Set.of("cobblecentro", "market", "settings")),
            Map.entry("lens", java.util.Set.of("carilens")),
            Map.entry("elite", java.util.Set.of("elite")),
            Map.entry("workshop", java.util.Set.of("workshop")),
            Map.entry("company", java.util.Set.of("company", "manage", "village", "carichat")),
            Map.entry("mech", java.util.Set.of("mech_infuser")),
            Map.entry("caritech", java.util.Set.of("minters")),
            Map.entry("club", java.util.Set.of("club")),
            Map.entry("communal", java.util.Set.of("communal")),
            Map.entry("foreign", java.util.Set.of("manage")));

    /** Si con ese foco hay que construir esa parte. */
    public static boolean wants(String focus, String part) {
        if (focus == null || "all".equals(focus)) {
            return true;
        }
        java.util.Set<String> pages = PARTS.get(part);
        return pages == null || pages.contains(focus);
    }

    /**
     * La lista de biomas del GPS de CariCamp va dentro de la parte del campamento (que es ligera y va siempre), pero solo se
     * rellena con la app abierta: ninguna otra pantalla la usa.
     */
    static boolean wantsBiomeList(String focus) {
        return focus == null || "all".equals(focus) || "caricamp".equals(focus);
    }

    private static <T> T part(String focus, String name, List<String> partial, java.util.function.Supplier<T> view) {
        if (wants(focus, name)) {
            return view.get();
        }
        partial.add(name);
        return null;
    }

    /** Si la parte de Cobbleverse falla, se oculta; el resto del teléfono sigue funcionando. */
    private static PhoneSnapshot.CobbleverseView cobbleverseView(CaricraftServer mod, net.minecraft.server.level.ServerPlayer player,
                                                                 boolean centro) {
        try {
            return com.chicoestudioso.caricraft.server.cobbleverse.CobbleverseManager.view(mod, player, centro);
        } catch (RuntimeException e) {
            com.chicoestudioso.caricraft.CaricraftMod.LOGGER.error("No se pudo preparar la parte CobbleCari del CariPhone", e);
            return null;
        }
    }

    private static PhoneSnapshot.LensView lensView(CaricraftCore core, Party party, UUID viewer) {
        if (!core.lens().hasApp(party)) {
            return new PhoneSnapshot.LensView(false, 0, List.of(), 0, 0, 1);
        }
        int total = party.photos().size();
        int pages = com.chicoestudioso.caricraft.core.lens.LensService.pages(total);
        int page = Math.max(0, Math.min(com.chicoestudioso.caricraft.server.lens.PhotoUploads.albumPage(viewer), pages - 1));
        List<PhoneSnapshot.PhotoView> photos = com.chicoestudioso.caricraft.core.lens.LensService.page(party, page).stream()
                .map(p -> new PhoneSnapshot.PhotoView(p.id(), p.authorName(), p.time(), p.caption(), p.width(), p.height()))
                .toList();
        return new PhoneSnapshot.LensView(true, core.lens().capacity(party), photos, total, page, pages);
    }

    private static PhoneSnapshot.CampView campView(CaricraftServer mod, Party party, ServerPlayer viewer, boolean gpsBiomes) {
        CaricraftCore core = mod.core();
        PhoneSnapshot.PositionView camp = null;
        if (party.camp() != null && core.camp().hasApp(party)) {
            var c = party.camp();
            camp = new PhoneSnapshot.PositionView("", "", c.dimension(), "", c.x() + 0.5, c.y(), c.z() + 0.5);
        }
        var config = core.config().camp;
        boolean toCamp = TravelManager.warmupDestination(viewer.getUUID()) == CampService.Destination.CAMP;
        return new PhoneSnapshot.CampView(camp, core.camp().cooldownEndsAt(party, viewer.getUUID()),
                config.campTravelCost, config.blockDuringChallenge && ChallengeManager.challengeTonight(viewer),
                toCamp ? TravelManager.warmupSecondsLeft(viewer.getUUID()) : 0,
                com.chicoestudioso.caricraft.server.camp.BiomeGpsManager.view(mod, viewer, gpsBiomes && core.camp().hasApp(party)));
    }

    private static PhoneSnapshot.DuoTravelView duoTravelView(CaricraftServer mod, Party party, ServerPlayer viewer) {
        CaricraftCore core = mod.core();
        List<PhoneSnapshot.PositionView> partners = new ArrayList<>();
        if (core.camp().hasTravelApp(party)) {
            for (UUID member : party.members()) {
                if (member.equals(viewer.getUUID())) {
                    continue;
                }
                ServerPlayer online = mod.server().getPlayerList().getPlayer(member);
                if (online != null) {
                    String biome = online.serverLevel().getBiome(online.blockPosition()).unwrapKey()
                            .map(key -> key.location().toString()).orElse("");
                    partners.add(new PhoneSnapshot.PositionView(member.toString(), online.getGameProfile().getName(),
                            online.level().dimension().location().toString(), biome,
                            online.getX(), online.getY(), online.getZ()));
                }
            }
        }
        var config = core.config().camp;
        var state = core.state();
        PhoneSnapshot.TravelView incoming = core.camp().incoming(state, viewer.getUUID())
                .map(r -> new PhoneSnapshot.TravelView(state.nameOf(r.from()), r.kind().name(), r.expiresAt())).orElse(null);
        PhoneSnapshot.TravelView outgoing = core.camp().outgoing(state, viewer.getUUID())
                .map(r -> new PhoneSnapshot.TravelView(state.nameOf(r.to()), r.kind().name(), r.expiresAt())).orElse(null);
        boolean toPartner = TravelManager.warmupDestination(viewer.getUUID()) == CampService.Destination.PARTNER;
        return new PhoneSnapshot.DuoTravelView(partners, core.camp().cooldownEndsAt(party, viewer.getUUID()),
                config.partnerTravelCost, config.blockDuringChallenge && ChallengeManager.challengeTonight(viewer),
                incoming, outgoing, toPartner ? TravelManager.warmupSecondsLeft(viewer.getUUID()) : 0,
                config.requestSeconds, config.warmupSeconds);
    }

    private static PhoneSnapshot.EliteView eliteView(CaricraftCore core, Party party, net.minecraft.server.level.ServerPlayer player) {
        var elite = core.elite();
        if (!elite.enabled()) {
            return new PhoneSnapshot.EliteView(false, false, 0, List.of(), null, 0);
        }
        int unlocked = elite.unlockedTier(party);
        if (!elite.hasApp(party)) {
            return new PhoneSnapshot.EliteView(true, false, elite.nextReset(), List.of(), null, unlocked);
        }
        var exchange = core.exchange();
        var x = core.config().elite.exchange;
        PhoneSnapshot.ExchangeView exchangeView = new PhoneSnapshot.ExchangeView(exchange.enabled(), x.emeraldBuy, x.emeraldSell,
                x.cobbleDollarsPack, x.cobbleDollarsBuy, x.cobbleDollarsSell,
                player.getInventory().countItem(net.minecraft.world.item.Items.EMERALD),
                com.chicoestudioso.caricraft.integration.cobbledollars.CobbleDollarsBridge.balance(player).orElse(-1),
                x.dailyCarinsCap, exchange.earnedToday(party), exchange.nextReset());
        long week = elite.week();
        List<PhoneSnapshot.EliteOfferView> offers = elite.catalog().offers().stream()
                .map(o -> new PhoneSnapshot.EliteOfferView(o.id(), o.category(), o.item(), o.count(), elite.price(o), o.weeklyStock(),
                        elite.stockLeft(party, week, o),
                        o.enchantments().entrySet().stream().map(e -> e.getKey() + "=" + e.getValue()).toList(),
                        o.tier(), !elite.unlocked(party, o), o.potion()))
                .toList();
        return new PhoneSnapshot.EliteView(true, true, elite.nextReset(), offers, exchangeView, unlocked);
    }

    private static PhoneSnapshot.MarketView marketView(CaricraftCore core, Party party) {
        var market = core.market();
        if (!market.enabled()) {
            return new PhoneSnapshot.MarketView(false, 0, List.of());
        }
        long day = market.day();
        List<PhoneSnapshot.OfferView> offers = market.offers(day).stream()
                .map(o -> new PhoneSnapshot.OfferView(o.id(), o.item(), o.count(), o.price(), market.stockLeft(party, day, o),
                        o.dailyStock(), o.source()))
                .toList();
        return new PhoneSnapshot.MarketView(true, market.nextRefresh(), offers);
    }

    private static ChallengeView challengeView(CaricraftServer mod, Party party) {
        CaricraftCore core = mod.core();
        ChallengeService service = core.challenge();
        ChallengeState state = party.challenge();
        CaricraftConfig.ChallengeConfig config = core.config().challenge;
        long day = ChallengeManager.day(mod.server());
        boolean night = ChallengeManager.night(mod.server());
        return new ChallengeView(config.enabled, state.active(), !state.active() && state.scheduledDay() == day,
                state.forced(), night, service.nightsUntilForced(party, day), config.intervalNights, service.level(party),
                config.maxLevel, state.nightsCompleted(), state.totalKills(), state.totalCarins(), state.nightKills(),
                state.nightCarins(), config.killReward, config.nightReward, config.blockSleep,
                ChallengeManager.blockedByModpack(), ChallengeService.wave(mod.server().overworld().getDayTime()),
                service.effectiveLevel(party, ChallengeService.wave(mod.server().overworld().getDayTime())), config.waves,
                com.chicoestudioso.caricraft.server.challenge.ChallengeSquads.views(party), service.xp(party),
                service.xpForLevel(service.level(party)),
                service.level(party) >= config.maxLevel ? -1 : service.xpForLevel(service.level(party) + 1),
                com.chicoestudioso.caricraft.server.challenge.ChallengeChests.views(party), bossesView(mod, party),
                tierView(mod, party), powerView(mod, party),
                new PhoneSnapshot.RatingView(state.ratePendingDay() != ChallengeState.NONE, state.adjust(), ChallengeService.MIN_ADJUST,
                        ChallengeService.MAX_ADJUST, state.lastRating(), state.ratedBy(), service.spawnSkipChance(party)));
    }

    private static PhoneSnapshot.PowerStep step(ChallengeService.Power p) {
        var sc = p.scaling();
        return new PhoneSnapshot.PowerStep(p.level(), sc.healthFactor(), sc.damageFactor(), sc.gearLevel(), sc.effectLevel(), sc.absorption(),
                sc.fireResistance(), p.elite(), p.horde(), p.squads(), p.squadSize());
    }

    /** Incrementos de poder (este nivel y el siguiente) y pases para saltar noches. */
    private static PhoneSnapshot.PowerView powerView(CaricraftServer mod, Party party) {
        ChallengeService service = mod.core().challenge();
        CaricraftConfig.ChallengeConfig config = mod.core().config().challenge;
        int level = service.level(party);
        ChallengeService.Power now = service.power(party, level);
        ChallengeService.Power next = level >= config.maxLevel ? null : service.power(party, level + 1);
        boolean cobblemon = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("cobblemon") && config.pokemon.enabled;
        double share = config.pokemon.scaleShare;
        var defense = party.company().town().defense;
        boolean raidNext = defense.raidNext && party.company().town().inaugurated();
        var state = party.challenge();
        return new PhoneSnapshot.PowerView(step(now), next == null ? null : step(next),
                cobblemon ? com.chicoestudioso.caricraft.core.challenge.PokemonCombat.scale(now.scaling().healthFactor(), share) : 0,
                cobblemon && next != null ? com.chicoestudioso.caricraft.core.challenge.PokemonCombat.scale(next.scaling().healthFactor(), share) : 0,
                state.passes(), config.maxSkipPasses, state.passProgress(), config.skipEveryNights, service.skipCost(party), raidNext,
                state.skipped());
    }

    private static PhoneSnapshot.TierView tierView(CaricraftServer mod, Party party) {
        ChallengeService service = mod.core().challenge();
        CaricraftConfig.ChallengeConfig config = mod.core().config().challenge;
        com.chicoestudioso.caricraft.core.challenge.ChallengeTier tier = service.tier(party);
        int level = service.effectiveLevel(party, ChallengeService.wave(mod.server().overworld().getDayTime()));
        com.chicoestudioso.caricraft.core.challenge.ChallengeScaling scaling = service.scaling(tier, level);
        int graceLeft = service.graceDaysLeft(party);
        return new PhoneSnapshot.TierView(config.tiers, tier.id(), graceLeft, config.graceDays,
                graceLeft > 0 ? service.graceCap(party) : 0, config.overworldCap, scaling.healthFactor(), scaling.damageFactor(),
                service.rewardMultiplier(party));
    }

    private static PhoneSnapshot.BossesView bossesView(CaricraftServer mod, Party party) {
        ChallengeService service = mod.core().challenge();
        if (!service.bossesEnabled()) {
            return null;
        }
        int pending = service.pendingBossLevel(party);
        int next = service.nextBossLevel(party);
        List<PhoneSnapshot.BossRecordView> defeated = party.challenge().bosses().stream()
                .map(b -> new PhoneSnapshot.BossRecordView(b.level(), b.boss(), b.time(), b.players())).toList();
        return new PhoneSnapshot.BossesView(mod.core().config().challenge.bossEvery, pending, pending > 0 ? service.boss(pending).id() : "",
                next, next > 0 ? service.boss(next).id() : "", defeated,
                com.chicoestudioso.caricraft.server.challenge.ChallengeBosses.fightView(party),
                service.bossReward(pending > 0 ? pending : Math.max(next, 1)));
    }

    private static String appState(CaricraftCore core, Party party, PlayerProfile profile, ShopItem item) {
        if (item.builtin()) {
            return "BUILTIN";
        }
        if (item.comingSoon()) {
            return "COMING_SOON";
        }
        if (core.shop().owns(party, profile, item)) {
            return "OWNED";
        }
        return core.shop().requirementsMet(party, item) ? "AVAILABLE" : "LOCKED";
    }

    private static MissionView missionView(CaricraftCore core, CaricraftState state, Party party, UUID viewer,
                                           MissionDefinition def, long now) {
        MissionStatus status = core.missions().statusFor(party, viewer, def);
        MissionState current = core.missions().stateFor(party, viewer, def);
        List<ObjectiveView> objectives = new ArrayList<>();
        for (int i = 0; i < def.objectives().size(); i++) {
            Objective objective = def.objectives().get(i);
            long progress = current == null ? (status == MissionStatus.CLAIMED ? objective.amount() : 0)
                    : current.progress()[Math.min(i, current.progress().length - 1)];
            objectives.add(new ObjectiveView(objective.type().name(), objective.target(), objective.amount(), progress));
        }
        Map<String, Long> contributions = new LinkedHashMap<>();
        if (current != null && def.scope() != MissionScope.INDIVIDUAL) {
            current.contributions().entrySet().stream()
                    .sorted(Map.Entry.<UUID, Long>comparingByValue(Comparator.reverseOrder()))
                    .forEach(e -> contributions.put(state.nameOf(e.getKey()), e.getValue()));
        }
        long expiresAt = def.category().repeatable()
                ? def.category().cycleEnd(now, com.chicoestudioso.caricraft.core.GameCalendar.of(core.config().timeZone)) : 0;
        return new MissionView(def.id(), def.scope().name(), def.category().name(), status.name(),
                core.missions().rewardOf(def), def.requireAllMembers(), objectives, contributions, expiresAt,
                def.title(), def.description());
    }

    private static LedgerView ledgerView(LedgerEntry entry) {
        return new LedgerView(entry.time(), entry.delta(), entry.balanceAfter(), entry.reason(), entry.detail());
    }

    private static ChronicleView chronicleView(ChronicleEntry entry) {
        return new ChronicleView(entry.time(), entry.type(), entry.actorName(), entry.args());
    }

    private static InviteView inviteView(CaricraftState state, UUID other, Invite invite) {
        return new InviteView(other.toString(), state.nameOf(other), invite.expiresAt());
    }
}
