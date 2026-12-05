package com.chicoestudioso.caricraft.integration.rct;

import com.chicoestudioso.caricraft.CaricraftMod;
import com.chicoestudioso.caricraft.server.cobbleverse.LeagueBackend;
import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.api.pokemon.evolution.Evolution;
import com.cobblemon.mod.common.api.pokemon.evolution.PreEvolution;
import com.cobblemon.mod.common.api.pokemon.requirement.Requirement;
import com.cobblemon.mod.common.api.storage.party.PlayerPartyStore;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import com.cobblemon.mod.common.pokemon.FormData;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.pokemon.Species;
import com.cobblemon.mod.common.pokemon.requirements.LevelRequirement;
import com.gitlab.srcmc.rctapi.api.RCTApi;
import com.gitlab.srcmc.rctapi.api.ai.config.StrongBattleAIConfig;
import com.gitlab.srcmc.rctapi.api.battle.BattleFormat;
import com.gitlab.srcmc.rctapi.api.battle.BattleRules;
import com.gitlab.srcmc.rctapi.api.battle.BattleState;
import com.gitlab.srcmc.rctapi.api.events.Events;
import com.gitlab.srcmc.rctapi.api.models.TrainerModel;
import com.gitlab.srcmc.rctapi.api.trainer.Trainer;
import com.gitlab.srcmc.rctapi.api.trainer.TrainerNPC;
import com.gitlab.srcmc.rctapi.api.trainer.TrainerPlayer;
import com.google.gson.Gson;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Combates de la Mini Liga con rctapi (Radical Cobblemon Trainers API, LGPL-3; no se incluye, solo se usa si está). Usa una
 * instancia propia de rctapi ({@code caricraft}): sus entrenadores y combates no se mezclan con los de RCT, así que no cuentan
 * para la progresión de COBBLEVERSE. El jugador combate con copias de su equipo bajadas al nivel máximo de la categoría (solo
 * las que pueden existir a ese nivel por su etapa evolutiva), así que sus Pokémon reales no ganan experiencia ni cambian.
 *
 * <p>Al acabar se recogen las copias que sigan fuera: no están en el equipo real, así que el jugador no podría recogerlas
 * con la R y se quedarían siguiéndole como un Pokémon duplicado.</p>
 */
final class LeagueBattles implements LeagueBackend {
    private static final String INSTANCE = "caricraft";
    private static final String PREFIX = "caricraft_league_";

    private record Pending(UUID player, String trainerId, String trainerKey, Entity rival, long startedAt, List<Pokemon> copies) {
    }

    /** Etiqueta del marcador invisible al que se une el rival durante el combate. */
    private static final String RIVAL_TAG = "caricraft_league_rival";
    /** Marcadores de combates en curso; cualquier otro con la etiqueta es un resto (p. ej. tras un cierre brusco). */
    private final java.util.Set<UUID> rivals = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private boolean cleanerRegistered;

    private RCTApi api;
    private MinecraftServer server;
    private final Map<String, TrainerNPC> npcs = new HashMap<>();
    /** Combates en curso. El fin de combate puede llegar desde otro hilo. */
    private final Map<UUID, Pending> pending = new java.util.concurrent.ConcurrentHashMap<>();
    /** Revisión de combates huérfanos cada 5 s. */
    private static final int WATCHDOG_TICKS = 100;
    private static final long WATCHDOG_GRACE_MS = 10_000;
    private int watchdogTicks;
    private final java.util.Set<UUID> orphans = new java.util.HashSet<>();
    /** Copias de combate ya recogidas con animación y cuándo; si a los 3 s siguen fuera, se recogen sin animación. */
    private static final long LEFTOVER_GRACE_MS = 3_000;
    private final Map<Pokemon, Long> leftovers = new java.util.concurrent.ConcurrentHashMap<>();
    private final List<Consumer<Result>> listeners = new CopyOnWriteArrayList<>();

    @Override
    public java.util.Set<String> init(MinecraftServer server, Map<String, com.google.gson.JsonObject> trainers, List<String> problems) {
        this.server = server;
        if (api == null) {
            RCTApi existing = RCTApi.getInstance(INSTANCE);
            api = existing != null ? existing : RCTApi.initInstance(INSTANCE);
            api.getEventContext().register(Events.BATTLE_ENDED, event -> ended(event.getValue()));
        }
        api.getTrainerRegistry().init(server);
        if (!cleanerRegistered) {
            cleanerRegistered = true;
            ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
                // Restos de versiones antiguas (antes el marcador se guardaba con el chunk).
                if (entity.getTags().contains(RIVAL_TAG) && !rivals.contains(entity.getUUID())) {
                    level.getServer().execute(entity::discard);
                }
            });
            net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(s -> {
                if (++watchdogTicks >= WATCHDOG_TICKS) {
                    watchdogTicks = 0;
                    watchdog();
                }
            });
            net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPING.register(s -> {
                pending.values().forEach(p -> {
                    removeRival(p.rival());
                    p.copies().forEach(LeagueBattles::forceRecall);
                });
                pending.clear();
                leftovers.keySet().forEach(LeagueBattles::forceRecall);
                leftovers.clear();
            });
        }
        try {
            StrongBattleAIConfig.register(); // IA «cbl» de rctapi: registro global, una sola vez
        } catch (IllegalArgumentException alreadyRegistered) {
            // RCT (rctmod) o una recarga anterior ya la registraron.
        }
        Gson gson = api.gsonBuilder().create();
        npcs.keySet().forEach(id -> api.getTrainerRegistry().unregisterById(PREFIX + id));
        npcs.clear();
        for (Map.Entry<String, com.google.gson.JsonObject> entry : trainers.entrySet()) {
            String id = entry.getKey();
            try {
                String fault = prepareTeam(id, entry.getValue());
                if (fault != null) {
                    problems.add(id + ": " + fault);
                    continue;
                }
                TrainerModel model = gson.fromJson(entry.getValue(), TrainerModel.class);
                api.getTrainerRegistry().unregisterById(PREFIX + id);
                TrainerNPC npc = api.getTrainerRegistry().registerNPC(PREFIX + id, model);
                fault = checkStages(npc);
                if (fault != null) {
                    api.getTrainerRegistry().unregisterById(PREFIX + id);
                    problems.add(id + ": " + fault);
                    continue;
                }
                npcs.put(id, npc);
            } catch (Exception e) {
                // rctapi junta aquí los fallos del modelo: movimiento, habilidad, naturaleza u objeto que no existe…
                problems.add(id + ": " + String.valueOf(e.getMessage()).replace('\n', ' '));
                CaricraftMod.LOGGER.error("Mini Liga: no se pudo cargar el entrenador {}", id, e);
            }
        }
        return new java.util.LinkedHashSet<>(npcs.keySet());
    }

    /**
     * Revisa y completa el equipo antes de dárselo a rctapi: que cada especie exista y que el sexo sea posible (si falta, se
     * elige uno válido para la especie, siempre el mismo para ese entrenador). Devuelve el fallo o {@code null}.
     */
    private static String prepareTeam(String trainerId, com.google.gson.JsonObject model) {
        com.google.gson.JsonArray team = model.getAsJsonArray("team");
        for (int i = 0; i < team.size(); i++) {
            com.google.gson.JsonObject mon = team.get(i).getAsJsonObject();
            String name = mon.has("species") ? mon.get("species").getAsString() : "";
            String path = name.contains(":") ? name.substring(name.indexOf(':') + 1) : name;
            Species species = PokemonSpecies.getByName(path.toLowerCase(Locale.ROOT));
            if (species == null) {
                return "la especie «" + name + "» no existe en Cobblemon (Pokémon " + (i + 1) + ")";
            }
            float male = species.getMaleRatio();
            String gender = mon.has("gender") ? mon.get("gender").getAsString().toUpperCase(Locale.ROOT) : "";
            boolean valid = switch (gender) {
                case "MALE" -> male > 0;
                case "FEMALE" -> male >= 0 && male < 1;
                case "GENDERLESS" -> male < 0;
                default -> false;
            };
            if (!valid) {
                if (!gender.isEmpty()) {
                    CaricraftMod.LOGGER.warn("Mini Liga: {} lleva {} con sexo {}, que esa especie no puede tener; se corrige.",
                            trainerId, name, gender);
                }
                double roll = Math.floorMod((trainerId + "#" + i).hashCode(), 1000) / 1000.0;
                gender = male < 0 ? "GENDERLESS" : roll < male ? "MALE" : "FEMALE";
            }
            mon.addProperty("gender", gender);
        }
        return null;
    }

    /** Que cada Pokémon pueda existir a su nivel por su etapa evolutiva (la misma regla que para el jugador). */
    private static String checkStages(TrainerNPC npc) {
        Pokemon[] team = npc.getTeam();
        for (int i = 0; i < team.length; i++) {
            Pokemon pokemon = team[i];
            int min = stageMinLevel(pokemon);
            if (min > pokemon.getLevel()) {
                return pokemon.getSpecies().getName() + " (Pokémon " + (i + 1) + ") no puede existir al nivel " + pokemon.getLevel()
                        + ": su etapa pide nivel " + min + " o más";
            }
        }
        return null;
    }

    /** Nivel mínimo al que puede existir la etapa: el mayor requisito de nivel de su cadena de evolución (1 si no hay). */
    static int stageMinLevel(Pokemon pokemon) {
        int level = 1;
        String current = pokemon.getSpecies().getResourceIdentifier().getPath();
        FormData form = pokemon.getForm();
        PreEvolution pre = form.getPreEvolution();
        for (int guard = 0; pre != null && guard < 6; guard++) {
            int need = 0;
            for (Evolution evolution : pre.getForm().getEvolutions()) {
                String result = String.valueOf(evolution.getResult().getSpecies()).toLowerCase(Locale.ROOT);
                if (result.equals(current) || result.endsWith(":" + current)) {
                    for (Requirement requirement : evolution.getRequirements()) {
                        if (requirement instanceof LevelRequirement lr) {
                            need = Math.max(need, lr.getMinLevel());
                        }
                    }
                }
            }
            level = Math.max(level, need);
            current = pre.getSpecies().getResourceIdentifier().getPath();
            pre = pre.getForm().getPreEvolution();
        }
        return level;
    }

    @Override
    public List<LeagueMon> team(ServerPlayer player, int maxLevel) {
        List<LeagueMon> out = new ArrayList<>();
        for (Pokemon pokemon : Cobblemon.INSTANCE.getStorage().getParty(player)) {
            if (pokemon == null) {
                continue;
            }
            int min = stageMinLevel(pokemon);
            out.add(new LeagueMon(pokemon.getSpecies().getResourceIdentifier().toString(), pokemon.getLevel(),
                    Math.min(pokemon.getLevel(), maxLevel), min, min <= maxLevel));
        }
        return out;
    }

    @Override
    public boolean inBattle(ServerPlayer player) {
        return BattleRegistry.getBattleByParticipatingPlayer(player) != null;
    }

    @Override
    public String start(ServerPlayer player, String trainerId, int maxLevel, int minTeam) {
        TrainerNPC npc = npcs.get(trainerId);
        if (npc == null) {
            return "league_unknown";
        }
        if (inBattle(player)) {
            return "league_in_battle";
        }
        // Copias de combate: bajadas al máximo, curadas y en un equipo aparte con el jugador como dueño.
        PlayerPartyStore copies = new PlayerPartyStore(player.getUUID());
        List<Pokemon> team = new ArrayList<>();
        for (Pokemon pokemon : Cobblemon.INSTANCE.getStorage().getParty(player)) {
            if (pokemon == null || team.size() >= 6 || stageMinLevel(pokemon) > maxLevel) {
                continue;
            }
            Pokemon copy = pokemon.clone(true, player.registryAccess());
            if (copy.getLevel() > maxLevel) {
                copy.setLevel(maxLevel);
            }
            copy.heal();
            copies.add(copy);
            team.add(copy);
        }
        if (team.size() < minTeam) {
            return "league_team_small";
        }
        Pokemon[] array = team.toArray(new Pokemon[0]);
        TrainerPlayer trainer = new TrainerPlayer(player) {
            @Override
            public Pokemon[] getTeam() {
                return array;
            }
        };
        String key = player.getUUID().toString();
        api.getTrainerRegistry().unregisterById(key);
        api.getTrainerRegistry().registerPlayer(key, trainer);
        BattleRules rules = new BattleRules.Builder().withMaxItemUses(0).withHealPlayers(false).withAdjustPlayerLevels(false)
                .withAdjustNPCLevels(false).build();
        // rctapi exige que el rival esté unido a una entidad viva y cargada (no vale la «dummy»): un marcador invisible
        // delante del jugador, de donde salen sus Pokémon, que se quita al acabar.
        ArmorStand rival = spawnRival(player, npc.getName().getComponent().getString());
        npc.setEntity(rival);
        UUID battle;
        try {
            battle = api.getBattleManager().startBattle(List.<Trainer>of(trainer), List.<Trainer>of(npc), BattleFormat.GEN_9_SINGLES, rules);
        } catch (RuntimeException e) {
            CaricraftMod.LOGGER.error("Mini Liga: no se pudo empezar el combate contra {}", trainerId, e);
            battle = null;
        }
        if (battle == null) {
            api.getTrainerRegistry().unregisterById(key);
            removeRival(rival);
            return "league_battle_failed";
        }
        pending.put(battle, new Pending(player.getUUID(), trainerId, key, rival, System.currentTimeMillis(), List.copyOf(team)));
        return "";
    }

    /**
     * Marcador invisible, sin hitbox, sin gravedad e invulnerable delante del jugador, mirándole. No se guarda nunca con el
     * chunk (si el servidor se cierra a mitad de combate no queda nada) y se coloca en el primer hueco libre a 4, 3 o 2
     * bloques para que sus Pokémon no salgan dentro de una pared.
     */
    private ArmorStand spawnRival(ServerPlayer player, String name) {
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        flat = flat.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : flat.normalize();
        double x = player.getX() + flat.x * 1.5;
        double z = player.getZ() + flat.z * 1.5;
        for (int distance = 4; distance >= 2; distance--) {
            double cx = player.getX() + flat.x * distance;
            double cz = player.getZ() + flat.z * distance;
            net.minecraft.core.BlockPos feet = net.minecraft.core.BlockPos.containing(cx, player.getY(), cz);
            if (level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                    && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()) {
                x = cx;
                z = cz;
                break;
            }
        }
        ArmorStand stand = new ArmorStand(EntityType.ARMOR_STAND, level) {
            @Override
            public boolean shouldBeSaved() {
                return false;
            }
        };
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("Marker", true);
        tag.putBoolean("Invisible", true);
        tag.putBoolean("NoBasePlate", true);
        stand.readAdditionalSaveData(tag);
        stand.setNoGravity(true);
        stand.setInvulnerable(true);
        stand.setSilent(true);
        stand.setCustomName(net.minecraft.network.chat.Component.literal(name));
        stand.addTag(RIVAL_TAG);
        float yaw = (float) (Math.toDegrees(Math.atan2(-flat.x, flat.z)) + 180);
        stand.moveTo(x, player.getY(), z, yaw, 0);
        rivals.add(stand.getUUID());
        level.addFreshEntity(stand);
        return stand;
    }

    private void removeRival(Entity rival) {
        if (rival != null) {
            rivals.remove(rival.getUUID());
            rival.discard();
        }
    }

    /**
     * Recoge con animación las copias de combate que sigan fuera (el último Pokémon que combatió se queda en el campo al
     * acabar). Se apuntan para que {@link #sweepLeftovers()} las recoja del todo si la animación no llega a hacerlo.
     */
    private void recallCopies(List<Pokemon> copies) {
        long now = System.currentTimeMillis();
        for (Pokemon copy : copies) {
            try {
                if (copy.getEntity() != null) {
                    copy.tryRecallWithAnimation();
                }
            } catch (RuntimeException e) {
                CaricraftMod.LOGGER.warn("Mini Liga: no se pudo recoger la copia de {} con animación", copy.getSpecies().getName(), e);
            }
            leftovers.put(copy, now);
        }
    }

    /** Copias que siguen fuera pasado el margen: se recogen sin animación. Las que ya no están fuera se olvidan. */
    private void sweepLeftovers() {
        long now = System.currentTimeMillis();
        leftovers.entrySet().removeIf(entry -> {
            if (entry.getKey().getEntity() == null) {
                return true;
            }
            if (now - entry.getValue() < LEFTOVER_GRACE_MS) {
                return false;
            }
            forceRecall(entry.getKey());
            return true;
        });
    }

    /** Recoge la copia al momento, sin animación. */
    private static void forceRecall(Pokemon copy) {
        try {
            if (copy.getEntity() != null) {
                copy.recall();
            }
            if (copy.getEntity() != null) {
                copy.getEntity().discard();
            }
        } catch (RuntimeException e) {
            CaricraftMod.LOGGER.warn("Mini Liga: no se pudo recoger la copia de {}", copy.getSpecies().getName(), e);
        }
    }

    /**
     * Combates que Cobblemon ya no tiene (cancelados, un error de rctapi…) sin que llegara su fin: se quita el marcador y se
     * libera el entrenador. No cuenta como resultado: el jugador puede volver a intentarlo.
     */
    private void watchdog() {
        sweepLeftovers();
        long now = System.currentTimeMillis();
        orphans.retainAll(pending.keySet());
        for (Map.Entry<UUID, Pending> entry : List.copyOf(pending.entrySet())) {
            Pending p = entry.getValue();
            if (now - p.startedAt() < WATCHDOG_GRACE_MS) {
                continue;
            }
            com.cobblemon.mod.common.api.battles.model.PokemonBattle battle = BattleRegistry.getBattle(entry.getKey());
            if (battle != null && !battle.getEnded()) {
                orphans.remove(entry.getKey());
                continue;
            }
            // Dos pasadas seguidas (5 s) sin combate: el aviso de fin de rctapi puede llegar un poco después que el fin.
            if (orphans.add(entry.getKey())) {
                continue;
            }
            orphans.remove(entry.getKey());
            if (pending.remove(entry.getKey(), p)) {
                CaricraftMod.LOGGER.info("Mini Liga: combate {} contra {} terminado sin aviso; se recoge", entry.getKey(), p.trainerId());
                api.getTrainerRegistry().unregisterById(p.trainerKey());
                removeRival(p.rival());
                recallCopies(p.copies());
            }
        }
    }

    private void ended(BattleState state) {
        UUID id = state.getBattle().getBattleId();
        Pending p = pending.remove(id);
        if (p == null) {
            return;
        }
        boolean won = state.getWinners().stream().anyMatch(t -> t instanceof TrainerPlayer tp && tp.getPlayer().getUUID().equals(p.player()));
        int survivors = 0;
        for (BattleActor actor : state.getBattle().getActors()) {
            if (p.player().equals(actor.getUuid())) {
                for (BattlePokemon mon : actor.getPokemonList()) {
                    if (mon.getHealth() > 0) {
                        survivors++;
                    }
                }
            }
        }
        api.getTrainerRegistry().unregisterById(p.trainerKey());
        server.execute(() -> {
            removeRival(p.rival());
            recallCopies(p.copies());
        });
        Result result = new Result(p.player(), p.trainerId(), won && !state.isEndForced(), won ? survivors : 0, state.isEndForced());
        server.execute(() -> listeners.forEach(l -> l.accept(result)));
    }

    @Override
    public void onResult(Consumer<Result> listener) {
        listeners.add(listener);
    }
}
