package com.chicoestudioso.caricraft.mixin;

import com.chicoestudioso.caricraft.server.graves.PlayerGraves;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lápidas del jugador: marca el principio y el final de la muerte para guardar en una lápida lo que cae entre medias. Solo
 * se engancha al principio y al final (no cambia cómo se sueltan los objetos), así que convive con Lenient Death y con
 * cualquier otro mod que decida qué se queda en el inventario.
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerGraveMixin {
    @Inject(method = "die", at = @At("HEAD"))
    private void caricraft$beginGrave(DamageSource source, CallbackInfo ci) {
        PlayerGraves.beginDeath((ServerPlayer) (Object) this);
    }

    @Inject(method = "die", at = @At("RETURN"))
    private void caricraft$placeGrave(DamageSource source, CallbackInfo ci) {
        PlayerGraves.endDeath((ServerPlayer) (Object) this);
    }
}
