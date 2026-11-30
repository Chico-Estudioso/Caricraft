package com.chicoestudioso.caricraft.client.phone;

import com.chicoestudioso.caricraft.client.company.CompanionSkins;
import com.chicoestudioso.caricraft.core.company.Profession;
import com.chicoestudioso.caricraft.network.PhoneAction;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * App Compañía (Caricraft & Compañía): la aldea del dúo, contratar compañeros y la ficha de cada uno (cara, oficio,
 * corazones, dónde está) con sus botones: hablar, seguir o quedarse, oficio y despedir.
 */
final class CompanyPages {
    static final int GREEN = 0xFF2D6A4F;
    private static final int BUTTON_H = 13;
    private static final int GAP = 3;

    private CompanyPages() {
    }

    static int company(PhoneScreen s, PhoneSnapshot snap, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        PhoneSnapshot.CompanyView v = snap.company();
        if (v == null || !v.enabled()) {
            return ui.wrapped(Component.translatable("caricraft.company.closed"), x, y, w, t.textDim());
        }
        // Aldea
        PhoneSnapshot.VillageView village = v.village();
        Component villageText;
        if (village == null) {
            villageText = Component.translatable("caricraft.company.no_village");
        } else {
            Component where = village.distance() < 0 ? Component.translatable("caricraft.company.other_dimension")
                    : Component.translatable("caricraft.company.distance", village.distance());
            Component chest = Component.translatable(village.chest() ? "caricraft.company.chest_yes" : "caricraft.company.chest_no");
            villageText = Component.translatable("caricraft.company.village", Component.literal(village.name()).withStyle(ChatFormatting.BOLD),
                    where, village.radius(), chest);
        }
        int textH = ui.wrappedHeight(villageText, w - 30);
        int cardH = Math.max(24, textH + 8) + BUTTON_H + 4;
        ui.round(x, y, x + w, y + cardH, PhoneTheme.mix(GREEN, t.card(), 0.55f));
        ui.item("minecraft:bell", x + 4, y + 4);
        ui.wrapped(villageText, x + 24, y + 4, w - 30, t.text());
        Component found = Component.translatable(village == null ? "caricraft.company.found" : "caricraft.company.move");
        String name = I18n.get("caricraft.company.default_name", Minecraft.getInstance().getUser().getName());
        ui.button(x + 4, y + cardH - BUTTON_H - 4, w - 8, BUTTON_H, found, village == null ? PhoneUi.Style.PRIMARY : PhoneUi.Style.SECONDARY,
                () -> s.send(PhoneAction.COMPANY_FOUND, name));
        y += cardH + 4;

        // Contratar
        int count = v.companions().size();
        boolean canHire = village != null && count < v.max() && snap.balance() >= v.hireCost();
        Component hire = Component.translatable("caricraft.company.hire", PhoneText.number(v.hireCost()), count, v.max());
        ui.button(x, y, w, BUTTON_H + 2, hire, canHire ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED, () -> s.send(PhoneAction.COMPANY_HIRE, ""));
        y += BUTTON_H + 6;
        y += ui.wrapped(Component.translatable("caricraft.company.help", v.jobHearts()), x, y, w, t.textDim()) + 4;

        for (PhoneSnapshot.CompanionView c : v.companions()) {
            y += card(s, snap, v, c, x, y, w) + 4;
        }
        return y - top;
    }

    private static int card(PhoneScreen s, PhoneSnapshot snap, PhoneSnapshot.CompanyView v, PhoneSnapshot.CompanionView c, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        boolean focused = c.id().equals(s.companyFocus);
        Profession profession = Profession.of(c.profession());
        Component status;
        if (c.injured()) {
            status = Component.translatable("caricraft.company.injured", PhoneText.remaining(c.recoversAt() - snap.serverTime()));
        } else if (c.followingMe()) {
            status = Component.translatable("caricraft.company.following_me");
        } else if (c.followingOther()) {
            status = Component.translatable("caricraft.company.following_other");
        } else if (c.distance() >= 0) {
            status = Component.translatable("caricraft.company.at", c.distance());
        } else {
            status = Component.translatable("caricraft.company.far");
        }
        Component line = Component.translatable("caricraft.company.profession_line", Component.translatable(profession.key()),
                Component.translatable("caricraft.company.band." + c.band()));
        int buttonsH = 2 * BUTTON_H + GAP + 3 + (focused ? 2 * (BUTTON_H + GAP) + 2 : 0);
        int h = 6 + 10 + 10 + 7 + 10 + buttonsH + 2;
        ui.round(x, y, x + w, y + h, focused ? PhoneTheme.mix(GREEN, t.card(), 0.8f) : t.card());

        // Cara (de la propia skin) en grande
        ResourceLocation skin = CompanionSkins.texture(c.seed(), c.female(), profession);
        ui.round(x + 4, y + 4, x + 26, y + 26, PhoneTheme.mix(GREEN, t.card(), 0.6f));
        ui.g.blit(skin, x + 5, y + 5, 20, 20, 8, 8, 8, 8, 64, 64);
        ui.g.blit(skin, x + 5, y + 5, 20, 20, 40, 8, 8, 8, 64, 64);
        int tx = x + 31;
        ui.textClipped(Component.literal(c.name()).withStyle(ChatFormatting.BOLD), tx, y + 5, w - 36, t.text());
        ui.textClipped(line, tx, y + 16, w - 36, t.textDim());
        // Corazones
        int barY = y + 28;
        ui.progressBar(tx, barY, w - 36 - 30, Math.max(0, c.hearts()), 100, c.hearts() < 0 ? t.bad() : 0xFFE5484D);
        ui.text(Component.literal("♥ " + c.hearts()), x + w - 32, barY - 2, c.hearts() < 0 ? t.bad() : 0xFFE5484D);
        ui.textClipped(status, tx, y + 35, w - 36, c.injured() ? t.bad() : t.textDim());

        // Botones (2 × 2): hablar, seguir/quedarse, oficio, despedir
        int by = y + 47;
        int bw = (w - 8 - GAP) / 2;
        boolean ok = !c.injured();
        ui.button(x + 4, by, bw, BUTTON_H, Component.translatable("caricraft.company.talk_button"), ok ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED,
                () -> s.send(PhoneAction.COMPANY_TALK, c.id()));
        ui.button(x + 4 + (bw + GAP), by, bw, BUTTON_H,
                Component.translatable(c.followingMe() ? "caricraft.company.stay_button" : "caricraft.company.follow_button"),
                ok ? PhoneUi.Style.SECONDARY : PhoneUi.Style.DISABLED, () -> s.send(PhoneAction.COMPANY_FOLLOW, c.id()));
        by += BUTTON_H + GAP;
        ui.button(x + 4, by, bw, BUTTON_H, Component.translatable("caricraft.company.job_button"),
                focused ? PhoneUi.Style.PRIMARY : PhoneUi.Style.SECONDARY, () -> s.companyFocus = focused ? null : c.id());
        boolean confirm = c.id().equals(s.companyConfirm);
        ui.button(x + 4 + (bw + GAP), by, bw, BUTTON_H,
                Component.translatable(confirm ? "caricraft.company.dismiss_confirm" : "caricraft.company.dismiss_button"),
                confirm ? PhoneUi.Style.DANGER : PhoneUi.Style.SECONDARY, () -> {
                    if (confirm) {
                        s.companyConfirm = null;
                        s.send(PhoneAction.COMPANY_DISMISS, c.id());
                    } else {
                        s.companyConfirm = c.id();
                    }
                });
        if (focused) {
            int jy = by + BUTTON_H + GAP + 2;
            Profession[] all = Profession.values();
            int jw = (w - 8 - GAP * 2) / 3;
            for (int i = 0; i < all.length; i++) {
                Profession p = all[i];
                boolean current = p == profession;
                boolean allowed = p == Profession.NONE || c.hearts() >= v.jobHearts();
                ui.button(x + 4 + (i % 3) * (jw + GAP), jy + (i / 3) * (BUTTON_H + GAP), jw, BUTTON_H, Component.translatable(p.key()),
                        current ? PhoneUi.Style.GOOD : allowed && ok ? PhoneUi.Style.SECONDARY : PhoneUi.Style.DISABLED,
                        () -> {
                            if (!current) {
                                s.send(PhoneAction.COMPANY_JOB, c.id(), p.id());
                            }
                        });
            }
        }
        return h;
    }
}
