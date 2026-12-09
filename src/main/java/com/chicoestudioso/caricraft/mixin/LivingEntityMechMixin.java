package com.chicoestudioso.caricraft.mixin;

import com.chicoestudioso.caricraft.server.caritech.MechCombat;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Infusor mecánico y Pokémon del desafío: crítico, daño contra el desafío, flechas, daño a los Pokémon, perforación de
 * armadura y de protección y tope a lo que la armadura de los mobs del desafío quita del golpe de un jugador. La
 * perforación envuelve los métodos de Minecraft para comparar el daño de antes y de después (Minecraft reescribe el valor
 * dentro del método).
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMechMixin {
    @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true)
    private float caricraft$mechHurt(float amount, DamageSource source) {
        return MechCombat.onHurt((LivingEntity) (Object) this, source, amount);
    }

    @WrapMethod(method = "getDamageAfterArmorAbsorb")
    private float caricraft$mechPierce(DamageSource source, float damage, Operation<Float> original) {
        MechCombat.beforeArmor((LivingEntity) (Object) this, damage);
        float after = original.call(source, damage);
        return MechCombat.pierce((LivingEntity) (Object) this, source, damage, after);
    }

    @WrapMethod(method = "getDamageAfterMagicAbsorb")
    private float caricraft$pokemonPierceMagic(DamageSource source, float damage, Operation<Float> original) {
        float after = original.call(source, damage);
        return MechCombat.challengeFloor((LivingEntity) (Object) this, source, MechCombat.pierceMagic(damage, after));
    }
}
