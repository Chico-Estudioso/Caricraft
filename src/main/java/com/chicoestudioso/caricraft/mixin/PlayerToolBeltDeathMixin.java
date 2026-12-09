package com.chicoestudioso.caricraft.mixin;

import com.chicoestudioso.caricraft.server.belt.ToolBelts;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Al morir, el cinturón puesto cae con el resto del inventario (salvo con keepInventory). */
@Mixin(Player.class)
public abstract class PlayerToolBeltDeathMixin {
    @Inject(method = "dropEquipment", at = @At("TAIL"))
    private void caricraft$dropWornBelt(CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayer player) {
            ToolBelts.onDeathDrops(player);
        }
    }
}
