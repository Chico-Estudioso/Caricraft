package com.chicoestudioso.caricraft.client.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Hueco bajo el ratón y posición de la ventana de un contenedor (para la papelera). */
@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @Accessor("hoveredSlot")
    Slot caricraft$hoveredSlot();

    /** Solo para la QA automática (simular el ratón encima de un hueco). */
    @Accessor("hoveredSlot")
    void caricraft$setHoveredSlot(Slot slot);

    @Accessor("leftPos")
    int caricraft$leftPos();

    @Accessor("topPos")
    int caricraft$topPos();

    @Accessor("imageHeight")
    int caricraft$imageHeight();
}
