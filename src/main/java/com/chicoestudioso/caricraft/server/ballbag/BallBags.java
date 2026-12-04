package com.chicoestudioso.caricraft.server.ballbag;

import com.chicoestudioso.caricraft.core.ballbag.BallBagRules;
import com.chicoestudioso.caricraft.core.ballbag.BallLedger;
import com.chicoestudioso.caricraft.item.BallBagData;
import com.chicoestudioso.caricraft.item.BallBagData.BallKey;
import com.chicoestudioso.caricraft.item.BallBagItem;
import com.chicoestudioso.caricraft.menu.BallBagMenu;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/**
 * Lo que hace el servidor con la mochila de Poké Balls fuera de su ventana: abrirla, guardar las Poké Balls que se recogen
 * del suelo y rellenar la mano cuando se acaban las que llevas en ella. Nunca crea bolas: solo las mueve entre la mochila y
 * el inventario.
 */
public final class BallBags {
    private BallBags() {
    }

    /** Abre la ventana de la mochila que está en ese hueco del inventario (40 = mano izquierda). */
    public static void open(ServerPlayer player, int slot) {
        if (slot < 0 || slot >= player.getInventory().getContainerSize()) {
            return;
        }
        ItemStack bag = player.getInventory().getItem(slot);
        if (!(bag.getItem() instanceof BallBagItem) || bag.getCount() != 1) {
            return;
        }
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new BallBagMenu(id, inventory, slot), bag.getHoverName()));
    }

    /**
     * Abre la mochila al terminar el clic que la ha pedido (desde la ventana del inventario): abrir otra ventana en mitad de
     * un clic dejaría ese clic a medias.
     */
    public static void openLater(ServerPlayer player, int slot) {
        MinecraftServer server = player.server;
        server.tell(new TickTask(server.getTickCount(), () -> {
            if (!player.isRemoved() && player.containerMenu == player.inventoryMenu && player.containerMenu.getCarried().isEmpty()) {
                open(player, slot);
            }
        }));
    }

    /**
     * Al recoger un montón del suelo: si es de Poké Balls y el jugador lleva una mochila, entra en ella. Devuelve si se ha
     * guardado entero (el montón se queda vacío, como al meterlo en el inventario).
     */
    public static boolean absorbPickup(Player player, ItemStack stack) {
        if (player.level().isClientSide() || stack.isEmpty() || !BallBagData.accepts(stack) || !autoPickup()) {
            return false;
        }
        ItemStack bag = findBag(player.getInventory(), b -> true);
        if (bag.isEmpty()) {
            return false;
        }
        long moved = BallBagItem.store(bag, stack);
        if (moved <= 0) {
            return false;
        }
        stack.shrink((int) moved);
        player.getInventory().setChanged();
        return stack.isEmpty();
    }

    /**
     * Relleno de la mano: se han acabado las Poké Balls que llevabas en la mano y no hay más en el inventario, así que se saca
     * un montón igual de la mochila. Devuelve el montón (o vacío si ninguna mochila tiene de ese tipo).
     */
    public static ItemStack takeForHand(Player player, ItemStack spent) {
        if (!BallBagData.accepts(spent)) {
            return ItemStack.EMPTY;
        }
        BallKey key = BallKey.of(spent);
        ItemStack bag = findBag(player.getInventory(), b -> BallBagData.get(b).count(key, BallBagData.SAME) > 0);
        if (bag.isEmpty()) {
            return ItemStack.EMPTY;
        }
        BallLedger<BallKey> ledger = BallBagData.get(bag);
        int index = ledger.indexOf(key, BallBagData.SAME);
        ItemStack one = key.stack(1);
        if (one.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int count = BallBagRules.amount(BallBagRules.Take.STACK, ledger.entries().get(index).count(), one.getMaxStackSize());
        BallBagData.set(bag, ledger.take(index, count).ledger());
        return one.copyWithCount(count);
    }

    /** La primera mochila del inventario (mochila, barra rápida y mano secundaria) que cumple la condición, o vacío. */
    public static ItemStack findBag(Inventory inventory, Predicate<ItemStack> condition) {
        for (ItemStack stack : inventory.items) {
            if (stack.getItem() instanceof BallBagItem && condition.test(stack)) {
                return stack;
            }
        }
        for (ItemStack stack : inventory.offhand) {
            if (stack.getItem() instanceof BallBagItem && condition.test(stack)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static boolean autoPickup() {
        CaricraftServer mod = CaricraftServer.get();
        return mod == null || mod.core().config().ballBag.autoPickup;
    }
}
