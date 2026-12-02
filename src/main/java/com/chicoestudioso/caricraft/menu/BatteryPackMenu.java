package com.chicoestudioso.caricraft.menu;

import com.chicoestudioso.caricraft.item.BatteryBlockItem;
import com.chicoestudioso.caricraft.item.BatteryPackItem;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Portabaterías abierto: cuatro huecos para baterías de Caritech (una por hueco) y el inventario. Lo que se mete se guarda
 * en el propio portabaterías; mientras está abierto no se puede mover el portabaterías de su hueco.
 */
public class BatteryPackMenu extends AbstractContainerMenu {
    public static final int WIDTH = 176;
    public static final int HEIGHT = 150;
    public static final int SLOTS_X = 53;
    public static final int SLOTS_Y = 24;
    public static final int INV_X = 8;
    public static final int INV_Y = 68;

    private final Container batteries;
    /** Hueco del inventario donde está el portabaterías (-1 en el cliente). */
    private final int packSlot;
    private final Inventory inventory;

    /** Lado del cliente. */
    public BatteryPackMenu(int id, Inventory inventory) {
        this(id, inventory, -1);
    }

    /** Lado del servidor: {@code packSlot} es el hueco del inventario del portabaterías (40 = mano izquierda). */
    public BatteryPackMenu(int id, Inventory inventory, int packSlot) {
        super(ModMenus.BATTERY_PACK, id);
        this.inventory = inventory;
        this.packSlot = packSlot;
        ItemStack pack = packSlot >= 0 ? inventory.getItem(packSlot) : ItemStack.EMPTY;
        this.batteries = new SimpleContainer(BatteryPackItem.SLOTS) {
            @Override
            public int getMaxStackSize() {
                return 1;
            }

            @Override
            public void setChanged() {
                super.setChanged();
                save();
            }
        };
        if (!pack.isEmpty()) {
            List<ItemStack> inside = BatteryPackItem.contents(pack);
            for (int i = 0; i < inside.size(); i++) {
                ((SimpleContainer) batteries).setItem(i, inside.get(i));
            }
        }
        for (int i = 0; i < BatteryPackItem.SLOTS; i++) {
            addSlot(new Slot(batteries, i, SLOTS_X + i * 18, SLOTS_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof BatteryBlockItem;
                }

                @Override
                public int getMaxStackSize(ItemStack stack) {
                    return 1;
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, INV_X + col * 18, INV_Y + row * 18) {
                    @Override
                    public boolean mayPickup(Player player) {
                        return getContainerSlot() != BatteryPackMenu.this.packSlot;
                    }
                });
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, INV_X + col * 18, INV_Y + 58) {
                @Override
                public boolean mayPickup(Player player) {
                    return getContainerSlot() != BatteryPackMenu.this.packSlot;
                }
            });
        }
    }

    private ItemStack pack() {
        if (packSlot < 0) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = inventory.getItem(packSlot);
        return stack.getItem() instanceof BatteryPackItem ? stack : ItemStack.EMPTY;
    }

    private void save() {
        ItemStack pack = pack();
        if (pack.isEmpty()) {
            return;
        }
        List<ItemStack> items = new ArrayList<>();
        for (int i = 0; i < batteries.getContainerSize(); i++) {
            items.add(batteries.getItem(i).copy());
        }
        BatteryPackItem.setContents(pack, items);
    }

    @Override
    public void clicked(int slotId, int button, ClickType type, Player player) {
        // El portabaterías no se mueve mientras está abierto (ni con las teclas numéricas ni con la de la otra mano).
        if (packSlot >= 0 && type == ClickType.SWAP && (button == packSlot || (button == 40 && packSlot == 40))) {
            return;
        }
        super.clicked(slotId, button, type, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = index >= 0 && index < slots.size() ? slots.get(index) : null;
        if (slot == null || !slot.hasItem() || !slot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int n = BatteryPackItem.SLOTS;
        if (index < n) {
            if (!moveItemStackTo(stack, n, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!(stack.getItem() instanceof BatteryBlockItem) || !moveItemStackTo(stack, 0, n, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    /** Botón 0: encender o apagar «cargar el inventario». */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        ItemStack pack = pack();
        if (id != 0 || pack.isEmpty()) {
            return false;
        }
        BatteryPackItem.setCharging(pack, !BatteryPackItem.charging(pack));
        return true;
    }

    /** Portabaterías abierto (en el cliente, el de la mano, para pintar su energía). */
    public ItemStack packStack() {
        if (packSlot >= 0) {
            return pack();
        }
        for (ItemStack stack : new ItemStack[]{inventory.player.getMainHandItem(), inventory.player.getOffhandItem()}) {
            if (stack.getItem() instanceof BatteryPackItem) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return packSlot < 0 || !pack().isEmpty();
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        save();
    }
}
