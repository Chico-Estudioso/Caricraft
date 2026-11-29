package com.chicoestudioso.caricraft.server.elite;

import com.chicoestudioso.caricraft.core.elite.ExchangeService;
import com.chicoestudioso.caricraft.integration.cobbledollars.CobbleDollarsBridge;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.OptionalLong;

/** Esmeraldas del inventario y CobbleDollars de un jugador, para el cambio de monedas. */
public final class ServerPurse implements ExchangeService.Purse {
    private final ServerPlayer player;

    public ServerPurse(ServerPlayer player) {
        this.player = player;
    }

    @Override
    public long emeralds() {
        return player.getInventory().countItem(Items.EMERALD);
    }

    @Override
    public boolean removeEmeralds(long amount) {
        if (emeralds() < amount) {
            return false;
        }
        long left = amount;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize() && left > 0; i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(Items.EMERALD)) {
                int take = (int) Math.min(left, stack.getCount());
                stack.shrink(take);
                left -= take;
            }
        }
        player.containerMenu.broadcastChanges();
        return left == 0;
    }

    @Override
    public void giveEmeralds(long amount) {
        long left = amount;
        while (left > 0) {
            int size = (int) Math.min(left, Items.EMERALD.getDefaultMaxStackSize());
            ItemStack stack = new ItemStack(Items.EMERALD, size);
            if (!player.getInventory().add(stack) && !stack.isEmpty()) {
                player.drop(stack, false);
            }
            left -= size;
        }
        player.containerMenu.broadcastChanges();
    }

    @Override
    public OptionalLong cobbleDollars() {
        return CobbleDollarsBridge.balance(player);
    }

    @Override
    public boolean addCobbleDollars(long amount) {
        return CobbleDollarsBridge.add(player, amount);
    }

    @Override
    public boolean removeCobbleDollars(long amount) {
        return CobbleDollarsBridge.remove(player, amount);
    }
}
