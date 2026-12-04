package com.chicoestudioso.caricraft.menu;

import com.chicoestudioso.caricraft.core.ballbag.BallBagRules;
import com.chicoestudioso.caricraft.core.ballbag.BallBagRules.Take;
import com.chicoestudioso.caricraft.core.ballbag.BallLedger;
import com.chicoestudioso.caricraft.item.BallBagData;
import com.chicoestudioso.caricraft.item.BallBagData.BallKey;
import com.chicoestudioso.caricraft.item.BallBagItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Mochila de Poké Balls abierta: una ventana de cofre grande (6 filas) con un hueco por tipo de bola y el inventario debajo.
 * Cada hueco enseña un tipo y cuántas hay, sin límite; si hay más de 54 tipos, hay páginas. Los huecos de arriba no son
 * huecos de verdad: todos sus clics los resuelve el servidor contra lo que guarda la mochila (Mayús + clic saca un montón de
 * 64 al inventario, clic con Poké Balls en el ratón las guarda…), así que no se puede sacar más de lo que hay. Mientras está
 * abierta, la mochila no se puede mover de su hueco.
 */
public class BallBagMenu extends AbstractContainerMenu {
    public static final int ROWS = 6;
    public static final int COLUMNS = 9;
    /** Tipos por página (los huecos de arriba). */
    public static final int VIEW = ROWS * COLUMNS;
    public static final int WIDTH = 176;
    public static final int HEIGHT = 114 + ROWS * 18;
    public static final int VIEW_X = 8;
    public static final int VIEW_Y = 18;
    public static final int INV_X = 8;
    public static final int INV_Y = VIEW_Y + ROWS * 18 + 13;

    /** Botones: guardar todas las del inventario, página anterior y página siguiente. */
    public static final int BUTTON_STORE_ALL = 0;
    public static final int BUTTON_PREVIOUS = 1;
    public static final int BUTTON_NEXT = 2;

    private static final int DATA_BAG_SLOT = 0;
    private static final int DATA_PAGE = 1;

    private final Inventory inventory;
    private final SimpleContainer view = new SimpleContainer(VIEW);
    /** 0: hueco del inventario de la mochila + 1 (0 mientras el cliente no lo sabe); 1: página. */
    private final ContainerData data = new SimpleContainerData(2);
    /** Lo que enseñan ahora los huecos de arriba (en el servidor). */
    private BallLedger<BallKey> shown;
    private int shownPage = -1;

    /** Lado del cliente: el hueco de la mochila y la página llegan del servidor. */
    public BallBagMenu(int id, Inventory inventory) {
        this(id, inventory, -1);
    }

    /** Lado del servidor: {@code bagSlot} es el hueco del inventario de la mochila (40 = mano izquierda). */
    public BallBagMenu(int id, Inventory inventory, int bagSlot) {
        super(ModMenus.BALL_BAG, id);
        this.inventory = inventory;
        data.set(DATA_BAG_SLOT, bagSlot + 1);
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLUMNS; col++) {
                addSlot(new TypeSlot(view, col + row * COLUMNS, VIEW_X + col * 18, VIEW_Y + row * 18));
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new PlayerSlot(inventory, col + row * 9 + 9, INV_X + col * 18, INV_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new PlayerSlot(inventory, col, INV_X + col * 18, INV_Y + 58));
        }
        addDataSlots(data);
        if (bagSlot >= 0) {
            refresh();
        }
    }

    // ------------------------------------------------------------------ estado

    /** Hueco del inventario de la mochila, o -1 si aún no se sabe (en el cliente, antes de que llegue). */
    public int bagSlot() {
        return data.get(DATA_BAG_SLOT) - 1;
    }

    public int page() {
        return data.get(DATA_PAGE);
    }

    /** La mochila abierta, o vacío si ya no está en su hueco. */
    public ItemStack bag() {
        int slot = bagSlot();
        if (slot < 0 || slot >= inventory.getContainerSize()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = inventory.getItem(slot);
        return stack.getItem() instanceof BallBagItem ? stack : ItemStack.EMPTY;
    }

    public BallLedger<BallKey> ledger() {
        return BallBagData.get(bag());
    }

    public int pages() {
        return BallBagRules.pages(ledger().types(), VIEW);
    }

    /** Cuántas bolas hay guardadas del tipo que enseña ese montón. */
    public long stored(ItemStack shownStack) {
        return shownStack.isEmpty() ? 0 : ledger().count(BallKey.of(shownStack), BallBagData.SAME);
    }

    /** Vuelve a llenar los huecos de arriba con la página actual (solo en el servidor). */
    private void refresh() {
        BallLedger<BallKey> ledger = ledger();
        int page = BallBagRules.clampPage(page(), ledger.types(), VIEW);
        data.set(DATA_PAGE, page);
        List<BallLedger.Entry<BallKey>> entries = ledger.entries();
        for (int i = 0; i < VIEW; i++) {
            int index = page * VIEW + i;
            view.setItem(i, index < entries.size() ? entries.get(index).key().stack(1) : ItemStack.EMPTY);
        }
        shown = ledger;
        shownPage = page;
    }

    @Override
    public void broadcastChanges() {
        // Lo guardado puede cambiar con la ventana abierta (al recoger Poké Balls del suelo, por ejemplo).
        if (inventory.player instanceof ServerPlayer && (ledger() != shown || page() != shownPage)) {
            refresh();
        }
        super.broadcastChanges();
    }

    // ------------------------------------------------------------------ clics

    @Override
    public void clicked(int slotId, int button, ClickType type, Player player) {
        int bagSlot = bagSlot();
        // La mochila no se mueve mientras está abierta (ni con las teclas numéricas ni con la de la otra mano).
        if (bagSlot >= 0 && type == ClickType.SWAP && button == bagSlot) {
            return;
        }
        if (slotId >= 0 && slotId < VIEW) {
            // Lo decide el servidor; el cliente espera a que le diga cómo queda.
            if (player instanceof ServerPlayer serverPlayer && !bag().isEmpty()) {
                clickType(slotId, button, type, serverPlayer);
            }
            return;
        }
        super.clicked(slotId, button, type, player);
    }

    private void clickType(int slotId, int button, ClickType type, ServerPlayer player) {
        switch (type) {
            case PICKUP -> {
                ItemStack carried = getCarried();
                if (carried.isEmpty()) {
                    setCarried(takeOut(slotId, button == 0 ? Take.STACK : Take.HALF, player));
                } else if (BallBagData.accepts(carried)) {
                    storeFromCursor(button == 0 ? carried.getCount() : 1, player);
                }
            }
            case QUICK_MOVE -> {
                // Mayús + clic: un montón (o lo que quede) al inventario; lo que no quepa se queda en la mochila.
                ItemStack out = takeOut(slotId, Take.STACK, player);
                if (!out.isEmpty()) {
                    moveItemStackTo(out, VIEW, slots.size(), true);
                    putBack(out);
                }
            }
            case SWAP -> swap(slotId, button, player);
            case THROW -> {
                if (getCarried().isEmpty()) {
                    ItemStack out = takeOut(slotId, button == 0 ? Take.ONE : Take.STACK, player);
                    if (!out.isEmpty()) {
                        player.drop(out, true);
                    }
                }
            }
            case CLONE -> {
                ItemStack shown = view.getItem(slotId);
                if (player.hasInfiniteMaterials() && getCarried().isEmpty() && !shown.isEmpty()) {
                    setCarried(shown.copyWithCount(shown.getMaxStackSize()));
                }
            }
            default -> {
            }
        }
    }

    /** Tecla numérica (o la de la otra mano) sobre un tipo: deja un montón en ese hueco; si había Poké Balls, se guardan antes. */
    private void swap(int slotId, int target, ServerPlayer player) {
        boolean hotbar = target >= 0 && target < Inventory.getSelectionSize();
        if (!hotbar && target != Inventory.SLOT_OFFHAND || target == bagSlot()) {
            return;
        }
        ItemStack there = inventory.getItem(target);
        if (!there.isEmpty()) {
            if (!BallBagData.accepts(there)) {
                return;
            }
            there.shrink((int) BallBagItem.store(bag(), there));
            if (!there.isEmpty()) {
                // Solo pasaría con más de 9 trillones de un tipo: se queda lo que había.
                return;
            }
            inventory.setItem(target, ItemStack.EMPTY);
        }
        ItemStack out = takeOut(slotId, Take.STACK, player);
        if (!out.isEmpty()) {
            inventory.setItem(target, out);
        }
    }

    /** Saca bolas del tipo que enseña ese hueco. Devuelve el montón sacado (vacío si no había). */
    private ItemStack takeOut(int slotId, Take take, ServerPlayer player) {
        ItemStack bag = bag();
        ItemStack shownStack = view.getItem(slotId);
        if (bag.isEmpty() || shownStack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        BallKey key = BallKey.of(shownStack);
        BallLedger<BallKey> ledger = BallBagData.get(bag);
        int index = ledger.indexOf(key, BallBagData.SAME);
        if (index < 0) {
            return ItemStack.EMPTY;
        }
        int amount = BallBagRules.amount(take, ledger.entries().get(index).count(), shownStack.getMaxStackSize());
        BallLedger.Change<BallKey> change = ledger.take(index, amount);
        if (change.moved() <= 0) {
            return ItemStack.EMPTY;
        }
        BallBagData.set(bag, change.ledger());
        sound(player, SoundEvents.BUNDLE_REMOVE_ONE);
        return key.stack((int) change.moved());
    }

    /** Lo que no ha cabido vuelve a la mochila. */
    private void putBack(ItemStack rest) {
        if (!rest.isEmpty()) {
            long moved = BallBagItem.store(bag(), rest);
            rest.shrink((int) moved);
        }
    }

    private void storeFromCursor(int amount, ServerPlayer player) {
        ItemStack carried = getCarried();
        long moved = BallBagItem.store(bag(), carried.copyWithCount(Math.min(amount, carried.getCount())));
        if (moved > 0) {
            carried.shrink((int) moved);
            setCarried(carried.isEmpty() ? ItemStack.EMPTY : carried);
            sound(player, SoundEvents.BUNDLE_INSERT);
        }
    }

    /** Mayús + clic en el inventario: las Poké Balls van a la mochila; lo demás no se mueve. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < VIEW || index >= slots.size() || !(player instanceof ServerPlayer serverPlayer)) {
            return ItemStack.EMPTY;
        }
        Slot slot = slots.get(index);
        ItemStack stack = slot.getItem();
        ItemStack bag = bag();
        if (bag.isEmpty() || !slot.mayPickup(player) || !BallBagData.accepts(stack)) {
            return ItemStack.EMPTY;
        }
        long moved = BallBagItem.store(bag, stack);
        if (moved > 0) {
            stack.shrink((int) moved);
            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            sound(serverPlayer, SoundEvents.BUNDLE_INSERT);
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        ItemStack bag = bag();
        if (bag.isEmpty() || !(player instanceof ServerPlayer serverPlayer)) {
            return false;
        }
        switch (id) {
            case BUTTON_STORE_ALL -> {
                long moved = storeAll(bag);
                if (moved > 0) {
                    sound(serverPlayer, SoundEvents.BUNDLE_INSERT);
                }
            }
            case BUTTON_PREVIOUS -> data.set(DATA_PAGE, BallBagRules.clampPage(page() - 1, ledger().types(), VIEW));
            case BUTTON_NEXT -> data.set(DATA_PAGE, BallBagRules.clampPage(page() + 1, ledger().types(), VIEW));
            default -> {
                return false;
            }
        }
        return true;
    }

    /** Guarda todas las Poké Balls del inventario y de la otra mano (menos la mochila misma). */
    private long storeAll(ItemStack bag) {
        long total = 0;
        int bagSlot = bagSlot();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            boolean storage = i < Inventory.INVENTORY_SIZE || i == Inventory.SLOT_OFFHAND;
            ItemStack stack = inventory.getItem(i);
            if (!storage || i == bagSlot || !BallBagData.accepts(stack)) {
                continue;
            }
            long moved = BallBagItem.store(bag, stack);
            if (moved > 0) {
                stack.shrink((int) moved);
                total += moved;
                if (stack.isEmpty()) {
                    inventory.setItem(i, ItemStack.EMPTY);
                }
            }
        }
        if (total > 0) {
            inventory.setChanged();
        }
        return total;
    }

    private static void sound(ServerPlayer player, SoundEvent sound) {
        player.playNotifySound(sound, SoundSource.PLAYERS, 0.8F, 0.8F + player.getRandom().nextFloat() * 0.4F);
    }

    @Override
    public boolean stillValid(Player player) {
        return bagSlot() < 0 || !bag().isEmpty();
    }

    // ------------------------------------------------------------------ huecos

    /** Hueco de un tipo de bola: solo enseña; los clics van por {@link #clicked}. */
    public static final class TypeSlot extends Slot {
        TypeSlot(SimpleContainer view, int index, int x, int y) {
            super(view, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }
    }

    /** Hueco del inventario: el de la mochila abierta no se puede tocar. */
    private final class PlayerSlot extends Slot {
        PlayerSlot(Inventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean mayPickup(Player player) {
            return getContainerSlot() != bagSlot() && super.mayPickup(player);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return getContainerSlot() != bagSlot() && super.mayPlace(stack);
        }
    }
}
