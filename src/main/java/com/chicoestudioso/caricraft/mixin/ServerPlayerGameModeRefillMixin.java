package com.chicoestudioso.caricraft.mixin;

import com.chicoestudioso.caricraft.server.inventory.HandRefiller;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Relleno de la mano: apunta lo que hay en la mano antes de usarlo sobre un bloque (poner un bloque, plantar…) o en el aire
 * (lanzar, cohetes…) y, al acabar, si se ha gastado entero, trae el siguiente montón igual. Solo mira el principio y el
 * final, así que no cambia lo que hace cada objeto.
 */
@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeRefillMixin {
    @Unique
    private ItemStack caricraft$refillBefore = ItemStack.EMPTY;

    @Inject(method = "useItemOn", at = @At("HEAD"))
    private void caricraft$rememberOn(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand, BlockHitResult hit,
                                      CallbackInfoReturnable<InteractionResult> cir) {
        caricraft$refillBefore = HandRefiller.remember(player, stack);
    }

    @Inject(method = "useItemOn", at = @At("RETURN"))
    private void caricraft$refillOn(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand, BlockHitResult hit,
                                    CallbackInfoReturnable<InteractionResult> cir) {
        ItemStack before = caricraft$refillBefore;
        caricraft$refillBefore = ItemStack.EMPTY;
        HandRefiller.refill(player, hand, before);
    }

    @Inject(method = "useItem", at = @At("HEAD"))
    private void caricraft$remember(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand,
                                    CallbackInfoReturnable<InteractionResult> cir) {
        caricraft$refillBefore = HandRefiller.remember(player, stack);
    }

    @Inject(method = "useItem", at = @At("RETURN"))
    private void caricraft$refill(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand,
                                  CallbackInfoReturnable<InteractionResult> cir) {
        ItemStack before = caricraft$refillBefore;
        caricraft$refillBefore = ItemStack.EMPTY;
        HandRefiller.refill(player, hand, before);
    }
}
