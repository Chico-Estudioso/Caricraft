package com.chicoestudioso.caricraft.server.gadget;

import com.chicoestudioso.caricraft.item.BatteryPackItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import team.reborn.energy.api.base.SimpleEnergyItem;

/**
 * Energía para los gadgets: primero la que llevan dentro y, si no llega, la de los portabaterías del inventario. En
 * creativo no se gasta nada.
 */
public final class GadgetEnergy {
    private GadgetEnergy() {
    }

    /** Energía que hay para ese gadget (la suya más la de los portabaterías). */
    public static long available(ServerPlayer player, ItemStack gadget) {
        if (player.isCreative()) {
            return Long.MAX_VALUE / 4;
        }
        long total = SimpleEnergyItem.getStoredEnergyUnchecked(gadget);
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof BatteryPackItem) {
                total += BatteryPackItem.drainable(stack);
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (stack.getItem() instanceof BatteryPackItem) {
                total += BatteryPackItem.drainable(stack);
            }
        }
        return total;
    }

    /** Gasta {@code amount}: devuelve si había bastante (si no, no gasta nada). */
    public static boolean consume(ServerPlayer player, ItemStack gadget, long amount) {
        if (amount <= 0 || player.isCreative()) {
            return true;
        }
        if (available(player, gadget) < amount) {
            return false;
        }
        long own = SimpleEnergyItem.getStoredEnergyUnchecked(gadget);
        long fromGadget = Math.min(own, amount);
        SimpleEnergyItem.setStoredEnergyUnchecked(gadget, own - fromGadget);
        long left = amount - fromGadget;
        for (ItemStack stack : player.getInventory().items) {
            if (left <= 0) {
                break;
            }
            if (stack.getItem() instanceof BatteryPackItem) {
                left -= BatteryPackItem.drain(stack, left);
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (left <= 0) {
                break;
            }
            if (stack.getItem() instanceof BatteryPackItem) {
                left -= BatteryPackItem.drain(stack, left);
            }
        }
        return true;
    }
}
