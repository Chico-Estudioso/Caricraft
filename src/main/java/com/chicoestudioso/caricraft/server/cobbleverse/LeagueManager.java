package com.chicoestudioso.caricraft.server.cobbleverse;

import com.chicoestudioso.caricraft.CaricraftMod;
import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.cobbleverse.LeagueService;
import com.chicoestudioso.caricraft.core.cobbleverse.LeagueService.Tier;
import com.chicoestudioso.caricraft.core.economy.EconomyService;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.core.party.PlayerProfile;
import com.chicoestudioso.caricraft.integration.cobbledollars.CobbleDollarsBridge;
import com.chicoestudioso.caricraft.integration.rct.LeagueCompat;
import com.chicoestudioso.caricraft.integration.rct.RctBridge;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import com.chicoestudioso.caricraft.server.PhoneActionHandler;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Servidor de la Mini Liga de CobbleCari: carga la plantilla de entrenadores, comprueba el acceso (level cap de COBBLEVERSE
 * y campeones regionales), empieza los combates con {@link LeagueBackend}, reparte los premios de cada victoria, cierra cada
 * semana (premios del top 4 y ascenso del primero de cada categoría) y deja cobrar lo pendiente. Las reglas están en
 * {@link LeagueService}.
 */
public final class LeagueManager {
    private static final List<LeagueService.Trainer> ROSTER = new ArrayList<>();
    /** Equipo de cada entrenador (especies), para la app. */
    private static final Map<String, List<String>> TEAMS = new HashMap<>();
    /** Combates de entrenamiento en marcha: jugador → entrenador (sus resultados no cuentan para la clasificación). */
    private static final Map<UUID, String> TRAINING = new java.util.concurrent.ConcurrentHashMap<>();
    private static int tick;

    private LeagueManager() {
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(LeagueManager::start);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++tick % 1200 == 0) {
                CaricraftServer mod = CaricraftServer.get();
                if (mod != null && enabled(mod)) {
                    closeWeeks(mod);
                }
            }
        });
    }

    static boolean enabled(CaricraftServer mod) {
        var league = mod.core().config().cobbleverse.league;
        return mod.core().cobbleverse().enabled() && (league == null || league.enabled) && LeagueCompat.backend() != null
                && !ROSTER.isEmpty();
    }

    /** Modelo de cada entrenador para rctapi (con la IA de su categoría si no trae la suya). */
    private static final Map<String, JsonObject> MODELS = new java.util.LinkedHashMap<>();
    private static boolean listening;
    /** Ruta de la plantilla dentro del mod. */
    public static final String BUILT_IN = "/data/caricraft/league/trainers.json";
    /** Nombre de la plantilla propia del servidor (en la carpeta {@code config}), que manda sobre la del mod. */
    public static final String CUSTOM = "caricraft_league.json";

    /**
     * Resultado de cargar la plantilla.
     *
     * @param source   de dónde se leyó (la del mod o la de {@code config})
     * @param loaded   entrenadores listos para combatir
     * @param problems fallos encontrados, uno por línea (entrenadores descartados o datos corregidos)
     */
    public record LoadReport(String source, int loaded, List<String> problems) {
    }

    private static void start(MinecraftServer server) {
        LoadReport report = reload(server);
        report.problems().forEach(p -> CaricraftMod.LOGGER.warn("Mini Liga: {}", p));
    }

    /**
     * Carga (o recarga) la plantilla: {@code config/caricraft_league.json} si existe, si no la del mod
     * ({@code data/caricraft/league/trainers.json}). El formato está explicado en {@code docs/LEAGUE_TRAINERS.md} y en la
     * clave {@code _guide} de la propia plantilla.
     */
    public static LoadReport reload(MinecraftServer server) {
        List<String> problems = new ArrayList<>();
        String source = loadRoster(problems);
        LeagueBackend backend = LeagueCompat.backend();
        if (backend == null) {
            if (!ROSTER.isEmpty()) {
                problems.add("Falta Radical Cobblemon Trainers API (rctapi) o Cobblemon: la liga no puede combatir.");
            }
            ROSTER.clear();
            return new LoadReport(source, 0, problems);
        }
        if (ROSTER.isEmpty()) {
            return new LoadReport(source, 0, problems);
        }
        java.util.Set<String> loaded;
        try {
            loaded = backend.init(server, MODELS, problems);
        } catch (Throwable t) { // p. ej. una versión de rctapi con otra API: la liga se apaga, el resto sigue
            CaricraftMod.LOGGER.error("Mini Liga: rctapi no aceptó los entrenadores; la liga queda desactivada.", t);
            problems.add("rctapi falló al cargar los entrenadores (" + t + "); ¿versión distinta de la probada?");
            loaded = java.util.Set.of();
        }
        java.util.Set<String> ready = loaded;
        ROSTER.removeIf(t -> !ready.contains(t.id()));
        if (!listening) {
            listening = true;
            backend.onResult(LeagueManager::onResult);
        }
        for (Tier tier : ROSTER.isEmpty() ? new Tier[0] : Tier.values()) {
            long count = ROSTER.stream().filter(t -> t.tier() == tier).count();
            if (count < LeagueService.WEEKLY_TRAINERS) {
                problems.add("La categoría " + tier.id() + " solo tiene " + count + " entrenadores (cada semana se eligen "
                        + LeagueService.WEEKLY_TRAINERS + "; con menos salen todos).");
            }
        }
        CaricraftMod.LOGGER.info("Mini Liga de CobbleCari: {} entrenadores cargados de {}.", ROSTER.size(), source);
        return new LoadReport(source, ROSTER.size(), problems);
    }

    private static JsonObject readCatalog(String[] source) throws java.io.IOException {
        java.nio.file.Path custom = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve(CUSTOM);
        if (java.nio.file.Files.exists(custom)) {
            source[0] = "config/" + CUSTOM;
            try (java.io.Reader reader = java.nio.file.Files.newBufferedReader(custom, StandardCharsets.UTF_8)) {
                return JsonParser.parseReader(reader).getAsJsonObject();
            }
        }
        source[0] = "trainers.json (del mod)";
        try (InputStream in = LeagueManager.class.getResourceAsStream(BUILT_IN)) {
            if (in == null) {
                return null;
            }
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    /**
     * Lee la plantilla y prepara los modelos de rctapi. Formato (ver {@code docs/LEAGUE_TRAINERS.md}):
     * <pre>
     * {
     *   "_guide": { ... },                       // documentación; el mod no la lee
     *   "format": 1,
     *   "tiers": { "bronze": { "maxLevel": 20, "ai": {...} }, ... },   // IA por defecto de cada categoría
     *   "trainers": [
     *     { "id": "bronze_lia",                  // obligatorio, único
     *       "tier": "bronze",                    // obligatorio: bronze, silver, gold, platinum, master o champion
     *       "character": "lia",                  // opcional: agrupa al mismo personaje en varias categorías
     *       "name": "Lía, la de los cielos",     // obligatorio: lo que se ve en el combate y en la app
     *       "ai": {...},                         // opcional: si no, la de su categoría
     *       "team": [ { "species": "pidgeotto", "level": 20, ... } ]   // obligatorio: de 1 a 6 Pokémon (formato rctapi)
     *     } ] }
     * </pre>
     * Reglas que se aplican aquí: id único y no vacío, categoría válida, de 1 a 6 Pokémon con especie, y nivel: todos los
     * Pokémon rivales van siempre al nivel máximo de su categoría (si el fichero pone otro, se cambia y se avisa). Las claves que empiezan por
     * {@code _} se ignoran, así que sirven de comentario. Lo que depende de Cobblemon (que exista la especie, su sexo, la
     * etapa a ese nivel, movimientos, habilidad, naturaleza u objeto) lo revisa {@link LeagueBackend#init}.
     *
     * @return de dónde se leyó
     */
    private static String loadRoster(List<String> problems) {
        ROSTER.clear();
        TEAMS.clear();
        MODELS.clear();
        String[] source = {"?"};
        try {
            JsonObject catalog = readCatalog(source);
            if (catalog == null || !catalog.has("trainers")) {
                problems.add("La plantilla no tiene la lista «trainers».");
                return source[0];
            }
            JsonObject tiers = catalog.has("tiers") ? catalog.getAsJsonObject("tiers") : new JsonObject();
            java.util.Set<String> seen = new java.util.HashSet<>();
            int index = 0;
            for (JsonElement element : catalog.getAsJsonArray("trainers")) {
                index++;
                if (!element.isJsonObject()) {
                    problems.add("Entrada " + index + " de «trainers»: no es un objeto { … }.");
                    continue;
                }
                JsonObject o = element.getAsJsonObject();
                String id = o.has("id") ? o.get("id").getAsString().trim() : "";
                String label = id.isEmpty() ? "entrada " + index : id;
                String tierId = o.has("tier") ? o.get("tier").getAsString().trim().toLowerCase(java.util.Locale.ROOT) : "";
                Tier tier = java.util.Arrays.stream(Tier.values()).filter(t -> t.id().equals(tierId)).findFirst().orElse(null);
                JsonArray team = o.has("team") && o.get("team").isJsonArray() ? o.getAsJsonArray("team") : new JsonArray();
                String fault = id.isEmpty() ? "falta «id»"
                        : !seen.add(id) ? "el id está repetido"
                        : tier == null ? "«tier» tiene que ser bronze, silver, gold, platinum, master o champion"
                        : team.isEmpty() || team.size() > 6 ? "«team» tiene que llevar de 1 a 6 Pokémon"
                        : null;
                if (fault == null) {
                    fault = checkTeam(team, tier, label, problems);
                }
                if (fault != null) {
                    problems.add(label + ": " + fault + " (descartado)");
                    continue;
                }
                String name = o.has("name") ? o.get("name").getAsString() : id;
                ROSTER.add(new LeagueService.Trainer(id, tier, o.has("character") ? o.get("character").getAsString() : id, name));
                List<String> species = new ArrayList<>();
                team.forEach(e -> {
                    String sp = e.getAsJsonObject().get("species").getAsString();
                    species.add(sp.contains(":") ? sp : "cobblemon:" + sp);
                });
                TEAMS.put(id, species);
                JsonObject model = new JsonObject();
                model.addProperty("name", name);
                JsonObject tierDefaults = tiers.has(tier.id()) ? tiers.getAsJsonObject(tier.id()) : new JsonObject();
                if (o.has("ai")) {
                    model.add("ai", o.get("ai"));
                } else if (tierDefaults.has("ai")) {
                    model.add("ai", tierDefaults.get("ai"));
                }
                model.add("bag", new JsonArray()); // la liga no deja usar objetos de la mochila
                if (o.has("battleTheme")) {
                    model.add("battleTheme", o.get("battleTheme"));
                }
                model.add("team", team);
                MODELS.put(id, model);
            }
        } catch (Exception e) {
            CaricraftMod.LOGGER.error("Mini Liga: no se pudo leer la plantilla de entrenadores.", e);
            problems.add("No se pudo leer " + source[0] + ": " + e.getMessage() + " (¿falta una coma o sobra una llave?)");
            ROSTER.clear();
            TEAMS.clear();
            MODELS.clear();
        }
        return source[0];
    }

    /** Revisa cada Pokémon del equipo: especie presente, nivel = máximo de la categoría, IV de 0 a 31 y EV de 0 a 252 (510 en total). */
    private static String checkTeam(JsonArray team, Tier tier, String label, List<String> problems) {
        for (int i = 0; i < team.size(); i++) {
            if (!team.get(i).isJsonObject()) {
                return "el Pokémon " + (i + 1) + " no es un objeto { … }";
            }
            JsonObject mon = team.get(i).getAsJsonObject();
            if (!mon.has("species") || mon.get("species").getAsString().isBlank()) {
                return "al Pokémon " + (i + 1) + " le falta «species»";
            }
            // Los rivales combaten SIEMPRE al nivel máximo de su categoría, ponga lo que ponga el fichero.
            int level = mon.has("level") && mon.get("level").isJsonPrimitive() ? mon.get("level").getAsInt() : tier.maxLevel();
            if (level != tier.maxLevel()) {
                problems.add(label + ": " + mon.get("species").getAsString() + " iba al nivel " + level + "; se pone al "
                        + tier.maxLevel() + " (los rivales van siempre al máximo de " + tier.id() + ").");
            }
            mon.addProperty("level", tier.maxLevel());
            for (String key : new String[]{"ivs", "evs"}) {
                if (!mon.has(key)) {
                    continue;
                }
                int cap = key.equals("ivs") ? 31 : 252;
                int total = 0;
                for (Map.Entry<String, JsonElement> stat : mon.getAsJsonObject(key).entrySet()) {
                    int v = stat.getValue().getAsInt();
                    if (!java.util.Set.of("hp", "atk", "def", "spa", "spd", "spe").contains(stat.getKey())) {
                        return "«" + key + "» del Pokémon " + (i + 1) + " tiene «" + stat.getKey() + "»: usa hp, atk, def, spa, spd o spe";
                    }
                    if (v < 0 || v > cap) {
                        return "«" + key + "." + stat.getKey() + "» del Pokémon " + (i + 1) + " tiene que estar entre 0 y " + cap;
                    }
                    total += v;
                }
                if (key.equals("evs") && total > 510) {
                    return "los EV del Pokémon " + (i + 1) + " suman " + total + " (máximo 510)";
                }
            }
            if (mon.has("moveset") && mon.getAsJsonArray("moveset").size() > 4) {
                return "el Pokémon " + (i + 1) + " tiene más de 4 movimientos";
            }
        }
        return null;
    }

    private static LeagueService.Trainer trainer(String id) {
        return ROSTER.stream().filter(t -> t.id().equals(id)).findFirst().orElse(null);
    }

    private static com.chicoestudioso.caricraft.config.CaricraftConfig.LeagueConfig config(CaricraftServer mod) {
        var config = mod.core().config().cobbleverse.league;
        return config == null ? new com.chicoestudioso.caricraft.config.CaricraftConfig.LeagueConfig() : config;
    }

    private static boolean champions(CaricraftServer mod, ServerPlayer player) {
        var config = mod.core().config().cobbleverse.league;
        if (config == null) {
            config = new com.chicoestudioso.caricraft.config.CaricraftConfig.LeagueConfig();
        }
        return RctBridge.regionsChampion(player, config.championSeries, config.championTrainers);
    }

    // ------------------------------------------------------------------ retos

    public static ActionResult challenge(CaricraftServer mod, ServerPlayer player, String trainerId) {
        if (!enabled(mod)) {
            return ActionResult.fail("league_disabled");
        }
        PlayerProfile profile = mod.core().state().profiles().get(player.getUUID());
        long day = mod.core().day();
        long week = mod.core().week();
        LeagueService.Trainer trainer = trainer(trainerId);
        Tier tier = LeagueService.tier(profile);
        ActionResult check = LeagueService.canChallenge(profile, trainer, LeagueService.weekly(ROSTER, tier, week), day, week,
                RctBridge.levelCap(player).orElse(0), champions(mod, player));
        if (!check.success()) {
            return check;
        }
        String error = LeagueCompat.backend().start(player, trainerId, tier.maxLevel(), LeagueService.MIN_TEAM);
        if (!error.isEmpty()) {
            return ActionResult.fail(error, LeagueService.MIN_TEAM, tier.maxLevel());
        }
        TRAINING.remove(player.getUUID());
        LeagueService.recordBattle(profile, day);
        mod.markDirty();
        return ActionResult.ok("league_started", trainer.name());
    }

    /** Zona de entrenamiento: combate sin clasificación contra un entrenador de tu categoría (cualquiera, cuando quieras). */
    public static ActionResult train(CaricraftServer mod, ServerPlayer player, String trainerId) {
        if (!enabled(mod) || !config(mod).training) {
            return ActionResult.fail("league_disabled");
        }
        PlayerProfile profile = mod.core().state().profiles().get(player.getUUID());
        LeagueService.Trainer trainer = trainer(trainerId);
        ActionResult check = LeagueService.canTrain(profile, trainer, RctBridge.levelCap(player).orElse(0), champions(mod, player));
        if (!check.success()) {
            return check;
        }
        Tier tier = trainer.tier();
        String error = LeagueCompat.backend().start(player, trainerId, tier.maxLevel(), LeagueService.MIN_TEAM);
        if (!error.isEmpty()) {
            return ActionResult.fail(error, LeagueService.MIN_TEAM, tier.maxLevel());
        }
        TRAINING.put(player.getUUID(), trainerId);
        return ActionResult.ok("league_training_started", trainer.name());
    }

    /** Paga una bolsa: Carins al monedero del grupo y CobbleDollars al jugador (o pendientes si no se puede ahora). */
    private static void pay(CaricraftServer mod, PlayerProfile profile, ServerPlayer player, LeagueService.Reward reward, String reason,
                            String detail) {
        Party party = mod.core().partyOf(profile.uuid());
        if (party != null && reward.carins() > 0) {
            mod.core().economy().credit(party.wallet(), reward.carins(), reason, detail, null);
        }
        if (reward.dollars() > 0 && (player == null || !CobbleDollarsBridge.add(player, reward.dollars()))) {
            profile.setLeaguePendingDollars(profile.leaguePendingDollars() + reward.dollars());
        }
    }

    private static void onResult(LeagueBackend.Result result) {
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null) {
            return;
        }
        PlayerProfile profile = mod.core().state().profiles().get(result.player());
        LeagueService.Trainer trainer = trainer(result.trainerId());
        if (profile == null || trainer == null) {
            return;
        }
        ServerPlayer player = mod.server().getPlayerList().getPlayer(result.player());
        Party party = mod.core().partyOf(result.player());
        if (trainer.id().equals(TRAINING.remove(result.player()))) {
            LeagueService.Reward purse = LeagueService.recordTraining(profile, trainer, result.won(), result.forced(), mod.core().day(),
                    config(mod).trainingPaidPerDay).times(config(mod).trainingRewardMultiplier);
            pay(mod, profile, player, purse, "league_training", trainer.id());
            if (party != null && !result.forced()) {
                party.incrementStat("league_training", 1);
            }
            if (player != null && !result.forced()) {
                String key = purse.empty() ? "caricraft.notify.league_training_practice"
                        : result.won() ? "caricraft.notify.league_training_won" : "caricraft.notify.league_training_lost";
                mod.notify(player, result.won(), key, List.of(trainer.name(), String.valueOf(purse.carins()), String.valueOf(purse.dollars())));
            }
            mod.markDirty();
            return;
        }
        LeagueService.Reward first = LeagueService.recordResult(profile, trainer, result.won(), result.survivors(), mod.core().week());
        LeagueService.Reward purse = result.forced() ? LeagueService.Reward.NONE
                : LeagueService.battlePurse(trainer.tier(), result.won()).times(config(mod).battlePurseMultiplier);
        LeagueService.Reward reward = first.plus(purse);
        pay(mod, profile, player, reward, first.empty() ? "league_battle" : "league_win", trainer.id());
        if (!first.empty() && party != null) {
            party.incrementStat("league_wins", 1);
        }
        if (player != null && !result.forced()) {
            String key = !result.won() ? "caricraft.notify.league_lost" : first.empty() ? "caricraft.notify.league_won_again"
                    : "caricraft.notify.league_won";
            mod.notify(player, result.won(), key, List.of(trainer.name(), String.valueOf(reward.carins()), String.valueOf(reward.dollars()),
                    String.valueOf(profile.leaguePoints())));
        }
        mod.markDirty();
    }

    // ------------------------------------------------------------------ cierre de la semana

    /** Cierra ya las semanas pasadas (comando de administración). */
    public static void closeWeeksNow(CaricraftServer mod) {
        closeWeeks(mod);
    }

    /** Cierra las semanas pasadas de quien puntuó: premios del top 4 y ascenso del primero de cada categoría. */
    static void closeWeeks(CaricraftServer mod) {
        long week = mod.core().week();
        Map<String, List<PlayerProfile>> groups = new HashMap<>();
        for (PlayerProfile p : mod.core().state().profiles().values()) {
            if (p.leagueWeek() != Long.MIN_VALUE && p.leagueWeek() < week && p.leagueClosed() != p.leagueWeek() && p.leaguePoints() > 0) {
                groups.computeIfAbsent(p.leagueWeek() + "|" + p.leagueTier(), k -> new ArrayList<>()).add(p);
            }
        }
        for (List<PlayerProfile> group : groups.values()) {
            PlayerProfile first = group.get(0);
            Tier tier = LeagueService.tier(first);
            Map<UUID, PlayerProfile> byId = new HashMap<>();
            group.forEach(p -> byId.put(p.uuid(), p));
            List<LeagueService.Standing> standings = LeagueService.standings(byId, tier, first.leagueWeek());
            for (int i = 0; i < standings.size(); i++) {
                PlayerProfile p = byId.get(UUID.fromString(standings.get(i).player()));
                Tier promoted = LeagueService.closeWeek(p, i + 1);
                Party party = mod.core().partyOf(p.uuid());
                if (party != null && i < LeagueService.PRIZED_PLACES) {
                    party.incrementStat("league_podiums", 1);
                }
                if (party != null && promoted != null) {
                    party.incrementStat("league_promotions", 1);
                }
                ServerPlayer online = mod.server().getPlayerList().getPlayer(p.uuid());
                if (online != null) {
                    mod.notify(online, true, promoted != null ? "caricraft.notify.league_promoted" : "caricraft.notify.league_week_closed",
                            List.of(String.valueOf(i + 1), "caricraft.league.tier." + (promoted != null ? promoted.id() : tier.id())));
                }
            }
        }
        if (!groups.isEmpty()) {
            mod.markDirty();
        }
    }

    // ------------------------------------------------------------------ premios

    public static ActionResult claim(CaricraftServer mod, ServerPlayer player) {
        PlayerProfile profile = mod.core().state().profiles().get(player.getUUID());
        LeagueService.Reward reward = LeagueService.takePending(profile);
        if (reward.empty()) {
            return ActionResult.fail("league_nothing_to_claim");
        }
        Party party = mod.core().partyOf(player.getUUID());
        if (reward.carins() > 0 && party != null
                && mod.core().economy().credit(party.wallet(), reward.carins(), "league_week", "", null) != EconomyService.Result.OK) {
            LeagueService.addPending(profile, reward);
            return ActionResult.fail("invalid_amount");
        }
        if (reward.dollars() > 0 && !CobbleDollarsBridge.add(player, reward.dollars())) {
            profile.setLeaguePendingDollars(profile.leaguePendingDollars() + reward.dollars());
        }
        for (String item : reward.items()) {
            String[] parts = item.split("\\*");
            PhoneActionHandler.giveItemTo(player, parts[0], parts.length > 1 ? Integer.parseInt(parts[1]) : 1);
        }
        mod.markDirty();
        int items = reward.items().stream().mapToInt(i -> {
            String[] parts = i.split("\\*");
            try {
                return parts.length > 1 ? Integer.parseInt(parts[1]) : 1;
            } catch (NumberFormatException e) {
                return 1;
            }
        }).sum();
        return ActionResult.ok("league_claimed", reward.carins(), reward.dollars(), items);
    }

    // ------------------------------------------------------------------ vista

    private static PhoneSnapshot.LeagueRewardView reward(LeagueService.Reward r) {
        return new PhoneSnapshot.LeagueRewardView(r.carins(), r.dollars(), r.items());
    }

    static PhoneSnapshot.LeagueView view(CaricraftServer mod, ServerPlayer player, PlayerProfile profile) {
        if (!enabled(mod)) {
            return null;
        }
        long week = mod.core().week();
        long day = mod.core().day();
        LeagueService.rollWeek(profile, week);
        Tier tier = LeagueService.tier(profile);
        int cap = RctBridge.levelCap(player).orElse(0);
        boolean champions = champions(mod, player);
        ActionResult lock = LeagueService.locked(tier, cap, champions);
        List<PhoneSnapshot.LeagueTrainerView> trainers = new ArrayList<>();
        for (LeagueService.Trainer t : LeagueService.weekly(ROSTER, tier, week)) {
            trainers.add(new PhoneSnapshot.LeagueTrainerView(t.id(), t.character(), t.name(), TEAMS.getOrDefault(t.id(), List.of()),
                    profile.leagueBeaten().contains(t.id())));
        }
        List<LeagueService.Standing> standings = LeagueService.standings(mod.core().state().profiles(), tier, week);
        List<PhoneSnapshot.LeagueStandingView> top = new ArrayList<>();
        int mine = 0;
        for (int i = 0; i < standings.size(); i++) {
            LeagueService.Standing s = standings.get(i);
            if (s.player().equals(player.getUUID().toString())) {
                mine = i + 1;
            }
            if (i < 10) {
                top.add(new PhoneSnapshot.LeagueStandingView(i + 1, s.name(), s.points(), s.wins(), s.player().equals(player.getUUID().toString())));
            }
        }
        List<PhoneSnapshot.LeagueMonView> team = LeagueCompat.backend().team(player, tier.maxLevel()).stream()
                .map(m -> new PhoneSnapshot.LeagueMonView(m.species(), m.level(), m.battleLevel(), m.stageMinLevel(), m.eligible())).toList();
        List<PhoneSnapshot.LeagueTierView> table = new ArrayList<>();
        for (Tier t : Tier.values()) {
            List<PhoneSnapshot.LeagueRewardView> podium = new ArrayList<>();
            for (int i = 1; i <= LeagueService.PRIZED_PLACES; i++) {
                podium.add(reward(LeagueService.podiumReward(t, i)));
            }
            table.add(new PhoneSnapshot.LeagueTierView(t.id(), t.maxLevel(), reward(LeagueService.winReward(t)), podium,
                    reward(LeagueService.promotionReward(t))));
        }
        var config = config(mod);
        List<PhoneSnapshot.LeagueTrainerView> training = new ArrayList<>();
        if (config.training) {
            for (LeagueService.Trainer t : LeagueService.trainingRoster(ROSTER, tier)) {
                training.add(new PhoneSnapshot.LeagueTrainerView(t.id(), t.character(), t.name(), TEAMS.getOrDefault(t.id(), List.of()),
                        profile.leagueBeaten().contains(t.id())));
            }
        }
        double purse = config.battlePurseMultiplier;
        double train = config.trainingRewardMultiplier;
        return new PhoneSnapshot.LeagueView(tier.id(), tier.maxLevel(), lock == null ? "" : lock.key(), lock == null ? List.of() : lock.args(),
                cap, champions, trainers, top, mine, profile.leaguePoints(), Math.max(0, LeagueService.DAILY_BATTLES - LeagueService.battlesToday(profile, day)),
                LeagueService.MIN_TEAM, team, reward(new LeagueService.Reward(profile.leaguePending(), profile.leaguePendingDollars(),
                List.copyOf(profile.leaguePendingItems()))), profile.leagueLastRank(), profile.leagueTotalWins(), table,
                reward(LeagueService.battlePurse(tier, true).times(purse)), reward(LeagueService.battlePurse(tier, false).times(purse)),
                config.training, training, LeagueService.trainingPaidLeft(profile, day, config.trainingPaidPerDay), config.trainingPaidPerDay,
                reward(LeagueService.trainingPurse(tier, true).times(train)), reward(LeagueService.trainingPurse(tier, false).times(train)));
    }
}
