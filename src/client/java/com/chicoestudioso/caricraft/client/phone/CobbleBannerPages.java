package com.chicoestudioso.caricraft.client.phone;

import com.chicoestudioso.caricraft.network.PhoneAction;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import com.chicoestudioso.caricraft.network.PhoneSnapshot.CobbleverseView;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.Set;

/**
 * Pestaña Paneles del CobbleCentro: el Pokémon destacado del panel (con su modelo 3D y su aura), la cuenta para el
 * garantizado, las probabilidades, tirar 1 o 10 y el resultado de las últimas tiradas.
 */
final class CobbleBannerPages {
    private static final int FEATURED = 0xFFFFC23D;
    private static final int EPIC = 0xFFB46CFF;
    private static final int RARE = 0xFF4FA3FF;
    private static final int COMMON = 0xFF9AA3AD;

    private final CobbleCentroScreen s;

    CobbleBannerPages(CobbleCentroScreen screen) {
        this.s = screen;
    }

    static int tierColor(String tier) {
        return switch (tier) {
            case "featured" -> FEATURED;
            case "epic" -> EPIC;
            case "rare" -> RARE;
            default -> COMMON;
        };
    }

    int banners(CobbleverseView cv, int x, int y, int w, float partialTick) {
        PhoneUi ui = s.ui;
        PhoneTheme t = CobbleCentroScreen.THEME;
        int top = y;
        PhoneSnapshot.BannerView b = cv.banner();
        y += s.sectionTitle(Component.translatable("caricraft.cc.tab.banners"), Component.translatable("caricraft.cc.paid_in_dollars"), x, y, w);
        if (b == null) {
            return y - top + ui.wrapped(Component.translatable("caricraft.cc.closed"), x, y, w, t.textDim());
        }
        // Tarjeta del destacado
        int h = 118;
        ui.round(x, y, x + w, y + h, PhoneTheme.mix(FEATURED, t.card(), 0.22f));
        ui.g.fill(x, y + h - 2, x + w, y + h, FEATURED);
        int stageW = Math.min(110, w / 2);
        float glow = (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 300.0));
        ui.round(x + 4, y + 4, x + stageW, y + h - 6, PhoneTheme.mix(FEATURED, t.card(), 0.25f + 0.15f * glow));
        int modelY = y + 10;
        s.stage(x + 4, y + 4, x + stageW, y + h - 6, () -> s.model("banner:" + b.id(), b.species(), Set.of(), x + 4 + (stageW - 4) / 2,
                modelY, 70, CobbleCentroScreen.spin(), partialTick));
        int tx = x + stageW + 8;
        int tw = w - stageW - 14;
        Component name = Component.literal("★ ").append(PhoneText.idName("cobblemon:" + b.species())).withStyle(ChatFormatting.BOLD);
        ui.textClipped(name, tx, y + 6, tw, FEATURED);
        ui.textClipped(Component.translatable("caricraft.cc.banner_ends", b.daysLeft()), tx, y + 17, tw, t.textDim());
        int ly = y + 30;
        String[][] lines = {
                {"caricraft.cc.banner_move", "move." + b.move()},
                {"caricraft.cc.banner_nature", "cobblemon.nature." + b.nature()},
                {"caricraft.cc.banner_ivs", ""},
                {"caricraft.cc.banner_ability", ""},
                {"caricraft.cc.banner_shiny", String.valueOf(Math.round(b.shinyChance() * 100))}};
        for (String[] line : lines) {
            Component arg = line[1].isEmpty() ? Component.empty()
                    : line[1].startsWith("move.") || line[1].startsWith("cobblemon.") ? moveOrNature(line[1]) : Component.literal(line[1]);
            ly += ui.wrapped(Component.translatable(line[0], arg), tx, ly, tw, t.text()) + 1;
        }
        y += h + 6;
        // Cuenta para el garantizado
        Component pity = Component.translatable("caricraft.cc.banner_pity", b.pity(), b.hardPity(), percent(b.nextChance()), b.softPity());
        y += ui.wrapped(pity, x, y, w, t.text()) + 2;
        ui.progressBar(x, y, w, b.pity(), b.hardPity(), b.pity() >= b.softPity() ? FEATURED : RARE);
        y += 8;
        // Tirar
        int half = (w - 4) / 2;
        long balance = cv.cobbleDollars();
        boolean one = b.pullsLeft() >= 1 && balance >= b.singlePrice();
        boolean ten = b.pullsLeft() >= 10 && balance >= b.tenPrice();
        ui.button(x, y, half, 18, Component.translatable("caricraft.cc.banner_pull1", CobbleCentroScreen.money(b.singlePrice())),
                one ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED, () -> s.send(PhoneAction.CV_BANNER_PULL, "1"));
        ui.button(x + half + 4, y, w - half - 4, 18, Component.translatable("caricraft.cc.banner_pull10", CobbleCentroScreen.money(b.tenPrice())),
                ten ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED, () -> s.send(PhoneAction.CV_BANNER_PULL, "10"));
        y += 22;
        y += ui.wrapped(Component.translatable("caricraft.cc.banner_left", b.pullsLeft(), b.dailyPulls()), x, y, w, t.textDim()) + 6;
        // Últimas tiradas
        if (b.last() != null && b.last().banner().equals(b.id()) && !b.last().results().isEmpty()) {
            ui.text(Component.translatable("caricraft.cc.banner_last").withStyle(ChatFormatting.BOLD), x, y, t.text());
            y += 12;
            int cell = 26;
            int perRow = Math.max(1, w / (cell + 3));
            var results = b.last().results();
            for (int i = 0; i < results.size(); i++) {
                PhoneSnapshot.BannerResultView r = results.get(i);
                int cx = x + (i % perRow) * (cell + 3);
                int cy = y + (i / perRow) * (cell + 3);
                int color = tierColor(r.tier());
                ui.round(cx, cy, cx + cell, cy + cell, PhoneTheme.mix(color, t.card(), 0.35f));
                ui.g.fill(cx + 1, cy + cell - 2, cx + cell - 1, cy + cell, color);
                ui.item(r.species().isEmpty() ? r.item() : r.shiny() ? "cobblemon:luxury_ball" : "cobblemon:poke_ball", cx + 5, cy + 4);
                if (ui.hovered(cx, cy, cx + cell, cy + cell)) {
                    Component label = r.species().isEmpty() ? Component.literal(r.count() + "× ").append(PhoneText.idName(r.item()))
                            : PhoneText.idName(r.species()).copy().append(Component.translatable("caricraft.cc.banner_level", r.count()))
                            .append(r.shiny() ? Component.literal(" ✦") : Component.empty());
                    ui.text(label, x, y + ((results.size() + perRow - 1) / perRow) * (cell + 3) + 2, color);
                }
            }
            y += ((results.size() + perRow - 1) / perRow) * (cell + 3) + 14;
        }
        // Probabilidades
        ui.text(Component.translatable("caricraft.cc.banner_odds").withStyle(ChatFormatting.BOLD), x, y, t.text());
        y += 12;
        String[][] odds = {{"featured", "0,8 %"}, {"epic", "8 %"}, {"rare", "22 %"}, {"common", "69 %"}};
        for (String[] o : odds) {
            ui.round(x, y, x + w, y + 14, t.card());
            ui.g.fill(x, y, x + 3, y + 14, tierColor(o[0]));
            ui.text(Component.translatable("caricraft.cc.banner_tier." + o[0]), x + 7, y + 3, t.text());
            ui.textRight(Component.literal(o[1]), x + w - 5, y + 3, tierColor(o[0]));
            y += 16;
        }
        y += 2;
        int cell = 22;
        int perRow = Math.max(1, w / (cell + 2));
        int i = 0;
        for (PhoneSnapshot.BannerPrizeView p : b.prizes()) {
            int cx = x + (i % perRow) * (cell + 2);
            int cy = y + (i / perRow) * (cell + 2);
            ui.round(cx, cy, cx + cell, cy + cell, PhoneTheme.mix(tierColor(p.tier()), t.card(), 0.4f));
            ui.item(p.species().isEmpty() ? p.item() : "cobblemon:poke_ball", cx + 3, cy + 3);
            i++;
        }
        y += ((i + perRow - 1) / perRow) * (cell + 2) + 4;
        y += ui.wrapped(Component.translatable("caricraft.cc.banner_help", b.softPity(), b.hardPity()), x, y, w, t.textDim());
        return y - top;
    }

    private static Component moveOrNature(String key) {
        if (key.startsWith("move.")) {
            String id = key.substring(5);
            String moveKey = "cobblemon.move." + id;
            return net.minecraft.client.resources.language.I18n.exists(moveKey) ? Component.translatable(moveKey) : Component.literal(id);
        }
        return net.minecraft.client.resources.language.I18n.exists(key) ? Component.translatable(key)
                : Component.literal(key.substring(key.lastIndexOf('.') + 1));
    }

    private static String percent(double value) {
        double p = value * 100;
        return (p < 10 ? String.format(java.util.Locale.ROOT, "%.1f", p) : String.valueOf(Math.round(p))).replace('.', ',') + " %";
    }
}
