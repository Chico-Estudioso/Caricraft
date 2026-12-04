package com.chicoestudioso.caricraft.server.inventory;

import com.chicoestudioso.caricraft.core.inventory.HandRefill;
import com.chicoestudioso.caricraft.core.party.PlayerProfile;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Relleno de la mano en el servidor: al poner el último bloque (o gastar la última semilla, antorcha, cohete…) de la mano, se
 * trae a esa mano el siguiente montón igual del inventario. Si son Poké Balls y no quedan en el inventario, el montón sale de
 * la mochila de Poké Balls. Solo mueve un montón de un sitio a otro: no crea ni borra nada.
 */
public final class HandRefiller {
    private HandRefiller() {
    }

    /** Antes de usar: lo que hay en la mano (una unidad, para comparar después), o vacío si no toca rellenar. */
    public static ItemStack remember(ServerPlayer player, ItemStack inHand) {
        if (inHand.isEmpty() || player.getAbilities().instabuild || !enabled(player)) {
            return ItemStack.EMPTY;
        }
        return inHand.copyWithCount(1);
    }

    /** Después de usar: si la mano se ha quedado vacía, trae el siguiente montón igual (mismo objeto y mismos datos). */
    public static void refill(ServerPlayer player, InteractionHand hand, ItemStack before) {
        if (!HandRefill.shouldRefill(true, player.getAbilities().instabuild, !before.isEmpty(), player.getItemInHand(hand).isEmpty())
                || !player.isAlive() || player.isSpectator()) {
            return;
        }
        Inventory inventory = player.getInventory();
        int handSlot = hand == InteractionHand.MAIN_HAND ? inventory.selected : HandRefill.OFFHAND;
        int from = HandRefill.source(handSlot, slot -> ItemStack.isSameItemSameComponents(before, inventory.items.get(slot)));
        if (from < 0) {
            // Poké Balls: si no quedan en el inventario, salen de la mochila de Poké Balls.
            ItemStack fromBag = com.chicoestudioso.caricraft.server.ballbag.BallBags.takeForHand(player, before);
            if (!fromBag.isEmpty()) {
                player.setItemInHand(hand, fromBag);
                inventory.setChanged();
            }
            return;
        }
        ItemStack next = inventory.items.get(from);
        inventory.items.set(from, ItemStack.EMPTY);
        player.setItemInHand(hand, next);
        inventory.setChanged();
    }

    private static boolean enabled(ServerPlayer player) {
        CaricraftServer mod = CaricraftServer.get();
        return mod != null && mod.core().config().refill.enabled
                && mod.core().state().profile(player.getUUID()).map(PlayerProfile::refillEnabled).orElse(true);
    }
}
