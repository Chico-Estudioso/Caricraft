package com.chicoestudioso.caricraft.server.club;

import com.chicoestudioso.caricraft.block.entity.ClubTerminalBlockEntity;
import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.club.ClubBattle;
import com.chicoestudioso.caricraft.core.club.ClubMatch;
import com.chicoestudioso.caricraft.core.club.ClubMon;
import com.chicoestudioso.caricraft.core.club.ClubReplay;
import com.chicoestudioso.caricraft.core.club.ClubService;
import com.chicoestudioso.caricraft.core.club.ClubState;
import com.chicoestudioso.caricraft.core.club.ClubTrainer;
import com.chicoestudioso.caricraft.core.company.Building;
import com.chicoestudioso.caricraft.core.company.BuildingType;
import com.chicoestudioso.caricraft.core.company.Companion;
import com.chicoestudioso.caricraft.core.company.CompanyState;
import com.chicoestudioso.caricraft.core.company.Profession;
import com.chicoestudioso.caricraft.core.company.TownService;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.integration.cobblemon.CobblemonCompat;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import com.chicoestudioso.caricraft.server.cobbleverse.PokemonBackend;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.registries.Registries;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

/**
 * El casino de la aldea en el servidor: si está abierto (construcción en pie, crupier, aldea a buen nivel y terminal con
 * energía), la vista para el CariPhone y las acciones del club. Las reglas están en {@link ClubService}.
 */
public final class ClubManager {
    /** Por qué está cerrado (o abierto). */
    public enum Status {
        DISABLED("disabled"), NO_CASINO("no_casino"), LEVEL("level"), NO_CROUPIER("no_croupier"), NO_POWER("no_power"), OPEN("open");

        final String id;

        Status(String id) {
            this.id = id;
        }
    }

    private static final Random RANDOM = new Random();
    private static final AtomicLong REPLAYS = new AtomicLong(System.currentTimeMillis());
    /** Datos de especie ya calculados (especie|nivel). */
    private static final Map<String, ClubMon> MONS = new HashMap<>();

    private ClubManager() {
    }

    /** Si el casino existe en este servidor: hacen falta CobbleCari (con Cobblemon), la Compañía y Caritech. */
    public static boolean available(CaricraftServer mod) {
        CaricraftConfig c = mod.core().config();
        return c.club.enabled && c.company.enabled && c.caritech.enabled && c.cobbleverse.enabled
                && FabricLoader.getInstance().isModLoaded("cobblemon") && CobblemonCompat.backend() != null;
    }

    /** El casino declarado y en pie de la aldea, o {@code null}. */
    public static Building casino(Party party) {
        for (Building b : party.company().town().defense.buildings) {
            if (b.ok() && BuildingType.CASINO.id().equals(b.type())) {
                return b;
            }
        }
        return null;
    }

    private static boolean croupier(CompanyState state, long now) {
        return state.companions().stream().anyMatch(c -> c.profession() == Profession.CROUPIER && !c.child() && !c.injured(now));
    }

    public static Status status(CaricraftServer mod, Party party) {
        if (party == null || !available(mod)) {
            return Status.DISABLED;
        }
        CompanyState company = party.company();
        long now = mod.core().clock().now();
        if (!company.town().inaugurated() || TownService.level(company, now) < mod.core().config().club.minTownLevel) {
            return Status.LEVEL;
        }
        Building casino = casino(party);
        if (casino == null) {
            return Status.NO_CASINO;
        }
        if (!croupier(company, now)) {
            return Status.NO_CROUPIER;
        }
        ServerLevel level = level(mod, casino.dimension());
        if (level == null || !ClubTerminalBlockEntity.poweredNear(level, new BlockPos(casino.x(), casino.y(), casino.z()), casino.radius())) {
            return Status.NO_POWER;
        }
        return Status.OPEN;
    }

    private static ServerLevel level(CaricraftServer mod, String dimension) {
        ResourceLocation id = ResourceLocation.tryParse(dimension);
        return id == null ? null : mod.server().getLevel(ResourceKey.create(Registries.DIMENSION, id));
    }

    /** Si se puede declarar el casino: lo que falta para ello, o {@code null}. */
    public static ActionResult canBuild(CaricraftServer mod, Party party) {
        if (!available(mod)) {
            return ActionResult.fail("club_disabled");
        }
        long now = mod.core().clock().now();
        int min = mod.core().config().club.minTownLevel;
        if (!party.company().town().inaugurated() || TownService.level(party.company(), now) < min) {
            return ActionResult.fail("club_town_level", min);
        }
        return null;
    }

    // ------------------------------------------------------------------ especies (Cobblemon)

    static final ClubService.Dex DEX = new ClubService.Dex() {
        @Override
        public ClubMon mon(String species, int level) {
            PokemonBackend backend = CobblemonCompat.backend();
            if (backend == null || species == null || species.isEmpty()) {
                return null;
            }
            String key = species + "|" + level;
            synchronized (MONS) {
                if (MONS.containsKey(key)) {
                    return MONS.get(key);
                }
            }
            ClubMon mon;
            try {
                mon = backend.clubMon(species, level);
            } catch (RuntimeException | LinkageError e) {
                com.chicoestudioso.caricraft.CaricraftMod.LOGGER.warn("Club: no se pudieron leer los datos de {}", species, e);
                mon = null;
            }
            if (mon == null) {
                com.chicoestudioso.caricraft.CaricraftMod.LOGGER.warn("Club: sin datos para la especie {} (nivel {})", species, level);
            }
            synchronized (MONS) {
                if (MONS.size() > 4096) {
                    MONS.clear();
                }
                MONS.put(key, mon);
            }
            return mon;
        }

        @Override
        public List<String> rivalPool(int level) {
            PokemonBackend backend = CobblemonCompat.backend();
            if (backend == null) {
                return List.of();
            }
            return backend.clubRivals(level).stream().map(s -> s.indexOf(':') > 0 ? s : "cobblemon:" + s).toList();
        }
    };

    // ------------------------------------------------------------------ vista

    public static PhoneSnapshot.ClubView view(CaricraftServer mod, ServerPlayer player, Party party) {
        Status status = status(mod, party);
        CaricraftConfig.ClubConfig cfg = mod.core().config().club;
        if (status == Status.DISABLED) {
            return new PhoneSnapshot.ClubView(status.id, cfg.minTownLevel, 0, 0, 0, 0, 0, 0, 0, List.of(), List.of(), List.of(), List.of(), null);
        }
        CompanyState company = party.company();
        ClubState club = company.club();
        long day = mod.core().day();
        if (status == Status.OPEN) {
            refreshCard(mod, company, day);
        }
        Building casino = casino(party);
        int size = casino == null ? 1 : casino.size();
        ClubService service = mod.core().club();
        List<PhoneSnapshot.ClubTrainerView> trainers = new ArrayList<>();
        for (ClubTrainer t : club.trainers()) {
            Companion c = company.get(t.companion());
            if (c == null) {
                continue;
            }
            trainers.add(new PhoneSnapshot.ClubTrainerView(t.companion().toString(), c.name(), c.female(), t.level(),
                    monViews(t.team(), t.level()), t.wins(), t.losses(), service.trainCost(t), t.trainedDay() == day));
        }
        List<PhoneSnapshot.ClubCandidateView> candidates = new ArrayList<>();
        for (Companion c : company.companions()) {
            if (!c.child() && club.trainer(c.id()) == null) {
                candidates.add(new PhoneSnapshot.ClubCandidateView(c.id().toString(), c.name(), c.female()));
            }
        }
        List<PhoneSnapshot.ClubMatchView> card = new ArrayList<>();
        if (club.cardDay() == day) {
            for (ClubMatch m : club.card()) {
                ClubTrainer t = club.trainer(m.trainer());
                Companion c = company.get(m.trainer());
                if (t == null || c == null) {
                    continue;
                }
                card.add(new PhoneSnapshot.ClubMatchView(m.index(), m.trainer().toString(), c.name(), m.homeLevel(),
                        monViews(m.homeTeam(), m.homeLevel()),
                        m.rivalName(), m.rivalClub(), monViews(m.rivalTeam(), m.rivalLevel()), m.rivalLevel(), m.oddsHome(), m.oddsAway(),
                        m.winner(), m.betSide(), m.bet(), m.payout()));
            }
        }
        List<String> known = party.pokemon().species().stream().sorted().toList();
        return new PhoneSnapshot.ClubView(status.id, cfg.minTownLevel, TownService.level(company, mod.core().clock().now()), cfg.minBet,
                service.maxBet(size), club.totalBet(), club.totalWon(), club.battles(), cfg.maxTrainers, trainers, candidates, card, known,
                replayView(club.last()));
    }

    /** Cartelera al día: nueva si cambió el día y, si no, con los entrenadores que aún no tienen combate. */
    private static void refreshCard(CaricraftServer mod, CompanyState company, long day) {
        long before = company.club().cardDay();
        int size = company.club().card().size();
        mod.core().club().refreshCard(company, day, DEX, RANDOM);
        if (before != day || size != company.club().card().size()) {
            mod.markDirty();
        }
    }

    private static List<PhoneSnapshot.ClubMonView> monViews(List<String> species, int level) {
        List<PhoneSnapshot.ClubMonView> out = new ArrayList<>();
        for (String s : species) {
            ClubMon m = DEX.mon(s, level);
            String id = s.indexOf(':') > 0 ? s : "cobblemon:" + s;
            out.add(new PhoneSnapshot.ClubMonView(id, level, m == null ? 0 : m.hp(), m == null ? List.of() : m.types()));
        }
        return out;
    }

    private static PhoneSnapshot.ClubReplayView replayView(ClubReplay r) {
        if (r == null) {
            return null;
        }
        List<PhoneSnapshot.ClubEventView> events = r.events().stream().map(e -> new PhoneSnapshot.ClubEventView(e.kind().name(), e.side(),
                e.slot(), e.move(), e.type(), e.damage(), e.hp(), e.maxHp(), e.effect(), e.crit())).toList();
        return new PhoneSnapshot.ClubReplayView(r.id(), r.homeName(), r.awayName(), r.awayClub(), replayMons(r.home()), replayMons(r.away()),
                events, r.winner(), r.betSide(), r.bet(), r.payout(), r.levelUp());
    }

    private static List<PhoneSnapshot.ClubMonView> replayMons(List<ClubReplay.Mon> mons) {
        return mons.stream().map(m -> {
            String species = m.species().indexOf(':') > 0 ? m.species() : "cobblemon:" + m.species();
            ClubMon data = DEX.mon(species, m.level());
            return new PhoneSnapshot.ClubMonView(species, m.level(), m.maxHp(), data == null ? List.of() : data.types());
        }).toList();
    }

    // ------------------------------------------------------------------ acciones

    private static ActionResult closed(Status status, CaricraftServer mod) {
        return switch (status) {
            case OPEN -> null;
            case DISABLED -> ActionResult.fail("club_disabled");
            case LEVEL -> ActionResult.fail("club_town_level", mod.core().config().club.minTownLevel);
            case NO_CASINO -> ActionResult.fail("club_no_casino");
            case NO_CROUPIER -> ActionResult.fail("club_no_croupier");
            case NO_POWER -> ActionResult.fail("club_no_power");
        };
    }

    private static UUID uuid(String id) {
        try {
            return UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public static ActionResult enroll(CaricraftServer mod, ServerPlayer player, String companion, boolean join) {
        Party party = mod.core().partyOf(player.getUUID());
        ActionResult closed = closed(status(mod, party), mod);
        if (closed != null) {
            return closed;
        }
        UUID id = uuid(companion);
        if (id == null) {
            return ActionResult.fail("invalid_request");
        }
        return join ? mod.core().club().enroll(party.company(), id) : mod.core().club().leave(party.company(), id);
    }

    /** {@code value}: «hueco:especie» (especie vacía para quitarla). */
    public static ActionResult recommend(CaricraftServer mod, ServerPlayer player, String companion, String value) {
        Party party = mod.core().partyOf(player.getUUID());
        ActionResult closed = closed(status(mod, party), mod);
        if (closed != null) {
            return closed;
        }
        UUID id = uuid(companion);
        int sep = value.indexOf(':');
        if (id == null || sep <= 0) {
            return ActionResult.fail("invalid_request");
        }
        int slot;
        try {
            slot = Integer.parseInt(value.substring(0, sep));
        } catch (NumberFormatException e) {
            return ActionResult.fail("invalid_request");
        }
        String species = known(party.pokemon().species(), value.substring(sep + 1));
        return mod.core().club().recommend(party.company(), id, slot, species, party.pokemon().species(), DEX);
    }

    /** La especie tal como la guarda la Pokédex del dúo (con o sin «cobblemon:»), para aceptar las dos formas. */
    static String known(java.util.Set<String> known, String species) {
        if (species.isEmpty() || known.contains(species)) {
            return species;
        }
        String bare = species.startsWith("cobblemon:") ? species.substring("cobblemon:".length()) : species;
        if (known.contains(bare)) {
            return bare;
        }
        return known.contains("cobblemon:" + bare) ? "cobblemon:" + bare : species;
    }

    public static ActionResult train(CaricraftServer mod, ServerPlayer player, String companion) {
        Party party = mod.core().partyOf(player.getUUID());
        ActionResult closed = closed(status(mod, party), mod);
        if (closed != null) {
            return closed;
        }
        UUID id = uuid(companion);
        return id == null ? ActionResult.fail("invalid_request") : mod.core().club().train(party, id, mod.core().day());
    }

    /** {@code value}: «lado:cantidad:cuota» ({@code home}, {@code away} o vacío para verlo sin apostar; la cuota ×100 es la que vio el jugador). */
    public static ActionResult play(CaricraftServer mod, ServerPlayer player, String index, String value) {
        Party party = mod.core().partyOf(player.getUUID());
        ActionResult closed = closed(status(mod, party), mod);
        if (closed != null) {
            return closed;
        }
        String[] parts = value.split(":", -1);
        int match;
        long amount;
        int odds;
        try {
            match = Integer.parseInt(index);
            amount = parts.length > 1 && !parts[1].isEmpty() ? Long.parseLong(parts[1]) : 0;
            odds = parts.length > 2 && !parts[2].isEmpty() ? Integer.parseInt(parts[2]) : 0;
        } catch (NumberFormatException e) {
            return ActionResult.fail("invalid_request");
        }
        String side = parts.length > 1 ? parts[0] : "";
        Building casino = casino(party);
        refreshCard(mod, party.company(), mod.core().day());
        return mod.core().club().play(party, match, side, side.isEmpty() ? 0 : amount, odds, mod.core().day(),
                casino == null ? 1 : casino.size(), DEX, REPLAYS.incrementAndGet());
    }

    /** Para el depurado y el QA: evento de combate en texto. */
    static String describe(ClubBattle.Event e) {
        return e.kind() + " " + e.side() + "/" + e.slot() + " " + e.move() + " " + e.damage() + " → " + e.hp() + "/" + e.maxHp();
    }
}
