package com.chicoestudioso.caricraft.entity;

import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;

/**
 * Equipo de un compañero en un cofre de una fila: casco, peto, grebas, botas, arma, herramienta del oficio y 3 huecos de
 * flechas. Mientras está
 * abierto, el equipo sale del compañero (no se puede duplicar); al cerrarlo se le pone lo que vale y lo que no (un bloque
 * en el hueco del casco, una manzana como arma…) vuelve al jugador.
 */
public final class CompanionEquipment implements Container {
    static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    public static final int WEAPON = 4;
    public static final int TOOL = 5;
    public static final int SIZE = 9;

    private final CompanionEntity mob;
    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);

    public CompanionEquipment(CompanionEntity mob) {
        this.mob = mob;
        mob.setDefending(false);
        for (int i = 0; i < ARMOR.length; i++) {
            ItemStack worn = mob.getItemBySlot(ARMOR[i]);
            if (!CompanionEntity.issued(worn)) {
                items.set(i, worn);
                mob.setItemSlot(ARMOR[i], ItemStack.EMPTY);
            }
        }
        for (int i = 0; i < mob.kit.getContainerSize(); i++) {
            items.set(WEAPON + i, mob.kit.removeItemNoUpdate(i));
        }
    }

    /** Herramientas de oficio: azada, hacha, pico, pala o caña de pescar. */
    public static boolean tool(ItemStack stack) {
        return stack.getItem() instanceof net.minecraft.world.item.DiggerItem || stack.getItem() instanceof net.minecraft.world.item.FishingRodItem;
    }

    public static boolean weapon(ItemStack stack) {
        return stack.getItem() instanceof SwordItem || stack.getItem() instanceof AxeItem || stack.getItem() instanceof BowItem
                || stack.getItem() instanceof CrossbowItem || stack.getItem() instanceof TridentItem || stack.getItem() instanceof MaceItem;
    }

    @Override
    public void stopOpen(Player player) {
        for (int i = 0; i < SIZE; i++) {
            ItemStack stack = items.get(i);
            items.set(i, ItemStack.EMPTY);
            if (stack.isEmpty()) {
                continue;
            }
            boolean fits;
            if (i < ARMOR.length) {
                fits = mob.getEquipmentSlotForItem(stack) == ARMOR[i] && mob.getItemBySlot(ARMOR[i]).isEmpty()
                        || mob.getEquipmentSlotForItem(stack) == ARMOR[i] && CompanionEntity.issued(mob.getItemBySlot(ARMOR[i]));
                if (fits) {
                    mob.setItemSlot(ARMOR[i], stack);
                }
            } else if (i == WEAPON) {
                fits = weapon(stack);
                if (fits) {
                    mob.kit.setItem(CompanionEntity.KIT_WEAPON, stack);
                }
            } else if (i == TOOL) {
                fits = tool(stack);
                if (fits) {
                    mob.kit.setItem(CompanionEntity.KIT_TOOL, stack);
                }
            } else {
                fits = CompanionDefense.ammoFor(stack);
                if (fits) {
                    mob.kit.setItem(i - TOOL + 1, stack);
                }
            }
            if (!fits && !player.getInventory().add(stack) && !stack.isEmpty()) {
                player.drop(stack, false);
            }
        }
        mob.equipViewer = null;
        mob.refreshTool();
        com.chicoestudioso.caricraft.server.CaricraftServer mod = com.chicoestudioso.caricraft.server.CaricraftServer.get();
        if (mod != null && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            mod.sendPartySnapshots(serverPlayer.getUUID());
        }
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        return ContainerHelper.removeItem(items, slot, amount);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
    }

    @Override
    public int getMaxStackSize() {
        return 64;
    }

    @Override
    public void setChanged() {
    }

    @Override
    public boolean stillValid(Player player) {
        return mob.isAlive() && player.distanceToSqr(mob) <= 8 * 8;
    }

    @Override
    public void clearContent() {
        items.clear();
    }
}
