package com.chicoestudioso.caricraft.client.phone;

import com.chicoestudioso.caricraft.network.PhoneAction;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** App Tienda Élite: pestañas por sección y tarjetas con el objeto, sus encantamientos, el precio y el límite semanal. */
final class ElitePages {
    static final int GOLD = 0xFFD4AF37;
    private static final int BUTTON_H = 13;
    private static final int GAP = 4;
    private static final List<String> CATEGORIES = List.of("equipo", "libros", "recursos", "especiales");

    private ElitePages() {
    }

    static int elite(PhoneScreen s, PhoneSnapshot snap, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        PhoneSnapshot.EliteView elite = snap.elite();
        if (elite == null || !elite.enabled()) {
            return ui.wrapped(Component.translatable("caricraft.phone.elite.closed"), x, y, w, t.textDim());
        }
        // Cabecera dorada
        ui.round(x, y, x + w, y + 30, GOLD);
        ui.text(Component.translatable("caricraft.phone.elite.title").copy().withStyle(ChatFormatting.BOLD), x + 6, y + 5, 0xFF2B1D00);
        ui.textClipped(Component.translatable("caricraft.phone.elite.reset", PhoneText.remaining(elite.resetAt() - snap.serverTime())),
                x + 6, y + 17, w - 12, 0xFF4A3500);
        y += 36;

        // Pestañas
        int tabWidth = (w - GAP * (CATEGORIES.size() - 1)) / CATEGORIES.size();
        for (int i = 0; i < CATEGORIES.size(); i++) {
            int tab = i;
            ui.button(x + i * (tabWidth + GAP), y, tabWidth, BUTTON_H, Component.translatable("caricraft.phone.elite.tab." + CATEGORIES.get(i)),
                    s.eliteTab == i ? PhoneUi.Style.PRIMARY : PhoneUi.Style.SECONDARY, () -> s.eliteTab = tab);
        }
        y += BUTTON_H + 6;
        String category = CATEGORIES.get(Math.max(0, Math.min(CATEGORIES.size() - 1, s.eliteTab)));
        y += ui.wrapped(Component.translatable("caricraft.phone.elite.help." + category), x, y, w, t.textDim()) + 4;

        for (PhoneSnapshot.EliteOfferView offer : elite.offers()) {
            if (!category.equals(offer.category())) {
                continue;
            }
            y += card(s, snap, offer, x, y, w) + 3;
        }
        return y - top;
    }

    private static int card(PhoneScreen s, PhoneSnapshot snap, PhoneSnapshot.EliteOfferView offer, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        Component enchants = enchantments(offer);
        int textWidth = w - 28 - 6;
        Component name = offer.count() > 1
                ? Component.translatable("caricraft.phone.market.offer", offer.count(), PhoneText.idName(offer.item()))
                : PhoneText.idName(offer.item());
        int nameHeight = ui.wrappedHeight(name, textWidth);
        int enchantHeight = enchants == null ? 0 : ui.wrappedHeight(enchants, textWidth);
        int h = Math.max(40, 6 + nameHeight + enchantHeight + 10 + 4 + BUTTON_H + 4);
        ui.round(x, y, x + w, y + h, t.card());

        ItemStack stack = PhoneUi.stack(offer.item());
        stack.setCount(Math.min(offer.count(), stack.getMaxStackSize()));
        if (!offer.enchantments().isEmpty()) {
            stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        }
        ui.round(x + 4, y + 4, x + 24, y + 24, PhoneTheme.mix(GOLD, t.card(), 0.7f));
        ui.g.renderItem(stack, x + 6, y + 6);
        ui.g.renderItemDecorations(ui.font, stack, x + 6, y + 6);

        int cy = y + 5;
        cy += ui.wrapped(name, x + 28, cy, textWidth, t.text());
        if (enchants != null) {
            cy += ui.wrapped(enchants, x + 28, cy, textWidth, 0xFFB98CFF);
        }
        Component stock = offer.stockLeft() < 0
                ? Component.translatable("caricraft.phone.elite.unlimited")
                : Component.translatable("caricraft.phone.elite.stock", offer.stockLeft(), offer.weeklyStock());
        ui.textClipped(stock, x + 28, cy + 1, textWidth, offer.stockLeft() == 0 ? t.bad() : t.textDim());

        Component label;
        PhoneUi.Style style;
        if (offer.stockLeft() == 0) {
            label = Component.translatable("caricraft.phone.elite.sold_out");
            style = PhoneUi.Style.DISABLED;
        } else if (snap.balance() < offer.price()) {
            label = Component.translatable("caricraft.phone.shop.missing", PhoneText.number(offer.price() - snap.balance()));
            style = PhoneUi.Style.DISABLED;
        } else {
            label = Component.translatable("caricraft.phone.shop.buy");
            style = PhoneUi.Style.PRIMARY;
        }
        int bw = ui.buttonWidth(label);
        int by = y + h - BUTTON_H - 4;
        // Fila de abajo: precio a la izquierda, botón a la derecha.
        String price = PhoneText.number(offer.price());
        s.drawCoin(x + 28, by + 3);
        ui.text(price, x + 37, by + 3, t.warn());
        ui.button(x + w - 5 - bw, by, bw, BUTTON_H, label, style, () -> s.send(PhoneAction.ELITE_BUY, offer.id()));
        return h;
    }

    /** «Afilado V, Botín III, Irrompibilidad III…» con los nombres del propio juego. */
    private static Component enchantments(PhoneSnapshot.EliteOfferView offer) {
        if (offer.enchantments().isEmpty()) {
            return null;
        }
        MutableComponent text = Component.empty();
        boolean first = true;
        for (String entry : offer.enchantments()) {
            int eq = entry.lastIndexOf('=');
            if (eq <= 0) {
                continue;
            }
            String id = entry.substring(0, eq);
            int level;
            try {
                level = Integer.parseInt(entry.substring(eq + 1));
            } catch (NumberFormatException e) {
                continue;
            }
            if (!first) {
                text.append(", ");
            }
            first = false;
            text.append(Component.translatable("enchantment." + id.replace(':', '.')));
            if (level > 1) {
                text.append(" ").append(Component.translatable("enchantment.level." + level));
            }
        }
        return text;
    }
}
