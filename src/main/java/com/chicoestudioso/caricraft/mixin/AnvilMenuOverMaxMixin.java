package com.chicoestudioso.caricraft.mixin;

import com.chicoestudioso.caricraft.server.workshop.OverMaxAnvil;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.MenuType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Yunque: encantamientos por encima del máximo normal (dos iguales del mismo nivel suben uno, con coste fijo y sin
 * «¡Demasiado caro!»). Si en la mezcla no hay nada por encima del máximo, se queda el resultado de Minecraft.
 */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuOverMaxMixin extends ItemCombinerMenu {
    @Shadow
    @Final
    private DataSlot cost;
    @Shadow
    private int repairItemCountCost;
    @Shadow
    private String itemName;

    protected AnvilMenuOverMaxMixin(MenuType<?> type, int id, Inventory inventory, ContainerLevelAccess access) {
        super(type, id, inventory, access);
    }

    @Inject(method = "createResult", at = @At("TAIL"))
    private void caricraft$overMax(CallbackInfo ci) {
        OverMaxAnvil.Result result = OverMaxAnvil.combine(inputSlots.getItem(0), inputSlots.getItem(1), player, itemName);
        if (result == null) {
            return;
        }
        resultSlots.setItem(0, result.stack());
        cost.set(result.stack().isEmpty() ? 0 : result.cost());
        repairItemCountCost = 0;
        broadcastChanges();
    }
}
