package com.chicoestudioso.caricraft.menu;

import com.chicoestudioso.caricraft.core.belt.BeltRules;
import com.chicoestudioso.caricraft.item.ToolBeltData;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.NonNullList;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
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
 * Cinturón de herramientas abierto: sus huecos (de 2 a 9, centrados en una fila) y el inventario. Lo que se mete se guarda en
 * el propio cinturón, sea el puesto o uno del inventario; mientras está abierto, ese cinturón no se puede mover de su hueco.
 */
public class ToolBeltMenu extends AbstractContainerMenu {
    public static final int WIDTH = 176;
    public static final int HEIGHT = 132;
    public static final int BELT_Y = 18;
    public static final int INV_X = 8;
    public static final int INV_Y = 49;

    /** Qué cinturón se abre y cuántos huecos tiene (el cliente lo necesita para colocar los huecos). */
    public record Data(int source, int slots) {
        public static final StreamCodec<ByteBuf, Data> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Data::source,
                ByteBufCodecs.VAR_INT, Data::slots,
                Data::new);
    }

    private final Inventory inventory;
    /** {@link ToolBeltData#SOURCE_WORN} o el hueco del inventario donde está el cinturón. */
    private final int source;
    private final int beltSlots;
    private final SimpleContainer tools;

    public ToolBeltMenu(int id, Inventory inventory, Data data) {
        super(ModMenus.TOOL_BELT, id);
        this.inventory = inventory;
        this.source = data.source();
        this.beltSlots = BeltRules.clampSlots(data.slots());
        this.tools = new SimpleContainer(beltSlots) {
            @Override
            public void setChanged() {
                super.setChanged();
                save();
            }
        };
        if (!inventory.player.level().isClientSide()) {
            NonNullList<ItemStack> inside = ToolBeltData.contents(belt());
            for (int i = 0; i < inside.size() && i < beltSlots; i++) {
                tools.setItem(i, inside.get(i));
            }
        }
        int beltX = slotX(0, beltSlots);
        for (int i = 0; i < beltSlots; i++) {
            addSlot(new Slot(tools, i, beltX + i * 18, BELT_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return ToolBeltData.fits(stack);
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new LockedSlot(inventory, col + row * 9 + 9, INV_X + col * 18, INV_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new LockedSlot(inventory, col, INV_X + col * 18, INV_Y + 58));
        }
    }

    /** X del primer hueco del cinturón para que la fila quede centrada en la ventana. */
    public static int slotX(int index, int slots) {
        return INV_X + (9 - slots) * 9 + index * 18;
    }

    public int beltSlots() {
        return beltSlots;
    }

    /** El cinturón abierto (vacío si ya no está donde estaba). */
    private ItemStack belt() {
        return ToolBeltData.beltAt(inventory.player, source);
    }

    private void save() {
        if (inventory.player.level().isClientSide()) {
            return;
        }
        ItemStack belt = belt();
        if (belt.isEmpty()) {
            return;
        }
        List<ItemStack> items = new ArrayList<>();
        for (int i = 0; i < tools.getContainerSize(); i++) {
            items.add(tools.getItem(i));
        }
        if (source == ToolBeltData.SOURCE_WORN) {
            ItemStack copy = belt.copy();
            ToolBeltData.setContents(copy, items);
            ToolBeltData.setWorn(inventory.player, copy);
        } else {
            ToolBeltData.setContents(belt, items);
            inventory.setChanged();
        }
    }

    @Override
    public void clicked(int slotId, int button, ClickType type, Player player) {
        // El cinturón abierto no se mueve (ni con las teclas numéricas ni con la de la otra mano).
        if (source >= 0 && type == ClickType.SWAP && (button == source || (button == 40 && source == Inventory.SLOT_OFFHAND))) {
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
        if (index < beltSlots) {
            if (!moveItemStackTo(stack, beltSlots, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!ToolBeltData.fits(stack) || !moveItemStackTo(stack, 0, beltSlots, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return !belt().isEmpty();
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        save();
    }

    /** Hueco del inventario que no deja sacar el cinturón abierto. */
    private class LockedSlot extends Slot {
        LockedSlot(Inventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean mayPickup(Player player) {
            return getContainerSlot() != source;
        }
    }
}
