package com.chicoestudioso.caricraft.server.company;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.company.ForeignMerchant;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import com.chicoestudioso.caricraft.server.PhoneActionHandler;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Servidor del mercader extranjero de la app Compañía: le vende lotes del inventario del jugador (el dinero va al monedero
 * del dúo) y le compra lotes. Las reglas y los precios están en {@link ForeignMerchant}.
 */
public final class ForeignTrade {
    /** Lotes como mucho en una compra. */
    private static final int MAX_BUY_LOTS = 64;

    private ForeignTrade() {
    }

    public static PhoneSnapshot.ForeignView view(CaricraftServer mod, Party party) {
        CaricraftConfig.ForeignConfig config = mod.core().config().company.foreign;
        if (party == null || !config.enabled || !mod.core().config().company.enabled) {
            return new PhoneSnapshot.ForeignView(false, 0, 0, false, 0, 0, List.of());
        }
        ForeignMerchant merchant = mod.core().foreign();
        boolean village = VillageCommerce.villageMerchant(party.company());
        int penalty = merchant.penalty(village);
        int sellPenalty = merchant.sellPenalty(village);
        List<PhoneSnapshot.ForeignLotView> lots = new ArrayList<>();
        for (ForeignMerchant.Lot lot : merchant.lots().values()) {
            if (known(lot.item())) {
                lots.add(new PhoneSnapshot.ForeignLotView(lot.item(), lot.count(), lot.buyable() ? ForeignMerchant.buyPrice(lot.fair(), penalty) : 0,
                        ForeignMerchant.sellPrice(lot.fair(), sellPenalty), lot.fair(), lot.extra()));
            }
        }
        return new PhoneSnapshot.ForeignView(true, penalty, sellPenalty, village, merchant.room(party, mod.core().day()), config.dailySellCap, lots);
    }

    private static boolean known(String item) {
        net.minecraft.resources.ResourceLocation id = net.minecraft.resources.ResourceLocation.tryParse(item);
        return id != null && BuiltInRegistries.ITEM.containsKey(id);
    }

    private static boolean plain(ItemStack stack, String item) {
        return !stack.isEmpty() && !stack.isEnchanted() && !stack.has(DataComponents.CUSTOM_NAME)
                && BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(item);
    }

    /** Unidades sueltas (sin encantar ni renombrar) de ese objeto en el inventario principal. */
    static int count(Inventory inventory, String item) {
        int total = 0;
        for (ItemStack stack : inventory.items) {
            if (plain(stack, item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static void remove(Inventory inventory, String item, int units) {
        int left = units;
        for (int i = 0; i < inventory.items.size() && left > 0; i++) {
            ItemStack stack = inventory.items.get(i);
            if (plain(stack, item)) {
                int take = Math.min(left, stack.getCount());
                stack.shrink(take);
                if (stack.isEmpty()) {
                    inventory.items.set(i, ItemStack.EMPTY);
                }
                left -= take;
            }
        }
        inventory.setChanged();
    }

    private static ActionResult check(CaricraftServer mod, Party party) {
        if (party == null) {
            return ActionResult.fail("no_profile");
        }
        if (!mod.core().config().company.enabled || !mod.core().config().company.foreign.enabled) {
            return ActionResult.fail("foreign_closed");
        }
        return null;
    }

    /** Vende lotes del inventario. {@code amount}: número de lotes o {@code all}. */
    public static ActionResult sell(CaricraftServer mod, ServerPlayer player, String item, String amount) {
        Party party = mod.core().partyOf(player.getUUID());
        ActionResult closed = check(mod, party);
        if (closed != null) {
            return closed;
        }
        ForeignMerchant merchant = mod.core().foreign();
        ForeignMerchant.Lot lot = merchant.lots().get(item);
        if (lot == null) {
            return ActionResult.fail("foreign_unknown");
        }
        int want;
        if ("all".equals(amount)) {
            want = Integer.MAX_VALUE;
        } else {
            try {
                want = Integer.parseInt(amount);
            } catch (NumberFormatException e) {
                return ActionResult.fail("invalid_request");
            }
            if (want <= 0) {
                return ActionResult.fail("invalid_request");
            }
        }
        long day = mod.core().day();
        int have = count(player.getInventory(), item) / lot.count();
        if (have <= 0) {
            return ActionResult.fail("foreign_not_enough", lot.count(), item);
        }
        long price = ForeignMerchant.sellPrice(lot.fair(), merchant.sellPenalty(VillageCommerce.villageMerchant(party.company())));
        int lots = merchant.sellableLots(party, day, price, Math.min(want, have));
        if (lots <= 0) {
            return ActionResult.fail("foreign_cap_reached", merchant.soldToday(party, day));
        }
        remove(player.getInventory(), item, lots * lot.count());
        ActionResult result = merchant.paySale(party, item, lots, price, day);
        if (!result.success()) {
            // No se ha podido pagar (saldo al tope): se devuelven los objetos.
            PhoneActionHandler.giveItemTo(player, item, lots * lot.count());
            return result;
        }
        player.containerMenu.broadcastChanges();
        mod.markDirty();
        return ActionResult.ok("foreign_sold", lots * lot.count(), item, lots * price);
    }

    /** Compra {@code amount} lotes. */
    public static ActionResult buy(CaricraftServer mod, ServerPlayer player, String item, String amount) {
        Party party = mod.core().partyOf(player.getUUID());
        ActionResult closed = check(mod, party);
        if (closed != null) {
            return closed;
        }
        ForeignMerchant merchant = mod.core().foreign();
        ForeignMerchant.Lot lot = merchant.lots().get(item);
        if (lot == null || !known(item)) {
            return ActionResult.fail("foreign_unknown");
        }
        if (!lot.buyable()) {
            // Menas, polvos, bloques… de otros mods: los compra, pero no los vende.
            return ActionResult.fail("foreign_not_sold", item);
        }
        int lots;
        try {
            lots = Integer.parseInt(amount);
        } catch (NumberFormatException e) {
            return ActionResult.fail("invalid_request");
        }
        if (lots <= 0 || lots > MAX_BUY_LOTS) {
            return ActionResult.fail("invalid_request");
        }
        long price = ForeignMerchant.buyPrice(lot.fair(), merchant.penalty(VillageCommerce.villageMerchant(party.company())));
        ActionResult result = merchant.chargeBuy(party, item, lots, price);
        if (!result.success()) {
            return result;
        }
        PhoneActionHandler.giveItemTo(player, item, lots * lot.count());
        mod.markDirty();
        return ActionResult.ok("foreign_bought", lots * lot.count(), item, lots * price);
    }
}
