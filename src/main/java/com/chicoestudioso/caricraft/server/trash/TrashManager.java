package com.chicoestudioso.caricraft.server.trash;

import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.core.trash.TrashService;
import com.chicoestudioso.caricraft.integration.cobbledollars.CobbleDollarsBridge;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Papelera del inventario (servidor). El cliente dice qué hueco del menú abierto quiere tirar; el servidor lo
 * comprueba todo (menú, hueco, que se pueda coger, objetos protegidos), quita los objetos, paga la basura y guarda lo
 * último tirado para poder recuperarlo. Funciona con cualquier menú de contenedor, también los de Sophisticated
 * Backpacks, porque solo usa la API de {@link Slot}.
 */
public final class TrashManager {
    /** Lo último tirado por cada jugador (solo en memoria: se pierde al reiniciar, como en una papelera). */
    private record Batch(String itemId, List<ItemStack> stacks, long count, TrashService.Sale sale) {
    }

    private static final Map<UUID, Batch> LAST = new HashMap<>();
    /** Tope de vueltas al vaciar un hueco (los de mochilas pueden tener miles de objetos y soltarlos de 64 en 64). */
    private static final int MAX_TAKES = 4096;

    private TrashManager() {
    }

    public static void forget(UUID player) {
        LAST.remove(player);
    }

    /** Tira el montón del hueco {@code ref} («idMenú:hueco») o, con {@code all}, todos los de ese tipo de su contenedor. */
    public static ActionResult trashSlot(CaricraftServer mod, ServerPlayer player, String ref, boolean all) {
        if (!mod.core().trash().enabled()) {
            return ActionResult.fail("trash_closed");
        }
        int[] parsed = parse(ref);
        AbstractContainerMenu menu = player.containerMenu;
        if (parsed == null || menu.containerId != parsed[0] || parsed[1] < 0 || parsed[1] >= menu.slots.size()) {
            return ActionResult.fail("trash_stale");
        }
        Slot hovered = menu.getSlot(parsed[1]);
        if (!trashable(hovered, player)) {
            return ActionResult.fail("trash_not_here");
        }
        ItemStack sample = hovered.getItem().copy();
        String itemId = BuiltInRegistries.ITEM.getKey(sample.getItem()).toString();
        if (mod.core().trash().isProtected(itemId)) {
            return ActionResult.fail("trash_protected", itemId);
        }
        List<Slot> targets = new ArrayList<>();
        if (all) {
            for (Slot slot : menu.slots) {
                if (slot.container == hovered.container && trashable(slot, player)
                        && ItemStack.isSameItemSameComponents(slot.getItem(), sample)) {
                    targets.add(slot);
                }
            }
        } else {
            targets.add(hovered);
        }
        List<ItemStack> taken = new ArrayList<>();
        for (Slot slot : targets) {
            takeAll(slot, player, taken);
        }
        menu.broadcastChanges();
        return finish(mod, player, itemId, taken);
    }

    /** Tira lo que lleva el ratón (clic en el hueco de la papelera con un objeto cogido). */
    public static ActionResult trashCursor(CaricraftServer mod, ServerPlayer player, String containerId) {
        if (!mod.core().trash().enabled()) {
            return ActionResult.fail("trash_closed");
        }
        AbstractContainerMenu menu = player.containerMenu;
        if (!String.valueOf(menu.containerId).equals(containerId)) {
            return ActionResult.fail("trash_stale");
        }
        ItemStack carried = menu.getCarried();
        if (carried.isEmpty()) {
            return ActionResult.fail("trash_nothing");
        }
        String itemId = BuiltInRegistries.ITEM.getKey(carried.getItem()).toString();
        if (mod.core().trash().isProtected(itemId)) {
            return ActionResult.fail("trash_protected", itemId);
        }
        List<ItemStack> taken = List.of(carried.copy());
        menu.setCarried(ItemStack.EMPTY);
        menu.broadcastChanges();
        return finish(mod, player, itemId, taken);
    }

    /** Recupera lo último tirado y devuelve lo que se pagó por ello. */
    public static ActionResult undo(CaricraftServer mod, ServerPlayer player) {
        Batch batch = LAST.get(player.getUUID());
        if (batch == null) {
            return ActionResult.fail("trash_empty");
        }
        Party party = mod.core().partyOf(player.getUUID());
        if (party == null || !mod.core().trash().refund(party, batch.itemId(), batch.count(), batch.sale(), payer(player))) {
            long due = party == null ? batch.sale().paid() : mod.core().trash().refundCost(party, batch.sale());
            return ActionResult.fail("trash_undo_no_funds", due, currencyKey(batch.sale().currency()));
        }
        LAST.remove(player.getUUID());
        boolean dropped = false;
        for (ItemStack stack : batch.stacks()) {
            ItemStack rest = stack.copy();
            player.getInventory().add(rest);
            // Lo que no quepa se deja a los pies, en montones normales.
            while (!rest.isEmpty()) {
                player.drop(rest.split(rest.getMaxStackSize()), false);
                dropped = true;
            }
        }
        player.containerMenu.broadcastChanges();
        return ActionResult.ok(dropped ? "trash_restored_dropped" : "trash_restored", batch.count(), batch.itemId());
    }

    private static ActionResult finish(CaricraftServer mod, ServerPlayer player, String itemId, List<ItemStack> taken) {
        long count = taken.stream().mapToLong(ItemStack::getCount).sum();
        if (count <= 0) {
            return ActionResult.fail("trash_nothing");
        }
        Party party = mod.core().partyOf(player.getUUID());
        TrashService service = mod.core().trash();
        TrashService.Sale sale = party == null ? TrashService.Sale.free(service.currency(), false, false, false)
                : service.sell(party, itemId, count, payer(player));
        LAST.put(player.getUUID(), new Batch(itemId, taken, count, sale));
        if (sale.paid() > 0) {
            String key = sale.periodCapHit() ? "trash_sold_cap" : sale.exhausted() ? "trash_sold_last" : "trash_sold";
            return ActionResult.ok(key, count, itemId, sale.paid(), currencyKey(sale.currency()));
        }
        if (sale.junk() && sale.periodCapHit()) {
            return ActionResult.ok("trash_cap", count, itemId);
        }
        if (sale.junk() && sale.exhausted()) {
            return ActionResult.ok("trash_exhausted", count, itemId);
        }
        return ActionResult.ok("trash_done", count, itemId);
    }

    /** Vacía un hueco (puede tener más de un montón en las mochilas con mejoras de pila). */
    private static void takeAll(Slot slot, ServerPlayer player, List<ItemStack> out) {
        for (int i = 0; i < MAX_TAKES && slot.hasItem(); i++) {
            int before = slot.getItem().getCount();
            ItemStack taken = slot.safeTake(before, Integer.MAX_VALUE, player);
            if (taken.isEmpty()) {
                break;
            }
            out.add(taken);
            if (slot.hasItem() && slot.getItem().getCount() >= before) {
                break; // no ha bajado: no insistir
            }
        }
        slot.setChanged();
    }

    /** Huecos que se pueden tirar: con objeto, reales (no fantasma), que dejen coger y que no sean de resultado. */
    static boolean trashable(Slot slot, ServerPlayer player) {
        return slot.hasItem() && slot.isActive() && !slot.isFake() && !(slot instanceof ResultSlot)
                && slot.mayPickup(player) && slot.allowModification(player);
    }

    private static int[] parse(String ref) {
        if (ref == null) {
            return null;
        }
        String[] parts = ref.split(":");
        if (parts.length != 2) {
            return null;
        }
        try {
            return new int[]{Integer.parseInt(parts[0]), Integer.parseInt(parts[1])};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static TrashService.CobbleDollarPayer payer(ServerPlayer player) {
        return new TrashService.CobbleDollarPayer() {
            @Override
            public boolean pay(long amount) {
                return CobbleDollarsBridge.available() && CobbleDollarsBridge.add(player, amount);
            }

            @Override
            public boolean take(long amount) {
                return CobbleDollarsBridge.available() && CobbleDollarsBridge.remove(player, amount);
            }
        };
    }

    public static String currencyKey(TrashService.Currency currency) {
        return "caricraft.trash.currency." + currency.name().toLowerCase(java.util.Locale.ROOT);
    }

    /** Lo que ve el cliente: moneda, lo último tirado y lo que queda por sacar en el periodo. */
    public static PhoneSnapshot.TrashView view(CaricraftServer mod, ServerPlayer player, Party party) {
        TrashService service = mod.core().trash();
        Batch last = LAST.get(player.getUUID());
        return new PhoneSnapshot.TrashView(service.enabled(), service.currency().name().toLowerCase(java.util.Locale.ROOT),
                last == null ? "" : last.itemId(), last == null ? 0 : last.count(), last == null ? 0 : last.sale().paid(),
                party == null ? 0 : service.remainingThisPeriod(party), service.periodCap());
    }
}
