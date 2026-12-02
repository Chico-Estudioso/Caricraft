package com.chicoestudioso.caricraft.client.mixin;

import com.chicoestudioso.caricraft.client.ColorfulHearts;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Corazones de colores (ver {@link ColorfulHearts}): una sola fila por encima de 20 de vida. */
@Mixin(Gui.class)
public abstract class GuiHeartsMixin {
    @Inject(method = "renderHearts", at = @At("HEAD"), cancellable = true)
    private void caricraft$colorfulHearts(GuiGraphics graphics, Player player, int x, int y, int rowHeight, int regenIndex, float maxHealth,
                                          int health, int displayHealth, int absorption, boolean blink, CallbackInfo ci) {
        if (ColorfulHearts.render(graphics, player, x, y, rowHeight, regenIndex, maxHealth, health, absorption, blink)) {
            ci.cancel();
        }
    }

    /**
     * Filas de corazones que cuenta {@code renderPlayerHealth} (de ellas depende dónde van la armadura y el aire): el tercer
     * {@code Mth.ceil} del método es {@code ceil((vida máxima + absorción) / 2 / 10)}.
     */
    @Redirect(method = "renderPlayerHealth", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;ceil(F)I", ordinal = 2))
    private int caricraft$heartRows(float rows) {
        int compact = ColorfulHearts.rows();
        return compact > 0 ? compact : Mth.ceil(rows);
    }
}
