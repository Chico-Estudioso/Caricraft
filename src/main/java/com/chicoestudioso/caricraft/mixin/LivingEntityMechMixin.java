package com.chicoestudioso.caricraft.mixin;

import com.chicoestudioso.caricraft.server.caritech.MechCombat;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Infusor mecánico: crítico, daño contra el desafío, flechas y perforación de armadura de las herramientas mecanizadas. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMechMixin {
    @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true)
    private float caricraft$mechHurt(float amount, DamageSource source) {
        return MechCombat.onHurt((LivingEntity) (Object) this, source, amount);
    }

    @ModifyReturnValue(method = "getDamageAfterArmorAbsorb", at = @At("RETURN"))
    private float caricraft$mechPierce(float original, DamageSource source, float damage) {
        return MechCombat.pierce((LivingEntity) (Object) this, source, damage, original);
    }
}
