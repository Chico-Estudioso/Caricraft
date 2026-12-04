package com.chicoestudioso.caricraft.client.phone;

import com.chicoestudioso.caricraft.network.PhoneAction;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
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
 * el principio, con un 10 % en contra hasta que la aldea tiene su mercado y un comerciante. También trata minerales de otros
 * mods con precio estimado: al venderle solo salen los que llevas encima y al comprarle, solo los lingotes y las gemas. Solo
 * pinta y pide: los precios, el tope del día y el inventario los comprueba el servidor.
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
        Component intro;
        if (v.penalty() <= 0 && v.sellPenalty() <= 0) {
            intro = Component.translatable("caricraft.foreign.intro_fair");
        } else if (v.sellPenalty() <= 0) {
            intro = Component.translatable("caricraft.foreign.intro_buy", v.penalty());
        } else {
            intro = Component.translatable("caricraft.foreign.intro", v.penalty(), v.sellPenalty());
        }
        int textH = ui.wrappedHeight(intro, w - 28);
        int cardH = Math.max(24, textH + 8) + 12;
        ui.round(x, y, x + w, y + cardH, PhoneTheme.mix(TRADER, t.card(), 0.35f));
        ui.item("minecraft:emerald", x + 4, y + 4);
        ui.wrapped(intro, x + 24, y + 4, w - 28, t.text());
        // Lo que aún paga hoy: el texto a la derecha y la barra en el hueco que queda.
        Component room = Component.translatable("caricraft.foreign.room", PhoneText.number(v.room()));
        int roomW = ui.font.width(room);
        int barY = y + cardH - 11;
        ui.progressBar(x + 4, barY + 3, Math.max(10, w - 14 - roomW), v.room(), Math.max(1, v.cap()), v.room() > 0 ? t.good() : t.bad());
        ui.textRight(room, x + w - 4, barY, t.text());
        y += cardH + 4;

        boolean selling = !"buy".equals(s.foreignMode);
        int half = (w - GAP) / 2;
        ui.button(x, y, half, BUTTON_H + 2, Component.translatable("caricraft.foreign.mode_sell"),
                selling ? PhoneUi.Style.PRIMARY : PhoneUi.Style.SECONDARY, () -> s.foreignMode = "sell");
        ui.button(x + half + GAP, y, w - half - GAP, BUTTON_H + 2, Component.translatable("caricraft.foreign.mode_buy"),
                selling ? PhoneUi.Style.SECONDARY : PhoneUi.Style.PRIMARY, () -> s.foreignMode = "buy");
        y += BUTTON_H + 6;

        Map<String, Integer> have = carried();
        List<PhoneSnapshot.ForeignLotView> lots = new ArrayList<>();
        int hiddenExtra = 0;
        for (PhoneSnapshot.ForeignLotView lot : v.lots()) {
            if (!selling && lot.buy() <= 0) {
                continue;
            }
            if (selling && lot.extra() && have.getOrDefault(lot.item(), 0) <= 0) {
                // Hay muchos minerales de otros mods: solo los que llevas.
                hiddenExtra++;
                continue;
            }
            lots.add(lot);
        }
        if (selling) {
            // Primero lo que se puede vender ya.
            lots.sort((a, b) -> Boolean.compare(have.getOrDefault(b.item(), 0) >= b.count(), have.getOrDefault(a.item(), 0) >= a.count()));
        }
        for (PhoneSnapshot.ForeignLotView lot : lots) {
            int units = have.getOrDefault(lot.item(), 0);
            int h = 22;
            ui.round(x, y, x + w, y + h, t.card());
            ui.item(lot.item(), x + 3, y + 3);
            if (selling && units > 0) {
                // Lo que llevas, como el número de un montón del inventario.
                String count = units > 999 ? "999+" : String.valueOf(units);
                ui.g.pose().pushPose();
                ui.g.pose().translate(0, 0, 200);
                ui.g.drawString(ui.font, count, x + 20 - ui.font.width(count), y + 12, 0xFFFFFFFF, true);
                ui.g.pose().popPose();
            }
            Component name = Component.literal(lot.count() + "× ").append(PhoneText.idName(lot.item()));
            // Los minerales de otros mods llevan «≈»: su precio es estimado.
            String priceKey = (selling ? "caricraft.foreign.pays" : "caricraft.foreign.costs") + (lot.extra() ? "_estimated" : "");
            Component price = Component.translatable(priceKey, PhoneText.number(selling ? lot.sell() : lot.buy()));
            int bw = 22;
            int bw2 = 32;
            int textW = w - 26 - bw - bw2 - GAP - 6;
            ui.textClipped(name, x + 23, y + 3, textW, t.text());
            ui.textClipped(price, x + 23, y + 12, textW, t.textDim());
            int bx = x + w - bw - bw2 - GAP - 3;
            if (selling) {
                int lotsHeld = units / lot.count();
                boolean can = lotsHeld > 0 && v.room() >= lot.sell();
                ui.button(bx, y + 4, bw, BUTTON_H + 1, Component.literal("×1"),
                        can ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED, () -> s.send(PhoneAction.FOREIGN_SELL, lot.item(), "1"));
                ui.button(bx + bw + GAP, y + 4, bw2, BUTTON_H + 1, Component.translatable("caricraft.foreign.sell_all"),
                        can && lotsHeld > 1 ? PhoneUi.Style.SECONDARY : PhoneUi.Style.DISABLED,
                        () -> s.send(PhoneAction.FOREIGN_SELL, lot.item(), "all"));
            } else {
                ui.button(bx, y + 4, bw, BUTTON_H + 1, Component.literal("×1"),
                        snap.balance() >= lot.buy() ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED,
                        () -> s.send(PhoneAction.FOREIGN_BUY, lot.item(), "1"));
                ui.button(bx + bw + GAP, y + 4, bw2, BUTTON_H + 1, Component.literal("×4"),
                        snap.balance() >= lot.buy() * 4 ? PhoneUi.Style.SECONDARY : PhoneUi.Style.DISABLED,
                        () -> s.send(PhoneAction.FOREIGN_BUY, lot.item(), "4"));
            }
            y += h + 2;
        }
        if (hiddenExtra > 0) {
            y += ui.wrapped(Component.translatable("caricraft.foreign.extra_hint", hiddenExtra), x, y + 2, w, t.textDim()) + 4;
        }
        y += ui.wrapped(Component.translatable("caricraft.foreign.help"), x, y + 2, w, t.textDim()) + 4;
        return y - top;
    }
}
