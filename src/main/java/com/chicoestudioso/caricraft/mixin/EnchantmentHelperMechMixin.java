package com.chicoestudioso.caricraft.mixin;

import com.chicoestudioso.caricraft.server.caritech.MechCombat;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Infusor mecánico: probabilidad de no gastar durabilidad ni flechas con una herramienta mecanizada. */
@Mixin(EnchantmentHelper.class)
public abstract class EnchantmentHelperMechMixin {
    @ModifyReturnValue(method = "processDurabilityChange", at = @At("RETURN"))
    private static int caricraft$mechDurability(int original, ServerLevel level, ItemStack stack, int damage) {
        return MechCombat.durability(stack, original, level.random);
    }

    @ModifyReturnValue(method = "processAmmoUse", at = @At("RETURN"))
    private static int caricraft$mechAmmo(int original, ServerLevel level, ItemStack weapon, ItemStack ammo, int count) {
        return MechCombat.ammo(weapon, original, level.random);
    }
}
