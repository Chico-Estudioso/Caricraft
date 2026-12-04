package com.chicoestudioso.caricraft.menu;

import com.chicoestudioso.caricraft.block.entity.CaritechFurnaceBlockEntity;
import com.chicoestudioso.caricraft.core.caritech.FurnaceFunction;
import com.chicoestudioso.caricraft.core.caritech.FurnaceTier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;

/**
 * Pantalla del horno de Caritech: combustible a la izquierda, las líneas (entrada arriba, salida abajo) en el centro y la
 * energía a la derecha. Las líneas que no funden ahora se ven apagadas (se puede sacar lo que tengan, pero no meter). Las
 * del nivel que el horno no tiene no aparecen.
 */
public class CaritechFurnaceMenu extends AbstractContainerMenu {
    public static final int WIDTH = 200;
    public static final int HEIGHT = 204;
    public static final int FUEL_X = 8;
    public static final int FUEL_Y = 46;
    public static final int LANES_X = 30;
    public static final int INPUT_Y = 20;
    public static final int OUTPUT_Y = 58;
    public static final int ENERGY_X = 184;
    public static final int ENERGY_Y = 20;
    public static final int ENERGY_H = 54;
    public static final int INV_X = 20;
    public static final int INV_Y = 122;
    /** Primera línea de texto (modo) y el botón de sacar los módulos, a su derecha. */
    public static final int STATUS_Y = OUTPUT_Y + 22;
    /** Botón: sacar los módulos. */
    public static final int BUTTON_TAKE_MODULES = 0;

    private static final int PLAYER_START = CaritechFurnaceBlockEntity.SIZE;

    private final Container furnace;
    private final ContainerData data;
    private final CaritechFurnaceBlockEntity blockEntity;
    private final Player player;

    /** Lado del cliente. */
    public CaritechFurnaceMenu(int id, Inventory inventory) {
        this(id, inventory, null, new SimpleContainerData(CaritechFurnaceBlockEntity.DATA_COUNT));
    }

    /** Lado del servidor. */
    public CaritechFurnaceMenu(int id, Inventory inventory, CaritechFurnaceBlockEntity blockEntity, ContainerData data) {
        super(ModMenus.CARITECH_FURNACE, id);
        this.blockEntity = blockEntity;
        this.furnace = blockEntity != null ? blockEntity : new SimpleContainer(CaritechFurnaceBlockEntity.SIZE);
        this.data = data;
        this.player = inventory.player;
        checkContainerSize(furnace, CaritechFurnaceBlockEntity.SIZE);
        checkContainerDataCount(data, CaritechFurnaceBlockEntity.DATA_COUNT);
        addSlot(new Slot(furnace, CaritechFurnaceBlockEntity.FUEL, FUEL_X, FUEL_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return CaritechFurnaceBlockEntity.isFuel(stack);
            }

            @Override
            public boolean isActive() {
                return function() != FurnaceFunction.FACTORY || hasItem();
            }
        });
        for (int lane = 0; lane < FurnaceTier.MAX_LANES; lane++) {
            final int l = lane;
            addSlot(new Slot(furnace, CaritechFurnaceBlockEntity.INPUT + lane, LANES_X + lane * 18, INPUT_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return l < activeLanes() && smeltable(stack);
                }

                @Override
                public boolean isActive() {
                    return l < tierLanes();
                }
            });
        }
        for (int lane = 0; lane < FurnaceTier.MAX_LANES; lane++) {
            final int l = lane;
            addSlot(new Slot(furnace, CaritechFurnaceBlockEntity.OUTPUT + lane, LANES_X + lane * 18, OUTPUT_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }

                @Override
                public boolean isActive() {
                    return l < tierLanes();
                }

                @Override
                public void onTake(Player who, ItemStack stack) {
                    super.onTake(who, stack);
                    if (who instanceof ServerPlayer serverPlayer && blockEntity != null) {
                        blockEntity.popExperience(serverPlayer);
                    }
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, INV_X + col * 18, INV_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, INV_X + col * 18, INV_Y + 58));
        }
        addDataSlots(data);
    }

    // ------------------------------------------------------------------ datos (en el cliente, los que manda el servidor)

    private int value(int index) {
        return data.get(index) & 0xFFFF;
    }

    public long energy() {
        return ((long) value(1) << 16) | value(0);
    }

    public long capacity() {
        return ((long) value(3) << 16) | value(2);
    }

    /** Lo que queda del combustible que arde, de 0 a 1000. */
    public int burn() {
        return value(4);
    }

    public FurnaceFunction function() {
        return FurnaceFunction.byOrdinal(value(5));
    }

    public int activeLanes() {
        return value(6);
    }

    public FurnaceTier tier() {
        return FurnaceTier.byOrdinal(value(7));
    }

    /** Líneas que tiene el horno con su nivel (las que se ven). */
    public int tierLanes() {
        return tier().lanes();
    }

    public int speedUpgrades() {
        return value(8);
    }

    public int efficiencyUpgrades() {
        return value(9);
    }

    public int capacityUpgrades() {
        return value(10);
    }

    /** Progreso de la línea, de 0 a 1000. */
    public int progress(int lane) {
        return value(11 + lane);
    }

    /** E/t que gasta (fábrica) o genera (generador); con combustible, los ticks que tarda cada objeto. */
    public long rate() {
        return ((long) value(20) << 16) | value(19);
    }

    private boolean smeltable(ItemStack stack) {
        if (blockEntity != null) {
            return blockEntity.smeltable(stack);
        }
        return !stack.isEmpty() && player.level().getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(stack), player.level()).isPresent();
    }

    // ------------------------------------------------------------------ acciones

    @Override
    public boolean clickMenuButton(Player who, int id) {
        if (id != BUTTON_TAKE_MODULES || blockEntity == null) {
            return false;
        }
        for (ItemStack module : blockEntity.takeUpgrades()) {
            if (!who.getInventory().add(module)) {
                who.drop(module, false);
            }
        }
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player who, int index) {
        Slot slot = index >= 0 && index < slots.size() ? slots.get(index) : null;
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < PLAYER_START) {
            if (!moveItemStackTo(stack, PLAYER_START, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
            slot.onQuickCraft(stack, copy);
        } else {
            boolean moved = false;
            if (function() != FurnaceFunction.FACTORY && CaritechFurnaceBlockEntity.isFuel(stack)) {
                moved = moveItemStackTo(stack, 0, 1, false);
            }
            int lanes = activeLanes();
            if (!moved && lanes > 0 && smeltable(stack)) {
                moved = moveItemStackTo(stack, 1, 1 + lanes, false);
            }
            if (!moved) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == copy.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(who, stack);
        return copy;
    }

    @Override
    public boolean stillValid(Player who) {
        return furnace.stillValid(who);
    }
}
