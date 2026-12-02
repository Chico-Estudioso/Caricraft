package com.chicoestudioso.caricraft.menu;

import com.chicoestudioso.caricraft.core.gadget.GadgetRules;
import com.chicoestudioso.caricraft.core.gadget.GigaRecipes;
import com.chicoestudioso.caricraft.core.party.PlayerProfile;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import team.reborn.energy.api.EnergyStorage;

import java.util.HashMap;
import java.util.Map;

/**
 * Gigaconstructor (Caritech 4): fabrica los gadgets y el portabaterías con lo que lleva el jugador y tiene dos huecos de
 * energía. El de <b>descargar</b> saca la energía de un objeto (una batería de Caritech, un objeto de Oritech…) y la guarda
 * en el Gigaconstructor; el de <b>cargar</b> la mete en otro objeto (un gadget, por ejemplo). La energía guardada es de cada
 * jugador y se conserva al cerrar. Solo se abre desde el CariPhone con una mesa de crafteo cerca.
 */
public class GigaconstructorMenu extends AbstractContainerMenu {
    public static final int DISCHARGE = 0;
    public static final int CHARGE = 1;
    /** Coordenadas de la pantalla (las usa también el cliente). */
    public static final int WIDTH = 256;
    public static final int HEIGHT = 214;
    public static final int INV_X = 48;
    public static final int INV_Y = 132;
    public static final int SLOT_X = 30;
    public static final int DISCHARGE_Y = 30;
    public static final int CHARGE_Y = 78;

    private final Container machine;
    private final ContainerData data;
    private final Player player;
    private final PlayerProfile profile;
    private final Runnable dirty;
    private final BlockPos table;
    private final double range;

    /** Lado del cliente. */
    public GigaconstructorMenu(int id, Inventory inventory) {
        this(id, inventory, null, () -> {
        }, null, 0);
    }

    /** Lado del servidor: la energía es la del perfil del jugador; la mesa tiene que seguir ahí y cerca. */
    public GigaconstructorMenu(int id, Inventory inventory, PlayerProfile profile, Runnable dirty, BlockPos table, double range) {
        super(ModMenus.GIGACONSTRUCTOR, id);
        this.player = inventory.player;
        this.profile = profile;
        this.dirty = dirty;
        this.table = table;
        this.range = range;
        this.machine = new SimpleContainer(2) {
            @Override
            public int getMaxStackSize() {
                return 1;
            }
        };
        this.data = new SimpleContainerData(2);
        addSlot(new Slot(machine, DISCHARGE, SLOT_X, DISCHARGE_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return EnergySlots.canDischarge(stack);
            }
        });
        addSlot(new Slot(machine, CHARGE, SLOT_X, CHARGE_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return EnergySlots.canCharge(stack);
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, INV_X + col * 18, INV_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, INV_X + col * 18, INV_Y + 58));
        }
        addDataSlots(data);
        sync();
    }

    /** Energía guardada (en el cliente, la que manda el servidor). */
    public long energy() {
        if (profile != null) {
            return profile.gigaEnergy();
        }
        return ((long) (data.get(1) & 0xFFFF) << 16) | (data.get(0) & 0xFFFF);
    }

    private void sync() {
        if (profile != null) {
            long e = profile.gigaEnergy();
            data.set(0, (int) (e & 0xFFFF));
            data.set(1, (int) ((e >> 16) & 0xFFFF));
        }
    }

    @Override
    public void broadcastChanges() {
        if (profile != null) {
            transfer();
            sync();
        }
        super.broadcastChanges();
    }

    /** Mueve energía: del hueco de descargar al Gigaconstructor y del Gigaconstructor al hueco de cargar. */
    private void transfer() {
        InventoryStorage storage = InventoryStorage.of(machine, null);
        long before = profile.gigaEnergy();
        long energy = before;
        if (!machine.getItem(DISCHARGE).isEmpty() && energy < GadgetRules.GIGA_BUFFER) {
            EnergyStorage from = EnergyStorage.ITEM.find(machine.getItem(DISCHARGE), ContainerItemContext.ofSingleSlot(storage.getSlot(DISCHARGE)));
            if (from != null && from.supportsExtraction()) {
                try (Transaction tx = Transaction.openOuter()) {
                    long got = from.extract(Math.min(GadgetRules.TRANSFER, GadgetRules.GIGA_BUFFER - energy), tx);
                    tx.commit();
                    energy += got;
                }
            }
        }
        if (!machine.getItem(CHARGE).isEmpty() && energy > 0) {
            EnergyStorage to = EnergyStorage.ITEM.find(machine.getItem(CHARGE), ContainerItemContext.ofSingleSlot(storage.getSlot(CHARGE)));
            if (to != null && to.supportsInsertion()) {
                try (Transaction tx = Transaction.openOuter()) {
                    long put = to.insert(Math.min(GadgetRules.TRANSFER, energy), tx);
                    tx.commit();
                    energy -= put;
                }
            }
        }
        if (energy != before) {
            profile.setGigaEnergy(energy);
            dirty.run();
        }
    }

    /** Botón {@code id}: fabricar la receta {@code id} de {@link GigaRecipes#ALL} con lo que lleva el jugador. */
    @Override
    public boolean clickMenuButton(Player who, int id) {
        if (profile == null || id < 0 || id >= GigaRecipes.ALL.size()) {
            return false;
        }
        GigaRecipes.Recipe recipe = GigaRecipes.ALL.get(id);
        Inventory inv = who.getInventory();
        if (!who.isCreative()) {
            Map<String, Integer> have = new HashMap<>();
            recipe.ingredients().keySet().forEach(item -> have.put(item, inv.countItem(item(item))));
            if (!GigaRecipes.canCraft(recipe, have)) {
                return false;
            }
            recipe.ingredients().forEach((item, count) -> remove(inv, item(item), count));
        }
        ItemStack result = new ItemStack(item(recipe.result()));
        if (!inv.add(result)) {
            who.drop(result, false);
        }
        who.level().playSound(null, who.blockPosition(), SoundEvents.SMITHING_TABLE_USE, SoundSource.PLAYERS, 0.8F, 1.1F);
        dirty.run();
        return true;
    }

    public static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    private static void remove(Inventory inv, Item item, int count) {
        int left = count;
        for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(item)) {
                int t = Math.min(left, s.getCount());
                s.shrink(t);
                left -= t;
            }
        }
    }

    @Override
    public ItemStack quickMoveStack(Player who, int index) {
        Slot slot = index >= 0 && index < this.slots.size() ? this.slots.get(index) : null;
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < 2) {
            if (!moveItemStackTo(stack, 2, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            // Las baterías, solo a descargar; lo demás (gadgets, objetos de otros mods), a cargar y, si no se puede, a descargar.
            boolean moved = stack.getItem() instanceof com.chicoestudioso.caricraft.item.BatteryBlockItem
                    ? moveItemStackTo(stack, DISCHARGE, DISCHARGE + 1, false)
                    : moveItemStackTo(stack, CHARGE, CHARGE + 1, false) || moveItemStackTo(stack, DISCHARGE, DISCHARGE + 1, false);
            if (!moved) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player who) {
        if (table == null) {
            return true;
        }
        return who.level().getBlockState(table).is(Blocks.CRAFTING_TABLE)
                && who.distanceToSqr(Vec3.atCenterOf(table)) <= (range + 1.5) * (range + 1.5);
    }

    @Override
    public void removed(Player who) {
        super.removed(who);
        if (profile != null) {
            clearContainer(who, machine);
        }
    }

    public Player player() {
        return player;
    }
}
