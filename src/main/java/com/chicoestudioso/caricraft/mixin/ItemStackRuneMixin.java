package com.chicoestudioso.caricraft.mixin;

import com.chicoestudioso.caricraft.core.mech.MechRunes;
import com.chicoestudioso.caricraft.server.caritech.MechItems;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Runa de color del Infusor mecánico: el nombre de la herramienta sale de ese color (también con nombre propio). */
@Mixin(ItemStack.class)
public abstract class ItemStackRuneMixin {
    @ModifyReturnValue(method = "getHoverName", at = @At("RETURN"))
    private Component caricraft$runeName(Component original) {
        CustomData data = ((ItemStack) (Object) this).get(DataComponents.CUSTOM_DATA);
        if (data == null || !data.contains(MechItems.RUNE)) {
            return original;
        }
        int color = MechRunes.color(data.getUnsafe().getString(MechItems.RUNE));
        return color < 0 ? original : original.copy().withColor(color);
    }
}
