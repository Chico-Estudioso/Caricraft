package com.chicoestudioso.caricraft.server.workshop;

import com.chicoestudioso.caricraft.item.CariPhoneItem;
import com.chicoestudioso.caricraft.item.ModItems;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Clic derecho con el CariPhone en la mano sobre una mesa de encantamientos o un afilador: en vez de la pantalla de
 * Minecraft se abre el Taller del móvil (Infusor o Desencantador). En el cliente abre el móvil; en el servidor solo
 * evita que se abra la pantalla normal. Sin el CariPhone en la mano, todo funciona como siempre.
 */
public final class WorkshopInteraction {
    private WorkshopInteraction() {
    }

    public static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || !player.getItemInHand(hand).is(ModItems.CARIPHONE) || player.isSpectator()) {
            return InteractionResult.PASS;
        }
        BlockState state = level.getBlockState(hit.getBlockPos());
        String tab;
        if (state.is(Blocks.ENCHANTING_TABLE)) {
            tab = "infuser";
        } else if (state.is(Blocks.GRINDSTONE)) {
            tab = "disenchanter";
        } else {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            CariPhoneItem.openWorkshop(tab);
        }
        return InteractionResult.SUCCESS;
    }
}
