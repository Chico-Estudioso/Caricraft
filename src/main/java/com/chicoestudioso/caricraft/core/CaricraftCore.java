package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.box.BoxService;
import com.chicoestudioso.caricraft.core.camp.CampService;
import com.chicoestudioso.caricraft.core.challenge.ChallengeService;
import com.chicoestudioso.caricraft.core.chronicle.ChronicleEntry;
import com.chicoestudioso.caricraft.core.chronicle.ChronicleService;
import com.chicoestudioso.caricraft.core.economy.EconomyService;
import com.chicoestudioso.caricraft.core.lens.LensService;
import com.chicoestudioso.caricraft.core.market.MarketCatalog;
import com.chicoestudioso.caricraft.core.market.MarketService;
import com.chicoestudioso.caricraft.core.mission.MissionCatalog;
import com.chicoestudioso.caricraft.core.mission.MissionDefinition;
import com.chicoestudioso.caricraft.core.mission.MissionService;
import com.chicoestudioso.caricraft.core.mission.ObjectiveType;
import com.chicoestudioso.caricraft.core.mission.ProgressEvent;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.core.party.PartyService;
import com.chicoestudioso.caricraft.core.party.PlayerProfile;
import com.chicoestudioso.caricraft.core.shop.AppCatalog;
import com.chicoestudioso.caricraft.core.shop.ShopService;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Fachada del dominio: agrupa estado y servicios. No conoce Minecraft; el servidor la alimenta
 * con eventos y la consulta para construir snapshots.
 */
public final class CaricraftCore {
    public static final String STAT_NOTES = "notes";

    private final CaricraftState state;
    private final CaricraftConfig config;
    private final Clock clock;
    private final EconomyService economy;
    private final ChronicleService chronicle;
    private final ShopService shop;
    private final MissionService missions;
    private final PartyService parties;
    private final ChallengeService challenge;
    private final MarketService market;
    private final com.chicoestudioso.caricraft.core.cobbleverse.CobbleverseService cobbleverse;
    private final com.chicoestudioso.caricraft.core.cobbleverse.LuckService luck;
    private final com.chicoestudioso.caricraft.core.cobbleverse.HuntService hunt;
    private final com.chicoestudioso.caricraft.core.cobbleverse.DuoDexService duoDex;
    private final com.chicoestudioso.caricraft.core.cobbleverse.ExpeditionService expeditions;
    private final CampService camp;
    private final com.chicoestudioso.caricraft.core.camp.BiomeGps biomeGps;
    private final LensService lens;
    private final BoxService box;
    private final com.chicoestudioso.caricraft.core.routine.StreakService streak;
    private final com.chicoestudioso.caricraft.core.routine.WeeklyEventService weekly;
    private final com.chicoestudioso.caricraft.core.routine.MedalService medals;
    private final com.chicoestudioso.caricraft.core.savings.SavingsService savings;
    private final com.chicoestudioso.caricraft.core.quests.QuestRewardService questRewards;
    private final com.chicoestudioso.caricraft.core.elite.EliteShopService elite;
    private final com.chicoestudioso.caricraft.core.elite.ExchangeService exchange;
    private final com.chicoestudioso.caricraft.core.trash.TrashService trash;
    private final com.chicoestudioso.caricraft.core.company.CompanyService company;
    private final com.chicoestudioso.caricraft.core.company.FamilyService family;
    private final com.chicoestudioso.caricraft.core.company.TownService town;
    private final com.chicoestudioso.caricraft.core.club.ClubService club;
    private final com.chicoestudioso.caricraft.core.company.ChatService chat;
    private final com.chicoestudioso.caricraft.core.cobbleverse.BannerService banners;
    private final com.chicoestudioso.caricraft.core.company.RecruitService recruit;
    private final com.chicoestudioso.caricraft.core.company.CommerceService commerce;
    private final com.chicoestudioso.caricraft.core.company.ForeignMerchant foreign;
    /** Minerales de otros mods que tratan los mercaderes (los encuentra el servidor en las etiquetas). */
    private final com.chicoestudioso.caricraft.core.company.ModMaterials modMaterials = new com.chicoestudioso.caricraft.core.company.ModMaterials();
    private final com.chicoestudioso.caricraft.core.energy.EnergyRules energy;

    public CaricraftCore(CaricraftState state, CaricraftConfig config, MissionCatalog missionCatalog, Clock clock) {
        this(state, config, missionCatalog, MarketCatalog.of(java.util.List.of(), source -> true, item -> true), clock);
    }

    public CaricraftCore(CaricraftState state, CaricraftConfig config, MissionCatalog missionCatalog,
                         MarketCatalog marketCatalog, Clock clock) {
        this(state, config, missionCatalog, marketCatalog,
                com.chicoestudioso.caricraft.core.cobbleverse.CobbleverseCatalog.empty(), clock);
    }

    public CaricraftCore(CaricraftState state, CaricraftConfig config, MissionCatalog missionCatalog,
                         MarketCatalog marketCatalog, com.chicoestudioso.caricraft.core.cobbleverse.CobbleverseCatalog cobbleverseCatalog,
                         Clock clock) {
        this.cobbleverse = new com.chicoestudioso.caricraft.core.cobbleverse.CobbleverseService(config, cobbleverseCatalog, clock);
        this.luck = new com.chicoestudioso.caricraft.core.cobbleverse.LuckService(cobbleverse);
        this.banners = new com.chicoestudioso.caricraft.core.cobbleverse.BannerService(config);
        this.hunt = new com.chicoestudioso.caricraft.core.cobbleverse.HuntService(config);
        this.duoDex = new com.chicoestudioso.caricraft.core.cobbleverse.DuoDexService();
        this.expeditions = new com.chicoestudioso.caricraft.core.cobbleverse.ExpeditionService(config);
        this.state = state;
        this.config = config;
        // La misión «Tienda Élite comprada» también se cumple si la Élite viene de serie.
        com.chicoestudioso.caricraft.core.quests.QuestStats.eliteBuiltin = config.elite.enabled && config.elite.unlockedFromStart;
        this.clock = clock;
        this.economy = new EconomyService(config, clock);
        // Banco de la aldea: con la construcción en pie y un banquero trabajando, las ganancias del dúo llevan un extra.
        this.economy.setIncomeBonus(wallet -> {
            double rate = config.company == null ? 0 : config.company.bankerIncomeBonus;
            if (rate <= 0) {
                return 0;
            }
            for (Party p : state.parties().values()) {
                if (p.wallet() == wallet) {
                    return com.chicoestudioso.caricraft.core.company.TownService.bankOpen(p.company(), clock.now()) ? rate : 0;
                }
            }
            return 0;
        });
        this.chronicle = new ChronicleService(config, clock);
        this.shop = new ShopService(AppCatalog.createDefault(config), economy, chronicle);
        this.missions = new MissionService(missionCatalog, shop, economy, chronicle, config, clock);
        this.parties = new PartyService(config, clock, economy, chronicle);
        this.challenge = new ChallengeService(config, economy, chronicle);
        this.market = new MarketService(config, economy, clock, marketCatalog);
        this.camp = new CampService(config, economy, chronicle, shop, clock);
        this.biomeGps = new com.chicoestudioso.caricraft.core.camp.BiomeGps(config, economy, clock);
        this.lens = new LensService(config, chronicle, shop, clock);
        this.box = new BoxService(shop);
        this.streak = new com.chicoestudioso.caricraft.core.routine.StreakService(config, economy);
        this.weekly = new com.chicoestudioso.caricraft.core.routine.WeeklyEventService(config, economy);
        this.medals = new com.chicoestudioso.caricraft.core.routine.MedalService(config, economy, challenge);
        this.savings = new com.chicoestudioso.caricraft.core.savings.SavingsService(config, economy, shop);
        this.questRewards = new com.chicoestudioso.caricraft.core.quests.QuestRewardService(config, economy);
        this.elite = new com.chicoestudioso.caricraft.core.elite.EliteShopService(config, economy, shop, clock);
        this.exchange = new com.chicoestudioso.caricraft.core.elite.ExchangeService(config, economy, elite, clock);
        this.trash = new com.chicoestudioso.caricraft.core.trash.TrashService(config, economy);
        this.company = new com.chicoestudioso.caricraft.core.company.CompanyService(config, economy);
        this.family = new com.chicoestudioso.caricraft.core.company.FamilyService(config, state);
        this.town = new com.chicoestudioso.caricraft.core.company.TownService(config, economy, modMaterials);
        this.club = new com.chicoestudioso.caricraft.core.club.ClubService(config, economy);
        this.chat = new com.chicoestudioso.caricraft.core.company.ChatService();
        this.recruit = new com.chicoestudioso.caricraft.core.company.RecruitService(config, economy);
        this.commerce = new com.chicoestudioso.caricraft.core.company.CommerceService(config, economy, modMaterials);
        this.foreign = new com.chicoestudioso.caricraft.core.company.ForeignMerchant(config, economy, modMaterials);
        this.energy = new com.chicoestudioso.caricraft.core.energy.EnergyRules(config.caritech);
        // Ventajas del evento semanal
        missions.setRewardBonus(def -> weekly.missionMultiplier(def, week()));
        challenge.setXpMultiplier(() -> weekly.challengeXpMultiplier(week()));
        hunt.setBonus(() -> weekly.huntMultiplier(week()));
    }

    public com.chicoestudioso.caricraft.core.company.CompanyService company() {
        return company;
    }

    public com.chicoestudioso.caricraft.core.company.FamilyService family() {
        return family;
    }

    /** Club de entrenadores del casino de la aldea. */
    public com.chicoestudioso.caricraft.core.club.ClubService club() {
        return club;
    }

    public com.chicoestudioso.caricraft.core.company.TownService town() {
        return town;
    }

    public com.chicoestudioso.caricraft.core.cobbleverse.BannerService banners() {
        return banners;
    }

    public com.chicoestudioso.caricraft.core.company.ChatService chat() {
        return chat;
    }

    public com.chicoestudioso.caricraft.core.company.RecruitService recruit() {
        return recruit;
    }

    public com.chicoestudioso.caricraft.core.company.CommerceService commerce() {
        return commerce;
    }

    public com.chicoestudioso.caricraft.core.company.ModMaterials modMaterials() {
        return modMaterials;
    }

    public com.chicoestudioso.caricraft.core.company.ForeignMerchant foreign() {
        return foreign;
    }

    public com.chicoestudioso.caricraft.core.energy.EnergyRules energy() {
        return energy;
    }

    public com.chicoestudioso.caricraft.core.trash.TrashService trash() {
        return trash;
    }

    public com.chicoestudioso.caricraft.core.elite.ExchangeService exchange() {
        return exchange;
    }

    public com.chicoestudioso.caricraft.core.elite.EliteShopService elite() {
        return elite;
    }

    public com.chicoestudioso.caricraft.core.quests.QuestRewardService questRewards() {
        return questRewards;
    }

    public com.chicoestudioso.caricraft.core.savings.SavingsService savings() {
        return savings;
    }

    public com.chicoestudioso.caricraft.core.routine.StreakService streak() {
        return streak;
    }

    public com.chicoestudioso.caricraft.core.routine.WeeklyEventService weekly() {
        return weekly;
    }

    public com.chicoestudioso.caricraft.core.routine.MedalService medals() {
        return medals;
    }

    /** Qué partes opcionales hay en el servidor (p. ej. {@code "cobblemon"}), para eventos y medallas. */
    public void setAvailableFeatures(java.util.function.Predicate<String> available) {
        weekly.setAvailable(available);
        medals.setAvailable(available);
    }

    /** Día de juego (cambia a las 00:00 de {@code timeZone}). */
    public long day() {
        return GameCalendar.of(config.timeZone).day(clock.now());
    }

    /** Semana de juego (de lunes a domingo). */
    public long week() {
        return GameCalendar.of(config.timeZone).week(clock.now());
    }

    /** Reclamación de una misión y lo que suma a la racha diaria. */
    public record ClaimOutcome(ActionResult result, com.chicoestudioso.caricraft.core.routine.StreakService.Result streak) {
    }

    /** Reclama una misión y, si sale bien, cuenta el día para la racha del dúo. */
    public ClaimOutcome claimMission(UUID player, String missionId) {
        ActionResult result = missions.claim(state, player, missionId);
        com.chicoestudioso.caricraft.core.routine.StreakService.Result streakResult =
                com.chicoestudioso.caricraft.core.routine.StreakService.Result.NONE;
        Party party = state.partyOf(player);
        if (result.success() && party != null) {
            streakResult = streak.onMissionClaimed(party, player, day());
            if (streakResult.counted() && streakResult.days() > 1 && streakResult.days() % 7 == 0) {
                chronicle.add(party, ChronicleEntry.STREAK, player, state.nameOf(player), String.valueOf(streakResult.days()));
            }
        }
        return new ClaimOutcome(result, streakResult);
    }

    public BoxService box() {
        return box;
    }

    public LensService lens() {
        return lens;
    }

    public CampService camp() {
        return camp;
    }

    /** GPS de biomas de CariCamp. */
    public com.chicoestudioso.caricraft.core.camp.BiomeGps biomeGps() {
        return biomeGps;
    }

    public com.chicoestudioso.caricraft.core.cobbleverse.HuntService hunt() {
        return hunt;
    }

    public com.chicoestudioso.caricraft.core.cobbleverse.DuoDexService duoDex() {
        return duoDex;
    }

    public com.chicoestudioso.caricraft.core.cobbleverse.ExpeditionService expeditions() {
        return expeditions;
    }

    /** Cajas, tragaperras, mejoras y fusiones del CobbleCentro. */
    public com.chicoestudioso.caricraft.core.cobbleverse.LuckService luck() {
        return luck;
    }

    public com.chicoestudioso.caricraft.core.cobbleverse.CobbleverseService cobbleverse() {
        return cobbleverse;
    }

    public MarketService market() {
        return market;
    }

    public ChallengeService challenge() {
        return challenge;
    }

    public CaricraftState state() {
        return state;
    }

    public CaricraftConfig config() {
        return config;
    }

    public Clock clock() {
        return clock;
    }

    public EconomyService economy() {
        return economy;
    }

    public ChronicleService chronicle() {
        return chronicle;
    }

    public ShopService shop() {
        return shop;
    }

    public MissionService missions() {
        return missions;
    }

    public PartyService parties() {
        return parties;
    }

    /** Al entrar un jugador. Devuelve su perfil (creado si es nuevo). */
    public PlayerProfile onPlayerJoin(UUID player, String name) {
        return parties.ensureProfile(state, player, name);
    }

    public Party partyOf(UUID player) {
        return state.partyOf(player);
    }

    /** Aplica un evento de progreso y devuelve las misiones completadas. */
    public List<MissionDefinition> progress(UUID player, ProgressEvent event) {
        return missions.onProgress(state, player, event);
    }

    /**
     * El jugador está en un bioma. Si es nuevo para el grupo, lo registra, escribe la crónica, paga la
     * bonificación de Exploración (si el grupo tiene la app) y genera el evento {@code DISCOVER_BIOME}.
     */
    public BiomeOutcome onBiomeSampled(UUID player, String biomeId, boolean changedBiome) {
        Party party = state.partyOf(player);
        if (party == null) {
            return BiomeOutcome.NONE;
        }
        List<MissionDefinition> completed = new ArrayList<>();
        if (changedBiome) {
            completed.addAll(progress(player, ProgressEvent.of(ObjectiveType.VISIT_BIOME, 1, biomeId)));
        }
        if (!party.discoveredBiomes().add(biomeId)) {
            return new BiomeOutcome(false, 0, completed);
        }
        chronicle.add(party, ChronicleEntry.BIOME_DISCOVERED, player, state.nameOf(player), biomeId);
        long reward = 0;
        long biomeReward = Math.round(config.biomeDiscoveryReward * weekly.biomeMultiplier(week()));
        if (biomeReward > 0 && shop.hasApp(party, AppCatalog.EXPLORER)) {
            EconomyService.Result result = economy.credit(party.wallet(), biomeReward,
                    "biome_discovery", biomeId, "biome:" + party.id() + ":" + biomeId);
            if (result == EconomyService.Result.OK) {
                reward = biomeReward;
            }
        }
        completed.addAll(progress(player, ProgressEvent.of(ObjectiveType.DISCOVER_BIOME, 1, biomeId)));
        return new BiomeOutcome(true, reward, completed);
    }

    public record BiomeOutcome(boolean discovered, long reward, List<MissionDefinition> completedMissions) {
        public static final BiomeOutcome NONE = new BiomeOutcome(false, 0, List.of());
    }

    /** Añade una nota del jugador a las crónicas (requiere la app Crónicas). */
    public ActionResult addNote(UUID player, String rawText) {
        Party party = state.partyOf(player);
        if (party == null) {
            return ActionResult.fail("no_profile");
        }
        if (!shop.hasApp(party, AppCatalog.CHRONICLES)) {
            return ActionResult.fail("app_locked", AppCatalog.CHRONICLES);
        }
        String text = ChronicleService.sanitizeNote(rawText);
        if (text.isEmpty()) {
            return ActionResult.fail("note_empty");
        }
        chronicle.add(party, ChronicleEntry.NOTE, player, state.nameOf(player), text);
        party.incrementStat(STAT_NOTES, 1);
        return ActionResult.ok("note_added");
    }

    /** Registra en crónicas un hecho externo (p. ej. capturas de Cobblemon). */
    public void recordChronicle(UUID player, String type, String... args) {
        Party party = state.partyOf(player);
        if (party != null) {
            chronicle.add(party, type, player, state.nameOf(player), args);
        }
    }
}
