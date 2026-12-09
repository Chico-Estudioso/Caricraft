package com.chicoestudioso.caricraft.server.belt;

import com.chicoestudioso.caricraft.core.belt.BeltRules;
import com.chicoestudioso.caricraft.item.ToolBeltData;
import com.chicoestudioso.caricraft.item.ToolBeltItem;
import com.chicoestudioso.caricraft.menu.ToolBeltMenu;
import com.chicoestudioso.caricraft.network.ToolBeltPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;

import java.util.List;

/**
 * Lo que hace el servidor con el cinturón de herramientas: cambiar lo de la mano por un hueco del cinturón, ponerse o quitarse
 * el cinturón, abrir su ventana y soltar el cinturón puesto al morir (salvo con keepInventory). Nunca crea objetos: solo los
 * mueve entre la mano, el cinturón y el inventario.
 */
public final class ToolBelts {
    private ToolBelts() {
    }

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(ToolBeltPayload.TYPE, (payload, context) -> handle(context.player(), payload));
    }

    private static void handle(ServerPlayer player, ToolBeltPayload payload) {
        if (player.isSpectator() || !player.isAlive()) {
            return;
        }
        switch (payload.op()) {
            case ToolBeltPayload.SWAP -> swap(player, payload.value());
            case ToolBeltPayload.CURSOR -> cursor(player, payload.value());
            case ToolBeltPayload.OPEN_WORN -> open(player, ToolBeltData.SOURCE_WORN);
            default -> {
            }
        }
    }

    /** Menú radial: cambia lo de la mano derecha por el hueco {@code slot} del cinturón que se usa con la tecla. */
    public static void swap(ServerPlayer player, int slot) {
        // Solo sin ventanas abiertas: el menú radial es del cliente y no abre ninguna en el servidor.
        if (player.containerMenu != player.inventoryMenu) {
            return;
        }
        Inventory inventory = player.getInventory();
        int source = ToolBeltData.findSource(player);
        if (source == ToolBeltData.SOURCE_NONE) {
            tell(player, "caricraft.tool_belt.none", ChatFormatting.RED);
            return;
        }
        if (source == inventory.selected) {
            tell(player, "caricraft.tool_belt.in_hand", ChatFormatting.RED);
            return;
        }
        ItemStack belt = ToolBeltData.beltAt(player, source);
        List<ItemStack> items = ToolBeltData.contents(belt);
        if (slot < 0 || slot >= items.size()) {
            return;
        }
        ItemStack hand = player.getMainHandItem();
        ItemStack tool = items.get(slot);
        int free = inventory.getFreeSlot();
        BeltRules.Move move = BeltRules.plan(hand.isEmpty(), ToolBeltData.fits(hand), tool.isEmpty(), free >= 0);
        switch (move) {
            case NOTHING -> {
                return;
            }
            case REFUSE_NOT_ALLOWED -> {
                tell(player, "caricraft.tool_belt.not_allowed", ChatFormatting.RED);
                return;
            }
            case REFUSE_NO_ROOM -> {
                tell(player, "caricraft.tool_belt.no_room", ChatFormatting.RED);
                return;
            }
            case STASH_AND_TAKE -> {
                inventory.setItem(free, hand.copy());
                items.set(slot, ItemStack.EMPTY);
            }
            default -> items.set(slot, hand.copy());
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, tool.copy());
        save(player, source, belt, items);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER.value(),
                SoundSource.PLAYERS, 0.4F, 1.4F);
    }

    private static void save(ServerPlayer player, int source, ItemStack belt, List<ItemStack> items) {
        if (source == ToolBeltData.SOURCE_WORN) {
            ItemStack copy = belt.copy();
            ToolBeltData.setContents(copy, items);
            ToolBeltData.setWorn(player, copy);
        } else {
            ToolBeltData.setContents(belt, items);
            player.getInventory().setChanged();
        }
    }

    /**
     * Hueco del cinturón puesto, junto al inventario: con un cinturón en el ratón, te lo pones (y el que llevabas pasa al
     * ratón); con el ratón vacío, te lo quitas.
     */
    public static void cursor(ServerPlayer player, int containerId) {
        AbstractContainerMenu menu = player.containerMenu;
        if (menu != player.inventoryMenu || menu.containerId != containerId) {
            return;
        }
        ItemStack carried = menu.getCarried();
        if (!carried.isEmpty() && (!(carried.getItem() instanceof ToolBeltItem) || carried.getCount() != 1)) {
            return;
        }
        ItemStack worn = ToolBeltData.worn(player).copy();
        if (carried.isEmpty() && worn.isEmpty()) {
            return;
        }
        ToolBeltData.setWorn(player, carried.copy());
        menu.setCarried(worn);
        menu.broadcastChanges();
        equipSound(player);
    }

    /** Mayús + clic derecho con un cinturón en la mano: te lo pones (y el que llevabas ocupa su sitio en la mano). */
    public static void wearFrom(ServerPlayer player, int slot) {
        Inventory inventory = player.getInventory();
        if (slot < 0 || slot >= inventory.getContainerSize()) {
            return;
        }
        ItemStack belt = inventory.getItem(slot);
        if (!(belt.getItem() instanceof ToolBeltItem) || belt.getCount() != 1) {
            return;
        }
        ItemStack worn = ToolBeltData.worn(player).copy();
        ToolBeltData.setWorn(player, belt.copy());
        inventory.setItem(slot, worn);
        equipSound(player);
        tell(player, worn.isEmpty() ? "caricraft.tool_belt.worn" : "caricraft.tool_belt.worn_swapped", ChatFormatting.GREEN);
    }

    /** Abre la ventana del cinturón de esa fuente (el puesto o un hueco del inventario). */
    public static void open(ServerPlayer player, int source) {
        ItemStack belt = ToolBeltData.beltAt(player, source);
        if (belt.isEmpty() || belt.getCount() != 1) {
            if (source == ToolBeltData.SOURCE_WORN) {
                tell(player, "caricraft.tool_belt.none_worn", ChatFormatting.RED);
            }
            return;
        }
        ToolBeltMenu.Data data = new ToolBeltMenu.Data(source, ToolBeltData.slots(belt));
        Component title = belt.getHoverName();
        player.openMenu(new ExtendedScreenHandlerFactory<ToolBeltMenu.Data>() {
            @Override
            public ToolBeltMenu.Data getScreenOpeningData(ServerPlayer opener) {
                return data;
            }

            @Override
            public Component getDisplayName() {
                return title;
            }

            @Override
            public AbstractContainerMenu createMenu(int id, Inventory inventory, Player opener) {
                return new ToolBeltMenu(id, inventory, data);
            }
        });
    }

    /**
     * Al morir (dentro de la muerte, así que las lápidas lo recogen como lo demás): sin keepInventory, el cinturón puesto cae
     * al suelo con todo lo que lleva; con keepInventory se queda puesto al reaparecer.
     */
    public static void onDeathDrops(ServerPlayer player) {
        if (player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
            return;
        }
        ItemStack worn = ToolBeltData.worn(player);
        if (worn.isEmpty()) {
            return;
        }
        ToolBeltData.setWorn(player, ItemStack.EMPTY);
        player.drop(worn.copy(), true, false);
    }

    private static void equipSound(ServerPlayer player) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER.value(),
                SoundSource.PLAYERS, 0.8F, 1.0F);
    }

    private static void tell(ServerPlayer player, String key, ChatFormatting color) {
        player.displayClientMessage(Component.translatable(key).withStyle(color), true);
    }
}
