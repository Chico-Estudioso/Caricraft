package com.chicoestudioso.caricraft.client.phone;

import com.chicoestudioso.caricraft.network.PhoneAction;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pestaña «Mercader» de la app Cari &amp; Company: el mercader extranjero compra y vende minerales y materiales por lotes desde
 * el principio, con un 10 % en contra hasta que la aldea tiene su mercado y un comerciante. Solo pinta y pide: los precios,
 * el tope del día y el inventario los comprueba el servidor.
 */
final class ForeignPages {
    private static final int TRADER = 0xFF3F6E8C;
    private static final int BUTTON_H = 13;
    private static final int GAP = 3;

    private ForeignPages() {
    }

    /** Unidades de cada objeto (sueltas, sin encantar ni renombrar) que lleva el jugador. */
    private static Map<String, Integer> carried() {
        Map<String, Integer> have = new HashMap<>();
        var player = Minecraft.getInstance().player;
        if (player != null) {
            for (ItemStack stack : player.getInventory().items) {
                if (!stack.isEmpty() && !stack.isEnchanted() && !stack.has(DataComponents.CUSTOM_NAME)) {
                    have.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getCount(), Integer::sum);
                }
            }
        }
        return have;
    }

    static int merchant(PhoneScreen s, PhoneSnapshot snap, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        PhoneSnapshot.ForeignView v = snap.foreign();
        if (v == null || !v.enabled()) {
            return ui.wrapped(Component.translatable("caricraft.foreign.closed"), x, y, w, t.textDim());
        }
        int top = y;
        Component intro = v.penalty() > 0
                ? Component.translatable("caricraft.foreign.intro", v.penalty(), v.penalty())
                : Component.translatable("caricraft.foreign.intro_fair");
        int textH = ui.wrappedHeight(intro, w - 28);
        int cardH = Math.max(24, textH + 8) + 14;
        ui.round(x, y, x + w, y + cardH, PhoneTheme.mix(TRADER, t.card(), 0.35f));
        ui.item("minecraft:emerald", x + 4, y + 4);
        ui.wrapped(intro, x + 24, y + 4, w - 28, t.text());
        int barY = y + cardH - 11;
        ui.progressBar(x + 4, barY + 2, w - 70, v.cap() - v.room(), Math.max(1, v.cap()), v.room() > 0 ? t.good() : t.bad());
        ui.textRight(Component.translatable("caricraft.foreign.room", PhoneText.number(v.room())), x + w - 4, barY, t.textDim());
        y += cardH + 4;

        boolean selling = !"buy".equals(s.foreignMode);
        int half = (w - GAP) / 2;
        ui.button(x, y, half, BUTTON_H + 2, Component.translatable("caricraft.foreign.mode_sell"),
                selling ? PhoneUi.Style.PRIMARY : PhoneUi.Style.SECONDARY, () -> s.foreignMode = "sell");
        ui.button(x + half + GAP, y, w - half - GAP, BUTTON_H + 2, Component.translatable("caricraft.foreign.mode_buy"),
                selling ? PhoneUi.Style.SECONDARY : PhoneUi.Style.PRIMARY, () -> s.foreignMode = "buy");
        y += BUTTON_H + 6;

        Map<String, Integer> have = carried();
        List<PhoneSnapshot.ForeignLotView> lots = new ArrayList<>(v.lots());
        if (selling) {
            // Primero lo que se puede vender ya.
            lots.sort((a, b) -> Boolean.compare(have.getOrDefault(b.item(), 0) >= b.count(), have.getOrDefault(a.item(), 0) >= a.count()));
        }
        for (PhoneSnapshot.ForeignLotView lot : lots) {
            int units = have.getOrDefault(lot.item(), 0);
            int h = 22;
            ui.round(x, y, x + w, y + h, t.card());
            ui.item(lot.item(), x + 3, y + 3);
            Component name = Component.literal(lot.count() + "× ").append(PhoneText.idName(lot.item()));
            Component price = selling
                    ? Component.translatable("caricraft.foreign.pays", PhoneText.number(lot.sell()), units)
                    : Component.translatable("caricraft.foreign.costs", PhoneText.number(lot.buy()));
            if (lot.buy() != lot.fair() || lot.sell() != lot.fair()) {
                price = price.copy().append(Component.literal("  (" + PhoneText.number(lot.fair()) + ")").withStyle(ChatFormatting.DARK_GRAY));
            }
            int bw = 34;
            int textW = w - 26 - 2 * (bw + GAP) - 4;
            ui.textClipped(name, x + 23, y + 3, textW, t.text());
            ui.textClipped(price, x + 23, y + 12, textW, t.textDim());
            int bx = x + w - 2 * bw - GAP - 3;
            if (selling) {
                int lotsHeld = units / lot.count();
                boolean can = lotsHeld > 0 && v.room() >= lot.sell();
                ui.button(bx, y + 4, bw, BUTTON_H + 1, Component.translatable("caricraft.foreign.sell_one"),
                        can ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED, () -> s.send(PhoneAction.FOREIGN_SELL, lot.item(), "1"));
                ui.button(bx + bw + GAP, y + 4, bw, BUTTON_H + 1, Component.translatable("caricraft.foreign.sell_all"),
                        can && lotsHeld > 1 ? PhoneUi.Style.SECONDARY : PhoneUi.Style.DISABLED,
                        () -> s.send(PhoneAction.FOREIGN_SELL, lot.item(), "all"));
            } else {
                ui.button(bx, y + 4, bw, BUTTON_H + 1, Component.literal("×1"),
                        snap.balance() >= lot.buy() ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED,
                        () -> s.send(PhoneAction.FOREIGN_BUY, lot.item(), "1"));
                ui.button(bx + bw + GAP, y + 4, bw, BUTTON_H + 1, Component.literal("×4"),
                        snap.balance() >= lot.buy() * 4 ? PhoneUi.Style.SECONDARY : PhoneUi.Style.DISABLED,
                        () -> s.send(PhoneAction.FOREIGN_BUY, lot.item(), "4"));
            }
            y += h + 2;
        }
        y += ui.wrapped(Component.translatable("caricraft.foreign.help"), x, y + 2, w, t.textDim()) + 4;
        return y - top;
    }
}
