package com.chicoestudioso.caricraft.client.mixin;

import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Yunque: si el servidor deja un resultado que cuesta 40 niveles o más (solo pasa con los encantamientos por encima del
 * máximo de Caricraft: Minecraft lo vacía), se enseña el coste real en vez de «¡Demasiado caro!».
 */
@Mixin(AnvilScreen.class)
public abstract class AnvilScreenOverMaxMixin {
    @ModifyConstant(method = "renderLabels", constant = @Constant(intValue = 40))
    private int caricraft$showRealCost(int tooExpensive) {
        return ((AnvilScreen) (Object) this).getMenu().getSlot(2).hasItem() ? Integer.MAX_VALUE : tooExpensive;
    }
}
