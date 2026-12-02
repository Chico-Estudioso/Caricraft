package com.chicoestudioso.caricraft.integration.cobblemon;

import com.chicoestudioso.caricraft.CaricraftMod;
import com.cobblemon.mod.common.api.net.NetworkPacket;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.net.messages.client.animation.PlayPosableAnimationPacket;
import com.cobblemon.mod.common.net.messages.client.effect.SpawnSnowstormEntityParticlePacket;
import com.cobblemon.mod.common.net.messages.client.effect.SpawnSnowstormParticlePacket;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Animación, partículas y sonidos de un movimiento de Cobblemon fuera de combate: se leen de su efecto de acción
 * ({@code data/cobblemon/action_effects/moves/<movimiento>.json}, el mismo que usa el combate) y se mandan con los paquetes de
 * Cobblemon. No se ejecuta la línea de tiempo de Cobblemon (pide un combate); se queda con lo que se ve: la animación del
 * Pokémon, las partículas del que ataca y del objetivo, los sonidos y cuándo llega el golpe. Si un movimiento no tiene efecto
 * propio se usa el genérico de Cobblemon, que pone las partículas del tipo.
 */
final class MoveEffects {
    /** Lo que se ve de un movimiento. */
    record Effect(List<String> animations, List<Particles> actor, List<String> target, List<String> actorSounds, List<String> targetSounds,
                  int hitDelayTicks) {
    }

    record Particles(String effect, List<String> locators, List<String> targetLocators) {
    }

    private static final Pattern SOUND = Pattern.compile("q\\.sound\\('([^']+)'");
    private static final double VIEW = 64;
    private static final Map<String, Optional<Effect>> CACHE = new ConcurrentHashMap<>();

    private MoveEffects() {
    }

    static void clear() {
        CACHE.clear();
    }

    /**
     * Pone el movimiento en marcha (animación, partículas y sonido del que ataca) y devuelve en cuántos ticks llega el golpe.
     */
    static Effect start(ServerLevel level, PokemonEntity mon, Entity target, String move, String type, boolean physical) {
        Effect effect = effect(level, move, type, physical);
        send(level, mon.position(), new PlayPosableAnimationPacket(mon.getId(), new LinkedHashSet<>(effect.animations()), List.of()));
        for (Particles p : effect.actor()) {
            ResourceLocation id = ResourceLocation.tryParse(p.effect());
            if (id != null) {
                send(level, mon.position(), new SpawnSnowstormEntityParticlePacket(id, mon.getId(), p.locators(), target.getId(), p.targetLocators()));
            }
        }
        for (String sound : effect.actorSounds()) {
            play(level, mon.position(), sound);
        }
        return effect;
    }

    /** El golpe llega: partículas y sonido en el objetivo. */
    static void impact(ServerLevel level, Entity target, Effect effect) {
        Vec3 at = target.position().add(0, target.getBbHeight() * 0.5, 0);
        for (String particles : effect.target()) {
            ResourceLocation id = ResourceLocation.tryParse(particles);
            if (id != null) {
                send(level, at, new SpawnSnowstormParticlePacket(id, at));
            }
        }
        for (String sound : effect.targetSounds()) {
            play(level, at, sound);
        }
    }

    private static void send(ServerLevel level, Vec3 at, NetworkPacket<?> packet) {
        for (ServerPlayer player : level.players()) {
            if (player.position().distanceToSqr(at) <= VIEW * VIEW) {
                packet.sendToPlayer(player);
            }
        }
    }

    private static void play(ServerLevel level, Vec3 at, String sound) {
        ResourceLocation id = ResourceLocation.tryParse(sound.contains(":") ? sound : "cobblemon:" + sound);
        if (id != null) {
            level.playSeededSound(null, at.x, at.y, at.z, Holder.direct(SoundEvent.createVariableRangeEvent(id)), SoundSource.NEUTRAL, 0.8F, 1.0F,
                    level.random.nextLong());
        }
    }

    // ---------------------------------------------------------------- lectura del efecto

    private static Effect effect(ServerLevel level, String move, String type, boolean physical) {
        String category = physical ? "physical" : "special";
        Optional<Effect> own = CACHE.computeIfAbsent(move, m -> read(level, m, m, type, category));
        if (own.isPresent()) {
            return own.get();
        }
        // El genérico depende del tipo y la categoría del movimiento.
        return CACHE.computeIfAbsent("generic_move|" + type + "|" + category, k -> read(level, "generic_move", move, type, category))
                .orElseGet(() -> new Effect(List.of(category), List.of(), List.of(), List.of(), List.of(), 10));
    }

    private static Optional<Effect> read(ServerLevel level, String file, String move, String type, String category) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("cobblemon", "action_effects/moves/" + file + ".json");
        try {
            var resource = level.getServer().getResourceManager().getResource(id);
            if (resource.isEmpty()) {
                return Optional.empty();
            }
            try (Reader reader = resource.get().openAsReader()) {
                JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                Builder builder = new Builder(move, type, category);
                builder.walk(root.getAsJsonArray("timeline"));
                return Optional.of(builder.build());
            }
        } catch (Exception e) {
            CaricraftMod.LOGGER.debug("Efecto del movimiento {} ilegible", file, e);
            return Optional.empty();
        }
    }

    /** Recorre la línea de tiempo y se queda con lo que se ve. */
    private static final class Builder {
        private final String move;
        private final String type;
        private final String category;
        private final List<String> animations = new ArrayList<>();
        private final List<Particles> actor = new ArrayList<>();
        private final List<String> target = new ArrayList<>();
        private final List<String> actorSounds = new ArrayList<>();
        private final List<String> targetSounds = new ArrayList<>();
        private double time;
        private double hitAt = -1;

        Builder(String move, String type, String category) {
            this.move = move;
            this.type = type;
            this.category = category;
        }

        void walk(JsonArray timeline) {
            if (timeline == null) {
                return;
            }
            for (JsonElement element : timeline) {
                if (!element.isJsonObject()) {
                    continue;
                }
                JsonObject k = element.getAsJsonObject();
                String kind = k.has("type") ? k.get("type").getAsString() : "";
                boolean onTarget = k.has("entityCondition") && k.get("entityCondition").getAsString().contains("is_user == false");
                switch (kind) {
                    case "animation" -> {
                        if (animations.isEmpty()) {
                            for (String a : strings(k.get("animation"))) {
                                String value = value(a);
                                if (value != null && !value.isEmpty()) {
                                    animations.add(value);
                                }
                            }
                        }
                    }
                    case "entity_particles" -> {
                        String effect = value(k.has("effect") ? k.get("effect").getAsString() : "");
                        if (effect == null || effect.isEmpty()) {
                            break;
                        }
                        if (onTarget) {
                            hit();
                            target.add(effect);
                        } else {
                            List<String> locators = new ArrayList<>(strings(k.get("locators")));
                            if (k.has("locator")) {
                                locators.add(k.get("locator").getAsString());
                            }
                            actor.add(new Particles(effect, locators.isEmpty() ? List.of("root") : locators, strings(k.get("targetLocators"))));
                        }
                    }
                    case "entity_sound" -> {
                        String sound = value(k.has("sound") ? k.get("sound").getAsString() : "");
                        if (sound != null && !sound.isEmpty()) {
                            if (onTarget) {
                                hit();
                                targetSounds.add(sound);
                            } else {
                                actorSounds.add(sound);
                            }
                        }
                    }
                    case "entity_molang" -> {
                        for (String expression : strings(k.get("expressions"))) {
                            Matcher m = SOUND.matcher(expression);
                            while (m.find()) {
                                if (onTarget) {
                                    hit();
                                    targetSounds.add(m.group(1));
                                } else {
                                    actorSounds.add(m.group(1));
                                }
                            }
                        }
                    }
                    case "pause" -> time += k.has("pause") ? k.get("pause").getAsDouble() : 0;
                    case "sequence", "parallel" -> walk(k.getAsJsonArray("keyframes"));
                    default -> {
                    }
                }
            }
        }

        private void hit() {
            if (hitAt < 0) {
                hitAt = time;
            }
        }

        /** Texto de un campo: literal, o una expresión sencilla con el nombre, el tipo o la categoría del movimiento. */
        private String value(String raw) {
            if (raw == null) {
                return null;
            }
            String text = raw.trim();
            if (!text.contains("q.") && !text.contains("'")) {
                return text;
            }
            StringBuilder out = new StringBuilder();
            for (String part : text.split("\\+")) {
                String p = part.trim();
                if (p.startsWith("'") && p.endsWith("'") && p.length() >= 2) {
                    out.append(p, 1, p.length() - 1);
                } else if (p.equals("q.move.type")) {
                    out.append(type);
                } else if (p.equals("q.move.name")) {
                    out.append(move);
                } else if (p.equals("q.move.damage_category")) {
                    out.append(category);
                } else {
                    return null; // algo que solo sabe resolver un combate
                }
            }
            return out.toString();
        }

        private static List<String> strings(JsonElement element) {
            List<String> out = new ArrayList<>();
            if (element != null && element.isJsonArray()) {
                for (JsonElement e : element.getAsJsonArray()) {
                    if (e.isJsonPrimitive()) {
                        out.add(e.getAsString());
                    }
                }
            } else if (element != null && element.isJsonPrimitive()) {
                out.add(element.getAsString());
            }
            return out;
        }

        Effect build() {
            if (animations.isEmpty()) {
                animations.add(category);
            } else if (!animations.contains(category)) {
                animations.add(category); // la del tipo de golpe, por si el modelo no tiene las del movimiento
            }
            int delay = hitAt < 0 ? 10 : (int) Math.round(hitAt * 20);
            return new Effect(List.copyOf(animations), List.copyOf(actor), List.copyOf(target), List.copyOf(actorSounds),
                    List.copyOf(targetSounds), Math.max(4, Math.min(30, delay)));
        }
    }
}
