package com.chicoestudioso.caricraft.server.gadget;

import com.chicoestudioso.caricraft.core.gadget.GadgetRules;
import com.chicoestudioso.caricraft.item.BatteryBlockItem;
import com.chicoestudioso.caricraft.item.BatteryPackItem;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.item.PlayerInventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import team.reborn.energy.api.EnergyStorage;

import java.util.List;

/**
 * Portabaterías con la carga encendida: una vez por segundo pasa energía de sus baterías a los objetos con energía del
 * inventario (gadgets de Caritech y objetos de otros mods con Team Reborn Energy, como los de Oritech).
 */
public final class BatteryPackCharger {
    /** Lo que puede dar un portabaterías por segundo a cada objeto. */
    static final long PER_ITEM = GadgetRules.TRANSFER * 20;

    private BatteryPackCharger() {
    }

    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.isSpectator()) {
                continue;
            }
            for (ItemStack pack : packs(player)) {
                charge(player, pack);
            }
        }
    }

    private static List<ItemStack> packs(ServerPlayer player) {
        var inv = player.getInventory();
        java.util.ArrayList<ItemStack> out = new java.util.ArrayList<>();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.getItem() instanceof BatteryPackItem && BatteryPackItem.charging(stack)) {
                out.add(stack);
            }
        }
        return out;
    }

    private static void charge(ServerPlayer player, ItemStack pack) {
        long available = BatteryPackItem.drainable(pack);
        if (available <= 0) {
            return;
        }
        PlayerInventoryStorage storage = PlayerInventoryStorage.of(player);
        for (SingleSlotStorage<ItemVariant> slot : storage.getSlots()) {
            if (available <= 0) {
                break;
            }
            if (slot.isResourceBlank()) {
                continue;
            }
            var item = slot.getResource().getItem();
            if (item instanceof BatteryPackItem || item instanceof BatteryBlockItem) {
                continue;
            }
            EnergyStorage target = EnergyStorage.ITEM.find(slot.getResource().toStack((int) slot.getAmount()),
                    ContainerItemContext.ofPlayerSlot(player, slot));
            if (target == null || !target.supportsInsertion() || target.getAmount() >= target.getCapacity()) {
                continue;
            }
            long put;
            try (Transaction tx = Transaction.openOuter()) {
                put = target.insert(Math.min(available, PER_ITEM), tx);
                tx.commit();
            }
            if (put > 0) {
                available -= BatteryPackItem.drain(pack, put);
            }
        }
    }
}
