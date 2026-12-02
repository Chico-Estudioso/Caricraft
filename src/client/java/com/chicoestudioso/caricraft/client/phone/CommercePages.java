package com.chicoestudioso.caricraft.client.phone;

import com.chicoestudioso.caricraft.core.company.Profession;
import com.chicoestudioso.caricraft.network.PhoneAction;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Pestaña Comercio de la app Aldea: tesorería (lo que el alcalde puede sacar hoy), comprador de mercancías (día sí, día
 * no), mercado negro (tras un asedio ganado) y los puestos de los vecinos con sus descuentos. El servidor lo cobra todo.
 */
final class CommercePages {
    private static final int GOLD = 0xFFE0A526;
    private static final int DARK = 0xFF4A3B5C;
    private static final int BUTTON_H = 13;
    private static final int GAP = 3;

    private CommercePages() {
    }

    static int commerce(PhoneScreen s, PhoneSnapshot snap, PhoneSnapshot.CompanyView company, PhoneSnapshot.TownView town, int x, int y,
                        int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        PhoneSnapshot.CommerceView c = company.commerce();
        if (c == null) {
            return 0;
        }
        int top = y;
        y += treasury(s, town, c, x, y, w);
        y += buyer(s, c, x, y, w) + 4;
        if (c.blackOpen()) {
            y += black(s, snap, c, x, y, w) + 4;
        }
        y += stalls(s, snap, c, x, y, w);
        return y - top;
    }

    private static int card(PhoneUi ui, int x, int y, int w, String icon, Component text, int tint) {
        int h = Math.max(24, ui.wrappedHeight(text, w - 30) + 8);
        ui.round(x, y, x + w, y + h, PhoneTheme.mix(tint, ui.theme.card(), 0.3f));
        ui.item(icon, x + 4, y + (h - 16) / 2);
        ui.wrapped(text, x + 24, y + 4, w - 30, ui.theme.text());
        return h + 4;
    }

    private static int header(PhoneUi ui, Component text, int x, int y) {
        ui.text(text.copy().withStyle(ChatFormatting.BOLD), x + 1, y, ui.theme.textDim());
        return 11;
    }

    // ------------------------------------------------------------------ tesorería

    private static int treasury(PhoneScreen s, PhoneSnapshot.TownView town, PhoneSnapshot.CommerceView c, int x, int y, int w) {
        PhoneUi ui = s.ui;
        int top = y;
        long can = Math.min(town.treasury(), c.withdrawRoom());
        y += card(ui, x, y, w, "minecraft:gold_ingot", Component.translatable("caricraft.commerce.treasury", PhoneText.number(town.treasury()),
                PhoneText.number(town.treasuryCap()), PhoneText.number(c.withdrawRoom()), PhoneText.number(c.withdrawLimit())), GOLD);
        y += ui.wrapped(c.bankBonus() > 0 ? Component.translatable("caricraft.commerce.bank_open", c.bankBonus())
                : Component.translatable("caricraft.commerce.bank_closed"), x + 2, y, w - 4, c.bankBonus() > 0 ? GOLD : ui.theme.textDim()) + 4;
        ui.button(x, y, w, BUTTON_H + 2, Component.translatable("caricraft.commerce.withdraw", PhoneText.number(can)),
                town.mayorIsMe() && can > 0 ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED, () -> s.send(PhoneAction.TOWN_COLLECT, ""));
        y += BUTTON_H + 6;
        if (!town.mayorIsMe()) {
            y += ui.wrapped(Component.translatable("caricraft.town.only_mayor", town.mayorName()), x, y, w, ui.theme.textDim()) + 4;
        }
        return y - top;
    }

    // ------------------------------------------------------------------ comprador

    private static int buyer(PhoneScreen s, PhoneSnapshot.CommerceView c, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        y += header(ui, Component.translatable("caricraft.commerce.buyer_title"), x, y);
        if (!c.buyerToday()) {
            y += card(ui, x, y, w, "minecraft:barrel", Component.translatable("caricraft.commerce.buyer_away"), t.textDim());
            return y - top;
        }
        int bonus = (int) Math.round((c.buyerBonus() - 1) * 100);
        y += card(ui, x, y, w, "minecraft:emerald", Component.translatable("caricraft.commerce.buyer_here",
                PhoneText.number(c.buyerRoom()), bonus), t.good());
        Map<String, Double> prices = new LinkedHashMap<>();
        for (String entry : c.buyerPrices()) {
            int eq = entry.lastIndexOf('=');
            try {
                prices.put(entry.substring(0, eq), Double.parseDouble(entry.substring(eq + 1)));
            } catch (RuntimeException ignored) {
                // entrada rota: se ignora
            }
        }
        // Lo que lleva el jugador encima que el comprador quiere.
        Map<String, Integer> mine = new LinkedHashMap<>();
        var player = Minecraft.getInstance().player;
        if (player != null) {
            for (ItemStack stack : player.getInventory().items) {
                if (stack.isEmpty() || stack.isEnchanted()) {
                    continue;
                }
                String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                if (prices.containsKey(id)) {
                    mine.merge(id, stack.getCount(), Integer::sum);
                }
            }
        }
        boolean room = c.buyerRoom() > 0;
        int half = (w - GAP) / 2;
        ui.button(x, y, half, BUTTON_H + 2, Component.translatable("caricraft.commerce.sell_inventory"), room && !mine.isEmpty()
                ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED, () -> s.send(PhoneAction.BUYER_SELL, "*", "inventory"));
        ui.button(x + half + GAP, y, w - half - GAP, BUTTON_H + 2, Component.translatable("caricraft.commerce.sell_chest"), room
                ? PhoneUi.Style.SECONDARY : PhoneUi.Style.DISABLED, () -> s.send(PhoneAction.BUYER_SELL, "*", "chest"));
        y += BUTTON_H + 6;
        for (Map.Entry<String, Integer> e : mine.entrySet()) {
            long value = (long) Math.floor(prices.get(e.getKey()) * e.getValue() / 64.0);
            int h = 20;
            ui.round(x, y, x + w, y + h, t.card());
            ui.item(e.getKey(), x + 2, y + 2);
            ui.textClipped(Component.literal(e.getValue() + "× ").append(PhoneText.idName(e.getKey())), x + 22, y + 6, w - 90, t.text());
            ui.button(x + w - 64, y + 3, 60, BUTTON_H + 1, Component.translatable("caricraft.commerce.sell_for", PhoneText.number(value)),
                    room && value > 0 ? PhoneUi.Style.SECONDARY : PhoneUi.Style.DISABLED,
                    () -> s.send(PhoneAction.BUYER_SELL, e.getKey(), "inventory"));
            y += h + 2;
        }
        if (mine.isEmpty()) {
            y += ui.wrapped(Component.translatable("caricraft.commerce.buyer_nothing_on_you"), x, y, w, t.textDim()) + 2;
        }
        return y - top;
    }

    // ------------------------------------------------------------------ mercado negro

    private static Component offerName(PhoneSnapshot.BlackOfferView o) {
        return switch (o.kind()) {
            case "book" -> {
                String[] parts = o.extra().split("=");
                String[] id = parts[0].split(":");
                MutableComponent name = Component.translatable("enchantment." + id[0] + "." + id[1]);
                yield parts.length > 1 ? name.append(" ").append(Component.translatable("enchantment.level." + parts[1])) : name;
            }
            case "pokemon" -> Component.translatable("caricraft.commerce.black_pokemon", PhoneText.idName("cobblemon:" + o.item()),
                    Component.translatable("caricraft.commerce.form." + o.extra()));
            default -> Component.literal(o.count() + "× ").append(PhoneText.idName(o.item()));
        };
    }

    private static int black(PhoneScreen s, PhoneSnapshot snap, PhoneSnapshot.CommerceView c, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        y += header(ui, Component.translatable("caricraft.commerce.black_title"), x, y);
        y += card(ui, x, y, w, "minecraft:wither_skeleton_skull", Component.translatable(c.blackFlawless() ? "caricraft.commerce.black_open_flawless"
                : "caricraft.commerce.black_open", PhoneText.remaining(c.blackLeft() * 50)), DARK);
        for (int i = 0; i < c.black().size(); i++) {
            PhoneSnapshot.BlackOfferView o = c.black().get(i);
            int index = i;
            int h = 22;
            ui.round(x, y, x + w, y + h, o.sold() ? PhoneTheme.mix(t.textDim(), t.card(), 0.15f) : PhoneTheme.mix(DARK, t.card(), 0.18f));
            ui.item("pokemon".equals(o.kind()) ? "cobblemon:poke_ball" : o.item(), x + 3, y + 3);
            ui.textClipped(offerName(o), x + 23, y + 3, w - 92, o.sold() ? t.textDim() : t.text());
            Component price = o.price() < o.basePrice()
                    ? Component.literal(PhoneText.number(o.basePrice())).withStyle(ChatFormatting.STRIKETHROUGH).append(" ")
                    .append(Component.literal(PhoneText.number(o.price())).withStyle(ChatFormatting.RESET))
                    : Component.literal(PhoneText.number(o.price()));
            ui.textClipped(price, x + 23, y + 12, w - 92, t.textDim());
            ui.button(x + w - 64, y + 4, 60, BUTTON_H + 1, Component.translatable(o.sold() ? "caricraft.commerce.sold" : "caricraft.commerce.buy"),
                    !o.sold() && snap.balance() >= o.price() ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED,
                    () -> s.send(PhoneAction.BLACK_BUY, String.valueOf(index)));
            y += h + 2;
        }
        return y - top;
    }

    // ------------------------------------------------------------------ puestos de los vecinos

    private static int stalls(PhoneScreen s, PhoneSnapshot snap, PhoneSnapshot.CommerceView c, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        y += header(ui, Component.translatable("caricraft.commerce.stalls_title"), x, y);
        y += ui.wrapped(Component.translatable("caricraft.commerce.stalls_help"), x, y, w, t.textDim()) + 4;
        if (c.stalls().isEmpty()) {
            y += ui.wrapped(Component.translatable("caricraft.commerce.no_stalls"), x, y, w, t.textDim()) + 4;
        }
        for (PhoneSnapshot.StallView stall : c.stalls()) {
            Profession p = Profession.of(stall.profession());
            ui.item(VillagePages.icon(p), x, y - 2);
            ui.textClipped(Component.literal(stall.name()).withStyle(ChatFormatting.BOLD).append(" · ")
                    .append(Component.translatable(PhoneText.gendered(p.key(), stall.female())))
                    .append(stall.discount() > 0 ? Component.literal("  -" + stall.discount() + " %").withStyle(ChatFormatting.GREEN)
                            : Component.empty()), x + 20, y + 2, w - 22, t.text());
            y += 16;
            for (int i = 0; i < stall.goods().size(); i++) {
                PhoneSnapshot.GoodView g = stall.goods().get(i);
                int index = i;
                int h = 22;
                ui.round(x, y, x + w, y + h, t.card());
                ui.item(g.item(), x + 3, y + 3);
                ui.textClipped(Component.literal(g.count() + "× ").append(PhoneText.idName(g.item())), x + 23, y + 3, w - 92, t.text());
                Component price = g.price() < g.basePrice()
                        ? Component.literal(PhoneText.number(g.basePrice())).withStyle(ChatFormatting.STRIKETHROUGH).append(" ")
                        .append(Component.literal(PhoneText.number(g.price())).withStyle(ChatFormatting.RESET))
                        : Component.literal(PhoneText.number(g.price()));
                ui.textClipped(price.copy().append(Component.translatable("caricraft.commerce.left", g.left())), x + 23, y + 12, w - 92,
                        t.textDim());
                ui.button(x + w - 64, y + 4, 60, BUTTON_H + 1, Component.translatable(g.left() > 0 ? "caricraft.commerce.buy" : "caricraft.commerce.sold"),
                        g.left() > 0 && snap.balance() >= g.price() ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED,
                        () -> s.send(PhoneAction.GOODS_BUY, stall.id(), String.valueOf(index)));
                y += h + 2;
            }
            y += 4;
        }
        return y - top;
    }
}
