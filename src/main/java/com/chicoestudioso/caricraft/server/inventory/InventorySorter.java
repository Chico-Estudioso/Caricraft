package com.chicoestudioso.caricraft.server.inventory;

import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.inventory.InventorySort;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ShulkerBoxSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Ordena el inventario al que pertenece un hueco del menú abierto: el del jugador (sin la barra rápida ni la armadura)
 * o el del cofre, barril, caja de shulker… Solo toca huecos normales: los de otros mods con reglas propias (mochilas de
 * Sophisticated, que ya traen su orden) se dejan como están. Lo decide todo el servidor.
 */
public final class InventorySorter {
    /** Huecos mínimos para que tenga sentido ordenar. */
    private static final int MIN_SLOTS = 5;

    private InventorySorter() {
    }

    /** Ordena el inventario del hueco {@code ref} («idMenú:hueco»). Devuelve {@code null} si todo ha ido bien. */
    public static ActionResult sort(ServerPlayer player, String ref) {
        int[] parsed = parse(ref);
        AbstractContainerMenu menu = player.containerMenu;
        if (parsed == null || menu.containerId != parsed[0] || parsed[1] < 0 || parsed[1] >= menu.slots.size()) {
            return ActionResult.fail("sort_stale");
        }
        if (!menu.getCarried().isEmpty()) {
            return ActionResult.fail("sort_carrying");
        }
        List<Slot> group = group(menu, menu.getSlot(parsed[1]));
        if (group.size() < MIN_SLOTS) {
            return ActionResult.fail("sort_unsupported");
        }
        for (Slot slot : group) {
            if (!sortable(slot, player)) {
                return ActionResult.fail("sort_unsupported");
            }
        }
        List<ItemStack> items = new ArrayList<>(group.size());
        List<InventorySort.Stack> stacks = new ArrayList<>(group.size());
        List<ItemStack> kinds = new ArrayList<>();
        for (Slot slot : group) {
            ItemStack stack = slot.getItem().copy();
            items.add(stack);
            if (stack.isEmpty()) {
                stacks.add(null);
                continue;
            }
            int kind = -1;
            for (int k = 0; k < kinds.size(); k++) {
                if (ItemStack.isSameItemSameComponents(kinds.get(k), stack)) {
                    kind = k;
                    break;
                }
            }
            if (kind < 0) {
                kinds.add(stack);
                kind = kinds.size() - 1;
            }
            stacks.add(new InventorySort.Stack("g" + kind, sortKey(stack, kind), stack.getCount(),
                    Math.min(stack.getMaxStackSize(), slot.getMaxStackSize(stack))));
        }
        List<InventorySort.Placement> plan = InventorySort.plan(stacks, group.size());
        if (plan == null) {
            return ActionResult.fail("sort_full");
        }
        // Comprobar antes de tocar nada que cada hueco acepta lo que le toca.
        for (int i = 0; i < group.size(); i++) {
            InventorySort.Placement placement = plan.get(i);
            if (!placement.empty() && !group.get(i).mayPlace(items.get(placement.source()))) {
                return ActionResult.fail("sort_unsupported");
            }
        }
        for (int i = 0; i < group.size(); i++) {
            InventorySort.Placement placement = plan.get(i);
            group.get(i).set(placement.empty() ? ItemStack.EMPTY : items.get(placement.source()).copyWithCount(placement.count()));
        }
        menu.broadcastChanges();
        return null;
    }

    /** Huecos del mismo inventario que {@code target}. Del jugador, solo los 27 de la mochila (sin barra rápida ni armadura). */
    static List<Slot> group(AbstractContainerMenu menu, Slot target) {
        List<Slot> group = new ArrayList<>();
        boolean player = target.container instanceof Inventory;
        for (Slot slot : menu.slots) {
            if (slot.container != target.container) {
                continue;
            }
            if (player && (slot.getContainerSlot() < Inventory.getSelectionSize() || slot.getContainerSlot() >= Inventory.INVENTORY_SIZE)) {
                continue;
            }
            group.add(slot);
        }
        return group;
    }

    private static boolean sortable(Slot slot, ServerPlayer player) {
        boolean plain = slot.getClass() == Slot.class || slot.getClass() == ShulkerBoxSlot.class;
        return plain && slot.isActive() && !slot.isFake() && slot.mayPickup(player) && slot.allowModification(player);
    }

    /**
     * Orden: herramientas, armas y armaduras; luego bloques; luego comida; luego el resto. Dentro de cada parte, primero
     * Minecraft y después cada mod, y por nombre de objeto.
     */
    static String sortKey(ItemStack stack, int kind) {
        int part = stack.isDamageableItem() ? 0 : stack.getItem() instanceof BlockItem ? 1 : stack.has(DataComponents.FOOD) ? 2 : 3;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String namespace = id.getNamespace().equals("minecraft") ? "0" : "1" + id.getNamespace();
        return part + "|" + namespace + "|" + id.getPath() + "|" + String.format("%04d", kind);
    }

    private static int[] parse(String ref) {
        if (ref == null) {
            return null;
        }
        int colon = ref.indexOf(':');
        if (colon <= 0) {
            return null;
        }
        try {
            return new int[]{Integer.parseInt(ref.substring(0, colon)), Integer.parseInt(ref.substring(colon + 1))};
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
