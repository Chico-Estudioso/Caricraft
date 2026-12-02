package com.chicoestudioso.caricraft.menu;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.minecraft.world.item.ItemStack;
import team.reborn.energy.api.EnergyStorage;

/** Utilidades para saber si un objeto lleva energía (Team Reborn Energy: Caritech, Oritech, Tech Reborn…). */
public final class EnergySlots {
    private EnergySlots() {
    }

    /** Si el objeto tiene energía que se puede sacar. */
    public static boolean canDischarge(ItemStack stack) {
        EnergyStorage storage = find(stack);
        return storage != null && storage.supportsExtraction();
    }

    /** Si al objeto se le puede meter energía. */
    public static boolean canCharge(ItemStack stack) {
        EnergyStorage storage = find(stack);
        return storage != null && storage.supportsInsertion();
    }

    private static EnergyStorage find(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        return EnergyStorage.ITEM.find(stack, ContainerItemContext.withConstant(stack));
    }
}
