package com.chicoestudioso.caricraft.server.caritech;

import com.chicoestudioso.caricraft.core.caritech.Concentrate;
import com.chicoestudioso.caricraft.core.economy.EconomyService;
import com.chicoestudioso.caricraft.core.elite.ExchangeService;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.entity.CaritechVillagers;
import com.chicoestudioso.caricraft.item.CaritechItems;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

/**
 * Venta de concentrados por Carins en el Terminal Caritech, con un Técnico de Caritech a 6 bloques o menos. Se paga al
 * precio de venta de la esmeralda de la Tienda Élite y cuenta en el mismo tope diario que el cambio de monedas.
 */
public final class CaritechTrade {
    private static final int RANGE = 6;

    private CaritechTrade() {
    }

    private static Villager technician(ServerPlayer player, BlockPos terminal) {
        return player.serverLevel().getEntitiesOfClass(Villager.class, new AABB(terminal).inflate(RANGE),
                v -> v.isAlive() && CaritechVillagers.isTechnician(v)).stream().findFirst().orElse(null);
    }

    /** Vende la pila que lleva en la mano. */
    public static void sell(ServerPlayer player, BlockPos terminal, ItemStack stack) {
        CaricraftServer mod = CaricraftServer.get();
        Villager villager = technician(player, terminal);
        if (mod == null || villager == null) {
            player.displayClientMessage(Component.translatable("caricraft.caritech.terminal.no_technician").withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        long paid = sellStack(mod, player, stack);
        finish(mod, player, villager, paid);
    }

    /** Vende todos los concentrados del inventario. */
    public static void sellAll(ServerPlayer player, BlockPos terminal) {
        CaricraftServer mod = CaricraftServer.get();
        Villager villager = technician(player, terminal);
        if (mod == null || villager == null) {
            player.displayClientMessage(Component.translatable("caricraft.caritech.terminal.no_technician").withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        long paid = 0;
        boolean any = false;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (CaritechItems.concentrate(stack) != null) {
                any = true;
                paid += sellStack(mod, player, stack);
            }
        }
        if (!any) {
            player.displayClientMessage(Component.translatable("caricraft.caritech.terminal.help"), true);
            return;
        }
        finish(mod, player, villager, paid);
    }

    private static void finish(CaricraftServer mod, ServerPlayer player, Villager villager, long paid) {
        if (paid <= 0) {
            Party party = mod.core().partyOf(player.getUUID());
            boolean capped = mod.core().exchange().remainingToday(party) <= 0;
            player.displayClientMessage(Component.translatable(capped ? "caricraft.caritech.terminal.capped" : "caricraft.caritech.terminal.too_few")
                    .withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        villager.playSound(SoundEvents.VILLAGER_YES, 1.0F, 1.0F);
        player.serverLevel().playSound(null, villager.blockPosition(), SoundEvents.VILLAGER_TRADE, SoundSource.NEUTRAL, 0.6F, 1.0F);
        player.displayClientMessage(Component.translatable("caricraft.caritech.terminal.sold", paid).withStyle(ChatFormatting.GOLD), true);
        player.containerMenu.broadcastChanges();
        mod.markDirty();
        mod.sendPartySnapshots(player.getUUID());
    }

    /** Vende lo que quepa en el tope de hoy de esa pila. Devuelve los Carins pagados. */
    private static long sellStack(CaricraftServer mod, ServerPlayer player, ItemStack stack) {
        Concentrate c = CaritechItems.concentrate(stack);
        if (c == null) {
            return 0;
        }
        Party party = mod.core().partyOf(player.getUUID());
        ExchangeService exchange = mod.core().exchange();
        long price = mod.core().config().elite.exchange.emeraldSell;
        long room = exchange.remainingToday(party);
        // Se vende en lotes completos (los que valen al menos 1 Carin) para no regalar nada.
        int sell = 0;
        long carins = 0;
        for (int n = c.units(); n <= stack.getCount(); n += c.units()) {
            long value = c.carins(n, price);
            if (value > room) {
                break;
            }
            sell = n;
            carins = value;
        }
        if (sell <= 0 || carins <= 0) {
            return 0;
        }
        if (mod.core().economy().credit(party.wallet(), carins, "caritech_terminal", c.id(), null) != EconomyService.Result.OK) {
            return 0;
        }
        exchange.recordEarned(party, carins);
        stack.shrink(sell);
        return carins;
    }
}
