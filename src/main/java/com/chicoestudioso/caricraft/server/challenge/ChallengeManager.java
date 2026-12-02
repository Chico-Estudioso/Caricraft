package com.chicoestudioso.caricraft.server.challenge;

import com.chicoestudioso.caricraft.CaricraftMod;
import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.CaricraftCore;
import com.chicoestudioso.caricraft.core.challenge.ChallengeEvent;
import com.chicoestudioso.caricraft.core.challenge.ChallengeService;
import com.chicoestudioso.caricraft.core.challenge.ChallengeTier;
import com.chicoestudioso.caricraft.core.mission.ObjectiveType;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import com.chicoestudioso.caricraft.server.ServerEvents;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Parte de servidor del Desafío Dúo: ciclo de noches, filtro de aparición, refuerzo de mobs,
 * recompensas, sueño bloqueado y convivencia con MobsBeGone (COBBLEVERSE).
 */
public final class ChallengeManager {
    /** Etiqueta de los mobs que aparecen gracias al desafío. */
    public static final String TAG = "caricraft_challenge";
    public static final String ELITE_TAG = "caricraft_elite";
    public static final String HORDE_TAG = "caricraft_horde";
    static final String LEVEL_TAG_PREFIX = "caricraft_lvl_";
    private static final int MAX_HORDE_SPAWNS_PER_TICK = 4;

    private record HordeSpawn(ServerLevel level, EntityType<?> type, double x, double y, double z) {
    }

    private static final java.util.ArrayDeque<HordeSpawn> HORDES = new java.util.ArrayDeque<>();
    private static final String MOBSBEGONE_CLASS = "moe.okaeri.mobsbegone.MobsBeGone";
    private static final String MOBSBEGONE_FILE = "mobsbegone-blacklist.json";

    private static volatile Set<EntityType<?>> types = Set.of();
    private static volatile List<String> blockedByModpack = List.of();
    private static long ticks;

    private ChallengeManager() {
    }

    // ------------------------------------------------------------------ arranque

    /** Resuelve la lista de mobs y comprueba si MobsBeGone los sigue bloqueando. */
    public static void onServerStarted(CaricraftServer mod) {
        CaricraftConfig.ChallengeConfig config = mod.core().config().challenge;
        Set<EntityType<?>> resolved = new LinkedHashSet<>();
        for (String id : config.mobs) {
            ResourceLocation rl = ResourceLocation.tryParse(id);
            if (rl != null && BuiltInRegistries.ENTITY_TYPE.containsKey(rl)) {
                resolved.add(BuiltInRegistries.ENTITY_TYPE.get(rl));
            } else {
                CaricraftMod.LOGGER.warn("Mob de desafío desconocido en la configuración: {}", id);
            }
        }
        types = Set.copyOf(resolved);
        blockedByModpack = detectBlocked(types);
        if (config.enabled && !blockedByModpack.isEmpty()) {
            CaricraftMod.LOGGER.warn("MobsBeGone sigue bloqueando {} mobs del Desafío Dúo ({}). Usa '/caricraft desafio preparar' y reinicia.",
                    blockedByModpack.size(), String.join(", ", blockedByModpack));
        }
    }

    private static List<String> detectBlocked(Set<EntityType<?>> candidates) {
        if (!FabricLoader.getInstance().isModLoaded("mobsbegone")) {
            return List.of();
        }
        try {
            Method check = Class.forName(MOBSBEGONE_CLASS).getMethod("isEntityBlacklisted", EntityType.class);
            List<String> blocked = new ArrayList<>();
            for (EntityType<?> type : candidates) {
                if (Boolean.TRUE.equals(check.invoke(null, type))) {
                    blocked.add(EntityType.getKey(type).toString());
                }
            }
            return List.copyOf(blocked);
        } catch (ReflectiveOperationException | RuntimeException e) {
            CaricraftMod.LOGGER.warn("No se pudo consultar MobsBeGone; se asume que no bloquea nada.", e);
            return List.of();
        }
    }

    public static List<String> blockedByModpack() {
        return blockedByModpack;
    }

    /**
     * Quita los mobs del desafío de la lista negra de MobsBeGone (con copia de seguridad).
     * Requiere reiniciar el servidor.
     *
     * @return número de entradas quitadas, o -1 si el archivo no existe
     */
    public static int prepareMobsBeGone(CaricraftConfig.ChallengeConfig config) throws IOException {
        Path file = FabricLoader.getInstance().getConfigDir().resolve(MOBSBEGONE_FILE);
        if (!Files.exists(file)) {
            return -1;
        }
        JsonArray original;
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            original = JsonParser.parseReader(reader).getAsJsonArray();
        }
        Set<String> remove = new HashSet<>(config.mobs);
        JsonArray kept = new JsonArray();
        int removed = 0;
        for (JsonElement element : original) {
            if (element.isJsonPrimitive() && remove.contains(element.getAsString())) {
                removed++;
            } else {
                kept.add(element);
            }
        }
        if (removed > 0) {
            Files.copy(file, file.resolveSibling(MOBSBEGONE_FILE + ".caricraft.bak"), StandardCopyOption.REPLACE_EXISTING);
            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                gson.toJson(kept, writer);
            }
        }
        return removed;
    }

    // ------------------------------------------------------------------ ciclo

    /**
     * Usa un pase para saltar la próxima noche obligatoria. Los asedios a la aldea no se pueden saltar. Avisa al
     * compañero del dúo.
     */
    public static com.chicoestudioso.caricraft.core.ActionResult skip(CaricraftServer mod, net.minecraft.server.level.ServerPlayer player) {
        Party party = mod.core().partyOf(player.getUUID());
        if (party == null) {
            return com.chicoestudioso.caricraft.core.ActionResult.fail("no_profile");
        }
        boolean raidNext = party.company().town().defense.raidNext && party.company().town().inaugurated();
        var result = mod.core().challenge().skipNight(party, day(mod.server()), raidNext);
        if (result.success()) {
            for (java.util.UUID member : party.members()) {
                net.minecraft.server.level.ServerPlayer online = mod.server().getPlayerList().getPlayer(member);
                if (online != null && !online.getUUID().equals(player.getUUID())) {
                    mod.notify(online, true, "caricraft.notify.challenge_skipped", java.util.List.of(player.getGameProfile().getName()));
                }
            }
            mod.markDirty();
        }
        return result;
    }

    public static long day(MinecraftServer server) {
        return ChallengeService.dayIndex(server.overworld().getDayTime());
    }

    public static boolean night(MinecraftServer server) {
        return ChallengeService.isNight(server.overworld().getDayTime());
    }

    /** Cada cuántos ticks se barren los mobs del desafío que ya no deberían estar (10 s). */
    private static final int SWEEP_TICKS = 200;

    /** Llamado cada tick: hordas pendientes y, una vez por segundo, el ciclo de noches. */
    public static void tick(MinecraftServer server, CaricraftServer mod) {
        spawnHordes();
        if (++ticks % SWEEP_TICKS == 0) {
            sweep(server);
        }
        if (ticks % 20 != 0) {
            return;
        }
        CaricraftCore core = mod.core();
        long day = day(server);
        boolean night = night(server);
        java.util.Map<UUID, Party> online = new java.util.LinkedHashMap<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Party party = core.partyOf(player.getUUID());
            if (party == null || online.putIfAbsent(party.id(), party) != null) {
                continue;
            }
            ChallengeEvent event = core.challenge().update(party, day, night);
            // Papelera: el periodo de ventas se reinicia con cada noche de desafío (o cada pocos días sin desafío).
            core.trash().tick(party, day, core.challenge().enabled());
            if (event != null) {
                if (event.kind() == ChallengeEvent.Kind.STARTED) {
                    core.trash().resetPeriod(party, day);
                }
                mod.markDirty();
                announce(mod, party, event);
            }
        }
        ChallengeSquads.tick(mod, online, server.overworld().getDayTime(), day);
        ChallengeChests.tick(mod, online);
        ChallengeBossBars.update(mod, online, server.overworld().getDayTime(), day);
        ChallengeBosses.tick(mod, online, server.overworld().getDayTime(), day);
        com.chicoestudioso.caricraft.server.company.VillageDefense.tick(mod, online, day, night);
    }

    private static void announce(CaricraftServer mod, Party party, ChallengeEvent event) {
        List<ServerPlayer> online = onlineMembers(mod, party);
        switch (event.kind()) {
            case STARTED -> {
                com.chicoestudioso.caricraft.server.company.VillageDefense.onNightStart(mod, party, day(mod.server()), online);
                for (ServerPlayer player : online) {
                    mod.notify(player, false, event.forced() ? "caricraft.notify.challenge_forced" : "caricraft.notify.challenge_started",
                            List.of(String.valueOf(event.level())));
                    player.displayClientMessage(Component.translatable("caricraft.challenge.actionbar_start", event.level())
                            .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), true);
                    player.playNotifySound(net.minecraft.sounds.SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 0.7f, 1.0f);
                }
            }
            case SURVIVED, ENDED -> {
                com.chicoestudioso.caricraft.server.company.VillageDefense.onNightEnd(mod, party, day(mod.server()), online);
                if (event.leveledUp()) {
                    announceLevelUp(mod, party, event.level());
                }
                ChallengeSquads.endNight(mod, party);
                int removed = sweep(mod.server());
                if (removed > 0) {
                    CaricraftMod.LOGGER.debug("Fin del desafío: {} mobs retirados", removed);
                }
                for (ServerPlayer player : online) {
                    com.chicoestudioso.caricraft.integration.cobblemon.CobblemonCompat.onChallengeNightEnd(player,
                            event.kind() == ChallengeEvent.Kind.SURVIVED);
                    despawnAround(player, mod.core().config().challenge.radius);
                    askRating(mod, party, player);
                    if (event.kind() == ChallengeEvent.Kind.SURVIVED) {
                        mod.notify(player, true, "caricraft.notify.challenge_survived",
                                List.of(String.valueOf(event.kills()), String.valueOf(event.carins())));
                        player.playNotifySound(net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.0f);
                        ServerEvents.progress(player, ObjectiveType.CHALLENGE_NIGHT, Set.of("challenge"), 1);
                    } else {
                        mod.notify(player, true, "caricraft.notify.challenge_ended", List.of());
                    }
                }
            }
        }
        if (!online.isEmpty()) {
            mod.sendPartySnapshots(online.getFirst().getUUID());
        }
    }

    /** Al amanecer: «¿Qué tal la noche?» con un botón por valoración (y también en la app Desafío). */
    static void askRating(CaricraftServer mod, Party party, ServerPlayer player) {
        if (party.challenge().ratePendingDay() == com.chicoestudioso.caricraft.core.challenge.ChallengeState.NONE) {
            return;
        }
        net.minecraft.network.chat.MutableComponent line = Component.translatable("caricraft.challenge.rate_ask")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD).append(" ");
        String[][] buttons = {{"muy_facil", "GREEN"}, {"facil", "DARK_GREEN"}, {"normal", "YELLOW"}, {"dificil", "RED"},
                {"muy_dificil", "DARK_RED"}};
        for (String[] b : buttons) {
            line.append(Component.literal("[").append(Component.translatable("caricraft.challenge.rating." + b[0])).append("]")
                    .withStyle(style -> style.withColor(ChatFormatting.valueOf(b[1])).withBold(false)
                            .withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND,
                                    "/caricraft desafio valorar " + b[0]))
                            .withHoverEvent(new net.minecraft.network.chat.HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT,
                                    Component.translatable("caricraft.challenge.rate_hover." + b[0])))))
                    .append(" ");
        }
        player.sendSystemMessage(line);
    }

    /** Valoración de la última noche (desde el chat o la app). Avisa a todo el dúo. */
    public static com.chicoestudioso.caricraft.core.ActionResult rate(CaricraftServer mod, ServerPlayer player, String rating) {
        Party party = mod.core().partyOf(player.getUUID());
        if (party == null) {
            return com.chicoestudioso.caricraft.core.ActionResult.fail("invalid_request");
        }
        com.chicoestudioso.caricraft.core.ActionResult result = mod.core().challenge().rate(party, rating, player.getGameProfile().getName());
        if (result.success()) {
            mod.markDirty();
            for (ServerPlayer member : onlineMembers(mod, party)) {
                mod.notify(member, true, "caricraft.notify.challenge_rated", List.of(player.getGameProfile().getName(),
                        "caricraft.challenge.rating." + rating, String.valueOf(party.challenge().adjust())));
            }
            mod.sendPartySnapshots(player.getUUID());
        }
        return result;
    }

    /** Si el grupo ha subido de nivel desde {@code before}, lo anuncia. */
    public static void checkLevelUp(CaricraftServer mod, Party party, int before) {
        int after = mod.core().challenge().level(party);
        if (after > before) {
            announceLevelUp(mod, party, after);
        }
    }

    private static void announceLevelUp(CaricraftServer mod, Party party, int level) {
        for (ServerPlayer player : onlineMembers(mod, party)) {
            mod.notify(player, true, "caricraft.notify.challenge_level_up", List.of(String.valueOf(level)));
            player.displayClientMessage(Component.translatable("caricraft.challenge.actionbar_level_up", level)
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
            player.playNotifySound(net.minecraft.sounds.SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7f, 1.0f);
        }
    }

    private static List<ServerPlayer> onlineMembers(CaricraftServer mod, Party party) {
        List<ServerPlayer> online = new ArrayList<>();
        for (UUID member : List.copyOf(party.members())) {
            ServerPlayer player = mod.server().getPlayerList().getPlayer(member);
            if (player != null) {
                online.add(player);
            }
        }
        return online;
    }

    /** Hace desaparecer (con humo) los mobs del desafío cerca del jugador. */
    public static int despawnAround(ServerPlayer player, int radius) {
        ServerLevel level = player.serverLevel();
        AABB box = player.getBoundingBox().inflate(radius);
        List<Mob> mobs = level.getEntitiesOfClass(Mob.class, box, mob -> mob.getTags().contains(TAG));
        for (Mob mob : mobs) {
            level.sendParticles(ParticleTypes.POOF, mob.getX(), mob.getY() + 0.5, mob.getZ(), 8, 0.3, 0.4, 0.3, 0.02);
            mob.discard();
        }
        return mobs.size();
    }

    // ------------------------------------------------------------------ aparición

    /** El tipo está en la lista de mobs del desafío de la configuración. */
    static boolean isConfiguredType(EntityType<?> type) {
        return types.contains(type);
    }

    public static boolean isChallengeType(Entity entity) {
        return entity instanceof Mob && types.contains(entity.getType());
    }

    /**
     * Con qué fuerza aparece un mob del desafío: nivel (0 = impedir), categoría y si el grupo está en días de gracia.
     */
    /** @param skip probabilidad de que no aparezca (noches valoradas difíciles) */
    record Spawn(int level, ChallengeTier tier, boolean grace, double skip) {
        static final Spawn IGNORE = new Spawn(-1, ChallengeTier.OVERWORLD, false, 0);
        static final Spawn BLOCK = new Spawn(0, ChallengeTier.OVERWORLD, false, 0);
    }

    /**
     * Decide si un mob de la lista puede entrar al mundo y con qué fuerza. Si hay varios dúos en desafío cerca, manda
     * el de categoría más alta (y, a igual categoría, el de más nivel).
     */
    static Spawn spawnFor(ServerLevel level, Entity entity) {
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null || !isChallengeType(entity)) {
            return Spawn.IGNORE;
        }
        CaricraftConfig.ChallengeConfig config = mod.core().config().challenge;
        if (!config.enabled) {
            return Spawn.IGNORE;
        }
        double radiusSq = (double) config.radius * config.radius;
        ChallengeService service = mod.core().challenge();
        int wave = ChallengeService.wave(mod.server().overworld().getDayTime());
        Spawn best = Spawn.BLOCK;
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(entity) > radiusSq) {
                continue;
            }
            Party party = mod.core().partyOf(player.getUUID());
            if (party != null && party.challenge().active()) {
                Spawn candidate = new Spawn(service.effectiveLevel(party, wave), service.tier(party), service.graceDaysLeft(party) > 0,
                        service.spawnSkipChance(party));
                if (candidate.tier().ordinal() > best.tier().ordinal()
                        || (candidate.tier() == best.tier() && candidate.level() > best.level())) {
                    best = candidate;
                }
            }
        }
        if (best.level() == 0 && !config.gateMobsOutsideChallenge) {
            return Spawn.IGNORE;
        }
        return best;
    }

    /** Refuerzo de un mob del grupo {@code partyId} con su categoría (superficie si el grupo ya no existe). */
    static com.chicoestudioso.caricraft.core.challenge.ChallengeScaling scalingFor(UUID partyId, int mobLevel) {
        CaricraftServer mod = CaricraftServer.get();
        Party party = mod == null || partyId == null ? null : mod.core().state().parties().get(partyId);
        ChallengeTier tier = party == null ? ChallengeTier.OVERWORLD : mod.core().challenge().tier(party);
        return mod == null ? null : mod.core().challenge().scaling(tier, mobLevel);
    }

    /** Nivel de desafío a aplicar (&gt; 0), 0 si se debe impedir o -1 si el mob no es del desafío. */
    public static int spawnLevel(ServerLevel level, Entity entity) {
        return spawnFor(level, entity).level();
    }

    /** Lo llama el mixin de {@code ServerLevel.addFreshEntity}. Devuelve falso para impedir la aparición. */
    public static boolean onAddFreshEntity(ServerLevel level, Entity entity) {
        if (ChallengeSquads.spawning() || ChallengeChests.spawning() || ChallengeBosses.spawning()) {
            return true;
        }
        try {
            Spawn spawn = spawnFor(level, entity);
            int challengeLevel = spawn.level();
            if (challengeLevel < 0) {
                return true;
            }
            if (challengeLevel == 0) {
                return false;
            }
            // Noches valoradas difíciles: aparecen menos mobs (las hordas, escuadrones y jefes no pasan por aquí).
            if (spawn.skip() > 0 && !entity.getTags().contains(HORDE_TAG) && level.getRandom().nextDouble() < spawn.skip()) {
                return false;
            }
            if (entity.addTag(TAG)) {
                Mob mob = (Mob) entity;
                ChallengeService service = CaricraftServer.get().core().challenge();
                int mobLevel = challengeLevel;
                if (level.getRandom().nextDouble() < service.eliteChance(challengeLevel, spawn.tier())) {
                    mobLevel += 3;
                    mob.addTag(ELITE_TAG);
                    ChallengeGear.markElite(mob);
                }
                mob.addTag(LEVEL_TAG_PREFIX + mobLevel);
                ChallengeGear.apply(mob, service.scaling(spawn.tier(), mobLevel), level.getRandom());
                if (!mob.getTags().contains(HORDE_TAG)
                        && level.getRandom().nextDouble() < service.hordeChance(challengeLevel, spawn.tier(), spawn.grace())) {
                    HORDES.add(new HordeSpawn(level, mob.getType(), mob.getX(), mob.getY(), mob.getZ()));
                }
            }
            return true;
        } catch (RuntimeException e) {
            CaricraftMod.LOGGER.error("Error en el filtro del Desafío Dúo", e);
            return true;
        }
    }

    /** Crea los acompañantes de las hordas fuera del propio addFreshEntity. */
    private static void spawnHordes() {
        for (int i = 0; i < MAX_HORDE_SPAWNS_PER_TICK && !HORDES.isEmpty(); i++) {
            HordeSpawn spawn = HORDES.poll();
            try {
                Entity created = spawn.type().create(spawn.level());
                if (!(created instanceof Mob mob)) {
                    continue;
                }
                double x = spawn.x() + spawn.level().getRandom().nextInt(5) - 2;
                double z = spawn.z() + spawn.level().getRandom().nextInt(5) - 2;
                mob.moveTo(x, spawn.y(), z, spawn.level().getRandom().nextFloat() * 360f, 0f);
                mob.addTag(HORDE_TAG);
                mob.finalizeSpawn(spawn.level(), spawn.level().getCurrentDifficultyAt(mob.blockPosition()),
                        net.minecraft.world.entity.MobSpawnType.REINFORCEMENT, null);
                spawn.level().addFreshEntity(mob);
            } catch (RuntimeException e) {
                CaricraftMod.LOGGER.warn("No se pudo crear un mob de horda", e);
            }
        }
    }

    /** Nivel con el que apareció un mob del desafío (1 si no consta). */
    public static int levelOf(Entity entity) {
        for (String tag : entity.getTags()) {
            if (tag.startsWith(LEVEL_TAG_PREFIX)) {
                try {
                    return Integer.parseInt(tag.substring(LEVEL_TAG_PREFIX.length()));
                } catch (NumberFormatException ignored) {
                    return 1;
                }
            }
        }
        return 1;
    }

    /**
     * ¿Sobra este mob del desafío? Sí si es de día o si no hay nadie con el desafío activo cerca. Los guardias de un
     * escuadrón que sigue en pie se quedan.
     */
    static boolean stray(ServerLevel level, Entity entity) {
        if (!(entity instanceof Mob) || !entity.getTags().contains(TAG) || ChallengeSquads.isLiveGuard(entity)) {
            return false;
        }
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null) {
            return false;
        }
        if (!night(mod.server()) || !mod.core().config().challenge.enabled) {
            return true;
        }
        double radiusSq = (double) mod.core().config().challenge.radius * mod.core().config().challenge.radius;
        for (ServerPlayer player : level.players()) {
            Party party = mod.core().partyOf(player.getUUID());
            if (party != null && party.challenge().active() && player.distanceToSqr(entity) <= radiusSq) {
                return false;
            }
        }
        return true;
    }

    /**
     * Retira (sin muerte, sin botín y sin contar como kill) todos los mobs del desafío que sobran en cualquier
     * dimensión: al amanecer y cada 10 s. Así no ocupan el límite de entidades que comparten con Cobblemon.
     *
     * @return mobs retirados
     */
    public static int sweep(MinecraftServer server) {
        int removed = 0;
        for (ServerLevel level : server.getAllLevels()) {
            List<Entity> doomed = new ArrayList<>();
            for (Entity entity : level.getAllEntities()) {
                if (stray(level, entity)) {
                    doomed.add(entity);
                }
            }
            for (Entity entity : doomed) {
                level.sendParticles(ParticleTypes.POOF, entity.getX(), entity.getY() + 0.5, entity.getZ(), 8, 0.3, 0.4, 0.3, 0.02);
                entity.discard();
                removed++;
            }
        }
        return removed;
    }

    /** Al cargar chunks: retira mobs de desafíos pasados que quedaron guardados (p. ej. lejos al amanecer). */
    public static void onEntityLoad(Entity entity, ServerLevel level) {
        if (stray(level, entity)) {
            entity.discard();
            return;
        }
        ChallengeChests.onEntityLoad(entity);
    }

    /**
     * Quién se lleva el mérito de una muerte: el jugador que la causa o el dueño de la mascota que la causa (un
     * Pokémon sacado de Cobblemon, un lobo…). {@code null} si no fue ningún jugador.
     */
    public static ServerPlayer creditedPlayer(net.minecraft.world.damagesource.DamageSource source) {
        Entity attacker = source.getEntity();
        if (attacker instanceof ServerPlayer player) {
            return player;
        }
        if (attacker instanceof net.minecraft.world.entity.OwnableEntity pet && pet.getOwner() instanceof ServerPlayer owner) {
            return owner;
        }
        return null;
    }

    // ------------------------------------------------------------------ jugador

    /** ¿Tiene el jugador una noche de desafío en curso o a punto de empezar? */
    public static boolean challengeTonight(ServerPlayer player) {
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null) {
            return false;
        }
        Party party = mod.core().partyOf(player.getUUID());
        MinecraftServer server = mod.server();
        return party != null && mod.core().challenge().isChallengeNight(party, day(server), night(server));
    }

    /** Recompensa por derrotar un mob del desafío. */
    public static void onKill(ServerPlayer killer, Entity victim) {
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null) {
            return;
        }
        Party party = mod.core().partyOf(killer.getUUID());
        if (party == null) {
            return;
        }
        boolean elite = victim.getTags().contains(ELITE_TAG);
        dropSoul(mod, victim, elite);
        int before = mod.core().challenge().level(party);
        long reward = mod.core().challenge().onKill(party, levelOf(victim), elite);
        checkLevelUp(mod, party, before);
        if (reward > 0) {
            killer.displayClientMessage(Component.translatable(elite ? "caricraft.challenge.elite_reward" : "caricraft.challenge.kill_reward", reward)
                    .withStyle(ChatFormatting.GOLD), true);
        }
        mod.markDirty();
        mod.sendPartySnapshots(killer.getUUID()); // contador del HUD
    }

    /** Caritech: los mobs del desafío sueltan su alma (para el destilador) a veces; los élites y jefes, siempre. */
    private static void dropSoul(CaricraftServer mod, Entity victim, boolean elite) {
        if (!mod.core().config().caritech.enabled) {
            return;
        }
        com.chicoestudioso.caricraft.core.caritech.SoulType soul = com.chicoestudioso.caricraft.core.caritech.SoulType.byEntity(
                net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).toString());
        if (soul != null && (elite || victim.level().random.nextDouble() < mod.core().config().caritech.soulChance)) {
            victim.spawnAtLocation(new net.minecraft.world.item.ItemStack(com.chicoestudioso.caricraft.item.CaritechItems.SOULS.get(soul)));
        }
    }
}
