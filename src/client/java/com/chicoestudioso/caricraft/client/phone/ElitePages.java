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

        // Cambio de monedas (pestaña 4) encima de las pestañas de artículos.
        ui.button(x, y, w, BUTTON_H + 2, Component.translatable("caricraft.phone.elite.exchange"),
                s.eliteTab == 4 ? PhoneUi.Style.PRIMARY : PhoneUi.Style.SECONDARY, () -> s.eliteTab = 4);
        y += BUTTON_H + 6;

        // Pestañas
        int tabWidth = (w - GAP * (CATEGORIES.size() - 1)) / CATEGORIES.size();
        for (int i = 0; i < CATEGORIES.size(); i++) {
            int tab = i;
            ui.button(x + i * (tabWidth + GAP), y, tabWidth, BUTTON_H, Component.translatable("caricraft.phone.elite.tab." + CATEGORIES.get(i)),
                    s.eliteTab == i ? PhoneUi.Style.PRIMARY : PhoneUi.Style.SECONDARY, () -> s.eliteTab = tab);
        }
        y += BUTTON_H + 6;
        if (s.eliteTab == 4) {
            return y - top + exchange(s, snap, elite.exchange(), x, y, w);
        }
        String category = CATEGORIES.get(Math.max(0, Math.min(CATEGORIES.size() - 1, s.eliteTab)));
        y += ui.wrapped(Component.translatable("caricraft.phone.elite.help." + category), x, y, w, t.textDim()) + 4;

        // Por niveles: superficie, infierno y fin, cada uno con su cabecera (abierto o qué falta para abrirlo).
        for (int tier = 0; tier < TIERS.size(); tier++) {
            String tierId = TIERS.get(tier);
            boolean any = false;
            for (PhoneSnapshot.EliteOfferView offer : elite.offers()) {
                if (!category.equals(offer.category()) || !tierId.equals(offer.tier())) {
                    continue;
                }
                if (!any) {
                    y += tierHeader(s, tierId, tier > elite.unlockedTier(), x, y, w);
                    any = true;
                }
                y += card(s, snap, offer, x, y, w) + 3;
            }
        }
        return y - top;
    }

    private static final List<String> TIERS = List.of("overworld", "nether", "end");
    private static final int[] TIER_COLORS = {0xFF4CAF50, 0xFFD9480F, 0xFF7B2CBF};

    /** Cabecera de un nivel: «Superficie», «Infierno · se abre al entrar en el Nether»… */
    private static int tierHeader(PhoneScreen s, String tier, boolean locked, int x, int y, int w) {
        PhoneUi ui = s.ui;
        int color = TIER_COLORS[Math.max(0, TIERS.indexOf(tier))];
        Component name = Component.translatable("caricraft.challenge.tier." + tier).copy().withStyle(ChatFormatting.BOLD);
        Component line = locked
                ? Component.translatable("caricraft.phone.elite.tier_locked." + tier, name)
                : Component.translatable("caricraft.phone.elite.tier_open", name);
        int h = ui.wrappedHeight(line, w - 10) + 6;
        ui.round(x, y, x + w, y + h, PhoneTheme.mix(color, ui.theme.card(), locked ? 0.25f : 0.55f));
        ui.wrapped(line, x + 5, y + 3, w - 10, locked ? ui.theme.textDim() : ui.theme.text());
        return h + 3;
    }

    private static int card(PhoneScreen s, PhoneSnapshot snap, PhoneSnapshot.EliteOfferView offer, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        Component enchants = enchantments(offer);
        int textWidth = w - 28 - 6;
        ItemStack stack = PhoneUi.stack(offer.item());
        Component itemName = PhoneText.idName(offer.item());
        if (offer.potion() != null) {
            // Poción con su efecto y su color: «Poción de resistencia al fuego».
            net.minecraft.resources.ResourceLocation potionId = net.minecraft.resources.ResourceLocation.tryParse(offer.potion());
            if (potionId != null) {
                net.minecraft.core.registries.BuiltInRegistries.POTION.getHolder(potionId).ifPresent(potion ->
                        stack.set(DataComponents.POTION_CONTENTS, new net.minecraft.world.item.alchemy.PotionContents(potion)));
                itemName = stack.getHoverName();
            }
        }
        Component name = offer.count() > 1
                ? Component.translatable("caricraft.phone.market.offer", offer.count(), itemName)
                : itemName;
        int nameHeight = ui.wrappedHeight(name, textWidth);
        int enchantHeight = enchants == null ? 0 : ui.wrappedHeight(enchants, textWidth);
        int h = Math.max(40, 6 + nameHeight + enchantHeight + 10 + 4 + BUTTON_H + 4);
        ui.round(x, y, x + w, y + h, offer.locked() ? PhoneTheme.mix(t.card(), 0xFF000000, 0.75f) : t.card());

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
        if (offer.locked()) {
            label = Component.translatable("caricraft.phone.elite.locked");
            style = PhoneUi.Style.DISABLED;
        } else if (offer.stockLeft() == 0) {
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
        ui.button(x + w - 5 - bw, by, bw, BUTTON_H, label, style, () -> {
            if (style == PhoneUi.Style.PRIMARY) {
                s.send(PhoneAction.ELITE_BUY, offer.id());
            }
        });
        return h;
    }

    private static final int[] EMERALD_AMOUNTS = {1, 16, 64};
    private static final int[] PACK_AMOUNTS = {1, 10, 100};

    private static int exchange(PhoneScreen s, PhoneSnapshot snap, PhoneSnapshot.ExchangeView x, int left, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        if (x == null || !x.enabled()) {
            return ui.wrapped(Component.translatable("caricraft.phone.elite.exchange_off"), left, y, w, t.textDim());
        }
        y += ui.wrapped(Component.translatable("caricraft.phone.elite.exchange_help"), left, y, w, t.textDim()) + 4;
        // Tope diario de lo que entra en Carins
        long remaining = x.dailyCap() > 0 ? Math.max(0, x.dailyCap() - x.earnedToday()) : Long.MAX_VALUE;
        if (x.dailyCap() > 0) {
            y += ui.wrapped(Component.translatable("caricraft.phone.elite.exchange_cap", PhoneText.number(remaining), PhoneText.number(x.dailyCap()),
                    PhoneText.remaining(x.resetAt() - snap.serverTime())), left, y, w, remaining > 0 ? t.text() : t.bad()) + 6;
        }

        // Esmeraldas
        y += section(s, left, y, w, "minecraft:emerald", Component.translatable("caricraft.phone.elite.emeralds", x.emeralds()));
        y += row(s, snap, left, y, w, Component.translatable("caricraft.phone.elite.buy_emeralds", x.emeraldBuy()), EMERALD_AMOUNTS,
                n -> Component.literal("+" + n), n -> snap.balance() >= n * x.emeraldBuy(), "BUY_EMERALD");
        y += row(s, snap, left, y, w, Component.translatable("caricraft.phone.elite.sell_emeralds", x.emeraldSell()), EMERALD_AMOUNTS,
                n -> Component.literal("-" + n), n -> x.emeralds() >= n && n * x.emeraldSell() <= remaining, "SELL_EMERALD") + 6;

        // CobbleDollars
        y += section(s, left, y, w, "cobblemon:relic_coin", Component.translatable("caricraft.phone.elite.cobbledollars",
                x.cobbleDollars() < 0 ? "—" : "₽" + PhoneText.number(x.cobbleDollars())));
        if (x.cobbleDollars() < 0) {
            y += ui.wrapped(Component.translatable("caricraft.phone.elite.no_cobbledollars"), left, y, w, t.textDim());
            return y - top;
        }
        String pack = "₽" + PhoneText.number(x.pack());
        y += row(s, snap, left, y, w, Component.translatable("caricraft.phone.elite.buy_cd", pack, x.packBuy()), PACK_AMOUNTS,
                n -> Component.literal("+₽" + compact(n * x.pack())), n -> snap.balance() >= n * x.packBuy(), "BUY_COBBLEDOLLARS");
        y += row(s, snap, left, y, w, Component.translatable("caricraft.phone.elite.sell_cd", pack, x.packSell()), PACK_AMOUNTS,
                n -> Component.literal("-₽" + compact(n * x.pack())), n -> x.cobbleDollars() >= n * x.pack() && n * x.packSell() <= remaining, "SELL_COBBLEDOLLARS");
        return y - top;
    }

    /** «1k», «10k», «100k» para que quepa en los botones. */
    private static String compact(long value) {
        return value >= 1000 && value % 1000 == 0 ? PhoneText.number(value / 1000) + "k" : PhoneText.number(value);
    }

    private static int section(PhoneScreen s, int x, int y, int w, String icon, Component title) {
        PhoneUi ui = s.ui;
        ui.round(x, y, x + w, y + 20, PhoneTheme.mix(GOLD, ui.theme.card(), 0.6f));
        ui.item(icon, x + 2, y + 2);
        ui.textClipped(title.copy().withStyle(ChatFormatting.BOLD), x + 22, y + 6, w - 26, ui.theme.text());
        return 24;
    }

    private static int row(PhoneScreen s, PhoneSnapshot snap, int x, int y, int w, Component label, int[] amounts,
                           java.util.function.IntFunction<Component> text, java.util.function.IntPredicate ready, String direction) {
        PhoneUi ui = s.ui;
        int h = ui.wrapped(label, x, y, w, ui.theme.text()) + 2;
        int gap = 3;
        int bw = (w - gap * (amounts.length - 1)) / amounts.length;
        for (int i = 0; i < amounts.length; i++) {
            int amount = amounts[i];
            boolean ok = ready.test(amount);
            ui.button(x + i * (bw + gap), y + h, bw, BUTTON_H, text.apply(amount), ok ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED, () -> {
                if (ok) {
                    s.send(PhoneAction.ELITE_EXCHANGE, direction, String.valueOf(amount));
                }
            });
        }
        return h + BUTTON_H + 4;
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
