package com.chicoestudioso.caricraft.integration.cobblemon;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.challenge.ChallengeTier;
import com.chicoestudioso.caricraft.core.challenge.PokemonCombat;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import com.chicoestudioso.caricraft.server.caritech.MechCombat;
import com.chicoestudioso.caricraft.server.challenge.ChallengeBosses;
import com.chicoestudioso.caricraft.server.challenge.ChallengeManager;
import com.cobblemon.mod.common.api.pokemon.experience.SidemodExperienceSource;
import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Pokémon en las noches del Desafío Dúo: los que el jugador tiene sacados (hasta {@code maxPerPlayer}) atacan a distancia a
 * los mobs del desafío cercanos, con partículas del color de su tipo. Los mobs a los que atacan van a por ellos y les pegan
 * (Cobblemon lo pasa a PS; aquí se reduce según su defensa);
 * a 0 se debilitan y vuelven a la Poké Ball. Las kills cuentan para su entrenador y el Pokémon gana experiencia; si la
 * noche se supera, +1 de amistad para los que lucharon. Solo se carga con Cobblemon. Ver docs/CHALLENGE.md.
 */
public final class PokemonAssist {
    private static final int EVERY = 5;
    private static final SidemodExperienceSource XP = new SidemodExperienceSource("caricraft");
    private static final Map<UUID, Long> NEXT_ATTACK = new HashMap<>();
    /** Pokémon (uuid de Cobblemon) que han luchado esta noche, por jugador. */
    private static final Map<UUID, Set<UUID>> FOUGHT = new HashMap<>();
    private static int tick;

    private PokemonAssist() {
    }

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(PokemonAssist::onTick);
        MechCombat.setPokemonScaler(PokemonAssist::damageTaken);
    }

    /**
     * Golpe de un mob del desafío a un Pokémon con entrenador: Cobblemon pasa el daño de la entidad a PS en proporción, así
     * que aquí se cambia por {@code daño × multiplicador × 100 / (100 + mejor defensa)} PS, pasado a vida de la entidad.
     */
    private static float damageTaken(net.minecraft.world.entity.LivingEntity target, net.minecraft.world.damagesource.DamageSource source,
                                     float amount) {
        if (!(target instanceof PokemonEntity mon) || !(mon.getOwner() instanceof ServerPlayer)
                || !(source.getEntity() instanceof Mob mob) || !mob.getTags().contains(ChallengeManager.TAG)) {
            return amount;
        }
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null || !mod.core().config().challenge.pokemon.enabled) {
            return amount;
        }
        Pokemon pokemon = mon.getPokemon();
        int loss = PokemonCombat.damageTaken(amount, pokemon.getStat(Stats.DEFENCE), pokemon.getStat(Stats.SPECIAL_DEFENCE),
                mod.core().config().challenge.pokemon.settings());
        return (float) (loss * (double) mon.getMaxHealth() / Math.max(1, pokemon.getMaxHealth()));
    }

    private static void onTick(MinecraftServer server) {
        if (++tick % EVERY != 0) {
            return;
        }
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null || !mod.core().config().challenge.enabled) {
            return;
        }
        CaricraftConfig.PokemonFightConfig cfg = mod.core().config().challenge.pokemon;
        if (!cfg.enabled || cfg.maxPerPlayer <= 0) {
            return;
        }
        long now = server.overworld().getGameTime();
        if (tick % 1200 == 0) {
            NEXT_ATTACK.values().removeIf(t -> t < now - 2400);
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.isSpectator() || !ChallengeManager.challengeTonight(player)) {
                continue;
            }
            fight(mod, cfg, player, now);
        }
    }

    private static void fight(CaricraftServer mod, CaricraftConfig.PokemonFightConfig cfg, ServerPlayer player, long now) {
        ServerLevel level = player.serverLevel();
        List<PokemonEntity> mine = new ArrayList<>(level.getEntitiesOfClass(PokemonEntity.class, player.getBoundingBox().inflate(cfg.range + 8),
                e -> e.isAlive() && e.getOwner() == player && !e.isBattling() && !e.getPokemon().isFainted()));
        if (mine.isEmpty()) {
            return;
        }
        mine.sort(Comparator.comparingDouble(e -> e.distanceToSqr(player)));
        List<Mob> mobs = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(cfg.range + 4),
                m -> m.isAlive() && m.getTags().contains(ChallengeManager.TAG));
        if (mobs.isEmpty()) {
            return;
        }
        Party party = mod.core().partyOf(player.getUUID());
        ChallengeTier tier = party == null ? ChallengeTier.OVERWORLD : party.challenge().tier();
        PokemonCombat.Settings settings = cfg.settings();
        for (PokemonEntity mon : mine.subList(0, Math.min(cfg.maxPerPlayer, mine.size()))) {
            if (NEXT_ATTACK.getOrDefault(mon.getUUID(), 0L) > now) {
                continue;
            }
            Mob target = mobs.stream().filter(Mob::isAlive).filter(m -> m.distanceToSqr(mon) <= 16 * 16 && m.distanceToSqr(player) <= cfg.range * cfg.range)
                    .min(Comparator.comparingDouble(m -> m.distanceToSqr(mon))).orElse(null);
            if (target == null) {
                continue;
            }
            attack(mod, cfg, settings, player, mon, target, tier, now);
        }
    }

    private static void attack(CaricraftServer mod, CaricraftConfig.PokemonFightConfig cfg, PokemonCombat.Settings settings, ServerPlayer player,
                               PokemonEntity mon, Mob target, ChallengeTier tier, long now) {
        Pokemon pokemon = mon.getPokemon();
        NEXT_ATTACK.put(mon.getUUID(), now + PokemonCombat.cooldownTicks(pokemon.getStat(Stats.SPEED)));
        List<String> types = new ArrayList<>();
        for (ElementalType type : pokemon.getTypes()) {
            types.add(type.getName());
        }
        String mobId = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString();
        int mobLevel = Math.max(1, ChallengeManager.levelOf(target));
        double health = mod.core().challenge().scaling(tier, mobLevel).healthFactor();
        double damage = PokemonCombat.damage(pokemon.getLevel(), pokemon.getStat(Stats.ATTACK), pokemon.getStat(Stats.SPECIAL_ATTACK),
                PokemonCombat.scale(health, cfg.scaleShare), PokemonCombat.effectiveness(mobId, types),
                target.getTags().contains(ChallengeBosses.BOSS_TAG), settings);
        ServerLevel level = (ServerLevel) mon.level();
        mon.getLookControl().setLookAt(target);
        if (mon.distanceToSqr(target) > 8 * 8) {
            mon.getNavigation().moveTo(target, 1.1);
        }
        beam(level, mon, target, pokemon.getPrimaryType().getHue());
        level.playSound(null, mon.blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.NEUTRAL, 0.5F, 1.3F);
        MechCombat.POKEMON_PIERCE.set(cfg.armorPierce);
        try {
            target.hurt(level.damageSources().mobAttack(mon), (float) damage);
        } finally {
            MechCombat.POKEMON_PIERCE.remove();
        }
        FOUGHT.computeIfAbsent(player.getUUID(), k -> new HashSet<>()).add(pokemon.getUuid());
        if (target.isDeadOrDying() && cfg.xpPerKill > 0) {
            pokemon.addExperienceWithPlayer(player, XP, cfg.xpPerKill + mobLevel);
        }
    }

    /** Rayo de partículas del color del tipo, del Pokémon al mob. */
    private static void beam(ServerLevel level, PokemonEntity from, Mob to, int hue) {
        Vec3 a = from.getEyePosition();
        Vec3 b = to.position().add(0, to.getBbHeight() * 0.6, 0);
        Vector3f color = new Vector3f(((hue >> 16) & 0xFF) / 255F, ((hue >> 8) & 0xFF) / 255F, (hue & 0xFF) / 255F);
        DustParticleOptions dust = new DustParticleOptions(color, 1.0F);
        int steps = (int) Math.max(4, Math.min(24, a.distanceTo(b) * 2));
        for (int i = 0; i <= steps; i++) {
            Vec3 p = a.lerp(b, i / (double) steps);
            level.sendParticles(dust, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0);
        }
    }

    /** Noche superada: +1 de amistad a cada Pokémon del jugador que luchó. Siempre se vacía la lista. */
    static void onNightEnd(ServerPlayer player, boolean survived) {
        Set<UUID> fought = FOUGHT.remove(player.getUUID());
        if (!survived || fought == null || fought.isEmpty()) {
            return;
        }
        for (Pokemon pokemon : com.cobblemon.mod.common.Cobblemon.INSTANCE.getStorage().getParty(player)) {
            if (pokemon != null && fought.contains(pokemon.getUuid())) {
                pokemon.incrementFriendship(1, true);
            }
        }
    }

    /** Admin: saca al primer Pokémon sano del equipo junto al jugador (para probar el combate). Devuelve su nombre o "". */
    static String sendOutFirst(ServerPlayer player) {
        for (Pokemon pokemon : com.cobblemon.mod.common.Cobblemon.INSTANCE.getStorage().getParty(player)) {
            if (pokemon != null && !pokemon.isFainted() && pokemon.getEntity() == null) {
                Vec3 at = player.position().add(player.getLookAngle().multiply(2, 0, 2));
                pokemon.sendOutWithAnimation(player, player.serverLevel(), at, null, false, null, e -> kotlin.Unit.INSTANCE);
                return pokemon.getDisplayName(false).getString();
            }
        }
        return "";
    }
}
