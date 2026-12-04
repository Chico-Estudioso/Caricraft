package com.chicoestudioso.caricraft.mixin;

import com.chicoestudioso.caricraft.server.ballbag.BallBags;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Mochila de Poké Balls: al recoger Poké Balls del suelo, entran en la mochila que lleve el jugador en vez de ir al
 * inventario. Solo cambia a dónde van; Minecraft sigue haciendo lo demás (la animación de recoger, las estadísticas y quitar
 * el objeto del suelo).
 */
@Mixin(ItemEntity.class)
public abstract class ItemEntityBallBagMixin {
    @WrapOperation(method = "playerTouch", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Inventory;add(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean caricraft$ballBagPickup(Inventory inventory, ItemStack stack, Operation<Boolean> original) {
        if (BallBags.absorbPickup(inventory.player, stack)) {
            return true;
        }
        return original.call(inventory, stack);
    }
}
