package com.chicoestudioso.caricraft.server.caritech;

import com.chicoestudioso.caricraft.CaricraftConstants;
import com.chicoestudioso.caricraft.core.mech.MechData;
import com.chicoestudioso.caricraft.core.mech.MechRunes;
import com.chicoestudioso.caricraft.core.mech.MechStat;
import com.chicoestudioso.caricraft.server.challenge.ChallengeManager;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.EnumMap;
import java.util.Map;

/**
 * Lo que hacen en partida las estadísticas del Infusor mecánico. Las de atributo (daño, velocidad, alcance, minado,
 * suerte) se ponen al jugador mientras lleva la herramienta en la mano; el resto se calcula aquí al golpear, al recibir
 * daño el objetivo, al gastar durabilidad o flechas y al romper menas. Solo cuenta lo que hace un jugador.
 */
public final class MechCombat {
    private static final Map<MechStat, Holder<Attribute>> ATTRIBUTES = new EnumMap<>(MechStat.class);
    private static final int SYNC_EVERY = 5;
    /** Perforación del golpe que se está dando ahora (la ponen los Pokémon del desafío alrededor de su ataque). */
    public static final ThreadLocal<Double> POKEMON_PIERCE = ThreadLocal.withInitial(() -> 0.0);

    /** Daño que recibe una entidad: lo pone la integración de Cobblemon para los Pokémon del desafío (si no, se queda igual). */
    public interface DamageScaler {
        float scale(LivingEntity target, DamageSource source, float amount);
    }

    private static DamageScaler pokemonScaler = (target, source, amount) -> amount;

    public static void setPokemonScaler(DamageScaler scaler) {
        pokemonScaler = scaler;
    }
    private static int tick;

    static {
        ATTRIBUTES.put(MechStat.DAMAGE, Attributes.ATTACK_DAMAGE);
        ATTRIBUTES.put(MechStat.ATTACK_SPEED, Attributes.ATTACK_SPEED);
        ATTRIBUTES.put(MechStat.REACH, Attributes.ENTITY_INTERACTION_RANGE);
        ATTRIBUTES.put(MechStat.MINING_SPEED, Attributes.MINING_EFFICIENCY);
        ATTRIBUTES.put(MechStat.BLOCK_REACH, Attributes.BLOCK_INTERACTION_RANGE);
        ATTRIBUTES.put(MechStat.LUCK, Attributes.LUCK);
        ATTRIBUTES.put(MechStat.ARMOR, Attributes.ARMOR);
        ATTRIBUTES.put(MechStat.TOUGHNESS, Attributes.ARMOR_TOUGHNESS);
        ATTRIBUTES.put(MechStat.MAX_HEALTH, Attributes.MAX_HEALTH);
        ATTRIBUTES.put(MechStat.KNOCKBACK_RESISTANCE, Attributes.KNOCKBACK_RESISTANCE);
        ATTRIBUTES.put(MechStat.MOVE_SPEED, Attributes.MOVEMENT_SPEED);
    }

    private static final net.minecraft.world.entity.EquipmentSlot[] ARMOR_SLOTS = {
            net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
            net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};

    /** Suma de las estadísticas de la armadura mecanizada que lleva puesta (cada pieza en su hueco). */
    static Map<MechStat, Double> armorTotals(LivingEntity entity) {
        Map<MechStat, Double> totals = new EnumMap<>(MechStat.class);
        for (net.minecraft.world.entity.EquipmentSlot slot : ARMOR_SLOTS) {
            MechData mech = MechItems.read(entity.getItemBySlot(slot));
            if (mech != null && mech.kind.armor()) {
                mech.totals().forEach((stat, value) -> totals.merge(stat, value, Double::sum));
            }
        }
        MechStat.SET_CAPS.forEach((stat, cap) -> totals.computeIfPresent(stat, (s, v) -> Math.min(v, cap)));
        return totals;
    }

    private MechCombat() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(MechCombat::onTick);
        ServerLivingEntityEvents.AFTER_DAMAGE.register(MechCombat::afterDamage);
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
            if (!(player instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel serverLevel)
                    || !state.is(ConventionalBlockTags.ORES)) {
                return;
            }
            MechData mech = MechItems.read(serverPlayer.getMainHandItem());
            double chance = mech == null ? 0 : mech.total(MechStat.XP);
            if (chance > 0 && serverLevel.random.nextDouble() < chance) {
                ExperienceOrb.award(serverLevel, Vec3.atCenterOf(pos), 2 + serverLevel.random.nextInt(3));
            }
        });
    }

    private static ResourceLocation modifierId(MechStat stat) {
        return CaricraftConstants.id("mech_" + stat.id());
    }

    private static void onTick(MinecraftServer server) {
        if (++tick % SYNC_EVERY != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            syncAttributes(player);
        }
    }

    /**
     * Pone (o quita) los atributos de la herramienta mecanizada que el jugador lleva en la mano principal y de la armadura
     * mecanizada que lleva puesta (una armadura en la mano no cuenta).
     */
    public static void syncAttributes(ServerPlayer player) {
        MechData mech = MechItems.read(player.getMainHandItem());
        Map<MechStat, Double> totals = new EnumMap<>(MechStat.class);
        if (mech != null && !mech.kind.armor()) {
            totals.putAll(mech.totals());
        }
        armorTotals(player).forEach((stat, value) -> totals.merge(stat, value, Double::sum));
        for (Map.Entry<MechStat, Holder<Attribute>> entry : ATTRIBUTES.entrySet()) {
            AttributeInstance instance = player.getAttribute(entry.getValue());
            if (instance == null) {
                continue;
            }
            ResourceLocation id = modifierId(entry.getKey());
            double wanted = totals.getOrDefault(entry.getKey(), 0.0);
            AttributeModifier current = instance.getModifier(id);
            if (wanted <= 0) {
                if (current != null) {
                    instance.removeModifier(id);
                }
                continue;
            }
            if (current != null && Math.abs(current.amount() - wanted) < 1e-6) {
                continue;
            }
            instance.removeModifier(id);
            AttributeModifier.Operation operation = entry.getKey() == MechStat.ATTACK_SPEED
                    ? AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
                    : entry.getKey() == MechStat.MOVE_SPEED ? AttributeModifier.Operation.ADD_MULTIPLIED_BASE
                    : AttributeModifier.Operation.ADD_VALUE;
            instance.addTransientModifier(new AttributeModifier(id, wanted, operation));
        }
    }

    /** Arma del jugador que causa el daño (la de la mano o el arco de la flecha), con su mecanización, o {@code null}. */
    private static ItemStack weapon(DamageSource source) {
        if (!(source.getEntity() instanceof ServerPlayer)) {
            return null;
        }
        ItemStack weapon = source.getWeaponItem();
        return weapon == null || weapon.isEmpty() ? null : weapon;
    }

    /** Al empezar a hacer daño: flechas, mobs del desafío, crítico mecánico y partículas de la runa. */
    public static float onHurt(LivingEntity target, DamageSource source, float amount) {
        if (amount <= 0 || target.level().isClientSide()) {
            return amount;
        }
        amount = pokemonScaler.scale(target, source, amount);
        if (target instanceof ServerPlayer victim) {
            amount = defend(victim, source, amount);
        }
        ItemStack weapon = weapon(source);
        if (weapon == null) {
            return amount;
        }
        MechData mech = MechItems.read(weapon);
        String rune = MechItems.rune(weapon);
        if (mech == null && rune.isEmpty()) {
            return amount;
        }
        float result = amount;
        ServerLevel level = (ServerLevel) target.level();
        if (mech != null) {
            boolean projectile = source.getDirectEntity() instanceof Projectile;
            if (projectile) {
                result *= (float) (1 + mech.total(MechStat.ARROW_DAMAGE));
            }
            if (target.getTags().contains(ChallengeManager.TAG)) {
                result *= (float) (1 + mech.total(MechStat.CHALLENGE_DAMAGE));
            }
            double crit = mech.total(MechStat.CRIT);
            if (crit > 0 && target.getRandom().nextDouble() < crit) {
                result *= 1.5F;
                level.sendParticles(ParticleTypes.ENCHANTED_HIT, target.getX(), target.getY(0.6), target.getZ(), 12, 0.3, 0.4, 0.3, 0.2);
                level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.8F, 1.3F);
            }
        }
        int color = MechRunes.color(rune);
        if (color >= 0) {
            Vector3f rgb = new Vector3f(((color >> 16) & 0xFF) / 255F, ((color >> 8) & 0xFF) / 255F, (color & 0xFF) / 255F);
            level.sendParticles(new DustParticleOptions(rgb, 1.3F), target.getX(), target.getY(0.6), target.getZ(), 10, 0.3, 0.4, 0.3, 0.05);
        }
        return result;
    }

    /**
     * Armadura mecanizada de quien recibe el golpe: menos daño de los mobs del desafío y reflejo de parte del daño cuerpo a
     * cuerpo al atacante (como Espinas; no se refleja un reflejo).
     */
    static float defend(ServerPlayer victim, DamageSource source, float amount) {
        Map<MechStat, Double> armor = armorTotals(victim);
        if (armor.isEmpty()) {
            return amount;
        }
        float result = amount;
        double defense = armor.getOrDefault(MechStat.CHALLENGE_DEFENSE, 0.0);
        if (defense > 0 && source.getEntity() != null && source.getEntity().getTags().contains(ChallengeManager.TAG)) {
            result *= (float) (1 - defense);
        }
        double reflect = armor.getOrDefault(MechStat.REFLECT, 0.0);
        if (reflect > 0 && source.getEntity() instanceof LivingEntity attacker && attacker != victim
                && source.getDirectEntity() == attacker && !source.is(net.minecraft.world.damagesource.DamageTypes.THORNS)) {
            attacker.hurt(victim.damageSources().thorns(victim), (float) (result * reflect));
        }
        return result;
    }

    /** Perforación: parte de lo que quitó la armadura vuelve a contar. */
    public static float pierce(LivingEntity target, DamageSource source, float raw, float afterArmor) {
        if (afterArmor >= raw || target.level().isClientSide()) {
            return afterArmor;
        }
        double pokemon = POKEMON_PIERCE.get();
        if (pokemon > 0) {
            return (float) (afterArmor + (raw - afterArmor) * pokemon);
        }
        ItemStack weapon = weapon(source);
        MechData mech = weapon == null ? null : MechItems.read(weapon);
        double pierce = mech == null ? 0 : mech.total(MechStat.ARMOR_PIERCE);
        return pierce <= 0 ? afterArmor : (float) (afterArmor + (raw - afterArmor) * pierce);
    }

    /** Mob que está recibiendo daño ahora y su golpe antes de la armadura (para el tope de reducción del desafío). */
    private static final ThreadLocal<LivingEntity> ARMOR_TARGET = new ThreadLocal<>();
    private static final ThreadLocal<Float> ARMOR_RAW = ThreadLocal.withInitial(() -> 0F);

    /** Antes de la armadura: apunta el golpe entero (Minecraft lo reescribe dentro de cada paso). */
    public static void beforeArmor(LivingEntity target, float raw) {
        ARMOR_TARGET.set(target);
        ARMOR_RAW.set(raw);
    }

    /**
     * Tras la armadura, la Protección y la Resistencia de un mob del desafío: el golpe de un jugador hace al menos lo que
     * marca su tope ({@link com.chicoestudioso.caricraft.core.challenge.ChallengeScaling#floor}). Con diamante, Protección III
     * y Resistencia se quitaba el 85 % y un zombi del Infierno pedía 30 espadazos.
     */
    public static float challengeFloor(LivingEntity target, DamageSource source, float afterMagic) {
        LivingEntity armored = ARMOR_TARGET.get();
        ARMOR_TARGET.remove();
        if (armored != target || target.level().isClientSide() || !(source.getEntity() instanceof net.minecraft.world.entity.player.Player)) {
            return afterMagic;
        }
        double cap = com.chicoestudioso.caricraft.server.challenge.ChallengeGear.guard(target);
        return cap >= 1 ? afterMagic : com.chicoestudioso.caricraft.core.challenge.ChallengeScaling.floor(ARMOR_RAW.get(), afterMagic, cap);
    }

    /** Pokémon del desafío: también ignoran parte de la protección de los encantamientos y de Resistencia. */
    public static float pierceMagic(float raw, float afterMagic) {
        double pokemon = POKEMON_PIERCE.get();
        return pokemon <= 0 || afterMagic >= raw ? afterMagic : (float) (afterMagic + (raw - afterMagic) * pokemon);
    }

    private static void afterDamage(LivingEntity target, DamageSource source, float base, float taken, boolean blocked) {
        if (taken <= 0 || blocked || !(source.getEntity() instanceof ServerPlayer player) || source.getDirectEntity() != player) {
            return;
        }
        MechData mech = MechItems.read(player.getMainHandItem());
        double lifesteal = mech == null ? 0 : mech.total(MechStat.LIFESTEAL);
        if (lifesteal > 0 && player.getHealth() < player.getMaxHealth()) {
            player.heal((float) (taken * lifesteal));
        }
    }

    /** Durabilidad que se gasta: con suerte, nada. */
    public static int durability(ItemStack stack, int original, RandomSource random) {
        if (original <= 0) {
            return original;
        }
        MechData mech = MechItems.read(stack);
        double chance = mech == null ? 0 : mech.total(MechStat.DURABILITY);
        return chance > 0 && random.nextDouble() < chance ? 0 : original;
    }

    /** Flechas que se gastan al disparar: con suerte, ninguna (la flecha no se puede recoger, como con Infinidad). */
    public static int ammo(ItemStack weapon, int original, RandomSource random) {
        if (original <= 0) {
            return original;
        }
        MechData mech = MechItems.read(weapon);
        double chance = mech == null ? 0 : mech.total(MechStat.ARROW_SAVE);
        return chance > 0 && random.nextDouble() < chance ? 0 : original;
    }
}
